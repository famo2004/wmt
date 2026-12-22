#!/usr/bin/env python3
"""Parity gate: checks that every Android / web / Windows client has the required feature surfaces.
This is a lightweight static inventory; runtime checks live in the unit/node test suites."""
import os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
errors = []


def read(rel):
    p = os.path.join(ROOT, rel)
    if not os.path.exists(p):
        errors.append('missing ' + rel)
        return ''
    return open(p, encoding='utf-8').read()


def must(rel, pattern, label):
    text = read(rel)
    if not re.search(pattern, text, re.S):
        errors.append(f'{rel}: missing {label}')


def must_not(rel, pattern, label):
    text = read(rel)
    if re.search(pattern, text, re.S):
        errors.append(f'{rel}: forbidden {label}')


for rel in ['web/core.js', 'desktop/renderer/core.js']:
    must(rel, r'reduceQueue', 'queue reducer')
for rel in ['web/subtitles.js', 'desktop/renderer/subtitles.js']:
    must(rel, r'parseSRT', 'shared subtitle parser')
    must(rel, r'normalizeLyrics', 'lyrics normalizer')

# No decorative emoji in web/desktop HTML controls (functional reaction icons are in JS/class names).
for rel in ['web/index.html', 'desktop/renderer/index.html']:
    text = read(rel)
    if re.search(r'[🎬💬🎵🕘➕📝📜✕▶⏸🎞️⏱️⛶⧉]', text):
        errors.append(rel + ': decorative emoji found')

# Music room must not fall back to video source/upload UI.
must('web/app.js', r"dialog-music-add|dialog-music", 'music-only dialog')
must('desktop/renderer/app.js', r"dialog-music-add|dialog-music", 'music-only dialog')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'MusicSourceDialog|MusicAddDialog', 'Android music-only dialog')

# Theme sets: 6 color themes on web & Android, 6 color themes + dark/light on desktop.
must('web/style.css', r'data-theme="purple"', 'Purple web theme')
must('web/style.css', r'data-theme="yellow"', 'Yellow web theme')
must('web/style.css', r'data-theme="navy"', 'Navy web theme')
must('desktop/renderer/style.css', r'data-theme="navy"', 'Navy desktop theme')
must('app/src/main/java/com/famo2004/hampardeh/ui/theme/Theme.kt', r'ThemeNavy', 'Android Navy theme')
must('design/tokens.json', r'"id": "navy"', 'Navy design tokens')
must('web/app.js', r"id:\s*'purple'", 'Purple default web theme')
must('desktop/renderer/style.css', r'data-theme="purple"', 'Purple desktop theme')
must('desktop/renderer/style.css', r'data-theme="yellow"', 'Yellow desktop theme')
must('desktop/renderer/app.js', r"id:\s*'purple'", 'desktop theme list')
must('app/src/main/java/com/famo2004/hampardeh/ui/theme/Theme.kt', r'Purple', 'Android Purple theme')
must('app/src/main/java/com/famo2004/hampardeh/ui/theme/Theme.kt', r'Yellow', 'Android Yellow theme')

# Android playback service, notification and persisted local-music state.
manifest = 'app/src/main/AndroidManifest.xml'
must(manifest, r'FOREGROUND_SERVICE_MEDIA_PLAYBACK', 'Android music notification permission')
must(manifest, r'MusicPlaybackService[\s\S]*?foregroundServiceType="mediaPlayback"', 'Android music playback service')
must(manifest, r'MusicPlaybackService[\s\S]*?stopWithTask="false"', 'Android music service survives task removal')
must(manifest, r'FileProvider', 'Android FileProvider for video sharing')
service = 'app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt'
must(service, r'ACTION_TOGGLE_SHUFFLE', 'Android notification shuffle')
must(service, r'ACTION_CYCLE_REPEAT', 'Android notification repeat')
must(service, r'ACTION_STOP', 'Android notification stop')
must(service, r'skipTrackWrapped', 'Android wrapped previous/next')
must(service, r'MusicPlaybackStore', 'Android saved playback queue')
must(service, r'onTaskRemoved', 'Android notification survives closing the app')
must(service, r'stopForOtherMedia', 'Android playback conflict prevention')
must('app/src/main/res/layout/notification_music_big.xml', r'notif_row_3', 'Android notification queue rows')

