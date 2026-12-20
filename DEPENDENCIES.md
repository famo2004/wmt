
---

# Round 2 Dependencies (2026-12-20)
- No new shipped libraries were added.
- **Existing Android:** Jetpack Compose Material3, Media3 ExoPlayer 1.5.1, OkHttp 4.12.0, AndroidX Activity/Lifecycle/ProfileInstaller, JUnit 4.13.2 (tests only).
- **Cover loading:** implemented with platform `MediaMetadataRetriever`, `ContentResolver.loadThumbnail` (API 29+), `BitmapFactory` and `LruCache` + disk cache; no Coil dependency added.
- **Fonts:** Vazirmatn (SIL OFL 1.1) bundled on Android (`res/font`) and now self-hosted on Web (`web/assets/fonts/*.ttf`) and Windows (`desktop/renderer/fonts/*.ttf`). No Google Fonts CDN.
- **Web/Windows:** vanilla JS/CSS/HTML; Electron + `ws` + `hls.js` (already present); `web/subtitles.js` custom subtitle module (no external library).
- **Scripts:** `scripts/check_contrast.py` (stdlib only) added to CI.
