# WMT platform parity

WMT ships three clients (Android, Web PWA, Windows Electron). Shared rules live in one canonical file, copied byte-for-byte where needed, and a static parity gate checks the inventory.

## Shared core

- Canonical: `shared/wmt-core.js`.
- Copies: `web/core.js`, `desktop/renderer/core.js`.
- `scripts/check_shared.py` fails if either copy differs from the canonical file.
- `shared/test-core.js` runs queue, fingerprint, link and sync vectors from `docs/sync-vectors.json`.
- Android's `util/MusicQueue.kt` and `SyncPolicy` in `util/TimeUtils.kt` mirror the same rules and are tested by `MusicQueueSyncTest.kt`.
- `C.nextIndex` (web/desktop) and `skipTrackWrapped` (Android) wrap manual previous/next at both queue edges.

## Current parity inventory

| Capability | Android | Web | Windows |
|---|---|---|---|
| Music-room add dialog (no film wording) | `MusicSourceDialog` | `#dialog-music` | `#dialog-music` |
| Direct audio links | Yes (HTTP/HTTPS) | Yes (HTTPS only; HTTP rejected with suggestion) | Yes (HTTP/HTTPS) |
| Both-have-file local copies | Picker + MediaStore auto-match | Local picker + fingerprint verify | Local picker + fingerprint verify |
| Queue reducer / single-writer requests | `MusicQueue.kt` | `core.js` | `core.js` |
| Playlist/queue removal is membership-only | `MediaPlaylistStore.removeTrack`; add songs inside a playlist | Queue `remove` only; no library file deletion | Queue `remove` only; no library file deletion |
| Local music background playback | Foreground service + expandable custom notification; `onTaskRemoved` keeps queue/notification; `MusicPlaybackStore` restores paused on reopen and sticky restart resumes when it was playing | N/A (no local music player) | N/A (no local music player) |
| Music-room lyrics removed | Hidden in music room; video-room lyrics and local manual lyrics stay | Hidden in music room; video-room lyrics stay | Hidden in music room; video-room lyrics stay |
| Typing never pauses music | Yes | Yes | Yes |
| Timestamped sync + echo/time clock | Yes | Yes | Yes |
| Video resume from last position | `VideoProgressStore` for local player and room host; host resumes and broadcasts the saved seek | `PROGRESS_STORE_KEY` in `localStorage`; host resumes and broadcasts | Same as Web (`PROGRESS_STORE_KEY`) |
| Single/multi video share | `FileProvider` content URI + `ACTION_SEND` / `ACTION_SEND_MULTIPLE`; rows + selection toolbar | N/A (no local video library) | N/A (no local video library) |
| Playback conflict prevention | Starting local video or room video/music calls `MusicPlaybackService.stopForOtherMedia` | One shared `<video>` pauses/replaces the previous source | One shared `<video>` pauses/replaces the previous source |
| Glass sort/dropdown menus | `GlassDropdownMenu` with theme border/divider | Theme-aware glass controls | Theme-aware glass controls |
| Bold subtitles | Explicit `VazirFamily` + bold weight for local and room cues | `vazirmatn_bold.ttf` registered at weight 800 + `.subtitle-overlay` font family | `vazirmatn_bold.ttf` at weight 800 + `.subtitle-overlay` font family |
| Horizontal swipe tabs + cover | `detectHorizontalDragGestures` on music/video sections and music cover | `bindTabSwipe` on main/drawer tabs + coverflow swipe | `bindTabSwipe` + coverflow swipe |
| Interaction animations | Tab color/scale, crossfade, cover drag/tilt, play/shuffle/repeat motion | Tab/button/glass transitions and coverflow motion | Same as Web |
| Film fullscreen focus mode | N/A | Fullscreen button hides all UI chrome and forces landscape; single click toggles all options; double-click seek removed; room scroll enabled | Same as Web |
| Glass dialogs + theme stroke | `GlassAlertDialog` wrapper for every Android dialog | `.modal-box`, `.panel`, `#music-sheet` frosted theme border | Same as Web |
| Glass notifications | Translucent glass, very thin faint theme bar (no logo), softer theme stroke | N/A (browser notifications) | N/A (OS notifications) |
| Sleep timer + screen awake | Timer icon (15/30/45/60 min + off) in local video and room; keep screen on while playing/buffering | Timer icon in room top bar; Screen Wake Lock while playing; local sleep-hold | Same as Web |
| Clean fullscreen stage | PiP/fullscreen room behavior preserved | Single click toggles chrome and fills 100vw×100vh at 16:9; subtitles stay visible | Same as Web |
| Web embedded subtitles | Android extracts embedded tracks natively | Direct URL/file extraction plus CORS+Range media proxy and capped full-download fallback; manual full scan for large files; no bot redirect | External SRT/VTT only |
| Typing indicator | Transparent glass pill with theme-colored stroke | Transparent glass pill with `--primary` stroke | Same as Web |
| Rejoin / late-join music sync | `state_req` asks host for queue + source + position; host restores current playing track | Same (`state_req` + `applyRoomPlayback`) | Same |
| Local music transfer to room | Android uploads selected local audio to server as a shared URL track (previous queue preserved) | Upload dialog adds shared server URLs | Same with desktop upload |
| Music-room layout | Portrait rails raised; live feed visible; chat aligned with emoji row; rotation lock + PiP outside app | Portrait rails above controls, landscape scroll, visible live feed/reactions | Mirrored Web layout |
| Room names + recent picker | Recent rooms split into Video/Music sections, custom `roomName` editable; transfer dialog lists recent rooms by media type | Recent rooms split into Video/Music sections with editable name | Recent rooms split into Video/Music sections with editable name |
| Local gallery grids | Music albums/artists, video playlists, root folders and subfolders exactly 2 per row using chunked rows | N/A (no local gallery) | N/A |
| Responsive rooms | Adaptive music coverflow/player pill, compact bottom controls, wrapping top overlay | Wrapping top bar, safe-area controls, narrow transport row, adaptive panels/music room | Same as Web |
| Settings text contrast | White on all themes except Yellow/Orange (black); recent-room rename pencil on Web/Windows | N/A | N/A |
| Upload behavior | New uploaded tracks are added without interrupting current playback; transfer button uses same upload path for the preselected file | Same (`hasCurrent` guard) | Same (`hasCurrent` guard) |
| Room music card delete | Delete button on every coverflow card | Queue row delete buttons | Queue row delete buttons |
| Attached-subtitle extraction | Android extracts embedded subtitle tracks from local/room files | Web/Windows: web extracts embedded text tracks, with full-file download fallback for download-only links/Range/CORS limits; no Telegram bot redirect | N/A |
| Auto-login without approval screens | Yes | Host auto-admits via `join_ok` | Host auto-admits via `join_ok` |
| Screen sharing | Preserved (`ScreenShareService.kt`) | Player share flow preserved | Player share flow preserved |
| Smart View / TV cast | `SmartViewCast.kt` (Presentation display + TV browser link with subtitles) | N/A | N/A |
| Subtitle delay / offset | Local video and room video offset controls (`sub_offset_ms` / subtitle delay dialog) | Offset controls + `subOffset` | Offset controls + `subOffset` |
| Room mini-player popup | Minimize room to floating/PiP player | `#web-mini-player` floating popup | `#web-mini-player` + Windows mini mode |
| Dedicated music-room retained topic | `sendRetainedMusic` publishes to `<topic>/m` | `sendMusicState` publishes to `<topic>/m` | `sendMusicState` publishes to `<topic>/m` |
| Themes | 7 color themes (Purple, Green, Orange, Pink, Blue, Yellow, Navy) | 7 color themes | 7 color themes + Dark/Light + Auto |
| Connection-lost status in flow | Existing status pills | In-flow banner below header | In-flow banner below header |
| Local music live notification | Foreground service + expandable custom notification | N/A | N/A |

