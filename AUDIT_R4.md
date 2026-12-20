# Round 3 audit (2026-12-20, updated for Android live music notification)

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

### Android local music live notification (addendum)
- Local Music tab playback now lives in `MusicPlaybackService`, a foreground `Service` (`foregroundServiceType="mediaPlayback"` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` + `WAKE_LOCK`) that owns one ExoPlayer shared with the Compose screen through a local binder. Playback continues when leaving the screen or backgrounding the app.
- The custom expandable `RemoteViews` notification (small + big layouts, light/dark colours) shows the current title/artist, queue position, live progress, previous/next, ±10 s rewind/forward, shuffle, repeat cycle (off → all → one), play/pause, stop and progress. The expanded queue shows up to 4 nearby tracks around the current item; tapping a row jumps to and plays that track. Previous/next and auto-advance use ExoPlayer repeat/shuffle semantics.
- Tapping the notification opens the app on the Music tab (`MainActivity.EXTRA_OPEN_MUSIC` → `openMusicSignal` → `openMusicSignal` in `AppRoot`).
- The notification is a plain custom foreground notification, not `MediaStyle`/`MediaSessionService`, so the custom queue view is kept across Android versions. Play/pause keeps the foreground notification (so controls stay reachable); Stop clears the ExoPlayer queue, removes the notification and stops the service; clearing/deleting the current track also removes it. A paused app swiped from recents stops and clears; playing continues in the background.
- Localization: 14 new notification strings translated into all 32 language files plus Persian manual strings (418 strings per language).

## Known gaps / not fully implemented

- **Readiness barrier (8 s "waiting for N" UI)**: Android sends/receives `music_ready` but clients do not yet delay play until all peers report ready or show a waiting-count chip; missing-copy clients simply stay silent.
- **Shuffle**: repeat modes work; the Android local Music tab now has ExoPlayer shuffle via the UI/notification. Shared seeded shuffle order in `music_q` is still not implemented on any client.
- **Android room / MediaSession background playback**: the local Music tab has the foreground service and custom expandable notification described above, but room (`WatchViewModel`/`WatchScreen`) playback still runs only while the app process/room is active. There is no `MediaSessionService`/`MediaSession`, lock-screen artwork or system media-player card, Bluetooth media-button integration, Android Auto, or seekbar dragging in the notification; seeking in the notification is limited to ±10 s buttons and queue rows. The expanded notification shows a 4-track window around the current track, not the full queue at once.
- **Rich covers / tint**: Android music library has embedded-art caching from previous work, but room-stage cover extraction from local files and the "Tint from cover" toggle are not implemented; Web/Windows room shows track text/cover button rather than extracted artwork.
- **Audio-focus loss overlay and Web autoplay "Tap to join playback" prompt**: not implemented as explicit overlays.
- **LRC timed highlighting/auto-scroll**: lyrics are shown scrollable, but timed line highlighting is not implemented.
- **Android TV mirror** opens system cast/settings and tracks external displays; it does not implement a proprietary in-app TV protocol. Web/Windows use browser/Chromium remote-pick where available and otherwise show instructions/fallback.
- **DS-10 full screenshot/UI polish pass** (all components, generated-artwork placeholders, all old hard-coded colours) is incomplete; existing Round 2 screens remain largely intact.
- **Android compile/tests** run in GitHub Actions (`verify.yml`); no local Gradle/JDK Android SDK on the writing device. Windows packaging and Electron tests need `npm install` on CI.
- **Real multi-device wall-clock/LAN testing** was not performed here; only automated unit/static tests and builds can be verified from this environment. The notification layout and foreground-service controls have not been manually exercised on a physical Android device in this environment.
