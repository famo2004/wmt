import http from 'node:http';
import https from 'node:https';
import dns from 'node:dns/promises';
import net from 'node:net';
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
  '.m3u8': 'application/vnd.apple.mpegurl',
  '.ts': 'video/mp2t',
};

const ALLOWED_MEDIA_EXTS = new Set(['.mp3', '.m4a', '.wav', '.ogg', '.opus', '.flac', '.aac', '.oga', '.mp4', '.webm', '.m4v', '.mov', '.mkv']);

function isPrivateIp(ip) {
  if (!ip) return true;
  if (net.isIPv4(ip)) {
    const [a, b] = ip.split('.').map(Number);
    if (a === 0 || a === 10 || a === 127) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a >= 224) return true;
    return false;
  }
  const low = ip.toLowerCase();
  if (low === '::1' || low === '::' || low.startsWith('fe80:') || low.startsWith('fc') || low.startsWith('fd')) return true;
  if (low.startsWith('::ffff:')) return isPrivateIp(low.slice(7));
  return false;
}

async function validateProxyTarget(raw) {
  let u;
  try { u = new URL(raw); } catch { return null; }
  if (u.protocol !== 'http:' && u.protocol !== 'https:') return null;
  const host = u.hostname.replace(/^\[|\]$/g, '').toLowerCase();
  if (!host || host === 'localhost' || host.endsWith('.local')) return null;
  if (net.isIP(host)) {
    if (isPrivateIp(host)) return null;
    return u;
  }
  try {
    const addrs = await dns.lookup(host, { all: true });
    if (!addrs.length || addrs.some((a) => isPrivateIp(a.address))) return null;
  } catch {
    return null;
  }
  return u;
}

function rewriteM3u8(body, baseUrl) {
  return body.split(/\r?\n/).map((line) => {
    const trimmed = line.trim();
    if (!trimmed) return line;
    if (trimmed.startsWith('#')) {
      return line.replace(/URI="([^"]+)"/g, (_m, uri) => {
        try {
          const abs = new URL(uri, baseUrl).toString();
          return `URI="/api/proxy?url=${encodeURIComponent(abs)}"`;
        } catch {
          return _m;
        }
      });
    }
    try {
      const abs = new URL(trimmed, baseUrl).toString();
      return `/api/proxy?url=${encodeURIComponent(abs)}`;
    } catch {
      return line;
    }
  }).join('\n');
}

async function handleMediaProxy(req, res, rawUrl, hops = 0) {
  if (hops > 5) { res.writeHead(502); res.end('Too many redirects'); return; }
  const target = await validateProxyTarget(rawUrl);
  if (!target) { res.writeHead(400); res.end('Invalid or blocked URL'); return; }
  const client = target.protocol === 'https:' ? https : http;
  const headers = {
    'User-Agent': 'Mozilla/5.0 (compatible; WMT-MediaProxy/1.0)',
    'Accept': '*/*',
  };
  if (req.headers.range) headers['Range'] = req.headers.range;

  const proxyReq = client.request(target, { method: req.method === 'HEAD' ? 'HEAD' : 'GET', headers }, (upRes) => {
    const status = upRes.statusCode || 502;
    if ([301, 302, 303, 307, 308].includes(status) && upRes.headers.location) {
      upRes.resume();
      try {
        const nextUrl = new URL(upRes.headers.location, target).toString();
        handleMediaProxy(req, res, nextUrl, hops + 1);
      } catch {
        if (!res.headersSent) { res.writeHead(502); res.end('Bad redirect'); }
      }
      return;
    }

    const ct = String(upRes.headers['content-type'] || '');
    const isM3u8 = /\.m3u8(\?|$)/i.test(target.pathname) || /mpegurl/i.test(ct);
    if (isM3u8 && req.method === 'GET' && status >= 200 && status < 300) {
      const chunks = [];
      let size = 0;
      upRes.on('data', (c) => {
        size += c.length;
        if (size <= 4 * 1024 * 1024) chunks.push(c);
      });
      upRes.on('end', () => {
        const rewritten = rewriteM3u8(Buffer.concat(chunks).toString('utf8'), target.toString());
        res.writeHead(200, {
          'Content-Type': 'application/vnd.apple.mpegurl; charset=utf-8',
          'Cache-Control': 'no-store',
        });
        res.end(rewritten);
      });
      return;
    }

    const outHeaders = {
      'Accept-Ranges': upRes.headers['accept-ranges'] || 'bytes',
      'Cache-Control': 'no-store',
    };
    const ext = path.extname(target.pathname).toLowerCase();
    outHeaders['Content-Type'] = ct && ct !== 'application/octet-stream' ? ct : (MIME_TYPES[ext] || 'video/mp4');
    if (upRes.headers['content-length']) outHeaders['Content-Length'] = upRes.headers['content-length'];
    if (upRes.headers['content-range']) outHeaders['Content-Range'] = upRes.headers['content-range'];
    res.writeHead(status, outHeaders);
    if (req.method === 'HEAD') { upRes.resume(); res.end(); return; }
    upRes.pipe(res);
  });

  proxyReq.setTimeout(25000, () => { proxyReq.destroy(new Error('timeout')); });
  proxyReq.on('error', () => {
    if (!res.headersSent) { res.writeHead(502); res.end('Upstream error'); }
  });
  req.on('close', () => { proxyReq.destroy(); });
  proxyReq.end();
}

function setCors(res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, HEAD, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Range, X-Filename');
  res.setHeader('Access-Control-Expose-Headers', 'Content-Range, Accept-Ranges, Content-Length, Content-Type');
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

  // Range-capable SSRF-safe proxy for external HTTP/CORS-blocked video and HLS links
  if (urlPath === '/api/proxy' && (req.method === 'GET' || req.method === 'HEAD')) {
    let rawUrl = '';
    try {
      const parsed = new URL(req.url || '/api/proxy', `http://127.0.0.1:${PORT}`);
      rawUrl = parsed.searchParams.get('url') || '';
    } catch {}
    handleMediaProxy(req, res, rawUrl);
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
