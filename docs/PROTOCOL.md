# WMT Round 3 protocol notes

The encrypted JSON room transport is unchanged: AES-256-GCM with a key derived from the room code, carried over the existing MQTT broker (or the LAN transport on Android). Round 3 adds versioned music-room messages on top of that transport.

## Music queue v2 (single writer)

- The current master (`masterId()` / lowest client id, same election as playback sync) is the only writer of `music_q`.
- Other clients send `music_req { op, reqId, baseRev, ... }` with `op` in `add | remove | replace_all | move | set_current | set_repeat`.
- The master validates the request with the shared reducer (`shared/wmt-core.js`, `util/MusicQueue.kt`), increments `rev`, applies it atomically, and broadcasts:
  `music_q { rev, tracks, cur, repeat, reason, reqId, by }`.
- Receivers ignore `rev <= localRev`. The master caps the list at 10 tracks and 30 MB per track at commit time; rejected requests receive `music_nack { reqId, reason }` (`full`, `stale`, `invalid`, `duplicate`, `not_master`, ...).
- Online rooms publish retained music state on the dedicated `<topic>/m` subtopic (`sendMusicState` on Web/Windows, `sendRetainedMusic` on Android) while all clients still subscribe to both `<topic>` and `<topic>/m` for backwards compatibility. MQTT parsing on Android accepts multiple packets in one WebSocket frame.
- Duplicate requests are ignored by remembering recent `reqId`s. Stale `baseRev` values are rejected.
- Removing or replacing the current track stops playback on every client. Replacing the list pauses; the next selection starts playback.
- Late joiners receive `musicQ` and `musicLyrics` inside the existing targeted `state` reply.
- Legacy `music_list { tracks }` is converted to `replace_all` requests by the master. Old clients still receive a compatible list while legacy peers are present.
- `music_nack` is shown as one short localized line; it never blocks chat or playback.

## Source and lyrics rules

- `source` for music carries `trackId`. URL tracks carry `{ kind: "url", trackId, url, title }`; both-have-file tracks carry `{ kind: "both", trackId, title, fp: { name, size, durMs } }` and never carry a local or blob URL.
- Song lyrics are removed from music rooms on all clients: music rooms neither send nor display `lyrics` / `music_lyrics`, and playback of old messages is ignored and hidden in music rooms.
- Video rooms keep the legacy `lyrics { text, title }` flow. Android local music keeps manual lyrics on-device only (not room protocol).
- Text sent as video-room lyrics is sanitized (BOM stripped, line endings normalized, control characters removed, Arabic `ي`/`ك` normalized, 50 KB cap) and rendered with `textContent` / Compose `Text`.
- `music_ready { trackId }` is emitted when a local copy is bound; readiness barrier waits are not yet enforced everywhere (see `AUDIT_R4.md`).
- Manual next/previous wrap is a client-side concern: Web/Windows use `C.nextIndex`, Android uses `skipTrackWrapped`; no new room message is required.

## Local playback state (outside the room protocol)

- Android persists the last local-music queue, current index, position, shuffle, repeat and `wasPlaying` in `hampardeh_prefs` under `music_last_playback_v1` via `MusicPlaybackStore`. A normal app reopen restores paused; only a null-intent sticky service restart with `wasPlaying=true` auto-resumes.
- Room video playback starts from the beginning on all clients; saved device progress is not read or broadcast in rooms. Only the Android standalone local video player keeps `VideoProgressStore` progress. Choosing a URL, local copy, or uploading music leaves playback paused until the user presses Play.
- Subtitle delay/offset (`sub_offset_ms` / `subOffset`) is a client-side preview preference and is not sent as a room message; it can be adjusted independently per client during local or room playback.
- Android starts local video or room video/music after stopping the local music foreground service (`MusicPlaybackService.stopForOtherMedia`).

## Playback sync and clocks

- `sync` and `tick` now carry the sender timestamp `at`. Receivers convert it with the measured clock offset before seeking/rating (see `SYNC.md`).
- `time { echoTs, ts }` is answered to `hello.ts`; the sender estimates `remoteClock - localClock` from the round trip.
- In music rooms typing no longer pauses playback. Video rooms keep the existing pause-on-typing behavior.
- The master alone performs auto-advance on `ended`, using `repeat` (`0` off, `1` all, `2` one) and `MusicQueue.onTrackEnded`.

## Link and local-file rules

- Direct links must be HTTP(S) audio URLs. Web sends `validateLink(..., { web: true })`: plain HTTP is rejected with an HTTPS-upgrade suggestion because the PWA is served over HTTPS. Android and Windows allow HTTP(S) (LAN/local links are valid there).
- "Both have file" never uploads or copies a file. Each client selects its own local file; metadata (`normalized name`, size, duration) is exchanged for matching. Android auto-matches MediaStore audio and verifies user-picked copies; Web/Windows verify picked local files and play only on clients that have their own copy. Missing-copy clients stay silent until they pick a file.
- The old film-upload path (`pomf2.lain.la`) is not used by the music-room add dialog on any client.
