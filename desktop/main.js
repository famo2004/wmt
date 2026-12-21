const { app, BrowserWindow, ipcMain, dialog, shell, Notification, clipboard, desktopCapturer, nativeImage } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');
const http = require('http');
const https = require('https');
const crypto = require('crypto');
const { RoomConnection, normalizeCode } = require('./room');

let win = null;
let conn = null;
let miniMode = false;
let normalBounds = null;
let roomActive = false;
let roomPlaying = false;
let blurTimer = null;
let server = null;
let serverPort = 0;
let servePath = null;
let libDir = '';
let libMeta = '';

function createWindow() {
  win = new BrowserWindow({
    width: 1280,
    height: 800,
    minWidth: 980,
    minHeight: 620,
    backgroundColor: '#070B18',
    title: 'WMT',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  win.setMenuBarVisibility(false);
  try {
    win.webContents.session.setPermissionRequestHandler((_wc, permission, callback) => {
      callback(permission === 'media' || permission === 'notifications' || permission === 'audioCapture');
    });
    win.webContents.session.setDisplayMediaRequestHandler((_request, callback) => {
      desktopCapturer.getSources({ types: ['screen', 'window'] }).then((sources) => {
        if (sources && sources.length) callback({ video: sources[0] });
        else callback({});
      }).catch(() => callback({}));
    });
  } catch (_) {}
  win.on('minimize', (e) => {
    if (roomActive && !miniMode) {
      try { e.preventDefault(); } catch (_) {}
      enterMiniMode();
    }
  });
  win.on('blur', () => {
    if (!roomActive || !roomPlaying || miniMode) return;
    clearTimeout(blurTimer);
    blurTimer = setTimeout(() => {
      try {
        if (win && !win.isDestroyed() && !win.isFocused() && roomActive && roomPlaying && !miniMode) enterMiniMode();
      } catch (_) {}
    }, 700);
  });
  win.on('focus', () => { clearTimeout(blurTimer); });
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
}

function enterMiniMode() {
  if (!win || win.isDestroyed() || miniMode) return;
  try {
    normalBounds = win.getBounds();
    miniMode = true;
    win.setMinimumSize(320, 180);
    win.setResizable(false);
    win.setAlwaysOnTop(true, 'floating');
    const b = normalBounds || { x: 100, y: 100, width: 380, height: 240 };
    const width = 380, height = 240;
    win.setBounds({ x: b.x, y: b.y, width, height });
    sendToRenderer('mini:changed', true);
  } catch (_) {}
}

function exitMiniMode() {
  if (!win || win.isDestroyed() || !miniMode) return;
  try {
    miniMode = false;
    win.setAlwaysOnTop(false);
    win.setResizable(true);
    win.setMinimumSize(980, 620);
    if (normalBounds) win.setBounds(normalBounds);
    win.show();
    win.focus();
    sendToRenderer('mini:changed', false);
  } catch (_) {}
}

function sendToRenderer(channel, data) {
  if (win && !win.isDestroyed()) win.webContents.send(channel, data);
}

function initLibrary() {
  libDir = path.join(app.getPath('userData'), 'films');
  fs.mkdirSync(libDir, { recursive: true });
  libMeta = path.join(app.getPath('userData'), 'films.json');
}

function libList() {
  try {
    const arr = JSON.parse(fs.readFileSync(libMeta, 'utf8'));
    return arr.filter(f => fs.existsSync(f.path));
  } catch (_) {
    return [];
  }
}

function libSave(arr) {
  try { fs.writeFileSync(libMeta, JSON.stringify(arr)); } catch (_) {}
}

function lanIp() {
  const ifs = os.networkInterfaces();
  for (const name of Object.keys(ifs)) {
    for (const a of ifs[name] || []) {
      if (a.family === 'IPv4' && !a.internal && a.address.startsWith('192.168.')) return a.address;
    }
  }
  for (const name of Object.keys(ifs)) {
    for (const a of ifs[name] || []) {
      if (a.family === 'IPv4' && !a.internal) return a.address;
    }
  }
  return null;
}

function startVideoServer() {
  if (server && serverPort) return Promise.resolve(serverPort);
  return new Promise((resolve) => {
    const tryPort = (p) => {
      const s = http.createServer((req, res) => {
        if (!req.url.startsWith('/video') || !servePath || !fs.existsSync(servePath)) {
          res.writeHead(404);
          res.end('not found');
          return;
        }
        const total = fs.statSync(servePath).size;
        const range = req.headers.range;
        let start = 0;
        let end = total - 1;
        let partial = false;
        if (range && range.startsWith('bytes=')) {
          const parts = range.replace('bytes=', '').split('-');
          if (parts[0] === '') {
            start = Math.max(0, total - (parseInt(parts[1] || '0', 10) || 0));
          } else {
            start = parseInt(parts[0], 10) || 0;
            if (parts[1]) end = parseInt(parts[1], 10) || total - 1;
          }
          end = Math.min(end, total - 1);
          start = Math.max(0, start);
          partial = true;
          if (start > end) {
            res.writeHead(416, { 'Content-Range': 'bytes */' + total });
            res.end();
            return;
          }
        }
        const ext = (path.extname(servePath) || '').toLowerCase();
        const mime = ext === '.mp3' ? 'audio/mpeg' : ext === '.m4a' ? 'audio/mp4' : ext === '.wav' ? 'audio/wav' : ext === '.ogg' ? 'audio/ogg' : ext === '.flac' ? 'audio/flac' : ext === '.aac' ? 'audio/aac' : ext === '.webm' ? 'video/webm' : 'video/mp4';
        const headers = {
          'Content-Type': mime,
          'Accept-Ranges': 'bytes',
          'Content-Length': end - start + 1,
          'Access-Control-Allow-Origin': '*'
        };
        if (partial) headers['Content-Range'] = `bytes ${start}-${end}/${total}`;
        res.writeHead(partial ? 206 : 200, headers);
        if (req.method === 'HEAD') { res.end(); return; }
        fs.createReadStream(servePath, { start, end }).pipe(res);
      });
      s.on('error', () => {
        if (p < 8790) tryPort(p + 1);
        else resolve(0);
      });
      s.listen(p, '0.0.0.0', () => {
        server = s;
        serverPort = p;
        resolve(p);
      });
    };
    tryPort(8766);
  });
}

function uploadToHost(filePath, service) {
  return new Promise((resolve) => {
    let stat;
    try { stat = fs.statSync(filePath); } catch (e) { resolve({ ok: false, error: 'file not found' }); return; }
    const boundary = '----WMT' + crypto.randomBytes(8).toString('hex');
    const safeName = path.basename(filePath).replace(/"/g, '');
    const header = Buffer.from(
      `--${boundary}\r\nContent-Disposition: form-data; name="files[]"; filename="${safeName}"\r\n` +
      `Content-Type: application/octet-stream\r\n\r\n`, 'utf8');
    const footer = Buffer.from(`\r\n--${boundary}--\r\n`, 'utf8');
    const total = header.length + stat.size + footer.length;
    const url = 'https://pomf2.lain.la/upload.php';
    const req = https.request(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'multipart/form-data; boundary=' + boundary,
        'Content-Length': total,
        'User-Agent': 'WMT-desktop/1.1'
      }
    }, (res) => {
      const chunks = [];
      res.on('data', (c) => chunks.push(c));
      res.on('end', () => {
        const text = Buffer.concat(chunks).toString('utf8').trim();
        if (res.statusCode < 200 || res.statusCode >= 300) {
          resolve({ ok: false, error: 'HTTP ' + res.statusCode });
          return;
        }
        try {
          const j = JSON.parse(text);
          const raw = (j && j.files && j.files[0] && j.files[0].url) || '';
          if (!raw) { resolve({ ok: false, error: 'no url' }); return; }
          resolve({ ok: true, url: raw, service: 'pomf2.lain.la' });
        } catch (e) { resolve({ ok: false, error: 'bad response' }); }
      });
    });
    req.on('error', (e) => resolve({ ok: false, error: String(e.message || e) }));
    req.write(header);
    let sent = header.length;
    const rs = fs.createReadStream(filePath);
    rs.on('data', (chunk) => {
      sent += chunk.length;
      sendToRenderer('upload:progress', Math.min(100, Math.round(sent / total * 100)));
      if (!req.write(chunk)) rs.pause();
    });
    req.on('drain', () => rs.resume());
    rs.on('end', () => { req.end(footer); });
    rs.on('error', (e) => { try { req.destroy(); } catch (_) {} resolve({ ok: false, error: String(e.message || e) }); });
  });
}


function readFileHead(filePath, cap) {
  let fd;
  try {
    fd = fs.openSync(filePath, 'r');
    const buf = Buffer.alloc(cap);
    const n = fs.readSync(fd, buf, 0, cap, 0);
    return buf.subarray(0, n);
  } catch (_) {
    return Buffer.alloc(0);
  } finally {
    if (fd !== undefined) { try { fs.closeSync(fd); } catch (_) {} }
  }
}

function parseId3ApicBuffer(u8) {
  if (!u8 || u8.length < 10 || u8[0] !== 0x49 || u8[1] !== 0x44 || u8[2] !== 0x33) return null;
  const ver = u8[3];
  const tagSize = ((u8[6] & 0x7F) << 21) | ((u8[7] & 0x7F) << 14) | ((u8[8] & 0x7F) << 7) | (u8[9] & 0x7F);
  const limit = Math.min(u8.length, 10 + tagSize);
  let pos = 10;
  while (pos + 10 <= limit) {
    const id = u8.toString('latin1', pos, pos + 4);
    if (!/^[A-Z0-9]{4}$/.test(id)) break;
    const size = ver === 4
      ? (((u8[pos + 4] & 0x7F) << 21) | ((u8[pos + 5] & 0x7F) << 14) | ((u8[pos + 6] & 0x7F) << 7) | (u8[pos + 7] & 0x7F))
      : (((u8[pos + 4] << 24) >>> 0) + (u8[pos + 5] << 16) + (u8[pos + 6] << 8) + u8[pos + 7]);
    if (size <= 0 || pos + 10 + size > u8.length) break;
    const fe = pos + 10 + size;
    if (id === 'APIC') {
      const fsPos = pos + 10;
      const enc = u8[fsPos];
      let p = fsPos + 1;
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
    pos = fe;
  }
  return null;
}

function parseMp4CovrBuffer(u8) {
  for (let i = 0; i + 16 < u8.length; i++) {
    if (u8[i] === 0x63 && u8[i + 1] === 0x6F && u8[i + 2] === 0x76 && u8[i + 3] === 0x72) {
      const covrSize = i >= 4 ? (((u8[i - 4] << 24) >>> 0) + (u8[i - 3] << 16) + (u8[i - 2] << 8) + u8[i - 1]) : 0;
      const end = Math.min(u8.length, covrSize > 16 ? (i - 4 + covrSize) : (i + 512 * 1024));
      let p = i + 4;
      while (p + 16 <= end) {
        const dSize = ((u8[p] << 24) >>> 0) + (u8[p + 1] << 16) + (u8[p + 2] << 8) + u8[p + 3];
        const dt = u8.toString('latin1', p + 4, p + 8);
        if (dSize < 16 || p + dSize > end) break;
        if (dt === 'data') return { bytes: u8.subarray(p + 16, p + dSize) };
        p += dSize;
      }
    }
  }
  return null;
}

function extractCoverB64(filePath) {
  try {
    const head = readFileHead(filePath, 4 * 1024 * 1024);
    const pic = parseId3ApicBuffer(head) || parseMp4CovrBuffer(head);
    if (!pic || !pic.bytes || pic.bytes.length < 32) return '';
    let img = nativeImage.createFromBuffer(Buffer.from(pic.bytes));
    if (!img || img.isEmpty()) return '';
    const sz = img.getSize();
    const side = Math.min(sz.width || 0, sz.height || 0);
    if (side <= 0) return '';
    img = img.crop({ x: Math.floor((sz.width - side) / 2), y: Math.floor((sz.height - side) / 2), width: side, height: side });
    for (const dim of [180, 144, 112]) {
      const scaled = img.resize({ width: dim, height: dim, quality: 'good' });
      for (const q of [72, 56, 42]) {
        const b64 = scaled.toJPEG(q).toString('base64');
        if (b64.length <= 15500) return b64;
      }
    }
  } catch (_) {}
  return '';
}

function parseMusicTrackName(fileName) {
  const base = String(fileName || 'music').replace(/\.[^.]+$/, '').replace(/_/g, ' ').trim();
  const m = base.match(/^(.+?)\s*[-–—]\s*(.+)$/);
  if (m) return { artist: m[1].trim(), title: m[2].trim() };
  return { artist: '', title: base || 'music' };
}

ipcMain.handle('upload:file', async (_e, service) => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فیلم برای آپلود',
    properties: ['openFile'],
    filters: [{ name: 'فیلم و موزیک', extensions: ['mp4', 'm4v', 'webm', 'mov', 'mkv', 'mp3', 'm4a', 'wav', 'ogg', 'flac', 'aac'] }]
  });
  if (res.canceled || !res.filePaths.length) return { canceled: true };
  const result = await uploadToHost(res.filePaths[0], service);
  return Object.assign({ canceled: false }, result);
});

