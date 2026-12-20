// Offline tests for the desktop room crypto / code helpers (run in CI with `node test.js`).
const assert = require('assert');
const crypto = require('crypto');
const { generateCode, normalizeCode, prettyCode, RoomCipher } = require('./room');

// Code helpers
const code = generateCode();
assert.strictEqual(code.length, 8);
assert.ok(/^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/.test(code));
assert.strictEqual(normalizeCode('abcd-2345'), 'ABCD2345');
assert.strictEqual(prettyCode('ABCD2345'), 'ABCD-2345');

// Cipher must match the Android implementation:
// key = SHA-256("hampardeh/v1|CODE"), AES-256-GCM, payload = base64_nopad(iv[12] || ct || tag[16]).
const cipher = new RoomCipher('ABCD2345');
const plain = JSON.stringify({ t: 'chat', from: 'x', text: 'سلام hello 123' });
const enc = cipher.encrypt(plain);
assert.notStrictEqual(enc, plain);
assert.ok(!enc.includes('='));
assert.strictEqual(cipher.decrypt(enc), plain);
assert.notStrictEqual(cipher.encrypt(plain), enc); // random IV
assert.strictEqual(new RoomCipher('ABCD2346').decrypt(enc), null);
assert.strictEqual(cipher.decrypt('not-base64!!'), null);
assert.strictEqual(cipher.decrypt(''), null);

// Manual decrypt to prove the wire format (as Android produces it).
const key = crypto.createHash('sha256').update('hampardeh/v1|ABCD2345', 'utf8').digest();
const iv = crypto.randomBytes(12);
const c = crypto.createCipheriv('aes-256-gcm', key, iv);
const ct = Buffer.concat([c.update('hello', 'utf8'), c.final()]);
const payload = Buffer.concat([iv, ct, c.getAuthTag()]).toString('base64').replace(/=+$/, '');
assert.strictEqual(cipher.decrypt(payload), 'hello');

// Topic = "hampardeh/v1/" + first 8 bytes of SHA-256("topic|CODE") in lowercase hex.
const expectedTopic = 'hampardeh/v1/' + crypto.createHash('sha256').update('topic|ABCD2345', 'utf8').digest('hex').slice(0, 16);
assert.strictEqual(cipher.topic, expectedTopic);
assert.ok(/^hampardeh\/v1\/[0-9a-f]{16}$/.test(cipher.topic));

// Shared queue/sync/parity vectors (also verifies desktop/renderer/core.js == shared/wmt-core.js).
require('../shared/test-core.js');

// AI recommender catalogue module
require('./renderer/ai.js');
assert.strictEqual(globalThis.WMTWebAI.MOVIES.length, 60);
const aiRecs = globalThis.WMTWebAI.recommend(new Set(['sci_fi', 'action']), new Set(['sci_fi', 'thriller']), [1]);
assert.ok(aiRecs.length > 0 && aiRecs[0].score >= 6 && !aiRecs.some(r => r.movie.id === 1));
assert.deepStrictEqual(globalThis.WMTWebAI.matchLikedIds('Inception, Friends'), [1, 45]);

console.log('desktop tests passed');
