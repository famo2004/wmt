/* Custom subtitle decoder/parser/renderer helpers (SRT + WebVTT, UTF-8 + Windows-1256).
   Shared by the Web PWA and the Windows client. No DOM dependencies: safe for Node tests. */
(function (root) {
  'use strict';

  function decodeBytes(input) {
    let bytes;
    if (input instanceof Uint8Array) bytes = input;
    else if (input instanceof ArrayBuffer) bytes = new Uint8Array(input);
    else if (ArrayBuffer.isView(input)) bytes = new Uint8Array(input.buffer, input.byteOffset, input.byteLength);
    else return String(input == null ? '' : input);
    // Strip UTF-8 BOM.
    if (bytes.length >= 3 && bytes[0] === 0xEF && bytes[1] === 0xBB && bytes[2] === 0xBF) bytes = bytes.subarray(3);
    // UTF-16 BOM support.
    if (bytes.length >= 2 && bytes[0] === 0xFF && bytes[1] === 0xFE) return new TextDecoder('utf-16le').decode(bytes.subarray(2));
    if (bytes.length >= 2 && bytes[0] === 0xFE && bytes[1] === 0xFF) return new TextDecoder('utf-16be').decode(bytes.subarray(2));
    // Strict UTF-8 first.
    try {
      return new TextDecoder('utf-8', { fatal: true }).decode(bytes);
    } catch (_) {}
    // Fallback: Windows-1256 (common for Persian/Arabic SRT files).
    try {
      return new TextDecoder('windows-1256').decode(bytes);
    } catch (_) {}
    return new TextDecoder('utf-8').decode(bytes);
  }

  function decodeEntities(s) {
    return s.replace(/&nbsp;/gi, ' ').replace(/&amp;/gi, '&').replace(/&lt;/gi, '<').replace(/&gt;/gi, '>').replace(/&quot;/gi, '"').replace(/&#39;/gi, "'");
  }

  function cleanCueText(text) {
    return decodeEntities(
      String(text || '')
        .replace(/\{\\[^}]*\}/g, '')
        .replace(/<\s*br\s*\/?>/gi, '\n')
        .replace(/<[^>]+>/g, '')
        .replace(/[ \t]+\n/g, '\n')
        .trim()
    );
  }

  function parseTime(raw) {
    const s = String(raw || '').trim().replace(',', '.');
    let m = s.match(/^(\d+):(\d{1,2}):(\d{1,2})(?:\.(\d{1,3}))?$/);
    if (m) {
      const ms = Number((m[4] || '0').padEnd(3, '0').slice(0, 3));
      return ((Number(m[1]) * 3600) + (Number(m[2]) * 60) + Number(m[3])) * 1000 + ms;
    }
    m = s.match(/^(\d{1,2}):(\d{1,2})(?:\.(\d{1,3}))?$/);
    if (m) {
      const ms = Number((m[3] || '0').padEnd(3, '0').slice(0, 3));
      return (Number(m[1]) * 60 + Number(m[2])) * 1000 + ms;
    }
    return null;
  }

  function parse(input) {
    let text = typeof input === 'string' ? input : decodeBytes(input);
    text = String(text || '').replace(/^\uFEFF/, '').replace(/\r\n?/g, '\n');
    const blocks = text.split(/\n{2,}/);
    const cues = [];
    for (const block of blocks) {
      if (!block || !block.trim()) continue;
      const lines = block.split('\n');
      let timeIdx = -1;
      for (let i = 0; i < lines.length; i++) {
        if (lines[i].includes('-->')) { timeIdx = i; break; }
      }
      if (timeIdx < 0) continue;
      const tm = lines[timeIdx].match(/^\s*([0-9:.,]+)\s*-->\s*([0-9:.,]+)/);
      if (!tm) continue;
      const start = parseTime(tm[1]);
      let end = parseTime(tm[2]);
      if (start == null || end == null) continue;
      if (end < start) end = start;
      const body = cleanCueText(lines.slice(timeIdx + 1).join('\n'));
      if (!body) continue;
      cues.push({ start, end, text: body });
    }
    cues.sort((a, b) => a.start - b.start || a.end - b.end);
    return cues;
  }

  /* Binary search for the active cue at timeMs. Overlapping cues: returns the one with the latest start. */
  function findCue(cues, timeMs) {
    if (!cues || !cues.length) return null;
    let lo = 0, hi = cues.length - 1, best = -1;
    while (lo <= hi) {
      const mid = (lo + hi) >> 1;
      if (cues[mid].start <= timeMs) { best = mid; lo = mid + 1; }
      else hi = mid - 1;
    }
    for (let i = best; i >= 0; i--) {
      if (timeMs < cues[i].start) break;
      if (timeMs <= cues[i].end) return cues[i];
      // Allow a few overlapping earlier cues without scanning the whole file.
      if (best - i > 16) break;
    }
    return null;
  }

  /* Lyrics normalizer: Arabic y/k -> Persian, strip control chars, cap 50 KB. */
  function normalizeLyrics(raw) {
    let s = String(raw == null ? '' : raw)
      .replace(/\u064A/g, '\u06CC')
      .replace(/\u0643/g, '\u06A9')
      .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '')
      .replace(/\r\n?/g, '\n');
    if (s.length > 50000) s = s.slice(0, 50000);
    while (new TextEncoder().encode(s).length > 50 * 1024) s = s.slice(0, -64);
    return s;
  }
  root.WMSubtitles = { decodeBytes, parse, parseSRT: parse, parseTime, findCue, cleanCueText, normalizeLyrics };
})(typeof window !== 'undefined' ? window : globalThis);
