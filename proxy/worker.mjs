// CORS + Range media proxy for WMT Web (Cloudflare Worker).
// Deploy as: wmt-media-proxy (https://wmt-media-proxy.<account-subdomain>.workers.dev)
const ALLOWED_METHODS = 'GET, HEAD, OPTIONS';
const EXPOSE_HEADERS = 'Content-Range, Accept-Ranges, Content-Length, Content-Type';
const MAX_REDIRECTS = 5;

function corsHeaders(extra) {
  return Object.assign({
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': ALLOWED_METHODS,
    'Access-Control-Allow-Headers': 'Range, Content-Type, Accept',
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

export default {
  async fetch(request) {
    const requestUrl = new URL(request.url);
    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders() });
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
