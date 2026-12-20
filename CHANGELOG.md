# Changelog

## [Unreleased] - 2026-12-20 (Android live music notification)
- Android local music now runs in a foreground playback service with an expandable live notification: nearby queue list with tap-to-jump, previous/next, ±10 seconds, shuffle, repeat off/all/one, play/pause, stop and a progress bar refreshed while playing.
- Tapping the notification opens the Music tab; added tracks keep the notification text localised to the app language.
- Scope: Android local Music tab only; no MediaSession/lock-screen or room background playback yet (see `AUDIT_R4.md`).
- Blue/purple theme with theme chooser, Video tab, Music tab with shared listening and lyrics, device media picker, rename library files.

## [1.0.0] - 2026-12-18
اولین انتشار عمومی تمیز WMT (Watch Movies Together) برای اندروید، ویندوز و وب.

### Features
- Online rooms for 2–8 people (AES-GCM encrypted, compatible across Android, Windows and Web), direct MP4/HLS links, local film library, both-have-the-film mode, host closes room for everyone, recent rooms.
- Upload film and get a direct link (pomf2.lain.la, up to 1 GB).
- Chat with top typing banner, typing pauses the film, quick text and emoji reactions on Android/Windows/Web, screen sharing on Android.
- Subtitles: embedded + external SRT/VTT, size, background colour/opacity, text colour, bold, more colours.
- Host approval + Snake waiting screen (Android), separate Watch / Film picker / Support tabs with back history.
- Film picker with genres, liked films and poster images for 60 titles.
- Update notifications with release date and direct download buttons (Android APK, Windows EXE, Web).
- 33 languages with RTL support, WMT brand icons and notification icon.

### Revised 1.0.0 fixes
- Slower Snake game with spaced D-pad; host approval + waiting screen on Web/Windows; Windows NSIS installer + smaller package; robust update check via `version.json` CDN manifest; Android Picture-in-Picture; rounded stroke-free custom subtitle overlay; Android in-app chat keyboard; Web/Windows screen sharing; smaller room controls; autumn 2026 cleanup.

## [1.0.0] - 2026-12-20 (Round 3)
- Music room: direct audio links and no-copy "both have file" matching, revisioned single-writer queue with `music_req`/`music_q`/`music_nack`, per-track lyrics with versioning, remove-current stop, master-only auto-advance and repeat, late-join snapshot.
- Shared core/tests: `shared/wmt-core.js` copied to Web/Desktop, Kotlin mirror, sync vectors, static parity/shared checks in CI.
- Timestamped `tick`/`sync` and `hello`/`time` clock offset estimation on all clients.
- Music rooms never pause on typing; Web rejects insecure HTTP audio links with an upgrade hint.
- Final themes: Logo Dark (default), Ember, Amber Dusk, Logo Light, Peach Blush, Mint Aqua on Android/Windows; Web exposes Logo Dark/Logo Light with Auto; old IDs migrate to Logo Dark.
- Web/Windows connection-lost banner moved below the header in flow; control emoji removed from HTML; cast affordance added.
- Android: persistable-URI added-audio list (no copy), TV mirror shortcut + screen-on-while-playing, video brightness init/restore, measured-controls subtitle offset, edge-band guard.
- Docs: `docs/PROTOCOL.md`, `docs/SYNC.md`, `docs/PARITY.md`, `AUDIT_R4.md`.
