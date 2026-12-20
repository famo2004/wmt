# DECISIONS — WMT UI/UX revision

- **D-01 Player host:** kept a single `WatchViewModel` hoisted in `AppRoot`; FULL uses `WatchScreen` PlayerView and MINI uses `MiniPlayer` PlayerView bound to the same ExoPlayer (no new dependency; Media3 reattaches surface without recreating the player). Audio/connection continue when minimized.
- **D-02 Chat UI:** removed the side drawer; adopted live overlay lane (no backgrounds, lower third, 3.5 s hold) plus full-screen Chat Hall on Back. Existing message model reused; no protocol change.
- **D-03 IME:** replaced custom keyboard with system IME (`adjustNothing` + `imePadding` on composer/Hall) per FND-6/FND-7. The earlier custom keyboard requirement was superseded by this spec.
- **D-04 Orientation:** removed portrait lock; manifest handles config changes so player/state survive rotation.
- **D-05 Home modes:** merged the two online cards into one Online mode with a compact "both have film · no data use" toggle; Wi-Fi mode has its own Host/Connect labels.
- **D-06 Settings:** moved language, update check, support and about into a Settings dialog on Home; bottom navigation reduced to Watch and Film picker. Update check still posts system notification; update badge dot shown on settings icon.
- **D-07 Picker links:** outbound link uses TMDB search page URL (no unlicensed download source); no new dependencies (posters remain bundled drawables).
- **D-08 Mini-player chrome:** video + sync dot + paused glyph + unread badge; position kept in memory (normalized clamping at layout bounds), TalkBack custom corner actions. No persisted position across app restarts.
- **D-09 Chat burst/rate:** local send limited to one message per ~450 ms; lane caps at 4 portrait / 3 landscape lines.
- **D-10 Support tab:** removed from bottom bar (HOME-6 optional adoption) and moved to Settings.
- **D-11 Security note (out of scope):** room-code-derived AES key remains unchanged as required; 40-bit code entropy documented in AUDIT as a future improvement.
- **D-12 Poster licensing:** existing bundled poster images from previous work kept; licensing should be reviewed before store distribution.

---

# Round 2 Decisions (2026-12-20)
- **10-track cap:** per room (`MAX_TRACKS=10`), 30 MB per file, 50 KB lyrics, 10 tracks shared via `music_list`.
- **Video root:** no flat All page; root = real first-level folders from `RELATIVE_PATH` (plus user-created folders). Flat discovery is search, which shows folder caption on each row.
- **Who controls music:** anyone in the room can play/pause/select/delete; existing room playback sync (`sync`/`tick`/`source`) broadcasts actions. Remote applied actions do not re-broadcast because they bypass local action handlers.
- **After delete:** removing the current track clears selection; playback stops until another track is chosen (safer than auto-playing a random next track).
- **Free upload host:** reuse `pomf2.lain.la` (already in all clients) because no S3/Cloudflare credentials or signer worker exist in the repo; limits validated client-side (count/type/size). A production deployment should replace it with a signed object store.
- **Lyrics:** global room lyrics attached to the room state (`lyrics` message + snapshot), normalized on paste (Arabic ي/ك to Persian, control chars removed, 50 KB cap). Per-track lyric storage is deferred.
- **Themes:** 6 selectable themes (3 dark, 3 light) + Auto (system), persisted; Web/Desktop use CSS custom properties from the same token palette; Android uses `WmtThemes`.
- **Web subtitles:** custom overlay renderer chosen over native `<track>` to guarantee RTL/Persian and SRT/CP1256 support; native embedded tracks remain a fallback.
- **Removed features:** alarm/friends and film picker were removed at the owner's explicit request (overrides older spec items that assumed they exist).
- **Pinterest references:** images were not added to the repo and the model cannot see images; palette extracted programmatically, behavior built from metadata and written spec.

---

# Round 3 Decisions (2026-12-20)

- **Master spec supersedes Round 2 UX specs** where they conflict (track sources, theme set, typing rule, TV mirror). Existing package, version `1.0.0`, signing identity and encrypted room protocol remain unchanged.
- **No mandatory server upload for music:** music rooms use direct HTTP(S) audio links or local "both have file" copies matched by metadata; the pomf2 film upload path is not used by room music. A future signed object-store worker remains deferred.
- **Shared JS core:** queue, fingerprint, link and sync rules live in `shared/wmt-core.js`, copied byte-identically to `web/core.js` and `desktop/renderer/core.js`; Android mirrors them in `MusicQueue.kt` / `SyncPolicy`. `scripts/check_shared.py` and `scripts/check_parity.py` guard copies and surfaces.
- **Single-writer queue:** the current playback master is the only writer of `music_q`; everyone else sends `music_req` and the master validates/broadcasts with monotonic `rev`. Legacy `music_list` is bridged as `replace_all`.
- **Typing rule:** music rooms never pause for typing; video rooms retain existing behavior.
- **Both-have-file matching:** normalized filename, size and duration fingerprint; Android auto-matches MediaStore audio and verifies user picks; Web/Windows verify picked files. Clients without a copy stay silent until they pick one (no upload/copy).
- **Links:** Web rejects `http://` with an HTTPS suggestion (PWA is HTTPS); Android/Windows allow HTTP(S) direct audio links.
- **Themes:** final six tokens are Logo Dark (default), Ember, Amber Dusk, Logo Light, Peach Blush, Mint Aqua. Android and Windows expose the six; Windows also exposes Auto; Web exposes only Logo Dark, Logo Light and Auto. Old saved theme IDs map to Logo Dark. Android has no Auto option per the final consolidated set.
- **Header fix:** Web and Windows move room header/status/connection-lost banner into normal flow above the stage so the banner appears below the header and never overlays the video.
- **TV cast affordance:** Android launches system cast/wireless display settings and tracks external displays; Web/Windows use Chromium remote playback when present, otherwise show guidance. No proprietary TV protocol is added.
- **Documented gaps:** readiness barrier, shared room shuffle, room background MediaSessionService, rich cover tint, LRC timed highlight and full DS-10 polish remain deferred and are listed in `AUDIT_R4.md`.

---

# Round 4 Decisions (2026-12-20)

- **Android local music notification:** implemented as a plain foreground `Service` owning ExoPlayer and a custom expandable `RemoteViews` notification, instead of a Media3 `MediaSessionService`/`MediaStyle` provider. This keeps the custom queue-list layout visible across Android versions; the trade-off is no MediaSession/lock-screen media card or Bluetooth media buttons. The unrequested room playback path is unchanged.
- **Playback semantics:** ExoPlayer owns queue order, repeat (`REPEAT_MODE_OFF/ALL/ONE`) and shuffle (`shuffleModeEnabled`), so notification and in-app controls stay in sync. Pausing keeps the foreground notification and controls reachable; Stop clears the queue, removes the notification and stops the service.
- **Notification queue window:** the expanded notification shows up to 4 nearby queue rows because of notification height limits; row tap jumps and plays, ±10 s buttons seek, and progress updates once per second while playing. A draggable seek bar and full-queue scrolling in the notification are deferred.
- **Notification tap:** opens `MainActivity` with `EXTRA_OPEN_MUSIC`, which switches to the Music tab even if another tab or room was open.
- **Language + scope:** notification strings follow the app's saved language and were added to all 32 language files plus Persian; this feature is Android-local-music only.