## Static checks

`scripts/check_parity.py` checks shared copies, subtitle parser exports (`parseSRT`, `normalizeLyrics`), absence of decorative emoji in Web/Windows HTML, music-dialog presence, theme names, Android playback persistence/notification markers, `FileProvider`, video resume markers (`VideoProgressStore` / `PROGRESS_STORE_KEY`), swipe markers (`bindTabSwipe` / `detectHorizontalDragGestures`), subtitle delay markers, Smart View cast markers, mini-player markers, dedicated music-room topic markers, subtitle bold font wiring, removal of legacy mirroring/approval files, and video-room-only lyrics guards. CI runs it alongside `check_shared.py`, `check_contrast.py` and `check_translations.py`.

## Known differences

- Web/Windows cannot scan a device's audio library automatically; matching requires picking the local file. Android additionally auto-matches MediaStore metadata.
- Because the Web PWA is HTTPS, HTTP audio URLs are rejected there; native clients permit them.
- Android local Music tab playback is backed by a foreground service with a custom expandable notification (queue rows, ±10 s seek, shuffle, repeat off/all/one, play/pause, stop). It is not a `MediaStyle`/`MediaSession` notification (no lock-screen/system media card or Bluetooth media buttons). Web/Windows room playback requires the app to stay open and has no OS notification.
- Android keeps local music state in `MusicPlaybackStore`; a normal reopen restores the queue paused and only a system sticky restart (null intent) auto-resumes when the saved state says it was playing. Web/Windows room resume stores only the latest position per source in browser storage and never overrides a host sync seek on guests.
- Voice/typing indicators stay transparent with a theme-colored border on Web/Windows/Android so messages and controls never obscure the movie.
- Web/Windows have no local video library or OS-level video sharing UI; sharing controls are Android-only. Android also exposes an optional TV browser cast link on the same Wi-Fi; it is not available on Web/Windows.
- The old `TvMirror.kt` mirror helper is removed; Android now exposes the separate Smart View / TV Cast flow (`SmartViewCast.kt`) while screen sharing remains through the preserved screen-share service. Web/Windows do not have Android Smart View UI.
- Real-device service survival, notification behavior after swiping the app away, uploaded-cover playback and Bluetooth/lock-screen media controls need manual device testing (see the completion report).