ipcMain.handle('music:upload', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب موزیک برای آپلود',
    properties: ['openFile', 'multiSelections'],
    filters: [{ name: 'فایل صوتی', extensions: ['mp3', 'm4a', 'wav', 'ogg', 'oga', 'flac', 'aac', 'opus'] }]
  });
  if (res.canceled || !res.filePaths.length) return { canceled: true, files: [] };
  const files = [];
  for (const filePath of res.filePaths) {
    const base = path.basename(filePath);
    const meta = parseMusicTrackName(base);
    const coverB64 = extractCoverB64(filePath);
    const up = await uploadToHost(filePath, 'pomf2.lain.la');
    if (up && up.ok) files.push({ ok: true, url: up.url, service: up.service, name: base, title: meta.title, artist: meta.artist, coverB64 });
    else files.push({ ok: false, name: base, error: (up && up.error) || 'upload failed' });
  }
  return { canceled: false, files };
});

ipcMain.handle('music:replace', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب موزیک جایگزین',
    properties: ['openFile'],
    filters: [{ name: 'فایل صوتی', extensions: ['mp3', 'm4a', 'wav', 'ogg', 'oga', 'flac', 'aac', 'opus'] }]
  });
  if (res.canceled || !res.filePaths.length) return { canceled: true };
  const filePath = res.filePaths[0];
  const base = path.basename(filePath);
  const meta = parseMusicTrackName(base);
  const coverB64 = extractCoverB64(filePath);
  const up = await uploadToHost(filePath, 'pomf2.lain.la');
  if (up && up.ok) {
    return { canceled: false, file: { ok: true, url: up.url, service: up.service, name: base, title: meta.title, artist: meta.artist, coverB64 } };
  }
  return { canceled: false, file: { ok: false, name: base, error: (up && up.error) || 'upload failed' } };
});

