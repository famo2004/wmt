/* WMT shared pure logic (canonical copy: shared/wmt-core.js).
 * Used by web/core.js, desktop/renderer/core.js and unit tests. No DOM / Node APIs inside. */
(function (root, factory) {
  var api = factory();
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  root.WMTCore = api;
}(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  var LIMITS = Object.freeze({
    MAX_TRACKS: 10, MAX_TITLE: 120, MAX_ARTIST: 80, MAX_URL: 2048,
    MAX_LYRICS: 60000, MAX_QUEUE_MSG: 262144, MAX_COVER_B64: 16000
  });
  var REPEAT = Object.freeze({ OFF: 0, ALL: 1, ONE: 2 });
  var KINDS = Object.freeze(['url', 'both', 'up']);

  function cleanLine(value, max) {
    return String(value == null ? '' : value).replace(/[\u0000-\u001f\u007f]+/g, ' ').trim().slice(0, max);
  }

  function normalizeFp(name, size, durMs) {
    var raw = String(name == null ? '' : name).trim().replace(/\\/g, '/').split('/').pop() || '';
    raw = raw.replace(/\.[a-z0-9]{1,8}$/i, '');
    var norm = raw.normalize ? raw.normalize('NFKC') : raw;
    norm = norm.toLowerCase().replace(/[\s_.\-]+/g, ' ').trim();
    return {
      name: norm.slice(0, LIMITS.MAX_TITLE),
      size: Math.max(0, Math.floor(Number(size) || 0)),
      durMs: Math.max(0, Math.round(Number(durMs) || 0))
    };
  }

  function sameFingerprint(a, b) {
    if (!a || !b) return false;
    if (!a.name || a.name !== b.name || a.size !== b.size) return false;
    if (a.durMs > 0 && b.durMs > 0) return Math.abs(a.durMs - b.durMs) <= 1500;
    return true;
  }

  /** Validate http(s) links. Web clients require https (http is rejected with a suggestion). */
  function validateLink(raw, opts) {
    opts = opts || {};
    var text = String(raw == null ? '' : raw).trim();
    if (!text) return { ok: false, reason: 'empty' };
    if (text.length > LIMITS.MAX_URL) return { ok: false, reason: 'too_long' };
    var u;
    try { u = new URL(text); } catch (_) { return { ok: false, reason: 'invalid' }; }
    if (u.protocol !== 'http:' && u.protocol !== 'https:') return { ok: false, reason: 'scheme' };
    if (opts.web && u.protocol === 'http:') {
      var upgraded = 'https:' + text.slice('http:'.length);
      try { new URL(upgraded); } catch (_) { return { ok: false, reason: 'https' }; }
      return { ok: false, reason: 'https', suggestion: upgraded };
    }
    return { ok: true, url: u.href };
  }

  function sanitizeLyrics(raw) {
    var text = String(raw == null ? '' : raw).replace(/^\uFEFF/, '').replace(/\r\n?/g, '\n');
    text = text.replace(/[ \t]+\n/g, '\n').replace(/\n{3,}/g, '\n\n').trim();
    return text.slice(0, LIMITS.MAX_LYRICS);
  }

  function sanitizeTrack(raw, opts) {
    opts = opts || {};
    if (!raw || typeof raw !== 'object') return null;
    var id = cleanLine(raw.id, 40);
    if (!id) return null;
    var kind = KINDS.indexOf(raw.kind) >= 0 ? raw.kind : 'url';
    var title = cleanLine(raw.title, LIMITS.MAX_TITLE) || 'موزیک';
    var artist = cleanLine(raw.artist, LIMITS.MAX_ARTIST);
    var uploader = cleanLine(raw.uploader || raw.by, 60);
    var durMs = Math.max(0, Math.round(Number(raw.durMs) || 0));
    var url = '';
    var fp = null;
    if (kind === 'url') {
      var link = validateLink(raw.url, { web: !!opts.web });
      if (!link.ok) return null;
      url = link.url;
    } else if (kind === 'both') {
      var srcFp = raw.fp || {};
      fp = normalizeFp(srcFp.name != null ? srcFp.name : title, srcFp.size, srcFp.durMs != null ? srcFp.durMs : durMs);
      if (!fp.name || fp.size <= 0) return null;
      durMs = fp.durMs || durMs;
    } else {
      var up = validateLink(raw.url, { web: !!opts.web });
      if (!up.ok) return null;
      url = up.url;
    }
    var out = { id: id, kind: kind, title: title, artist: artist, url: url, uploader: uploader, durMs: durMs };
    if (fp) out.fp = fp;
    if (typeof raw.coverB64 === 'string' && raw.coverB64.length <= LIMITS.MAX_COVER_B64) out.coverB64 = raw.coverB64;
    if (opts.web && kind === 'up') return null;
    return out;
  }

  function cloneState(state) {
    var s = state && typeof state === 'object' ? state : {};
    return {
      rev: Math.max(0, Math.floor(Number(s.rev) || 0)),
      tracks: Array.isArray(s.tracks) ? s.tracks.map(function (t) { return sanitizeTrack(t, { web: false }); }).filter(Boolean).slice(0, LIMITS.MAX_TRACKS) : [],
      cur: cleanLine(s.cur, 40),
      repeat: [0, 1, 2].indexOf(Number(s.repeat)) >= 0 ? Number(s.repeat) : 0
    };
  }

  function publicQueue(state) {
    return cloneState(state);
  }

  function sameTrack(a, b) {
    if (a.kind !== b.kind) return false;
    if (a.kind === 'both') return sameFingerprint(a.fp, b.fp);
    return a.url === b.url;
  }

  function nextIndex(tracks, cur, delta) {
    if (!tracks.length) return -1;
    var i = tracks.findIndex(function (t) { return t.id === cur; });
    if (i < 0) return delta >= 0 ? 0 : tracks.length - 1;
    return (i + delta + tracks.length) % tracks.length;
  }

  /** Decide what happens when the current track ends, following repeat mode. */
  function onTrackEnded(state) {
    var s = cloneState(state);
    if (!s.tracks.length || !s.cur) return { action: 'stop', trackId: '' };
    if (s.repeat === REPEAT.ONE) return { action: 'replay', trackId: s.cur };
    var i = s.tracks.findIndex(function (t) { return t.id === s.cur; });
    if (i < 0) return { action: 'stop', trackId: '' };
    if (i + 1 < s.tracks.length) return { action: 'play', trackId: s.tracks[i + 1].id };
    if (s.repeat === REPEAT.ALL) return { action: 'play', trackId: s.tracks[0].id };
    return { action: 'stop', trackId: '' };
  }

  function nack(state, reqId, reason) {
    return { ok: false, state: cloneState(state), broadcast: null, nack: { t: 'music_nack', reqId: reqId || '', reason: reason } };
  }

  /** Single-writer queue reducer. Runs only on the room master; followers never mutate state directly. */
  function reduceQueue(stateIn, req, ctx) {
    var base = cloneState(stateIn);
    ctx = ctx || {};
    req = req && typeof req === 'object' ? req : {};
    if (!ctx.isMaster) return nack(base, req.reqId, 'not_master');
    var reqId = cleanLine(req.reqId, 48);
    if (Array.isArray(ctx.seenReqIds) && reqId && ctx.seenReqIds.indexOf(reqId) >= 0) return nack(base, reqId, 'duplicate');
    if (req.baseRev != null && Number(req.baseRev) !== base.rev) return nack(base, reqId, 'stale');
    var by = cleanLine(ctx.from, 60) || cleanLine(req.by, 60);
    var op = String(req.op || '');
    var next = cloneState(base);
    var changed = true;
    var reason = op;
    var pause = false;

    if (op === 'add') {
      var incoming = Array.isArray(req.tracks) ? req.tracks.slice(0, LIMITS.MAX_TRACKS) : [];
      var cleaned = incoming.map(function (t) { return sanitizeTrack(t, { web: !!ctx.web }); }).filter(Boolean);
      if (!cleaned.length) return nack(base, reqId, 'invalid');
      var added = [];
      for (var i = 0; i < cleaned.length; i++) {
        var t = cleaned[i];
        t.uploader = t.uploader || by;
        if (next.tracks.some(function (x) { return x.id === t.id || sameTrack(x, t); })) continue;
        added.push(t);
      }
      if (!added.length) return nack(base, reqId, 'duplicate');
      if (next.tracks.length + added.length > LIMITS.MAX_TRACKS) return nack(base, reqId, 'full');
      next.tracks = next.tracks.concat(added);
      if (!next.cur) next.cur = next.tracks[0].id;
      var addCur = cleanLine(req.cur, 40);
      if (addCur && next.tracks.some(function (x) { return x.id === addCur; })) next.cur = addCur;
    } else if (op === 'remove') {
      var ids = Array.isArray(req.ids) ? req.ids.map(function (id) { return cleanLine(id, 40); }).filter(Boolean) : [];
      if (!ids.length) return nack(base, reqId, 'invalid');
      var before = next.tracks;
      next.tracks = before.filter(function (t) { return ids.indexOf(t.id) < 0; });
      if (next.tracks.length === before.length) return nack(base, reqId, 'missing');
      if (ids.indexOf(next.cur) >= 0) {
        if (next.tracks.length) {
          var oldIdx = before.findIndex(function (t) { return t.id === base.cur; });
          next.cur = next.tracks[Math.min(Math.max(oldIdx, 0), next.tracks.length - 1)].id;
        } else next.cur = '';
        pause = true; reason = 'current_removed';
      }
    } else if (op === 'replace_all') {
      var all = Array.isArray(req.tracks) ? req.tracks : [];
      if (all.length > LIMITS.MAX_TRACKS) return nack(base, reqId, 'full');
      var cleanAll = all.map(function (t) { return sanitizeTrack(t, { web: !!ctx.web }); }).filter(Boolean);
      if (cleanAll.length !== all.length) return nack(base, reqId, 'invalid');
      if (cleanAll.length > LIMITS.MAX_TRACKS) return nack(base, reqId, 'full');
      next.tracks = cleanAll.filter(function (t, idx) { return cleanAll.findIndex(function (o) { return o.id === t.id; }) === idx; });
      if (!next.tracks.length) next.cur = '';
      else if (!next.tracks.some(function (t) { return t.id === next.cur; })) next.cur = next.tracks[0].id;
      pause = true; reason = 'replaced';
    } else if (op === 'set_current') {
      var cid = cleanLine(req.cur, 40);
      if (!next.tracks.some(function (t) { return t.id === cid; })) return nack(base, reqId, 'missing');
      next.cur = cid; reason = 'select';
    } else if (op === 'set_repeat') {
      var r = Number(req.repeat);
      if ([0, 1, 2].indexOf(r) < 0) return nack(base, reqId, 'invalid');
      next.repeat = r;
    } else if (op === 'noop') {
      changed = false;
    } else {
      return nack(base, reqId, 'unsupported');
    }
    if (!changed) return { ok: true, state: base, broadcast: null, nack: null, pause: false, reason: 'noop' };
    next.rev = base.rev + 1;
    var broadcast = {
      t: 'music_q', rev: next.rev, tracks: next.tracks, cur: next.cur, repeat: next.repeat,
      reqId: reqId, by: by, reason: reason
    };
    try {
      if (JSON.stringify(broadcast).length > LIMITS.MAX_QUEUE_MSG) return nack(base, reqId, 'too_large');
    } catch (_) { return nack(base, reqId, 'too_large'); }
    return { ok: true, state: next, broadcast: broadcast, nack: null, pause: pause, reason: reason };
  }

  /** Apply a master broadcast. Followers ignore stale/duplicate revisions and sanitize every field. */
  function applyQueueBroadcast(stateIn, msg, opts) {
    opts = opts || {};
    if (!msg || msg.t !== 'music_q') return { applied: false, state: cloneState(stateIn), reason: 'type' };
    var base = cloneState(stateIn);
    var rev = Math.floor(Number(msg.rev) || 0);
    if (rev <= base.rev) return { applied: false, state: base, reason: 'stale' };
    var tracks = Array.isArray(msg.tracks) ? msg.tracks.map(function (t) { return sanitizeTrack(t, { web: !!opts.web }); }).filter(Boolean).slice(0, LIMITS.MAX_TRACKS) : [];
    var cur = cleanLine(msg.cur, 40);
    if (cur && !tracks.some(function (t) { return t.id === cur; })) cur = tracks.length ? tracks[0].id : '';
    var repeat = [0, 1, 2].indexOf(Number(msg.repeat)) >= 0 ? Number(msg.repeat) : 0;
    return {
      applied: true, reason: 'ok', state: { rev: rev, tracks: tracks, cur: cur, repeat: repeat },
      pause: !!opts.pause || msg.reason === 'current_removed' || msg.reason === 'replaced', by: cleanLine(msg.by, 60)
    };
  }

  // ------------------------------------------------------------ shared sync clock helpers
  function estimateClockOffset(sentLocalMs, remoteTs, echoTs, recvLocalMs) {
    var rtt = Math.max(0, Number(recvLocalMs) - Number(sentLocalMs));
    var localAtRemote = Number(echoTs) + rtt / 2;
    return Math.round(Number(remoteTs) - localAtRemote);
  }

  /** Convert a master timestamped tick into a target position at local receive time. */
  function tickTarget(pos, playing, at, now, clockOffsetMs, latencyMs) {
    var base = Math.max(0, Number(pos) || 0);
    if (!playing) return base;
    var offset = Number(clockOffsetMs) || 0; // remote clock - local clock
    var elapsed = Number(now) - (Number(at) - offset);
    if (!isFinite(elapsed) || elapsed < 0) elapsed = 0;
    if (elapsed > 10000) elapsed = 10000;
    return Math.round(base + elapsed + Math.max(0, Number(latencyMs) || 0));
  }

  /**
   * Decide how a follower should react to a sync/tick target.
   * Returns seek / rate / none; rate is clamped to 0.92..1.08.
   */
  function decideSync(p) {
    p = p || {};
    var playing = !!p.playing;
    var lan = !!p.lan;
    var target = Math.max(0, Math.round(Number(p.target) || 0));
    var current = Math.max(0, Math.round(Number(p.current) || 0));
    var ready = !!p.ready;
    if (p.playWhenReady !== playing) return { action: 'seek', target: target, rate: 1, reason: 'state' };
    if (!playing || !ready) return { action: 'none', target: target, rate: 1, reason: ready ? 'paused' : 'buffering' };
    var diff = target - current;
    var absDiff = Math.abs(diff);
    // Online guests can lag behind while their connection buffers; seeking every second
    // reconnects the stream and causes cuts. Use slow speed correction and seek only on big drift.
    var seekThreshold = lan ? 700 : 3500;
    var seekCooldown = lan ? 2500 : 12000;
    var rateStart = lan ? 80 : 300;
    if (absDiff > seekThreshold) {
      if (Number(p.sinceRemoteSeek) > seekCooldown) return { action: 'seek', target: target, rate: 1, reason: 'drift' };
      return { action: 'none', target: target, rate: 1, reason: 'cooldown' };
    }
    if (absDiff > rateStart) {
      var rate = Math.max(0.92, Math.min(1.08, 1 + diff / 4500));
      return { action: 'rate', target: target, rate: Math.round(rate * 1000) / 1000, reason: 'smooth' };
    }
    return { action: 'none', target: target, rate: 1, reason: 'close' };
  }

  return {
    LIMITS: LIMITS, REPEAT: REPEAT, KINDS: KINDS,
    normalizeFp: normalizeFp, sameFingerprint: sameFingerprint, validateLink: validateLink,
    sanitizeLyrics: sanitizeLyrics, sanitizeTrack: sanitizeTrack, cloneState: cloneState,
    publicQueue: publicQueue, nextIndex: nextIndex, onTrackEnded: onTrackEnded,
    reduceQueue: reduceQueue, applyQueueBroadcast: applyQueueBroadcast,
    estimateClockOffset: estimateClockOffset, tickTarget: tickTarget, decideSync: decideSync
  };
}));
