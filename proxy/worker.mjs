// CORS + Range media proxy for WMT Web (Cloudflare Worker).
// Deploy as: wmt-media-proxy (https://wmt-media-proxy.<account-subdomain>.workers.dev)
const ALLOWED_METHODS = 'GET, HEAD, POST, OPTIONS';
const EXPOSE_HEADERS = 'Content-Range, Accept-Ranges, Content-Length, Content-Type';
const MAX_REDIRECTS = 5;

function corsHeaders(extra) {
  return Object.assign({
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': ALLOWED_METHODS,
    'Access-Control-Allow-Headers': 'Range, Content-Type, Accept, X-Filename',
    'Access-Control-Expose-Headers': EXPOSE_HEADERS,
    'Cache-Control': 'no-store'
  }, extra || {});
}

function isBlockedHost(hostname) {
  let host = String(hostname || '').toLowerCase().replace(/^\[|\]$/g, '');
  if (!host || host === 'localhost' || host.endsWith('.localhost') || host.endsWith('.local') || host.endsWith('.internal')) return true;
  if (host === 'metadata.google.internal' || host === '169.254.169.254') return true;
  if (/^\d{1,3}(\.\d{1,3}){3}$/.test(host)) {
    const parts = host.split('.').map(Number);
    const [a, b] = parts;
    if (a === 0 || a === 10 || a === 127 || a >= 224) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
  }
  if (host === '::1' || host === '::' || host.startsWith('fe80:') || host.startsWith('fc') || host.startsWith('fd')) return true;
  return false;
}

function validateTarget(raw) {
  let u;
  try { u = new URL(raw); } catch (_) { return null; }
  if (u.protocol !== 'http:' && u.protocol !== 'https:') return null;
  if (isBlockedHost(u.hostname)) return null;
  return u;
}

function proxyUrl(origin, abs) {
  return origin + '/?url=' + encodeURIComponent(abs);
}

function rewriteM3u8(body, baseUrl, origin) {
  return String(body || '').split(/\r?\n/).map((line) => {
    const trimmed = line.trim();
    if (!trimmed) return line;
    if (trimmed.startsWith('#')) {
      return line.replace(/URI="([^"]+)"/g, (_m, uri) => {
        try { return 'URI="' + proxyUrl(origin, new URL(uri, baseUrl).toString()) + '"'; }
        catch (_) { return _m; }
      });
    }
    try { return proxyUrl(origin, new URL(trimmed, baseUrl).toString()); }
    catch (_) { return line; }
  }).join('\n');
}

async function fetchWithTimeout(url, init, timeoutMs = 12000) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => { try { ctrl.abort(); } catch (_) {} }, timeoutMs);
  try {
    return await fetch(url, Object.assign({}, init || {}, { signal: ctrl.signal }));
  } finally {
    clearTimeout(timer);
  }
}

async function fetchUpstream(target, method, range, redirects = 0, useBrowserHeaders = false) {
  if (redirects > MAX_REDIRECTS) throw new Error('too_many_redirects');
  const headers = useBrowserHeaders ? {
    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
    'Accept': '*/*',
    'Accept-Language': 'en-US,en;q=0.9,fa;q=0.8',
    'Referer': target.origin + '/'
  } : {
    'User-Agent': 'Mozilla/5.0 (compatible; WMT-MediaProxy/1.0)',
    'Accept': '*/*'
  };
  if (range) headers['Range'] = range;
  const res = await fetchWithTimeout(target.toString(), { method, headers, redirect: 'manual' });
  if ([301, 302, 303, 307, 308].includes(res.status)) {
    const loc = res.headers.get('location');
    if (!loc) return res;
    try { res.body?.cancel?.(); } catch (_) {}
    const next = validateTarget(new URL(loc, target).toString());
    if (!next) throw new Error('bad_redirect');
    return fetchUpstream(next, method, range, redirects + 1, useBrowserHeaders);
  }
  return res;
}

const FALLBACK_PROXIES = [
  { build: (u) => 'https://proxy.cors.dev/' + u, sendOrigin: true },
  { build: (u) => 'https://cors.isomorphic-git.org/' + u, sendOrigin: false }
];

async function fetchViaFallback(target, method, range, requestOrigin) {
  for (const proxy of FALLBACK_PROXIES) {
    let resp = null;
    try {
      const headers = { 'Accept': '*/*' };
      if (proxy.sendOrigin) headers['Origin'] = requestOrigin || 'https://famo2004.github.io';
      if (range) headers['Range'] = range;
      resp = await fetchWithTimeout(proxy.build(target.toString()), { method, headers, redirect: 'follow' }, 8000);
      const ct = String(resp.headers.get('content-type') || '').toLowerCase();
      const okStatus = resp.status === 200 || resp.status === 206;
      const looksErrorPage = /text\/html|application\/json/.test(ct) && !/\.m3u8/i.test(target.pathname);
      if (okStatus && !looksErrorPage) return resp;
      try { resp.body?.cancel?.(); } catch (_) {}
    } catch (_) {
      try { resp?.body?.cancel?.(); } catch (_) {}
    }
  }
  return null;
}

