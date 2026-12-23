/* WMT web (PWA): online rooms, chat, sync, shared film mode, subtitles, upload links. */
(function () {
  'use strict';

  // Web themes: 6 color themes matching Android.
  const WMT_THEMES = [
    { id: 'purple', name: 'بنفش' },
    { id: 'green', name: 'سبز' },
    { id: 'orange', name: 'نارنجی' },
    { id: 'pink', name: 'صورتی' },
    { id: 'blue', name: 'آبی' },
    { id: 'yellow', name: 'زرد' },
    { id: 'navy', name: 'سرمه‌ای' }
  ];
  const WEB_THEME_IDS = WMT_THEMES.map(t => t.id);
  const WEB_THEME_COLORS = {
    purple: '#140C22', green: '#0C160D', orange: '#1A0F04', pink: '#1A0B14',
    blue: '#0A1224', yellow: '#1A1604', navy: '#0A192F'
  };
  function migrateThemeId(id) {
    return WEB_THEME_IDS.indexOf(id) >= 0 ? id : 'purple';
  }
  function applyTheme(id) {
    id = migrateThemeId(id);
    document.documentElement.setAttribute('data-theme', id);
    document.documentElement.setAttribute('data-mode', 'dark');
    const themeColor = document.querySelector('meta[name="theme-color"]');
    if (themeColor) themeColor.setAttribute('content', WEB_THEME_COLORS[id] || '#140C22');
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
  }
  const MEDIA_PROXY_BASE = 'https://wmt-media-proxy.ssosohmjpt509mj6ie5lzl.workers.dev';
  function mediaProxyUrl(url) {
    return MEDIA_PROXY_BASE + '/?url=' + encodeURIComponent(String(url || ''));
  }
  function corsDevProxyUrl(url) {
    return 'https://proxy.cors.dev/' + String(url || '');
  }
  function canUseSameOriginProxy() {
    if (typeof location === 'undefined') return false;
    const host = String(location.hostname || '');
    return /^(localhost|127\.0\.0\.1|\[::1\])$/i.test(host) || /\.run\.app$/i.test(host);
  }
  function isAlreadyProxied(url) {
    return /^https?:\/\/(wmt-media-proxy\.|proxy\.cors\.dev\/)/i.test(String(url || '')) || /^\/api\/proxy\?/i.test(String(url || ''));
  }
  function proxyCandidatesFor(url) {
    const out = [];
    const raw = String(url || '').trim();
    if (!raw) return out;
    const add = (u) => { if (u && !out.includes(u)) out.push(u); };
    const isHttpsPage = typeof location !== 'undefined' && location.protocol === 'https:';
    const isPlainHttp = /^http:\/\//i.test(raw);
    if (!(isHttpsPage && isPlainHttp)) add(raw);
    if (/^https?:\/\//i.test(raw) && !isAlreadyProxied(raw)) {
      if (canUseSameOriginProxy()) add('/api/proxy?url=' + encodeURIComponent(raw));
      add(mediaProxyUrl(raw));
      add(corsDevProxyUrl(raw));
    }
    return out;
  }
  const $ = (id) => document.getElementById(id);
  const R = window.WMTWebRoom;
  const video = $('video');
  const IS_IOS = /iPad|iPhone|iPod/.test(navigator.userAgent || '') || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  if (IS_IOS) { try { video.setAttribute('playsinline', ''); video.setAttribute('webkit-playsinline', ''); video.setAttribute('x5-playsinline', ''); } catch (_) {} }

  const state = {
    screen: 'home',
    name: localStorage.getItem('wmt_name') || '',
    clientId: (typeof sessionStorage !== 'undefined' && sessionStorage.getItem('wmt_client_id')) || newClientId(),
    roomCode: '',
    isHost: false,
    bothLocal: false,
    localCopyUrl: '',
    localCopyName: '',
    bothPromptShownFor: '',
    conn: null,
    transportReady: false,
    everReady: false,
    peers: new Map(),
    source: null,
    loaded: false,
    sleepHold: false,
    messages: [],
    unread: 0,
    drawerOpen: false,
    drawerTab: 'chat',
    pendingMusic: false,
    mediaKind: 'video',
    musicTracks: [],
    currentTrackId: '',
    musicQueue: { rev: 0, tracks: [], cur: '', repeat: 0 },
    musicLocalFiles: {},
    audioPool: [],
    musicSeenReqs: new Set(),
    musicReqSeq: 0,
    clockOffsetMs: 0,
    clockSynced: false,
    extractSourceUrl: '',
    helloSentTs: new Set(),
    lyricsText: '',
    lyricsTitle: '',
    typingLocal: false,
    pauseWhileTyping: localStorage.getItem('wmt_pause_while_typing') === '1',
    lastTypingSent: 0,
    lastLocalAction: 0,
    lastRemoteSeek: 0,
    lastHelloAt: 0,
    lastTickAt: 0,
    externalSub: null,
    subtitlesOff: false,
    selectedEmbeddedTrack: -1,
    extractedSubs: null,
    selectedExtractedTrack: -1,
    extractAbort: null,
    localCopyFile: null,
    controlsVisible: true,
    controlsTimer: null,
    focusMode: false,
    subSize: Number(localStorage.getItem('wmt_sub_size') || 20),
    subBg: localStorage.getItem('wmt_sub_bg') || 'rgba(0,0,0,1)',
    subOpacity: Number(localStorage.getItem('wmt_sub_opacity') || 0.8),
    subColor: localStorage.getItem('wmt_sub_color') || '#ffffff',
    subBold: localStorage.getItem('wmt_sub_bold') === '1',
    homeTab: 'watch',
    pendingSeek: null,
    pendingRoomPlay: null,
    closed: false,
    sharing: false,
    shareStream: null,
    shareTimer: null,
    shareVideo: null,
    remoteShareFrom: '',
    hostId: '',
    blocked: new Set(),
    minimized: false,
    proxyStep: 0,
    iosCandidates: [],
    iosCandidateIdx: 0
  };
  try { sessionStorage.setItem('wmt_client_id', state.clientId); } catch (_) {}

  function newClientId() {
    const r = new Uint8Array(10);
    crypto.getRandomValues(r);
    return 'hp' + Array.from(r).map(b => b.toString(16).padStart(2, '0')).join('').slice(0, 20);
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
  function clearInlineError(target) {
    const anchor = typeof target === 'string' ? $(target) : target;
    if (!anchor || !anchor.parentNode) return;
    let n = anchor.nextElementSibling;
    while (n && n.classList && n.classList.contains('inline-error')) {
      const rm = n; n = n.nextElementSibling; rm.remove();
    }
  }
  function showInlineError(target, message, hint) {
    let anchor = typeof target === 'string' ? $(target) : target;
    if (!anchor || !anchor.parentNode) {
      anchor = document.querySelector('.modal:not(.hidden) .modal-box') || document.querySelector('.screen.active') || document.body;
    }
    if (!anchor || !anchor.parentNode) return null;
    clearInlineError(anchor);
    const el = document.createElement('div');
    el.className = 'inline-error';
    el.setAttribute('role', 'alert');
    const t = document.createElement('div');
    t.className = 'inline-error-text';
    t.textContent = String(message || 'خطایی رخ داد.');
    const h = document.createElement('div');
    h.className = 'inline-error-hint';
    h.textContent = String(hint || 'دوباره تلاش کن؛ اگر خطا تکرار شد صفحه را رفرش کن.');
    el.appendChild(t); el.appendChild(h);
    anchor.parentNode.insertBefore(el, anchor.nextSibling);
    try { el.scrollIntoView({ block: 'nearest', behavior: 'smooth' }); } catch (_) {}
    return el;
  }
  let lastErrorAnchor = null;
  document.addEventListener('pointerdown', (e) => {
    try { lastErrorAnchor = e.target && e.target.closest ? e.target.closest('button, input, textarea, select, .card, .modal-box, .upload-box, .stage') : null; } catch (_) {}
  }, true);
  window.addEventListener('error', (e) => {
    if (!e || !e.message || /Script error/i.test(String(e.message))) return;
    const target = lastErrorAnchor || document.querySelector('.modal:not(.hidden) .modal-box') || document.querySelector('.screen.active');
    showInlineError(target, 'خطای غیرمنتظره رخ داد.', 'صفحه را رفرش کن؛ اگر خطا تکرار شد از صفحه‌ی پشتیبانی گزارش خطا بفرست.');
  }, true);
  window.addEventListener('unhandledrejection', () => {
    const target = lastErrorAnchor || document.querySelector('.modal:not(.hidden) .modal-box') || document.querySelector('.screen.active');
    showInlineError(target, 'یک عملیات ناتمام ماند.', 'دوباره تلاش کن؛ اگر تکرار شد اینترنت را بررسی کن و صفحه را رفرش کن.');
  });
  function toast(text) {
    const el = $('toast');
    if (window.WMTi18n) text = window.WMTi18n.translate(text);
    el.textContent = text;
    el.classList.remove('hidden');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.classList.add('hidden'), 2800);
  }
  function showScreen(name) {
    state.screen = name;
    for (const id of ['home', 'room']) $('screen-' + id).classList.toggle('active', id === name);
  }
  function showModal(id, on) { $(id).classList.toggle('hidden', !on); }

  // ---------------------------------------------------------------- video
  let hls = null;
  function destroyHls() { if (hls) { try { hls.destroy(); } catch (_) {} hls = null; } }
  function currentPosMs() { return state.loaded ? Math.round((video.currentTime || 0) * 1000) : 0; }
  function durationMs() { return state.loaded && isFinite(video.duration) ? Math.round(video.duration * 1000) : 0; }
  function wantsPlaying() { return state.loaded && !video.paused && !video.ended; }
  function showTapPlay() {
    const el = $('tap-play');
    if (el && state.loaded) el.classList.remove('hidden');
  }
  function hideTapPlay() {
    const el = $('tap-play');
    if (el) el.classList.add('hidden');
  }
  function buildPlaybackCandidates(url, playUrl) {
    const out = [playUrl || url];
    const raw = String(url || '').trim();
    const add = (u) => { if (u && !out.includes(u)) out.push(u); };
    if (/^https?:\/\//i.test(raw) && !isAlreadyProxied(raw)) {
      if (canUseSameOriginProxy()) add('/api/proxy?url=' + encodeURIComponent(raw));
      add(mediaProxyUrl(raw));
      add(corsDevProxyUrl(raw));
    }
    return out;
  }
  function tryNextIosSource() {
    if (!IS_IOS || !state.loaded) return false;
    const list = state.iosCandidates || [];
    const next = Number(state.iosCandidateIdx || 0) + 1;
    if (next >= list.length) return false;
    state.iosCandidateIdx = next;
    state.triedProxy = true;
    destroyHls();
    try {
      video.src = list[next];
      video.load();
    } catch (_) { return false; }
    const p = video.play();
    if (p && p.catch) p.catch(() => { if (state.loaded) showTapPlay(); });
    return true;
  }
  function playVideo() {
    if (!state.loaded) return;
    if (IS_IOS && video.error && tryNextIosSource()) return;
    const p = video.play();
    if (p && p.catch) p.catch((err) => {
      if (!state.loaded) return;
      if (IS_IOS && (!err || err.name !== 'NotAllowedError') && tryNextIosSource()) return;
      if (state.loaded) showTapPlay();
    });
  }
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
  function updateTypingPauseUi() {
    const btn = $('btn-typing-pause');
    if (!btn) return;
    btn.classList.toggle('on', !!state.pauseWhileTyping);
    btn.setAttribute('aria-checked', state.pauseWhileTyping ? 'true' : 'false');
    const label = state.pauseWhileTyping ? 'توقف هنگام تایپ: روشن' : 'توقف هنگام تایپ: خاموش';
    btn.title = label;
    btn.setAttribute('aria-label', label);
  }
  function setPauseWhileTyping(on) {
    state.pauseWhileTyping = !!on;
    try { localStorage.setItem('wmt_pause_while_typing', state.pauseWhileTyping ? '1' : '0'); } catch (_) {}
    updateTypingPauseUi();
    if (state.typingLocal) sendPresence();
    if (state.pauseWhileTyping && state.typingLocal) pauseForTalk();
  }
  function seekVideo(ms) {
    if (!state.loaded) return;
    const dur = durationMs();
    let t = Math.max(0, Math.round(ms));
    if (dur > 0) t = Math.min(t, dur);
    try { video.currentTime = t / 1000; } catch (_) {}
  }
  // Room playback starts from the beginning; old device-saved resume positions were removed.
  try { localStorage.removeItem('wmt_video_progress_v1'); localStorage.removeItem('wmt_typing_no_pause'); } catch (_) {}
  function applyRoomPlayback(pos, playing) {
    if (!state.loaded) return;
    const target = Math.max(0, Number(pos) || 0);
    if (video.readyState >= 1) {
      state.pendingRoomPlay = null;
      const samePlayState = (wantsPlaying() === !!playing);
      const drift = Math.abs(currentPosMs() - target);
      if (!samePlayState || drift > 1400 || target === 0) seekVideo(target);
      if (playing) playVideo(); else pauseVideo();
      state.lastRemoteSeek = Date.now();
    } else {
      state.pendingRoomPlay = { pos: target, playing: !!playing };
    }
  }
  function syncTargetAt(pos, playing, at, fallbackDelay) {
    const safe = Math.max(0, Number(pos) || 0);
    if (!playing) return safe;
    // Simple latency compensation is immune to device clock skew; timestamped ticks caused repeated
    // seeks/stops when phone and PC clocks differed, so never rely on wall-clock offsets here.
    return safe + (fallbackDelay || 0);
  }
  function applyRemoteSync(pos, playing, seek, at) {
    if (!state.loaded) return;
    if (!playing && Date.now() - state.lastLocalAction < 1500) return;
    if (!playing && state.sleepHold) return;
    if (playing) state.sleepHold = false;
    try { video.playbackRate = 1; } catch (_) {}
    const target = syncTargetAt(pos, playing, at, 120);
    if (video.readyState < 1) {
      state.pendingRoomPlay = { pos: target, playing: !!playing };
      return;
    }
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
    // Ticks only smooth drift while both sides already agree on play/pause.
    // Never let a stale tick pause/resume playback; explicit sync messages do that.
    if (wantsPlaying() !== !!playing) return;
    const target = syncTargetAt(pos, playing, at, 120);
    const ready = video.readyState >= 2 || video.ended;
    if (!playing || !ready) {
      try { video.playbackRate = 1; } catch (_) {}
      return;
    }
    const diff = target - currentPosMs();
    const absDiff = Math.abs(diff);
    // Online guests can lag while buffering; avoid repeated seeks that cut the stream.
    if (absDiff > 3500) {
      if (now - state.lastRemoteSeek > 12000) {
        try { video.playbackRate = 1; } catch (_) {}
        seekVideo(target);
        state.lastRemoteSeek = now;
      }
    } else if (absDiff > 300) {
      const rate = Math.max(0.92, Math.min(1.08, 1 + diff / 4500));
      try {
        if (Math.abs(video.playbackRate - rate) > 0.01) video.playbackRate = rate;
      } catch (_) {}
    } else {
      try { if (Math.abs(video.playbackRate - 1) > 0.005) video.playbackRate = 1; } catch (_) {}
    }
  }
  video.addEventListener('play', () => { updateControls(); resetControlsTimer(); });
  video.addEventListener('playing', () => { hideTapPlay(); });
  video.addEventListener('pause', () => { hideTapPlay(); });
  video.addEventListener('pause', () => { updateControls(); });
  video.addEventListener('timeupdate', updateTimes);
  video.addEventListener('durationchange', updateTimes);
  video.addEventListener('loadedmetadata', () => {
    applyActiveSubtitle();
    updateTimes();
    if (IS_IOS && !isMusicRoom() && state.loaded) {
      try { if (video.paused && video.currentTime === 0) video.currentTime = 0.01; } catch (_) {}
      if (video.paused) showTapPlay();
    }
    if (!isMusicRoom() && !state.extractedSubs) {
      if (state.localCopyFile) {
        startEmbeddedSubExtraction(state.localCopyFile, '');
      } else if (state.source && state.source.url && /^(https?:\/\/|\/)/i.test(state.source.url)) {
        const rawSourceUrl = state.sourceScanUrl || state.source.url;
        startEmbeddedSubExtraction(null, rawSourceUrl);
      }
    }
    if (state.pendingRoomPlay) {
      const p = state.pendingRoomPlay;
      state.pendingRoomPlay = null;
      seekVideo(p.pos);
      if (p.playing) playVideo(); else pauseVideo();
      state.lastRemoteSeek = Date.now();
    }
  });
  video.addEventListener('error', () => {
    if (!state.loaded) return;
    if (IS_IOS && tryNextIosSource()) return;
    const rawUrl = state.sourceScanUrl || (state.source && state.source.url) || '';
    if (state.source && /^https?:\/\//i.test(rawUrl) && location.protocol.startsWith('http')) {
      const steps = [];
      if (canUseSameOriginProxy()) steps.push('/api/proxy?url=' + encodeURIComponent(rawUrl));
      steps.push(mediaProxyUrl(rawUrl));
      steps.push(corsDevProxyUrl(rawUrl));
      const idx = Number(state.proxyStep) || 0;
      if (idx < steps.length && !isAlreadyProxied(rawUrl)) {
        const wasPlaying = !video.paused;
        state.proxyStep = idx + 1;
        state.triedProxy = true;
        video.src = steps[idx];
        video.load();
        if (wasPlaying) playVideo();
        return;
      }
    }
    toast(isMusicRoom() ? 'این موزیک پخش نشد؛ لینک یا فایل را بررسی کن.' : 'فیلم پخش نشد. لینک یا فایل را بررسی کن.');
    showInlineError($('status-row') || $('stage'), isMusicRoom() ? 'این موزیک پخش نشد.' : 'فیلم پخش نشد.', 'لینک یا فایل را بررسی کن؛ اگر لینک http است از https استفاده کن یا دوباره پخش را امتحان کن.');
  });
  video.addEventListener('ended', () => {
    if (!isMusicRoom()) return;
    if (!isMaster()) { renderMusicPanel(); return; }
    const tracks = state.musicTracks;
    const idx = tracks.findIndex(t => t.id === state.currentTrackId);
    if (state.musicQueue.repeat === 2 && tracks[idx]) { playMusicTrack(tracks[idx]); return; }
    let nextIdx = idx + 1;
    if (nextIdx >= tracks.length) nextIdx = state.musicQueue.repeat === 1 ? 0 : -1;
    if (nextIdx >= 0 && tracks[nextIdx]) playMusicTrack(tracks[nextIdx]);
    else { renderMusicPanel(); updateControls(); }
  });

  function embeddedSubtitleTracks() {
    const out = [];
    try {
      const tracks = video.textTracks;
      if (tracks) {
        for (let i = 0; i < tracks.length; i++) {
          const t = tracks[i];
          if (t.kind === 'subtitles' || t.kind === 'captions') out.push({ index: i, track: t });
        }
      }
    } catch (_) {}
    return out;
  }
  function pickPreferredExtractedTrack(tracks) {
    const textOnly = (tracks || []).filter(t => t && t.isText);
    if (!textOnly.length) return -1;
    if (state.selectedExtractedTrack > 0 && textOnly.some(t => t.trackNumber === state.selectedExtractedTrack)) {
      return state.selectedExtractedTrack;
    }
    const fa = textOnly.find(t => {
      const lang = String(t.language || '').toLowerCase();
      const name = String(t.name || '').toLowerCase();
      return /^(fa|per|fas)$/.test(lang) || /farsi|persian|فارسی/.test(name);
    });
    if (fa) return fa.trackNumber;
    const en = textOnly.find(t => {
      const lang = String(t.language || '').toLowerCase();
      const name = String(t.name || '').toLowerCase();
      return /^(en|eng)$/.test(lang) || /english|انگلیسی/.test(name);
    });
    if (en) return en.trackNumber;
    return textOnly[0].trackNumber;
  }
  function stopEmbeddedSubExtraction() {
    if (state.extractAbort) {
      try { state.extractAbort.abort(); } catch (_) {}
      state.extractAbort = null;
    }
  }
  function startEmbeddedSubExtraction(file, url, options) {
    stopEmbeddedSubExtraction();
    state.extractedSubs = null;
    state.selectedExtractedTrack = -1;
    state.extractSourceUrl = !file && url && /^https?:\/\//i.test(url) ? url : '';
    if (isMusicRoom() || !window.WMEmbeddedSubs) return;
    const isHls = url && /\.m3u8(\?|$)/i.test(url);
    if (!file && (!url || isHls || !/^(https?:\/\/|\/)/i.test(url))) return;
    const fullScan = !!(options && options.fullScan);
    const ctrl = typeof AbortController === 'function' ? new AbortController() : null;
    state.extractAbort = ctrl;
    state.extractedSubs = { format: '', tracks: [], cuesByTrack: {}, scanning: true, done: false, progress: 0, count: 0 };
    if (document.getElementById('dialog-subs') && !document.getElementById('dialog-subs').classList.contains('hidden')) {
      renderSubsDialog();
    }
    const refreshDialog = () => {
      if (document.getElementById('dialog-subs') && !document.getElementById('dialog-subs').classList.contains('hidden')) {
        renderSubsDialog();
      }
    };
    const opts = {
      signal: ctrl ? ctrl.signal : undefined,
      fullScan,
      fullDownloadLimit: fullScan ? 700 * 1024 * 1024 : 2 * 1024 * 1024,
      onTracks: (info) => {
        if (state.extractAbort !== ctrl) return;
        state.extractedSubs = {
          format: info.format,
          tracks: info.tracks || [],
          cuesByTrack: info.cuesByTrack || {},
          scanning: true,
          done: false,
          progress: 0,
          count: 0
        };
        applyActiveSubtitle();
        refreshDialog();
      },
      onProgress: (info) => {
        if (state.extractAbort !== ctrl) return;
        state.extractedSubs = {
          format: info.format,
          tracks: info.tracks || [],
          cuesByTrack: info.cuesByTrack || {},
          scanning: true,
          done: false,
          progress: info.progress || 0,
          count: info.count || 0
        };
        updateSubtitleOverlay();
        refreshDialog();
      }
    };
    const runExtract = async () => {
      if (file) return await window.WMEmbeddedSubs.extractFromFile(file, opts);
      const candidates = proxyCandidatesFor(url);
      let best = null;
      let lastError = '';
      for (const candidate of candidates) {
        if (state.extractAbort !== ctrl) return null;
        let res = null;
        try { res = await window.WMEmbeddedSubs.extractFromUrl(candidate, opts); } catch (_) { res = null; }
        if (res && ((res.tracks && res.tracks.length) || (res.count || 0) > 0)) return res;
        if (res && res.format && !best) best = res;
        if (res && res.error) lastError = String(res.error);
      }
      if (best) return best;
      return lastError ? { format: '', tracks: [], cuesByTrack: {}, done: true, count: 0, error: lastError } : null;
    };
    Promise.resolve(runExtract()).then((res) => {
      if (state.extractAbort !== ctrl) return;
      const tracks = (res && res.tracks) ? res.tracks : [];
      if (res && !res.cancelled) {
        state.extractedSubs = {
          format: res.format || '',
          tracks,
          cuesByTrack: res.cuesByTrack || {},
          scanning: false,
          done: !!res.done,
          partial: !!res.partial,
          progress: 1,
          count: res.count || 0,
          error: res.error || ''
        };
      } else {
        state.extractedSubs = { format: '', tracks: [], cuesByTrack: {}, scanning: false, done: true, progress: 1, count: 0, error: '' };
      }
      state.extractAbort = null;
      applyActiveSubtitle();
      refreshDialog();
    }).catch(() => {
      if (state.extractAbort !== ctrl) return;
      state.extractedSubs = { format: '', tracks: [], cuesByTrack: {}, scanning: false, done: true, progress: 1, count: 0, error: 'read_failed' };
      state.extractAbort = null;
      applyActiveSubtitle();
      refreshDialog();
    });
  }
  function pickPreferredEmbeddedTrack(list) {
    if (!list.length) return -1;
    if (state.selectedEmbeddedTrack >= 0 && list.some(x => x.index === state.selectedEmbeddedTrack)) {
      return state.selectedEmbeddedTrack;
    }
    const fa = list.find(x => /^(fa|per|fas)$/i.test(String(x.track.language || '').trim()));
    if (fa) return fa.index;
    const en = list.find(x => /^(en|eng)$/i.test(String(x.track.language || '').trim()));
    if (en) return en.index;
    return list[0].index;
  }
  function resetSubtitleTrack() {
    try {
      const tracks = video.textTracks;
      if (tracks) for (let i = 0; i < tracks.length; i++) {
        if (tracks[i].kind === 'subtitles' || tracks[i].kind === 'captions') tracks[i].mode = 'disabled';
      }
    } catch (_) {}
    if (hls) { try { hls.subtitleTrack = -1; } catch (_) {} }
  }
  function applyActiveSubtitle() {
    // External subtitles are rendered by our own overlay (not native <track>).
    try {
      const list = embeddedSubtitleTracks();
      const extracted = state.extractedSubs && Array.isArray(state.extractedSubs.tracks)
        ? state.extractedSubs.tracks.filter(t => t && t.isText) : [];
      const useExtracted = extracted.length > 0 && !state.externalSub && !state.subtitlesOff;
      const target = (!state.externalSub && !state.subtitlesOff && !useExtracted)
        ? pickPreferredEmbeddedTrack(list) : -1;
      for (const item of list) {
        item.track.mode = (item.index === target) ? 'showing' : 'disabled';
      }
      if (hls && Array.isArray(hls.subtitleTracks) && hls.subtitleTracks.length > 0) {
        if (!state.externalSub && !state.subtitlesOff) {
          let hIdx = hls.subtitleTracks.findIndex(t => /^(fa|per|fas)$/i.test(String(t.lang || '').trim()));
          if (hIdx < 0) hIdx = hls.subtitleTracks.findIndex(t => /^(en|eng)$/i.test(String(t.lang || '').trim()));
          if (hIdx < 0) hIdx = 0;
          if (hls.subtitleTrack !== hIdx) hls.subtitleTrack = hIdx;
        } else {
          hls.subtitleTrack = -1;
        }
      }
    } catch (_) {}
    updateSubtitleOverlay();
    if (document.getElementById('dialog-subs') && !document.getElementById('dialog-subs').classList.contains('hidden')) {
      renderSubsDialog();
    }
  }
  try {
    if (video.textTracks && typeof video.textTracks.addEventListener === 'function') {
      video.textTracks.addEventListener('addtrack', () => applyActiveSubtitle());
      video.textTracks.addEventListener('removetrack', () => applyActiveSubtitle());
      video.textTracks.addEventListener('change', () => updateSubtitleOverlay());
    }
  } catch (_) {}
  function supportsNativeHls() {
    try {
      return !!(video.canPlayType('application/vnd.apple.mpegurl') || video.canPlayType('application/x-mpegURL'));
    } catch (_) { return false; }
  }
  function loadHlsIfNeeded(url) {
    return new Promise((resolve) => {
      if (!/\.m3u8(\?|$)/i.test(url)) return resolve(false);
      // All iOS browsers (Safari, Chrome, ...) are WebKit; use native HLS instead of MSE hls.js.
      if (IS_IOS || supportsNativeHls()) return resolve(false);
      if (window.Hls && window.Hls.isSupported()) return resolve(true);
      const s = document.createElement('script');
      s.src = 'https://cdn.jsdelivr.net/npm/hls.js@1.5.17/dist/hls.min.js';
      s.onload = () => resolve(!!(window.Hls && window.Hls.isSupported()));
      s.onerror = () => resolve(false);
      document.head.appendChild(s);
    });
  }
  function sourceIdentity(src, fallbackUrl, fallbackTitle) {
    if (!src) return '';
    const kind = String(src.kind || 'url');
    if (kind === 'both') {
      if (isMusicRoom()) return 'both|music|' + String(src.trackId || '');
      const fp = src.fp || {};
      const name = String(fp.name || src.title || fallbackTitle || '').trim().toLowerCase();
      return 'both|video|' + name + '|' + String(Number(fp.size) || 0);
    }
    return kind + '|' + String(src.url || fallbackUrl || '') + '|' + String(src.trackId || '');
  }
  async function applySource(src, localUrl) {
    if (!src) return;
    let url = localUrl || src.url || '';
    let dispTitle = src.title || url;
    if (isMusicRoom() && src.kind === 'url') {
      const v = C.validateLink(src.url, { web: true });
      if (!v.ok) { toast(musicReasonText(v.reason)); return; }
      url = v.url;
    }
    if (src.kind === 'both' && isMusicRoom()) {
      const lf = state.musicLocalFiles[src.trackId] || state.musicLocalFiles[state.currentTrackId];
      if (localUrl) url = localUrl;
      else if (lf) url = lf.url;
      else {
        state.source = { kind: 'both', trackId: src.trackId || '', title: dispTitle, url: '', fp: src.fp || null };
        state.loaded = false;
        pauseVideo();
        updateSourceUi();
        $('empty-room').classList.remove('hidden');
        $('empty-prompt').textContent = 'فایل این آهنگ را روی این دستگاه انتخاب کن' + (dispTitle ? ' (' + dispTitle + ')' : '');
        renderMusicPanel();
        return;
      }
      dispTitle = (lf && lf.name) || dispTitle;
    } else if (src.kind === 'both') {
      state.bothLocal = true;
      if (localUrl) state.localCopyUrl = localUrl;
      else if (state.localCopyUrl) url = state.localCopyUrl;
      else {
        state.source = { kind: 'both', title: dispTitle, url: '', trackId: src.trackId || '', fp: src.fp || null };
        state.loaded = false;
        pauseVideo();
        updateSourceUi();
        $('empty-room').classList.remove('hidden');
        $('empty-prompt').textContent = 'نسخه‌ی فیلم خودت را انتخاب کن' + (dispTitle ? ' (' + dispTitle + ')' : '');
        showBothPickPrompt(dispTitle);
        return;
      }
      if (!localUrl) url = state.localCopyUrl;
      dispTitle = state.localCopyName || dispTitle;
    }
    if (!url) return;
    const srcKind = src.kind || 'url';
    const storedUrl = srcKind === 'both' ? String(src.url || '') : String(src.url || url || '');
    const incomingKey = sourceIdentity({ ...src, kind: srcKind }, storedUrl, dispTitle);
    const currentKey = state.source ? sourceIdentity(state.source, state.source.url || '', state.source.title || '') : '';
    if (!localUrl && state.loaded && state.source && currentKey === incomingKey) {
      state.source.title = dispTitle;
      updateSourceUi();
      return;
    }
    // Both devices already loaded their own local copies: a remote announcement must not reload our video.
    if (!localUrl && srcKind === 'both' && !isMusicRoom() && state.loaded && state.source && state.source.kind === 'both' && state.localCopyUrl) {
      updateSourceUi();
      return;
    }
    state.source = { kind: srcKind, url: storedUrl, title: dispTitle, trackId: src.trackId || '', fp: src.fp || null };
    state.sourceScanUrl = /^https?:\/\//i.test(String(src.url || url || '')) ? String(src.url || url) : '';
    state.loaded = true;
    state.pendingRoomPlay = null;
    state.selectedEmbeddedTrack = -1;
    state.selectedExtractedTrack = -1;
    state.subtitlesOff = false;
    state.triedProxy = false;
    state.proxyStep = 0;
    hideTapPlay();
    stopEmbeddedSubExtraction();
    destroyHls();
    pauseVideo();
    let playUrl = url;
    if (/^http:\/\//i.test(url) && location.protocol === 'https:') {
      playUrl = canUseSameOriginProxy() ? ('/api/proxy?url=' + encodeURIComponent(url)) : mediaProxyUrl(url);
      state.triedProxy = true;
      state.proxyStep = 1;
    }
    state.iosCandidates = buildPlaybackCandidates(url, playUrl);
    state.iosCandidateIdx = 0;
    if (/\.m3u8(\?|$)/i.test(url)) {
      const ok = await loadHlsIfNeeded(url);
      if (ok) {
        hls = new window.Hls({ enableWebVTT: true, enableCEA708Captions: true, renderTextTracksNatively: true, subtitleDisplay: true });
        hls.on(window.Hls.Events.SUBTITLE_TRACKS_UPDATED, () => { applyActiveSubtitle(); });
        hls.on(window.Hls.Events.SUBTITLE_TRACK_SWITCH, () => { applyActiveSubtitle(); });
        hls.on(window.Hls.Events.MANIFEST_PARSED, () => { applyActiveSubtitle(); setTimeout(() => applyActiveSubtitle(), 250); });
        hls.on(window.Hls.Events.ERROR, (_ev, data) => {
          if (data && data.fatal && data.type === window.Hls.ErrorTypes.NETWORK_ERROR && /^https?:\/\//i.test(url) && location.protocol.startsWith('http')) {
            const steps = [];
            if (canUseSameOriginProxy()) steps.push('/api/proxy?url=' + encodeURIComponent(url));
            steps.push(mediaProxyUrl(url));
            steps.push(corsDevProxyUrl(url));
            const idx = Number(state.proxyStep) || 0;
            if (idx < steps.length && !isAlreadyProxied(url)) {
              state.proxyStep = idx + 1;
              state.triedProxy = true;
              try { hls.loadSource(steps[idx]); } catch (_) {}
            }
          }
        });
        hls.loadSource(playUrl);
        hls.attachMedia(video);
      } else {
        video.src = playUrl;
        video.load();
      }
    } else {
      video.src = playUrl;
      video.load();
      if (!isMusicRoom()) {
        if (state.localCopyFile) {
          startEmbeddedSubExtraction(state.localCopyFile, '');
        } else if (/^https?:\/\//i.test(String(state.sourceScanUrl || url || ''))) {
          startEmbeddedSubExtraction(null, state.sourceScanUrl || url);
        }
      }
    }
    if (video.readyState >= 1) seekVideo(0);
    applyActiveSubtitle();
    $('empty-room').classList.add('hidden');
    updateSourceUi();
    if (IS_IOS && !isMusicRoom()) {
      // iOS WebKit often keeps the first frame black until the user taps play.
      showTapPlay();
      setTimeout(() => { try { if (!video.paused && state.loaded) hideTapPlay(); } catch (_) {} }, 1200);
    }
    updateControls();
  }
  function updateSourceUi() {
    if (state.source && state.loaded) $('empty-room').classList.add('hidden');
    else $('empty-room').classList.remove('hidden');
  }
  function destroyVideo() {
    stopEmbeddedSubExtraction();
    state.extractedSubs = null;
    state.localCopyFile = null;
    destroyHls();
    pauseVideo();
    try { video.removeAttribute('src'); video.load(); } catch (_) {}
    state.loaded = false;
    state.source = null;
    state.sourceScanUrl = '';
    state.extractSourceUrl = '';
    state.pendingRoomPlay = null;
    state.messages = [];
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
    if (playBtn) {
      playBtn.innerHTML = isPlaying
        ? '<svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>'
        : '<svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>';
    }
    const eq = $('music-eq-bars');
    if (eq) eq.classList.toggle('playing', isPlaying);
    if (state.minimized) syncWebMiniUi();
    const thumb = $('music-mini-thumb');
    const curCover = trackCoverSrc(current);
    if (thumb) {
      thumb.innerHTML = '';
      if (curCover) {
        const img = document.createElement('img');
        img.src = curCover;
        img.alt = '';
        thumb.appendChild(img);
      } else {
        thumb.textContent = '♪';
      }
    }
    const bgEl = $('music-stage-bg');
    if (bgEl) {
      bgEl.style.backgroundImage = curCover ? ('url("' + curCover.replace(/"/g, '') + '")') : '';
    }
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
            img.className = 'cf-art';
            img.src = cov;
            img.alt = '';
            card.appendChild(img);
          } else {
            const fb = document.createElement('div');
            fb.className = 'cf-fallback';
            fb.textContent = '♪';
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
          ct.className = 'cf-title';
          ct.textContent = t.title || 'موزیک';
          const cs = document.createElement('div');
          cs.className = 'cf-sub';
          cs.textContent = t.artist || t.uploader || (t.kind === 'both' ? 'فایل مشترک' : 'WMT Music');
          cap.appendChild(ct);
          cap.appendChild(cs);
          card.appendChild(cap);
          card.addEventListener('click', () => {
            if (off === 0) {
              if (t.kind === 'both' && !state.musicLocalFiles[t.id]) pickMusicLocalFor(t.id);
              else if ($('music-sheet')) $('music-sheet').classList.remove('hidden');
            } else {
              playMusicTrack(t);
            }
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
            ct.className = 'cf-title';
            ct.textContent = 'موزیکی نیست';
            const cs = document.createElement('div');
            cs.className = 'cf-sub';
            cs.textContent = 'برای آپلود + را بزن';
            cap.appendChild(ct);
            cap.appendChild(cs);
            card.appendChild(cap);
          }
          card.addEventListener('click', () => {
            if ($('btn-music-add')) $('btn-music-add').click();
          });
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
        repBtn.className = 'btn ghost small';
        repBtn.textContent = 'جایگزین';
        repBtn.addEventListener('click', () => {
          const inp = document.createElement('input');
          inp.type = 'file';
          inp.accept = 'audio/*';
          inp.onchange = () => {
            if (inp.files && inp.files[0]) uploadMusicFiles(inp.files, t.id);
          };
          inp.click();
        });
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
      empty.className = 'muted small';
      empty.style.padding = '6px 4px';
      empty.textContent = 'صف خالی است؛ لینک مستقیم یا فایل صوتی اضافه کن.';
      list.appendChild(empty);
      return;
    }
    state.musicTracks.forEach((t) => {
      const row = document.createElement('div');
      row.className = 'music-row' + (t.id === state.currentTrackId ? ' active' : '');
      const play = document.createElement('span');
      play.className = 'music-row-icon';
      play.textContent = (t.id === state.currentTrackId && state.loaded && !video.paused) ? 'توقف' : 'پخش';
      const name = document.createElement('span');
      name.className = 'music-row-name';
      const extra = t.artist ? (' — ' + t.artist) : '';
      name.textContent = (t.title || 'موزیک') + extra + (t.kind === 'both' ? ' · فایل هر دو' : '');
      row.appendChild(play); row.appendChild(name);
      if (t.kind === 'both' && !state.musicLocalFiles[t.id]) {
        const pick = document.createElement('button');
        pick.className = 'music-row-pick';
        pick.textContent = 'انتخاب فایل';
        pick.title = 'فایل این آهنگ روی این دستگاه را انتخاب کن';
        pick.addEventListener('click', (ev) => { ev.stopPropagation(); pickMusicLocalFor(t.id); });
        row.appendChild(pick);
      }
      const del = document.createElement('button');
      del.className = 'music-row-del';
      del.textContent = 'حذف';
      del.title = 'حذف موزیک از صف';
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
    }, { isMaster: true, from: from || msg.name, seenReqIds: Array.from(state.musicSeenReqs), web: true });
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
    if (state.conn && typeof state.conn.sendMusicState === 'function') state.conn.sendMusicState(bcast);
    send({ t: 'music_list', tracks: res.state.tracks.filter(t => t.kind === 'url' || t.kind === 'up') });
    return true;
  }
  function applyMusicBroadcast(msg) {
    if (!isMusicRoom()) return;
    const incomingRev = Number(msg.rev) || 0;
    if (isMaster() && !(state.musicQueue.rev === 0 && incomingRev > 0)) return;
    const res = C.applyQueueBroadcast(state.musicQueue, msg, { web: true, pause: msg.reason === 'current_removed' || msg.reason === 'replaced' });
    if (res.applied) applyMusicQueueState(res.state, { pause: res.pause });
  }
  function applyLegacyMusicList(tracks) {
    if (!isMusicRoom()) return;
    const arr = Array.isArray(tracks) ? tracks : [];
    const models = arr.slice(0, 10).map(t => ({ id: String(t.id || ''), kind: 'url', title: String(t.title || 'موزیک'), url: String(t.url || ''), uploader: String(t.uploader || '') })).filter(t => t.id && t.url);
    if (isMaster()) {
      handleMusicRequest({ op: 'replace_all', reqId: 'legacy-' + Date.now(), tracks: models }, state.clientId, true);
    } else if (state.musicQueue.rev === 0) {
      const clean = models.filter(t => C.validateLink(t.url, { web: true }).ok);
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
      const v = C.validateLink(line, { web: true });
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
      const meta = await inspectAudioFile(file);
      if (meta.size <= 0 || meta.durMs <= 0) { toast('خواندن اطلاعات صوتی ممکن نشد: ' + file.name); URL.revokeObjectURL(meta.url); continue; }
      const coverB64 = await extractAudioCoverB64(file);
      state.audioPool.push(meta);
      const id = newTrackId('b');
      const fp = { name: C.normalizeFp(meta.name, meta.size, meta.durMs).name, size: meta.size, durMs: meta.durMs };
      state.musicLocalFiles[id] = meta;
      const parsed = parseTrackName(meta.name);
      tracks.push({ id, kind: 'both', title: parsed.title, artist: parsed.artist, url: '', uploader: state.name || 'کاربر', durMs: meta.durMs, fp, coverB64 });
    }
    if (!tracks.length) return;
    const st = $('music-both-status');
    if (st) st.textContent = tracks.length + ' فایل روی این دستگاه آماده شد؛ بدون آپلود و بدون کپی.';
    musicRequest('add', { tracks });
    for (const t of tracks) send({ t: 'music_ready', trackId: t.id, ready: true, fp: t.fp });
    if (isMaster()) renderMusicPanel();
    toast('فایل‌های مشترک به صف موزیک اضافه شد');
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
      Promise.resolve(applySource(src, lf.url)).then(() => {
        if (!isMusicRoom()) return;
        try { video.currentTime = 0; } catch (_) {}
        playVideo();
        broadcastSync(0, true, true);
        updateControls();
        renderMusicPanel();
      });
      return;
    }
    const v = C.validateLink(track.url, { web: true });
    if (!v.ok) { toast(musicReasonText(v.reason)); return; }
    state.currentTrackId = track.id;
    musicRequest('set_current', { cur: track.id });
    const src = { kind: 'url', trackId: track.id, url: v.url, title: track.title || 'موزیک' };
    send({ t: 'source', source: src });
    const local = state.musicLocalFiles[track.id];
    const localPlayUrl = (local && local.url) ? local.url : undefined;
    Promise.resolve(applySource(src, localPlayUrl)).then(() => {
      if (!isMusicRoom()) return;
      try { video.currentTime = 0; } catch (_) {}
      playVideo();
      broadcastSync(0, true, true);
      updateControls();
      renderMusicPanel();
    });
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
    if (!isMusicRoom()) return;
    if (!state.loaded) {
      if (state.musicTracks.length) {
        const cur = state.musicTracks.find(x => x.id === state.currentTrackId) || state.musicTracks[0];
        if (cur) playMusicTrack(cur);
      } else {
        openMusicDialog();
      }
      return;
    }
    togglePlay();
    renderMusicPanel();
  }
  function me() { return { id: state.clientId, name: state.name || 'کاربر' }; }
  function send(obj, retain) {
    if (!state.conn || !state.transportReady) return null;
    if (!obj.from) obj.from = state.clientId;
    if (!obj.name) obj.name = state.name || 'کاربر';
    return state.conn.send(obj, !!retain);
  }
  function buildHello() {
    const ts = Date.now();
    state.helloSentTs.add(ts);
    if (state.helloSentTs.size > 16) state.helloSentTs.delete(state.helloSentTs.values().next().value);
    return { t: 'hello', from: state.clientId, name: state.name || 'کاربر', role: state.isHost ? 'host' : 'guest', typing: state.typingLocal, noPause: !state.pauseWhileTyping, ts };
  }
  function sendPresence() { send({ t: 'presence', typing: state.typingLocal, noPause: !state.pauseWhileTyping }); }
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
    // Ignore stale typing presences that arrive right after the user pressed play.
    if (Date.now() - state.lastLocalAction < 1500) return;
    if (state.loaded && !video.paused) { pauseVideo(); updateControls(); }
  }
  function pauseForTalk() {
    if (!state.pauseWhileTyping || isMusicRoom() || !state.loaded) return;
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
  function addMessage(text, mine, senderName) {
    state.messages.push({ text, mine, senderName, ts: Date.now() });
    if (state.messages.length > 300) state.messages.shift();
    if (!mine) { state.unread += 1; updateUnread(); }
    renderMessages();
  }
  function updateUnread() {
    const text = state.unread > 9 ? '9+' : String(state.unread);
    const hidden = state.unread <= 0;
    const b = $('unread-badge');
    if (b) { b.textContent = text; b.classList.toggle('hidden', hidden); }
    const rb = $('rail-unread');
    if (rb) { rb.textContent = text; rb.classList.toggle('hidden', hidden); }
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
    if (state.typingLocal) state.typingLocal = false;
    send({ t: 'chat', text: cut });
    addMessage(cut, true, state.name || 'من');
    showLiveItem(state.name || 'تو', cut, false);
    sendPresence();
  }
  function notifyTyping() {
    const now = Date.now();
    if (state.pauseWhileTyping) pauseForTalk();
    if (!state.typingLocal) {
      state.typingLocal = true;
      state.lastTypingSent = now;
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
    const text = 'بیا با هم فیلم ببینیم! کد اتاق: ' + (R && R.prettyCode ? R.prettyCode(state.roomCode) : state.roomCode);
    if (navigator.share) {
      navigator.share({ title: 'WMT', text, url: link }).catch(() => copyRoomLink());
    } else {
      copyRoomLink();
    }
  }
  function handleStatus(st) {
    if (!state.roomCode || state.closed) return;
    if (st.phase === 'ready') {
      state.transportReady = true;
      state.everReady = true;
      clearInlineError($('status-row'));
      state.lastHelloAt = 0;
      send(buildHello());
      if (!state.isHost) send({ t: 'state_req' });
      updateStatusUi();
    } else if (st.phase === 'connecting') {
      state.transportReady = false;
      updateStatusUi();
      if (state.everReady && state.roomCode) {
        showInlineError($('status-row'), 'اتصال اتاق قطع شد.', 'اینترنت را بررسی کن؛ برنامه خودش دوباره وصل می‌شود و اگر وصل نشد صفحه را رفرش کن.');
      }
    }
  }
  function handleMessage(msg) {
    if (!msg || typeof msg !== 'object' || state.closed) return;
    const type = msg.t || '';
    if (type === 'room_full') { showModal('room-full', true); return; }
    if (type === 'room_closed') {
      markClosedCode(state.roomCode);
      toast('میزبان اتاق را بست.');
      leaveRoom();
      return;
    }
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
      if (state.isHost) {
        // Web host auto-accepts everyone (no approval queue on web).
        if (state.peers.size >= 7) { send({ t: 'full', to: from }); return; }
      } else if (state.peers.size >= 7) {
        if (!to) send({ t: 'full', to: from });
        return;
      }
      const roleHost = msg.role === 'host';
      if (roleHost) state.hostId = from;
      peer = { id: from, name: msgName || 'کاربر', lastSeen: now, typing: false, typingUntil: 0, noPause: !!msg.noPause, role: roleHost ? 'host' : 'guest' };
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
    if (typeof msg.noPause === 'boolean') peer.noPause = !!msg.noPause;
    if (typeof msg.typing === 'boolean') {
      const wasTyping = !!peer.typing;
      peer.typing = msg.typing;
      peer.typingUntil = msg.typing ? now + 4500 : 0;
      if (msg.typing && !wasTyping && !peer.noPause) peerTalkStarted();
      renderTyping(); renderPeople();
    }
    if (type === 'hello' && msg.ts) {
      send({ t: 'time', to: from, echoTs: Number(msg.ts) || 0, ts: Date.now() });
    }
    switch (type) {
      case 'hello': case 'presence': break;
      case 'state_req': if (state.isHost && !isNewPeer) sendStateTo(from); break;
      case 'time': {
        const echo = Number(msg.echoTs) || 0;
        if (state.helloSentTs.has(echo)) {
          state.helloSentTs.delete(echo);
          state.clockOffsetMs = C.estimateClockOffset(echo, Number(msg.ts) || 0, echo, Date.now());
          state.clockSynced = true;
        }
        break;
      }
      case 'music_req': if (isMaster()) handleMusicRequest(msg, from, false); break;
      case 'music_q': applyMusicBroadcast(msg); break;
      case 'music_nack': if (msg.to === state.clientId) toast(musicReasonText(msg.reason)); break;
      case 'music_ready': break;
      case 'music_list': applyLegacyMusicList(msg.tracks); break;
      case 'chat': {
        const text = String(msg.text || '').trim().slice(0, 2000);
        if (text) {
          addMessage(text, false, peer.name);
          showLiveItem(peer.name, text, false);
          notifyChat(peer.name, text);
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
      case 'sync': applyRemoteSync(Number(msg.pos) || 0, !!msg.playing, !!msg.seek, Number(msg.at) || 0); break;
      case 'tick': if (!isMaster()) applyTick(Number(msg.pos) || 0, !!msg.playing, Number(msg.at) || 0); break;
      case 'source': if (msg.source) Promise.resolve(applySource(msg.source)).then(() => { renderMusicPanel(); }); break;
      case 'state': {
        if (isMusicRoom() && msg.musicQ) {
          const q = msg.musicQ;
          if (Number(q.rev || 0) > state.musicQueue.rev) {
            applyMusicQueueState({ rev: Number(q.rev) || 0, tracks: Array.isArray(q.tracks) ? q.tracks : [], cur: String(q.cur || ''), repeat: Number(q.repeat) || 0 }, {});
          }
        } else if (msg.musicTracks) applyLegacyMusicList(msg.musicTracks);
        const prevSrcKey = state.source ? (String(state.source.kind || '') + '|' + String(state.source.url || '') + '|' + String(state.source.trackId || '')) : '';
        if (msg.source) {
          Promise.resolve(applySource(msg.source)).then(() => {
            const nextSrcKey = state.source ? (String(state.source.kind || '') + '|' + String(state.source.url || '') + '|' + String(state.source.trackId || '')) : '';
            const recentLocal = prevSrcKey && prevSrcKey === nextSrcKey && (Date.now() - state.lastLocalAction < 2500);
            if (!recentLocal) applyRoomPlayback(msg.pos, msg.playing);
            renderMusicPanel();
          });
        } else {
          const recentLocal = prevSrcKey && (Date.now() - state.lastLocalAction < 2500);
          if (!recentLocal) applyRoomPlayback(msg.pos, msg.playing);
        }
        break;
      }
      case 'full': if (to === state.clientId) showModal('room-full', true); break;
      case 'bye': removePeer(from); break;
      default: break;
    }
    updateStatusUi();
    renderPeople();
  }
  function notifyChat(sender, text) {
    try {
      if ('Notification' in window && Notification.permission === 'granted' && document.hidden) {
        new Notification(sender, { body: text });
      }
    } catch (_) {}
  }

  setInterval(housekeeping, 500);
  function housekeeping() {
    if (!state.roomCode || state.closed || !state.transportReady) return;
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
  let renameRoomEntry = null;
  function sameRecentRoom(a, b) {
    return a.code === b.code && !!a.isHost === !!b.isHost && !!a.bothLocal === !!b.bothLocal && !!a.music === !!b.music;
  }
  function rememberRoom(code, isHost, bothLocal, music) {
    try {
      const old = loadRecent().find(r => sameRecentRoom(r, { code, isHost: !!isHost, bothLocal: !!bothLocal, music: !!music }));
      let list = loadRecent().filter(r => !sameRecentRoom(r, { code, isHost: !!isHost, bothLocal: !!bothLocal, music: !!music }));
      list.unshift({ code, isHost: !!isHost, bothLocal: !!bothLocal, music: !!music, roomName: (old && old.roomName) || '', ts: Date.now() });
      list = list.slice(0, 12);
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
  function renderRecentRow(r) {
    const row = document.createElement('div');
    row.className = 'lib-row';
    const info = document.createElement('div');
    info.className = 'lib-info';
    const nm = document.createElement('div');
    nm.className = 'lib-name';
    const customName = String(r.roomName || '').trim();
    nm.textContent = customName || R.prettyCode(r.code);
    const sub = document.createElement('div');
    sub.className = 'lib-size';
    sub.textContent = (customName ? R.prettyCode(r.code) + ' · ' : '') + (r.bothLocal && !r.music ? 'هر دو فیلم را داریم · ' : '') + (r.isHost ? 'میزبان' : 'مهمان');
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
    return row;
  }
  function renderRecent() {
    const card = $('recent-card');
    const videoList = $('recent-video-list');
    const musicList = $('recent-music-list');
    const videoEmpty = $('recent-video-empty');
    const musicEmpty = $('recent-music-empty');
    if (!card || !videoList || !musicList) return;
    const rooms = loadRecent().filter(r => !isClosedCode(r.code));
    card.classList.toggle('hidden', rooms.length === 0);
    const videoRooms = rooms.filter(r => !r.music).slice(0, 5);
    const musicRooms = rooms.filter(r => !!r.music).slice(0, 5);
    videoList.innerHTML = '';
    musicList.innerHTML = '';
    for (const r of videoRooms) videoList.appendChild(renderRecentRow(r));
    for (const r of musicRooms) musicList.appendChild(renderRecentRow(r));
    if (videoEmpty) videoEmpty.classList.toggle('hidden', videoRooms.length > 0);
    if (musicEmpty) musicEmpty.classList.toggle('hidden', musicRooms.length > 0);
  }
  function syncWebMiniUi() {
    const el = $('web-mini-player');
    if (!el) return;
    const on = !!state.minimized && !!state.roomCode && !state.closed;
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
      subEl.textContent = R.prettyCode(state.roomCode) + ' · ' + (1 + state.peers.size) + '/8';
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
    if (!state.roomCode || state.closed) return;
    state.minimized = true;
    const isMus = isMusicRoom();
    const slot = $('web-mini-video-slot');
    if (!isMus && slot && video && video.parentElement !== slot) {
      slot.appendChild(video);
    }
    const box = $('web-mini-player');
    if (box) { box.style.left = '14px'; box.style.top = ''; box.style.bottom = '14px'; }
    syncWebMiniUi();
    showScreen('home');
    renderRecent();
  }
  function restoreRoom() {
    const stage = $('stage');
    if (stage && video && video.parentElement !== stage) {
      stage.insertBefore(video, stage.firstChild);
    }
    state.minimized = false;
    syncWebMiniUi();
    if ($('web-mini-sub')) { $('web-mini-sub').classList.add('hidden'); $('web-mini-sub').textContent = ''; }
    if (state.roomCode && !state.closed) {
      showScreen('room');
      resetControlsTimer();
    }
  }
  function enterRoom(code, isHost, bothLocal, music) {
    if (state.roomCode === code && !state.closed && state.minimized && !!music === (state.mediaKind === 'music')) {
      restoreRoom();
      return;
    }
    if (state.minimized) restoreRoom();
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
    if ($('screen-room')) {
      $('screen-room').classList.toggle('music-room-active', !!music);
      $('screen-room').classList.remove('film-ui-hidden', 'film-focus-mode');
    }
    document.documentElement.classList.remove('web-pseudo-fullscreen');
    if ($('music-panel')) $('music-panel').classList.toggle('hidden', !music);
    if ($('btn-source')) $('btn-source').classList.toggle('hidden', !!music);
    if ($('btn-subs')) $('btn-subs').classList.toggle('hidden', !!music);
    if ($('btn-lyrics')) $('btn-lyrics').classList.toggle('hidden', !!music);
    if ($('btn-typing-pause')) $('btn-typing-pause').classList.toggle('hidden', !!music);
    updateTypingPauseUi();
    applyLyrics('', '');
    renderMusicPanel();
    if (isClosedCode(code)) { toast('این اتاق بسته شده و کد آن دیگر معتبر نیست.'); return; }
    state.roomCode = code;
    state.isHost = isHost;
    state.bothLocal = !!bothLocal;
    state.localCopyUrl = '';
    state.localCopyName = '';
    state.bothPromptShownFor = '';
    hideBothPickPrompt();
    state.closed = false;
    state.transportReady = false;
    state.everReady = false;
    state.peers.clear();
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
    updateUnread();
    if (state.conn) { try { state.conn.close(); } catch (_) {} }
    state.conn = new R.RoomConnection(code, state.clientId, handleMessage, handleStatus);
    showScreen('room');
    $('empty-code').textContent = R.prettyCode(code);
    $('empty-actions').innerHTML = '';
    const btn = document.createElement('button');
    btn.className = 'btn primary big';
    btn.textContent = music ? 'افزودن موزیک' : (state.bothLocal ? 'انتخاب نسخه‌ی فیلم خودت' : 'انتخاب لینک فیلم');
    btn.addEventListener('click', () => { if (isMusicRoom()) openMusicDialog(); else openSourceDialog(); });
    $('empty-actions').appendChild(btn);
    $('empty-prompt').textContent = music
      ? 'لینک مستقیم صوتی اضافه کن یا فایل مشترک هر دو دستگاه را انتخاب کن.'
      : (state.bothLocal
        ? 'هر دو فیلم را دارید: هر دستگاه نسخه‌ی محلی خودش را پخش می‌کند و فقط کنترل و چت از اینترنت رد می‌شود.'
        : 'کد اتاق را برای بقیه بفرست تا وارد شوند.');
    $('btn-close-room').classList.toggle('hidden', !isHost);
    rememberRoom(code, isHost, state.bothLocal, !!music);
    updateRoomHeader();
    renderMessages();
    renderPeople();
    renderTyping();
    updateStatusUi();
    updateControls();
    resetControlsTimer();
    try { if ('Notification' in window && Notification.permission === 'default') Notification.requestPermission(); } catch (_) {}
  }
  function leaveRoom() {
    if (state.closed) return;
    state.closed = true;
    state.minimized = false;
    const stage = $('stage');
    if (stage && video && video.parentElement !== stage) {
      stage.insertBefore(video, stage.firstChild);
    }
    syncWebMiniUi();
    try { send({ t: 'bye' }); } catch (_) {}
    if (state.conn) { try { state.conn.close(); } catch (_) {} state.conn = null; }
    state.transportReady = false;
    state.peers.clear();
    state.drawerOpen = false;
    destroyVideo();
    state.blocked = new Set();
    state.focusMode = false;
    if ($('screen-room')) $('screen-room').classList.remove('music-room-active', 'film-ui-hidden', 'film-focus-mode'); document.documentElement.classList.remove('force-landscape');
    document.documentElement.classList.remove('web-pseudo-fullscreen');
    showScreen('home');
    renderRecent();
    setTimeout(() => { state.closed = false; }, 50);
  }
  function updateRoomHeader() { $('code-chip').textContent = R.prettyCode(state.roomCode); }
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
    if (state.peers.size === 0) row.appendChild(pill(state.isHost ? 'منتظر ورود بقیه...' : 'منتظر میزبان...', true));
    else row.appendChild(pill('متصل', false));
    if (state.minimized) syncWebMiniUi();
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
  function setUrlSource(raw, opts) {
    const url = String(raw || '').trim();
    if (!/^https?:\/\//i.test(url)) return false;
    if (!(opts && opts.keepLocalFile)) state.localCopyFile = null;
    const title = url.split('?')[0].replace(/\/+$/, '').split('/').pop() || url;
    const src = { kind: 'url', url, title };
    applySource(src);
    state.lastLocalAction = Date.now();
    send({ t: 'source', source: src });
    broadcastSync(0, false, true);
    return true;
  }
  function showBothPickPrompt(title) {
    if (isMusicRoom() || state.localCopyUrl) return;
    state.bothLocal = true;
    const key = String(title || '').trim();
    if (!key || state.bothPromptShownFor === key) return;
    state.bothPromptShownFor = key;
    const nameEl = $('both-pick-name');
    if (nameEl) nameEl.textContent = key;
    showModal('dialog-both-pick', true);
    toast('فرد مقابل فیلم را انتخاب کرد');
  }
  function hideBothPickPrompt() {
    showModal('dialog-both-pick', false);
  }
  function useLocalFile(file) {
    if (!file) return;
    const url = URL.createObjectURL(file);
    state.localCopyFile = file;
    state.localCopyName = file.name;
    if (state.bothLocal) {
      hideBothPickPrompt();
      state.bothPromptShownFor = '';
      state.localCopyUrl = url;
      const src = { kind: 'both', title: file.name, url: '' };
      applySource(src, url);
      send({ t: 'source', source: src });
      if ($('home-local-name')) $('home-local-name').textContent = 'فایل انتخاب‌شده: ' + file.name;
      $('local-name').textContent = 'فایل انتخاب‌شده: ' + file.name;
      toast('نسخه‌ی محلی فیلم روی این دستگاه آماده شد');
    } else {
      // Non both-local: keep local only for this device; other peers need a direct link.
      state.localCopyUrl = url;
      const src = { kind: 'url', url: '', title: file.name };
      applySource(src, url);
      toast('فایل فقط روی این دستگاه پخش می‌شود. برای پخش روی بقیه، لینک یا حالت «هر دو فیلم را داریم» را انتخاب کن.');
    }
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
    const hiddenUi = !state.controlsVisible;
    $('controls-layer').classList.toggle('dim', hiddenUi);
    const roomEl = $('screen-room');
    if (roomEl) roomEl.classList.toggle('film-ui-hidden', hiddenUi && !isMusicRoom());
    syncRailVisibility();
    updateTimes();
    if (isMusicRoom()) renderMusicPanel();
    if (state.minimized) syncWebMiniUi();
    syncWakeLock(wantsPlaying());
    if (wantsPlaying()) resetControlsTimer();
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
      const t = (Number(video.currentTime) || 0) * 1000;
      const cue = window.WMSubtitles.findCue(state.externalSub.cues, t);
      if (cue) merged = cue.text;
    }
    if (!merged && !state.externalSub && state.extractedSubs && window.WMSubtitles) {
      const tn = pickPreferredExtractedTrack(state.extractedSubs.tracks);
      const cues = tn >= 0 ? (state.extractedSubs.cuesByTrack[tn] || state.extractedSubs.cuesByTrack[String(tn)]) : null;
      if (Array.isArray(cues) && cues.length) {
        const t = (Number(video.currentTime) || 0) * 1000;
        const cue = window.WMSubtitles.findCue(cues, t);
        if (cue) merged = cue.text;
      }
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
    if (IS_IOS) { html.classList.remove('force-landscape'); return; }
    if (state.focusMode && window.innerHeight > window.innerWidth) {
      html.classList.add('force-landscape');
      html.style.setProperty('--fl-w', window.innerWidth + 'px');
      html.style.setProperty('--fl-h', window.innerHeight + 'px');
    } else {
      html.classList.remove('force-landscape');
    }
  }
  function lockLandscape() {
    if (!IS_IOS) {
      try {
        if (screen.orientation && screen.orientation.lock) {
          screen.orientation.lock('landscape').catch(() => {});
        }
      } catch (_) {}
    }
    syncForcedLandscape();
    setTimeout(syncForcedLandscape, 250);
    setTimeout(syncForcedLandscape, 700);
  }
  function unlockLandscape() {
    if (!IS_IOS) {
      try {
        if (screen.orientation && screen.orientation.unlock) screen.orientation.unlock();
      } catch (_) {}
    }
    document.documentElement.classList.remove('force-landscape');
    document.documentElement.classList.remove('web-pseudo-fullscreen');
  }
  function applyUiVisibility() {
    const hidden = !state.controlsVisible;
    const room = $('screen-room');
    if (room) room.classList.toggle('film-ui-hidden', hidden);
    $('controls-layer').classList.toggle('dim', hidden);
    syncRailVisibility();
  }
  function applyFocusMode() {
    const room = $('screen-room');
    state.controlsVisible = !state.focusMode;
    if (room) room.classList.toggle('film-ui-hidden', !!state.focusMode);
    if (IS_IOS) document.documentElement.classList.toggle('web-pseudo-fullscreen', !!state.focusMode);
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
    document.documentElement.classList.remove('web-pseudo-fullscreen');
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
  $('stage').addEventListener('click', (e) => {
    if (!state.loaded || isMusicRoom()) return;
    if (e.target.closest('button, input, .panel, .modal, .room-top, .room-bottom')) return;
    state.controlsVisible = !state.controlsVisible;
    applyUiVisibility();
    updateControls();
  });

  // ---------------------------------------------------------------- chat / people UI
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
      info.appendChild(nm); info.appendChild(sub);
      row.appendChild(avatar); row.appendChild(info);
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
  }

  // ---------------------------------------------------------------- source / upload / subtitles
  function openSourceDialog() {
    $('src-url-box').classList.add('hidden');
    $('url-error').classList.add('hidden');
    $('url-input').value = '';
    showModal('dialog-source', true);
  }
  function uploadMediaFast(file, onProgress) {
    const STALL_MS = 60000;
    const MAX_MS = 10 * 60 * 1000;
    function xhrPost(url, makeBody, parse, headers) {
      return new Promise((resolve, reject) => {
        const xhr = new XMLHttpRequest();
        let stallTimer = null, maxTimer = null, finished = false;
        const clear = () => { if (stallTimer) clearTimeout(stallTimer); if (maxTimer) clearTimeout(maxTimer); stallTimer = maxTimer = null; };
        const done = (ok, val) => { if (finished) return; finished = true; clear(); if (ok) resolve(val); else reject(val); };
        const arm = () => { if (stallTimer) clearTimeout(stallTimer); stallTimer = setTimeout(() => { try { xhr.abort(); } catch (_) {} done(false, new Error('upload_stalled')); }, STALL_MS); };
        xhr.open('POST', url);
        if (headers) Object.keys(headers).forEach(k => xhr.setRequestHeader(k, headers[k]));
        xhr.upload.onprogress = (ev) => {
          arm();
          if (ev.lengthComputable && typeof onProgress === 'function') onProgress(Math.round(ev.loaded / ev.total * 100));
        };
        // Once the file is fully sent, wait for the host response without cutting it at the stall limit.
        xhr.upload.onload = () => { if (stallTimer) { clearTimeout(stallTimer); stallTimer = null; } };
        xhr.onload = () => { Promise.resolve().then(() => parse(xhr)).then(v => done(true, v)).catch(e => done(false, e || new Error('upload_failed'))); };
        xhr.onerror = () => done(false, new Error('upload_network'));
        xhr.onabort = () => done(false, new Error('upload_aborted'));
        xhr.ontimeout = () => done(false, new Error('upload_timeout'));
        maxTimer = setTimeout(() => { try { xhr.abort(); } catch (_) {} done(false, new Error('upload_timeout')); }, MAX_MS);
        arm();
        try { xhr.send(makeBody()); } catch (e) { done(false, e); }
      });
    }
    const fileName = file.name || 'track.mp3';
    const tryServer = () => xhrPost('/api/upload', () => file, (xhr) => {
      if (xhr.status >= 200 && xhr.status < 300) {
        try { const j = JSON.parse(xhr.responseText || '{}'); if (j && j.ok && j.url) return j.url; } catch (_) {}
      }
      throw new Error('server_upload_failed');
    }, { 'X-Filename': encodeURIComponent(fileName) });
    const tryLitterbox = () => xhrPost('https://litterbox.catbox.moe/resources/internals/api.php', () => {
      const fd = new FormData(); fd.append('reqtype', 'fileupload'); fd.append('time', '72h'); fd.append('fileToUpload', file, fileName); return fd;
    }, (xhr) => {
      const txt = String(xhr.responseText || '').trim();
      if (xhr.status >= 200 && xhr.status < 300 && /^https:\/\//i.test(txt)) return txt;
      throw new Error('litterbox_failed');
    });
    const tryCatbox = () => xhrPost('https://catbox.moe/user/api.php', () => {
      const fd = new FormData(); fd.append('reqtype', 'fileupload'); fd.append('fileToUpload', file, fileName); return fd;
    }, (xhr) => {
      const txt = String(xhr.responseText || '').trim();
      if (xhr.status >= 200 && xhr.status < 300 && /^https:\/\//i.test(txt)) return txt;
      throw new Error('catbox_failed');
    });
    const tryPomf = () => xhrPost('https://pomf2.lain.la/upload.php', () => {
      const fd = new FormData(); fd.append('files[]', file, fileName); return fd;
    }, (xhr) => {
      try {
        const j = JSON.parse(xhr.responseText || '{}');
        const link = j && j.files && j.files[0] && j.files[0].url;
        if (link && /^https:\/\//i.test(link)) return link;
      } catch (_) {}
      throw new Error('pomf_failed');
    });
    const tryWorkerUpload = () => xhrPost(MEDIA_PROXY_BASE + '/upload', () => {
      const fd = new FormData(); fd.append('file', file, fileName); fd.append('name', fileName); return fd;
    }, (xhr) => {
      try {
        const j = JSON.parse(xhr.responseText || '{}');
        const link = String((j && (j.proxyUrl || j.url)) || '');
        if (j && j.ok && /^https:\/\//i.test(link)) return link;
      } catch (_) {}
      throw new Error('worker_upload_failed');
    });
    const tryTmpfiles = () => xhrPost('https://tmpfiles.org/api/v1/upload', () => {
      const fd = new FormData(); fd.append('file', file, fileName); return fd;
    }, (xhr) => {
      try {
        const j = JSON.parse(xhr.responseText || '{}');
        const rawUrl = j && j.data && j.data.url;
        if (rawUrl) {
          const direct = String(rawUrl).replace('http://', 'https://').replace('tmpfiles.org/', 'tmpfiles.org/dl/');
          if (/^https:\/\//i.test(direct)) return direct;
        }
      } catch (_) {}
      throw new Error('tmpfiles_failed');
    });
    // Prefer our own Worker storage so uploads work on Wi-Fi and mobile networks alike.
    return tryServer()
      .catch(() => tryWorkerUpload())
      .catch(() => tryLitterbox())
      .catch(() => tryCatbox())
      .catch(() => tryPomf())
      .catch(() => tryTmpfiles());
  }
  function parseTrackName(fileName) {
    const base = String(fileName || 'موزیک').replace(/\.[^.]+$/, '').replace(/_/g, ' ').trim();
    const m = base.match(/^(.+?)\s*[-–—]\s*(.+)$/);
    if (m) return { artist: m[1].trim(), title: m[2].trim() };
    return { artist: '', title: base || 'موزیک' };
  }
  function parseId3Apic(u8) {
    if (u8.length < 10 || u8[0] !== 0x49 || u8[1] !== 0x44 || u8[2] !== 0x33) return null; // "ID3"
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
        let mime = '';
        while (p < fe && u8[p] !== 0) { mime += String.fromCharCode(u8[p]); p++; }
        p += 2; // null byte + picture type
        if (enc === 1 || enc === 2) {
          while (p + 1 < fe && !(u8[p] === 0 && u8[p + 1] === 0)) p += 2;
          p += 2;
        } else {
          while (p < fe && u8[p] !== 0) p++;
          p += 1;
        }
        if (p < fe) return { bytes: u8.subarray(p, fe), mime: mime || 'image/jpeg' };
      }
      pos += 10 + size;
    }
    return null;
  }
  function parseMp4Covr(u8) {
    // Quick scan for 'covr' atom inside MP4/M4A header
    for (let i = 0; i + 16 < u8.length; i++) {
      if (u8[i] === 0x63 && u8[i + 1] === 0x6F && u8[i + 2] === 0x76 && u8[i + 3] === 0x72) {
        const covrSize = i >= 4 ? (((u8[i - 4] << 24) >>> 0) + (u8[i - 3] << 16) + (u8[i - 2] << 8) + u8[i - 1]) : 0;
        const end = Math.min(u8.length, covrSize > 16 ? (i - 4 + covrSize) : (i + 512 * 1024));
        let p = i + 4;
        while (p + 16 <= end) {
          const dSize = ((u8[p] << 24) >>> 0) + (u8[p + 1] << 16) + (u8[p + 2] << 8) + u8[p + 3];
          const dt = String.fromCharCode(u8[p + 4], u8[p + 5], u8[p + 6], u8[p + 7]);
          if (dSize < 16 || p + dSize > end) break;
          if (dt === 'data') {
            const flag = u8[p + 11];
            const mime = flag === 14 ? 'image/png' : 'image/jpeg';
            return { bytes: u8.subarray(p + 16, p + dSize), mime };
          }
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
              const dataUrl = c.toDataURL('image/jpeg', q);
              const raw = dataUrl.split(',')[1] || '';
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
      const head = new Uint8Array(await file.slice(0, Math.min(file.size, 3 * 1024 * 1024)).arrayBuffer());
      const pic = parseId3Apic(head) || parseMp4Covr(head);
      if (!pic || !pic.bytes || pic.bytes.length < 32) return '';
      return await compressCoverToB64(new Blob([pic.bytes], { type: pic.mime }));
    } catch (_) {
      return '';
    }
  }
  async function uploadMusicFiles(fileList, replaceId) {
    if (!isMusicRoom()) return;
    const files = Array.from(fileList || []);
    const status = $('music-upload-status');
    if (!files.length) {
      if (status) status.textContent = 'اول یک یا چند فایل صوتی انتخاب کن.';
      return;
    }
    const remaining = replaceId ? 1 : (10 - state.musicTracks.length);
    if (remaining <= 0) { toast(musicReasonText('full')); return; }
    const picked = files.slice(0, remaining);
    const btn = $('btn-music-upload');
    if (btn) btn.disabled = true;
    const addedTracks = [];
    const hasCurrent = state.musicTracks.length > 0 && !!state.currentTrackId;
    try {
      for (let i = 0; i < picked.length; i++) {
        const file = picked[i];
        if (!/^audio\//i.test(file.type || '') && !/\.(mp3|m4a|wav|ogg|flac|aac|oga|opus)$/i.test(file.name || '')) {
          toast('فایل صوتی نیست: ' + file.name);
          continue;
        }
        const meta = parseTrackName(file.name);
        if (status) status.textContent = 'در حال آپلود (' + (i + 1) + '/' + picked.length + '): ' + meta.title + '... 0%';
        const [link, coverB64] = await Promise.all([
          uploadMediaFast(file, (pct) => {
            if (status) status.textContent = 'در حال آپلود (' + (i + 1) + '/' + picked.length + '): ' + meta.title + '... ' + pct + '%';
          }),
          extractAudioCoverB64(file)
        ]);
        const trackId = replaceId || newTrackId('m');
        const track = {
          id: trackId,
          kind: 'url',
          title: meta.title,
          artist: meta.artist,
          url: link,
          uploader: state.name || 'کاربر',
          coverB64: coverB64 || ''
        };
        try {
          const old = state.musicLocalFiles[trackId];
          if (old && old.url) URL.revokeObjectURL(old.url);
          state.musicLocalFiles[trackId] = { url: URL.createObjectURL(file), name: file.name, size: file.size || 0, durMs: 0 };
        } catch (_) {}
        addedTracks.push(track);
        if (replaceId) {
          musicRequest('replace', { ids: [replaceId], tracks: [track], cur: track.id });
        } else {
          musicRequest('add', (!hasCurrent && i === 0) ? { tracks: [track], cur: track.id } : { tracks: [track] });
        }
      }
      if (addedTracks.length) {
        if (status) status.textContent = addedTracks.length + ' آهنگ آپلود شد و به صف اضافه شد؛ برای پخش دکمه‌ی پخش را بزن.';
        toast(replaceId ? 'آهنگ جایگزین شد' : (addedTracks.length + ' آهنگ برای همه اضافه شد'));
        clearInlineError($('music-upload-status'));
        if ($('music-upload-file')) $('music-upload-file').value = '';
        if (!replaceId) showModal('dialog-music', false);
        renderMusicPanel();
      } else if (status) {
        status.textContent = 'هیچ فایل صوتی معتبری آپلود نشد.';
      }
    } catch (_) {
      if (status) status.textContent = 'آپلود ناموفق بود؛ اتصال اینترنت یا حجم فایل را بررسی کن.';
      toast('آپلود موزیک ناموفق بود');
      showInlineError(status || $('dialog-music'), 'آپلود موزیک انجام نشد.', 'اینترنت را عوض کن یا فایل کوچک‌تری انتخاب کن و دوباره تلاش کن؛ اگر تکرار شد صفحه را رفرش کن.');
    } finally {
      if (btn) btn.disabled = false;
    }
  }
  function renderSubsDialog() {
    const listEl = $('subs-embedded-list');
    const noteEl = $('subs-embedded-note');
    if (listEl) {
      listEl.innerHTML = '';
      const mkBtn = (label, active, onClick) => {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = 'btn small ' + (active ? 'primary' : 'ghost');
        b.textContent = label;
        b.addEventListener('click', onClick);
        listEl.appendChild(b);
      };
      const embedded = embeddedSubtitleTracks();
      const ex = state.extractedSubs;
      const exTracks = (ex && Array.isArray(ex.tracks)) ? ex.tracks.filter(t => t.isText) : [];
      const exBitmap = (ex && Array.isArray(ex.tracks)) ? ex.tracks.filter(t => t.isBitmap) : [];
      const activeExTn = (!state.subtitlesOff && !state.externalSub) ? pickPreferredExtractedTrack(exTracks) : -1;
      mkBtn('خاموش', !!state.subtitlesOff, () => {
        state.subtitlesOff = true;
        applyActiveSubtitle();
        renderSubsDialog();
      });
      mkBtn('خودکار', !state.subtitlesOff && !state.externalSub && state.selectedEmbeddedTrack < 0 && state.selectedExtractedTrack < 0, () => {
        state.externalSub = null;
        state.subtitlesOff = false;
        state.selectedEmbeddedTrack = -1;
        state.selectedExtractedTrack = -1;
        applyActiveSubtitle();
        renderSubsDialog();
      });
      exTracks.forEach((t, n) => {
        const cnt = (ex.cuesByTrack && ex.cuesByTrack[t.trackNumber]) ? ex.cuesByTrack[t.trackNumber].length : 0;
        const baseLabel = t.label || ('ترک ' + (n + 1));
        const label = baseLabel + (cnt ? (' (' + cnt + ')') : '');
        mkBtn(label, !state.subtitlesOff && !state.externalSub && t.trackNumber === activeExTn, () => {
          state.externalSub = null;
          state.subtitlesOff = false;
          state.selectedExtractedTrack = t.trackNumber;
          applyActiveSubtitle();
          renderSubsDialog();
        });
      });
      embedded.forEach((item, n) => {
        const t = item.track;
        const label = (t.label && String(t.label).trim()) || (t.language && String(t.language).trim()) || ('زیرنویس ' + (n + 1));
        mkBtn(label, !state.subtitlesOff && !state.externalSub && exTracks.length === 0 && (t.mode === 'showing' || t.mode === 'hidden'), () => {
          state.externalSub = null;
          state.subtitlesOff = false;
          state.selectedEmbeddedTrack = item.index;
          applyActiveSubtitle();
          renderSubsDialog();
        });
      });
      const fullScanBtn = $('subs-full-scan');
      if (fullScanBtn) {
        const remoteUrl = state.extractSourceUrl && /^https?:\/\//i.test(state.extractSourceUrl);
        const scanningNow = !!(ex && ex.scanning);
        fullScanBtn.classList.toggle('hidden', !(remoteUrl && exTracks.length === 0 && !scanningNow));
      }
      if (noteEl) {
        if (!state.loaded) noteEl.textContent = 'اول یک فیلم یا سریال انتخاب کن.';
        else if (ex && ex.scanning) {
          const pct = Math.round((ex.progress || 0) * 100);
          noteEl.textContent = 'در حال استخراج مستقیم زیرنویس از داخل فایل...' + (pct > 0 ? (' ' + pct + '٪') : '') + (ex.count ? (' (' + ex.count + ' خط)') : '');
        } else if (exTracks.length > 0) {
          noteEl.textContent = exTracks.length + ' زیرنویس متنی از داخل فایل ' + String(ex.format || '').toUpperCase() + ' استخراج شد و خودکار نمایش داده می‌شود.' + (ex.partial ? ' (بخشی از لینک خوانده شد)' : '');
        } else if (embedded.length > 0) {
          noteEl.textContent = embedded.length + ' زیرنویس داخل ویدیو شناسایی شد.';
        } else if (exBitmap.length > 0) {
          noteEl.textContent = 'زیرنویس داخل این فایل از نوع تصویری (PGS/VobSub) است و فقط در نسخه اندروید پشتیبانی می‌شود.';
        } else if (ex && ex.error && !ex.format) {
          const errCode = String(ex.error);
          if (errCode === 'cors_or_network' || errCode === 'http_502' || errCode === 'http_403') {
            noteEl.textContent = 'سرور فیلم یا پراکسی اجازه‌ی خواندن زیرنویس داخلی این لینک را نداد (' + errCode + '). زیرنویس جداگانه از پایین اضافه کن یا بررسی کامل را امتحان کن.';
          } else if (errCode === 'timeout') {
            noteEl.textContent = 'پاسخ سرور فیلم برای خواندن زیرنویس داخلی بیش از حد طول کشید. زیرنویس جداگانه از پایین اضافه کن یا دوباره تلاش کن.';
          } else if (errCode === 'no_range' || errCode === 'size_limit') {
            noteEl.textContent = 'این لینک از خواندن بخشی (Range) پشتیبانی نمی‌کند و حجم آن بیش از حد بررسی خودکار است. دکمه‌ی بررسی کامل یا زیرنویس جداگانه را استفاده کن.';
          } else {
            noteEl.textContent = 'خواندن زیرنویس داخلی از این لینک ناموفق بود (' + errCode + '). زیرنویس جداگانه از پایین اضافه کن.';
          }
        } else {
          const limitNote = state.extractedSubs ? ' (یا فایل بزرگ‌تر از حد دانلود خودکار است)' : '';
          noteEl.textContent = 'در داخل این فایل زیرنویس متنی پیدا نشد' + limitNote + '. اگر فایل بزرگ است با دکمه‌ی زیر کامل دریافت و بررسی کن، یا زیرنویس جداگانه از پایین اضافه کن.';
        }
      }
    }
    $('subs-state').textContent = state.externalSub ? ('فایل فعلی: ' + state.externalSub.name + (state.subtitlesOff ? ' (خاموش)' : '')) : 'زیرنویس جداگانه‌ای اضافه نشده.';
    $('subs-remove').classList.toggle('hidden', !state.externalSub);
  }
  function cueBackground() {
    const m = String(state.subBg || '').match(/rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)/);
    if (!m) return state.subBg;
    const baseA = m[4] === undefined ? 1 : Number(m[4]);
    const alpha = Math.max(0, Math.min(1, baseA * state.subOpacity));
    return 'rgba(' + m[1] + ',' + m[2] + ',' + m[3] + ',' + alpha.toFixed(3) + ')';
  }
  function applySubSettings(skipInputSync) {
    document.documentElement.style.setProperty('--cue-size', state.subSize + 'px');
    document.documentElement.style.setProperty('--cue-bg', cueBackground());
    document.documentElement.style.setProperty('--cue-color', state.subColor);
    document.documentElement.style.setProperty('--cue-weight', state.subBold ? '800' : '500');
    $('sub-size').value = String(state.subSize);
    $('sub-size-val').textContent = String(state.subSize);
    $('sub-bg').value = state.subBg;
    $('sub-opacity').value = String(Math.round(state.subOpacity * 100));
    $('sub-opacity-val').textContent = String(Math.round(state.subOpacity * 100));
    $('sub-color').value = state.subColor;
    $('sub-bold').checked = !!state.subBold;
  }

  // ---------------------------------------------------------------- events
  if ($('btn-music-create')) $('btn-music-create').addEventListener('click', () => {
    if (!requireName()) return;
    let code = R.generateCode();
    while (isClosedCode(code)) code = R.generateCode();
    enterRoom(code, true, false, true);
  });
  if ($('btn-music-join')) $('btn-music-join').addEventListener('click', () => {
    if (!requireName()) return;
    state.pendingMusic = true;
    $('join-code').value = '';
    $('join-error').classList.add('hidden');
    showModal('dialog-join', true);
    $('join-code').focus();
  });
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
  $('btn-create').addEventListener('click', () => { if (!requireName()) return; let code = R.generateCode(); while (isClosedCode(code)) code = R.generateCode(); enterRoom(code, true, $('both-local').checked); });
  $('btn-join').addEventListener('click', () => {
    if (!requireName()) return;
    state.pendingMusic = false;
    $('join-code').value = '';
    $('join-error').classList.add('hidden');
    showModal('dialog-join', true);
    $('join-code').focus();
  });
  $('join-cancel').addEventListener('click', () => showModal('dialog-join', false));
  $('join-ok').addEventListener('click', () => {
    const code = R.normalizeCode($('join-code').value);
    if (code.length !== 8) { $('join-error').classList.remove('hidden'); return; }
    if (isClosedCode(code)) {
      const err = $('join-error');
      if (err) { err.textContent = 'این اتاق توسط میزبان بسته شده و کد آن دیگر معتبر نیست.'; err.classList.remove('hidden'); }
      return;
    }
    showModal('dialog-join', false);
    enterRoom(code, false, $('both-local').checked, state.pendingMusic);
  });
  $('join-code').addEventListener('keydown', (e) => { if (e.key === 'Enter') $('join-ok').click(); });
  if ($('home-local-file')) $('home-local-file').addEventListener('change', (e) => useLocalFile(e.target.files && e.target.files[0]));
  $('local-file').addEventListener('change', (e) => useLocalFile(e.target.files && e.target.files[0]));

  $('btn-leave').addEventListener('click', leaveRoom);
  if ($('btn-copy-link')) $('btn-copy-link').addEventListener('click', copyRoomLink);
  if ($('btn-share-link')) $('btn-share-link').addEventListener('click', shareRoomLink);
  window.addEventListener('resize', () => { layoutReactionRail(); });
  video.addEventListener('loadedmetadata', layoutReactionRail);
  $('code-chip').addEventListener('click', () => {
    const text = R.prettyCode(state.roomCode);
    if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(() => toast('کد اتاق کپی شد')).catch(() => {});
    toast('کد اتاق: ' + text);
  });
  $('btn-close-room').addEventListener('click', () => {
    if (!state.isHost) return;
    const closeMsg = window.WMTi18n ? window.WMTi18n.t('اتاق برای همه بسته شود؟') : 'اتاق برای همه بسته شود؟';
    if (!confirm(closeMsg)) return;
    markClosedCode(state.roomCode);
    try { send({ t: 'room_closed' }, true); } catch (_) {}
    toast('اتاق برای همه بسته شد.');
    setTimeout(leaveRoom, 220);
  });
  $('btn-chat').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'chat') closeDrawer(); else openDrawer('chat'); });
  $('people-chip').addEventListener('click', () => { if (state.drawerOpen && state.drawerTab === 'people') closeDrawer(); else openDrawer('people'); });
  $('panel-close').addEventListener('click', closeDrawer);
  $('tab-chat').addEventListener('click', () => openDrawer('chat'));
  $('tab-people').addEventListener('click', () => openDrawer('people'));
  if ($('btn-typing-pause')) {
    updateTypingPauseUi();
    $('btn-typing-pause').addEventListener('click', () => {
      if (state.pauseWhileTyping) setPauseWhileTyping(false);
      else showModal('dialog-typing-pause', true);
    });
  }
  if ($('typing-pause-yes')) $('typing-pause-yes').addEventListener('click', () => {
    showModal('dialog-typing-pause', false);
    setPauseWhileTyping(true);
  });
  if ($('typing-pause-no')) $('typing-pause-no').addEventListener('click', () => showModal('dialog-typing-pause', false));
  if ($('both-pick-choose')) $('both-pick-choose').addEventListener('click', () => {
    hideBothPickPrompt();
    if ($('local-file')) {
      $('local-file').value = '';
      $('local-file').click();
    }
  });
  if ($('both-pick-close')) $('both-pick-close').addEventListener('click', hideBothPickPrompt);
  $('btn-source').addEventListener('click', openSourceDialog);
  $('src-close').addEventListener('click', () => showModal('dialog-source', false));
  $('src-url-btn').addEventListener('click', () => { $('src-url-box').classList.toggle('hidden'); $('url-input').focus(); });
  $('url-ok').addEventListener('click', () => {
    if (setUrlSource($('url-input').value)) { clearInlineError($('url-error')); showModal('dialog-source', false); toast('فیلم برای همه تنظیم شد'); }
    else { $('url-error').classList.remove('hidden'); showInlineError($('url-error'), 'لینک فیلم معتبر نیست.', 'لینک را با http:// یا https:// بررسی کن و دوباره تأیید کن.'); }
  });
  $('btn-subs').addEventListener('click', () => { renderSubsDialog(); showModal('dialog-subs', true); });
  if ($('btn-subs-bar')) $('btn-subs-bar').addEventListener('click', () => { renderSubsDialog(); showModal('dialog-subs', true); });
  if ($('btn-lyrics') && $('lyrics-input')) {
    $('btn-lyrics').addEventListener('click', () => {
      if (!isMusicRoom()) $('lyrics-input').click();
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

  // Music room: direct links, uploads or shared local files.
  function openMusicDialog() {
    if (!isMusicRoom()) return;
    const err = $('music-links-error'); if (err) err.classList.add('hidden');
    if ($('music-links-input')) $('music-links-input').value = '';
    if ($('music-both-files')) $('music-both-files').value = '';
    if ($('music-both-status')) $('music-both-status').textContent = '';
    showModal('dialog-music', true);
  }
  if ($('btn-music-add')) $('btn-music-add').addEventListener('click', openMusicDialog);
  if ($('btn-music-upload')) $('btn-music-upload').addEventListener('click', () => {
    const inp = $('music-upload-file');
    if (inp && inp.files && inp.files.length) uploadMusicFiles(inp.files);
    else if (inp) inp.click();
  });
  if ($('music-upload-file')) $('music-upload-file').addEventListener('change', (e) => {
    const files = e.target.files;
    if (files && files.length) uploadMusicFiles(files);
  });
  // Swipe / drag horizontally on the coverflow carousel to switch tracks smoothly.
  (function bindCoverflowSwipe() {
    const cf = $('music-coverflow');
    if (!cf) return;
    let startX = null;
    cf.addEventListener('pointerdown', (e) => { startX = e.clientX; });
    cf.addEventListener('pointerup', (e) => {
      if (startX == null) return;
      const dx = e.clientX - startX;
      startX = null;
      if (Math.abs(dx) > 48 && isMusicRoom() && state.musicTracks.length > 1) {
        skipMusic(dx < 0 ? 1 : -1);
      }
    });
    cf.addEventListener('pointercancel', () => { startX = null; });
  })();
  document.addEventListener('keydown', (e) => {
    if (!isMusicRoom() || !$('screen-room').classList.contains('active')) return;
    const tag = (e.target && e.target.tagName || '').toUpperCase();
    if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return;
    if (e.key === 'ArrowRight') { e.preventDefault(); skipMusic(1); }
    else if (e.key === 'ArrowLeft') { e.preventDefault(); skipMusic(-1); }
    else if (e.key === ' ') { e.preventDefault(); toggleMusicPlay(); }
  });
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
  if ($('music-cover')) $('music-cover').addEventListener('click', (ev) => {
    if (ev.target && ev.target.closest('#music-more-btn')) return;
    if ($('music-sheet')) $('music-sheet').classList.remove('hidden');
  });
  if ($('music-more-btn')) $('music-more-btn').addEventListener('click', (ev) => {
    ev.stopPropagation();
    const sh = $('music-sheet');
    if (sh) sh.classList.toggle('hidden');
  });
  if ($('music-sheet-close')) $('music-sheet-close').addEventListener('click', () => {
    const sh = $('music-sheet');
    if (sh) sh.classList.add('hidden');
  });
  if ($('music-copy-code')) $('music-copy-code').addEventListener('click', () => {
    if ($('code-chip')) $('code-chip').click();
  });
  if ($('music-people-btn')) $('music-people-btn').addEventListener('click', () => {
    if ($('people-chip')) $('people-chip').click();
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
  if ($('music-prev')) $('music-prev').addEventListener('click', () => skipMusic(-1));
  if ($('music-next')) $('music-next').addEventListener('click', () => skipMusic(1));
  if ($('music-play')) $('music-play').addEventListener('click', toggleMusicPlay);
  if ($('music-repeat')) $('music-repeat').addEventListener('click', cycleMusicRepeat);
  $('subs-close').addEventListener('click', () => showModal('dialog-subs', false));
  $('subs-file').addEventListener('change', async (e) => {
    const f = e.target.files && e.target.files[0];
    if (!f) return;
    try {
      const buf = await f.arrayBuffer();
      const text = window.WMSubtitles.decodeBytes(buf);
      const cues = window.WMSubtitles.parse(text);
      state.externalSub = { name: f.name, cues, text: text.slice(0, 500000) };
      state.subtitlesOff = false;
      applyActiveSubtitle();
      updateSubtitleOverlay();
      renderSubsDialog();
      toast(cues.length ? ('زیرنویس اضافه شد (' + cues.length + ' خط)') : 'زیرنویس خالی یا نامعتبر بود');
    } catch (_) {
      toast('خواندن فایل زیرنویس ممکن نشد');
    }
    e.target.value = '';
  });
  if ($('subs-full-scan')) $('subs-full-scan').addEventListener('click', () => {
    const remoteUrl = state.extractSourceUrl || (state.sourceScanUrl || '');
    if (!remoteUrl) return;
    toast('در حال دریافت کامل فایل برای استخراج زیرنویس...');
    startEmbeddedSubExtraction(null, remoteUrl, { fullScan: true });
  });
  $('subs-remove').addEventListener('click', () => {
    state.externalSub = null;
    state.subtitlesOff = false;
    state.selectedEmbeddedTrack = -1;
    state.selectedExtractedTrack = -1;
    applyActiveSubtitle();
    renderSubsDialog();
  });
  $('sub-size').addEventListener('input', (e) => {
    state.subSize = Number(e.target.value) || 20;
    localStorage.setItem('wmt_sub_size', String(state.subSize));
    applySubSettings();
  });
  $('sub-bg').addEventListener('change', (e) => {
    state.subBg = e.target.value;
    localStorage.setItem('wmt_sub_bg', state.subBg);
    applySubSettings();
  });
  $('sub-opacity').addEventListener('input', (e) => {
    state.subOpacity = Math.max(0, Math.min(1, Number(e.target.value) / 100));
    localStorage.setItem('wmt_sub_opacity', String(state.subOpacity));
    applySubSettings();
  });
  $('sub-color').addEventListener('change', (e) => {
    state.subColor = e.target.value;
    localStorage.setItem('wmt_sub_color', state.subColor);
    applySubSettings();
  });
  $('sub-bold').addEventListener('change', (e) => {
    state.subBold = !!e.target.checked;
    localStorage.setItem('wmt_sub_bold', state.subBold ? '1' : '0');
    applySubSettings();
  });
  if ($('tap-play')) $('tap-play').addEventListener('click', (e) => {
    e.stopPropagation();
    if (!state.loaded) return;
    if (IS_IOS) { try { video.load(); } catch (_) {} }
    const p = video.play();
    if (p && p.then) p.then(() => {
      hideTapPlay();
      state.lastLocalAction = Date.now();
      broadcastSync(currentPosMs(), true, false);
      updateControls();
    }).catch((err) => {
      if (IS_IOS && (!err || err.name !== 'NotAllowedError') && tryNextIosSource()) return;
    });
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
  function togglePip() {
    if (!state.loaded) { minimizeRoom(); return; }
    if (document.pictureInPictureElement) { document.exitPictureInPicture().catch(() => {}); return; }
    if (!video.requestPictureInPicture) { minimizeRoom(); return; }
    video.requestPictureInPicture().catch(() => minimizeRoom());
  }
  if ($('btn-pip')) $('btn-pip').addEventListener('click', togglePip);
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
  document.addEventListener('visibilitychange', () => {
    if (document.hidden && state.loaded && wantsPlaying() && video.requestPictureInPicture && !document.pictureInPictureElement) {
      video.requestPictureInPicture().catch(() => {});
    }
  });
  $('btn-fullscreen').addEventListener('click', () => {
    if (state.focusMode) { exitFocusMode(true); return; }
    state.focusMode = true;
    state.controlsVisible = false;
    applyUiVisibility();
    if (IS_IOS) {
      // iOS Safari has no reliable fullscreen for page elements and rotates badly;
      // fill the viewport with CSS instead and keep the native video visible.
      document.documentElement.classList.add('web-pseudo-fullscreen');
      lockLandscape();
      updateControls();
      return;
    }
    const el = document.getElementById('screen-room');
    if (!document.fullscreenElement) {
      const fs = el.requestFullscreen ? el.requestFullscreen() : Promise.reject();
      Promise.resolve(fs).then(lockLandscape).catch(lockLandscape);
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
    if (state.screen !== 'room' || e.target.matches('input, textarea, select')) return;
    if (e.code === 'Space') { e.preventDefault(); togglePlay(); }
    else if (e.code === 'ArrowRight') { e.preventDefault(); skipBy(5000); }
    else if (e.code === 'ArrowLeft') { e.preventDefault(); skipBy(-5000); }
  });
  window.addEventListener('beforeunload', () => { try { if (state.conn) state.conn.close(); } catch (_) {} });

  // Horizontal swipe between tabs without blocking vertical scrolling.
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

  // Main tabs (Watch / AI / Support)
  function switchMainTab(tab) {
    state.homeTab = tab;
    for (const t of ['watch', 'support']) {
      const el = $('tab-' + t);
      if (el) el.classList.toggle('hidden', t !== tab);
      const b = $('main-tab-' + t);
      if (b) b.classList.toggle('active', t === tab);
    }
  }
  $('main-tab-watch').addEventListener('click', () => switchMainTab('watch'));
  if ($('main-tab-ai')) $('main-tab-ai').addEventListener('click', () => switchMainTab('ai'));
  $('main-tab-support').addEventListener('click', () => switchMainTab('support'));
  bindTabSwipe(document.querySelector('.main-tabs'), (dir) => {
    const order = ['watch', 'support'];
    const idx = Math.max(0, order.indexOf(state.homeTab));
    switchMainTab(order[(idx + (dir > 0 ? 1 : -1) + order.length) % order.length]);
  });
  bindTabSwipe(document.querySelector('.panel .tabs'), (dir) => {
    if (!state.drawerOpen) return;
    if (state.drawerTab === 'chat') openDrawer('people'); else openDrawer('chat');
  });
  $('btn-tg-support').addEventListener('click', () => window.open('https://t.me/faamo_bot', '_blank', 'noopener'));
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


  // AI film picker (offline recommender + local DeepSeek-like chat)
  const aiMy = new Set(JSON.parse(localStorage.getItem('wmt_ai_my') || '[]'));
  const aiPartner = new Set(JSON.parse(localStorage.getItem('wmt_ai_partner') || '[]'));
  function renderAiChips() {
    const AI = window.WMTWebAI;
    if (!AI || !$('ai-my-genres') || !$('ai-partner-genres')) return;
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
      img.src = 'assets/posters/' + m.id + '.jpg';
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
  if ($('ai-recommend')) $('ai-recommend').addEventListener('click', runAiRecommend);
  // Update checker (GitHub releases)
  const APP_VERSION = '1.0.0';
  let updateInfo = null;
  function isNewerVer(remote, current) {
    const r = String(remote || '0.0.0').split('.').map(x => parseInt(x, 10) || 0);
    const c = String(current || '0.0.0').split('.').map(x => parseInt(x, 10) || 0);
    for (let i = 0; i < Math.max(r.length, c.length); i++) {
      const rv = r[i] || 0, cv = c[i] || 0;
      if (rv !== cv) return rv > cv;
    }
    return false;
  }
  function applyManifestUpdate(a, w) {
    const aVer = (a && a.version) || '0.0.0';
    const wVer = (w && w.version) || '0.0.0';
    if (!(isNewerVer(aVer, APP_VERSION) || isNewerVer(wVer, APP_VERSION))) return;
    const apk = (a && a.url) || null;
    const win = (w && (w.installerUrl || w.portableUrl)) || null;
    updateInfo = {
      androidVersion: aVer, androidTag: (a && a.tag) || ('v' + aVer), apkUrl: apk,
      windowsVersion: wVer, windowsTag: (w && w.tag) || '', windowsUrl: win,
      webUrl: 'https://famo2004.github.io/wmt/',
      publishedAt: (a && a.publishedAt) || (w && w.publishedAt) || ''
    };
    const key = updateInfo.androidTag + '|' + updateInfo.windowsTag;
    if (localStorage.getItem('wmt_update_dismissed') === key) return;
    $('update-banner').classList.remove('hidden');
    $('update-text').textContent = 'نسخه‌ی ' + (aVer !== '0.0.0' ? aVer : wVer) + ' آماده‌ی دانلود است.' + (updateInfo.publishedAt ? ' · 📅 ' + updateInfo.publishedAt : '');
    if (!apk) $('update-apk').classList.add('hidden');
    if (!win) $('update-win').classList.add('hidden');
    if (localStorage.getItem('wmt_update_notified') !== key) {
      localStorage.setItem('wmt_update_notified', key);
      try {
        if ('Notification' in window && Notification.permission === 'granted') {
          new Notification('نسخه‌ی جدید WMT در دسترس است', { body: 'نسخه‌ی ' + (aVer !== '0.0.0' ? aVer : wVer) + ' آماده‌ی دانلود است.' });
        }
      } catch (_) {}
    }
  }
  function checkWebUpdate() {
    fetch('https://cdn.jsdelivr.net/gh/famo2004/wmt@main/version.json', { cache: 'no-store' })
      .then(r => r.ok ? r.json() : null)
      .then(j => {
        if (j && j.android && j.android.version) { applyManifestUpdate(j.android, j.windows || {}); return; }
        return fetch('https://raw.githubusercontent.com/famo2004/wmt/main/version.json', { cache: 'no-store' })
          .then(r => r.ok ? r.json() : null)
          .then(j2 => { if (j2 && j2.android && j2.android.version) applyManifestUpdate(j2.android, j2.windows || {}); else return fetchGithubReleases(); });
      }).catch(() => { fetchGithubReleases(); });
  }
  function fetchGithubReleases() {
    return fetch('https://api.github.com/repos/famo2004/wmt/releases?per_page=30', { headers: { 'Accept': 'application/vnd.github+json' } })
      .then(r => r.ok ? r.json() : null)
      .then(releases => {
        if (!Array.isArray(releases)) return;
        let aVer = '0.0.0', aTag = '', apk = null, wVer = '0.0.0', wTag = '', win = null, publishedAt = '';
        for (const rel of releases) {
          if (!rel || rel.draft) continue;
          const tag = rel.tag || '';
          const assets = Array.isArray(rel.assets) ? rel.assets : [];
          let fApk = null, uApk = null, fExe = null;
          for (const a of assets) {
            const n = String(a.name || '').toLowerCase();
            if (n.endsWith('.apk')) { if (!fApk) fApk = a.browser_download_url; if (n.includes('universal')) uApk = a.browser_download_url; }
            if (n.endsWith('.exe')) { if (!fExe) fExe = a.browser_download_url; if (n.includes('setup') || n.includes('installer')) fExe = a.browser_download_url; }
          }
          const pub = String(rel.published_at || '').slice(0, 10);
          let m = /^v(\d+\.\d+\.\d+)$/.exec(tag);
          if (m && (uApk || fApk) && isNewerVer(m[1], aVer)) { aVer = m[1]; aTag = tag; apk = uApk || fApk; publishedAt = pub || publishedAt; }
          m = /^win-v(\d+\.\d+\.\d+)$/.exec(tag);
          if (m && fExe && isNewerVer(m[1], wVer)) { wVer = m[1]; wTag = tag; win = fExe; publishedAt = publishedAt || pub; }
        }
        if (!(isNewerVer(aVer, APP_VERSION) || isNewerVer(wVer, APP_VERSION))) return;
        updateInfo = { androidVersion: aVer, androidTag: aTag, apkUrl: apk, windowsVersion: wVer, windowsTag: wTag, windowsUrl: win, webUrl: 'https://famo2004.github.io/wmt/', publishedAt };
        const key = aTag + '|' + wTag;
        if (localStorage.getItem('wmt_update_dismissed') === key) return;
        $('update-banner').classList.remove('hidden');
        $('update-text').textContent = 'نسخه‌ی ' + (aVer !== '0.0.0' ? aVer : wVer) + ' آماده‌ی دانلود است.' + (publishedAt ? ' · 📅 ' + publishedAt : '');
        if (!apk) $('update-apk').classList.add('hidden');
        if (!win) $('update-win').classList.add('hidden');
        if (localStorage.getItem('wmt_update_notified') !== key) {
          localStorage.setItem('wmt_update_notified', key);
          try {
            if ('Notification' in window && Notification.permission === 'granted') {
              new Notification('نسخه‌ی جدید WMT در دسترس است', { body: 'نسخه‌ی ' + (aVer !== '0.0.0' ? aVer : wVer) + ' آماده‌ی دانلود است.' });
            }
          } catch (_) {}
        }
      }).catch(() => {});
  }
  $('update-apk').addEventListener('click', () => { if (updateInfo && updateInfo.apkUrl) window.open(updateInfo.apkUrl, '_blank', 'noopener'); });
  $('update-win').addEventListener('click', () => { if (updateInfo && updateInfo.windowsUrl) window.open(updateInfo.windowsUrl, '_blank', 'noopener'); });
  $('update-web').addEventListener('click', async () => {
    try {
      if ('serviceWorker' in navigator) {
        const regs = await navigator.serviceWorker.getRegistrations();
        await Promise.all(regs.map(r => r.update()));
      }
    } catch (_) {}
    location.reload();
  });
  $('update-dismiss').addEventListener('click', () => {
    $('update-banner').classList.add('hidden');
    if (updateInfo) localStorage.setItem('wmt_update_dismissed', (updateInfo.androidTag || '') + '|' + (updateInfo.windowsTag || ''));
  });
  checkWebUpdate();
  setInterval(checkWebUpdate, 30 * 60 * 1000);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) checkWebUpdate(); });

  try {
    const roomParam = new URLSearchParams(location.search).get('room') || '';
    const cleanRoom = R.normalizeCode(roomParam);
    if (cleanRoom.length === 8) {
      $('join-code').value = R.prettyCode(cleanRoom);
      showModal('dialog-join', true);
    }
  } catch (_) {}

  applySubSettings();
  renderRecent();
  updateControls();
  updateUnread();
  renderSupportless();
  function renderSupportless() {}
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('sw.js').then((reg) => { reg.update().catch(() => {}); }).catch(() => {});
    });
    let reloadedForSw = false;
    navigator.serviceWorker.addEventListener('controllerchange', () => {
      if (!reloadedForSw) { reloadedForSw = true; location.reload(); }
    });
  }
  initThemes();
})();