# Android local music and video UX parity.
music = 'app/src/main/java/com/famo2004/hampardeh/ui/music/MusicScreen.kt'
must(music, r'removeFromOpenedPlaylist', 'Android playlist membership-only removal')
must(music, r'playlistPickerId', 'Android add songs inside playlist')
must(music, r'GlassDropdownMenu', 'Android glass sort/row menus')
must(music, r'skipTrackWrapped', 'Android wrapped local music buttons')
must(music, r'detectHorizontalDragGestures', 'Android music tab/cover swipe')
must(music, r'MusicPlaybackStore\.clear', 'Android clear saved music only on deletion')
video = 'app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt'
must(video, r'FileProvider\.getUriForFile', 'Android single/multi video share')
must(video, r'ACTION_SEND_MULTIPLE', 'Android multi-video share')
must(video, r'Icons\.Rounded\.Speed', 'Android video bottom speed control')
must(video, r'GlassDropdownMenu', 'Android glass video sort menu')
must(video, r'detectHorizontalDragGestures', 'Android video tab swipe')
must(video, r'MusicPlaybackService\.stopForOtherMedia', 'Android video stops local music')
must(video, r'fontFamily = VazirFamily', 'Android bold subtitle font')
must(video, r'VideoProgressStore', 'Android video resume progress')

# Android room video resume and playback conflict handling.
watchvm = 'app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt'
must(watchvm, r'VideoProgressStore', 'Android room video resume store')
must(watchvm, r'stopForOtherMedia', 'Android room playback stops local music')
must(watchvm, r'saveVideoProgress', 'Android room video progress saving')
must(watchvm, r'resumeTargetMs', 'Android room video resume seek')
must(watchvm, r'if \(json\.has\("lyricsText"\) && !isMusicRoom\(\)\)', 'Android room lyrics stay video-only')
must(watchvm, r'if \(!isMusicRoom\(\) && _ui\.value\.lyricsText\.isNotEmpty\(\)\)', 'Android music room never sends lyrics')
must(watchvm, r'fun setLyrics[\s\S]*?if \(closed \|\| isMusicRoom\(\)\) return', 'Android lyrics only for video rooms')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'R\.string\.lyrics_pick', 'Android video-room lyrics menu')
watch = 'app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt'
must(watch, r'GlassDropdownMenu', 'Android glass room menu')
must(watch, r'fontFamily = VazirFamily', 'Android room bold subtitle font')
must(watch, r'vm\.config\.mediaKind != MediaKind\.MUSIC', 'Android room lyrics hidden in music rooms')

# Fullscreen film focus mode (web/desktop).
for rel in ['web/app.js','desktop/renderer/app.js']:
    must(rel, r'focusMode', 'fullscreen focus mode state')
    must(rel, r'force-landscape', 'forced landscape fullscreen fallback')
for rel in ['web/style.css','desktop/renderer/style.css']:
    must(rel, r'\.film-ui-hidden \.controls-layer', 'fullscreen hides UI chrome')

# No Telegram subtitle redirect in any client.
must_not('web/app.js', r'dialog-sub-help|subs-bot-help', 'web Telegram subtitle redirect')
must_not('web/index.html', r'dialog-sub-help|subs-bot-help', 'web Telegram subtitle redirect markup')
for rel in ['web/style.css','desktop/renderer/style.css']:
    must(rel, r'film-ui-hidden \.room-wrap', 'clean fullscreen stage')
must('app/src/main/java/com/famo2004/hampardeh/ui/home/HomeScreen.kt', r'RecentRoomSection', 'Android split recent rooms')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'rootFolders\.chunked\(2\)', 'Android 2-column video folders')

