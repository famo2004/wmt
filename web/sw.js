const CACHE = 'wmt-web-v40';
const ASSETS = [
  './', './index.html', './style.css', './app.js', './core.js', './room.js', './subtitles.js', './embedded-subs.js', './i18n.js',
  './manifest.webmanifest', './assets/icon-192.png', './assets/icon-512.png', './assets/logo-mark.png', './assets/fonts/vazirmatn_regular.ttf', './assets/fonts/vazirmatn_bold.ttf', './assets/fonts/yellowtail_regular.ttf'
];
self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(ASSETS)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', (e) => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  // Network-first so new versions load immediately; fall back to cache offline.
  e.respondWith(
    fetch(req).then((res) => {
      const copy = res.clone();
      caches.open(CACHE).then((c) => c.put(req, copy)).catch(() => {});
      return res;
    }).catch(() => caches.match(req).then((cached) => cached || caches.match('./index.html')))
  );
});
