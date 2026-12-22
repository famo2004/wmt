/* Pure client-side embedded subtitle extractor for MKV/WebM (EBML) and MP4/M4V/MOV (tx3g/wvtt/text).
   Reads via byte ranges (local File.slice or HTTP Range) so multi-GB movies never blow up memory.
   Zero dependencies, safe for browser and Node tests. */
(function (root) {
  'use strict';

  const TEXT_CODECS = new Set(['S_TEXT/UTF8', 'S_TEXT/ASCII', 'S_TEXT/SRT', 'S_TEXT/ASS', 'S_TEXT/SSA', 'S_TEXT/WEBVTT']);
  const BITMAP_CODECS = new Set(['S_VOBSUB', 'S_HDMV/PGS', 'S_DVBSUB', 'S_IMAGE/BMP']);
  const DEFAULT_CUE_DURATION_MS = 4000;

  function toU8(buf) {
    if (buf instanceof Uint8Array) return buf;
    if (buf instanceof ArrayBuffer) return new Uint8Array(buf);
    if (ArrayBuffer.isView(buf)) return new Uint8Array(buf.buffer, buf.byteOffset, buf.byteLength);
    return new Uint8Array(0);
  }

  function decodeUtf8(bytes) {
    if (!bytes || !bytes.length) return '';
    if (bytes.length >= 2 && bytes[0] === 0xFE && bytes[1] === 0xFF) {
      return new TextDecoder('utf-16be').decode(bytes.subarray(2));
    }
    if (bytes.length >= 2 && bytes[0] === 0xFF && bytes[1] === 0xFE) {
      return new TextDecoder('utf-16le').decode(bytes.subarray(2));
    }
    try {
      return new TextDecoder('utf-8', { fatal: true }).decode(bytes);
    } catch (_) {}
    try {
      return new TextDecoder('windows-1256').decode(bytes);
    } catch (_) {}
    return new TextDecoder('utf-8').decode(bytes);
  }

  function cleanAssText(raw) {
    let s = String(raw || '').replace(/\r\n?/g, '\n').trim();
    if (!s) return '';
    // Full Dialogue line if present
    if (/^Dialogue:/i.test(s)) {
      const idx = s.indexOf(':');
      s = s.slice(idx + 1).trim();
      let parts = 0, pos = 0;
      while (parts < 9 && pos < s.length) {
        if (s[pos] === ',') parts++;
        pos++;
      }
      if (parts === 9) s = s.slice(pos);
    } else {
      // Matroska S_TEXT/ASS / SSA block format: ReadOrder,Layer,Style,Name,MarginL,MarginR,MarginV,Effect,Text
      let commas = 0, pos = 0;
      while (commas < 8 && pos < s.length) {
        if (s[pos] === ',') commas++;
        pos++;
      }
      if (commas === 8) s = s.slice(pos);
    }
    return s
      .replace(/\{\\[^}]*\}/g, '')
      .replace(/\\[Nn]/g, '\n')
      .replace(/\\h/g, ' ')
      .replace(/<[^>]+>/g, '')
      .replace(/[ \t]+\n/g, '\n')
      .trim();
  }

  function cleanTextPayload(codecId, bytes) {
    let s = decodeUtf8(bytes).replace(/^\uFEFF/, '').replace(/\0+$/g, '').replace(/\r\n?/g, '\n').trim();
    if (!s) return '';
    const cid = String(codecId || '').trim().toUpperCase();
    if (cid === 'S_TEXT/ASS' || cid === 'S_TEXT/SSA') return cleanAssText(s);
    return s
      .replace(/\{\\[^}]*\}/g, '')
      .replace(/<\s*br\s*\/?>/gi, '\n')
      .replace(/<[^>]+>/g, '')
      .replace(/[ \t]+\n/g, '\n')
      .trim();
  }

  async function maybeDecompressZlib(bytes) {
    if (typeof DecompressionStream !== 'function') return null;
    try {
      const ds = new DecompressionStream('deflate');
      const writer = ds.writable.getWriter();
      writer.write(bytes);
      writer.close();
      const reader = ds.readable.getReader();
      const chunks = [];
      let total = 0;
      while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        chunks.push(value);
        total += value.length;
      }
      const out = new Uint8Array(total);
      let off = 0;
      for (const c of chunks) { out.set(c, off); off += c.length; }
      return out;
    } catch (_) {
      return null;
    }
  }

  // ---- Range readers (File, ArrayBuffer/Uint8Array, HTTP Range) ----
  function makeFileReader(file) {
    return {
      size: Number(file.size) || 0,
      kind: 'file',
      async read(start, length) {
        if (start >= this.size || length <= 0) return new Uint8Array(0);
        const end = Math.min(this.size, start + length);
        const ab = await file.slice(start, end).arrayBuffer();
        return new Uint8Array(ab);
      }
    };
  }

  function makeBufferReader(buf) {
    const u8 = toU8(buf);
    return {
      size: u8.length,
      kind: 'buffer',
      async read(start, length) {
        if (start >= u8.length || length <= 0) return new Uint8Array(0);
        return u8.subarray(start, Math.min(u8.length, start + length));
      }
    };
  }

  const AUTO_FULL_LIMIT = 64 * 1024 * 1024;
  const MANUAL_FULL_LIMIT = 700 * 1024 * 1024;

  function fullLimitFor(opts) {
    if (opts && opts.allowFullDownload === false) return 0;
    const explicit = Number(opts && opts.fullDownloadLimit);
    if (Number.isFinite(explicit) && explicit > 0) return Math.min(explicit, MANUAL_FULL_LIMIT);
    if (opts && opts.fullScan) return MANUAL_FULL_LIMIT;
    return AUTO_FULL_LIMIT;
  }

  async function responseBlobLimited(response, maxBytes, signal) {
    if (!response || !response.ok) return null;
    const len = Number(response.headers.get('content-length') || 0);
    if (len > maxBytes) {
      try { await response.body?.cancel?.(); } catch (_) {}
      return null;
    }
    if (!response.body || typeof response.body.getReader !== 'function') {
      const blob = await response.blob();
      return blob && blob.size <= maxBytes ? blob : null;
    }
    const reader = response.body.getReader();
    const chunks = [];
    let total = 0;
    try {
      while (true) {
        if (signal && signal.aborted) { try { await reader.cancel(); } catch (_) {} return null; }
        const { value, done } = await reader.read();
        if (done) break;
        if (!value || !value.length) continue;
        total += value.length;
        if (total > maxBytes) { try { await reader.cancel(); } catch (_) {} return null; }
        chunks.push(value);
      }
      const out = new Uint8Array(total);
      let off = 0;
      for (const c of chunks) { out.set(c, off); off += c.length; }
      const blob = new Blob([out], { type: response.headers.get('content-type') || 'application/octet-stream' });
      return blob.size >= 16 ? blob : null;
    } catch (_) {
      try { await reader.cancel(); } catch (_) {}
      return null;
    }
  }

  async function fetchWithTimeout(url, init, timeoutMs, outerSignal) {
    if (typeof AbortController !== 'function' || !timeoutMs) {
      return await fetch(url, Object.assign({}, init || {}, outerSignal ? { signal: outerSignal } : {}));
    }
    const ctrl = new AbortController();
    let timer = null;
    const onOuterAbort = () => { try { ctrl.abort(); } catch (_) {} };
    if (outerSignal) {
      if (outerSignal.aborted) {
        onOuterAbort();
      } else {
        try { outerSignal.addEventListener('abort', onOuterAbort, { once: true }); } catch (_) {}
      }
    }
    timer = setTimeout(() => { try { ctrl.abort(); } catch (_) {} }, timeoutMs);
    try {
      return await fetch(url, Object.assign({}, init || {}, { signal: ctrl.signal }));
    } finally {
      if (timer) clearTimeout(timer);
      if (outerSignal) { try { outerSignal.removeEventListener('abort', onOuterAbort); } catch (_) {} }
    }
  }

  async function downloadFullBlob(url, opts) {
    const limit = fullLimitFor(opts);
    if (limit <= 0) return null;
    try {
      const r = await fetchWithTimeout(url, { method: 'GET' }, 35000, opts && opts.signal);
      if (!r.ok) return null;
      const blob = await responseBlobLimited(r, limit, opts && opts.signal);
      return blob;
    } catch (_) {
      return null;
    }
  }

  async function makeUrlReader(url, opts, diag) {
    let size = 0;
    let rangeOk = false;
    let fullBlob = null;
    const outerSignal = opts && opts.signal;
    const record = (reason) => { if (diag && !diag.reason) diag.reason = reason; };
    try {
      const r = await fetchWithTimeout(url, { method: 'GET', headers: { Range: 'bytes=0-1', Accept: '*/*' } }, 9000, outerSignal);
      if (r.status === 206) {
        rangeOk = true;
        const cr = r.headers.get('content-range') || '';
        const m = cr.match(/\/(\d+)\s*$/);
        if (m) size = Number(m[1]) || 0;
        try { await r.body?.cancel?.(); } catch (_) {}
      } else if (r.ok) {
        // Server ignored Range and sent the whole file. Only keep it when an explicit small/manual limit allows it;
        // never download a multi-GB movie in the background while it is playing.
        const limit = fullLimitFor(opts);
        if (limit <= 0) {
          record('no_range');
          try { await r.body?.cancel?.(); } catch (_) {}
          return null;
        }
        if (diag) diag.triedFullDownload = true;
        fullBlob = await responseBlobLimited(r, limit, outerSignal);
        if (!fullBlob) { record('size_limit'); return null; }
      } else {
        record('http_' + r.status);
        try { await r.body?.cancel?.(); } catch (_) {}
      }
    } catch (err) {
      rangeOk = false;
      record(err && err.name === 'AbortError' ? 'timeout' : 'cors_or_network');
    }
    if (rangeOk && size) {
      return {
        size,
        kind: 'url',
        async read(start, length) {
          if (start >= size || length <= 0) return new Uint8Array(0);
          const end = Math.min(size - 1, start + length - 1);
          const r = await fetchWithTimeout(url, { headers: { Range: 'bytes=' + start + '-' + end } }, 15000, outerSignal);
          if (!r.ok) throw new Error('HTTP ' + r.status);
          return new Uint8Array(await r.arrayBuffer());
        }
      };
    }
    if (fullBlob) {
      if (fullBlob.size < 16) return null;
      const reader = makeFileReader(fullBlob);
      reader.kind = 'download';
      return reader;
    }
    // Range/CORS blocked: try a plain GET without Range (avoids CORS preflight) once, then read locally.
    if (diag && diag.triedFullDownload) return null;
    if (diag) diag.triedFullDownload = true;
    const blob = await downloadFullBlob(url, opts);
    if (!blob) return null;
    const reader = makeFileReader(blob);
    reader.kind = 'download';
    return reader;
  }

  // ---- Small buffered cursor over a reader (fast sequential scanning + skip) ----
  function makeBufferedReader(reader, chunkSize) {
    const CS = chunkSize || (512 * 1024);
    let buf = new Uint8Array(0);
    let bufStart = 0;

    async function ensure(pos, needed) {
      if (pos >= reader.size) return false;
      const wantEnd = Math.min(reader.size, pos + needed);
      if (pos >= bufStart && wantEnd <= bufStart + buf.length) return true;
      const readLen = Math.max(CS, needed);
      const data = await reader.read(pos, readLen);
      bufStart = pos;
      buf = data;
      return pos + needed <= bufStart + buf.length || buf.length > 0;
    }

    return {
      size: reader.size,
      async readBytes(pos, len) {
        if (pos >= reader.size || len <= 0) return new Uint8Array(0);
        const actual = Math.min(len, reader.size - pos);
        if (pos >= bufStart && pos + actual <= bufStart + buf.length) {
          return buf.subarray(pos - bufStart, pos - bufStart + actual);
        }
        if (actual <= CS) {
          await ensure(pos, actual);
          const avail = Math.min(actual, Math.max(0, bufStart + buf.length - pos));
          if (avail <= 0) return new Uint8Array(0);
          return buf.subarray(pos - bufStart, pos - bufStart + avail);
        }
        return await reader.read(pos, actual);
      }
    };
  }

  // ---- EBML / Matroska parser ----
  function readVintId(bytes, off) {
    if (off >= bytes.length) return null;
    const b0 = bytes[off];
    if (b0 === 0) return null;
    let len = 1, mask = 0x80;
    while (len <= 4 && (b0 & mask) === 0) { len++; mask >>= 1; }
    if (len > 4 || off + len > bytes.length) return null;
    let val = 0;
    for (let i = 0; i < len; i++) val = (val * 256) + bytes[off + i];
    return { val, len };
  }

  function readVintSize(bytes, off) {
    if (off >= bytes.length) return null;
    const b0 = bytes[off];
    if (b0 === 0) return null;
    let len = 1, mask = 0x80;
    while (len <= 8 && (b0 & mask) === 0) { len++; mask >>= 1; }
    if (len > 8 || off + len > bytes.length) return null;
    let val = b0 & (mask - 1);
    let allOnes = val === (mask - 1);
    for (let i = 1; i < len; i++) {
      const b = bytes[off + i];
      if (b !== 0xFF) allOnes = false;
      val = (val * 256) + b;
    }
    return { val: allOnes ? -1 : val, len };
  }

  function readUintBE(bytes, off, len) {
    let v = 0;
    for (let i = 0; i < len; i++) v = (v * 256) + bytes[off + i];
    return v;
  }

  function readAscii(bytes, off, len) {
    let s = '';
    for (let i = 0; i < len; i++) {
      const c = bytes[off + i];
      if (c === 0) break;
      s += String.fromCharCode(c);
    }
    return s;
  }

  function readUtf8Slice(bytes, off, len) {
    return decodeUtf8(bytes.subarray(off, off + len)).replace(/\0+$/g, '');
  }

  function parseMkvTrackEntry(bytes, start, end) {
    const tr = {
      trackNumber: 0,
      trackType: 0,
      codecId: '',
      language: '',
      name: '',
      compAlgo: -1,
      compSettings: null
    };
    let pos = start;
    while (pos < end) {
      const id = readVintId(bytes, pos);
      if (!id) break;
      pos += id.len;
      const sz = readVintSize(bytes, pos);
      if (!sz || sz.val < 0) break;
      pos += sz.len;
      const elEnd = Math.min(end, pos + sz.val);
      if (id.val === 0xD7) tr.trackNumber = readUintBE(bytes, pos, sz.val);
      else if (id.val === 0x83) tr.trackType = readUintBE(bytes, pos, sz.val);
      else if (id.val === 0x86) tr.codecId = readAscii(bytes, pos, sz.val);
      else if (id.val === 0x22B59C || id.val === 0x22B59D) {
        const lang = readAscii(bytes, pos, sz.val).trim();
        if (lang && lang !== 'und') tr.language = lang;
      } else if (id.val === 0x536E) {
        tr.name = readUtf8Slice(bytes, pos, sz.val).trim();
      } else if (id.val === 0x6D80) {
        // ContentEncodings
        let p2 = pos;
        while (p2 < elEnd) {
          const id2 = readVintId(bytes, p2); if (!id2) break; p2 += id2.len;
          const sz2 = readVintSize(bytes, p2); if (!sz2 || sz2.val < 0) break; p2 += sz2.len;
          const end2 = Math.min(elEnd, p2 + sz2.val);
          if (id2.val === 0x6240) {
            // ContentEncoding
            let p3 = p2;
            while (p3 < end2) {
              const id3 = readVintId(bytes, p3); if (!id3) break; p3 += id3.len;
              const sz3 = readVintSize(bytes, p3); if (!sz3 || sz3.val < 0) break; p3 += sz3.len;
              const end3 = Math.min(end2, p3 + sz3.val);
              if (id3.val === 0x5034) {
                // ContentCompression
                let p4 = p3;
                while (p4 < end3) {
                  const id4 = readVintId(bytes, p4); if (!id4) break; p4 += id4.len;
                  const sz4 = readVintSize(bytes, p4); if (!sz4 || sz4.val < 0) break; p4 += sz4.len;
                  if (id4.val === 0x4254) tr.compAlgo = readUintBE(bytes, p4, sz4.val);
                  else if (id4.val === 0x4255) tr.compSettings = bytes.slice(p4, p4 + sz4.val);
                  p4 += sz4.val;
                }
              }
              p3 = end3;
            }
          }
          p2 = end2;
        }
      }
      pos = elEnd;
    }
    return tr;
  }

  function parseMkvInfo(bytes, start, end) {
    let timecodeScale = 1000000;
    let pos = start;
    while (pos < end) {
      const id = readVintId(bytes, pos); if (!id) break; pos += id.len;
      const sz = readVintSize(bytes, pos); if (!sz || sz.val < 0) break; pos += sz.len;
      if (id.val === 0x2AD7B1 && sz.val > 0 && sz.val <= 8) {
        timecodeScale = readUintBE(bytes, pos, sz.val) || 1000000;
      }
      pos += sz.val;
    }
    return { timecodeScale };
  }

  function parseMkvSeekHead(bytes, start, end) {
    const out = [];
    let pos = start;
    while (pos < end) {
      const id = readVintId(bytes, pos); if (!id) break; pos += id.len;
      const sz = readVintSize(bytes, pos); if (!sz || sz.val < 0) break; pos += sz.len;
      const elEnd = Math.min(end, pos + sz.val);
      if (id.val === 0x4DBB) {
        let p2 = pos;
        let seekId = 0, seekPos = -1;
        while (p2 < elEnd) {
          const i2 = readVintId(bytes, p2); if (!i2) break; p2 += i2.len;
          const s2 = readVintSize(bytes, p2); if (!s2 || s2.val < 0) break; p2 += s2.len;
          const e2 = Math.min(elEnd, p2 + s2.val);
          if (i2.val === 0x53AB && s2.val > 0 && s2.val <= 4) seekId = readUintBE(bytes, p2, s2.val);
          else if (i2.val === 0x53AC && s2.val > 0 && s2.val <= 8) seekPos = readUintBE(bytes, p2, s2.val);
          p2 = e2;
        }
        if (seekId > 0 && seekPos >= 0) out.push({ id: seekId, pos: seekPos });
      }
      pos = elEnd;
    }
    return out;
  }

  function parseMkvTracks(bytes, start, end) {
    const out = [];
    let pos = start;
    while (pos < end) {
      const id = readVintId(bytes, pos); if (!id) break; pos += id.len;
      const sz = readVintSize(bytes, pos); if (!sz || sz.val < 0) break; pos += sz.len;
      const elEnd = Math.min(end, pos + sz.val);
      if (id.val === 0xAE) {
        const tr = parseMkvTrackEntry(bytes, pos, elEnd);
        const cid = String(tr.codecId || '').trim().toUpperCase();
        tr.codecId = cid;
        if (tr.trackType === 0x11 && tr.trackNumber > 0) {
          tr.isText = TEXT_CODECS.has(cid);
          tr.isBitmap = BITMAP_CODECS.has(cid);
          tr.label = tr.name || tr.language || tr.codecId || ('Track ' + tr.trackNumber);
          out.push(tr);
        }
      }
      pos = elEnd;
    }
    return out;
  }

  function finalizeCueDurations(cues) {
    cues.sort((a, b) => a.start - b.start || a.end - b.end);
    for (let i = 0; i < cues.length; i++) {
      const c = cues[i];
      if (!c.end || c.end <= c.start) {
        const next = cues[i + 1];
        const maxEnd = c.start + DEFAULT_CUE_DURATION_MS;
        c.end = next && next.start > c.start + 150 ? Math.min(maxEnd, next.start - 20) : maxEnd;
      }
    }
    return cues;
  }

  async function decodeMkvBlockPayload(tr, rawBytes) {
    let data = rawBytes;
    if (tr.compAlgo === 3 && tr.compSettings && tr.compSettings.length) {
      const merged = new Uint8Array(tr.compSettings.length + data.length);
      merged.set(tr.compSettings, 0);
      merged.set(data, tr.compSettings.length);
      data = merged;
    } else if (tr.compAlgo === 0) {
      const inf = await maybeDecompressZlib(data);
      if (!inf) return '';
      data = inf;
    }
    return cleanTextPayload(tr.codecId, data);
  }

  async function extractMkv(reader, opts) {
    const o = opts || {};
    const signal = o.signal;
    const isCancelled = () => signal && signal.aborted;
    const buf = makeBufferedReader(reader, reader.kind === 'url' ? 1024 * 1024 : 512 * 1024);

    // 1. Validate EBML header & find Segment start
    const head = await buf.readBytes(0, 64);
    if (head.length < 4 || head[0] !== 0x1A || head[1] !== 0x45 || head[2] !== 0xDF || head[3] !== 0xA3) {
      return null;
    }
    let pos = 4;
    const hSz = readVintSize(head, pos);
    if (!hSz || hSz.val < 0) return null;
    pos += hSz.len + hSz.val;

    const segHdr = await buf.readBytes(pos, 16);
    const segId = readVintId(segHdr, 0);
    if (!segId || segId.val !== 0x18538067) return null;
    const segSz = readVintSize(segHdr, segId.len);
    if (!segSz) return null;
    const segDataStart = pos + segId.len + segSz.len;
    const segEnd = segSz.val >= 0 ? Math.min(reader.size, segDataStart + segSz.val) : reader.size;

    // 2. Scan top-level Segment children for Info + Tracks + SeekHead + first Cluster position
    let timecodeScale = 1000000;
    let infoFound = false;
    let tracks = [];
    let firstClusterPos = -1;
    let scanPos = segDataStart;
    const seekEntries = [];

    // Limit header search hops to stay fast
    for (let step = 0; step < 256 && scanPos < segEnd; step++) {
      if (isCancelled()) return null;
      const eh = await buf.readBytes(scanPos, 16);
      if (eh.length < 2) break;
      const id = readVintId(eh, 0);
      if (!id) break;
      const sz = readVintSize(eh, id.len);
      if (!sz) break;
      const dataStart = scanPos + id.len + sz.len;
      if (id.val === 0x1F43B675) {
        firstClusterPos = scanPos;
        break;
      }
      if (sz.val < 0) break;
      const nextPos = Math.min(segEnd, dataStart + sz.val);
      if (id.val === 0x114D9B74 && sz.val <= 256 * 1024) {
        const shBytes = await buf.readBytes(dataStart, sz.val);
        const list = parseMkvSeekHead(shBytes, 0, shBytes.length);
        for (const it of list) seekEntries.push(it);
      } else if (id.val === 0x1549A966 && sz.val <= 256 * 1024) {
        const infoBytes = await buf.readBytes(dataStart, sz.val);
        timecodeScale = parseMkvInfo(infoBytes, 0, infoBytes.length).timecodeScale;
        infoFound = true;
      } else if (id.val === 0x1654AE6B && sz.val <= 4 * 1024 * 1024) {
        const trBytes = await buf.readBytes(dataStart, sz.val);
        tracks = parseMkvTracks(trBytes, 0, trBytes.length);
      }
      scanPos = nextPos;
    }

    // Fallback: follow SeekHead pointers if Tracks or Info were written at the end of the file after Clusters
    // Some muxers put Info/Tracks after clusters without a SeekHead. For local/downloaded blobs
    // (or explicit full scan), walk top-level elements cheaply by skipping cluster bodies.
    if (!tracks.length && (reader.kind !== 'url' || o.fullScan)) {
      let p = segDataStart;
      for (let step = 0; step < 4096 && p < segEnd; step++) {
        if (isCancelled()) return null;
        const eh = await buf.readBytes(p, 16);
        if (eh.length < 2) break;
        const id = readVintId(eh, 0);
        if (!id) break;
        const sz = readVintSize(eh, id.len);
        if (!sz) break;
        const dataStart = p + id.len + sz.len;
        if (id.val === 0x1F43B675 && firstClusterPos < 0) firstClusterPos = p;
        if (sz.val < 0) break;
        if (id.val === 0x1549A966 && sz.val <= 256 * 1024) {
          const infoBytes = await reader.read(dataStart, sz.val);
          if (infoBytes.length) {
            timecodeScale = parseMkvInfo(infoBytes, 0, infoBytes.length).timecodeScale;
            infoFound = true;
          }
        } else if (id.val === 0x1654AE6B && sz.val <= 4 * 1024 * 1024) {
          const trBytes = await reader.read(dataStart, sz.val);
          tracks = parseMkvTracks(trBytes, 0, trBytes.length);
          if (tracks.length) break;
        }
        const next = dataStart + sz.val;
        if (next <= p) break;
        p = Math.min(segEnd, next);
      }
    }

    if ((!tracks.length || !infoFound) && seekEntries.length) {
      for (const se of seekEntries) {
        if (isCancelled()) return null;
        if (se.id !== 0x1654AE6B && se.id !== 0x1549A966) continue;
        if (se.id === 0x1654AE6B && tracks.length) continue;
        if (se.id === 0x1549A966 && infoFound) continue;
        const absPos = segDataStart + se.pos;
        if (absPos < segDataStart || absPos >= segEnd) continue;
        const hdr = await reader.read(absPos, 16);
        if (hdr.length < 4) continue;
        const id = readVintId(hdr, 0);
        const sz = id ? readVintSize(hdr, id.len) : null;
        if (!id || !sz || sz.val <= 0) continue;
        const dStart = absPos + id.len + sz.len;
        if (id.val === 0x1549A966 && sz.val <= 256 * 1024) {
          const infoBytes = await reader.read(dStart, sz.val);
          timecodeScale = parseMkvInfo(infoBytes, 0, infoBytes.length).timecodeScale;
          infoFound = true;
        } else if (id.val === 0x1654AE6B && sz.val <= 4 * 1024 * 1024) {
          const trBytes = await reader.read(dStart, sz.val);
          tracks = parseMkvTracks(trBytes, 0, trBytes.length);
        }
      }
    }

    if (!tracks.length) {
      return { format: 'mkv', tracks: [], cuesByTrack: {}, done: true };
    }

    const textTracks = tracks.filter(t => t.isText);
    const cuesByTrack = {};
    const trackMap = {};
    for (const t of textTracks) {
      cuesByTrack[t.trackNumber] = [];
      trackMap[t.trackNumber] = t;
    }

    if (!textTracks.length || firstClusterPos < 0) {
      return { format: 'mkv', tracks, cuesByTrack, done: true };
    }

    // 3. Notify UI immediately with discovered tracks before scanning clusters
    if (typeof o.onTracks === 'function') o.onTracks({ format: 'mkv', tracks, cuesByTrack });

    // For URLs over HTTP Range, cap scan to a reasonable budget unless requested full
    const maxBytes = (reader.kind === 'url' && !o.allowFullUrlScan) ? (80 * 1024 * 1024) : Infinity;
    const msScale = timecodeScale / 1000000;
    let cPos = firstClusterPos;
    let lastEmitAt = 0;
    let foundAny = 0;
    let partial = false;

    while (cPos < segEnd) {
      if (isCancelled()) return { format: 'mkv', tracks, cuesByTrack, done: false, cancelled: true };
      if (cPos - firstClusterPos > maxBytes) { partial = true; break; }

      const ch = await buf.readBytes(cPos, 16);
      if (ch.length < 2) break;
      const cid = readVintId(ch, 0);
      if (!cid) break;
      const csz = readVintSize(ch, cid.len);
      if (!csz) break;
      const cDataStart = cPos + cid.len + csz.len;
      const cEnd = csz.val >= 0 ? Math.min(segEnd, cDataStart + csz.val) : segEnd;

      if (cid.val !== 0x1F43B675) {
        if (csz.val < 0) break;
        cPos = cEnd;
        continue;
      }

      // Scan Cluster elements
      let clusterTc = 0;
      let p = cDataStart;
      while (p < cEnd) {
        if (isCancelled()) return { format: 'mkv', tracks, cuesByTrack, done: false, cancelled: true };
        const eh = await buf.readBytes(p, 24);
        if (eh.length < 2) break;
        const eid = readVintId(eh, 0);
        if (!eid) break;
        // Unknown-size Cluster ends when the next Cluster or top-level Segment element starts
        if (csz.val < 0 && (eid.val === 0x1F43B675 || eid.val === 0x1C53BB6B || eid.val === 0x1254C367)) {
          break;
        }
        const esz = readVintSize(eh, eid.len);
        if (!esz || esz.val < 0) break;
        const eStart = p + eid.len + esz.len;
        const eEnd = Math.min(cEnd, eStart + esz.val);

        if (eid.val === 0xE7 && esz.val > 0 && esz.val <= 8) {
          const tb = await buf.readBytes(eStart, esz.val);
          clusterTc = readUintBE(tb, 0, tb.length);
        } else if (eid.val === 0xA3 && esz.val >= 4) {
          // SimpleBlock: peek track number before reading payload!
          const peek = eh.length >= eid.len + esz.len + 4 ? eh.subarray(eid.len + esz.len) : await buf.readBytes(eStart, Math.min(12, esz.val));
          const tn = readVintSize(peek, 0);
          if (tn && trackMap[tn.val]) {
            const blk = await buf.readBytes(eStart, esz.val);
            if (blk.length >= tn.len + 3) {
              const rel = ((blk[tn.len] << 8) | blk[tn.len + 1]);
              const signedRel = rel >= 0x8000 ? rel - 0x10000 : rel;
              const startMs = Math.max(0, Math.round((clusterTc + signedRel) * msScale));
              const text = await decodeMkvBlockPayload(trackMap[tn.val], blk.subarray(tn.len + 3));
              if (text) {
                cuesByTrack[tn.val].push({ start: startMs, end: 0, text });
                foundAny++;
              }
            }
          }
        } else if (eid.val === 0xA0 && esz.val > 0 && esz.val <= 256 * 1024) {
          // BlockGroup: check if first few bytes are Block (0xA1) belonging to a subtitle track
          const peekLen = Math.min(20, esz.val);
          const peek = eh.length >= eid.len + esz.len + peekLen ? eh.subarray(eid.len + esz.len, eid.len + esz.len + peekLen) : await buf.readBytes(eStart, peekLen);
          const gId = readVintId(peek, 0);
          let maybeSub = true;
          if (gId && gId.val === 0xA1) {
            const gSz = readVintSize(peek, gId.len);
            if (gSz) {
              const tn = readVintSize(peek, gId.len + gSz.len);
              if (tn && !trackMap[tn.val]) maybeSub = false;
            }
          }
          if (maybeSub) {
            const grp = await buf.readBytes(eStart, esz.val);
            let gp = 0;
            let trackNum = -1, startMs = 0, durMs = 0, payload = null;
            while (gp < grp.length) {
              const bid = readVintId(grp, gp); if (!bid) break; gp += bid.len;
              const bsz = readVintSize(grp, gp); if (!bsz || bsz.val < 0) break; gp += bsz.len;
              const bEnd = Math.min(grp.length, gp + bsz.val);
              if (bid.val === 0xA1 && bsz.val >= 4) {
                const tn = readVintSize(grp, gp);
                if (tn && trackMap[tn.val] && gp + tn.len + 3 <= bEnd) {
                  trackNum = tn.val;
                  const rel = (grp[gp + tn.len] << 8) | grp[gp + tn.len + 1];
                  const signedRel = rel >= 0x8000 ? rel - 0x10000 : rel;
                  startMs = Math.max(0, Math.round((clusterTc + signedRel) * msScale));
                  payload = grp.subarray(gp + tn.len + 3, bEnd);
                }
              } else if (bid.val === 0x9B && bsz.val > 0 && bsz.val <= 8) {
                durMs = Math.round(readUintBE(grp, gp, bsz.val) * msScale);
              }
              gp = bEnd;
            }
            if (trackNum > 0 && payload) {
              const text = await decodeMkvBlockPayload(trackMap[trackNum], payload);
              if (text) {
                cuesByTrack[trackNum].push({ start: startMs, end: durMs > 0 ? startMs + durMs : 0, text });
                foundAny++;
              }
            }
          }
        }
        p = eEnd;
      }

      cPos = csz.val < 0 ? p : cEnd;

      const now = Date.now();
      if (typeof o.onProgress === 'function' && now - lastEmitAt > 350 && foundAny > 0) {
        lastEmitAt = now;
        for (const tn of Object.keys(cuesByTrack)) finalizeCueDurations(cuesByTrack[tn]);
        o.onProgress({
          format: 'mkv',
          tracks,
          cuesByTrack,
          progress: Math.min(1, (cPos - firstClusterPos) / Math.max(1, segEnd - firstClusterPos)),
          count: foundAny
        });
      }
    }

    for (const tn of Object.keys(cuesByTrack)) finalizeCueDurations(cuesByTrack[tn]);
    return { format: 'mkv', tracks, cuesByTrack, done: !partial, partial, count: foundAny };
  }

  // ---- MP4 / M4V / MOV parser (tx3g / mov_text / wvtt / text) ----
  function u32(bytes, off) {
    return ((bytes[off] << 24) >>> 0) + (bytes[off + 1] << 16) + (bytes[off + 2] << 8) + bytes[off + 3];
  }
  function u16(bytes, off) {
    return (bytes[off] << 8) | bytes[off + 1];
  }
  function u64(bytes, off) {
    return u32(bytes, off) * 4294967296 + u32(bytes, off + 4);
  }
  function boxType(bytes, off) {
    return String.fromCharCode(bytes[off], bytes[off + 1], bytes[off + 2], bytes[off + 3]);
  }
  function iterBoxes(bytes, start, end, fn) {
    let pos = start;
    while (pos + 8 <= end) {
      let size = u32(bytes, pos);
      const type = boxType(bytes, pos + 4);
      let hdr = 8;
      if (size === 1) {
        if (pos + 16 > end) break;
        size = u64(bytes, pos + 8);
        hdr = 16;
      } else if (size === 0) {
        size = end - pos;
      }
      if (size < hdr || pos + size > end + 16) break;
      const bEnd = Math.min(end, pos + size);
      fn(type, pos + hdr, bEnd, pos, bEnd - pos);
      pos = bEnd;
    }
  }
  function decodeMdhdLang(val) {
    const c1 = ((val >> 10) & 0x1F) + 0x60;
    const c2 = ((val >> 5) & 0x1F) + 0x60;
    const c3 = (val & 0x1F) + 0x60;
    if (c1 < 97 || c1 > 122 || c2 < 97 || c2 > 122 || c3 < 97 || c3 > 122) return '';
    const lang = String.fromCharCode(c1, c2, c3);
    return lang === 'und' ? '' : lang;
  }

  function parseMp4SampleText(codec, bytes) {
    if (!bytes || bytes.length < 2) return '';
    if (codec === 'tx3g' || codec === 'text') {
      const len = u16(bytes, 0);
      if (len === 0) return '';
      const slice = bytes.subarray(2, Math.min(bytes.length, 2 + len));
      return decodeUtf8(slice).replace(/\r\n?/g, '\n').replace(/<[^>]+>/g, '').trim();
    }
    if (codec === 'wvtt') {
      let text = '';
      iterBoxes(bytes, 0, bytes.length, (type, s, e) => {
        if (type === 'vttc') {
          iterBoxes(bytes, s, e, (t2, s2, e2) => {
            if (t2 === 'payl') {
              text = decodeUtf8(bytes.subarray(s2, e2)).replace(/\r\n?/g, '\n').replace(/<[^>]+>/g, '').trim();
            }
          });
        }
      });
      return text;
    }
    if (codec === 'stpp') {
      // TTML/XML subtitle sample: keep all <p> text, one paragraph per line.
      const xml = decodeUtf8(bytes);
      const paras = [];
      xml.replace(/<p\b[^>]*>([\s\S]*?)<\/p>/gi, (_m, inner) => {
        const t = String(inner || '')
          .replace(/<\s*br\s*\/?>/gi, '\n')
          .replace(/<[^>]+>/g, '')
          .replace(/[ \t]+\n/g, '\n')
          .trim();
        if (t) paras.push(t);
        return '';
      });
      if (paras.length) return paras.join('\n');
      const fallback = xml.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
      return fallback.length > 2 ? fallback : '';
    }
    return '';
  }

  function parseMp4SubtitleTrak(bytes, start, end, fallbackNum) {
    let trackId = fallbackNum;
    let handler = '';
    let timescale = 1000;
    let language = '';
    let name = '';
    let codec = '';
    let stts = [];
    let stsc = [];
    let sampleSizeFixed = 0;
    let sampleSizes = [];
    let sampleCount = 0;
    let chunkOffsets = [];

    iterBoxes(bytes, start, end, (type, s, e) => {
      if (type === 'tkhd') {
        const ver = bytes[s];
        const idOff = ver === 1 ? s + 20 : s + 12;
        if (idOff + 4 <= e) trackId = u32(bytes, idOff) || fallbackNum;
      } else if (type === 'udta') {
        iterBoxes(bytes, s, e, (t2, s2, e2) => {
          if (t2 === 'name') name = decodeUtf8(bytes.subarray(s2, e2)).trim();
        });
      } else if (type === 'mdia') {
        iterBoxes(bytes, s, e, (t2, s2, e2) => {
          if (t2 === 'mdhd') {
            const ver = bytes[s2];
            const tsOff = ver === 1 ? s2 + 20 : s2 + 12;
            const langOff = ver === 1 ? s2 + 32 : s2 + 20;
            if (tsOff + 4 <= e2) timescale = u32(bytes, tsOff) || 1000;
            if (langOff + 2 <= e2) language = decodeMdhdLang(u16(bytes, langOff));
          } else if (t2 === 'hdlr') {
            if (s2 + 12 <= e2) handler = boxType(bytes, s2 + 8);
          } else if (t2 === 'minf') {
            iterBoxes(bytes, s2, e2, (t3, s3, e3) => {
              if (t3 === 'stbl') {
                iterBoxes(bytes, s3, e3, (t4, s4, e4) => {
                  if (t4 === 'stsd' && s4 + 16 <= e4) {
                    codec = boxType(bytes, s4 + 12);
                  } else if (t4 === 'stts' && s4 + 8 <= e4) {
                    const cnt = u32(bytes, s4 + 4);
                    for (let i = 0; i < cnt && s4 + 8 + i * 8 + 8 <= e4; i++) {
                      stts.push({ count: u32(bytes, s4 + 8 + i * 8), delta: u32(bytes, s4 + 12 + i * 8) });
                    }
                  } else if (t4 === 'stsc' && s4 + 8 <= e4) {
                    const cnt = u32(bytes, s4 + 4);
                    for (let i = 0; i < cnt && s4 + 8 + i * 12 + 12 <= e4; i++) {
                      stsc.push({
                        firstChunk: u32(bytes, s4 + 8 + i * 12),
                        samplesPerChunk: u32(bytes, s4 + 12 + i * 12)
                      });
                    }
                  } else if (t4 === 'stsz' && s4 + 12 <= e4) {
                    sampleSizeFixed = u32(bytes, s4 + 4);
                    sampleCount = u32(bytes, s4 + 8);
                    if (sampleSizeFixed === 0) {
                      for (let i = 0; i < sampleCount && s4 + 12 + i * 4 + 4 <= e4; i++) {
                        sampleSizes.push(u32(bytes, s4 + 12 + i * 4));
                      }
                    }
                  } else if (t4 === 'stco' && s4 + 8 <= e4) {
                    const cnt = u32(bytes, s4 + 4);
                    for (let i = 0; i < cnt && s4 + 8 + i * 4 + 4 <= e4; i++) {
                      chunkOffsets.push(u32(bytes, s4 + 8 + i * 4));
                    }
                  } else if (t4 === 'co64' && s4 + 8 <= e4) {
                    const cnt = u32(bytes, s4 + 4);
                    for (let i = 0; i < cnt && s4 + 8 + i * 8 + 8 <= e4; i++) {
                      chunkOffsets.push(u64(bytes, s4 + 8 + i * 8));
                    }
                  }
                });
              }
            });
          }
        });
      }
    });

    if (handler !== 'sbtl' && handler !== 'text' && handler !== 'subt') return null;
    const supported = codec === 'tx3g' || codec === 'text' || codec === 'wvtt' || codec === 'stpp';

    // Build sample table (offset, size, startMs, endMs)
    const samples = [];
    if (supported && sampleCount > 0 && chunkOffsets.length > 0 && stsc.length > 0) {
      // Expand stts durations
      let t = 0;
      let sttsIdx = 0, sttsRem = stts[0] ? stts[0].count : 0;
      let sampleIdx = 0;
      for (let cIdx = 0; cIdx < chunkOffsets.length && sampleIdx < sampleCount; cIdx++) {
        const chunkNum = cIdx + 1;
        let spc = stsc[0].samplesPerChunk;
        for (let k = 0; k < stsc.length; k++) {
          if (chunkNum >= stsc[k].firstChunk) spc = stsc[k].samplesPerChunk;
          else break;
        }
        let off = chunkOffsets[cIdx];
        for (let j = 0; j < spc && sampleIdx < sampleCount; j++) {
          const sz = sampleSizeFixed || sampleSizes[sampleIdx] || 0;
          let dur = 0;
          if (sttsIdx < stts.length) {
            dur = stts[sttsIdx].delta;
            sttsRem--;
            if (sttsRem <= 0) {
              sttsIdx++;
              sttsRem = stts[sttsIdx] ? stts[sttsIdx].count : 0;
            }
          }
          const startMs = Math.round((t / timescale) * 1000);
          const endMs = Math.round(((t + dur) / timescale) * 1000);
          if (sz > 0) samples.push({ off, sz, startMs, endMs });
          off += sz;
          t += dur;
          sampleIdx++;
        }
      }
    }

    return {
      trackNumber: trackId,
      codecId: codec,
      language,
      name,
      label: name || language || codec || ('Track ' + trackId),
      isText: supported,
      isBitmap: !supported,
      samples
    };
  }

  async function extractMp4(reader, opts) {
    const o = opts || {};
    const signal = o.signal;
    const isCancelled = () => signal && signal.aborted;

    // 1. Find moov box (may be at start or end of file)
    let pos = 0;
    let moovBytes = null;
    for (let step = 0; step < 64 && pos + 8 <= reader.size; step++) {
      const hdr = await reader.read(pos, 16);
      if (hdr.length < 8) break;
      let size = u32(hdr, 0);
      const type = boxType(hdr, 4);
      let hLen = 8;
      if (size === 1) {
        if (hdr.length < 16) break;
        size = u64(hdr, 8);
        hLen = 16;
      } else if (size === 0) {
        size = reader.size - pos;
      }
      if (size < hLen) break;
      if (type === 'moov') {
        if (size > 32 * 1024 * 1024) return { format: 'mp4', tracks: [], cuesByTrack: {}, done: true };
        moovBytes = await reader.read(pos + hLen, size - hLen);
        break;
      }
      pos += size;
    }
    if (!moovBytes) return null;

    const rawTracks = [];
    let idx = 1;
    iterBoxes(moovBytes, 0, moovBytes.length, (type, s, e) => {
      if (type === 'trak') {
        const tr = parseMp4SubtitleTrak(moovBytes, s, e, idx++);
        if (tr) rawTracks.push(tr);
      }
    });

    const cuesByTrack = {};
    const tracks = rawTracks.map(t => ({
      trackNumber: t.trackNumber,
      codecId: t.codecId,
      language: t.language,
      name: t.name,
      label: t.label,
      isText: t.isText,
      isBitmap: t.isBitmap
    }));
    for (const t of rawTracks) {
      if (t.isText) cuesByTrack[t.trackNumber] = [];
    }

    if (typeof o.onTracks === 'function' && tracks.length) {
      o.onTracks({ format: 'mp4', tracks, cuesByTrack });
    }

    let count = 0;
    for (const tr of rawTracks) {
      if (!tr.isText || !tr.samples.length) continue;
      // Coalesce nearby samples into single reads (max 256 KB gap) for fast extraction
      const sorted = tr.samples.slice().sort((a, b) => a.off - b.off);
      let i = 0;
      while (i < sorted.length) {
        if (isCancelled()) return { format: 'mp4', tracks, cuesByTrack, done: false, cancelled: true };
        const startOff = sorted[i].off;
        let endOff = startOff + sorted[i].sz;
        let j = i + 1;
        while (j < sorted.length && sorted[j].off <= endOff + 262144 && (sorted[j].off + sorted[j].sz - startOff) <= 1024 * 1024) {
          endOff = Math.max(endOff, sorted[j].off + sorted[j].sz);
          j++;
        }
        const chunk = await reader.read(startOff, endOff - startOff);
        for (let k = i; k < j; k++) {
          const sp = sorted[k];
          const relStart = sp.off - startOff;
          if (relStart >= 0 && relStart + sp.sz <= chunk.length) {
            const text = parseMp4SampleText(tr.codecId, chunk.subarray(relStart, relStart + sp.sz));
            if (text) {
              cuesByTrack[tr.trackNumber].push({ start: sp.startMs, end: sp.endMs > sp.startMs ? sp.endMs : sp.startMs + 3000, text });
              count++;
            }
          }
        }
        i = j;
      }
      finalizeCueDurations(cuesByTrack[tr.trackNumber]);
    }
    return { format: 'mp4', tracks, cuesByTrack, done: true, count };
  }

  async function extractFromReader(reader, opts) {
    if (!reader || reader.size < 16) return null;
    const magic = await reader.read(0, 12);
    if (magic.length >= 4 && magic[0] === 0x1A && magic[1] === 0x45 && magic[2] === 0xDF && magic[3] === 0xA3) {
      return await extractMkv(reader, opts);
    }
    if (magic.length >= 8) {
      const ftyp = boxType(magic, 4);
      if (ftyp === 'ftyp' || ftyp === 'moov' || ftyp === 'mdat' || ftyp === 'wide' || ftyp === 'free') {
        return await extractMp4(reader, opts);
      }
    }
    return null;
  }

  async function extractFromFile(file, opts) {
    if (!file) return null;
    return await extractFromReader(makeFileReader(file), opts);
  }

  async function extractFromBuffer(buf, opts) {
    if (!buf) return null;
    return await extractFromReader(makeBufferReader(buf), opts);
  }

  async function extractFromUrl(url, opts) {
    if (!url || !/^(https?:\/\/|\/)/i.test(url)) return null;
    const diag = { reason: '', triedFullDownload: false };
    const reader = await makeUrlReader(url, opts, diag);
    if (reader) {
      try {
        const res = await extractFromReader(reader, opts);
        if (res && res.format) return res;
      } catch (err) {
        if (!diag.reason) diag.reason = err && err.name === 'AbortError' ? 'timeout' : 'read_failed';
        if (reader.kind === 'download') return { format: '', tracks: [], cuesByTrack: {}, done: true, count: 0, error: diag.reason };
      }
      if (reader.kind === 'download') return diag.reason ? { format: '', tracks: [], cuesByTrack: {}, done: true, count: 0, error: diag.reason } : null;
    }
    // Last resort when range reader failed or returned unrecognized data: plain GET without Range (only if not already attempted).
    if (!diag.triedFullDownload) {
      diag.triedFullDownload = true;
      const blob = await downloadFullBlob(url, opts);
      if (blob) {
        const res = await extractFromReader(makeFileReader(blob), opts);
        if (res && res.format) return res;
      }
    }
    return diag.reason ? { format: '', tracks: [], cuesByTrack: {}, done: true, count: 0, error: diag.reason } : null;
  }

  root.WMEmbeddedSubs = {
    extractFromFile,
    extractFromUrl,
    extractFromBuffer,
    cleanAssText,
    cleanTextPayload
  };
})(typeof window !== 'undefined' ? window : globalThis);