function jsonResponse(obj, status) {
  return new Response(JSON.stringify(obj), {
    status: status || 200,
    headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
  });
}

function guessAudioType(name) {
  const ext = String(name || '').split('.').pop().toLowerCase();
  return ({
    mp3: 'audio/mpeg', m4a: 'audio/mp4', mp4: 'audio/mp4', aac: 'audio/aac', wav: 'audio/wav',
    ogg: 'audio/ogg', oga: 'audio/ogg', opus: 'audio/ogg', flac: 'audio/flac', weba: 'audio/webm',
    mkv: 'video/x-matroska', webm: 'video/webm', m3u8: 'application/vnd.apple.mpegurl'
  })[ext] || 'application/octet-stream';
}

async function handleUpload(request, requestUrl, env) {
  let file = null;
  let name = 'track.mp3';
  try {
    const form = await request.formData();
    file = form.get('file');
    const given = form.get('name');
    if (given != null && String(given).trim().length > 0) name = String(given).trim().slice(0, 180);
    else if (file && file.name) name = String(file.name).slice(0, 180);
  } catch (_) {
    return jsonResponse({ ok: false, error: 'bad_form' }, 400);
  }
  if (!file || typeof file === 'string' || !file.size) return jsonResponse({ ok: false, error: 'empty_file' }, 400);

  // 1. Own Cloudflare KV storage: reliable on all networks and streams with Range support.
  if (env && env.WMT_MUSIC) {
    try {
      if (file.size <= 24 * 1024 * 1024) {
        const id = crypto.randomUUID().replace(/-/g, '');
        const bytes = await file.arrayBuffer();
        const type = (file.type && /^(audio|video)\//i.test(file.type)) ? file.type : guessAudioType(name);
        await env.WMT_MUSIC.put(id, bytes, { metadata: { name, type, size: bytes.byteLength } });
        const publicUrl = requestUrl.origin + '/media/' + id + '/' + encodeURIComponent(name);
        return jsonResponse({ ok: true, url: publicUrl, proxyUrl: publicUrl, service: 'wmt-storage' });
      }
    } catch (_) {}
  }

  // 2. Public hosts fallback.
  const providers = [
    {
      name: 'litterbox', url: 'https://litterbox.catbox.moe/resources/internals/api.php', fileField: 'fileToUpload',
      fields: [['reqtype', 'fileupload'], ['time', '72h']], parse: 'text'
    },
    {
      name: 'catbox', url: 'https://catbox.moe/user/api.php', fileField: 'fileToUpload',
      fields: [['reqtype', 'fileupload']], parse: 'text'
    },
    {
      name: 'pomf2', url: 'https://pomf2.lain.la/upload.php', fileField: 'files[]',
      fields: [], parse: 'json'
    },
    {
      name: 'tmpfiles', url: 'https://tmpfiles.org/api/v1/upload', fileField: 'file',
      fields: [], parse: 'tmpfiles'
    }
  ];
  for (const provider of providers) {
    try {
      const fd = new FormData();
      for (const [k, v] of provider.fields) fd.append(k, v);
      fd.append(provider.fileField, file, name);
      const ctrl = new AbortController();
      const timer = setTimeout(() => { try { ctrl.abort(); } catch (_) {} }, 180000);
      const u = new URL(provider.url);
      const res = await fetch(provider.url, {
        method: 'POST', body: fd, signal: ctrl.signal,
        headers: {
          'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
          'Accept': '*/*', 'Origin': u.origin, 'Referer': u.origin + '/'
        }
      });
      clearTimeout(timer);
      const text = String(await res.text()).trim();
      let link = '';
      if (provider.parse === 'text') {
        if (/^https:\/\//i.test(text)) link = text;
      } else {
        try {
          const j = JSON.parse(text);
          if (provider.parse === 'tmpfiles') {
            const rawUrl = j && j.data && j.data.url;
            if (rawUrl) link = String(rawUrl).replace('http://', 'https://').replace('tmpfiles.org/', 'tmpfiles.org/dl/');
          } else {
            link = (j && j.files && j.files[0] && j.files[0].url) || '';
          }
        } catch (_) {}
      }
      if (res.ok && /^https:\/\//i.test(link)) return jsonResponse({ ok: true, url: link, service: provider.name });
    } catch (_) {}
  }
  return jsonResponse({ ok: false, error: 'upload_failed' }, 502);
}

async function handleMedia(request, requestUrl, env) {
  if (!env || !env.WMT_MUSIC) return new Response('Not found', { status: 404, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
  const parts = requestUrl.pathname.split('/');
  const id = parts[2] || '';
  if (!/^[a-f0-9]{32}$/i.test(id)) return new Response('Not found', { status: 404, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
  let entry;
  try {
    entry = await env.WMT_MUSIC.getWithMetadata(id, { type: 'arrayBuffer' });
  } catch (_) { entry = null; }
  if (!entry || !entry.value) return new Response('Not found', { status: 404, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
  const all = new Uint8Array(entry.value);
  const total = all.length;
  const meta = entry.metadata || {};
  const name = meta.name || (parts[3] ? decodeURIComponent(parts[3]) : id);
  const type = meta.type || guessAudioType(name);
  const range = request.headers.get('range') || '';
  let start = 0, end = total - 1, status = 200;
  const m = /^bytes=(\d*)-(\d*)$/i.exec(range.trim());
  if (m && total > 0) {
    if (m[1] !== '') start = Math.min(Number(m[1]) || 0, total - 1);
    else if (m[2] !== '') { const suffix = Number(m[2]) || 0; start = Math.max(0, total - suffix); }
    if (m[2] !== '' && m[1] !== '') end = Math.min(Number(m[2]) || total - 1, total - 1);
    if (start > end) {
      return new Response(null, { status: 416, headers: corsHeaders({ 'Content-Range': 'bytes */' + total, 'Accept-Ranges': 'bytes' }) });
    }
    status = 206;
  }
  const slice = all.slice(start, end + 1);
  const headers = corsHeaders({
    'Content-Type': type,
    'Content-Length': String(slice.length),
    'Accept-Ranges': 'bytes',
    'Content-Disposition': 'inline; filename="' + String(name).replace(/["\r\n]/g, '_') + '"'
  });
  if (status === 206) headers['Content-Range'] = 'bytes ' + start + '-' + end + '/' + total;
  return new Response(request.method === 'HEAD' ? null : slice, { status, headers });
}

export default {
  async fetch(request, env) {
    const requestUrl = new URL(request.url);
    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }
    if (requestUrl.pathname === '/upload' && request.method === 'POST') {
      return handleUpload(request, requestUrl, env);
    }
    if ((request.method === 'GET' || request.method === 'HEAD') && requestUrl.pathname.startsWith('/media/')) {
      return handleMedia(request, requestUrl, env);
    }
    if (request.method !== 'GET' && request.method !== 'HEAD') {
      return new Response('Method Not Allowed', { status: 405, headers: corsHeaders() });
    }
    if (requestUrl.pathname !== '/' && requestUrl.pathname !== '/proxy') {
      return new Response('WMT media proxy', { status: 200, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
    }
    const raw = requestUrl.searchParams.get('url') || '';
    const target = validateTarget(raw);
    if (!target) {
      return new Response('Invalid or blocked URL', { status: 400, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
    }
    try {
      const range = request.headers.get('range') || '';
      const requestOrigin = request.headers.get('origin') || '';
      let up = null;
      try {
        up = await fetchUpstream(target, request.method, range, 0, false);
      } catch (_) { up = null; }
      if (up && (up.status === 401 || up.status === 403)) {
        const firstUp = up;
        let retry = null;
        try {
          retry = await fetchUpstream(target, request.method, range, 0, true);
        } catch (_) { retry = null; }
        if (retry && retry.status !== 401 && retry.status !== 403) {
          try { firstUp.body?.cancel?.(); } catch (_) {}
          up = retry;
        } else {
          try { retry?.body?.cancel?.(); } catch (_) {}
        }
      }
      const badUpstream = !up || up.status === 403 || up.status === 429 || up.status >= 500;
      if (badUpstream) {
        if (up) { try { up.body?.cancel?.(); } catch (_) {} }
        const alt = await fetchViaFallback(target, request.method, range, requestOrigin);
        if (alt) up = alt;
        else return new Response('Upstream unavailable', { status: 502, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
      }
      if (!up) return new Response('Upstream unavailable', { status: 502, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
      const ct = String(up.headers.get('content-type') || '');
      const isM3u8 = /\.m3u8(\?|$)/i.test(target.pathname) || /mpegurl/i.test(ct);
      if (isM3u8 && request.method === 'GET' && up.status >= 200 && up.status < 300) {
        const text = await up.text();
        return new Response(rewriteM3u8(text, target.toString(), requestUrl.origin), {
          status: 200,
          headers: corsHeaders({ 'Content-Type': 'application/vnd.apple.mpegurl; charset=utf-8' })
        });
      }
      const out = corsHeaders();
      const passHeaders = ['content-type', 'content-length', 'content-range', 'accept-ranges', 'last-modified', 'etag'];
      for (const name of passHeaders) {
        const v = up.headers.get(name);
        if (v != null) out[name.split('-').map((p, i) => i ? p[0].toUpperCase() + p.slice(1) : p).join('-')] = v;
      }
      if (!out['Accept-Ranges'] && up.status === 206) out['Accept-Ranges'] = 'bytes';
      return new Response(request.method === 'HEAD' ? null : up.body, { status: up.status, headers: out });
    } catch (err) {
      return new Response('Upstream error: ' + (err && err.message ? err.message : 'failed'), { status: 502, headers: corsHeaders({ 'Content-Type': 'text/plain; charset=utf-8' }) });
    }
  }
};
