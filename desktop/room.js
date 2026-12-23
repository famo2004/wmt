// Room encryption + minimal MQTT 3.1.1 over WebSocket client.
// Wire-compatible with the Android app (same room code key derivation, topic and JSON messages).
const crypto = require('crypto');
const WebSocket = require('ws');

const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function generateCode(len = 8) {
  let s = '';
  for (let i = 0; i < len; i++) s += ALPHABET[crypto.randomInt(ALPHABET.length)];
  return s;
}

function normalizeCode(input) {
  return String(input || '').toUpperCase().split('').filter(c => ALPHABET.includes(c)).join('');
}

function prettyCode(code) {
  const c = normalizeCode(code);
  return c.length === 8 ? c.slice(0, 4) + '-' + c.slice(4) : c;
}

class RoomCipher {
  constructor(code) {
    this.key = crypto.createHash('sha256').update('hampardeh/v1|' + code, 'utf8').digest();
    this.topic = 'hampardeh/v1/' + crypto.createHash('sha256').update('topic|' + code, 'utf8').digest().subarray(0, 8).toString('hex');
  }

  encrypt(plain) {
    const iv = crypto.randomBytes(12);
    const cipher = crypto.createCipheriv('aes-256-gcm', this.key, iv);
    const ct = Buffer.concat([cipher.update(plain, 'utf8'), cipher.final()]);
    const tag = cipher.getAuthTag();
    return Buffer.concat([iv, ct, tag]).toString('base64').replace(/=+$/, '');
  }

  decrypt(b64) {
    try {
      const data = Buffer.from(b64, 'base64');
      if (data.length < 28) return null;
      const iv = data.subarray(0, 12);
      const tag = data.subarray(data.length - 16);
      const ct = data.subarray(12, data.length - 16);
      const decipher = crypto.createDecipheriv('aes-256-gcm', this.key, iv);
      decipher.setAuthTag(tag);
      return Buffer.concat([decipher.update(ct), decipher.final()]).toString('utf8');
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
  return Buffer.from(out);
}

function mqttStr(s) {
  const b = Buffer.from(s, 'utf8');
  const len = Buffer.alloc(2);
  len.writeUInt16BE(b.length, 0);
  return Buffer.concat([len, b]);
}

function packet(first, body) {
  return Buffer.concat([Buffer.from([first]), encLen(body.length), body]);
}

function connectPacket(clientId) {
  return packet(0x10, Buffer.concat([mqttStr('MQTT'), Buffer.from([4, 2, 0, 120]), mqttStr(clientId)]));
}

function subscribePacket(topics) {
  const list = Array.isArray(topics) ? topics : [topics];
  const parts = [Buffer.from([0, 1])];
  for (const t of list) parts.push(mqttStr(t), Buffer.from([0]));
  return packet(0x82, Buffer.concat(parts));
}

function publishPacket(topic, payload, retain) {
  return packet(retain ? 0x31 : 0x30, Buffer.concat([mqttStr(topic), payload]));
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
    this.cipher = new RoomCipher(normalizeCode(roomCode));
    this.clientId = clientId;
    this.onMessage = onMessage;
    this.onStatus = onStatus;
    this.stopped = false;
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
      this.slotClosed(slot, e.message || 'websocket error');
      return;
    }
    slot.ws = ws;
    ws.binaryType = 'nodebuffer';
    ws.on('open', () => { try { ws.send(connectPacket(this.clientId), { binary: true }); } catch (_) {} });
    ws.on('message', (data) => this.handlePacket(slot, Buffer.isBuffer(data) ? data : Buffer.from(data)));
    ws.on('close', () => this.slotClosed(slot, 'closed'));
    ws.on('error', (e) => this.slotClosed(slot, e.message || 'network error'));
  }

  slotClosed(slot, reason) {
    if (this.stopped) return;
    if (slot.ws) {
      try { slot.ws.terminate(); } catch (_) {}
      slot.ws = null;
    }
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
          try { slot.ws.send(subscribePacket([this.cipher.topic, this.cipher.topic + '/m']), { binary: true }); } catch (_) {}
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
              const ping = Buffer.from([0xC0, 0x00]);
              try { slot.ws.send(ping, { binary: true }); } catch (_) {}
            }
          }, 35000);
          if (slot.pingTimer.unref) slot.pingTimer.unref();
        }
      } else if (type === 3) {
        const qos = (header >> 1) & 3;
        if (body.length < 2) continue;
        const tlen = body.readUInt16BE(0);
        let p = 2 + tlen;
        if (qos > 0) p += 2;
        if (p > body.length) continue;
        const plain = this.cipher.decrypt(body.subarray(p).toString('utf8').trim());
        if (!plain) continue;
        this.deliver(plain);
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
        try { slot.ws.send(publishPacket(topic, payload, retain), { binary: true }); } catch (_) {}
      }
    }
  }

  send(obj, retain) {
    if (!this.anySubscribed()) return;
    const payloadObj = Object.assign({}, obj, { _mid: (obj && obj._mid) || this.nextMid() });
    try {
      const payload = Buffer.from(this.cipher.encrypt(JSON.stringify(payloadObj)), 'utf8');
      this.publishAll(this.cipher.topic, payload, !!retain);
    } catch (_) {}
  }

  sendMusicState(obj) {
    if (!this.anySubscribed()) return;
    const payloadObj = Object.assign({}, obj, { _mid: (obj && obj._mid) || this.nextMid() });
    try {
      const payload = Buffer.from(this.cipher.encrypt(JSON.stringify(payloadObj)), 'utf8');
      this.publishAll(this.cipher.topic + '/m', payload, true);
    } catch (_) {}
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

module.exports = { ALPHABET, generateCode, normalizeCode, prettyCode, RoomCipher, RoomConnection };
