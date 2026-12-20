#!/usr/bin/env python3
"""Parity gate: checks that every Android / web / Windows client has the required feature surfaces.
This is a lightweight static inventory; runtime checks live in the unit/node test suites."""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
errors = []
def read(rel):
    p = os.path.join(ROOT, rel)
    if not os.path.exists(p):
        errors.append('missing ' + rel); return ''
    return open(p, encoding='utf-8').read()
def must(rel, pattern, label):
    text = read(rel)
    if not re.search(pattern, text, re.S): errors.append(f'{rel}: missing {label}')
def must_not(rel, pattern, label):
    text = read(rel)
    if re.search(pattern, text, re.S): errors.append(f'{rel}: forbidden {label}')

for rel in ['web/core.js', 'desktop/renderer/core.js']:
    must(rel, r'reduceQueue', 'queue reducer')
for rel in ['web/subtitles.js', 'desktop/renderer/subtitles.js']:
    must(rel, r'parseSRT', 'shared subtitle parser')
    must(rel, r'normalizeLyrics', 'lyrics normalizer')
# No decorative emoji in web/desktop HTML controls (only allowed functional places are verified by audit).
for rel in ['web/index.html', 'desktop/renderer/index.html']:
    text = read(rel)
    if re.search(r'[🎬💬🎵🕘➕📝📜✕▶⏸🎞️⏱️⛶⧉📜]', text):
        errors.append(rel + ': decorative emoji found')
# Music room must not fall back to video source/upload UI.
must('web/app.js', r"dialog-music-add|dialog-music", 'music-only dialog')
must('desktop/renderer/app.js', r"dialog-music-add|dialog-music", 'music-only dialog')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'MusicSourceDialog|MusicAddDialog', 'Android music-only dialog')
# Theme sets: 6 color themes + dark/light on web & desktop, 6 color themes on Android.
must('web/style.css', r'data-theme="purple"', 'Purple web theme')
must('web/style.css', r'data-theme="dark"', 'Dark web theme')
must('web/style.css', r'data-theme="light"', 'Light web theme')
must('web/app.js', r"id:\s*'purple'", 'Purple default web theme')
must('desktop/renderer/style.css', r'data-theme="purple"', 'Purple desktop theme')
must('desktop/renderer/style.css', r'data-theme="yellow"', 'Yellow desktop theme')
must('desktop/renderer/app.js', r"id:\s*'purple'", 'desktop theme list')
must('app/src/main/java/com/famo2004/hampardeh/ui/theme/Theme.kt', r'Purple', 'Android Purple theme')
must('app/src/main/java/com/famo2004/hampardeh/ui/theme/Theme.kt', r'Yellow', 'Android Yellow theme')
# TV mirror option on video and music screens.
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'Mirror|cast|wireless', 'Android video mirror')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicScreen.kt', r'Mirror|cast|wireless', 'Android music mirror')
must('app/src/main/AndroidManifest.xml', r'FOREGROUND_SERVICE_MEDIA_PLAYBACK', 'Android music notification permission')
must('app/src/main/AndroidManifest.xml', r'MusicPlaybackService[\s\S]*?foregroundServiceType="mediaPlayback"', 'Android music playback service')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt', r'ACTION_TOGGLE_SHUFFLE', 'Android notification shuffle')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt', r'ACTION_CYCLE_REPEAT', 'Android notification repeat')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt', r'ACTION_STOP', 'Android notification stop')
must('app/src/main/res/layout/notification_music_big.xml', r'notif_row_3', 'Android notification queue rows')
# Per-track lyrics + timestamped sync.
must('web/app.js', r'music_lyrics', 'web per-track lyrics')
must('desktop/renderer/app.js', r'music_lyrics', 'desktop per-track lyrics')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'music_lyrics', 'Android per-track lyrics')
must('app/src/main/java/com/famo2004/hampardeh/util/TimeUtils.kt', r'estimateClockOffset|tickTargetAt|clockOffset', 'Android clock offset')
if errors:
    print('\n'.join(errors[:60])); sys.exit(1)
print('parity checks passed')
