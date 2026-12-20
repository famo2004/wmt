// Shared tests for queue sequencer + sync clock vectors + parity rules.
const assert = require('assert');
const fs = require('fs');
const path = require('path');
const root = path.join(__dirname, '..');
const C = require('./wmt-core.js');
const vectors = JSON.parse(fs.readFileSync(path.join(root, 'docs', 'sync-vectors.json'), 'utf8'));

// Shared copies must stay byte-identical.
const canonical = fs.readFileSync(path.join(root, 'shared/wmt-core.js'), 'utf8');
for (const copy of ['web/core.js', 'desktop/renderer/core.js']) {
  assert.strictEqual(fs.readFileSync(path.join(root, copy), 'utf8'), canonical, copy + ' drifted from shared/wmt-core.js');
}

// ---- sync vectors ----
for (const v of vectors.tick) {
  assert.strictEqual(C.tickTarget(v.pos, v.playing, v.at, v.now, v.clockOffset, v.latency), v.expect, 'tick ' + v.name);
}
for (const v of vectors.offset) {
  assert.strictEqual(C.estimateClockOffset(v.sent, v.remoteTs, v.echo, v.recv), v.expect, 'offset ' + v.name);
}
for (const v of vectors.decide) {
  const got = C.decideSync(v);
  for (const k of Object.keys(v.expect)) assert.strictEqual(got[k], v.expect[k], `decide ${v.name}.${k}`);
}

// ---- queue vectors ----
for (const v of vectors.queue) {
  if (v.name === 'repeat_end_behavior') {
    assert.strictEqual(C.onTrackEnded(v.state).trackId, v.expect.wrap, v.name);
    assert.strictEqual(C.onTrackEnded(v.state).action, 'play', v.name);
    continue;
  }
  if (v.name === 'repeat_one_replays_same') {
    assert.deepStrictEqual(C.onTrackEnded(v.state), { action: 'replay', trackId: v.expect.trackId }, v.name);
    continue;
  }
  const r = C.reduceQueue(v.state, v.req, v.ctx);
  const e = v.expect;
  assert.strictEqual(r.ok, e.ok, v.name + ' ok');
  assert.strictEqual(r.state.rev, e.rev, v.name + ' rev');
  if (e.ok) {
    assert.strictEqual(r.state.cur, e.cur, v.name + ' cur');
    if (e.tracks !== undefined) assert.strictEqual(r.state.tracks.length, e.tracks, v.name + ' count');
    if (e.broadcast !== undefined) assert.strictEqual(!!r.broadcast, e.broadcast === true, v.name + ' broadcast');
    if (e.pause !== undefined) assert.strictEqual(r.pause, e.pause, v.name + ' pause');
    if (e.reason !== undefined) assert.strictEqual(r.reason, e.reason, v.name + ' reason');
    if (e.fpName !== undefined) assert.strictEqual(r.state.tracks[0].fp.name, e.fpName, v.name + ' fp');
  } else {
    assert.strictEqual(r.nack.reason, e.nack, v.name + ' nack');
  }
}

// Additional invariants: stale follower broadcast ignored, sanitization, max size, repeat state.
let st = { rev: 2, tracks: [], cur: '', repeat: 0 };
const add = C.reduceQueue(st, { op: 'add', reqId: 'a', tracks: [{ id: 'a', kind: 'url', url: 'https://e.com/a.mp3', title: 'A' }] }, { isMaster: true, from: 'u' });
assert.ok(add.ok);
assert.strictEqual(C.applyQueueBroadcast(st, add.broadcast, { web: true }).applied, true);
assert.strictEqual(C.applyQueueBroadcast(add.state, add.broadcast, { web: true }).applied, false);
const withRepeat = C.reduceQueue(add.state, { op: 'set_repeat', reqId: 'b', repeat: 2 }, { isMaster: true, from: 'u' });
assert.strictEqual(withRepeat.state.repeat, 2);
assert.strictEqual(C.normalizeFp('  My__Song.MP3 ', 100, 2000).name, 'my song');
assert.strictEqual(C.sanitizeLyrics('\uFEFFa\r\nb\r\n').trim(), 'a\nb');

console.log('shared core tests passed: ' + (vectors.queue.length + vectors.tick.length + vectors.offset.length + vectors.decide.length) + ' vectors');
