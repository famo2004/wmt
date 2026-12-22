# Changelog

## [Unreleased] - 2026-12-22 (Web English language)
- Added a Persian/English language selector in the Web header; all static and dynamic Web UI text, dialogs, room controls, subtitles panel, music room, toasts and confirmations switch between Persian (RTL) and English (LTR), with the choice saved in local storage and the i18n module cached for offline PWA use.

## [Unreleased] - 2026-12-22 (Remove broken delay and screen share, stabilize playback sync)
- Removed subtitle delay completely from Android, Web and Desktop (icons, dialogs, offset controls, persisted offset ignored and old pref cleared) after device crashes and broken subtitle rendering in Android rooms.
- Removed screen share completely from Android, Web and Desktop (menu/button entry points, remote-share viewer, capture plumbing, manifest service/permission) after it failed to work.
- Restored stable room sync: ticks only correct drift and never toggle play/pause; players no longer stamp roles into every packet or send live subtitle packets from playback callbacks; kept keep-screen-on at room root.
- Updated parity checks and docs.

## [Unreleased] - 2026-12-22 (Hardening subtitle delay, web/Android sync and shared web subtitles)
- Subtitle delay dialog now uses only simple +/- buttons (no text field, no slider, guarded formatting and callbacks) to avoid device crashes; cue parsing and room offset refresh are wrapped safely.
- Fixed root cause of web/Android playback stopping: every room message now carries host/guest role so master identity is known before sync/tick arrives; Web and Android masters accept guest control from the first packet, play/seek intent is repeated briefly against QoS-0 loss, and keep-screen-on is hoisted to the room root (no longer removed when controls auto-hide).
- When Android is playing embedded/external subtitles in a room, it now shares the active cue text live with peers; Web and Desktop show that cue overlay when they cannot extract subtitles from the link, so subtitles appear in web even on CORS/host-blocked links.

## [Unreleased] - 2026-12-22 (Subtitle delay icon, music room cleanup, music PiP and sync/subtitle fixes)
- Added a dedicated subtitle-delay button with a distinct shift icon: Android local video player top bar and Android video room corner; Web/Desktop video room corner. Opens a safe no-keyboard dialog with ±0.5/±1s buttons, reset and slider (no text input path that previously crashed devices); offset persists in `sub_offset_ms`.
- Music room cleanup (Android + Web/Desktop): removed the redundant bottom mini-track box and bottom equalizer icon; the equalizer animation remains on the active coverflow card. Remaining controls are arranged symmetrically around the central play button from center to both sides; Web/Desktop queue sheet removed from the bottom.
- Android music-room PiP now renders a clean horizontal mini-player card matching the in-app popup (cover, title/artist, prev/play/next) instead of scaling the full coverflow UI; PiP remote skip actions now skip tracks when leaving the app.
- Fixed Web subtitle visibility: native `<video>::cue` captions are no longer hidden (fixing HLS/native text tracks), embedded tracks are disabled when extracted subtitles are shown to avoid duplicates, HLS.js enables native subtitles/CEA-708, MP4 `stpp`/TTML and MKV trailing Tracks without SeekHead are parsed, and the Cloudflare media proxy has a fallback proxy chain and returns a clean 502 instead of a disturbed-stream error when every upstream fails.
- Fixed Web↔Android playback pausing: removed wall-clock-based tick targets that caused repeated seeks when device clocks differed, only accept sync from the room master (master still accepts guest control), suppress stale ticks shortly after local play/seek, and only broadcast resume progress when actually playing.
- Updated Web cache versions and parity checks.

## [Unreleased] - 2026-12-22 (Portrait video room rail alignment)
- In portrait video rooms on Android, Web and Desktop, the three quick words (Wow!, Wtf, Oh, shit) and the chat icon now sit in one horizontal row aligned with the emoji rail; compact sizes on narrow phones prevent overflow and overlap.