must('web/embedded-subs.js', r'downloadFullBlob', 'web embedded subtitle full-download fallback')
must('web/embedded-subs.js', r'reader\.kind = \'download\'', 'web embedded subtitle download reader')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'orderedPlaylists\.chunked\(2\)', 'Android 2-column video playlists')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'subFolders\.chunked\(2\)', 'Android 2-column video subfolders')
must('app/src/main/java/com/famo2004/hampardeh/ui/home/HomeScreen.kt', r'recentMusic\.isNotEmpty', 'Android recent video/music sections')
must('app/src/main/java/com/famo2004/hampardeh/notify/ChatNotifier.kt', r'R\.layout\.notification_glass', 'Android glass notification layout')
must_not('app/src/main/java/com/famo2004/hampardeh/notify/ChatNotifier.kt', r'notif_glass_logo|wmt_logo', 'Android notification has no logo')
must('app/src/main/java/com/famo2004/hampardeh/notify/ChatNotifier.kt', r'setBackgroundColor', 'Android notification faint bar')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt', r'prefs\.getInt\("theme_id_v2", 0\)', 'Android music notification theme v2 key')
must('app/src/main/java/com/famo2004/hampardeh/screenshare/ScreenShareService.kt', r'ChatNotifier\.glassNotification', 'Android screen-share glass notification')
must_not('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt', r'notif_big_logo|notif_small_icon|wmt_logo', 'Android music notification has no logo')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicPlaybackService.kt', r'R\.id\.notif_big_bar', 'Android music notification faint bar')
must('app/src/main/res/layout/notification_glass.xml', r'notif_glass_bg', 'Android glass notification background layer')

must('web/app.js', r'wmt-media-proxy\.ssosohmjpt509mj6ie5lzl\.workers\.dev', 'web Cloudflare media proxy')
must('web/app.js', r'subs-full-scan', 'web manual full subtitle scan')
must('web/index.html', r'id="subs-full-scan"', 'web full subtitle scan button')
must('web/app.js', r'clockSynced', 'web clock sync guard')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'hasClockSync', 'Android clock sync guard')
must('app/src/main/java/com/famo2004/hampardeh/ui/home/HomeScreen.kt', r'normalizeThemeIdForInk', 'Android settings ink colors')
must('web/app.js', r'room-rename-btn', 'web recent-room pencil icon')
for rel in ['web/style.css','desktop/renderer/style.css']:
    must(rel, r'Responsive room geometry', 'responsive room geometry')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicScreen.kt', r'coverSide', 'Android responsive full player cover')

must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'sleepEndMs', 'Android local video sleep timer')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'R\.string\.sleep_timer', 'Android local video sleep timer icon')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'KeepScreenOnWhile\(playing \|\|', 'Android local video keeps screen awake')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'onSetSleepTimer', 'Android room sleep timer UI')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'KeepScreenOnWhile\(ui\.isPlaying \|\|', 'Android room keeps screen awake')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'fun setSleepTimer', 'Android room sleep timer logic')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'sleepHold', 'Android room sleep hold')
for rel in ['web/app.js','desktop/renderer/app.js']:
    must(rel, r'function setSleepTimer', 'web/desktop sleep timer')
    must(rel, r'function syncWakeLock', 'web/desktop wake lock')
    must(rel, r'sleepHold', 'web/desktop sleep hold')
must('web/index.html', r'id="btn-sleep"', 'web sleep timer icon')
must('desktop/renderer/index.html', r'id="btn-sleep"', 'desktop sleep timer icon')

must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'val compactRails = maxWidth < 420\.dp', 'Android portrait rails compact')
for rel in ['web/style.css','desktop/renderer/style.css']:
    must(rel, r'Portrait video room: three quick words', 'portrait video rails one row')

must('app/src/main/java/com/famo2004/hampardeh/ui/components/SubtitleDelayDialog.kt', r'fun SubtitleDelayDialog', 'Android safe subtitle delay dialog')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'showDelayDialog', 'Android local video subtitle delay icon')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'showDelayDialog', 'Android room subtitle delay icon')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'MusicPipCard', 'Android music PiP card')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'symmetric around the central play button', 'Android music room centered controls')
for rel in ['web/app.js','desktop/renderer/app.js']:
    must(rel, r'btn-sub-delay', 'web/desktop subtitle delay corner button')
    must(rel, r'dialog-sub-delay', 'web/desktop subtitle delay dialog')
for rel in ['web/index.html','desktop/renderer/index.html']:
    must(rel, r'id="btn-sub-delay"', 'subtitle delay corner button markup')
    must(rel, r'id="dialog-sub-delay"', 'subtitle delay dialog markup')