const WMT_ANDROID_VERSION = '1.0.0';

function isNewerVersion(remote, current) {
  const r = String(remote || '0.0.0').split('.').map(x => parseInt(x, 10) || 0);
  const c = String(current || '0.0.0').split('.').map(x => parseInt(x, 10) || 0);
  for (let i = 0; i < Math.max(r.length, c.length); i++) {
    const rv = r[i] || 0, cv = c[i] || 0;
    if (rv !== cv) return rv > cv;
  }
  return false;
}

function httpsGetJson(url) {
  return new Promise((resolve, reject) => {
    const req = https.get(url, {
      headers: { 'Accept': 'application/vnd.github+json', 'User-Agent': 'WMT-Desktop' }
    }, (res) => {
      if (res.statusCode < 200 || res.statusCode >= 300) { res.resume(); reject(new Error('HTTP ' + res.statusCode)); return; }
      const chunks = [];
      res.on('data', (c) => chunks.push(c));
      res.on('end', () => {
        try { resolve(JSON.parse(Buffer.concat(chunks).toString('utf8'))); }
        catch (e) { reject(e); }
      });
    });
    req.on('error', reject);
    req.setTimeout(15000, () => req.destroy(new Error('timeout')));
  });
}

ipcMain.handle('app:checkUpdate', async () => {
  try {
    // Fast, CDN-friendly manifest first (works where GitHub API is blocked/limited).
    for (const vurl of ['https://cdn.jsdelivr.net/gh/famo2004/wmt@main/version.json', 'https://raw.githubusercontent.com/famo2004/wmt/main/version.json']) {
      try {
        const j = await httpsGetJson(vurl);
        if (j && j.android && j.android.version) {
          const a = j.android, w = j.windows || {};
          const curWin = app.getVersion();
          const updateAvailable = isNewerVersion(a.version, WMT_ANDROID_VERSION) || isNewerVersion(w.version || '0.0.0', curWin);
          return {
            updateAvailable,
            androidVersion: a.version, androidTag: a.tag || ('v' + a.version), apkUrl: a.url || null,
            windowsVersion: w.version || '0.0.0', windowsTag: w.tag || '', windowsUrl: w.installerUrl || w.portableUrl || null,
            windowsPortableUrl: w.portableUrl || null, publishedAt: a.publishedAt || w.publishedAt || '',
            webUrl: j.webUrl || 'https://famo2004.github.io/wmt/'
          };
        }
      } catch (_) {}
    }
    const releases = await httpsGetJson('https://api.github.com/repos/famo2004/wmt/releases?per_page=30');
    let androidVer = '0.0.0', androidTag = '', apkUrl = null;
    let winVer = '0.0.0', winTag = '', winUrl = null, publishedAt = '';
    for (const rel of (Array.isArray(releases) ? releases : [])) {
      if (!rel || rel.draft) continue;
      const tag = rel.tag || '';
      const pub = String(rel.published_at || '').slice(0, 10);
      const assets = Array.isArray(rel.assets) ? rel.assets : [];
      let firstApk = null, universalApk = null, firstExe = null;
      for (const a of assets) {
        const name = String(a.name || '').toLowerCase();
        const url = a.browser_download_url || '';
        if (name.endsWith('.apk')) { if (!firstApk) firstApk = url; if (name.includes('universal')) universalApk = url; }
        if (name.endsWith('.exe') && !firstExe) firstExe = url;
      }
      const am = /^v(\d+\.\d+\.\d+)$/.exec(tag);
      if (am && (universalApk || firstApk) && isNewerVersion(am[1], androidVer)) {
        androidVer = am[1]; androidTag = tag; apkUrl = universalApk || firstApk; if (pub) publishedAt = pub;
      }
      const wm = /^win-v(\d+\.\d+\.\d+)$/.exec(tag);
      if (wm && firstExe && isNewerVersion(wm[1], winVer)) {
        winVer = wm[1]; winTag = tag; winUrl = firstExe; if (pub && !publishedAt) publishedAt = pub;
      }
    }
    const curWin = app.getVersion();
    const updateAvailable = isNewerVersion(androidVer, WMT_ANDROID_VERSION) || isNewerVersion(winVer, curWin);
    return {
      updateAvailable, androidVersion: androidVer, androidTag, apkUrl,
      windowsVersion: winVer, windowsTag: winTag, windowsUrl: winUrl, publishedAt,
      webUrl: 'https://famo2004.github.io/wmt/'
    };
  } catch (e) {
    return { updateAvailable: false, error: String(e.message || e) };
  }
});

