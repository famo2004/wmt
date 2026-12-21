// WMT web + subtitle + theme heavy test suite (run by Pages workflow and locally).
const assert = require('assert');
const fs = require('fs');
const path = require('path');
const http = require('http');
global.window = global;
require('./room.js');
require('./subtitles.js');
const { generateCode, normalizeCode, prettyCode, RoomCipher } = global.WMTWebRoom;
const S = global.WMSubtitles;
// Shared queue/sync/parity vectors (also verifies web/core.js == shared/wmt-core.js).
require('../shared/test-core.js');

function hexToRgb(h) {
  h = h.replace('#', '');
  if (h.length === 3) h = h.split('').map(c => c + c).join('');
  return [0, 2, 4].map(i => parseInt(h.slice(i, i + 2), 16) / 255);
}
function lum(hex) {
  const c = hexToRgb(hex).map(v => v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4));
  return 0.2126 * c[0] + 7152 * c[1] / 10000 + 0.0722 * c[2];
}
function contrast(a, b) {
  const la = lum(a), lb = lum(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

(async () => {
  // ---- room cipher ----
  const code = generateCode();
  assert.strictEqual(code.length, 8);
  assert.ok(/^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/.test(code));
  assert.strictEqual(normalizeCode('abcd-2345'), 'ABCD2345');
  assert.strictEqual(prettyCode('ABCD2345'), 'ABCD-2345');
  const cipher = new RoomCipher('ABCD2345');
  const plain = JSON.stringify({ t: 'chat', from: 'web', text: 'سلام hello 123' });
  const enc = await cipher.encrypt(plain);
  assert.ok(!enc.includes('='));
  assert.strictEqual(await cipher.decrypt(enc), plain);
  assert.notStrictEqual(await cipher.encrypt(plain), enc);
  assert.strictEqual(await new RoomCipher('ABCD2346').decrypt(enc), null);
  await cipher.ready;
  assert.strictEqual(cipher.topic, 'hampardeh/v1/' + require('crypto').createHash('sha256').update('topic|ABCD2345').digest('hex').slice(0, 16));

  // ---- subtitles: UTF-8 SRT ----
  const srt = '1\n00:00:01,000 --> 00:00:03,500\nسلام دنیا!\n\n2\n00:00:04,000 --> 00:00:06,000\n<i>Hello</i> {\\an8}world\nsecond line\n';
  let cues = S.parse(srt);
  assert.strictEqual(cues.length, 2);
  assert.strictEqual(cues[0].start, 1000);
  assert.strictEqual(cues[0].end, 3500);
  assert.strictEqual(cues[0].text, 'سلام دنیا!');
  assert.strictEqual(cues[1].text, 'Hello world\nsecond line');
  assert.strictEqual(S.findCue(cues, 1500).text, 'سلام دنیا!');
  assert.strictEqual(S.findCue(cues, 3501), null);
  assert.strictEqual(S.findCue(cues, 4000).text, 'Hello world\nsecond line');

  // ---- subtitles: CP1256 SRT decoding (Persian) ----
  const header = Buffer.from('1\r\n00:00:00,500 --> 00:00:02,000\r\n', 'ascii');
  const persianBytes = Buffer.from([0xd3, 0xe1, 0xc7, 0xe3]); // سلام in Windows-1256
  const tail = Buffer.from('\r\n\r\n', 'ascii');
  const cpBuf = Buffer.concat([header, persianBytes, tail]);
  const decoded = S.decodeBytes(cpBuf);
  assert.strictEqual(decoded, '1\r\n00:00:00,500 --> 00:00:02,000\r\nسلام\r\n\r\n');
  const cpCues = S.parse(cpBuf);
  assert.strictEqual(cpCues.length, 1);
  assert.strictEqual(cpCues[0].text, 'سلام');

  // ---- subtitles: WebVTT + short timestamps + BOM + RTL punctuation ----
  const vtt = '\uFEFFWEBVTT\n\n00:01.250 --> 00:03.000\n«سلام، دنیا؟»\n\n00:03.000 --> 00:04.500\nLine B\n';
  const vCues = S.parse(vtt);
  assert.strictEqual(vCues.length, 2);
  assert.strictEqual(vCues[0].start, 1250);
  assert.strictEqual(vCues[0].text, '«سلام، دنیا؟»');
  assert.strictEqual(vCues[1].start, 3000);

  // ---- subtitles: bad/tolerated cues & overlaps ----
  const messy = 'junk block\n\n00:00:02,000 --> 00:00:01,000\nbackwards\n\nxx --> yy\nskip me\n\n00:00:01,000 --> 00:00:05,000\nfirst\n\n00:00:02,000 --> 00:00:06,000\nsecond\n';
  const mCues = S.parse(messy);
  assert.strictEqual(mCues.length, 3);
  const b = S.findCue(mCues, 2500);
  assert.ok(b && b.text === 'second'); // latest starting overlapping cue wins
  const back = mCues.find(c => c.text === 'backwards');
  assert.ok(back && back.end === back.start);

  // ---- subtitles: 5000 cues performance + binary search ----
  let big = '';
  for (let i = 0; i < 5000; i++) {
    const st = i * 2000, en = st + 1500;
    const fmt = (ms) => {
      const h = Math.floor(ms / 3600000), m = Math.floor(ms % 3600000 / 60000), sec = Math.floor(ms % 60000 / 1000), r = ms % 1000;
      return String(h).padStart(2, '0') + ':' + String(m).padStart(2, '0') + ':' + String(sec).padStart(2, '0') + ',' + String(r).padStart(3, '0');
    };
    big += (i + 1) + '\n' + fmt(st) + ' --> ' + fmt(en) + '\nline ' + i + '\n\n';
  }
  const t0 = Date.now();
  const bigCues = S.parse(big);
  const parseMs = Date.now() - t0;
  assert.strictEqual(bigCues.length, 5000);
  assert.ok(parseMs < 2000, 'parsing 5000 cues should be fast, took ' + parseMs + 'ms');
  const t1 = Date.now();
  for (let i = 0; i < 5000; i++) {
    const hit = S.findCue(bigCues, i * 2000 + 500);
    assert.ok(hit && hit.text === 'line ' + i);
  }
  assert.ok(Date.now() - t1 < 1000, 'binary search over 5000 cues should be fast');

  // ---- lyrics normalization ----
  const norm = S.normalizeLyrics(' سلام\u0007\r\nدنيای من  \u0643تاب ');
  assert.strictEqual(norm, ' سلام\nدنیای من  کتاب ');
  const huge = 'x'.repeat(120000);
  assert.ok(Buffer.byteLength(S.normalizeLyrics(huge), 'utf8') <= 50 * 1024);
  const persianHuge = 'سل'.repeat(50000);
  assert.ok(Buffer.byteLength(S.normalizeLyrics(persianHuge), 'utf8') <= 50 * 1024);
  assert.ok(S.normalizeLyrics(persianHuge).length > 0);

  // ---- design tokens: 6 color themes + WCAG AA ----
  const tokens = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'design', 'tokens.json'), 'utf8'));
  assert.ok(tokens.themes.length >= 6, 'need at least 6 themes');
  const pairs = [
    ['onSurface', 'background', 4.5], ['onSurface', 'surface', 4.5],
    ['onSurfaceVariant', 'background', 4.5], ['onSurfaceVariant', 'surface', 4.5],
    ['onPrimary', 'primary', 4.5], ['onSecondary', 'secondary', 4.5], ['onAccent', 'accent', 4.5],
    ['accent', 'surface', 3.0], ['error', 'surface', 3.0]
  ];
  for (const t of tokens.themes) {
    for (const [fg, bg, min] of pairs) {
      const ratio = contrast(t[fg], t[bg]);
      assert.ok(ratio + 1e-6 >= min, `${t.id}: ${fg} on ${bg} = ${ratio.toFixed(2)} < ${min}`);
    }
  }

  // ---- film picker module data intact (still used by tests; UI removed) ----
  require('./ai.js');
  assert.strictEqual(global.WMTWebAI.MOVIES.length, 60);
  const recs = global.WMTWebAI.recommend(new Set(['animation', 'family']), new Set(['animation', 'comedy']), []);
  assert.ok(recs.length > 0);
  assert.deepStrictEqual(global.WMTWebAI.matchLikedIds('Inception, Friends'), [1, 45]);

  // ---- embedded-subs: MKV trailing Tracks via SeekHead + lowercase codecId ----
  require('./embedded-subs.js');
  const ES = global.WMEmbeddedSubs;
  function ebmlEl(idBytes, body) {
    const len = body.length;
    let sz;
    if (len < 127) sz = Buffer.from([0x80 | len]);
    else if (len < 16383) sz = Buffer.from([0x40 | (len >> 8), len & 0xFF]);
    else throw new Error('size too large for test helper');
    return Buffer.concat([Buffer.from(idBytes), sz, body]);
  }
  const infoEl = ebmlEl([0x15, 0x49, 0xA9, 0x66], ebmlEl([0x2A, 0xD7, 0xB1], Buffer.from([0x0F, 0x42, 0x40])));
  const trEntry = ebmlEl([0xAE], Buffer.concat([
    ebmlEl([0xD7], Buffer.from([0x02])),
    ebmlEl([0x83], Buffer.from([0x11])),
    ebmlEl([0x86], Buffer.from('s_text/utf8', 'ascii')),
    ebmlEl([0x22, 0xB5, 0x9C], Buffer.from('fas', 'ascii')),
    ebmlEl([0x53, 0x6E], Buffer.from('Persian', 'utf8'))
  ]));
  const tracksEl = ebmlEl([0x16, 0x54, 0xAE, 0x6B], trEntry);
  const subBytes = Buffer.from('سلام از داخل MKV', 'utf8');
  const blkBody = Buffer.concat([Buffer.from([0x82, 0x05, 0xDC, 0x00]), subBytes]); // track 2, +1500ms, flags 0
  const clusterEl = ebmlEl([0x1F, 0x43, 0xB6, 0x75], Buffer.concat([
    ebmlEl([0xE7], Buffer.from([0x03, 0xE8])), // cluster tc = 1000ms
    ebmlEl([0xA3], blkBody)
  ]));
  // Compute SeekHead size using fixed 4-byte SeekPosition values (so size is deterministic!)
  function mkSeekHead(posInfo, posTracks) {
    const pBuf = (v) => Buffer.from([(v >> 24) & 0xFF, (v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF]);
    const s1 = ebmlEl([0x4D, 0xBB], Buffer.concat([ebmlEl([0x53, 0xAB], Buffer.from([0x15, 0x49, 0xA9, 0x66])), ebmlEl([0x53, 0xAC], pBuf(posInfo))]));
    const s2 = ebmlEl([0x4D, 0xBB], Buffer.concat([ebmlEl([0x53, 0xAB], Buffer.from([0x16, 0x54, 0xAE, 0x6B])), ebmlEl([0x53, 0xAC], pBuf(posTracks))]));
    return ebmlEl([0x11, 0x4D, 0x9B, 0x74], Buffer.concat([s1, s2]));
  }
  const shDummy = mkSeekHead(0, 0);
  const posInfo = shDummy.length + clusterEl.length;
  const posTracks = posInfo + infoEl.length;
  const shReal = mkSeekHead(posInfo, posTracks);
  assert.strictEqual(shReal.length, shDummy.length);
  const segBody = Buffer.concat([shReal, clusterEl, infoEl, tracksEl]);
  const mkvBuf = Buffer.concat([
    ebmlEl([0x1A, 0x45, 0xDF, 0xA3], Buffer.from([0x42, 0x86, 0x81, 0x01])),
    ebmlEl([0x18, 0x53, 0x80, 0x67], segBody)
  ]);
  const exRes = await ES.extractFromBuffer(mkvBuf);
  assert.ok(exRes && exRes.format === 'mkv');
  assert.strictEqual(exRes.tracks.length, 1);
  assert.strictEqual(exRes.tracks[0].codecId, 'S_TEXT/UTF8');
  assert.strictEqual(exRes.tracks[0].isText, true);
  assert.strictEqual(exRes.cuesByTrack[2].length, 1);
  assert.strictEqual(exRes.cuesByTrack[2][0].start, 2500);
  assert.strictEqual(exRes.cuesByTrack[2][0].text, 'سلام از داخل MKV');

  // Download-only link (server ignores Range, returns 200 attachment): full-download fallback must extract cues in one GET.
  let downloadHits = 0;
  const dlServer = http.createServer((req, res) => {
    downloadHits++;
    res.writeHead(200, {
      'Content-Type': 'video/x-matroska',
      'Content-Length': mkvBuf.length,
      'Content-Disposition': 'attachment; filename="movie.mkv"'
    });
    res.end(mkvBuf);
  });
  await new Promise((resolve) => dlServer.listen(0, '127.0.0.1', resolve));
  try {
    const dlUrl = 'http://127.0.0.1:' + dlServer.address().port + '/movie.mkv';
    const dlRes = await ES.extractFromUrl(dlUrl);
    assert.ok(dlRes && dlRes.format === 'mkv');
    assert.strictEqual(dlRes.tracks.length, 1);
    assert.strictEqual(dlRes.cuesByTrack[2][0].text, 'سلام از داخل MKV');
    assert.strictEqual(downloadHits, 1);
  } finally {
    await new Promise((resolve) => dlServer.close(resolve));
  }

  console.log('web heavy tests passed (' + bigCues.length + ' cues parsed in ' + parseMs + 'ms)');
})().catch((e) => { console.error(e); process.exit(1); });
// Shared core queue/sync tests are loaded below.
