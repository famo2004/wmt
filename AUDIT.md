# AUDIT — WMT Android UI/UX revision

- **Stack:** Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3, Media3/ExoPlayer 1.5.1, minSdk 26, targetSdk 35, edge-to-edge enabled in `MainActivity`.
- **Room panel:** previously a right-side `DrawerPanel` overlay that shrank the film area (`contentW = fullW - sideDrawerW`) with Chat and People tabs; it was removed in favor of a live overlay lane + composer and a full-screen `ChatHall`. The film is always full-bleed (`WatchScreen` root `Box`).
- **Player/session:** `WatchViewModel` owns ExoPlayer, transport, sync, chat, reactions and screen share. It is now created and retained in `AppRoot` for the whole room session (not closed when minimizing) and renders via `PlayerView` in FULL (WatchScreen) or as a small draggable `MiniPlayer` overlay above all in-app screens.
- **Chat:** one source of truth `WatchUiState.messages`; overlay lane derives transient lines from newly received messages only (no history replay); Hall renders the full in-memory history.
- **Keyboard:** custom in-app keyboard removed; system IME is used (manifest `adjustNothing`, `imePadding` only on composer/Hall). Previously custom keyboard was implemented inside `ChatPanel`.
- **Orientation:** manifest had `screenOrientation="portrait"`; removed so sensor/system auto-rotate works. Configuration changes are handled by `configChanges` so the ViewModel/player survive rotation.
- **Modes:** online card and "both have film" were separate cards; now one segmented Online/Wi-Fi selector and a compact both-local toggle inside Online.
- **Home:** hero banner and three long cards removed; compact header, capability chips, name chip/input, one mode card with primary/secondary CTA above fold; language/update/support/about moved into a Settings dialog with update dot.
- **Picker:** genre rows now horizontally scrollable compact chips, results are compact rows (56x84 poster), long-press selects with haptics, detail sheet has Copy title and Open link (TMDB search URL, configurable in code), clipboard/haptics handled.
- **Local Wi-Fi chat:** LAN transport carries the same chat/sync messages; composer works in LAN rooms too.
- **Unchanged:** room encryption (AES-GCM with room code), MQTT relay, LAN HTTP video server, sync protocol, screen share, room code format, 8 participants, language persistence, update check.
- **Manifest:** `supportsPictureInPicture=true`, `resizeableActivity=true`, `enableOnBackInvokedCallback=true`, `windowSoftInputMode=adjustNothing`.

---

# Round 2 Audit (2026-12-20)

## Stack (verified in repo)
- **Android:** Kotlin, Jetpack Compose Material3, Media3 ExoPlayer, OkHttp; minSdk 26, targetSdk 35; package `com.famo2004.hampardeh`.
- **Web:** static PWA (vanilla JS/CSS/HTML), GitHub Pages; WebCrypto AES-GCM + MQTT over WSS (`broker.emqx.io`).
- **Windows:** Electron (`desktop/main.js`, renderer JS/CSS); same encrypted room protocol as Web.

## Reference acquisition
- `design/reference/` did not exist in the repo; the Pinterest images/videos were not added by the owner.
- Pin metadata was fetched: LiquidGlass UI (glassmorphism), Lens Player (liquid glass music player, waveform scrubbing, shuffle/repeat/volume), Y2K pastel palette. Visual details beyond metadata could not be inspected by the agent (no image input).
- Y2K pastel palette was extracted from the reference image with Pillow and stored in `design/tokens.json`; exact visual polish remains "waiting for references".

## Round 1 completeness
- Existing UI had custom Room UI, overlay chat composer, room tabs. The historical mini-player/Chat Hall described in Round 1 is not present in this repo snapshot (previous cleanup removed them); left as-is to avoid regressions.

## Gaps fixed in this round
- Web subtitles: native `<track>` + blob VTT path replaced with custom decoder/parser/renderer (`web/subtitles.js`) with UTF-8 + Windows-1256, SRT/VTT, custom overlay, offset/size/color/opacity/bold, tested with 5000 cues.
- Web home: decorative emoji removed, buttons 40-44 px, hover/focus, 2-column layout >= 720 px, theme selector, self-hosted Vazirmatn.
- Android video player: single tap hides all chrome, auto-hide 3.5 s, immersive system bars, subtitle slide animation, double-tap left/right/center with burst accumulation, horizontal drag applies on release, 8 dp slop + 24 dp edge bands.
- Android video library: root is 2-column folder boxes derived from MediaStore RELATIVE_PATH hierarchy (no flat All), breadcrumb + subfolder boxes, mosaic thumbnails, fallback gradient, send-to-room button 48 dp with haptic, cleaned titles, duration badge, global search with folder caption.
- Android music library: embedded cover cache (disk+memory, 512 px), titles/artists from MediaStore tags, cleaned filename fallback, no name field, labelled upload/add control, send icon beside heart.
- Themes: shared tokens in `design/tokens.json`, 3 dark + 3 light themes + Auto, contrast checker `scripts/check_contrast.py` added to CI.
- Android room music: multi-upload up to 10 tracks via free host `pomf2.lain.la`, per-room shared list (`music_list` + state snapshot), delete/replace, 30 MB cap, lyrics normalization (Arabic y/k to Persian, control chars stripped, 50 KB cap), cover-tap scrollable Vazirmatn lyrics.
- Removed alarm/friends and film picker from Android, Web, Windows as requested.

## Known gaps / deferred (honest report)
- Shared music sync uses the existing encrypted room `source`/`sync` protocol plus `music_list` snapshot; full `rev`-sequenced event schema, readiness dots, server-side signing worker, S3 storage and AES-GCM chunked file encryption are **not** implemented (pomf2 free host and room-code encryption remain). This is a deliberate deviation to avoid inventing credentials/infrastructure.
- Android music playback is not yet in a `MediaSessionService` foreground service; music continues while the room screen is open only.
- Full `MediaSession` lock-screen artwork and Web Audio equalizer/visualizer not implemented; Android equalizer already exists.
- Light themes: token contrast is AA and major screens use scheme colors, but some dark video/room overlay controls intentionally keep white text on dark scrims.
- Real-device and cross-platform music-room tests could not be run here; only automated CI (compile, JVM tests, emulator, web heavy tests, windows build) was run.