## [Unreleased] - 2026-12-22 (Sleep timer, wake lock, responsive rooms and subtitle proxy)
- Added a sleep-timer icon at the top of every video player/room with 15/30/45/60-minute options and Off: Android local player + room, Web and Windows room. Timer pauses playback locally (room master also broadcasts pause), and a local sleep-hold prevents remote ticks from resuming a device after the timer ends.
- Screen stays awake while video is playing or buffering on Android (`FLAG_KEEP_SCREEN_ON`) and in Web/Windows via Screen Wake Lock API with re-acquire on visibility change.
- Web subtitle extraction now routes through a CORS+Range Cloudflare media proxy (`proxy/worker.mjs`, deployed as `wmt-media-proxy`) with direct/local fallback; automatic full download is capped at 64 MB to avoid starving playback, with an explicit 700 MB full-scan button for large download-only links. HTTP-to-HTTPS video fallback and HLS errors also use the same proxy.
- Fixed Android↔Web sync stalls: Android now sends hello immediately on every link type, both clients only use timestamped master ticks after clock sync (fallback to simple latency target otherwise), Web keeps clock-sync state, Web avoids reloading the same source on duplicate source/state messages and avoids unnecessary seeks on join/state.
- Notifications no longer show the app logo; replaced with a thin very faint theme-colored bar and softer thinner theme border. Settings and theme dialogs use white text on all themes except Yellow/Orange (black).
- Responsive room polish across Web/Windows CSS and Android: wrapping top bar, safe-area bottom controls, compact transport row on narrow screens, adaptive chat/music panels, scaled coverflow/cover art, and no overlapping controls in portrait/landscape. Web/Windows recent-room rename now uses a pencil icon.

## [Unreleased] - 2026-12-21 (Glass notifications, no subtitle bot, Android room split and 2-column grids)
- Removed every subtitle-to-Telegram-bot redirect panel and its JS/CSS handlers from Web (the only client that had it); attached subtitles are now extracted directly, including a full-download fallback for download-only links or servers without Range/CORS support, and shown/played in the web overlay.
- Web/Windows clean fullscreen mode now expands the stage and video to the full viewport (`100vw × 100vh`, 16:9 contain) after a single click, with subtitles kept above the video and all top/status bars removed.
- Android recent rooms split into Video and Music sections like Web; Android local video playlists, root folders and subfolders use guaranteed two-per-row chunked rows (`chunked(2)` + weights) with one empty slot for odd rows.
- Android notifications (music, chat, member join/leave, update, screen share) are now translucent glass with a theme-colored stroke and the in-app colorful logo tinted with the current theme color; music notification theme reads `theme_id_v2`.
- Parity checks and docs updated for the removed bot redirect, fullscreen stage rules, Android splits/grids and glass notifications.

## [Unreleased] - 2026-12-21 (Navy theme and web film chrome fix)
- Added the very dark navy theme to Android, Web and Windows options: background `#0A192F`, surface `#0B1628`, surface variant `#12233D`, primary `#1D3557`, accent/border `#3A6A99`, and lifeless-white text `#E6E6E6` (variant `#D6DEE8`); WCAG AA contrast verified.
- Hidden the remaining top room bar (`.room-top`) and status row in Web/Windows film UI-hidden mode so one click hides every colored top strip and the next click restores them.

## [Unreleased] - 2026-12-21 (Room names, transfer flow, gallery grids and subtitle safety)
- Android local video resume fixed: the saved position is now passed as the player's start position before prepare (instead of a late seek after READY), and final progress writes use synchronous commit for Back/dispose/ended so reopening continues from the last stop point.
- Web/Windows film room fullscreen focus mode: pressing the enlarge/fullscreen button hides controls, rails, messages, typing and panels so only the film remains (subtitles stay visible) and forces landscape orientation (native orientation lock with rotated-screen fallback).
- Web/Windows film room click behavior: removed the double-click/double-tap ±10s seek; a single click on the picture toggles all UI chrome (options) on and off together, and hover no longer re-shows controls automatically. Web room screen now supports vertical scrolling on short viewports.
- Android subtitle settings crash mitigation: removed the new delay-control composable from both room and local-player subtitle dialogs (restoring the previously stable dialog content).
- Transfer from Android local music library now uses the room upload path for the already-selected audio, uploads it to the server as a shared URL track, preserves all previous queue tracks, and starts it only when the room has no current track. New uploads in an active room no longer interrupt the current playing track on Android/Web/Windows.
- Transfer dialog now lists recent rooms by media type with their custom names, and selecting the active minimized room uploads directly into it without recreating the room.
- Custom room names (`roomName`) added to recent rooms on Android, Web and Windows with edit UI; recent lists show name + code.
- Android music room: delete button on every coverflow card; rotation lock button in the music control bar; music room now enters system Picture-in-Picture when leaving the app or pressing PiP; portrait chat icon aligned with the emoji row.
- Music albums/artists now use a two-column gallery grid on Android; video playlists use the same two-column FlowRow placement as local folders.
- Web: unreadable attached subtitles on a linked video open a glass panel with instructions and a Telegram button that opens `@faamo_bot` with the extraction request and link; subtitle file/extracted display fallback retained.
- Web/Windows: transparent typing pill with theme-colored stroke, glass dialogs, visible music-room live feed/reactions, portrait rail raise, landscape music scrolling.