ipcMain.handle('app:downloadUpdate', async (_e, url) => {
  try {
    if (!url) return false;
    win.webContents.downloadURL(String(url));
    return true;
  } catch (_) { return false; }
});

app.whenReady().then(() => {
  try { app.setAppUserModelId('com.famo2004.wmt.desktop'); } catch (_) {}
  initLibrary();
  createWindow();
  try {
    win.webContents.session.on('will-download', (_ev, item) => {
      try {
        const dir = app.getPath('downloads');
        item.setSavePath(path.join(dir, item.getFilename()));
        item.once('done', (_e, state) => {
          if (state === 'completed') {
            try { if (Notification.isSupported()) new Notification({ title: 'WMT', body: 'Download complete: ' + item.getFilename() }).show(); } catch (_) {}
            sendToRenderer('update:downloaded', item.getFilename());
          }
        });
      } catch (_) {}
    });
  } catch (_) {}
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (conn) conn.close();
  if (server) { try { server.close(); } catch (_) {} }
  app.quit();
});

ipcMain.handle('room:connect', (_e, { code, clientId }) => {
  if (conn) { conn.close(); conn = null; }
  roomActive = true;
  roomPlaying = false;
  if (miniMode) exitMiniMode();
  conn = new RoomConnection(normalizeCode(code), clientId,
    (msg) => sendToRenderer('room:message', msg),
    (st) => sendToRenderer('room:status', st)
  );
  return true;
});

