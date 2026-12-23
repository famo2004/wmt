// WMT web: browser WebCrypto AES-GCM room cipher + minimal MQTT 3.1.1 over WebSocket.
// Wire-compatible with the Android and desktop clients (same key derivation, topic and JSON messages).
(function (global) {
  'use strict';
  const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const enc = new TextEncoder();
  const dec = new TextDecoder();

  function generateCode(len) {
    len = len || 8;
    const r = new Uint8Array(len);
    crypto.getRandomValues(r);
    let s = '';
    for (let i = 0; i < len; i++) s += ALPHABET[r[i] % ALPHABET.length];
    return s;
  }
  function normalizeCode(input) {
    return String(input || '').toUpperCase().split('').filter(c => ALPHABET.includes(c)).join('');
  }
  function prettyCode(code) {
    const c = normalizeCode(code);
    return c.length === 8 ? c.slice(0, 4) + '-' + c.slice(4) : c;
  }
  function b64FromBytes(bytes) {
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin).replace(/=+$/, '');
  }
  function bytesFromB64(b64) {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }
  function concatBytes() {
    let total = 0;
    for (let i = 0; i < arguments.length; i++) total += arguments[i].length;
    const out = new Uint8Array(total);
    let off = 0;
    for (let i = 0; i < arguments.length; i++) { out.set(arguments[i], off); off += arguments[i].length; }
    return out;
  }
  function hex(bytes) {
    return Array.from(bytes).map(b => b.toString(16).padStart(2, '0')).join('');
  }

  class RoomCipher {
    constructor(code) {
      this.code = normalizeCode(code);
      this.ready = this.init();
    }
    async init() {
      const keyBytes = new Uint8Array(await crypto.subtle.digest('SHA-256', enc.encode('hampardeh/v1|' + this.code)));
      this.key = await crypto.subtle.importKey('raw', keyBytes, { name: 'AES-GCM' }, false, ['encrypt', 'decrypt']);
      const topicBytes = new Uint8Array(await crypto.subtle.digest('SHA-256', enc.encode('topic|' + this.code)));
      this.topic = 'hampardeh/v1/' + hex(topicBytes.subarray(0, 8));
    }
    async encrypt(plain) {
      await this.ready;
      const iv = crypto.getRandomValues(new Uint8Array(12));
      const ct = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv, tagLength: 128 }, this.key, enc.encode(plain)));
      return b64FromBytes(concatBytes(iv, ct));
    }
    async decrypt(b64) {
      try {
        await this.ready;
        const all = bytesFromB64(b64);
        if (all.length < 28) return null;
        const iv = all.subarray(0, 12);
        const ct = all.subarray(12);
        const plain = await crypto.subtle.decrypt({ name: 'AES-GCM', iv, tagLength: 128 }, this.key, ct);
        return dec.decode(plain);
      } catch (_) {
        return null;
      }
    }
  }

  function encLen(n) {
    const out = [];
    do {
      let b = n % 128;
      n = Math.floor(n / 128);
      if (n > 0) b |= 0x80;
      out.push(b);
    } while (n > 0);
    return new Uint8Array(out);
  }
  function mqttStr(s) {
    const b = enc.encode(s);
    const len = new Uint8Array(2);
    len[0] = (b.length >> 8) & 0xff;
    len[1] = b.length & 0xff;
    return concatBytes(len, b);
  }
  function packet(first, body) {
    return concatBytes(new Uint8Array([first]), encLen(body.length), body);
  }
  function connectPacket(clientId) {
    return packet(0x10, concatBytes(mqttStr('MQTT'), new Uint8Array([4, 2, 0, 120]), mqttStr(clientId)));
  }
  function subscribePacket(topics) {
    const list = Array.isArray(topics) ? topics : [topics];
    const parts = [new Uint8Array([0, 1])];
    for (const t of list) { parts.push(mqttStr(t), new Uint8Array([0])); }
    return packet(0x82, concatBytes.apply(null, parts));
  }
  function publishPacket(topic, payload, retain) {
    return packet(retain ? 0x31 : 0x30, concatBytes(mqttStr(topic), payload));
  }
  function decodeRemainingLength(data, start) {
    let i = start;
    let value = 0;
    let mult = 1;
    while (i < data.length) {
      const b = data[i++];
      value += (b & 0x7f) * mult;
      if ((b & 0x80) === 0) return { length: value, next: i };
      mult *= 128;
      if (mult > 128 * 128 * 128 * 128) return null;
    }
    return null;
  }

  const BROKER_URLS = [
    'wss://broker.emqx.io:8084/mqtt',
    'wss://broker.hivemq.com:8884/mqtt'
  ];

  class RoomConnection {
    constructor(roomCode, clientId, onMessage, onStatus) {
      this.cipher = new RoomCipher(roomCode);
      this.clientId = clientId;
      this.onMessage = onMessage;
      this.onStatus = onStatus;
      this.stopped = false;
      this.sendChain = Promise.resolve();
      this.recvChain = Promise.resolve();
      this.midSeq = 0;
      this.seenMids = new Map();
      this.slots = BROKER_URLS.map(url => ({ url, ws: null, subscribed: false, retry: null, pingTimer: null, closed: false }));
      this.connectAll();
    }
    connectAll() {
      if (this.stopped) return;
      this.onStatus({ phase: 'connecting' });
      for (const slot of this.slots) this.connectSlot(slot);
    }
    anySubscribed() { return this.slots.some(s => s.subscribed); }
    connectSlot(slot) {
      if (this.stopped || slot.closed) return;
      let ws;
      try {
        ws = new WebSocket(slot.url, 'mqtt');
      } catch (e) {
        this.slotClosed(slot, 'websocket error');
        return;
      }
      slot.ws = ws;
      ws.binaryType = 'arraybuffer';
      ws.onopen = () => { try { ws.send(connectPacket(this.clientId)); } catch (_) {} };
      ws.onmessage = (ev) => { try { this.handlePacket(slot, new Uint8Array(ev.data)); } catch (_) {} };
      ws.onclose = () => this.slotClosed(slot, 'closed');
      ws.onerror = () => this.slotClosed(slot, 'network error');
    }
    slotClosed(slot, reason) {
      if (this.stopped) return;
      if (slot.ws) { try { slot.ws.close(); } catch (_) {} slot.ws = null; }
      slot.subscribed = false;
      if (slot.pingTimer) { clearInterval(slot.pingTimer); slot.pingTimer = null; }
      if (this.anySubscribed()) this.onStatus({ phase: 'ready' });
      else this.onStatus({ phase: 'connecting', detail: reason });
      if (!slot.retry && !this.stopped) {
        slot.retry = setTimeout(() => { slot.retry = null; this.connectSlot(slot); }, 2500);
      }
    }
    handlePacket(slot, data) {
      let off = 0;
      while (off < data.length) {
        const header = data[off];
        const type = header >> 4;
        const rem = decodeRemainingLength(data, off + 1);
        if (!rem) return;
        const bodyStart = rem.next;
        const bodyEnd = bodyStart + rem.length;
        if (bodyEnd > data.length) return;
        const body = data.subarray(bodyStart, bodyEnd);
        off = bodyEnd;
        if (type === 2) {
          const code = body.length >= 2 ? body[1] : 1;
          if (code === 0 && slot.ws) {
            this.cipher.ready.then(() => {
              if (slot.ws && !this.stopped) {
                try { slot.ws.send(subscribePacket([this.cipher.topic, this.cipher.topic + '/m'])); } catch (_) {}
              }
            });
          } else {
            this.slotClosed(slot, 'broker refused ' + code);
            return;
          }
        } else if (type === 9) {
          slot.subscribed = true;
          this.onStatus({ phase: 'ready' });
          if (!slot.pingTimer) {
            slot.pingTimer = setInterval(() => {
              if (slot.subscribed && slot.ws) {
                try { slot.ws.send(new Uint8Array([0xC0, 0x00])); } catch (_) {}
              }
            }, 35000);
          }
        } else if (type === 3) {
          const qos = (header >> 1) & 3;
          if (body.length < 2) continue;
          const tlen = (body[0] << 8) | body[1];
          let p = 2 + tlen;
          if (qos > 0) p += 2;
          if (p > body.length) continue;
          // Payload is UTF-8 base64 text from RoomCipher.encrypt — DO NOT double-base64 encode!
          const b64Text = dec.decode(body.subarray(p)).trim();
          if (!b64Text) continue;
          this.recvChain = this.recvChain.then(async () => {
            const plain = await this.cipher.decrypt(b64Text);
            if (!plain) return;
            this.deliver(plain);
          }).catch(() => {});
        }
      }
    }
    deliver(plain) {
      let obj;
      try { obj = JSON.parse(plain); } catch (_) { return; }
      const mid = obj && obj._mid;
      if (mid) {
        if (this.seenMids.has(mid)) return;
        this.seenMids.set(mid, Date.now());
        if (this.seenMids.size > 700) {
          const cutoff = Date.now() - 90000;
          for (const [k, t] of this.seenMids) {
            if (this.seenMids.size <= 400) break;
            if (t < cutoff || this.seenMids.size > 700) this.seenMids.delete(k);
          }
        }
      }
      try { this.onMessage(obj); } catch (_) {}
    }
    nextMid() {
      this.midSeq = (this.midSeq + 1) % 1000000000;
      return this.clientId + '-' + this.midSeq;
    }
    publishAll(topic, payload, retain) {
      for (const slot of this.slots) {
        if (slot.subscribed && slot.ws) {
          try { slot.ws.send(publishPacket(topic, payload, retain)); } catch (_) {}
        }
      }
    }
    send(obj, retain) {
      if (!this.anySubscribed()) return;
      const payloadObj = Object.assign({}, obj, { _mid: (obj && obj._mid) || this.nextMid() });
      this.sendChain = this.sendChain.then(async () => {
        if (this.stopped) return;
        const encText = await this.cipher.encrypt(JSON.stringify(payloadObj));
        this.publishAll(this.cipher.topic, enc.encode(encText), !!retain);
      }).catch(() => {});
    }
    sendMusicState(obj) {
      if (!this.anySubscribed()) return;
      const payloadObj = Object.assign({}, obj, { _mid: (obj && obj._mid) || this.nextMid() });
      this.sendChain = this.sendChain.then(async () => {
        if (this.stopped) return;
        const encText = await this.cipher.encrypt(JSON.stringify(payloadObj));
        this.publishAll(this.cipher.topic + '/m', enc.encode(encText), true);
      }).catch(() => {});
    }
    close() {
      this.stopped = true;
      for (const slot of this.slots) {
        slot.closed = true;
        if (slot.retry) { clearTimeout(slot.retry); slot.retry = null; }
        if (slot.pingTimer) { clearInterval(slot.pingTimer); slot.pingTimer = null; }
        if (slot.ws) { try { slot.ws.close(); } catch (_) {} slot.ws = null; }
        slot.subscribed = false;
      }
      this.slots = [];
    }
  }

  global.WMTWebRoom = { generateCode, normalizeCode, prettyCode, RoomCipher, RoomConnection, BROKER_URLS };
})(window);
