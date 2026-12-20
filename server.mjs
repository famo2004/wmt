import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import os from 'node:os';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const WEB_DIR = path.resolve(__dirname, 'web');
const UPLOAD_DIR = path.join(os.tmpdir(), 'wmt-uploads');
const MAX_UPLOAD_BYTES = 100 * 1024 * 1024; // 100 MB
const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

try { fs.mkdirSync(UPLOAD_DIR, { recursive: true }); } catch {}

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.webp': 'image/webp',
  '.ttf': 'font/ttf',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.txt': 'text/plain; charset=utf-8',
  '.vtt': 'text/vtt; charset=utf-8',
  '.mp3': 'audio/mpeg',
  '.m4a': 'audio/mp4',
  '.wav': 'audio/wav',
  '.ogg': 'audio/ogg',
  '.opus': 'audio/opus',
  '.flac': 'audio/flac',
  '.aac': 'audio/aac',
  '.mp4': 'video/mp4',
  '.webm': 'video/webm',
  '.mkv': 'video/x-matroska',
};

const ALLOWED_MEDIA_EXTS = new Set(['.mp3', '.m4a', '.wav', '.ogg', '.opus', '.flac', '.aac', '.oga', '.mp4', '.webm', '.m4v', '.mov', '.mkv']);

function setCors(res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, HEAD, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Range, X-Filename');
  res.setHeader('Access-Control-Expose-Headers', 'Content-Range, Accept-Ranges, Content-Length');
}

function sendJson(res, status, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Cache-Control': 'no-store',
  });
  res.end(body);
}

function resolveSafePath(urlPath) {
  let decoded;
  try {
    decoded = decodeURIComponent(urlPath.split('?')[0]);
  } catch {
    return null;
  }
  const relativePath = decoded === '/' ? 'index.html' : decoded.replace(/^\/+/, '');
  const fullPath = path.resolve(WEB_DIR, relativePath);
  if (fullPath !== WEB_DIR && !fullPath.startsWith(WEB_DIR + path.sep)) {
    return null;
  }
  return fullPath;
}

function serveWithRange(req, res, filePath, stats, contentType) {
  const total = stats.size;
  const range = req.headers.range;
  res.setHeader('Accept-Ranges', 'bytes');
  res.setHeader('Content-Type', contentType);
  res.setHeader('Cache-Control', 'no-cache');

  if (range) {
    const m = /^bytes=(\d*)-(\d*)$/.exec(String(range).trim());
    if (m) {
      let start = m[1] ? Number(m[1]) : 0;
      let end = m[2] ? Number(m[2]) : total - 1;
      if (!Number.isFinite(start) || !Number.isFinite(end) || start < 0 || start >= total || end < start) {
        res.writeHead(416, { 'Content-Range': `bytes */${total}` });
        res.end();
        return;
      }
      if (end >= total) end = total - 1;
      res.writeHead(206, {
        'Content-Range': `bytes ${start}-${end}/${total}`,
        'Content-Length': end - start + 1,
      });
      if (req.method === 'HEAD') { res.end(); return; }
      const s = fs.createReadStream(filePath, { start, end });
      s.on('error', () => { if (!res.headersSent) res.writeHead(500); res.end(); });
      s.pipe(res);
      return;
    }
  }

  res.writeHead(200, { 'Content-Length': total });
  if (req.method === 'HEAD') { res.end(); return; }
  const stream = fs.createReadStream(filePath);
  stream.on('error', () => {
    if (!res.headersSent) res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Internal Server Error');
  });
  stream.pipe(res);
}