ipcMain.on('room:send', (_e, payload) => {
  if (!conn) return;
  if (payload && payload.__wmtRetainMusic) conn.sendMusicState(payload.obj);
  else if (payload && payload.__wmtRetain) conn.send(payload.obj, true);
  else conn.send(payload);
});

ipcMain.on('room:playing', (_e, playing) => { roomPlaying = !!playing; });

ipcMain.on('mini:toggle', () => { if (miniMode) exitMiniMode(); else if (roomActive) enterMiniMode(); });

ipcMain.on('room:disconnect', () => {
  roomActive = false;
  roomPlaying = false;
  clearTimeout(blurTimer);
  if (miniMode) exitMiniMode();
  if (conn) { conn.close(); conn = null; }
});

ipcMain.handle('library:list', () => libList());

ipcMain.handle('library:add', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فیلم',
    properties: ['openFile'],
    filters: [{ name: 'فیلم و موزیک', extensions: ['mp4', 'm4v', 'webm', 'mov', 'mkv', 'mp3', 'm4a', 'wav', 'ogg', 'flac', 'aac'] }]
  });
  if (res.canceled || !res.filePaths.length) return { canceled: true, list: libList() };
  const src = res.filePaths[0];
  try {
    const name = path.basename(src);
    const ext = (path.extname(src).replace('.', '') || 'mp4').toLowerCase().slice(0, 5);
    const id = crypto.randomUUID().replace(/-/g, '').slice(0, 12);
    const dest = path.join(libDir, id + '.' + ext);
    await fs.promises.copyFile(src, dest);
    const film = { id, name, path: dest, size: fs.statSync(dest).size, addedAt: Date.now() };
    libSave(libList().concat([film]));
    return { canceled: false, film, list: libList() };
  } catch (e) {
    return { canceled: false, error: e.message || 'copy failed', list: libList() };
  }
});

