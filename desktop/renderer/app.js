/* WMT desktop renderer: home, room (sync + chat + subtitles + library), support. */
(function () {
  'use strict';

  // Desktop themes: 6 color themes + Dark/Light + Auto.
  const WMT_THEMES = [
    { id: 'purple', name: 'بنفش' },
    { id: 'green', name: 'سبز' },
    { id: 'orange', name: 'نارنجی' },
    { id: 'pink', name: 'صورتی' },
    { id: 'blue', name: 'آبی' },
    { id: 'yellow', name: 'زرد' },
    { id: 'navy', name: 'سرمه‌ای' },
    { id: 'dark', name: 'تیره' },
    { id: 'light', name: 'روشن' },
    { id: 'auto', name: 'خودکار (هماهنگ با سیستم)' }
  ];
  const THEME_IDS = WMT_THEMES.map(t => t.id);
  function migrateThemeId(id) {
    if (id === 'logo-dark') return 'dark';
    if (id === 'logo-light') return 'light';
    return THEME_IDS.indexOf(id) >= 0 ? id : 'purple';
  }
  function applyTheme(id) {
    id = migrateThemeId(id);
    const systemLight = !!(window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches);
    const resolved = id === 'auto' ? (systemLight ? 'light' : 'dark') : id;
    const theme = WMT_THEMES.find(t => t.id === resolved) || WMT_THEMES[0];
    document.documentElement.setAttribute('data-theme', theme.id);
    document.documentElement.setAttribute('data-mode', theme.id === 'light' ? 'light' : 'dark');
    const sel = $('theme-select');
    if (sel) sel.value = id;
    try { localStorage.setItem('wmt_theme_v2', id); } catch (_) {}
  }
  function initThemes() {
    const sel = $('theme-select');
    if (sel && !sel.options.length) {
      for (const t of WMT_THEMES) {
        const o = document.createElement('option');
        o.value = t.id; o.textContent = t.name;
        sel.appendChild(o);
      }
      sel.addEventListener('change', () => applyTheme(sel.value));
    }
    let saved = 'purple';
    try { saved = localStorage.getItem('wmt_theme_v2') || migrateThemeId(localStorage.getItem('wmt_theme') || 'purple'); } catch (_) {}
    saved = migrateThemeId(saved);
    try { localStorage.setItem('wmt_theme_v2', saved); localStorage.removeItem('wmt_theme'); } catch (_) {}
    applyTheme(saved);
    if (window.matchMedia) {
      try { window.matchMedia('(prefers-color-scheme: light)').addEventListener('change', () => { if ((localStorage.getItem('wmt_theme_v2') || 'purple') === 'auto') applyTheme('auto'); }); } catch (_) {}
    }
  }
  const $ = (id) => document.getElementById(id);
  const wmt = window.wmt;
  const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const video = $('video');

  const state = {
    screen: 'home',
    name: localStorage.getItem('wmt_name') || '',
    roomCode: '',
    isHost: false,
    clientId: (typeof sessionStorage !== 'undefined' && sessionStorage.getItem('wmt_client_id')) || newClientId(),
    conn: 'disconnected',
    transportReady: false,
    everReady: false,
    peers: new Map(),
    blocked: new Set(),
    source: null,
    pendingMusic: false,
    playUri: '',
    loaded: false,
    sleepHold: false,
    remoteSubText: '',
    remoteSubUntil: 0,
    loadedKey: '',
    messages: [],
    unread: 0,
    drawerOpen: false,
    drawerTab: 'chat',
    typingLocal: false,
    lastTypingSent: 0,
    lastLocalAction: 0,
    lastRemoteSeek: 0,
    lastHelloAt: 0,
    lastTickAt: 0,
    library: [],
    externalSub: null,
    subtitlesOff: false,
    controlsVisible: true,
    controlsTimer: null,
    focusMode: false,
    brightness: 1,
    supportMessages: loadSupport(),
    pendingSeek: null,
    pendingRoomPlay: null,
    videoProgressKey: '',
    videoResumeMs: 0,
    videoResumeDone: true,
    lastProgressSave: 0,
    bothLocal: false,
    localCopyUrl: '',
    localCopyName: '',
    subSize: Number(localStorage.getItem('wmt_sub_size') || 20),
    subBg: localStorage.getItem('wmt_sub_bg') || 'rgba(0,0,0,1)',
    subOpacity: Number(localStorage.getItem('wmt_sub_opacity') || 0.8),
    subColor: localStorage.getItem('wmt_sub_color') || '#ffffff',
    subBold: localStorage.getItem('wmt_sub_bold') === '1',
    subOffset: Number(localStorage.getItem('wmt_sub_offset') || 0),
    homeTab: 'watch',
    sharing: false,
    shareStream: null,
    shareTimer: null,
    shareVideo: null,
    remoteShareFrom: '',
    hostId: '',
    mediaKind: 'video',
    musicTracks: [],
    currentTrackId: '',
    musicQueue: { rev: 0, tracks: [], cur: '', repeat: 0 },
    musicLocalFiles: {},
    audioPool: [],
    musicSeenReqs: new Set(),
    musicReqSeq: 0,
    clockOffsetMs: 0,
    helloSentTs: new Set(),
    lyricsText: '',
    lyricsTitle: '',
    localCopyUrl: '',
    localCopyName: '',
    minimized: false
  };
  try { sessionStorage.setItem('wmt_client_id', state.clientId); } catch (_) {}

  function newClientId() {
    const r = new Uint8Array(10);
    crypto.getRandomValues(r);
    return 'hp' + Array.from(r).map(b => b.toString(16).padStart(2, '0')).join('').slice(0, 20);
  }
  function generateCode() {
    const r = new Uint32Array(8);
    crypto.getRandomValues(r);
    let s = '';
    for (let i = 0; i < 8; i++) s += ALPHABET[r[i] % ALPHABET.length];
    return s;
  }
  function normalizeCode(input) {
    return String(input || '').toUpperCase().split('').filter(c => ALPHABET.includes(c)).join('');
  }
  function prettyCode(code) {
    const c = normalizeCode(code);
    return c.length === 8 ? c.slice(0, 4) + '-' + c.slice(4) : c;
  }
  function fmtTime(ms) {
    ms = Math.max(0, Math.floor(Number(ms) || 0));
    const t = Math.floor(ms / 1000);
    const h = Math.floor(t / 3600), m = Math.floor((t % 3600) / 60), s = t % 60;
    const p = (x) => String(x).padStart(2, '0');
    return h > 0 ? `${h}:${p(m)}:${p(s)}` : `${p(m)}:${p(s)}`;
  }
  function parseTime(str) {
    const n = String(str || '').trim()
      .replace(/[۰-۹]/g, d => String('۰۱۲۳۴۵۶۷۸۹'.indexOf(d)))
      .replace(/[٠-٩]/g, d => String('٠١٢٣٤٥٦٧٨٩'.indexOf(d)));
    if (!n) return null;
    const parts = n.split(':');
    if (parts.length > 3) return null;
    const nums = [];
    for (const p of parts) {
      const s = p.trim();
      if (!/^\d+$/.test(s)) return null;
      nums.push(Number(s));
    }
    if (nums.length === 1) return nums[0] * 1000;
    if (nums.length === 2) return nums[1] < 60 ? (nums[0] * 60 + nums[1]) * 1000 : null;
    return (nums[1] < 60 && nums[2] < 60) ? (nums[0] * 3600 + nums[1] * 60 + nums[2]) * 1000 : null;
  }
  function toast(text) {
    const el = $('toast');
    el.textContent = text;
    el.classList.remove('hidden');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.classList.add('hidden'), 2600);
  }
  function showScreen(name) {
    state.screen = name;
    for (const id of ['home', 'support', 'room']) {
      $('screen-' + id).classList.toggle('active', id === name);
    }
  }
  function showModal(id, on) { $(id).classList.toggle('hidden', !on); }

  // ---------------------------------------------------------------- video helpers
  let hls = null;
  function destroyHls() { if (hls) { try { hls.destroy(); } catch (_) {} hls = null; } }
  function currentPosMs() { return state.loaded ? Math.round((video.currentTime || 0) * 1000) : 0; }
  function durationMs() { return state.loaded && isFinite(video.duration) ? Math.round(video.duration * 1000) : 0; }
  function wantsPlaying() { return state.loaded && !video.paused && !video.ended; }
  function playVideo() { const p = video.play(); if (p && p.catch) p.catch(() => {}); }
  function pauseVideo() { video.pause(); }
  let wakeLock = null;
  function syncWakeLock(active) {
    try {
      if (!('wakeLock' in navigator)) return;
      if (active && !wakeLock) {
        navigator.wakeLock.request('screen').then((lock) => {
          wakeLock = lock;
          try { lock.addEventListener('release', () => { wakeLock = null; if (wantsPlaying()) setTimeout(() => syncWakeLock(true), 200); }); } catch (_) {}
        }).catch(() => {});
      } else if (!active && wakeLock) {
        const lock = wakeLock; wakeLock = null;
        try { lock.release().catch(() => {}); } catch (_) {}
      }
    } catch (_) {}
  }
  let sleepTimerId = null;
  let sleepTimerEnd = 0;
  function updateSleepUi() {
    const btn = $('btn-sleep');
    if (!btn) return;
    btn.classList.toggle('on', !!sleepTimerId);
    btn.title = sleepTimerId ? ('تایمر خواب تا ' + new Date(sleepTimerEnd).toLocaleTimeString('fa-IR', { hour: '2-digit', minute: '2-digit' })) : 'تایمر خواب';
  }
  function setSleepTimer(minutes) {
    clearTimeout(sleepTimerId);
    sleepTimerId = null;
    sleepTimerEnd = 0;
    if (minutes > 0) {
      const ms = minutes * 60_000;
      sleepTimerEnd = Date.now() + ms;
      sleepTimerId = setTimeout(() => {
        sleepTimerId = null;
        sleepTimerEnd = 0;
        state.sleepHold = true;
        const pos = currentPosMs();
        pauseVideo();
        try { if (typeof isMaster === 'function' && isMaster() && typeof broadcastSync === 'function') broadcastSync(pos, false, false); } catch (_) {}
        updateSleepUi();
        toast('تایمر خواب تمام شد');
      }, ms);
    } else {
      state.sleepHold = false;
    }
    updateSleepUi();
    if (typeof showModal === 'function') showModal('dialog-sleep', false);
  }
  function seekVideo(ms) {
    if (!state.loaded) return;
    const dur = durationMs();
    let t = Math.max(0, Math.round(ms));
    if (dur > 0) t = Math.min(t, dur);
    try { video.currentTime = t / 1000; } catch (_) {}
  }
  const PROGRESS_STORE_KEY = 'wmt_video_progress_v1';
  function readProgressMap() {
    try {
      const m = JSON.parse(localStorage.getItem(PROGRESS_STORE_KEY) || '{}');
      return m && typeof m === 'object' ? m : {};
    } catch (_) { return {}; }
  }
  function progressKeyForSource(src, url) {
    if (!src || state.mediaKind === 'music') return '';
    const kind = String(src.kind || 'url');
    if (kind === 'both' || kind === 'lan') {
      const localName = state.localCopyName || src.title || '';
      const fpSize = src.fp && src.fp.size ? src.fp.size : 0;
      return localName ? ('local:' + localName + ':' + fpSize) : '';
    }
    const raw = String(src.url || url || '').slice(0, 900);
    return raw ? ('url:' + raw) : '';
  }
  function getResumeMs(key) {
    if (!key) return 0;
    const p = readProgressMap()[key];
    if (!p) return 0;
    const pos = Number(p.p) || 0;
    const dur = Number(p.d) || 0;
    if (pos < 1500 || dur <= 0 || pos >= dur - 3000 || (pos / dur) >= 0.95) return 0;
    return Math.round(pos);
  }
  function saveVideoProgressNow(completed) {
    if (state.mediaKind === 'music' || !state.loaded || !state.videoProgressKey) return;
    const dur = durationMs();
    if (!(dur > 0)) return;
    const pos = (completed || video.ended) ? dur : currentPosMs();
    if (pos <= 0 && !completed) return;
    const map = readProgressMap();
    map[state.videoProgressKey] = { p: Math.max(0, Math.min(dur, Math.round(pos))), d: dur, t: Date.now() };
    const keys = Object.keys(map);
    if (keys.length > 60) {
      keys.sort((a, b) => (Number(map[a].t) || 0) - (Number(map[b].t) || 0))
        .slice(0, keys.length - 60).forEach(k => { delete map[k]; });
    }
    try { localStorage.setItem(PROGRESS_STORE_KEY, JSON.stringify(map)); } catch (_) {}
    state.lastProgressSave = Date.now();
  }
  function applyPendingVideoResume() {
    if (state.videoResumeDone || !state.loaded || state.mediaKind === 'music') return;
    if (!isMaster()) { state.videoResumeDone = true; return; }
    state.videoResumeDone = true;
    const ms = Number(state.videoResumeMs) || 0;
    state.videoResumeMs = 0;
    if (ms > 0) {
      seekVideo(ms);
      state.lastLocalAction = Date.now();
      if (wantsPlaying()) broadcastSync(ms, true, true);
    }
  }
  function applyRoomPlayback(pos, playing) {
    if (!state.loaded) return;
    const target = Math.max(0, Number(pos) || 0);
    if (video.readyState >= 1) {
      state.pendingRoomPlay = null;
      seekVideo(target);
      if (playing) playVideo(); else pauseVideo();
      state.lastRemoteSeek = Date.now();
    } else {
      state.pendingRoomPlay = { pos: target, playing: !!playing };
    }
  }
  function syncTargetAt(pos, playing, at, fallbackDelay) {
    const safe = Math.max(0, Number(pos) || 0);
    if (!playing) return safe;
    if (at && window.WMTCore) return window.WMTCore.tickTarget(safe, true, Number(at), Date.now(), state.clockOffsetMs, 0);
    return safe + (fallbackDelay || 0);
  }
  function applyRemoteSync(pos, playing, seek, at) {
    if (!state.loaded) return;
    if (!playing && state.sleepHold) return;
    if (playing) state.sleepHold = false;
    try { video.playbackRate = 1; } catch (_) {}
    const target = syncTargetAt(pos, playing, at, 120);
    const diff = Math.abs(currentPosMs() - target);
    if (seek || diff > 1800) {
      seekVideo(target);
      state.lastRemoteSeek = Date.now();
    }
    if (playing) playVideo(); else pauseVideo();
  }
  function applyTick(pos, playing, at) {
    if (!state.loaded || state.sleepHold) return;
    const now = Date.now();
    if (now - state.lastLocalAction < 1600) return;
    const target = syncTargetAt(pos, playing, at, 120);
    const ready = video.readyState >= 2 || video.ended;
    if (wantsPlaying() !== playing) {
      try { video.playbackRate = 1; } catch (_) {}
      seekVideo(target);
      if (playing) playVideo(); else pauseVideo();
      state.lastRemoteSeek = now;
      return;
    }
    if (!playing || !ready) {
      try { video.playbackRate = 1; } catch (_) {}
      return;
    }
    const diff = target - currentPosMs();
    const absDiff = Math.abs(diff);
    if (absDiff > 1400) {
      if (now - state.lastRemoteSeek > 1800) {
        try { video.playbackRate = 1; } catch (_) {}
        seekVideo(target);
        state.lastRemoteSeek = now;
      }
    } else if (absDiff > 160) {
      const rate = Math.max(0.92, Math.min(1.08, 1 + diff / 4500));
      try {
        if (Math.abs(video.playbackRate - rate) > 0.01) video.playbackRate = rate;
      } catch (_) {}
    } else {
      try { if (Math.abs(video.playbackRate - 1) > 0.005) video.playbackRate = 1; } catch (_) {}
    }
  }
  video.addEventListener('play', () => updateControls());
  video.addEventListener('pause', () => { updateControls(); saveVideoProgressNow(false); });
  video.addEventListener('timeupdate', () => updateTimes());
  video.addEventListener('durationchange', () => updateTimes());
  video.addEventListener('loadedmetadata', () => {
    applyActiveSubtitle(); updateTimes(); applyPendingVideoResume();
    if (state.pendingRoomPlay) {
      const p = state.pendingRoomPlay;
      state.pendingRoomPlay = null;
      seekVideo(p.pos);
      if (p.playing) playVideo(); else pauseVideo();
      state.lastRemoteSeek = Date.now();
    }
  });
  video.addEventListener('error', () => { if (state.loaded) toast(state.mediaKind === 'music' ? 'این موزیک پخش نشد؛ لینک یا فایل را بررسی کن.' : 'فیلم پخش نشد. لینک یا فایل را بررسی کن.'); });
  video.addEventListener('ended', () => {
    if (state.mediaKind !== 'music') { saveVideoProgressNow(true); return; }
    if (!isMaster()) { renderMusicPanel(); return; }
    const tracks = state.musicTracks;
    const idx = tracks.findIndex(t => t.id === state.currentTrackId);
    if (state.musicQueue.repeat === 2 && tracks[idx]) { playMusicTrack(tracks[idx]); return; }
    let nextIdx = idx + 1;
    if (nextIdx >= tracks.length) nextIdx = state.musicQueue.repeat === 1 ? 0 : -1;
    if (nextIdx >= 0 && tracks[nextIdx]) playMusicTrack(tracks[nextIdx]);
    else { renderMusicPanel(); updateControls(); }
  });

  function resetSubtitleTrack() {
    try {
      const tracks = video.textTracks;
      if (tracks) for (let i = 0; i < tracks.length; i++) {
        if (tracks[i].kind === 'subtitles' || tracks[i].kind === 'captions') tracks[i].mode = 'disabled';
      }
    } catch (_) {}
  }
  function applyActiveSubtitle() {
    try {
      const tracks = video.textTracks;
      if (tracks) {
        for (let i = 0; i < tracks.length; i++) {
          const t = tracks[i];
          if (t.kind === 'subtitles' || t.kind === 'captions') {
            const showEmbedded = !state.externalSub && !state.subtitlesOff;
            t.mode = showEmbedded ? 'hidden' : 'disabled';
          }
        }
      }
    } catch (_) {}
    updateSubtitleOverlay();
  }
  function applySource(src, localUrl) {
    if (!src) return;
    saveVideoProgressNow(false);
    let url = localUrl || src.url || '';
    let dispTitle = src.title || url;
    const CC = window.WMTCore;
    if (state.mediaKind === 'music' && src.kind === 'url' && CC) {
      const v = CC.validateLink(src.url, { web: false });
      if (!v.ok) { toast('لینک صوتی مستقیم معتبر نیست'); return; }
      url = v.url;
    }
    if (src.kind === 'both' && state.mediaKind === 'music') {
      const lf = state.musicLocalFiles[src.trackId] || state.musicLocalFiles[state.currentTrackId];
      if (localUrl) url = localUrl;
      else if (lf) url = lf.url;
      else {
        state.source = { kind: 'both', trackId: src.trackId || '', title: dispTitle, url: '', fp: src.fp || null };
        state.loaded = false;
        state.playUri = '';
        pauseVideo();
        updateSourceUi();
        $('empty-room').classList.remove('hidden');
        $('empty-prompt').textContent = 'فایل این آهنگ را روی این دستگاه انتخاب کن' + (dispTitle ? ' (' + dispTitle + ')' : '');
        renderMusicPanel();
        return;
      }
      dispTitle = (lf && lf.name) || dispTitle;
    } else if (src.kind === 'both') {
      if (localUrl) { state.localCopyUrl = localUrl; }
      else if (state.localCopyUrl) { url = state.localCopyUrl; }
      else {
        state.source = { kind: 'both', title: dispTitle, url: '' };
        state.pendingBothTitle = dispTitle;
        state.loaded = false;
        updateSourceUi();
        $('empty-room').classList.remove('hidden');
        $('empty-prompt').textContent = 'نسخه‌ی فیلم خودت را انتخاب کن' + (dispTitle ? ' (' + dispTitle + ')' : '');
        return;
      }
      if (!localUrl) url = state.localCopyUrl;
      dispTitle = state.localCopyName || dispTitle;
    }
    if (!url) return;
    const nextProgressKey = progressKeyForSource(src, url);
    const nextResumeMs = (isMaster() && state.mediaKind !== 'music' && nextProgressKey) ? getResumeMs(nextProgressKey) : 0;
    state.source = { kind: src.kind || 'url', url: (src.kind === 'both' && isMusicRoom()) ? (src.url || '') : (src.url || url), title: dispTitle, trackId: src.trackId || '', fp: src.fp || null };
    state.playUri = url;
    state.loaded = true;
    state.loadedKey = url;
    state.pendingRoomPlay = null;
    state.videoProgressKey = '';
    state.videoResumeMs = 0;
    state.videoResumeDone = true;
    destroyHls();
    pauseVideo();
    if (/\.m3u8(\?|$)/i.test(url) && window.Hls && window.Hls.isSupported()) {
      hls = new window.Hls();
      hls.loadSource(url);
      hls.attachMedia(video);
    } else {
      video.src = url;
      video.load();
    }
    seekVideo(0);
    state.videoProgressKey = nextProgressKey;
    state.videoResumeMs = nextResumeMs;
    state.videoResumeDone = false;
    applyActiveSubtitle();
    $('empty-room').classList.add('hidden');
    updateSourceUi();
    updateControls();
  }
  function updateSourceUi() {
    if (state.source) {
      $('empty-room').classList.add('hidden');
    } else {
      $('empty-room').classList.remove('hidden');
    }
  }
  function destroyVideo() {
    saveVideoProgressNow(false);
    destroyHls();
    pauseVideo();
    try { video.removeAttribute('src'); video.load(); } catch (_) {}
    state.loaded = false;
    state.source = null;
    state.playUri = '';
    state.loadedKey = '';
    state.pendingRoomPlay = null;
    state.videoProgressKey = '';
    state.videoResumeMs = 0;
    state.videoResumeDone = true;
    state.lastProgressSave = 0;
    state.messages = [];
    state.brightness = 1;
    video.style.filter = 'none';
    resetSubtitleTrack();
    updateSourceUi();
  }

  // ---------------------------------------------------------------- protocol + shared music queue
  const C = window.WMTCore;
  function isMusicRoom() { return state.mediaKind === 'music'; }
  function musicReasonText(reason) {
    return ({
      full: 'حداکثر ۱۰ موزیک در صف جا دارد',
      duplicate: 'این آهنگ از قبل در صف است',
      invalid: 'لینک یا فایل معتبر نیست',
      https: 'در وب فقط لینک https پذیرفته می‌شود',
      stale: 'صف موزیک تغییر کرده؛ دوباره تلاش کن',
      missing: 'این آهنگ دیگر در صف نیست',
      too_large: 'حجم اطلاعات صف بیشتر از حد مجاز است',
      mismatch: 'فایل با نام، حجم و مدت این آهنگ نمی‌خواند',
      not_master: 'فقط میزبان می‌تواند صف را عوض کند'
    })[reason] || 'صف موزیک به‌روز نشد';
  }
  function newTrackId(prefix) { return (prefix || 't') + Math.random().toString(36).slice(2, 12); }
  function applyLyrics(text, title) {
    state.lyricsText = String(text || '').slice(0, 60000);
    state.lyricsTitle = String(title || '');
    const el = $('lyrics-overlay');
    if (!el) return;
    el.innerHTML = '';
    if (isMusicRoom()) { state.lyricsText = ''; state.lyricsTitle = ''; el.classList.add('hidden'); return; }
    const t = state.lyricsText.trim();
    if (!t) { el.classList.add('hidden'); return; }
    if (state.lyricsTitle) {
      const h = document.createElement('div');
      h.className = 'lyrics-title';
      h.textContent = state.lyricsTitle;
      el.appendChild(h);
    }
    const body = document.createElement('div');
    body.className = 'lyrics-text';
    body.textContent = t;
    el.appendChild(body);
    el.classList.remove('hidden');
  }
  function applyMusicQueueState(newState, opts) {
    opts = opts || {};
    const tracks = Array.isArray(newState.tracks) ? newState.tracks : [];
    const cur = String(newState.cur || '');
    state.musicQueue = { rev: Number(newState.rev) || 0, tracks, cur, repeat: Number(newState.repeat) || 0 };
    state.musicTracks = tracks;
    state.currentTrackId = cur;
    const ids = new Set(tracks.map(t => t.id));
    for (const id of Object.keys(state.musicLocalFiles)) if (!ids.has(id)) delete state.musicLocalFiles[id];
    for (const t of tracks) {
      if (t.kind !== 'both' || state.musicLocalFiles[t.id]) continue;
      const fp = t.fp || {};
      const want = { name: C.normalizeFp(fp.name || t.title, fp.size || 0, fp.durMs || t.durMs || 0).name, size: Number(fp.size) || 0, durMs: Number(fp.durMs) || Number(t.durMs) || 0 };
      const hit = state.audioPool.find(a => C.sameFingerprint(C.normalizeFp(a.name, a.size, a.durMs), want));
      if (hit) state.musicLocalFiles[t.id] = { url: hit.url, name: hit.name, size: hit.size, durMs: hit.durMs };
    }
    if (opts.pause) stopMusicPlayback();
    renderMusicPanel();
  }
  function stopMusicPlayback() {
    if (!isMusicRoom()) return;
    destroyHls();
    pauseVideo();
    try { video.removeAttribute('src'); video.load(); } catch (_) {}
    state.loaded = false;
    state.source = null;
    state.playUri = '';
    state.loadedKey = '';
    try { video.playbackRate = 1; } catch (_) {}
    updateSourceUi();
    updateControls();
  }
  function trackCoverSrc(t) {
    if (!t) return '';
    if (t.cover) return String(t.cover);
    if (t.coverB64) {
      const s = String(t.coverB64).trim();
      return s.startsWith('data:') ? s : ('data:image/jpeg;base64,' + s);
    }
    return '';
  }
  function parseTrackName(fileName) {
    const base = String(fileName || 'موزیک').replace(/\.[^.]+$/, '').replace(/_/g, ' ').trim();
    const m = base.match(/^(.+?)\s*[-–—]\s*(.+)$/);
    if (m) return { artist: m[1].trim(), title: m[2].trim() };
    return { artist: '', title: base || 'موزیک' };
  }
  function parseId3Apic(u8) {
    if (u8.length < 10 || u8[0] !== 0x49 || u8[1] !== 0x44 || u8[2] !== 0x33) return null;
    const ver = u8[3];
    const tagSize = ((u8[6] & 0x7F) << 21) | ((u8[7] & 0x7F) << 14) | ((u8[8] & 0x7F) << 7) | (u8[9] & 0x7F);
    const limit = Math.min(u8.length, 10 + tagSize);
    let pos = 10;
    while (pos + 10 <= limit) {
      const id = String.fromCharCode(u8[pos], u8[pos + 1], u8[pos + 2], u8[pos + 3]);
      if (!/^[A-Z0-9]{4}$/.test(id)) break;
      const size = ver === 4
        ? (((u8[pos + 4] & 0x7F) << 21) | ((u8[pos + 5] & 0x7F) << 14) | ((u8[pos + 6] & 0x7F) << 7) | (u8[pos + 7] & 0x7F))
        : (((u8[pos + 4] << 24) >>> 0) + (u8[pos + 5] << 16) + (u8[pos + 6] << 8) + u8[pos + 7]);
      if (size <= 0 || pos + 10 + size > u8.length) break;
      if (id === 'APIC') {
        const fs = pos + 10;
        const fe = fs + size;
        const enc = u8[fs];
        let p = fs + 1;
        while (p < fe && u8[p] !== 0) p++;
        p += 2;
        if (enc === 1 || enc === 2) {
          while (p + 1 < fe && !(u8[p] === 0 && u8[p + 1] === 0)) p += 2;
          p += 2;
        } else {
          while (p < fe && u8[p] !== 0) p++;
          p += 1;
        }
        if (p < fe) return { bytes: u8.subarray(p, fe) };
      }
      pos += 10 + size;
    }
    return null;
  }
  function parseMp4Covr(u8) {
    for (let i = 0; i + 16 < u8.length; i++) {
      if (u8[i] === 0x63 && u8[i + 1] === 0x6F && u8[i + 2] === 0x76 && u8[i + 3] === 0x72) {
        const covrSize = i >= 4 ? (((u8[i - 4] << 24) >>> 0) + (u8[i - 3] << 16) + (u8[i - 2] << 8) + u8[i - 1]) : 0;
        const end = Math.min(u8.length, covrSize > 16 ? (i - 4 + covrSize) : (i + 512 * 1024));
        let p = i + 4;
        while (p + 16 <= end) {
          const dSize = ((u8[p] << 24) >>> 0) + (u8[p + 1] << 16) + (u8[p + 2] << 8) + u8[p + 3];
          const dt = String.fromCharCode(u8[p + 4], u8[p + 5], u8[p + 6], u8[p + 7]);
          if (dSize < 16 || p + dSize > end) break;
          if (dt === 'data') return { bytes: u8.subarray(p + 16, p + dSize) };
          p += dSize;
        }
      }
    }
    return null;
  }
  function compressCoverToB64(blob) {
    return new Promise((resolve) => {
      const url = URL.createObjectURL(blob);
      const img = new Image();
      img.onload = () => {
        try {
          const sizes = [180, 144, 112];
          const quals = [0.72, 0.56, 0.42];
          for (const sz of sizes) {
            const c = document.createElement('canvas');
            c.width = sz;
            c.height = sz;
            const ctx = c.getContext('2d');
            const scale = Math.max(sz / img.width, sz / img.height);
            const dw = img.width * scale, dh = img.height * scale;
            ctx.drawImage(img, (sz - dw) / 2, (sz - dh) / 2, dw, dh);
            for (const q of quals) {
              const raw = (c.toDataURL('image/jpeg', q).split(',')[1]) || '';
              if (raw && raw.length <= 15500) {
                URL.revokeObjectURL(url);
                return resolve(raw);
              }
            }
          }
        } catch (_) {}
        URL.revokeObjectURL(url);
        resolve('');
      };
      img.onerror = () => { URL.revokeObjectURL(url); resolve(''); };
      img.src = url;
    });
  }
  async function extractAudioCoverB64(file) {
    try {
      const head = new Uint8Array(await file.slice(0, Math.min(file.size, 4 * 1024 * 1024)).arrayBuffer());
      const pic = parseId3Apic(head) || parseMp4Covr(head);
      if (!pic || !pic.bytes || pic.bytes.length < 32) return '';
      return await compressCoverToB64(new Blob([pic.bytes], { type: 'image/jpeg' }));
    } catch (_) { return ''; }
  }
  function renderMusicPanel() {
    const panel = $('music-panel');
    if (!panel) return;
    panel.classList.toggle('hidden', !isMusicRoom());
    if (!isMusicRoom()) return;
    const list = $('music-list');
    const nowTitle = $('music-now-title');
    const nowSub = $('music-now-sub');
    const tracks = state.musicTracks || [];
    const activeIdx = Math.max(0, tracks.findIndex(t => t.id === state.currentTrackId));
    const current = tracks[activeIdx] || null;
    const isPlaying = !!(current && state.loaded && !video.paused);
    if (nowTitle) nowTitle.textContent = current ? (current.title || 'موزیک') : 'اتاق موزیک';
    if (nowSub) {
      const parts = [];
      if (current && current.artist) parts.push(current.artist);
      else if (current && current.uploader) parts.push(current.uploader);
      else if (tracks.length) parts.push(tracks.length + ' موزیک در صف');
      nowSub.textContent = parts.length ? parts.join(' · ') : 'برای افزودن + را بزن';
    }
    const rep = $('music-repeat');
    if (rep) rep.textContent = ({ 0: 'بدون تکرار', 1: 'تکرار همه', 2: 'تکرار یکی' })[state.musicQueue.repeat] || 'بدون تکرار';
    const playBtn = $('music-play');
    if (playBtn) playBtn.textContent = isPlaying ? '⏸' : '▶';
    const eq = $('music-eq-bars');
    if (eq) eq.classList.toggle('playing', isPlaying);
    if (state.minimized) syncRoomMiniUi();
    const curCover = trackCoverSrc(current);
    const thumb = $('music-mini-thumb');
    if (thumb) {
      thumb.innerHTML = '';
      if (curCover) {
        const img = document.createElement('img');
        img.src = curCover; img.alt = '';
        thumb.appendChild(img);
      } else thumb.textContent = '♪';
    }
    const bgEl = $('music-stage-bg');
    if (bgEl) bgEl.style.backgroundImage = curCover ? ('url("' + curCover.replace(/"/g, '') + '")') : '';
    const cf = $('music-coverflow');
    if (cf) {
      cf.innerHTML = '';
      const slotMap = { '-2': null, '-1': null, '0': current, '1': null, '2': null };
      if (tracks.length > 1) {
        const fillOrder = [1, -1, 2, -2];
        for (let k = 0; k < fillOrder.length && k < tracks.length - 1; k++) {
          slotMap[String(fillOrder[k])] = tracks[(activeIdx + 1 + k) % tracks.length];
        }
      }
      for (let off = -2; off <= 2; off++) {
        const t = slotMap[String(off)] || null;
        const card = document.createElement('div');
        card.className = 'cf-card' + (t ? '' : ' cf-empty');
        card.dataset.offset = String(off);
        if (t) {
          const cov = trackCoverSrc(t);
          if (cov) {
            const img = document.createElement('img');
            img.className = 'cf-art'; img.src = cov; img.alt = '';
            card.appendChild(img);
          } else {
            const fb = document.createElement('div');
            fb.className = 'cf-fallback'; fb.textContent = '♪';
            card.appendChild(fb);
          }
          if (off === 0 && isPlaying) {
            const eqOv = document.createElement('span');
            eqOv.className = 'cf-eq-overlay';
            eqOv.innerHTML = '<i></i><i></i><i></i><i></i><i></i>';
            card.appendChild(eqOv);
          }
          const cap = document.createElement('div');
          cap.className = 'cf-caption';
          const ct = document.createElement('div');
          ct.className = 'cf-title'; ct.textContent = t.title || 'موزیک';
          const cs = document.createElement('div');
          cs.className = 'cf-sub'; cs.textContent = t.artist || t.uploader || (t.kind === 'both' ? 'فایل مشترک' : 'WMT Music');
          cap.appendChild(ct); cap.appendChild(cs); card.appendChild(cap);
          card.addEventListener('click', () => {
            if (off === 0) {
              if (t.kind === 'both' && !state.musicLocalFiles[t.id]) pickMusicLocalFor(t.id);
              else if ($('music-sheet')) $('music-sheet').classList.remove('hidden');
            } else playMusicTrack(t);
          });
        } else {
          const fb = document.createElement('div');
          fb.className = 'cf-fallback';
          fb.style.background = 'linear-gradient(155deg, rgba(255,255,255,.10), rgba(18,16,28,.62))';
          const plus = document.createElement('span');
          plus.className = 'cf-empty-plus';
          plus.textContent = '+';
          fb.appendChild(plus);
          card.appendChild(fb);
          if (off === 0) {
            const cap = document.createElement('div');
            cap.className = 'cf-caption';
            const ct = document.createElement('div');
            ct.className = 'cf-title'; ct.textContent = 'موزیکی نیست';
            const cs = document.createElement('div');
            cs.className = 'cf-sub'; cs.textContent = 'برای آپلود + را بزن';
            cap.appendChild(ct); cap.appendChild(cs); card.appendChild(cap);
          }
          card.addEventListener('click', () => openMusicDialog());
        }
        cf.appendChild(card);
      }
    }
    const dlgList = $('music-dialog-list');
    if (dlgList) {
      dlgList.innerHTML = '';
      state.musicTracks.forEach((t) => {
        const r = document.createElement('div');
        r.className = 'music-dialog-row';
        const nm = document.createElement('span');
        nm.className = 'music-dialog-title';
        nm.textContent = t.title || 'موزیک';
        const repBtn = document.createElement('button');
        repBtn.type = 'button';
        repBtn.className = 'music-row-replace';
        repBtn.textContent = 'جایگزین';
        repBtn.addEventListener('click', () => replaceMusicTrackDesktop(t.id));
        const delBtn = document.createElement('button');
        delBtn.type = 'button';
        delBtn.className = 'music-row-del';
        delBtn.textContent = 'حذف';
        delBtn.addEventListener('click', () => removeMusicTrack(t.id));
        r.appendChild(nm);
        r.appendChild(repBtn);
        r.appendChild(delBtn);
        dlgList.appendChild(r);
      });
    }
    if (!list) return;
    list.innerHTML = '';
    if (!state.musicTracks.length) {
      const empty = document.createElement('div');
      empty.className = 'muted small'; empty.style.padding = '6px 4px';
      empty.textContent = 'صف خالی است؛ لینک مستقیم یا فایل صوتی اضافه کن.';
      list.appendChild(empty);
      return;
    }
    state.musicTracks.forEach((t) => {
      const row = document.createElement('div');
      row.className = 'music-row' + (t.id === state.currentTrackId ? ' active' : '');
      const play = document.createElement('span');
      play.className = 'music-row-icon';
      play.textContent = (t.id === state.currentTrackId && state.loaded && !video.paused) ? '⏸' : '▶';
      const name = document.createElement('span');
      name.className = 'music-row-name';
      const extra = t.artist ? (' — ' + t.artist) : '';
      name.textContent = (t.title || 'موزیک') + extra + (t.kind === 'both' ? ' · فایل هر دو' : '');
      row.appendChild(play); row.appendChild(name);
      if (t.kind === 'both' && !state.musicLocalFiles[t.id]) {
        const pick = document.createElement('button');
        pick.className = 'music-row-pick'; pick.textContent = 'انتخاب فایل';
        pick.title = 'فایل این آهنگ روی این دستگاه را انتخاب کن';
        pick.addEventListener('click', (ev) => { ev.stopPropagation(); pickMusicLocalFor(t.id); });
        row.appendChild(pick);
      }
      const del = document.createElement('button');
      del.className = 'music-row-del'; del.textContent = 'حذف'; del.title = 'حذف موزیک از صف';
      del.addEventListener('click', (ev) => { ev.stopPropagation(); removeMusicTrack(t.id); });
      row.appendChild(del);
      row.addEventListener('click', () => playMusicTrack(t));
      list.appendChild(row);
    });
  }
  function musicRequest(op, payload) {
    if (!isMusicRoom()) return false;
    payload = payload || {};
    const reqId = 'q-' + state.clientId.slice(0, 6) + '-' + (++state.musicReqSeq);
    const msg = Object.assign({}, payload, { op, reqId });
    if (isMaster()) {
      msg.baseRev = state.musicQueue.rev;
      return handleMusicRequest(msg, state.clientId, true);
    }
    msg.t = 'music_req';
    msg.to = masterId();
    send(msg);
    return true;
  }
  function handleMusicRequest(msg, from, local) {
    const reqId = String(msg.reqId || '').slice(0, 48);
    const res = C.reduceQueue(state.musicQueue, {
      op: msg.op, reqId, baseRev: (msg.baseRev == null ? undefined : Number(msg.baseRev)),
      tracks: msg.tracks, ids: msg.ids, cur: msg.cur, repeat: msg.repeat, by: msg.name || from
    }, { isMaster: true, from: from || msg.name, seenReqIds: Array.from(state.musicSeenReqs), web: false });
    if (!res.ok) {
      const reason = (res.nack && res.nack.reason) || 'invalid';
      if (local) toast(musicReasonText(reason));
      else send({ t: 'music_nack', to: from, reqId, reason });
      return false;
    }
    if (reqId) {
      state.musicSeenReqs.add(reqId);
      if (state.musicSeenReqs.size > 100) state.musicSeenReqs.delete(state.musicSeenReqs.values().next().value);
    }
    applyMusicQueueState(res.state, { pause: res.pause });
    const bcast = {
      t: 'music_q', from: state.clientId, rev: res.state.rev, tracks: res.state.tracks, cur: res.state.cur,
      repeat: res.state.repeat, reqId, by: state.name || 'کاربر', reason: res.reason
    };
    send(bcast);
    if (wmt && wmt.room && typeof wmt.room.sendRetainedMusic === 'function') wmt.room.sendRetainedMusic(bcast);
    send({ t: 'music_list', tracks: res.state.tracks.filter(t => t.kind === 'url' || t.kind === 'up') });
    return true;
  }
  function applyMusicBroadcast(msg) {
    if (!isMusicRoom()) return;
    const incomingRev = Number(msg.rev) || 0;
    if (isMaster() && !(state.musicQueue.rev === 0 && incomingRev > 0)) return;
    const res = C.applyQueueBroadcast(state.musicQueue, msg, { web: false, pause: msg.reason === 'current_removed' || msg.reason === 'replaced' });
    if (res.applied) applyMusicQueueState(res.state, { pause: res.pause });
  }
  function applyLegacyMusicList(tracks) {
    if (!isMusicRoom()) return;
    const arr = Array.isArray(tracks) ? tracks : [];
    const models = arr.slice(0, 10).map(t => ({ id: String(t.id || ''), kind: 'url', title: String(t.title || 'موزیک'), url: String(t.url || ''), uploader: String(t.uploader || '') })).filter(t => t.id && t.url);
    if (isMaster()) {
      handleMusicRequest({ op: 'replace_all', reqId: 'legacy-' + Date.now(), tracks: models }, state.clientId, true);
    } else if (state.musicQueue.rev === 0) {
      const clean = models.filter(t => C.validateLink(t.url, { web: false }).ok);
      applyMusicQueueState({ rev: 1, tracks: clean, cur: clean[0] ? clean[0].id : '', repeat: 0 }, {});
    }
  }
  function inspectAudioFile(file) {
    return new Promise((resolve) => {
      const url = URL.createObjectURL(file);
      const audio = new Audio();
      let done = false;
      const finish = (durMs) => {
        if (done) return;
        done = true;
        const rawName = String(file.name || 'music.mp3');
        resolve({ url, name: rawName, size: Number(file.size) || 0, durMs: Math.max(0, Math.round(durMs || 0)) });
      };
      audio.preload = 'metadata';
      audio.onloadedmetadata = () => finish(isFinite(audio.duration) ? audio.duration * 1000 : 0);
      audio.onerror = () => finish(0);
      setTimeout(() => finish(isFinite(audio.duration) ? audio.duration * 1000 : 0), 5000);
      audio.src = url;
    });
  }
  function addMusicLinks(rawText) {
    if (!isMusicRoom()) return false;
    const lines = String(rawText || '').split(/[\r\n]+/).map(x => x.trim()).filter(Boolean);
    const errEl = $('music-links-error');
    if (errEl) errEl.classList.add('hidden');
    if (!lines.length) { if (errEl) { errEl.textContent = 'حداقل یک لینک وارد کن'; errEl.classList.remove('hidden'); } return false; }
    if (state.musicTracks.length + lines.length > 10) {
      if (errEl) { errEl.textContent = musicReasonText('full'); errEl.classList.remove('hidden'); }
      return false;
    }
    const tracks = [];
    for (const line of lines) {
      const v = C.validateLink(line, { web: false });
      if (!v.ok) {
        const msg = v.reason === 'https' ? ('لینک http در وب مجاز نیست؛ از ' + (v.suggestion || 'https') + ' استفاده کن') : 'لینک صوتی مستقیم معتبر نیست: ' + line.slice(0, 80);
        if (errEl) { errEl.textContent = msg; errEl.classList.remove('hidden'); }
        toast(msg);
        return false;
      }
      const title = v.url.split('?')[0].replace(/\/+$/, '').split('/').pop() || v.url;
      tracks.push({ id: newTrackId('m'), kind: 'url', title, url: v.url, uploader: state.name || 'کاربر' });
    }
    musicRequest('add', { tracks });
    toast('لینک‌ها به صف موزیک فرستاده شد');
    return true;
  }
  async function addBothAudioFiles(fileList) {
    if (!isMusicRoom()) return;
    const files = Array.from(fileList || []);
    if (!files.length) return;
    const remaining = 10 - state.musicTracks.length;
    if (remaining <= 0) { toast(musicReasonText('full')); return; }
    const picked = files.slice(0, remaining);
    if (files.length > remaining) toast('فقط ' + remaining + ' آهنگ جا داشت؛ بقیه اضافه نشد');
    const tracks = [];
    for (const file of picked) {
      if (!/^audio\//i.test(file.type || '') && !/\.(mp3|m4a|wav|ogg|flac|aac|oga|opus)$/i.test(file.name || '')) {
        toast('فایل صوتی نیست: ' + file.name);
        continue;
      }
      const [meta, coverB64] = await Promise.all([inspectAudioFile(file), extractAudioCoverB64(file)]);
      if (meta.size <= 0 || meta.durMs <= 0) { toast('خواندن اطلاعات صوتی ممکن نشد: ' + file.name); URL.revokeObjectURL(meta.url); continue; }
      state.audioPool.push(meta);
      const id = newTrackId('b');
      const fp = { name: C.normalizeFp(meta.name, meta.size, meta.durMs).name, size: meta.size, durMs: meta.durMs };
      state.musicLocalFiles[id] = meta;
      const parsedName = parseTrackName(meta.name);
      tracks.push({ id, kind: 'both', title: parsedName.title, artist: parsedName.artist, url: '', uploader: state.name || 'کاربر', durMs: meta.durMs, fp, coverB64: coverB64 || '' });
    }
    if (!tracks.length) return;
    const st = $('music-both-status');
    if (st) st.textContent = tracks.length + ' فایل روی این دستگاه آماده شد؛ بدون آپلود و بدون کپی.';
    musicRequest('add', { tracks });
    for (const t of tracks) send({ t: 'music_ready', trackId: t.id, ready: true, fp: t.fp });
    if (isMaster()) renderMusicPanel();
    toast('فایل‌های مشترک به صف موزیک اضافه شد');
  }
  async function uploadMusicDesktop() {
    if (!isMusicRoom()) return;
    const btn = $('btn-music-upload-desktop');
    const status = $('music-upload-status');
    if (btn) btn.disabled = true;
    if (status) status.textContent = 'در حال انتخاب و آپلود موزیک...';
    try {
      const res = await wmt.uploadMusic();
      if (!res || res.canceled) { if (status) status.textContent = ''; return; }
      const remaining = 10 - state.musicTracks.length;
      if (remaining <= 0) { toast(musicReasonText('full')); return; }
      const okFiles = (res.files || []).filter(f => f && f.ok && f.url);
      const failed = (res.files || []).filter(f => f && !f.ok);
      const picked = okFiles.slice(0, remaining);
      if (okFiles.length > remaining) toast('فقط ' + remaining + ' آهنگ جا داشت؛ بقیه اضافه نشد');
      if (!picked.length) {
        if (status) status.textContent = failed.length ? ('آپلود ناموفق بود: ' + (failed[0].error || '')) : 'هیچ فایل معتبری آپلود نشد.';
        toast('آپلود موزیک ناموفق بود');
        return;
      }
      const added = [];
      const hasCurrent = state.musicTracks.length > 0 && !!state.currentTrackId;
      for (let i = 0; i < picked.length; i++) {
        const f = picked[i];
        const track = {
          id: newTrackId('m'), kind: 'url', title: f.title || parseTrackName(f.name).title,
          artist: f.artist || parseTrackName(f.name).artist, url: f.url,
          uploader: state.name || 'کاربر', coverB64: f.coverB64 || ''
        };
        added.push(track);
        musicRequest('add', (!hasCurrent && i === 0) ? { tracks: [track], cur: track.id } : { tracks: [track] });
        if (status) status.textContent = 'در حال افزودن (' + (i + 1) + '/' + picked.length + '): ' + track.title;
      }
      if (!hasCurrent) {
        const first = added[0];
        state.currentTrackId = first.id;
        const src = { kind: 'url', trackId: first.id, url: first.url, title: first.title };
        send({ t: 'source', source: src });
        applySource(src);
        try { video.currentTime = 0; } catch (_) {}
        playVideo();
        broadcastSync(0, true, true);
      }
      updateControls();
      renderMusicPanel();
      if (status) status.textContent = added.length + (hasCurrent ? ' آهنگ آپلود و به صف اضافه شد؛ پخش فعلی ادامه دارد.' : ' آهنگ آپلود شد و برای همه پخش شد!');
      toast(added.length + ' آهنگ برای همه اضافه شد');
      showModal('dialog-music', false);
    } catch (e) {
      if (status) status.textContent = 'آپلود ناموفق بود؛ اتصال اینترنت یا حجم فایل را بررسی کن.';
      toast('آپلود موزیک ناموفق بود');
    } finally {
      if (btn) btn.disabled = false;
    }
  }
  async function replaceMusicTrackDesktop(oldId) {
    if (!isMusicRoom() || !oldId || !wmt.replaceMusic) return;
    const status = $('music-upload-status');
    const wasCurrent = state.currentTrackId === oldId;
    if (status) status.textContent = 'در حال انتخاب و آپلود موزیک جایگزین...';
    try {
      const res = await wmt.replaceMusic();
      if (!res || res.canceled) { if (status) status.textContent = ''; return; }
      const f = res.file;
      if (!f || !f.ok || !f.url) {
        if (status) status.textContent = 'جایگزینی ناموفق بود: ' + ((f && f.error) || '');
        toast('آپلود موزیک جایگزین ناموفق بود');
        return;
      }
      const track = {
        id: newTrackId('m'), kind: 'url', title: f.title || parseTrackName(f.name).title,
        artist: f.artist || parseTrackName(f.name).artist, url: f.url,
        uploader: state.name || 'کاربر', coverB64: f.coverB64 || ''
      };
      musicRequest('remove', { ids: [oldId] });
      musicRequest('add', wasCurrent ? { tracks: [track], cur: track.id } : { tracks: [track] });
      if (wasCurrent) {
        state.currentTrackId = track.id;
        const src = { kind: 'url', trackId: track.id, url: track.url, title: track.title };
        send({ t: 'source', source: src });
        applySource(src);
        try { video.currentTime = 0; } catch (_) {}
        playVideo();
        broadcastSync(0, true, true);
      }
      updateControls();
      renderMusicPanel();
      if (status) status.textContent = 'موزیک جایگزین شد: ' + track.title;
      toast('موزیک جایگزین شد');
    } catch (_) {
      if (status) status.textContent = 'جایگزینی ناموفق بود؛ اتصال اینترنت یا حجم فایل را بررسی کن.';
      toast('جایگزینی ناموفق بود');
    }
  }
  function pickMusicLocalFor(trackId) {
    const track = state.musicTracks.find(t => t.id === trackId);
    if (!track) return;
    const input = $('music-copy-input');
    if (!input) return;
    input.value = '';
    input.onchange = async () => {
      const file = input.files && input.files[0];
      input.value = '';
      if (!file) return;
      const meta = await inspectAudioFile(file);
      const fp = track.fp || {};
      const wantName = C.normalizeFp(fp.name || track.title, fp.size || 0, fp.durMs || track.durMs || 0).name;
      const got = C.normalizeFp(meta.name, meta.size, meta.durMs);
      if (!C.sameFingerprint(got, { name: wantName, size: Number(fp.size) || 0, durMs: Number(fp.durMs) || Number(track.durMs) || 0 })) {
        URL.revokeObjectURL(meta.url);
        toast(musicReasonText('mismatch'));
        return;
      }
      state.audioPool.push(meta);
      state.musicLocalFiles[trackId] = meta;
      renderMusicPanel();
      toast('فایل این دستگاه به آهنگ وصل شد');
    };
    input.click();
  }
  function playMusicTrack(track) {
    if (!track) return;
    if (track.kind === 'both') {
      const lf = state.musicLocalFiles[track.id];
      if (!lf) { toast('اول فایل این آهنگ را روی این دستگاه انتخاب کن'); return; }
      state.currentTrackId = track.id;
      musicRequest('set_current', { cur: track.id });
      const src = { kind: 'both', trackId: track.id, title: track.title || 'موزیک', fp: track.fp, url: '' };
      send({ t: 'source', source: src });
      applySource(src, lf.url);
      try { video.currentTime = 0; } catch (_) {}
      playVideo();
      broadcastSync(0, true, true);
      updateControls();
      renderMusicPanel();
      return;
    }
    const v = C.validateLink(track.url, { web: false });
    if (!v.ok) { toast(musicReasonText(v.reason)); return; }
    state.currentTrackId = track.id;
    musicRequest('set_current', { cur: track.id });
    const src = { kind: 'url', trackId: track.id, url: v.url, title: track.title || 'موزیک' };
    send({ t: 'source', source: src });
    applySource(src);
    try { video.currentTime = 0; } catch (_) {}
    playVideo();
    broadcastSync(0, true, true);
    updateControls();
    renderMusicPanel();
  }
  function removeMusicTrack(id) { musicRequest('remove', { ids: [id] }); }
  function skipMusic(delta) {
    if (!isMusicRoom() || !state.musicTracks.length) return;
    const idx = C.nextIndex(state.musicTracks, state.currentTrackId, delta);
    const t = idx >= 0 ? state.musicTracks[idx] : null;
    if (t) playMusicTrack(t);
  }
  function cycleMusicRepeat() { musicRequest('set_repeat', { repeat: (state.musicQueue.repeat + 1) % 3 }); }
  function toggleMusicPlay() {
    if (!state.loaded || !isMusicRoom()) return;
    togglePlay();
    renderMusicPanel();
  }
  function me() { return { id: state.clientId, name: state.name || 'کاربر' }; }
  function send(obj, retain) {
    if (!state.transportReady) return;
    if (!obj.from) obj.from = state.clientId;
    if (!obj.name) obj.name = state.name || 'کاربر';
    if (retain) wmt.room.sendRetained(obj); else wmt.room.send(obj);
  }
  function buildHello() {
    const ts = Date.now();
    state.helloSentTs.add(ts);
    if (state.helloSentTs.size > 16) state.helloSentTs.delete(state.helloSentTs.values().next().value);
    return { t: 'hello', from: state.clientId, name: state.name || 'کاربر', role: state.isHost ? 'host' : 'guest', typing: state.typingLocal, ts };
  }
  function sendPresence() { send({ t: 'presence', typing: state.typingLocal }); }
  function masterId() {
    if (state.isHost) return state.clientId;
    if (state.hostId) return state.hostId;
    const ids = [state.clientId].concat(Array.from(state.peers.keys()));
    ids.sort();
    return ids[0] || state.clientId;
  }
  function isMaster() { return masterId() === state.clientId; }
  function musicQPayload() {
    return { rev: state.musicQueue.rev, tracks: state.musicQueue.tracks, cur: state.musicQueue.cur, repeat: state.musicQueue.repeat, reason: 'state' };
  }
  function sendStateTo(toId) {
    const msg = { t: 'state', to: toId, playing: wantsPlaying(), pos: currentPosMs(), source: state.source || null, musicTracks: state.musicTracks.length ? state.musicTracks : undefined };
    if (isMusicRoom()) msg.musicQ = musicQPayload();
    send(msg);
  }
  function broadcastSync(pos, playing, seek) {
    send({ t: 'sync', pos: Math.max(0, Math.round(pos)), playing: !!playing, seek: !!seek, at: Date.now() });
  }
  function peerTalkStarted() {
    if (isMusicRoom()) return;
    if (state.loaded && !video.paused) { pauseVideo(); updateControls(); }
  }
  function pauseForTalk() {
    if (isMusicRoom() || !state.loaded) return;
    if (!video.paused) {
      const pos = currentPosMs();
      pauseVideo();
      state.lastLocalAction = Date.now();
      broadcastSync(pos, false, false);
      updateControls();
    }
  }
  function removePeer(id) {
    if (state.peers.delete(id)) { renderPeople(); renderTyping(); updateStatusUi(); }
  }
  const REACTION_EMOJI = { laugh: '😂', wow: '😮', fire: '🔥', bomb: '💣', cry: '😢' };
  const QUICK_TEXTS = ['Wow!', 'Wtf', 'Oh, shit'];
  function showLiveItem(sender, value, isReaction) {
    const layer = document.getElementById('live-feed');
    if (!layer || !value) return;
    const el = document.createElement('div');
    el.className = 'live-feed-item' + (isReaction ? ' reaction' : '');
    const nm = document.createElement('span');
    nm.className = 'live-feed-name';
    nm.textContent = String(sender || 'کاربر').slice(0, 12);
    const tx = document.createElement('span');
    tx.className = 'live-feed-text';
    tx.textContent = value;
    el.appendChild(nm); el.appendChild(tx);
    layer.appendChild(el);
    while (layer.children.length > 4) layer.firstChild.remove();
    const hold = isReaction ? 2300 : 3700;
    setTimeout(() => {
      el.classList.add('out');
      setTimeout(() => el.remove(), 1300);
    }, hold);
  }
  function showReaction(value, isText, sender) {
    showLiveItem(sender || 'کاربر', value, true);
  }
  function sendReaction(key) {
    if (!REACTION_EMOJI[key]) return;
    send({ t: 'reaction', emoji: key });
    showReaction(REACTION_EMOJI[key], false, state.name || 'تو');
  }
  function sendTextReaction(text) {
    if (!QUICK_TEXTS.includes(text)) return;
    send({ t: 'reaction', text });
    showReaction(text, true, state.name || 'تو');
  }
  function sendChat(raw) {
    const text = String(raw || '').trim();
    if (!text) return;
    const cut = text.slice(0, 2000);
    if (state.typingLocal) { state.typingLocal = false; }
    send({ t: 'chat', text: cut });
    addMessage(cut, true, state.name || 'من');
    showLiveItem(state.name || 'تو', cut, false);
    sendPresence();
  }
  function notifyTyping() {
    const now = Date.now();
    if (!state.typingLocal) {
      state.typingLocal = true;
      state.lastTypingSent = now;
      pauseForTalk();
      sendPresence();
    } else if (now - state.lastTypingSent > 1200) {
      state.lastTypingSent = now;
      sendPresence();
    }
    clearTimeout(notifyTyping._t);
    notifyTyping._t = setTimeout(() => stopTyping(), 2500);
  }
  function stopTyping() {
    clearTimeout(notifyTyping._t);
    if (!state.typingLocal) return;
    state.typingLocal = false;
    sendPresence();
  }

  function kickPeer(id) {
    if (!state.isHost || !id) return;
    if (state.blocked) state.blocked.add(id);
    state.peers.delete(id);
    send({ t: 'kick', to: id, name: state.name || 'کاربر' });
    renderPeople();
    renderTyping();
    updateStatusUi();
  }
  function roomShareLink() {
    const code = String(state.roomCode || '').trim();
    return 'https://famo2004.github.io/wmt/?room=' + encodeURIComponent(code);
  }
  function copyRoomLink() {
    const link = roomShareLink();
    if (typeof wmt !== 'undefined' && wmt.copyText) {
      wmt.copyText(link).then(() => toast('لینک اتاق کپی شد'));
      return;
    }
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(link).then(() => toast('لینک اتاق کپی شد')).catch(() => toast('کپی نشد: ' + link));
        return;
      }
    } catch (_) {}
    toast('لینک اتاق: ' + link);
  }
  function shareRoomLink() {
    const link = roomShareLink();
    const text = 'بیا با هم فیلم ببینیم! کد اتاق: ' + (typeof prettyCode === 'function' ? prettyCode(state.roomCode) : state.roomCode);
    if (navigator.share) {
      navigator.share({ title: 'WMT', text, url: link }).catch(() => copyRoomLink());
    } else {
      copyRoomLink();
    }
  }
  function handleStatus(st) {
    if (!state.roomCode) return;
    if (st.phase === 'ready') {
      state.transportReady = true;
      state.everReady = true;
      state.lastHelloAt = 0;
      send(buildHello());
      if (!state.isHost) send({ t: 'state_req' });
      updateStatusUi();
    } else if (st.phase === 'connecting') {
      state.transportReady = false;
      updateStatusUi();
    }
  }
  function handleMessage(msg) {
    if (!msg || typeof msg !== 'object') return;
    const type = msg.t || '';
    if (type === 'room_full') { showModal('room-full', true); return; }
    if (type === 'room_closed') { markClosedCode(state.roomCode); toast('میزبان اتاق را بست.'); leaveRoom(); return; }
    const from = msg.from || '';
    if (!from || from === state.clientId) return;
    const to = msg.to || '';
    if (to && to !== state.clientId) return;
    if (state.blocked && state.blocked.has(from)) return;
    const now = Date.now();
    const msgName = String(msg.name || '').trim();
    if (type === 'kick') { if (!state.isHost && to === state.clientId) { toast('میزبان شما را از اتاق حذف کرد.'); leaveRoom(); } return; }
    let peer = state.peers.get(from);
    let isNewPeer = false;
    if (!peer) {
      isNewPeer = true;
      if (state.peers.size >= 7) {
        if (!to) send({ t: 'full', to: from });
        return;
      }
      const roleHost = msg.role === 'host';
      if (roleHost) state.hostId = from;
      peer = { id: from, name: msgName || 'کاربر', lastSeen: now, typing: false, typingUntil: 0, role: roleHost ? 'host' : 'guest' };
      state.peers.set(from, peer);
      if (state.isHost) {
        send({ t: 'join_ok', to: from, name: state.name || 'کاربر', role: 'host' });
        sendStateTo(from);
      }
      renderPeople();
    } else {
      peer.lastSeen = now;
      if (msg.role === 'host') { peer.role = 'host'; state.hostId = from; }
      if (msgName && msgName !== peer.name) { peer.name = msgName; renderPeople(); renderMessages(); }
    }
    if (typeof msg.typing === 'boolean') {
      peer.typing = msg.typing;
      peer.typingUntil = msg.typing ? now + 4500 : 0;
      if (msg.typing) peerTalkStarted();
      renderTyping(); renderPeople();
    }
    if (type === 'hello' && msg.ts) {
      send({ t: 'time', to: from, echoTs: Number(msg.ts) || 0, ts: Date.now() });
    }
    switch (type) {
      case 'hello':
      case 'presence':
        break;
      case 'state_req': if (state.isHost && !isNewPeer) sendStateTo(from); break;
      case 'time': {
        const echo = Number(msg.echoTs) || 0;
        if (state.helloSentTs.has(echo)) {
          state.helloSentTs.delete(echo);
          state.clockOffsetMs = C.estimateClockOffset(echo, Number(msg.ts) || 0, echo, Date.now());
        }
        break;
      }
      case 'music_req': if (isMaster()) handleMusicRequest(msg, from, false); break;
      case 'music_q': applyMusicBroadcast(msg); break;
      case 'music_nack': if (msg.to === state.clientId) toast(musicReasonText(msg.reason)); break;
      case 'music_ready': break;
      case 'music_list': applyLegacyMusicList(msg.tracks); break;
      case 'sub_live': {
        const text = String(msg.text || '').trim().slice(0, 2000);
        state.remoteSubText = text;
        state.remoteSubUntil = text ? (Date.now() + 6000) : 0;
        updateSubtitleOverlay();
        break;
      }
      case 'chat': {
        const text = String(msg.text || '').trim().slice(0, 2000);
        if (text) {
          addMessage(text, false, peer.name);
          showLiveItem(peer.name, text, false);
          wmt.notify(peer.name, text);
        }
        break;
      }
      case 'lyrics': if (!isMusicRoom()) applyLyrics(msg.text, msg.title); break;
      case 'reaction': {
        const emoji = REACTION_EMOJI[String(msg.emoji || '')];
        const text = String(msg.text || '');
        if (emoji) showReaction(emoji, false, peer.name);
        else if (QUICK_TEXTS.includes(text)) showReaction(text, true, peer.name);
        break;
      }
      case 'sync': if (isMaster() || from === masterId()) applyRemoteSync(Number(msg.pos) || 0, !!msg.playing, !!msg.seek, Number(msg.at) || 0); break;
      case 'tick': if (!isMaster()) applyTick(Number(msg.pos) || 0, !!msg.playing, Number(msg.at) || 0); break;
      case 'source': if (msg.source) { applySource(msg.source); renderMusicPanel(); } break;
      case 'state': {
        if (isMusicRoom() && msg.musicQ) {
          const q = msg.musicQ;
          if (Number(q.rev || 0) > state.musicQueue.rev) {
            applyMusicQueueState({ rev: Number(q.rev) || 0, tracks: Array.isArray(q.tracks) ? q.tracks : [], cur: String(q.cur || ''), repeat: Number(q.repeat) || 0 }, {});
          }
        } else if (msg.musicTracks) applyLegacyMusicList(msg.musicTracks);
        if (msg.source) {
          applySource(msg.source);
          applyRoomPlayback(msg.pos, msg.playing);
          renderMusicPanel();
        } else {
          applyRoomPlayback(msg.pos, msg.playing);
        }
        break;
      }
      case 'full': if (to === state.clientId) showModal('room-full', true); break;
      case 'jpeg_cfg': showRemoteShare(from); break;
      case 'jpeg_frame': showRemoteShare(from, String(msg.data || '')); break;
      case 'jpeg_stop': hideRemoteShare(from); break;
      case 'bye': removePeer(from); break;
      default: break;
    }
    updateStatusUi();
    renderPeople();
  }
  wmt.room.onMessage(handleMessage);
  wmt.room.onStatus(handleStatus);

  setInterval(housekeeping, 500);
  function housekeeping() {
    if (!state.roomCode || !state.transportReady) return;
    const now = Date.now();
    if (now - state.lastHelloAt >= 1800) {
      state.lastHelloAt = now;
      send(buildHello());
    }
    let changed = false;
    for (const [id, p] of Array.from(state.peers.entries())) {
      if (now - p.lastSeen > 9000) { state.peers.delete(id); changed = true; continue; }
      if (p.typing && p.typingUntil && now > p.typingUntil) { p.typing = false; p.typingUntil = 0; changed = true; }
    }
    if (changed) { renderPeople(); renderTyping(); updateStatusUi(); }
    if (isMaster() && state.loaded && state.peers.size > 0 && now - state.lastTickAt >= 1000) {
      state.lastTickAt = now;
      send({ t: 'tick', pos: currentPosMs(), playing: wantsPlaying(), at: Date.now() });
    }
    if (state.mediaKind !== 'music' && state.loaded && state.videoProgressKey && now - state.lastProgressSave >= 1000) {
      saveVideoProgressNow(false);
    }
    updateStatusUi();
  }

  // ---------------------------------------------------------------- room entry / exit
  function codeNorm(code) {
    if (typeof R !== 'undefined' && R.normalizeCode) return R.normalizeCode(code);
    if (typeof normalizeCode === 'function') return normalizeCode(code);
    return String(code || '').toUpperCase();
  }
  function loadClosedCodes() {
    try { return JSON.parse(localStorage.getItem('wmt_closed_rooms') || '[]'); } catch (_) { return []; }
  }
  function isClosedCode(code) {
    const n = codeNorm(code);
    return !!n && loadClosedCodes().includes(n);
  }
  function markClosedCode(code) {
    const n = codeNorm(code);
    if (!n) return;
    try {
      const list = loadClosedCodes();
      if (!list.includes(n)) {
        list.push(n);
        localStorage.setItem('wmt_closed_rooms', JSON.stringify(list.slice(-200)));
      }
      const rest = loadRecent().filter(r => codeNorm(r.code) !== n);
      localStorage.setItem('wmt_recent_rooms', JSON.stringify(rest));
    } catch (_) {}
  }
  function syncRoomMiniUi() {
    const el = $('web-mini-player');
    if (!el) return;
    const on = !!state.minimized && !!state.roomCode;
    el.classList.toggle('hidden', !on);
    if (!on) return;
    const isMus = isMusicRoom();
    el.classList.toggle('is-music', isMus);
    const slot = $('web-mini-video-slot');
    const musArt = $('web-mini-music-art');
    if (slot) slot.classList.toggle('hidden', isMus);
    if (musArt) musArt.classList.toggle('hidden', !isMus);
    const prevBtn = $('web-mini-prev');
    const nextBtn = $('web-mini-next');
    if (prevBtn) prevBtn.classList.toggle('hidden', !isMus);
    if (nextBtn) nextBtn.classList.toggle('hidden', !isMus);
    const curTrack = isMus ? (state.musicTracks.find(t => t.id === state.currentTrackId) || state.musicTracks[0] || null) : null;
    const covImg = $('web-mini-cover-img');
    const covGlyph = $('web-mini-music-glyph');
    if (isMus && covImg) {
      const cov = curTrack ? trackCoverSrc(curTrack) : '';
      if (cov) {
        covImg.src = cov;
        covImg.classList.remove('hidden');
        if (covGlyph) covGlyph.classList.add('hidden');
      } else {
        covImg.src = '';
        covImg.classList.add('hidden');
        if (covGlyph) covGlyph.classList.remove('hidden');
      }
    }
    const titleEl = $('web-mini-title');
    if (titleEl) {
      if (isMus) titleEl.textContent = (curTrack && curTrack.title) ? curTrack.title : 'اتاق موزیک';
      else titleEl.textContent = (state.source && state.source.title) ? state.source.title : 'اتاق ویدیو';
    }
    const subEl = $('web-mini-subtext');
    if (subEl) {
      subEl.textContent = prettyCode(state.roomCode) + ' · ' + (1 + state.peers.size) + '/8';
    }
    const playBtn = $('web-mini-play');
    if (playBtn) {
      const playing = wantsPlaying();
      playBtn.innerHTML = playing
        ? '<svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>'
        : '<svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>';
    }
  }
  function minimizeRoom() {
    if (!state.roomCode) return;
    state.minimized = true;
    const isMus = isMusicRoom();
    const slot = $('web-mini-video-slot');
    if (!isMus && slot && video && video.parentElement !== slot) {
      slot.appendChild(video);
    }
    const box = $('web-mini-player');
    if (box) { box.style.left = '16px'; box.style.top = ''; box.style.bottom = '16px'; }
    syncRoomMiniUi();
    showScreen('home');
    renderRecent();
  }
  function restoreRoom() {
    const stage = $('stage');
    if (stage && video && video.parentElement !== stage) {
      stage.insertBefore(video, stage.firstChild);
    }
    state.minimized = false;
    syncRoomMiniUi();
    if ($('web-mini-sub')) { $('web-mini-sub').classList.add('hidden'); $('web-mini-sub').textContent = ''; }
    if (state.roomCode) {
      showScreen('room');
      resetControlsTimer();
    }
  }
  function enterRoom(code, isHost, bothLocal, music) {
    if (isClosedCode(code)) { toast('این اتاق بسته شده و کد آن دیگر معتبر نیست.'); return; }
    if (state.roomCode === code && state.minimized && !!music === (state.mediaKind === 'music')) {
      restoreRoom();
      return;
    }
    if (state.minimized) restoreRoom();
    saveVideoProgressNow(false);
    state.roomCode = code;
    state.isHost = isHost;
    state.mediaKind = music ? 'music' : 'video';
    state.musicTracks = [];
    state.currentTrackId = '';
    state.musicQueue = { rev: 0, tracks: [], cur: '', repeat: 0 };
    state.musicLocalFiles = {};
    state.audioPool = [];
    state.musicSeenReqs = new Set();
    state.musicReqSeq = 0;
    state.clockOffsetMs = 0;
    state.helloSentTs = new Set();
    state.lyricsText = '';
    state.lyricsTitle = '';
    state.focusMode = false;
    state.controlsVisible = true;
    if ($('screen-room')) { $('screen-room').classList.toggle('music-room-active', !!music); $('screen-room').classList.remove('film-ui-hidden', 'film-focus-mode'); }
    if ($('music-panel')) $('music-panel').classList.toggle('hidden', !music);
    if ($('btn-source')) $('btn-source').classList.toggle('hidden', !!music);
    if ($('btn-subs')) $('btn-subs').classList.toggle('hidden', !!music);
    if ($('btn-lyrics')) $('btn-lyrics').classList.toggle('hidden', !!music);
    renderMusicPanel();
    state.bothLocal = !!bothLocal;
    state.localCopyUrl = '';
    state.localCopyName = '';
    state.pendingBothTitle = '';
    state.conn = 'connecting';
    state.transportReady = false;
    state.everReady = false;
    state.peers.clear();
    state.blocked.clear();
    state.messages = [];
    state.unread = 0;
    state.drawerOpen = false;
    state.drawerTab = 'chat';
    state.typingLocal = false;
    state.lastLocalAction = 0;
    state.lastRemoteSeek = 0;
    state.lastHelloAt = 0;
    state.lastTickAt = 0;
    destroyVideo();
    $('chat-input').value = '';
    video.style.filter = 'none';
    wmt.room.connect(code, state.clientId);
    showScreen('room');
    $('empty-code').textContent = prettyCode(code);
    $('empty-actions').innerHTML = '';
    const btn = document.createElement('button');
    btn.className = 'btn primary big';
    btn.textContent = music ? 'افزودن موزیک' : (state.bothLocal ? 'انتخاب نسخه‌ی فیلم خودت' : 'انتخاب لینک فیلم');
    btn.addEventListener('click', () => { if (state.mediaKind === 'music') openMusicDialog(); else openSourceDialog(); });
    $('empty-actions').appendChild(btn);
    $('empty-prompt').textContent = music
      ? 'لینک مستقیم صوتی اضافه کن یا فایل مشترک هر دو دستگاه را انتخاب کن.'
      : (state.bothLocal
        ? 'هر دو فیلم را دارید: هر دستگاه نسخه‌ی محلی خودش را پخش می‌کند و فقط کنترل و چت از اینترنت رد می‌شود.'
        : 'کد اتاق را برای بقیه بفرست تا وارد شوند.');
    $('btn-close-room').classList.toggle('hidden', !isHost);
    stopShare();
    hideRemoteShare();
    rememberRoom(code, isHost, state.bothLocal, !!music);
    updateRoomHeader();
    renderMessages();
    renderPeople();
    renderTyping();
    updateStatusUi();
    updateControls();
    resetControlsTimer();
  }
  let renameRoomEntry = null;
  function sameRecentRoom(a, b) {
    return a.code === b.code && !!a.isHost === !!b.isHost && !!a.bothLocal === !!b.bothLocal && !!a.music === !!b.music;
  }
  function rememberRoom(code, isHost, bothLocal, music) {
    try {
      const old = loadRecent().find(r => sameRecentRoom(r, { code, isHost: !!isHost, bothLocal: !!bothLocal, music: !!music }));
      let list = loadRecent().filter(r => !sameRecentRoom(r, { code, isHost: !!isHost, bothLocal: !!bothLocal, music: !!music }));
      list.unshift({ code, isHost: !!isHost, bothLocal: !!bothLocal, music: !!music, roomName: (old && old.roomName) || '', ts: Date.now() });
      list = list.slice(0, 8);
      localStorage.setItem('wmt_recent_rooms', JSON.stringify(list));
      renderRecent();
    } catch (_) {}
  }
  function loadRecent() {
    try { return JSON.parse(localStorage.getItem('wmt_recent_rooms') || '[]'); } catch (_) { return []; }
  }
  function openRoomRename(r) {
    renameRoomEntry = r;
    const inp = $('room-name-input');
    if (inp) inp.value = r.roomName || '';
    showModal('dialog-room-name', true);
    if (inp) setTimeout(() => inp.focus(), 30);
  }
  function renderRecent() {
    const card = $('recent-card');
    const list = $('recent-list');
    if (!card || !list) return;
    const rooms = loadRecent().filter(r => !isClosedCode(r.code));
    card.classList.toggle('hidden', rooms.length === 0);
    list.innerHTML = '';
    for (const r of rooms.slice(0, 5)) {
      const row = document.createElement('div');
      row.className = 'lib-row clickable';
      const info = document.createElement('div');
      info.className = 'lib-info';
      const nm = document.createElement('div');
      nm.className = 'lib-name';
      const customName = String(r.roomName || '').trim();
      nm.textContent = customName || prettyCode(r.code);
      const sub = document.createElement('div');
      sub.className = 'lib-size';
      sub.textContent = (customName ? prettyCode(r.code) + ' · ' : '') + (r.music ? 'اتاق موزیک · ' : (r.bothLocal ? 'هر دو فیلم را داریم · ' : '')) + (r.isHost ? 'میزبان' : 'مهمان');
      info.appendChild(nm); info.appendChild(sub);
      row.appendChild(info);
      const join = document.createElement('button');
      join.className = 'btn rejoin-btn small';
      join.textContent = 'ورود دوباره';
      join.addEventListener('click', (ev) => {
        ev.stopPropagation();
        if (!requireName()) return;
        enterRoom(r.code, !!r.isHost, !!r.bothLocal, !!r.music);
      });
      row.appendChild(join);
      const rename = document.createElement('button');
      rename.className = 'btn ghost small room-rename-btn';
      rename.title = 'تغییر نام اتاق';
      rename.setAttribute('aria-label', 'تغییر نام اتاق');
      rename.innerHTML = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>';
      rename.addEventListener('click', (ev) => { ev.stopPropagation(); openRoomRename(r); });
      row.appendChild(rename);
      const del = document.createElement('button');
      del.className = 'btn ghost small';
      del.textContent = 'حذف';
      del.addEventListener('click', (ev) => {
        ev.stopPropagation();
        const rest = loadRecent().filter(x => !(x.code === r.code && !!x.isHost === !!r.isHost && !!x.bothLocal === !!r.bothLocal && !!x.music === !!r.music));
        localStorage.setItem('wmt_recent_rooms', JSON.stringify(rest));
        renderRecent();
      });
      row.appendChild(del);
      row.addEventListener('click', () => { if (requireName()) enterRoom(r.code, !!r.isHost, !!r.bothLocal, !!r.music); });
      list.appendChild(row);
    }
  }
  function leaveRoom() {
    state.minimized = false;
    const stage = $('stage');
    if (stage && video && video.parentElement !== stage) {
      stage.insertBefore(video, stage.firstChild);
    }
    syncRoomMiniUi();
    try { send({ t: 'bye' }); } catch (_) {}
    wmt.room.disconnect();
    state.roomCode = '';
    state.transportReady = false;
    stopShare();
    hideRemoteShare();
    state.peers.clear();
    state.conn = 'disconnected';
    state.drawerOpen = false;
    state.focusMode = false;
    state.controlsVisible = true;
    destroyVideo();
    if ($('screen-room')) $('screen-room').classList.remove('music-room-active', 'film-ui-hidden', 'film-focus-mode');
    document.documentElement.classList.remove('force-landscape');
    showScreen('home');
    refreshLibrary();
  }
  function updateRoomHeader() {
    $('code-chip').textContent = prettyCode(state.roomCode);
  }
  function updateStatusUi() {
    const count = 1 + state.peers.size;
    $('people-count').textContent = count + '/8';
    const row = $('status-row');
    row.innerHTML = '';
    row.classList.toggle('status-lost', !state.transportReady && state.everReady);
    if (!state.transportReady) {
      row.appendChild(pill(state.everReady ? 'اتصال قطع شد؛ دوباره وصل می‌شوم...' : 'در حال اتصال...', true));
      return;
    }
    if (state.peers.size === 0) {
      row.appendChild(pill(state.isHost ? 'منتظر ورود بقیه...' : 'منتظر میزبان...', true));
    } else {
      row.appendChild(pill('متصل', false));
    }
    if (state.minimized) syncRoomMiniUi();
  }
  function pill(text, spinner) {
    const d = document.createElement('div');
    d.className = 'status-pill';
    d.textContent = (spinner ? '⏳ ' : '✓ ') + text;
    return d;
  }

  // ---------------------------------------------------------------- local controls
  function localSync(pos, playing, seek) {
    state.sleepHold = false;
    try { video.playbackRate = 1; } catch (_) {}
    state.lastLocalAction = Date.now();
    broadcastSync(pos, playing, seek);
    clearTimeout(localSync._r1);
    clearTimeout(localSync._r2);
    if (playing) {
      localSync._r1 = setTimeout(() => {
        if (state.loaded && !video.paused) broadcastSync(currentPosMs(), true, false);
      }, 500);
      localSync._r2 = setTimeout(() => {
        if (state.loaded && !video.paused) broadcastSync(currentPosMs(), true, false);
      }, 1200);
    }
  }
  function togglePlay() {
    if (!state.loaded) return;
    let pos = currentPosMs();
    let playing;
    let seekFlag = false;
    if (video.ended) { seekVideo(0); pos = 0; playVideo(); playing = true; seekFlag = true; }
    else if (!video.paused) { pauseVideo(); playing = false; }
    else { playVideo(); playing = true; }
    localSync(pos, playing, seekFlag);
    updateControls();
  }
  function seekTo(ms) {
    if (!state.loaded) return;
    const dur = durationMs();
    let t = Math.max(0, Math.round(ms));
    if (dur > 0) t = Math.min(t, dur);
    seekVideo(t);
    localSync(t, wantsPlaying(), true);
    updateControls();
  }
  function skipBy(delta) { if (state.loaded) seekTo(currentPosMs() + delta); }
  function setUrlSource(raw) {
    const url = String(raw || '').trim();
    if (!/^https?:\/\//i.test(url)) return false;
    const title = url.split('?')[0].replace(/\/+$/, '').split('/').pop() || url;
    const src = { kind: 'url', url, title };
    applySource(src);
    send({ t: 'source', source: src });
    return true;
  }
  async function useLibraryFilm(film) {
    const res = await wmt.library.serve(film.id);
    if (!res || res.error) { toast('پخش فیلم ممکن نشد'); return; }
    if (state.bothLocal) {
      state.localCopyUrl = res.url;
      state.localCopyName = film.name;
      const src = { kind: 'both', title: film.name, url: '' };
      applySource(src, res.url);
      send({ t: 'source', source: src });
      return;
    }
    const src = { kind: 'lan', url: res.lanUrl || res.url, title: film.name };
    applySource(src, res.url);
    send({ t: 'source', source: src });
  }

  function syncRailVisibility() {
    const rail = $('reaction-rail');
    if (rail) rail.classList.remove('dim');
    layoutReactionRail();
  }
  function layoutReactionRail() {
    const stage = $('stage');
    if (!stage) return;
    const er = document.querySelector('.emoji-rail');
    const wr = document.querySelector('.word-rail');
    if (!er || !wr) return;
    const w = stage.clientWidth, h = stage.clientHeight;
    if (w <= h) { er.style.left = ''; wr.style.right = ''; return; }
    const aspect = (video.videoWidth && video.videoHeight) ? (video.videoWidth / video.videoHeight) : (16 / 9);
    const boxAspect = h > 0 ? (w / h) : aspect;
    const sideBar = boxAspect > aspect ? Math.max(0, (w - h * aspect) / 2) : 0;
    er.style.left = (sideBar >= 34 ? Math.max(2, (sideBar - 32) / 2) : 4) + 'px';
    wr.style.right = (sideBar >= 64 ? Math.max(2, (sideBar - 64) / 2) : 4) + 'px';
  }
  function updateControls() {
    $('btn-play').innerHTML = wantsPlaying()
      ? '<svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>'
      : '<svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>';
    const mp = $('mini-play');
    if (mp) mp.textContent = wantsPlaying() ? 'توقف' : 'پخش';
    if (state.mediaKind === 'music') renderMusicPanel();
    const hiddenUi = !state.controlsVisible;
    $('controls-layer').classList.toggle('dim', hiddenUi);
    const roomEl = $('screen-room');
    if (roomEl) roomEl.classList.toggle('film-ui-hidden', hiddenUi && !isMusicRoom());
    syncRailVisibility();
    if (wmt.setPlaying) {
      const pl = wantsPlaying();
      if (state._lastPlayingForMini !== pl) { state._lastPlayingForMini = pl; wmt.setPlaying(pl); }
    }
    updateTimes();
    if (state.minimized) syncRoomMiniUi();
    if (wantsPlaying()) resetControlsTimer();
    syncWakeLock(wantsPlaying());
  }
  let sliderDragging = false;
  let musicSeekDragging = false;
  function updateTimes() {
    const dur = durationMs();
    const slider = $('seek-slider');
    const cur = sliderDragging ? Number(slider.value) / 1000 * dur : currentPosMs();
    $('time-cur').textContent = fmtTime(cur);
    $('time-dur').textContent = fmtTime(dur);
    const val = sliderDragging ? Number(slider.value) : (dur > 0 ? Math.round(cur / dur * 1000) : 0);
    if (!sliderDragging) slider.value = String(val);
    slider.style.setProperty('--seek-pct', (Math.max(0, Math.min(1000, val)) / 10).toFixed(2) + '%');
    if ($('music-time-cur')) $('music-time-cur').textContent = fmtTime(musicSeekDragging ? Number($('music-seek').value) / 1000 * dur : cur);
    if ($('music-time-dur')) $('music-time-dur').textContent = fmtTime(dur);
    if ($('music-seek') && !musicSeekDragging) $('music-seek').value = dur > 0 ? String(Math.round(cur / dur * 1000)) : '0';
  }
  function updateSubtitleOverlay() {
    const el = $('subtitle-overlay');
    if (!el) return;
    if (state.subtitlesOff) { el.classList.add('hidden'); el.textContent = ''; return; }
    let merged = '';
    if (state.externalSub && Array.isArray(state.externalSub.cues) && window.WMSubtitles) {
      const t = (Number(video.currentTime) || 0) * 1000 + (Number(state.subOffset) || 0);
      const cue = window.WMSubtitles.findCue(state.externalSub.cues, t);
      if (cue) merged = cue.text;
    }
    if (!merged) {
      const texts = [];
      try {
        const tracks = video.textTracks;
        if (tracks && !state.externalSub) {
          const targetSec = Math.max(0, (Number(video.currentTime) || 0) + (Number(state.subOffset) || 0) / 1000);
          for (let i = 0; i < tracks.length; i++) {
            const t = tracks[i];
            if (t.kind !== 'subtitles' && t.kind !== 'captions') continue;
            if (t.mode !== 'showing' && t.mode !== 'hidden') continue;
            if (t.cues && t.cues.length) {
              for (let j = 0; j < t.cues.length; j++) {
                const c = t.cues[j];
                if (c.startTime <= targetSec && c.endTime >= targetSec) {
                  const txt = String(c.text || '').replace(/<[^>]+>/g, '').trim();
                  if (txt) texts.push(txt);
                }
              }
            } else if (t.activeCues) {
              for (let j = 0; j < t.activeCues.length; j++) {
                const c = t.activeCues[j];
                const txt = String(c.text || '').replace(/<[^>]+>/g, '').trim();
                if (txt) texts.push(txt);
              }
            }
          }
        }
      } catch (_) {}
      merged = Array.from(new Set(texts)).join('\n').trim();
    }
    if (!merged && !state.externalSub && state.remoteSubText && Date.now() < (state.remoteSubUntil || 0)) {
      merged = state.remoteSubText;
    }
    if (merged) { el.textContent = merged; el.classList.remove('hidden'); }
    else { el.classList.add('hidden'); el.textContent = ''; }
    const miniSub = $('web-mini-sub');
    if (miniSub) {
      if (state.minimized && !isMusicRoom() && merged) { miniSub.textContent = merged; miniSub.classList.remove('hidden'); }
      else { miniSub.textContent = ''; miniSub.classList.add('hidden'); }
    }
  }
  video.addEventListener('timeupdate', updateSubtitleOverlay);
  video.addEventListener('seeked', updateSubtitleOverlay);
  video.addEventListener('play', updateSubtitleOverlay);
  setInterval(() => { updateTimes(); updateSubtitleOverlay(); }, 200);
  function syncForcedLandscape() {
    const html = document.documentElement;
    if (state.focusMode && window.innerHeight > window.innerWidth) {
      html.classList.add('force-landscape');
      html.style.setProperty('--fl-w', window.innerWidth + 'px');
      html.style.setProperty('--fl-h', window.innerHeight + 'px');
    } else {
      html.classList.remove('force-landscape');
    }
  }
  function lockLandscape() {
    try {
      if (screen.orientation && screen.orientation.lock) {
        screen.orientation.lock('landscape').catch(() => {});
      }
    } catch (_) {}
    syncForcedLandscape();
    setTimeout(syncForcedLandscape, 250);
    setTimeout(syncForcedLandscape, 700);
  }
  function unlockLandscape() {
    try {
      if (screen.orientation && screen.orientation.unlock) screen.orientation.unlock();
    } catch (_) {}
    document.documentElement.classList.remove('force-landscape');
  }
  function applyUiVisibility() {
    const hidden = !state.controlsVisible;
    const room = $('screen-room');
    if (room) room.classList.toggle('film-ui-hidden', hidden && !isMusicRoom());
    $('controls-layer').classList.toggle('dim', hidden);
    syncRailVisibility();
  }
  function applyFocusMode() {
    const room = $('screen-room');
    state.controlsVisible = !state.focusMode;
    if (room) room.classList.toggle('film-ui-hidden', !!state.focusMode);
    applyUiVisibility();
    if (!state.focusMode) {
      unlockLandscape();
      resetControlsTimer();
    }
  }
  function exitFocusMode(exitFs = true) {
    const was = state.focusMode;
    state.focusMode = false;
    state.controlsVisible = true;
    applyUiVisibility();
    unlockLandscape();
    if (exitFs && document.fullscreenElement) document.exitFullscreen().catch(() => {});
    if (was) updateControls();
  }
  function showControls() {
    if (!state.loaded) return;
    state.controlsVisible = true;
    applyUiVisibility();
  }
  function resetControlsTimer() {
    clearTimeout(state.controlsTimer);
    if (isMusicRoom()) state.controlsVisible = true;
  }
  // UI is toggled only by a single click on the picture (no hover auto-show).

  // ---------------------------------------------------------------- gestures on video
  const stage = $('stage');
  let drag = null;
  let hudTimer = null;
  function showHud(html, keep) {
    const hud = $('hud');
    hud.innerHTML = html;
    hud.classList.remove('hidden');
    clearTimeout(hudTimer);
    if (!keep) hudTimer = setTimeout(() => hud.classList.add('hidden'), 1300);
  }
  function hideHud() { clearTimeout(hudTimer); $('hud').classList.add('hidden'); }
  stage.addEventListener('pointerdown', (e) => {
    if (!state.loaded) return;
    if (e.target.closest('button, input, .panel, .modal, .room-top, .room-bottom')) return;
    const rect = stage.getBoundingClientRect();
    drag = {
      id: e.pointerId, startX: e.clientX - rect.left, startY: e.clientY - rect.top,
      w: rect.width, h: rect.height, dx: 0, dy: 0, mode: 0,
      zone: (e.clientX - rect.left) >= rect.width / 2 ? 'volume' : 'brightness',
      startPos: currentPosMs(),
      startVol: video.volume,
      startBright: state.brightness,
      target: currentPosMs()
    };
    try { stage.setPointerCapture(e.pointerId); } catch (_) {}
  });
  stage.addEventListener('pointermove', (e) => {
    if (!drag || e.pointerId !== drag.id) return;
    drag.dx = e.clientX - (stage.getBoundingClientRect().left + drag.startX);
    drag.dy = e.clientY - (stage.getBoundingClientRect().top + drag.startY);
    if (drag.mode === 0) {
      if (Math.abs(drag.dx) + Math.abs(drag.dy) < 7) return;
      drag.mode = Math.abs(drag.dx) >= Math.abs(drag.dy) ? 'seek' : drag.zone;
    }
    if (drag.mode === 'seek') {
      const dur = durationMs();
      const windowMs = dur > 0 ? Math.min(300000, Math.max(60000, dur * 0.25)) : 120000;
      let target = drag.startPos + (drag.dx / drag.w) * windowMs;
      target = dur > 0 ? Math.max(0, Math.min(dur, target)) : Math.max(0, target);
      drag.target = target;
      state.pendingSeek = target;
      const delta = target - drag.startPos;
      showHud(`<div class="hud-icon">${delta >= 0 ? '⏩' : '⏪'}</div><div class="hud-big">${fmtTime(target)}</div><div class="hud-sub">${delta >= 0 ? '+' : '-'}${fmtTime(Math.abs(delta))}</div>`, true);
    } else if (drag.mode === 'volume') {
      const delta = -(drag.dy / drag.h) * 1.35;
      const v = Math.max(0, Math.min(1, drag.startVol + delta));
      video.volume = v;
      showHud(`<div class="hud-icon">🔊</div><div class="hud-bar"><i style="width:${Math.round(v * 100)}%"></i></div><div class="hud-sub">صدا ${Math.round(v * 100)}%</div>`, true);
    } else if (drag.mode === 'brightness') {
      const delta = -(drag.dy / drag.h) * 1.35;
      const b = Math.max(0.3, Math.min(1.5, drag.startBright + delta));
      state.brightness = b;
      video.style.filter = `brightness(${b})`;
      const percent = Math.round(((b - 0.3) / 1.2) * 100);
      showHud(`<div class="hud-icon">☀️</div><div class="hud-bar"><i style="width:${percent}%"></i></div><div class="hud-sub">نور صفحه ${percent}%</div>`, true);
    }
  });
  function endDrag(e) {
    if (!drag || (e && e.pointerId !== drag.id)) return;
    if (drag.mode === 'seek' && state.pendingSeek != null) {
      const t = state.pendingSeek;
      state.pendingSeek = null;
      seekTo(t);
      const delta = t - drag.startPos;
      showHud(`<div class="hud-icon">${delta >= 0 ? '⏩' : '⏪'}</div><div class="hud-big">${fmtTime(t)}</div><div class="hud-sub">${delta >= 0 ? '+' : '-'}${fmtTime(Math.abs(delta))}</div>`);
    } else if (drag.mode === 'volume' || drag.mode === 'brightness') {
      hideHud();
    }
    drag = null;
  }
  stage.addEventListener('pointerup', endDrag);
  stage.addEventListener('pointercancel', endDrag);
  stage.addEventListener('click', (e) => {
    if (!state.loaded || isMusicRoom()) return;
    if (e.target.closest('button, input, .panel, .modal, .room-top, .room-bottom')) return;
    state.controlsVisible = !state.controlsVisible;
    applyUiVisibility();
    updateControls();
  });

  // ---------------------------------------------------------------- chat & people UI
  function addMessage(text, mine, senderName) {
    state.messages.push({ text, mine, senderName, ts: Date.now() });
    if (state.messages.length > 300) state.messages.shift();
    if (!mine) {
      state.unread += 1;
      updateUnread();
    }
    renderMessages();
  }
  function updateUnread() {
    const b = $('unread-badge');
    b.textContent = state.unread > 9 ? '9+' : String(state.unread);
    b.classList.toggle('hidden', state.unread <= 0);
  }
  function renderMessages() {
    const box = $('messages');
    box.innerHTML = '';
    if (!state.messages.length) {
      const empty = document.createElement('div');
      empty.className = 'empty-chat';
      empty.textContent = 'هنوز پیامی نیست. سلام کن!';
      box.appendChild(empty);
      return;
    }
    for (const m of state.messages) {
      const wrap = document.createElement('div');
      wrap.className = 'msg ' + (m.mine ? 'mine' : 'theirs');
      if (!m.mine) {
        const name = document.createElement('div');
        name.className = 'msg-name';
        name.textContent = m.senderName || 'کاربر';
        wrap.appendChild(name);
      }
      const bubble = document.createElement('div');
      bubble.className = 'bubble';
      const text = document.createElement('div');
      text.textContent = m.text;
      bubble.appendChild(text);
      const time = document.createElement('div');
      time.className = 'msg-time';
      const d = new Date(m.ts);
      time.textContent = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
      bubble.appendChild(time);
      wrap.appendChild(bubble);
      box.appendChild(wrap);
    }
    box.scrollTop = box.scrollHeight;
  }
  function renderTyping() {
    const names = Array.from(state.peers.values()).filter(p => p.typing && p.typingUntil > Date.now()).map(p => p.name);
    const row = $('typing-row');
    const banner = $('typing-banner');
    if (!names.length) {
      row.classList.add('hidden'); row.textContent = '';
      if (banner) { banner.classList.add('hidden'); banner.textContent = ''; }
    } else {
      const text = names.join('، ') + ' در حال نوشتن است...';
      row.classList.remove('hidden'); row.textContent = text;
      if (banner) { banner.textContent = '' + text; banner.classList.remove('hidden'); }
    }
  }
  function renderPeople() {
    const list = $('people-list');
    list.innerHTML = '';
    const people = [{ id: state.clientId, name: state.name || 'تو', isMe: true, isMaster: isMaster() }]
      .concat(Array.from(state.peers.values()).map(p => ({ id: p.id, name: p.name, isMe: false, isMaster: masterId() === p.id })));
    for (const p of people) {
      const row = document.createElement('div');
      row.className = 'person';
      const avatar = document.createElement('div');
      avatar.className = 'avatar';
      avatar.textContent = (p.name || '?').trim().slice(0, 1).toUpperCase() || '?';
      const info = document.createElement('div');
      info.className = 'person-info';
      const nm = document.createElement('div');
      nm.className = 'person-name';
      nm.textContent = p.name;
      if (p.isMe || p.isMaster) {
        const tag = document.createElement('span');
        tag.className = 'tag';
        tag.textContent = p.isMaster ? 'میزبان' : 'تو';
        nm.appendChild(tag);
      }
      const sub = document.createElement('div');
      sub.className = 'person-sub';
      sub.textContent = 'در اتاق';
      info.appendChild(nm);
      info.appendChild(sub);
      row.appendChild(avatar);
      row.appendChild(info);
      if (state.isHost && !p.isMe) {
        const kick = document.createElement('button');
        kick.className = 'btn ghost small';
        kick.textContent = 'حذف';
        kick.addEventListener('click', () => kickPeer(p.id));
        row.appendChild(kick);
      }
      list.appendChild(row);
    }
    $('people-count').textContent = people.length + '/8';
  }
  function openDrawer(tab) {
    state.drawerOpen = true;
    state.drawerTab = tab;
    $('panel').classList.add('open');
    $('film-area').classList.add('shrunk');
    $('tab-chat').classList.toggle('active', tab === 'chat');
    $('tab-people').classList.toggle('active', tab === 'people');
    $('pane-chat').classList.toggle('hidden', tab !== 'chat');
    $('pane-people').classList.toggle('hidden', tab !== 'people');
    if (tab === 'chat') { state.unread = 0; updateUnread(); $('messages').scrollTop = $('messages').scrollHeight; }
    renderPeople();
  }
  function closeDrawer() {
    state.drawerOpen = false;
    $('panel').classList.remove('open');
    $('film-area').classList.remove('shrunk');
  }

  // ---------------------------------------------------------------- library
  async function refreshLibrary() {
    try { state.library = await wmt.library.list(); } catch (_) { state.library = []; }
    renderLibrary();
  }
  function fmtSize(bytes) { return bytes > 0 ? (bytes / 1048576).toFixed(1) + ' MB' : ''; }
  function renderLibrary() {
    const targets = [$('home-library'), $('src-library')];
    for (const target of targets) {
      if (!target) continue;
      target.innerHTML = '';
      if (!state.library.length) {
        const empty = document.createElement('div');
        empty.className = 'muted small';
        empty.textContent = 'هنوز فیلمی در حافظه‌ی برنامه ذخیره نشده.';
        target.appendChild(empty);
        continue;
      }
      for (const film of state.library) {
        const row = document.createElement('div');
        row.className = 'lib-row';
        const icon = document.createElement('span');
        icon.className = 'lib-icon';
        icon.textContent = '🎬';
        const info = document.createElement('div');
        info.className = 'lib-info';
        const nm = document.createElement('div');
        nm.className = 'lib-name';
        nm.textContent = film.name;
        const sz = document.createElement('div');
        sz.className = 'lib-size';
        sz.textContent = fmtSize(film.size);
        info.appendChild(nm);
        info.appendChild(sz);
        const del = document.createElement('button');
        del.className = 'btn ghost small';
        del.textContent = 'حذف';
        del.addEventListener('click', async (ev) => {
          ev.stopPropagation();
          state.library = await wmt.library.remove(film.id);
          renderLibrary();
        });
        row.appendChild(icon);
        row.appendChild(info);
        row.appendChild(del);
        if (target.id === 'src-library') {
          row.classList.add('clickable');
          row.addEventListener('click', () => { showModal('dialog-source', false); useLibraryFilm(film); });
        }
        target.appendChild(row);
      }
    }
  }
  async function addFilmToLibrary() {
    toast('در حال کپی فیلم...');
    const res = await wmt.library.add();
    if (res && res.list) state.library = res.list;
    renderLibrary();
    if (res && res.error) toast('فیلم ذخیره نشد: ' + res.error);
    else if (res && !res.canceled) toast('فیلم در حافظه‌ی برنامه ذخیره شد');
    return res;
  }

  // ---------------------------------------------------------------- source / subtitle / jump dialogs
  function openSourceDialog() {
    if (state.mediaKind === 'music') { openMusicDialog(); return; }
    $('src-url-box').classList.add('hidden');
    $('url-error').classList.add('hidden');
    $('url-input').value = '';
    refreshLibrary().then(() => showModal('dialog-source', true));
  }
  function renderSubsDialog() {
    const list = $('subs-list');
    list.innerHTML = '';
    const offRow = document.createElement('button');
    offRow.className = 'subs-row' + (state.subtitlesOff || !state.externalSub ? ' selected' : '');
    offRow.textContent = 'خاموش';
    offRow.addEventListener('click', () => {
      state.subtitlesOff = true;
      applyActiveSubtitle();
      renderSubsDialog();
    });
    list.appendChild(offRow);
    if (state.externalSub) {
      const row = document.createElement('button');
      row.className = 'subs-row' + (!state.subtitlesOff ? ' selected' : '');
      row.textContent = state.externalSub.name;
      row.addEventListener('click', () => {
        state.subtitlesOff = false;
        applyActiveSubtitle();
        renderSubsDialog();
      });
      list.appendChild(row);
      const rem = document.createElement('button');
      rem.className = 'btn ghost small';
      rem.textContent = 'حذف زیرنویس';
      rem.addEventListener('click', () => {
        state.externalSub = null;
        state.subtitlesOff = true;
        renderSubsDialog();
      });
      list.appendChild(rem);
    }
    $('subs-name').textContent = state.externalSub ? 'فایل فعلی: ' + state.externalSub.name : '';
  }

  // ---------------------------------------------------------------- support
  function loadSupport() {
    try { return JSON.parse(localStorage.getItem('wmt_support') || '[]'); } catch (_) { return []; }
  }
  function saveSupport() { localStorage.setItem('wmt_support', JSON.stringify(state.supportMessages.slice(-200))); }
  function renderSupport() {
    const box = $('support-chat');
    box.innerHTML = '';
    const add = (text, mine) => {
      const d = document.createElement('div');
      d.className = 'support-msg ' + (mine ? 'mine' : 'system');
      if (!mine) { const a = document.createElement('span'); a.className = 'support-avatar'; a.textContent = '💬'; d.appendChild(a); }
      const b = document.createElement('div');
      b.className = 'bubble';
      b.textContent = text;
      d.appendChild(b);
      box.appendChild(d);
    };
    add('سلام! سؤال یا مشکلت را اینجا بنویس. پیامت در تلگرام برای ربات @faamo_bot باز می‌شود و در اسرع وقت رسیدگی خواهد شد.', false);
    for (const m of state.supportMessages) add(m.text, true);
    box.scrollTop = box.scrollHeight;
  }
  function sendSupport() {
    const input = $('support-input');
    const text = input.value.trim();
    if (!text) return;
    state.supportMessages.push({ text, ts: Date.now() });
    saveSupport();
    input.value = '';
    renderSupport();
    wmt.openTelegram(text).then(ok => toast(ok ? 'تلگرام با متن پیام باز شد؛ آنجا ارسال را بزن.' : 'تلگرام باز نشد. متن پیام را کپی کن.'));
  }

  // ---------------------------------------------------------------- events wiring
  $('name-input').value = state.name;
  $('name-input').addEventListener('input', (e) => {
    state.name = e.target.value.slice(0, 24);
    localStorage.setItem('wmt_name', state.name);
    $('name-error').classList.add('hidden');
  });
  function requireName() {
    if (!state.name.trim()) {
      $('name-error').classList.remove('hidden');
      $('name-input').focus();
      return false;
    }
    return true;
  }
  $('btn-create').addEventListener('click', () => { if (!requireName()) return; let code = generateCode(); while (isClosedCode(code)) code = generateCode(); state.pendingMusic = false; enterRoom(code, true, $('both-local').checked, false); });
  if ($('btn-music-create')) $('btn-music-create').addEventListener('click', () => { if (!requireName()) return; let code = generateCode(); while (isClosedCode(code)) code = generateCode(); state.pendingMusic = true; enterRoom(code, true, false, true); state.pendingMusic = false; });
  if ($('btn-music-join')) $('btn-music-join').addEventListener('click', () => {
    if (!requireName()) return;
    state.pendingMusic = true;
    $('join-code').value = '';
    $('join-error').classList.add('hidden');
    showModal('dialog-join', true);
  });
  $('btn-join').addEventListener('click', () => {
    if (!requireName()) return;
    state.pendingMusic = false;
    $('join-code').value = '';
    $('join-error').classList.add('hidden');
    showModal('dialog-join', true);
  });
  $('join-cancel').addEventListener('click', () => showModal('dialog-join', false));
  $('join-ok').addEventListener('click', () => {
    const code = normalizeCode($('join-code').value);
    if (code.length !== 8) { $('join-error').classList.remove('hidden'); return; }
    if (isClosedCode(code)) {
      const err = $('join-error');
      if (err) { err.textContent = 'این اتاق توسط میزبان بسته شده و کد آن دیگر معتبر نیست.'; err.classList.remove('hidden'); }
      return;
    }
    showModal('dialog-join', false);
    enterRoom(code, false, state.pendingMusic ? false : $('both-local').checked, state.pendingMusic);
    state.pendingMusic = false;
  });
  $('btn-home-add').addEventListener('click', () => addFilmToLibrary());
  $('support-back').addEventListener('click', () => { switchMainTab(state.homeTab || 'watch'); refreshLibrary(); });
  $('support-send').addEventListener('click', sendSupport);
  $('support-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') sendSupport(); });

  $('btn-leave').addEventListener('click', leaveRoom);
  if ($('btn-copy-link')) $('btn-copy-link').addEventListener('click', copyRoomLink);
  if ($('btn-share-link')) $('btn-share-link').addEventListener('click', shareRoomLink);
  if ($('btn-share')) $('btn-share').addEventListener('click', () => { if (state.sharing) stopShare(); else startShare(); });
    // Screen sharing (JPEG frames over the room protocol; works between Web and Windows, viewable on Android)
  function updateShareButton() {
    const b = $('btn-share');
    if (b) { b.textContent = state.sharing ? '⏹️' : '🖥️'; b.classList.toggle('on', !!state.sharing); }
  }
  async function startShare() {
    try {
      if (!navigator.mediaDevices || !navigator.mediaDevices.getDisplayMedia) { toast('اشتراک صفحه در این دستگاه پشتیبانی نمی‌شود'); return; }
      const stream = await navigator.mediaDevices.getDisplayMedia({ video: true, audio: false });
      state.shareStream = stream;
      state.sharing = true;
      const v = document.createElement('video');
      v.muted = true;
      v.srcObject = stream;
      await v.play().catch(() => {});
      state.shareVideo = v;
      const canvas = document.createElement('canvas');
      const ctx = canvas.getContext('2d');
      send({ t: 'jpeg_cfg' });
      state.shareTimer = setInterval(() => {
        if (!state.sharing) return;
        const vw = v.videoWidth, vh = v.videoHeight;
        if (!vw || !vh) return;
        const W = 480, H = Math.max(1, Math.round(vh * W / vw));
        if (canvas.width !== W) canvas.width = W;
        if (canvas.height !== H) canvas.height = H;
        try { ctx.drawImage(v, 0, 0, W, H); } catch (_) { return; }
        const data = canvas.toDataURL('image/jpeg', 0.55).split(',')[1];
        if (data) send({ t: 'jpeg_frame', data });
      }, 600);
      const track = stream.getVideoTracks()[0];
      if (track) track.addEventListener('ended', stopShare);
      updateShareButton();
  window.addEventListener('resize', () => { layoutReactionRail(); });
  video.addEventListener('loadedmetadata', layoutReactionRail);
      toast('اشتراک صفحه شروع شد');
    } catch (e) {
      toast('اشتراک صفحه شروع نشد');
      stopShare();
    }
  }
  function stopShare() {
    const was = state.sharing || state.shareStream;
    state.sharing = false;
    if (state.shareTimer) { clearInterval(state.shareTimer); state.shareTimer = null; }
    try { if (state.shareStream) state.shareStream.getTracks().forEach(t => t.stop()); } catch (_) {}
    state.shareStream = null;
    state.shareVideo = null;
    if (was) { try { send({ t: 'jpeg_stop' }); } catch (_) {} }
    updateShareButton();
  }
  function showRemoteShare(from, b64) {
    state.remoteShareFrom = from;
    const el = $('remote-share');
    if (!el) return;
    el.classList.remove('hidden');
    if (b64) {
      const img = $('remote-share-img');
      if (img) img.src = 'data:image/jpeg;base64,' + b64;
    }
    const peer = state.peers.get(from);
    const label = $('remote-share-label');
    if (label) label.textContent = (peer && peer.name ? peer.name : 'کاربر') + ' در حال اشتراک صفحه است';
  }
  function hideRemoteShare(from) {
    if (from && state.remoteShareFrom && state.remoteShareFrom !== from) return;
    state.remoteShareFrom = '';
    const el = $('remote-share');
    if (el) el.classList.add('hidden');
    const img = $('remote-share-img');
    if (img) img.removeAttribute('src');
  }

  updateShareButton();
  $('btn-close-room').addEventListener('click', () => {
    if (!state.isHost) return;
    if (!confirm('اتاق برای همه بسته شود؟')) return;
    markClosedCode(state.roomCode);
    try { send({ t: 'room_closed' }, true); } catch (_) {}
    toast('اتاق برای همه بسته شد.');
    setTimeout(leaveRoom, 220);
  });
  // AI film picker (offline recommender + in-app DeepSeek window)
  const aiMy = new Set(JSON.parse(localStorage.getItem('wmt_ai_my') || '[]'));
  const aiPartner = new Set(JSON.parse(localStorage.getItem('wmt_ai_partner') || '[]'));
  function renderAiChips() {
    const AI = window.WMTWebAI;
    if (!AI) return;
    const build = (el, set) => {
      el.innerHTML = '';
      for (const g of AI.GENRES) {
        const b = document.createElement('button');
        b.className = 'chip' + (set.has(g) ? ' on' : '');
        b.textContent = AI.GENRE_FA[g] || g;
        b.addEventListener('click', () => { if (set.has(g)) set.delete(g); else set.add(g); saveAi(); renderAiChips(); });
        el.appendChild(b);
      }
    };
    build($('ai-my-genres'), aiMy);
    build($('ai-partner-genres'), aiPartner);
  }
  function saveAi() {
    localStorage.setItem('wmt_ai_my', JSON.stringify(Array.from(aiMy)));
    localStorage.setItem('wmt_ai_partner', JSON.stringify(Array.from(aiPartner)));
    localStorage.setItem('wmt_ai_liked', $('ai-liked').value || '');
  }
  function runAiRecommend() {
    const AI = window.WMTWebAI;
    if (!AI) return;
    saveAi();
    const likedIds = AI.matchLikedIds($('ai-liked').value);
    const recs = AI.recommend(aiMy, aiPartner, likedIds);
    const box = $('ai-results');
    box.innerHTML = '';
    if (!recs.length) {
      const d = document.createElement('div');
      d.className = 'muted small';
      d.textContent = 'چند ژانر انتخاب کن تا پیشنهاد بدهیم.';
      box.appendChild(d);
      return;
    }
    for (const r of recs) {
      const m = r.movie;
      const d = document.createElement('div');
      d.className = 'ai-result';
      const img = document.createElement('img');
      img.className = 'ai-poster';
      img.loading = 'lazy';
      img.alt = m.title;
      img.src = 'posters/' + m.id + '.jpg';
      const info = document.createElement('div');
      info.className = 'ai-info';
      const b = document.createElement('b');
      b.textContent = m.title + ' (' + m.year + ')';
      const sm = document.createElement('small');
      sm.textContent = (m.type === 'series' ? 'سریال' : 'فیلم') + ' · ' + m.genres.map(g => AI.GENRE_FA[g] || g).join('، ');
      const p2 = document.createElement('p');
      p2.textContent = m.descFa;
      info.appendChild(b); info.appendChild(sm); info.appendChild(p2);
      d.appendChild(img); d.appendChild(info);
      box.appendChild(d);
    }
  }
  function openAiTab() {
    $('ai-liked').value = localStorage.getItem('wmt_ai_liked') || '';
    renderAiChips();
    switchMainTab('ai');
  }
  function bindTabSwipe(el, onSwipe) {
    if (!el) return;
    let startX = 0, startY = 0, pointerId = null;
    el.addEventListener('pointerdown', (e) => {
      if (e.pointerType === 'mouse' && e.button !== 0) return;
      pointerId = e.pointerId; startX = e.clientX; startY = e.clientY;
    });
    el.addEventListener('pointerup', (e) => {
      if (pointerId == null || e.pointerId !== pointerId) return;
      pointerId = null;
      const dx = e.clientX - startX, dy = e.clientY - startY;
      if (Math.abs(dx) < 56 || Math.abs(dx) < Math.abs(dy) * 1.25) return;
      onSwipe(dx < 0 ? 1 : -1);
    });
    el.addEventListener('pointercancel', () => { pointerId = null; });
  }
  function switchMainTab(tab) {
    if (tab === 'support') { showScreen('support'); renderSupport(); return; }
    state.homeTab = 'watch';
    showScreen('home');
    $('tab-watch').classList.toggle('hidden', tab !== 'watch');
    $('main-tab-watch').classList.toggle('active', true);
  }
  if ($('main-tab-watch')) $('main-tab-watch').addEventListener('click', () => switchMainTab('watch'));
  if ($('main-tab-ai')) $('main-tab-ai').addEventListener('click', () => openAiTab());
  if ($('main-tab-support')) $('main-tab-support').addEventListener('click', () => switchMainTab('support'));
  bindTabSwipe(document.querySelector('.main-tabs'), () => { if (state.screen === 'home') switchMainTab('support'); });
  bindTabSwipe(document.querySelector('.panel .tabs'), () => {
    if (!state.drawerOpen) return;
    if (state.drawerTab === 'chat') openDrawer('people'); else openDrawer('chat');
  });
  if ($('ai-recommend')) $('ai-recommend').addEventListener('click', runAiRecommend);
  $('code-chip').addEventListener('click', () => wmt.copyText(prettyCode(state.roomCode)).then(() => toast('کد اتاق کپی شد')));
  $('btn-chat').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'chat') closeDrawer(); else openDrawer('chat'); });
  $('people-chip').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'people') closeDrawer(); else openDrawer('people'); });
  $('panel-close').addEventListener('click', closeDrawer);
  $('tab-chat').addEventListener('click', () => openDrawer('chat'));
  $('tab-people').addEventListener('click', () => openDrawer('people'));
  $('btn-source').addEventListener('click', openSourceDialog);
  $('btn-subs').addEventListener('click', () => { renderSubsDialog(); showModal('dialog-subs', true); });
  if ($('btn-subs-bar')) $('btn-subs-bar').addEventListener('click', () => { renderSubsDialog(); showModal('dialog-subs', true); });
  if ($('btn-lyrics') && $('lyrics-input')) {
    $('btn-lyrics').addEventListener('click', () => {
      if (state.mediaKind !== 'music') $('lyrics-input').click();
    });
    $('lyrics-input').addEventListener('change', (e) => {
      const f = e.target.files && e.target.files[0];
      if (!f) return;
      const reader = new FileReader();
      reader.onload = () => {
        const text = String(reader.result || '').slice(0, 60000);
        applyLyrics(text, f.name);
        send({ t: 'lyrics', text, title: f.name });
      };
      reader.readAsText(f);
      e.target.value = '';
    });
  }

  // Music room: direct links or shared local files.
  function openMusicDialog() {
    if (state.mediaKind !== 'music') return;
    const err = $('music-links-error'); if (err) err.classList.add('hidden');
    if ($('music-links-input')) $('music-links-input').value = '';
    if ($('music-both-files')) $('music-both-files').value = '';
    if ($('music-both-status')) $('music-both-status').textContent = '';
    if ($('music-upload-status')) $('music-upload-status').textContent = '';
    showModal('dialog-music', true);
  }
  if ($('btn-music-add')) $('btn-music-add').addEventListener('click', openMusicDialog);
  if ($('btn-music-upload-desktop')) $('btn-music-upload-desktop').addEventListener('click', uploadMusicDesktop);
  if ($('music-more-btn')) $('music-more-btn').addEventListener('click', (ev) => {
    ev.stopPropagation();
    if ($('music-sheet')) $('music-sheet').classList.toggle('hidden');
  });
  if ($('music-cover')) $('music-cover').addEventListener('click', () => {
    if ($('music-sheet')) $('music-sheet').classList.toggle('hidden');
  });
  if ($('music-sheet-close')) $('music-sheet-close').addEventListener('click', () => {
    if ($('music-sheet')) $('music-sheet').classList.add('hidden');
  });
  if ($('music-people-btn')) $('music-people-btn').addEventListener('click', () => {
    if (state.drawerOpen && state.drawerTab === 'people') closeDrawer(); else openDrawer('people');
  });
  if ($('music-seek')) {
    $('music-seek').addEventListener('input', () => { musicSeekDragging = true; updateTimes(); });
    $('music-seek').addEventListener('change', () => {
      const dur = durationMs();
      const target = Math.round((Number($('music-seek').value) / 1000) * dur);
      musicSeekDragging = false;
      if (dur > 0) seekTo(target);
      updateTimes();
    });
  }
  if ($('music-links-add')) $('music-links-add').addEventListener('click', () => {
    if (addMusicLinks($('music-links-input').value)) showModal('dialog-music', false);
  });
  if ($('music-both-files')) $('music-both-files').addEventListener('change', async (e) => {
    const files = e.target.files ? Array.from(e.target.files) : [];
    e.target.value = '';
    if (!files.length) return;
    await addBothAudioFiles(files);
    showModal('dialog-music', false);
  });
  if ($('music-dialog-close')) $('music-dialog-close').addEventListener('click', () => showModal('dialog-music', false));
  (function bindCoverflowSwipe() {
    const cf = $('music-coverflow');
    if (!cf) return;
    let startX = null, startY = null;
    cf.addEventListener('pointerdown', (e) => { startX = e.clientX; startY = e.clientY; });
    cf.addEventListener('pointerup', (e) => {
      if (startX == null) return;
      const dx = e.clientX - startX;
      const dy = e.clientY - (startY == null ? e.clientY : startY);
      startX = null; startY = null;
      if (Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy) * 1.2 && state.mediaKind === 'music' && state.musicTracks.length > 1) {
        skipMusic(dx < 0 ? 1 : -1);
      }
    });
    cf.addEventListener('pointercancel', () => { startX = null; startY = null; });
  })();
  if ($('music-prev')) $('music-prev').addEventListener('click', () => skipMusic(-1));
  if ($('music-next')) $('music-next').addEventListener('click', () => skipMusic(1));
  if ($('music-play')) $('music-play').addEventListener('click', toggleMusicPlay);
  if ($('music-repeat')) $('music-repeat').addEventListener('click', cycleMusicRepeat);
  if ($('btn-sub-delay')) $('btn-sub-delay').addEventListener('click', () => {
    applySubSettings(false);
    showModal('dialog-sub-delay', true);
  });
  document.querySelectorAll('[data-sub-delay]').forEach((btn) => {
    btn.addEventListener('click', () => setSubOffsetMs((Number(state.subOffset) || 0) + (Number(btn.getAttribute('data-sub-delay')) || 0)));
  });
  if ($('sub-delay-slider')) $('sub-delay-slider').addEventListener('input', (e) => setSubOffsetMs(Number(e.target.value) || 0));
  if ($('sub-delay-off')) $('sub-delay-off').addEventListener('click', () => setSubOffsetMs(0));
  if ($('sub-delay-close')) $('sub-delay-close').addEventListener('click', () => showModal('dialog-sub-delay', false));
  $('subs-close').addEventListener('click', () => showModal('dialog-subs', false));
  $('subs-add-btn').addEventListener('click', async () => {
    const res = await wmt.pickSubtitle();
    if (!res) return;
    const text = String(res.text || '');
    const cues = window.WMSubtitles.parse(text);
    state.externalSub = { name: res.name, cues, text: text.slice(0, 500000) };
    state.subtitlesOff = false;
    applyActiveSubtitle();
    renderSubsDialog();
    toast(cues.length ? ('زیرنویس اضافه شد (' + cues.length + ' خط)') : 'زیرنویس خالی یا نامعتبر بود');
  });
  $('src-close').addEventListener('click', () => showModal('dialog-source', false));
  $('src-url-btn').addEventListener('click', () => { $('src-url-box').classList.toggle('hidden'); $('url-input').focus(); });
  $('url-ok').addEventListener('click', () => {
    if (setUrlSource($('url-input').value)) { showModal('dialog-source', false); toast('فیلم برای همه تنظیم شد'); }
    else $('url-error').classList.remove('hidden');
  });
  $('src-add-btn').addEventListener('click', async () => {
    const res = await addFilmToLibrary();
    if (res && res.film) { showModal('dialog-source', false); useLibraryFilm(res.film); }
  });
  $('btn-play').addEventListener('click', togglePlay);
  $('btn-back10').addEventListener('click', () => skipBy(-10000));
  $('btn-fwd10').addEventListener('click', () => skipBy(10000));
  $('btn-jump').addEventListener('click', () => { $('jump-input').value = ''; $('jump-error').classList.add('hidden'); showModal('dialog-jump', true); $('jump-input').focus(); });
  $('jump-cancel').addEventListener('click', () => showModal('dialog-jump', false));
  $('jump-ok').addEventListener('click', () => {
    const ms = parseTime($('jump-input').value);
    if (ms == null) { $('jump-error').classList.remove('hidden'); return; }
    showModal('dialog-jump', false);
    seekTo(ms);
  });
  $('jump-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') $('jump-ok').click(); });
  function syncMiniUi(on) {
    document.body.classList.toggle('mini-mode', !!on);
    const bar = $('mini-bar');
    if (bar) bar.classList.toggle('hidden', !on);
    const p = $('mini-play');
    if (p) p.textContent = wantsPlaying() ? '⏸' : '▶';
  }
  if (wmt.mini && wmt.mini.onChanged) wmt.mini.onChanged(syncMiniUi);
  if ($('btn-pip')) $('btn-pip').addEventListener('click', () => { if (wmt.mini) wmt.mini.toggle(); else minimizeRoom(); });
  if ($('btn-room-mini')) $('btn-room-mini').addEventListener('click', minimizeRoom);
  if ($('music-mini-btn')) $('music-mini-btn').addEventListener('click', minimizeRoom);
  if ($('web-mini-restore')) $('web-mini-restore').addEventListener('click', (e) => { e.stopPropagation(); restoreRoom(); });
  if ($('web-mini-close')) $('web-mini-close').addEventListener('click', (e) => { e.stopPropagation(); leaveRoom(); });
  if ($('web-mini-play')) $('web-mini-play').addEventListener('click', (e) => { e.stopPropagation(); if (isMusicRoom()) toggleMusicPlay(); else togglePlay(); });
  if ($('web-mini-prev')) $('web-mini-prev').addEventListener('click', (e) => { e.stopPropagation(); skipMusic(-1); });
  if ($('web-mini-next')) $('web-mini-next').addEventListener('click', (e) => { e.stopPropagation(); skipMusic(1); });
  if ($('web-mini-player')) {
    const miniBox = $('web-mini-player');
    let dragId = null, startX = 0, startY = 0, baseL = 0, baseT = 0, moved = false;
    miniBox.addEventListener('pointerdown', (e) => {
      if (e.target.closest('button')) return;
      dragId = e.pointerId;
      moved = false;
      startX = e.clientX;
      startY = e.clientY;
      const r = miniBox.getBoundingClientRect();
      baseL = r.left;
      baseT = r.top;
      try { miniBox.setPointerCapture(dragId); } catch (_) {}
    });
    miniBox.addEventListener('pointermove', (e) => {
      if (dragId === null || e.pointerId !== dragId) return;
      const dx = e.clientX - startX;
      const dy = e.clientY - startY;
      if (Math.hypot(dx, dy) > 6) moved = true;
      if (!moved) return;
      const maxL = Math.max(8, window.innerWidth - miniBox.offsetWidth - 8);
      const maxT = Math.max(8, window.innerHeight - miniBox.offsetHeight - 8);
      miniBox.style.left = Math.max(8, Math.min(maxL, baseL + dx)) + 'px';
      miniBox.style.top = Math.max(8, Math.min(maxT, baseT + dy)) + 'px';
      miniBox.style.bottom = 'auto';
    });
    miniBox.addEventListener('pointerup', (e) => {
      if (dragId === null || e.pointerId !== dragId) return;
      dragId = null;
      if (!moved && !e.target.closest('button')) restoreRoom();
    });
    miniBox.addEventListener('pointercancel', () => { dragId = null; });
  }
  if ($('mini-restore')) $('mini-restore').addEventListener('click', () => { if (wmt.mini) wmt.mini.toggle(); });
  if ($('mini-play')) $('mini-play').addEventListener('click', togglePlay);
  if ($('mini-back10')) $('mini-back10').addEventListener('click', () => skipBy(-10000));
  if ($('mini-fwd10')) $('mini-fwd10').addEventListener('click', () => skipBy(10000));
  $('btn-fullscreen').addEventListener('click', () => {
    if (state.focusMode) { exitFocusMode(true); return; }
    state.focusMode = true;
    state.controlsVisible = false;
    applyUiVisibility();
    if (!document.fullscreenElement) {
      document.documentElement.requestFullscreen().then(lockLandscape).catch(lockLandscape);
    } else {
      lockLandscape();
    }
    lockLandscape();
    updateControls();
  });
  document.addEventListener('fullscreenchange', () => {
    if (!document.fullscreenElement && state.focusMode) exitFocusMode(false);
  });
  window.addEventListener('resize', syncForcedLandscape);
  window.addEventListener('orientationchange', syncForcedLandscape);
  $('full-ok').addEventListener('click', () => { showModal('room-full', false); leaveRoom(); });
  $('seek-slider').addEventListener('input', () => { sliderDragging = true; updateTimes(); });
  $('seek-slider').addEventListener('change', () => {
    sliderDragging = false;
    const dur = durationMs();
    if (dur > 0) seekTo(Number($('seek-slider').value) / 1000 * dur);
  });
  document.querySelectorAll('.reaction-btn').forEach((btn) => btn.addEventListener('click', () => sendReaction(btn.dataset.reaction)));
  document.querySelectorAll('.word-chip').forEach((btn) => btn.addEventListener('click', () => sendTextReaction(btn.dataset.word)));
  if ($('rail-chat')) $('rail-chat').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'chat') closeDrawer(); else openDrawer('chat'); });
  $('chat-send').addEventListener('click', () => { const t = $('chat-input').value; $('chat-input').value = ''; sendChat(t); });
  $('chat-input').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') { e.preventDefault(); const t = $('chat-input').value; $('chat-input').value = ''; sendChat(t); }
  });
  $('chat-input').addEventListener('input', () => {
    if ($('chat-input').value.trim()) notifyTyping(); else stopTyping();
  });
  document.addEventListener('keydown', (e) => {
    if (state.screen !== 'room' || e.target.matches('input, textarea')) return;
    if (e.code === 'Space') { e.preventDefault(); togglePlay(); }
    else if (e.code === 'ArrowRight') { e.preventDefault(); skipBy(5000); }
    else if (e.code === 'ArrowLeft') { e.preventDefault(); skipBy(-5000); }
  });

  function cueBackground() {
    const m = String(state.subBg || '').match(/rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)/);
    if (!m) return state.subBg;
    const baseA = m[4] === undefined ? 1 : Number(m[4]);
    const alpha = Math.max(0, Math.min(1, baseA * state.subOpacity));
    return 'rgba(' + m[1] + ',' + m[2] + ',' + m[3] + ',' + alpha.toFixed(3) + ')';
  }
  function formatOffsetLabel(ms) {
    const n = Math.round(Number(ms) || 0);
    if (!n) return '0 ثانیه';
    const sec = (n / 1000).toFixed(Math.abs(n) % 1000 === 0 ? 0 : 1).replace(/\.0$/, '');
    return (n > 0 ? '+' : '') + sec + ' ثانیه' + (n > 0 ? ' (جلوتر)' : ' (عقب‌تر)');
  }
  function parseOffsetSecToMs(raw) {
    const digits = String(raw || '').trim()
      .replace(/[۰-۹]/g, ch => String(ch.charCodeAt(0) - 0x06F0))
      .replace(/[٠-٩]/g, ch => String(ch.charCodeAt(0) - 0x0660))
      .replace(/[−–—]/g, '-')
      .replace(/[,٫،/]/g, '.');
    if (!digits || digits === '-' || digits === '+') return null;
    const sec = Number(digits);
    if (!Number.isFinite(sec)) return null;
    return Math.max(-300000, Math.min(300000, Math.round(sec * 1000)));
  }
  function setSubOffsetMs(ms, skipInputSync) {
    const clamped = Math.max(-300000, Math.min(300000, Math.round(Number(ms) || 0)));
    state.subOffset = clamped;
    localStorage.setItem('wmt_sub_offset', String(clamped));
    applySubSettings(skipInputSync);
    updateSubtitleOverlay();
  }
  function applySubSettings(skipInputSync) {
    document.documentElement.style.setProperty('--cue-size', state.subSize + 'px');
    document.documentElement.style.setProperty('--cue-bg', cueBackground());
    document.documentElement.style.setProperty('--cue-color', state.subColor);
    document.documentElement.style.setProperty('--cue-weight', state.subBold ? '800' : '500');
    if ($('sub-size')) $('sub-size').value = String(state.subSize);
    if ($('sub-size-val')) $('sub-size-val').textContent = String(state.subSize);
    if ($('sub-bg')) $('sub-bg').value = state.subBg;
    if ($('sub-opacity')) $('sub-opacity').value = String(Math.round(state.subOpacity * 100));
    if ($('sub-opacity-val')) $('sub-opacity-val').textContent = String(Math.round(state.subOpacity * 100));
    if ($('sub-color')) $('sub-color').value = state.subColor;
    if ($('sub-bold')) $('sub-bold').checked = !!state.subBold;
    const offMs = Math.round(Number(state.subOffset) || 0);
    if ($('sub-offset')) $('sub-offset').value = String(Math.max(-60000, Math.min(60000, offMs)));
    if ($('sub-offset-val')) $('sub-offset-val').textContent = formatOffsetLabel(offMs);
    if ($('sub-delay-val')) $('sub-delay-val').textContent = formatOffsetLabel(offMs);
    if ($('sub-delay-slider')) $('sub-delay-slider').value = String(Math.max(-60000, Math.min(60000, offMs)));
    if ($('sub-offset-input') && !skipInputSync && document.activeElement !== $('sub-offset-input')) {
      const s = (offMs / 1000).toFixed(offMs % 1000 === 0 ? 0 : 2).replace(/0+$/, '').replace(/\.$/, '');
      $('sub-offset-input').value = s || '0';
    }
  }
  if ($('sub-size')) $('sub-size').addEventListener('input', (e) => {
    state.subSize = Number(e.target.value) || 20;
    localStorage.setItem('wmt_sub_size', String(state.subSize));
    applySubSettings();
  });
  if ($('sub-bg')) $('sub-bg').addEventListener('change', (e) => {
    state.subBg = e.target.value;
    localStorage.setItem('wmt_sub_bg', state.subBg);
    applySubSettings();
  });
  if ($('sub-opacity')) $('sub-opacity').addEventListener('input', (e) => {
    state.subOpacity = Math.max(0, Math.min(1, Number(e.target.value) / 100));
    localStorage.setItem('wmt_sub_opacity', String(state.subOpacity));
    applySubSettings();
  });
  if ($('sub-color')) $('sub-color').addEventListener('change', (e) => {
    state.subColor = e.target.value;
    localStorage.setItem('wmt_sub_color', state.subColor);
    applySubSettings();
  });
  if ($('sub-bold')) $('sub-bold').addEventListener('change', (e) => {
    state.subBold = !!e.target.checked;
    localStorage.setItem('wmt_sub_bold', state.subBold ? '1' : '0');
    applySubSettings();
  });
  if ($('sub-offset')) {
    $('sub-offset').addEventListener('input', (e) => setSubOffsetMs(Number(e.target.value) || 0, false));
  }
  if ($('sub-offset-input')) {
    $('sub-offset-input').addEventListener('input', (e) => {
      const ms = parseOffsetSecToMs(e.target.value);
      if (ms != null) setSubOffsetMs(ms, true);
    });
    $('sub-offset-input').addEventListener('change', (e) => {
      const ms = parseOffsetSecToMs(e.target.value);
      setSubOffsetMs(ms != null ? ms : 0, false);
    });
  }
  document.querySelectorAll('#dialog-subs .sub-nudge-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      const d = Number(btn.dataset.subDelta || 0);
      if (d === 0) setSubOffsetMs(0, false);
      else setSubOffsetMs((Number(state.subOffset) || 0) + d, false);
    });
  });
  applySubSettings();
  renderRecent();

  // Update banner (GitHub releases)
  let updateInfo = null;
  function checkAppUpdate() {
    if (!wmt.checkUpdate) return;
    wmt.checkUpdate().then((res) => {
      if (!res || !res.updateAvailable) return;
      updateInfo = res;
      const key = (res.androidTag || '') + '|' + (res.windowsTag || '');
      if (localStorage.getItem('wmt_update_dismissed') === key) return;
      $('update-banner').classList.remove('hidden');
      $('update-text').textContent = 'نسخه‌ی ' + (res.androidVersion || res.windowsVersion || '') + ' آماده‌ی دانلود است.' + (res.publishedAt ? ' · 📅 ' + res.publishedAt : '');
      if (res.apkUrl) $('update-apk').classList.remove('hidden'); else $('update-apk').classList.add('hidden');
      if (res.windowsUrl) $('update-win').classList.remove('hidden'); else $('update-win').classList.add('hidden');
      if (localStorage.getItem('wmt_update_notified') !== key) {
        localStorage.setItem('wmt_update_notified', key);
        try { wmt.notify('نسخه‌ی جدید WMT در دسترس است', 'نسخه‌ی ' + (res.androidVersion || res.windowsVersion) + ' آماده‌ی دانلود است.'); } catch (_) {}
      }
    }).catch(() => {});
  }
  if ($('update-apk')) $('update-apk').addEventListener('click', () => {
    if (updateInfo && updateInfo.apkUrl) { wmt.downloadUpdate(updateInfo.apkUrl); toast('دانلود APK شروع شد...'); }
  });
  if ($('update-win')) $('update-win').addEventListener('click', () => {
    if (updateInfo && updateInfo.windowsUrl) { wmt.downloadUpdate(updateInfo.windowsUrl); toast('دانلود نسخه‌ی ویندوز شروع شد...'); }
  });
  if ($('update-web')) $('update-web').addEventListener('click', () => {
    wmt.openExternal((updateInfo && updateInfo.webUrl) || 'https://famo2004.github.io/wmt/');
  });
  if ($('update-dismiss')) $('update-dismiss').addEventListener('click', () => {
    $('update-banner').classList.add('hidden');
    if (updateInfo) localStorage.setItem('wmt_update_dismissed', (updateInfo.androidTag || '') + '|' + (updateInfo.windowsTag || ''));
  });
  if (wmt.onUpdateDownloaded) wmt.onUpdateDownloaded((name) => toast('دانلود کامل شد: ' + name));
  checkAppUpdate();
  setInterval(checkAppUpdate, 30 * 60 * 1000);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) checkAppUpdate(); });
  wmt.getInfo().then(info => { $('version-label').textContent = 'v' + info.version + ' • Windows'; }).catch(() => {});
  if ($('room-name-ok')) $('room-name-ok').addEventListener('click', () => {
    if (renameRoomEntry) {
      const val = String($('room-name-input').value || '').trim().slice(0, 40);
      const list = loadRecent().map(r => sameRecentRoom(r, renameRoomEntry) ? Object.assign({}, r, { roomName: val }) : r);
      localStorage.setItem('wmt_recent_rooms', JSON.stringify(list));
      renderRecent();
    }
    showModal('dialog-room-name', false);
    renameRoomEntry = null;
  });
  if ($('room-name-cancel')) $('room-name-cancel').addEventListener('click', () => { showModal('dialog-room-name', false); renameRoomEntry = null; });
  if ($('room-name-input')) $('room-name-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') $('room-name-ok').click(); });
  refreshLibrary();
  renderSupport();
  window.addEventListener('beforeunload', () => { saveVideoProgressNow(false); });
  updateControls();
  updateUnread();
  initThemes();
})();