const server = http.createServer((req, res) => {
  setCors(res);
  const urlPath = (req.url || '/').split('?')[0];

  if (req.method === 'OPTIONS') {
    res.writeHead(204);
    res.end();
    return;
  }

  // Fast direct binary upload endpoint for Music/Media Rooms
  if (urlPath === '/api/upload' && req.method === 'POST') {
    let rawName = '';
    try { rawName = decodeURIComponent(String(req.headers['x-filename'] || 'track.mp3')); } catch { rawName = 'track.mp3'; }
    const origExt = path.extname(rawName).toLowerCase();
    const ext = ALLOWED_MEDIA_EXTS.has(origExt) ? origExt : '.mp3';
    const id = crypto.randomBytes(10).toString('hex') + ext;
    const destPath = path.join(UPLOAD_DIR, id);

    let received = 0;
    let aborted = false;
    const ws = fs.createWriteStream(destPath);

    req.on('data', (chunk) => {
      if (aborted) return;
      received += chunk.length;
      if (received > MAX_UPLOAD_BYTES) {
        aborted = true;
        ws.destroy();
        try { fs.unlinkSync(destPath); } catch {}
        if (!res.headersSent) sendJson(res, 413, { ok: false, error: 'too_large' });
        req.destroy();
      }
    });
    req.on('aborted', () => {
      aborted = true;
      ws.destroy();
      try { fs.unlinkSync(destPath); } catch {}
    });
    req.on('error', () => {
      if (aborted) return;
      aborted = true;
      ws.destroy();
      try { fs.unlinkSync(destPath); } catch {}
      if (!res.headersSent) sendJson(res, 500, { ok: false, error: 'upload_error' });
    });
    ws.on('error', () => {
      if (aborted) return;
      aborted = true;
      try { fs.unlinkSync(destPath); } catch {}
      if (!res.headersSent) sendJson(res, 500, { ok: false, error: 'write_error' });
    });
    ws.on('finish', () => {
      if (aborted) return;
      if (received === 0) {
        try { fs.unlinkSync(destPath); } catch {}
        sendJson(res, 400, { ok: false, error: 'empty' });
        return;
      }
      const proto = String(req.headers['x-forwarded-proto'] || 'http').split(',')[0].trim();
      const host = String(req.headers['x-forwarded-host'] || req.headers.host || `127.0.0.1:${PORT}`).split(',')[0].trim();
      sendJson(res, 200, {
        ok: true,
        id,
        size: received,
        url: `${proto}://${host}/api/media/${id}`,
      });
    });
    req.pipe(ws);
    return;
  }

  // Range-capable media streaming for uploaded files
  if (urlPath.startsWith('/api/media/') && (req.method === 'GET' || req.method === 'HEAD')) {
    const name = path.basename(urlPath.slice('/api/media/'.length));
    if (!/^[a-f0-9]{16,32}\.[a-z0-9]{2,5}$/i.test(name)) {
      res.writeHead(400);
      res.end('Bad media id');
      return;
    }
    const target = path.join(UPLOAD_DIR, name);
    fs.stat(target, (err, stats) => {
      if (err || !stats.isFile()) {
        res.writeHead(404);
        res.end('Not Found');
        return;
      }
      const ext = path.extname(name).toLowerCase();
      serveWithRange(req, res, target, stats, MIME_TYPES[ext] || 'application/octet-stream');
    });
    return;
  }

  if (req.method !== 'GET' && req.method !== 'HEAD') {
    res.writeHead(405, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Method Not Allowed');
    return;
  }

  let filePath = resolveSafePath(req.url || '/');
  if (!filePath) {
    res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Bad Request');
    return;
  }

  fs.stat(filePath, (err, stats) => {
    if (!err && stats.isDirectory()) {
      filePath = path.join(filePath, 'index.html');
    }

    fs.stat(filePath, (statErr, finalStats) => {
      if (statErr || !finalStats.isFile()) {
        res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
        res.end('Not Found');
        return;
      }

      const ext = path.extname(filePath).toLowerCase();
      const contentType = MIME_TYPES[ext] || 'application/octet-stream';
      serveWithRange(req, res, filePath, finalStats, contentType);
    });
  });
});

server.listen(PORT, HOST, () => {
  console.log(`WMT web server running at http://${HOST}:${PORT}`);
});