for rel in ['web/style.css','desktop/renderer/style.css']:
    must(rel, r'remove extra bottom mini-track box', 'music room bottom mini box removed')
    must(rel, r'video::cue \{ color: #fff', 'native captions visible')
must('proxy/worker.mjs', r'FALLBACK_PROXIES', 'worker proxy fallback chain')
must('web/app.js', r'Simple latency compensation is immune to device clock skew', 'web sync ignores clock skew')

must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'shareCueIfChanged', 'Android shares live cue text')
must('web/app.js', r"case 'sub_live'", 'web shows shared live cue text')
must('web/app.js', r"obj.role = state.isHost \? 'host' : 'guest'", 'web role in every message')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'json\.put\("role", if \(isHost\) "host" else "guest"\)', 'Android role in every message')
must('app/src/main/java/com/famo2004/hampardeh/ui/components/SubtitleDelayDialog.kt', r'no Slider|TextButton', 'Android delay dialog button-only')

# Latest room/transfer/subtitle/PiP and gallery-layout guards.
must_not('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'SubtitleDelayControl\(', 'crash-prone delay control in local subtitle dialog')
must_not('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'SubtitleDelayControl\(', 'crash-prone delay control in room subtitle dialog')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'onDeleteMusic', 'Android room music card delete button')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'onToggleOrientationLock', 'Android music room rotation lock')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'val enterPipNow', 'Android music room PiP')
must('app/src/main/java/com/famo2004/hampardeh/ui/components/TransferDialog.kt', r'RoomHistory\.load', 'recent rooms in transfer dialog')
must('app/src/main/java/com/famo2004/hampardeh/data/RoomHistory.kt', r'roomName', 'Android custom room name')
must('app/src/main/java/com/famo2004/hampardeh/ui/home/HomeScreen.kt', r'setRoomName', 'Android rename room UI')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'fun transferLocalMusic', 'Android transfer upload helper')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'val hasCurrent = musicQueueState', 'Android upload keeps current music')
must('web/app.js', r'const hasCurrent = state\.musicTracks', 'web upload keeps current music')
must('desktop/renderer/app.js', r'const hasCurrent = state\.musicTracks', 'desktop upload keeps current music')
for rel in ['web/app.js','desktop/renderer/app.js']:
    must(rel, r'roomName', 'room custom name in recent list')
must('app/src/main/java/com/famo2004/hampardeh/ui/music/MusicScreen.kt', r'fun MusicGroupGrid', 'Android music albums two-column grid')

# Shared glass dialogs, typing indicator and music-room layout/resume guards.
must('app/src/main/java/com/famo2004/hampardeh/ui/components/WmtComponents.kt', r'fun GlassAlertDialog', 'Android glass dialog wrapper')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchScreen.kt', r'BorderStroke\(1\.2\.dp, MaterialTheme\.colorScheme\.primary\)', 'Android theme-stroked typing banner')
must('web/style.css', r'\.typing-banner \{[^}]*border:\s*1\.2px solid var\(--primary\)', 'web theme-stroked typing banner')
must('desktop/renderer/style.css', r'\.typing-banner \{[^}]*border:\s*1\.2px solid var\(--primary\)', 'desktop theme-stroked typing banner')
must('web/style.css', r'\.modal-box \{[^}]*border:\s*1\.4px solid', 'web glass dialog border')
must('desktop/renderer/style.css', r'\.modal-box \{[^}]*border:\s*1\.4px solid', 'desktop glass dialog border')
must('web/style.css', r'#screen-room\.music-room-active \.live-feed', 'web music-room live feed')
must('desktop/renderer/style.css', r'#screen-room\.music-room-active \.live-feed', 'desktop music-room live feed')
for rel in ['web/style.css', 'desktop/renderer/style.css']:
    must(rel, r'orientation: landscape\)[\s\S]*?music-room-active #music-panel\.music-panel[\s\S]*?overflow-y: auto', 'music-room landscape scroll')
for rel in ['web/app.js', 'desktop/renderer/app.js']:
    must(rel, r"case 'state_req': if \(state\.isHost", 'rejoin state request')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'pendingInitialMusicUpload[\s\S]*?uploadMusicBatchAndBroadcast', 'Android upload when transferring local music to room')
must('app/src/main/java/com/famo2004/hampardeh/ui/watch/WatchViewModel.kt', r'"state_req" -> if \(isHost\) sendStateTo\(from\)', 'Android rejoin state request')

# New Google AI Studio update surfaces: subtitle delay, Smart View cast, mini-player, dedicated /m topic.
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'subOffsetMs', 'Android subtitle offset')
must('web/app.js', r'subOffset', 'web subtitle offset')
must('desktop/renderer/app.js', r'subOffset', 'desktop subtitle offset')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/SmartViewCast.kt', r'class WmtTvPresentation|SmartViewCast', 'Android Smart View cast')
must('app/src/main/java/com/famo2004/hampardeh/ui/video/VideoPlayerScreen.kt', r'smart_view_title', 'Android Smart View dialog')
must('web/index.html', r'web-mini-player', 'web mini-player')
must('desktop/renderer/index.html', r'web-mini-player', 'desktop mini-player')
must('web/room.js', r"topic \+ '/m'", 'web dedicated music subtopic')
must('desktop/room.js', r"topic \+ '/m'", 'desktop dedicated music subtopic')
must('app/src/main/java/com/famo2004/hampardeh/net/OnlineLink.kt', r'sendRetainedMusic', 'Android dedicated music subtopic')

