# Round 3 audit (2026-12-20)

This round implements the consolidated master-spec priorities across Android, Web and Windows while preserving package/signing identity (`com.famo2004.hampardeh`, version `1.0.0`, release signing certificate unchanged by the build workflows).

## Implemented

### Shared core and sync
- `shared/wmt-core.js` is the canonical queue/link/fingerprint/sync module, copied byte-identically to `web/core.js` and `desktop/renderer/core.js`; guarded by `scripts/check_shared.py`.
- `docs/sync-vectors.json` drives JS and Kotlin tests: queue reducer actions, nacks, duplicate/stale handling, repeat/step semantics, timestamped ticks, clock offsets and `decideSync`.
- Android `util/MusicQueue.kt` and `SyncPolicy` mirror the core; `MusicQueueSyncTest.kt` covers the vectors.
- `hello { ts }` / `time` echo exchange measures clock offset on Android, Web and Windows. `sync` and `tick` carry `at` and are converted through the measured offset.

### Music rooms (all three clients)
- Add music dialog is separate from video source dialogs; no film wording or target film upload control.
- Tracks: direct HTTP(S) audio URLs, plus "both have file" local files. Web rejects HTTP with an upgrade hint; Android/Windows allow HTTP(S).
- No file copying or uploading for room tracks. "Both have file" exchanges normalized name/size/duration fingerprints; each client plays its own local file. Android auto-matches MediaStore audio and verifies picked copies; Web/Windows verify picked local files.
- Queue v2 reducer: revisioned state, master-only writer, request/nack messages, commit-time 10-track / 30 MB caps, duplicate `reqId` and stale `baseRev` rejection, remove/replace-current stops playback, late-join snapshot, legacy `music_list` bridge.
- `source` includes `trackId` and never sends local/blob URLs for both-file tracks.
- Per-track lyrics (`music_lyrics` with version) with paste, file load, clear and cover-tap lyrics view; sanitization mirrored in JS/Kotlin.
- Master-only auto-advance on track end with off/all/one repeat. Play/pause/select/skip sync through existing `sync`/`source`.
- Typing never pauses playback in music rooms on Android/Web/Windows; video rooms keep existing behavior.
- `music_ready` is emitted by Android when a local copy is bound.

### Themes
- Final token set in `design/tokens.json`: Logo Dark (default), Ember, Amber Dusk (dark) and Logo Light, Peach Blush, Mint Aqua (light), with WCAG AA token contrast checked by `scripts/check_contrast.py`.
- Android: six `WmtThemes` using dark/light `ColorScheme`; old numeric ids (`-1..5`) migrate to Logo Dark; no Android Auto entry in the final picker.
- Windows: six named themes + Auto in the picker; unknown/old saved ids (including old `liquid-dark`, `neon-dark`, `black-dark`, `pastel-light`, `mint-light`, `cream-light`) map to Logo Dark; Auto responds to `prefers-color-scheme`.
- Web: only Logo Dark and Logo Light exposed; Auto resolves through `prefers-color-scheme`; old saved IDs map to Logo Dark.

### Android player/mirror fixes
- Video player brightness initializes from current window brightness and restores on exit; subtitle offset uses measured controls height; edge bands guarded.
- `TvMirror.kt` adds a shared cast/mirror shortcut opening system cast/wireless-display settings with fallbacks, plus external-display tracking and screen-on-while-playing.
- Video and music players (Android), Web room top bar, Android music tab, and Windows room top bar include cast/mirror affordances.
- Android music tab "Add" uses `OpenMultipleDocuments` and persistable URIs via `AddedAudioStore` without copying; added tracks are merged and labelled; mirror/cast icon and keep-screen-on added.

### Web / Windows layout
- Connection status and room header moved into normal flow above the video stage, so the "connection lost" banner sits below the header and does not cover the video; `.stage` flexes to fill remaining height.
- Decorative control emoji removed from Web and Windows HTML; labels/aria text used. Service worker cache bumped and `core.js` added to assets.

### Gates/docs
- `scripts/check_parity.py` static inventory plus shared/contrast/translation checks.
- Workflows run shared core tests, web heavy tests, parity/shared gates and translations; Windows workflow runs core tests before packaging.
- Docs: `docs/PROTOCOL.md`, `docs/SYNC.md`, `docs/PARITY.md`, `docs/sync-vectors.json`, this audit.

## Known gaps / not fully implemented

- **Readiness barrier (8 s "waiting for N" UI)**: Android sends/receives `music_ready` but clients do not yet delay play until all peers report ready or show a waiting-count chip; missing-copy clients simply stay silent.
- **Shuffle**: repeat modes work; shared seeded shuffle order in `music_q` is not implemented on any client.
- **Android background playback**: no `MediaSessionService` foreground service/media notification/lock-screen artwork; playback runs while the app process/room is active.
- **Rich covers / tint**: Android music library has embedded-art caching from previous work, but room-stage cover extraction from local files and the "Tint from cover" toggle are not implemented; Web/Windows room shows track text/cover button rather than extracted artwork.
- **Audio-focus loss overlay and Web autoplay "Tap to join playback" prompt**: not implemented as explicit overlays.
- **LRC timed highlighting/auto-scroll**: lyrics are shown scrollable, but timed line highlighting is not implemented.
- **Android TV mirror** opens system cast/settings and tracks external displays; it does not implement a proprietary in-app TV protocol. Web/Windows use browser/Chromium remote-pick where available and otherwise show instructions/fallback.
- **DS-10 full screenshot/UI polish pass** (all components, generated-artwork placeholders, all old hard-coded colours) is incomplete; existing Round 2 screens remain largely intact.
- **Android compile/tests** run in GitHub Actions (`verify.yml`); no local Gradle/JDK Android SDK on the writing device. Windows packaging and Electron tests need `npm install` on CI.
- **Real multi-device wall-clock/LAN testing** was not performed here; only automated unit/static tests and builds can be verified from this environment.