ipcMain.handle('library:remove', (_e, id) => {
  const list = libList();
  const film = list.find(f => f.id === id);
  if (film) { try { fs.unlinkSync(film.path); } catch (_) {} }
  libSave(list.filter(f => f.id !== id));
  return libList();
});

ipcMain.handle('library:serve', async (_e, id) => {
  const list = libList();
  const film = list.find(f => f.id === id);
  if (!film) return { error: 'not found' };
  servePath = film.path;
  const port = await startVideoServer();
  if (!port) return { error: 'no port' };
  const ip = lanIp();
  return {
    url: `http://127.0.0.1:${port}/video`,
    lanUrl: ip ? `http://${ip}:${port}/video` : null,
    title: film.name
  };
});

ipcMain.handle('dialog:subtitle', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فایل زیرنویس',
    properties: ['openFile'],
    filters: [{ name: 'زیرنویس', extensions: ['srt', 'vtt'] }]
  });
  if (res.canceled || !res.filePaths.length) return null;
  const p = res.filePaths[0];
  try {
    const text = await fs.promises.readFile(p, 'utf8');
    return { name: path.basename(p), text };
  } catch (e) {
    return null;
  }
});

ipcMain.handle('dialog:video', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'انتخاب فیلم',
    properties: ['openFile'],
    filters: [{ name: 'فیلم و موزیک', extensions: ['mp4', 'm4v', 'webm', 'mov', 'mkv', 'mp3', 'm4a', 'wav', 'ogg', 'flac', 'aac'] }]
  });
  if (res.canceled || !res.filePaths.length) return null;
  return res.filePaths[0];
});

ipcMain.on('app:notify', (_e, { title, body }) => {
  try {
    if (Notification.isSupported()) new Notification({ title, body }).show();
  } catch (_) {}
});

ipcMain.handle('app:openTelegram', async (_e, text) => {
  try {
    const url = 'https://t.me/faamo_bot' + (text ? '?text=' + encodeURIComponent(text) : '');
    await shell.openExternal(url);
    return true;
  } catch (_) {
    return false;
  }
});

ipcMain.handle('app:openExternal', async (_e, url) => {
  try { await shell.openExternal(url); return true; } catch (_) { return false; }
});

ipcMain.handle('app:copy', (_e, text) => {
  try { clipboard.writeText(String(text || '')); return true; } catch (_) { return false; }
});

ipcMain.handle('app:info', () => ({ version: app.getVersion(), platform: process.platform }));
