# WMT sync clock

All clients share the algorithms in `shared/wmt-core.js`; Android mirrors the same behaviour in `SyncPolicy` (`util/TimeUtils.kt`). Numeric vectors live in `docs/sync-vectors.json` and run in `shared/test-core.js`, `web/test.js`, `desktop/test.js` and `MusicQueueSyncTest.kt`.

## Master clock estimation

Each client periodically includes `ts: Date.now()` in `hello`. A receiver answers:

```text
time { to, echoTs: hello.ts, ts: Date.now() }
```

The original sender computes:

```text
rtt            = recvLocalMs - sentLocalMs
localAtRemote  = echoTs + floor(rtt / 2)
offsetMs       = remoteTs - localAtRemote
```

`offsetMs` means `remoteClock - localClock`. A client adds `offsetMs` when comparing its local receive time with a master timestamp. Tests cover zero, positive and negative offsets.

## Timestamped ticks

`tick { pos, playing, at }` and `sync { pos, playing, seek, at }` carry the sender event time.
When `playing` is true, the target at local time `now` is:

```text
elapsed = clamp(now - (at - offsetMs), 0, 10_000 ms)
target  = max(0, pos) + elapsed + latencyMs
```

When paused, `target = max(0, pos)`. The 10-second clamp prevents a stale or clock-skewed tick from jumping far ahead.

## Drift correction

`decideSync` chooses one of:

- `seek`: state mismatch, or drift beyond 3.5 s online / 700 ms LAN after the 12 s online / 2.5 s LAN seek cooldown;
- `rate`: smooth playback-rate adjustment within ±8 % (starts above 300 ms remote, 80 ms LAN);
- `none`: close enough or buffering/paused.

Thresholds and vectors are shared between JS and Kotlin. Remote-applied actions set `lastRemoteSeek`/`lastLocalAction` guards so they do not echo back.

## What is verified

- Pure JS and Kotlin unit tests cover all vectors, including buffering, cooldown and LAN rate smoothing.
- CI runs `node shared/test-core.js` and `gradle :app:testDebugUnitTest`.
- Full multi-device wall-clock tests on physical phones/TVs are still manual; see `AUDIT_R4.md`.
