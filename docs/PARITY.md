# WMT platform parity

WMT ships three clients (Android, Web PWA, Windows Electron). Shared rules live in one canonical file, copied byte-for-byte where needed, and a static parity gate checks the inventory.

## Shared core

- Canonical: `shared/wmt-core.js`.
- Copies: `web/core.js`, `desktop/renderer/core.js`.
- `scripts/check_shared.py` fails if either copy differs from the canonical file.
- `shared/test-core.js` runs queue, fingerprint, link and sync vectors from `docs/sync-vectors.json`.
- Android's `util/MusicQueue.kt` and `SyncPolicy` in `util/TimeUtils.kt` mirror the same rules and are tested by `MusicQueueSyncTest.kt`.

## Current parity inventory

| Capability | Android | Web | Windows |
|---|---|---|---|
| Music-room add dialog (no film wording) | `MusicSourceDialog` | `#dialog-music` | `#dialog-music` |
| Direct audio links | Yes (HTTP/HTTPS) | Yes (HTTPS only; HTTP rejected with suggestion) | Yes (HTTP/HTTPS) |
| Both-have-file local copies | Picker + MediaStore auto-match | Local picker + fingerprint verify | Local picker + fingerprint verify |
| Queue reducer / single-writer requests | `MusicQueue.kt` | `core.js` | `core.js` |
| Per-track lyrics | `music_lyrics` | `music_lyrics` | `music_lyrics` |
| Typing never pauses music | Yes | Yes | Yes |
| Timestamped sync + echo/time clock | Yes | Yes | Yes |
| Themes | Logo Dark, Ember, Amber Dusk, Logo Light, Peach Blush, Mint Aqua | Logo Dark, Logo Light + Auto | Logo Dark, Ember, Amber Dusk, Logo Light, Peach Blush, Mint Aqua + Auto |
| TV mirror / cast affordance | Video + music screens (`TvMirror.kt`) | Player cast button | Player cast button / system fallback |
| Connection-lost status in flow | Existing status pills | In-flow banner below header | In-flow banner below header |
| Local music live notification | Foreground service + expandable custom notification | N/A (no local music player) | N/A (no local music player) |

## Static checks

`scripts/check_parity.py` checks shared copies, subtitle parser exports (`parseSRT`, `normalizeLyrics`), absence of decorative emoji in Web/Windows HTML, music-dialog presence, theme names, Android mirror markers and per-track lyrics markers on all three clients. CI runs it alongside `check_shared.py`, `check_contrast.py` and `check_translations.py`.

## Known differences

- Web only exposes the two brand themes; Android and Windows expose all six, and Windows adds Auto. Android intentionally has no Auto in the final set.
- Web/Windows cannot scan a device's audio library automatically; matching requires picking the local file. Android additionally auto-matches MediaStore metadata.
- Because the Web PWA is HTTPS, HTTP audio URLs are rejected there; native clients permit them.
- Android local Music tab playback is backed by a foreground service with a custom expandable notification (queue rows, ±10 s seek, shuffle, repeat off/all/one, play/pause, stop). It is not a `MediaStyle`/`MediaSession` notification (no lock-screen/system media card or Bluetooth media buttons), and room playback stays in-app; Web/Windows have no OS local-music notification.
- Readiness waiting UI, shared room shuffle, full cover-art extraction and room background playback are not yet at full parity (documented in `AUDIT_R4.md`). Android local music shuffle is ExoPlayer-based and not part of the shared room queue reducer.