# Legacy mirror helper/approval screen stay removed; ScreenShareService and SmartViewCast are preserved.
if os.path.exists(os.path.join(ROOT, 'app/src/main/java/com/famo2004/hampardeh/ui/components/TvMirror.kt')):
    errors.append('TvMirror.kt should be removed')
if os.path.exists(os.path.join(ROOT, 'app/src/main/java/com/famo2004/hampardeh/ui/watch/WaitingApprovalScreen.kt')):
    errors.append('WaitingApprovalScreen.kt should be removed')
must('app/src/main/java/com/famo2004/hampardeh/screenshare/ScreenShareService.kt', r'class ScreenShareService', 'preserved ScreenShareService')

# Web / Windows parity: resume, swipe tabs, music-room lyrics hidden, subtitle font, swipe cover.
for rel, web_flag in [('web/app.js', 'web: true'), ('desktop/renderer/app.js', 'web: false')]:
    must(rel, r'PROGRESS_STORE_KEY', 'video resume progress key')
    must(rel, r'applyPendingVideoResume', 'video resume seek')
    must(rel, r'saveVideoProgressNow', 'video progress saving')
    must(rel, r'bindTabSwipe', 'horizontal tab swipe')
    must(rel, r'applyLyrics\(', 'video-room lyrics support')
    must(rel, r"if \(isMusicRoom\(\)\) \{ state\.lyricsText = '';", 'music room hides lyrics')
    must(rel, r"case 'lyrics': if \(!isMusicRoom\(\)\) applyLyrics", 'room lyrics ignored in music rooms')
    must(rel, r"btn-lyrics'\)\) .*?hidden', !!music\)", 'video-room lyrics button shown only in video rooms')
    must(rel, web_flag, 'shared core web/native validation mode')
    must(rel, r'skipMusic', 'wrapped music previous/next')
    must(rel, r'detectHorizontalDrag|bindCoverflowSwipe', 'cover horizontal swipe')
    must(rel, r'pointerdown', 'swipe pointer handling')

for rel, font_path in [('web/style.css', 'assets/fonts/vazirmatn_bold.ttf'), ('desktop/renderer/style.css', 'fonts/vazirmatn_bold.ttf')]:
    must(rel, r'font-weight: 800', 'bold subtitle font face')
    must(rel, r'\.subtitle-overlay \{[^}]*font-family:\s*"Vazirmatn"', 'subtitle font-family')
    must(rel, r'touch-action:\s*pan-y', 'safe horizontal swipe')

# Docs must describe the new parity behavior.
parity_doc = read('docs/PARITY.md')
for marker in ['MusicPlaybackStore', 'skipTrackWrapped', 'PROGRESS_STORE_KEY', 'bindTabSwipe', 'FileProvider', 'vazirmatn_bold.ttf']:
    if marker not in parity_doc:
        errors.append(f'docs/PARITY.md: missing {marker}')

if errors:
    print('\n'.join(errors[:80]))
    sys.exit(1)
print('parity checks passed')