## [Unreleased] - 2026-12-21 (Web/Windows room polish, glass dialogs and music transfer fixes)
- Web music room: emoji/message rail moved above the timeline in portrait, landscape music panel is scrollable (including queue/add controls), live fading chat/reaction feed now sits above the panel (z-index fix), and emoji clicks are visible/sent again.
- All popup dialogs/modals now use glassmorphism with a visible theme-colored stroke: Android `GlassAlertDialog` wrapper applied to every dialog; Web/Windows `.modal-box`, `.panel`, `#music-sheet` updated with theme-gradient glass and border.
- Typing indicator on Android/Web/Windows changed from solid purple to a transparent glass pill with a theme-colored border so it does not block the movie.
- Rejoin/late-join music sync: Android/Web/Windows guests send `state_req` on connect/reconnect; hosts reply with queue, current source, position and playing state; Web/Windows defer seek/play until source metadata is ready and Android selects the current track.
- Android local music transfer to a room now uploads the selected audio to the server as a shared URL track (instead of a both-have-file entry), keeps previous queue tracks, and starts playback for everyone; uploads from the room start the first uploaded track for all peers.
- Web local/embedded/external subtitle display hardened: restored native cue visibility, added local-file extraction fallback on metadata, and forced overlay refresh after external subtitle selection.
- Android subtitle delay control simplified to remove the text field/keyboard path suspected of crashing when opening subtitle settings; delay is still adjustable with ± buttons and slider.
- Windows desktop received the mirrored Web music-room layout, live feed, glass modal, typing indicator and rejoin state-request changes.
- Local checks and GitHub Verify passed after fixes; Android and Windows release builds are rebuilt from the final commit.

## [Unreleased] - 2026-12-21 (Google AI Studio update review and fixes)
- Integrated the repository update from Google AI Studio: subtitle delay/offset controls across Android/Web/Windows, room mini-player popups, new rounded glass branding and six color themes, dedicated retained `<topic>/m` music-room subtopic, improved MQTT multi-packet parsing, server-side SSRF-safe media proxy for HLS/CORS-blocked links, Android MediaSession/custom notification updates with cover art and waveform, and Android Smart View / TV Cast.
- Fixed the Android compile failure in `HomeScreen.kt` (missing `sp` import).
- Restored the video-room-only lyrics behavior on Android/Web/Windows after the update accidentally moved lyrics to music rooms: music rooms hide/ignore lyrics again, video rooms keep the lyrics menu and overlay, and local manual music lyrics stay untouched.
- Updated parity docs/checks for the new theme set, Smart View cast, subtitle offset, mini-player, dedicated music-room topic and lyrics guards.
- Local Node/Python checks passed; GitHub Verify passed for `da6536b`; subsequent release and Windows builds are tracked in the completion report.

## [Unreleased] - 2026-12-21 (Playback persistence, playlist/share and parity round)
- Android local music: `MusicPlaybackService` is sticky, keeps the foreground notification when the task is removed, persists queue/index/position/shuffle/repeat in `MusicPlaybackStore`, restores paused on normal reopen, resumes on null-intent sticky restart only when the saved state was playing, and wraps manual next/previous with `skipTrackWrapped` in both UI and notification actions.
- Android playback conflicts: local video and room video/music call `MusicPlaybackService.stopForOtherMedia`; starting local video stops background music.
- Android music library: playlist removal is membership-only (`MediaPlaylistStore.removeTrack`), adding songs inside an opened playlist uses a multi-select picker, multi-select music works, deleting library music explicitly clears saved playback state, and the full player has cover swipe/drag animation, tab swipe/crossfade and animated shuffle/repeat/play controls.
- Android video library/player: FileProvider-backed single/multi share from rows and selection toolbar, `VideoProgressStore` resume across queue changes, bottom speed icon, wrapped local video previous/next, horizontal tab swipe, crossfaded tabs, tab color/scale animation and glass sort menu.
- Android room: host video progress resume with sync broadcast, music-room lyrics removed, explicit `VazirFamily` bold subtitle rendering, glass overflow menu and room video/music conflict shutdown.
- Web/Windows: video-room progress resume stored under `PROGRESS_STORE_KEY` (host-only resume, guests follow sync), safe horizontal tab swipe via `bindTabSwipe`, desktop coverflow swipe, hidden music-room lyrics, bold subtitle font face (`vazirmatn_bold.ttf` weight 800) and button/tab transitions; desktop music controls use SVG icons instead of literal glyphs.
- Docs and checks: refreshed `docs/PARITY.md`, `docs/PROTOCOL.md`, README and release notes; `scripts/check_parity.py` now gates persistence, resume, sharing, swipe, font, menu, mirror-removal and music-room-lyrics guards.
- Verification: local Node syntax/tests and Python shared/translation/contrast/parity checks passed; Android compile/test and real-device behavior are verified through GitHub Actions (still unverified manually).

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
