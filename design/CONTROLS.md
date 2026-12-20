# Control inventory (Pinterest references + requested behaviors)

The model could not view the Pinterest images directly (no image input); metadata was fetched and palette extracted. Controls below cover every control named in the reference metadata/description and the owner's feedback. Every implemented control works as listed.

| Control | Inferred function | Implementation | Library | Status |
|---|---|---|---|---|
| Play / Pause | toggle playback | GradientButton/glass play circle; double-tap center | Media3 ExoPlayer / HTML audio-video | Done |
| Previous / Next | change track | skip prev/next; prev restarts if >3 s | Media3 | Done |
| Waveform / seek bar | scrub track | Canvas waveform + transparent Slider overlay | Compose Canvas | Done |
| Shuffle | random order | local shuffle in solo player | Kotlin | Done |
| Repeat off/all/one | repeat mode | cycles off/one/all | Media3 | Done |
| Favorite heart | persist favorite + filter | JSON prefs + filter toggle | SharedPreferences | Done |
| Send to room | transfer track/video to room | icon beside heart; TransferDialog | room protocol | Done |
| Lyrics | show lyrics | cover tap toggles scrollable Vazirmatn lyrics + paste/file | Compose / DOM textContent | Done |
| Equalizer | audio bands | Android `audiofx.Equalizer` dialog | Android audiofx | Done (Android) |
| Sleep timer | pause after N min | 10/20/30/60 min timer | Coroutine | Done (Android) |
| Playback speed | pitch/speed | cycles 0.5x-3x in solo | Media3 | Done (Android, solo) |
| Volume | volume control | vertical swipe right half in local video player | AudioManager | Done |
| Brightness | brightness control | vertical swipe left half | Window attributes | Done |
| Queue list | view/select/delete queue | music library + room track list | Compose / DOM | Done |
| Cover -> Lyrics | flip/crossfade lyrics | tap cover toggles lyrics view | Compose / DOM | Done |
| More / overflow | settings/more | room more menu (existing) | Compose | Done (existing) |
| Theme selector | switch dark/light/auto | Settings dialog (Android) / header select (Web/Windows) | tokens.json | Done |
| Output device | audio route | uses system audio route (OS switcher) | OS | Deferred (system default) |
| Visualizer | animated bars | waveform is deterministic visual; real audio visualizer deferred (permission) | - | Deferred |
