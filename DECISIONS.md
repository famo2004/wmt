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
