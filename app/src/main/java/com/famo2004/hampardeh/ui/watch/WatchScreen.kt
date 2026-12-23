package com.famo2004.hampardeh.ui.watch

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.util.Rational
import android.net.Uri
import android.provider.OpenableColumns
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.ui.components.GlassAlertDialog
import com.famo2004.hampardeh.ui.components.InlineErrorNotice
import com.famo2004.hampardeh.ui.components.GlassDropdownDivider
import com.famo2004.hampardeh.ui.components.GlassDropdownMenu
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.KeepScreenOnWhile
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.theme.brandGradient
import com.famo2004.hampardeh.ui.theme.glassBorderColor
import com.famo2004.hampardeh.ui.theme.glassFillColor
import com.famo2004.hampardeh.ui.theme.themeGradient
import com.famo2004.hampardeh.ui.theme.themeBackgroundBrush
import com.famo2004.hampardeh.ui.theme.WmtWordmarkFont
import com.famo2004.hampardeh.util.formatTimeMs
import com.famo2004.hampardeh.util.parseTimestampToMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import com.famo2004.hampardeh.ui.theme.VazirFamily
import kotlin.math.roundToInt

private enum class GestureKind { Volume, Brightness, Seek }
private data class GestureHud(
    val kind: GestureKind,
    val value: Float = 0f,
    val text: String? = null,
    val subtext: String? = null,
    val positive: Boolean = true
)

// Unified floating feed item (chat message, quick text or emoji reaction) at the top of the film.
private data class LiveFeedItem(
    val key: String,
    val sender: String,
    val text: String,
    val emoji: String,
    val isReaction: Boolean
)

private fun pipPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
    val intent = Intent(context, com.famo2004.hampardeh.MainActivity::class.java).apply {
        this.action = action
        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    return PendingIntent.getActivity(
        context, requestCode, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun buildPipParams(context: Context, playing: Boolean): PictureInPictureParams {
    val builder = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
    if (Build.VERSION.SDK_INT >= 31) builder.setAutoEnterEnabled(true)
    val toggle = RemoteAction(
        AndroidIcon.createWithResource(context, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play),
        if (playing) "Pause" else "Play",
        if (playing) "Pause" else "Play",
        pipPendingIntent(context, 2, com.famo2004.hampardeh.MainActivity.ACTION_PIP_TOGGLE)
    )
    val back = RemoteAction(
        AndroidIcon.createWithResource(context, android.R.drawable.ic_media_rew),
        "Back 10s", "Back 10s",
        pipPendingIntent(context, 1, com.famo2004.hampardeh.MainActivity.ACTION_PIP_BACK)
    )
    val fwd = RemoteAction(
        AndroidIcon.createWithResource(context, android.R.drawable.ic_media_ff),
        "Forward 10s", "Forward 10s",
        pipPendingIntent(context, 3, com.famo2004.hampardeh.MainActivity.ACTION_PIP_FORWARD)
    )
    builder.setActions(listOf(back, toggle, fwd))
    return builder.build()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(vm: WatchViewModel, onMinimize: () -> Unit = {}, onLeave: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    val ui by vm.ui.collectAsStateWithLifecycle()
    KeepScreenOnWhile(ui.isPlaying || ui.isBuffering)
    var inPip by remember { mutableStateOf(false) }
    val playingForPip = androidx.compose.runtime.rememberUpdatedState(ui.isPlaying)
    val enterPipNow: () -> Boolean = {
        val mainAct = activity as? com.famo2004.hampardeh.MainActivity
        if (mainAct == null) false else runCatching {
            val params = buildPipParams(context, playingForPip.value)
            mainAct.setPictureInPictureParams(params)
            mainAct.enterPictureInPictureMode(params)
        }.isSuccess
    }
    DisposableEffect(activity) {
        val mainAct = activity as? com.famo2004.hampardeh.MainActivity
        if (mainAct != null) {
            mainAct.onPipChanged = { inPip = it }
            mainAct.onPipTogglePlay = { vm.togglePlay() }
            mainAct.onPipSkip = { delta -> if (vm.config.mediaKind == MediaKind.MUSIC) vm.skipMusic(if (delta < 0) -1 else 1) else vm.skipBy(delta) }
            mainAct.onUserLeave = {
                runCatching {
                    val params = buildPipParams(context, playingForPip.value)
                    mainAct.setPictureInPictureParams(params)
                    mainAct.enterPictureInPictureMode(params)
                }.isSuccess
            }
        }
        onDispose {
            if (mainAct != null) {
                mainAct.disablePipAutoEnter()
                mainAct.onPipChanged = null
                mainAct.onPipTogglePlay = null
                mainAct.onPipSkip = null
            }
        }
    }
    LaunchedEffect(ui.isPlaying, ui.hasSource, activity, vm.config.mediaKind) {
        val mainAct = activity as? com.famo2004.hampardeh.MainActivity ?: return@LaunchedEffect
        if (ui.hasSource || ui.musicTracks.isNotEmpty()) {
            runCatching { mainAct.setPictureInPictureParams(buildPipParams(context, ui.isPlaying)) }
        } else {
            mainAct.disablePipAutoEnter()
        }
    }
    val clipboard = LocalClipboardManager.current
    val mode = vm.config.mode
    val onlineMode = mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val isMusic = vm.config.mediaKind == MediaKind.MUSIC
    val pickerMime = if (isMusic) arrayOf("audio/*") else arrayOf("video/*")
    var controlsVisible by remember { mutableStateOf(!ui.hasSource) }
    var composerOpen by remember { mutableStateOf(false) }
    var composerFocused by remember { mutableStateOf(false) }
    var showPeople by remember { mutableStateOf(false) }
    var showDevicePicker by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LibraryFilm?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var orientationLocked by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var lastLocalSendAt by remember { mutableStateOf(0L) }
    var feed by remember { mutableStateOf(listOf<LiveFeedItem>()) }
    var laneSeenId by remember { mutableStateOf(ui.messages.lastOrNull()?.id ?: 0L) }
    var reactionSeenId by remember { mutableStateOf(ui.reactions.lastOrNull()?.id ?: 0L) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val composerFocus = remember { FocusRequester() }
    val emojiByKey = remember { WMT_REACTIONS.toMap() }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showTypingPauseConfirm by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pendingPickForLibrary by remember { mutableStateOf(false) }
    var moreExpanded by remember { mutableStateOf(false) }
    var hud by remember { mutableStateOf<GestureHud?>(null) }
    var brightnessValue by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(inPip) {
        if (inPip) controlsVisible = false
    }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    val openComposer: () -> Unit = {
        if (!composerOpen) {
            controlsVisible = false
            composerOpen = true
            vm.beginChatComposer()
        }
    }
    val closeComposer: () -> Unit = {
        if (composerOpen) {
            vm.stopTyping()
            composerOpen = false
            composerFocused = false
            keyboardController?.hide()
            focusManager.clearFocus()
            vm.endChatComposer()
        }
    }
    val updateDraft: (String) -> Unit = { next ->
        if (next.length <= 500) {
            draft = next
            if (next.isNotEmpty()) vm.notifyTyping() else vm.stopTyping()
        }
    }
    val sendDraft: () -> Unit = {
        val text = draft.trim()
        val now = SystemClock.elapsedRealtime()
        if (text.isNotEmpty() && now - lastLocalSendAt > 450) {
            lastLocalSendAt = now
            vm.sendChat(text.take(500))
            draft = ""
            vm.stopTyping()
            composerOpen = false
            composerFocused = false
            keyboardController?.hide()
            focusManager.clearFocus()
            vm.endChatComposer()
        }
    }
    LaunchedEffect(composerOpen) {
        if (composerOpen) {
            delay(90)
            runCatching { composerFocus.requestFocus() }
            keyboardController?.show()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (pendingPickForLibrary) {
                pendingPickForLibrary = false
                vm.addFilmToLibraryAndUse(uri)
            } else {
                vm.onLocalFilePicked(uri)
            }
        }
    }
    val launchFilePicker: () -> Unit = { picker.launch(pickerMime) }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "subtitle.srt"
            vm.addExternalSubtitle(uri, name)
        }
    }
    val musicBothPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            vm.addBothMusic(uris) { reason ->
                if (reason == "ok") toast(context.getString(R.string.music_added))
                else toast(musicReasonText(context, reason))
            }
        }
    }
    var bindTrackId by remember { mutableStateOf<String?>(null) }
    val musicBindPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val tid = bindTrackId
        bindTrackId = null
        if (uri != null && tid != null) {
            vm.bindMusicLocal(tid, uri) { reason ->
                if (reason == "ok") toast(context.getString(R.string.music_copy_ready))
                else toast(context.getString(if (reason == "mismatch") R.string.music_copy_mismatch else R.string.music_pick_copy))
            }
        }
    }

    val pickSource: () -> Unit = { showSourceDialog = true }
    val copyCode: () -> Unit = {
        clipboard.setText(AnnotatedString(RoomCodes.pretty(vm.config.roomCode)))
        toast(context.getString(R.string.watch_copied))
    }
    val copyText: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        toast(context.getString(R.string.watch_copied))
    }
    val shareCode: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.watch_share_text, RoomCodes.pretty(vm.config.roomCode)))
        }
        val chooser = Intent.createChooser(send, null)
        if (activity != null) {
            runCatching { activity.startActivity(chooser) }
        } else {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(chooser) }
        }
    }

    val toggleOrientationLock: () -> Unit = {
        val act = activity
        if (act != null) {
            if (orientationLocked) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                orientationLocked = false
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
                orientationLocked = true
            }
        }
    }
    // New messages and reactions join one floating feed at the top centre of the film.
    LaunchedEffect(ui.messages.map { it.id }) {
        val fresh = ui.messages.filter { it.id > laneSeenId }
        if (fresh.isNotEmpty()) {
            laneSeenId = fresh.last().id
            fresh.forEach { msg ->
                feed = (feed + LiveFeedItem("m${msg.id}", msg.senderName, msg.text, "", false)).takeLast(16)
            }
        }
    }
    LaunchedEffect(ui.reactions.map { it.id }) {
        val fresh = ui.reactions.filter { it.id > reactionSeenId }
        if (fresh.isNotEmpty()) {
            reactionSeenId = fresh.last().id
            fresh.forEach { r ->
                val emoji = emojiByKey[r.emojiKey] ?: ""
                if (emoji.isEmpty() && r.text.isEmpty()) return@forEach
                feed = (feed + LiveFeedItem("r${r.id}", r.senderName, r.text, emoji, true)).takeLast(16)
            }
        }
    }
    BackHandler(enabled = !inPip) {
        if (composerOpen) {
            closeComposer()
        } else if (controlsVisible) {
            controlsVisible = false
        } else {
            onLeave()
        }
    }
    LaunchedEffect(ui.roomClosed) {
        if (ui.roomClosed) {
            toast(context.getString(R.string.room_closed_text))
            delay(700)
            onLeave()
        }
    }
    LaunchedEffect(ui.kicked) {
        if (ui.kicked) {
            toast(context.getString(R.string.kicked_text))
            delay(700)
            onLeave()
        }
    }
    LaunchedEffect(ui.isPlaying, controlsVisible, composerOpen) {
        if (ui.hasSource && controlsVisible && !composerOpen) {
            delay(4000)
            controlsVisible = false
        }
    }
    LaunchedEffect(hud) {
        if (hud != null) {
            delay(1300)
            hud = null
        }
    }
    LaunchedEffect(ui.roomFull) {
        if (ui.roomFull) controlsVisible = true
    }
    DisposableEffect(Unit) {
        runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR }
        onDispose {
            val act = activity ?: return@onDispose
            runCatching {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val lp = act.window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                act.window.attributes = lp
            }
        }
    }

    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    var dragVolumeStart by remember { mutableStateOf(0) }
    var dragBrightnessStart by remember { mutableStateOf(0f) }
    val beginVertical: (Int) -> Unit = { zone ->
        if (zone == 2) {
            dragVolumeStart = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        } else if (zone == 1) {
            if (brightnessValue < 0f) {
                val sys = runCatching {
                    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
                }.getOrDefault(128) / 255f
                brightnessValue = sys.coerceIn(0.02f, 1f)
            }
            dragBrightnessStart = brightnessValue
        }
    }
    val applyVertical: (Int, Float) -> Unit = { zone, delta ->
        if (zone == 2) {
            val am = audioManager
            if (am != null) {
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val next = (dragVolumeStart + delta * max).roundToInt().coerceIn(0, max)
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
                hud = GestureHud(GestureKind.Volume, next.toFloat() / max.toFloat())
            }
        } else if (zone == 1) {
            val act = activity
            if (act != null) {
                val next = (dragBrightnessStart + delta).coerceIn(0.02f, 1f)
                brightnessValue = next
                runCatching {
                    val lp = act.window.attributes
                    lp.screenBrightness = next
                    act.window.attributes = lp
                }
                hud = GestureHud(GestureKind.Brightness, next)
            }
        }
    }

    val activeShare = ui.screenShare
    val splitPortraitChat = composerOpen && !isLandscape && !inPip
    val portraitRailBottom by animateDpAsState(
        targetValue = if (controlsVisible) 132.dp else 18.dp,
        label = "portraitRailBottom"
    )
    val portraitMusicRailBottom = 190.dp
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (isMusic || !ui.hasSource) Modifier.background(themeBackgroundBrush(1.15f))
                else Modifier.background(Color.Black)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (splitPortraitChat) Modifier.imePadding() else Modifier)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .then(
                        if (splitPortraitChat) Modifier.fillMaxWidth().weight(0.44f)
                        else Modifier.fillMaxSize()
                    )
                    .testTag(TestTags.WATCH_SCREEN)
            ) {
        val vidAspect = ui.videoAspect.takeIf { it > 0.1f }?.coerceIn(0.3f, 4f) ?: (16f / 9f)
        val boxAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else vidAspect
        val sideBar = if (boxAspect > vidAspect) ((maxWidth - maxHeight * vidAspect) / 2f).coerceAtLeast(0.dp) else 0.dp
        // 1. Main content
        when {
            inPip && isMusic -> MusicPipCard(ui = ui, vm = vm, modifier = Modifier.fillMaxSize())
            isMusic -> MusicStage(
                ui = ui,
                onAddMusic = { showSourceDialog = true },
                onPickCopy = { track -> bindTrackId = track.id; runCatching { musicBindPicker.launch(arrayOf("audio/*")) } },
                onPlayMusic = { vm.playMusicTrack(it) },
                onSeekTo = { vm.seekToPosition(it) },
                onPrev = { vm.skipMusic(-1) },
                onNext = { vm.skipMusic(1) },
                onTogglePlay = { vm.togglePlay() },
                onOpenPeople = { showPeople = true },
                onCopyCode = copyCode,
                onOpenMenu = { moreExpanded = true },
                onMinimize = { if (!enterPipNow()) onMinimize() },
                onLeave = onLeave,
                onCloseRoom = vm::closeRoomForAll,
                onDeleteMusic = { vm.removeMusicTrack(it) },
                orientationLocked = orientationLocked,
                onToggleOrientationLock = toggleOrientationLock,
                isHost = vm.isHost,
                modifier = Modifier.fillMaxSize()
            )
            activeShare != null && ui.jpegShare != null -> Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Image(
                    bitmap = ui.jpegShare!!.asImageBitmap(),
                    contentDescription = stringResource(R.string.share_screen),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp)
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ScreenShare, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.share_screen_active_by, activeShare.senderName), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
            activeShare != null -> RemoteScreenLayer(vm, activeShare, Modifier.fillMaxSize())
            ui.hasSource -> AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = vm.player
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { pv ->
                    // Subtitle text is drawn by our own rounded, stroke-free Compose overlay (using onCues).
                    val sv = pv.subtitleView
                    if (sv != null) sv.visibility = android.view.View.GONE
                },
                modifier = Modifier.fillMaxSize()
            )
            else -> EmptyRoomLayer(ui, vm, pickSource, copyCode, shareCode, copyText, Modifier.fillMaxSize())
        }

        // 2. Player error card
        if (ui.hasSource && ui.playbackError && activeShare == null) {
            Surface(
                color = Color.Black.copy(alpha = 0.86f),
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.Center).padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(30.dp))
                    Text(
                        text = stringResource(R.string.watch_error_playback),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.watch_error_playback_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                    if (ui.playbackErrorDetail.isNotBlank()) {
                        Text(
                            text = ui.playbackErrorDetail,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.55f),
                            textAlign = TextAlign.Center
                        )
                    }
                    TextButton(
                        onClick = vm::retryPlayback,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                    ) {
                        Text(stringResource(R.string.watch_retry_playback))
                    }
                }
            }
        }

        // 3. Gesture layer over the film
        if (!inPip && ui.hasSource && activeShare == null && !isMusic) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .videoGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTapLeft = { vm.skipBy(-10_000L) },
                        onDoubleTapRight = { vm.skipBy(10_000L) },
                        onVerticalStart = beginVertical,
                        onVerticalDrag = applyVertical,
                        onSeekStart = { vm.player.currentPosition.coerceAtLeast(0L) },
                        onSeekDrag = { startPos, fraction ->
                            val dur = ui.durationMs.coerceAtLeast(0L)
                            val windowMs = if (dur > 0) (dur * 0.25f).coerceIn(60_000f, 300_000f) else 120_000f
                            var target = startPos + (fraction * windowMs).toLong()
                            target = if (dur > 0) target.coerceIn(0L, dur) else target.coerceAtLeast(0L)
                            val delta = target - startPos
                            hud = GestureHud(
                                kind = GestureKind.Seek,
                                text = formatTimeMs(target),
                                subtext = (if (delta >= 0) "+" else "-") + formatTimeMs(kotlin.math.abs(delta)),
                                positive = delta >= 0
                            )
                            target
                        },
                        onSeekEnd = { target -> vm.seekToPosition(target) }
                    )
            )
        }

        // 3b. Custom subtitle overlay: rounded corners, no stroke, opacity only on background.
        if (!inPip && !isMusic && ui.hasSource && activeShare == null && ui.cueText.isNotBlank() && !ui.subtitlesOff) {
            val baseBg = ui.subtitleBgArgb
            val baseAlpha = android.graphics.Color.alpha(baseBg)
            val finalAlpha = ((baseAlpha / 255f) * ui.subtitleOpacity * 255f).toInt().coerceIn(0, 255)
            val bgColor = android.graphics.Color.argb(
                finalAlpha,
                android.graphics.Color.red(baseBg),
                android.graphics.Color.green(baseBg),
                android.graphics.Color.blue(baseBg)
            )
            val subLineHeight = (ui.subtitleSizeSp * ui.subtitleLineSpacing).sp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(
                        bottom = when {
                            splitPortraitChat -> 16.dp
                            controlsVisible -> 112.dp
                            else -> 44.dp
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(bgColor)
                ) {
                    val subWeight = if (ui.subtitleBold) FontWeight.Bold else FontWeight.Normal
                    Text(
                        text = ui.cueText,
                        color = Color(ui.subtitleTextArgb),
                        fontSize = ui.subtitleSizeSp.sp,
                        lineHeight = subLineHeight,
                        fontWeight = subWeight,
                        fontFamily = VazirFamily,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = VazirFamily,
                            fontWeight = subWeight,
                            fontSize = ui.subtitleSizeSp.sp,
                            lineHeight = subLineHeight
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3c. Live feed at the top centre (opposite the subtitles): sender + message/emoji, very transparent bg.
        if (!inPip && activeShare == null && feed.isNotEmpty()) {
            LiveFeedLane(
                items = feed,
                onExpired = { key -> feed = feed.filterNot { it.key == key } },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(
                        top = if (controlsVisible && !splitPortraitChat) 58.dp else 12.dp,
                        start = 24.dp,
                        end = 24.dp
                    )
                    .fillMaxWidth(0.82f)
            )
        }

        // 4. Top overlay (always visible in music rooms; revealed by tap in video rooms)
        FadeVisibility(
            visible = !inPip && (controlsVisible || activeShare != null || !ui.hasSource || isMusic),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TopOverlay(
                ui = ui,
                vm = vm,
                moreExpanded = moreExpanded,
                onMoreExpandedChange = { moreExpanded = it },
                onBack = onLeave,
                onOpenPeople = { showPeople = true },
                onCopyCode = copyCode,
                onCopyText = copyText,
                onPickSource = pickSource,
                onJumpTime = { showTimeDialog = true },
                onOpenSubtitles = { showSubtitleDialog = true },
                onToggleTypingPause = {
                    if (ui.typingNoPause) vm.setTypingNoPause(false) else showTypingPauseConfirm = true
                },
                onRetryConnection = vm::retryConnection,
                onMinimize = { if (isMusic) { if (!enterPipNow()) onMinimize() } else onMinimize() },
                onCloseRoom = vm::closeRoomForAll,
                onLeave = onLeave,
                sleepTimerEndMs = ui.sleepTimerEndMs,
                onSetSleepTimer = vm::setSleepTimer
            )
        }

        // 5. Bottom playback controls (video rooms only — music room has its own single seek bar)
        FadeVisibility(
            visible = !inPip && !isMusic && !splitPortraitChat && (controlsVisible || !ui.hasSource),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isMusic && ui.hasSource && activeShare == null) {
                    BottomControls(
                        ui = ui,
                        onToggle = vm::togglePlay,
                        onSeek = vm::seekToPosition,
                        onSkip = vm::skipBy,
                        onJumpTime = { showTimeDialog = true },
                        orientationLocked = orientationLocked,
                        onToggleOrientationLock = toggleOrientationLock,
                        onMinimize = onMinimize
                    )
                }
            }
        }

        // 5b. Reaction & chat shortcuts: always visible in both film and music rooms.
        if (!inPip && activeShare == null && !splitPortraitChat && !composerOpen) {
            if (isLandscape) {
                val emojiPad = if (sideBar >= 32.dp) ((sideBar - 32.dp) / 2f).coerceAtLeast(0.dp) else 2.dp
                val wordPad = if (sideBar >= 62.dp) ((sideBar - 62.dp) / 2f).coerceAtLeast(0.dp) else 2.dp
                if (!isMusic) {
                    WordChatRail(
                        vertical = true,
                        unread = ui.unreadCount,
                        onOpenChat = openComposer,
                        onWord = { text -> vm.sendTextReaction(text) },
                        modifier = Modifier.align(AbsoluteAlignment.CenterRight).padding(end = wordPad)
                    )
                } else {
                    com.famo2004.hampardeh.ui.components.GlassIconButton(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.drawer_chat),
                        onClick = openComposer,
                        size = 44.dp,
                        corner = 14.dp,
                        modifier = Modifier.align(AbsoluteAlignment.BottomRight).padding(end = 14.dp, bottom = if (maxWidth < 640.dp) 92.dp else 18.dp)
                    )
                }
                EmojiRail(
                    vertical = true,
                    onEmoji = { key -> vm.sendReaction(key) },
                    modifier = Modifier.align(AbsoluteAlignment.CenterLeft).padding(start = emojiPad)
                )
            } else {
                if (!isMusic) {
                    val compactRails = maxWidth < 420.dp
                    WordChatRail(
                        vertical = false,
                        compact = compactRails,
                        unread = ui.unreadCount,
                        onOpenChat = openComposer,
                        onWord = { text -> vm.sendTextReaction(text) },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = portraitRailBottom)
                    )
                    EmojiRail(
                        vertical = false,
                        compact = compactRails,
                        onEmoji = { key -> vm.sendReaction(key) },
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = portraitRailBottom)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 14.dp, bottom = portraitMusicRailBottom),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        EmojiRail(vertical = false, onEmoji = { key -> vm.sendReaction(key) }, modifier = Modifier)
                        com.famo2004.hampardeh.ui.components.GlassIconButton(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = stringResource(R.string.drawer_chat),
                            onClick = openComposer,
                            size = 38.dp,
                            corner = 13.dp
                        )
                    }
                }
            }
        }

        // 6. Gesture HUD
        if (!inPip) hud?.let {
            GestureHudView(it, Modifier.align(Alignment.Center))
        }

            }

            // Portrait: when composing, the video shrinks up and the lower half becomes the chat panel.
            if (splitPortraitChat) {
                ChatSplitPanel(
                    ui = ui,
                    draft = draft,
                    onDraftChange = updateDraft,
                    onSend = sendDraft,
                    onClose = closeComposer,
                    focusRequester = composerFocus,
                    onFocusChanged = { composerFocused = it },
                    modifier = Modifier.fillMaxWidth().weight(0.56f)
                )
            }
        }

        // Landscape: chat history and composer on the right side, lifted above the system keyboard.
        if (!inPip && isLandscape && composerOpen && !splitPortraitChat) {
            val historyMax = (configuration.screenHeightDp * 0.18f).coerceIn(56f, 100f).dp
            ChatLandscapePanel(
                ui = ui,
                draft = draft,
                onDraftChange = updateDraft,
                onSend = sendDraft,
                onClose = closeComposer,
                focusRequester = composerFocus,
                onFocusChanged = { composerFocused = it },
                maxHistoryHeight = historyMax,
                modifier = Modifier
                    .align(AbsoluteAlignment.BottomRight)
                    .imePadding()
                    .padding(end = 10.dp, bottom = 14.dp)
                    .widthIn(min = 270.dp, max = 360.dp)
            )
        }

        // 6b. Prominent typing banner at the top (visible even when controls/chat are closed)
        AnimatedVisibility(
            visible = !inPip && ui.typingNames.isNotEmpty(),
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 12.dp, end = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.18f),
                contentColor = Color.White,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.drawer_typing, ui.typingNames.joinToString("، ")),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 8. Room-full dialog
        if (ui.roomFull) {
            GlassAlertDialog(
                onDismissRequest = onLeave,
                shape = MaterialTheme.shapes.large,
                title = { Text(stringResource(R.string.room_full_title)) },
                text = { Text(stringResource(R.string.room_full_text)) },
                confirmButton = {
                    TextButton(onClick = onLeave) { Text(stringResource(R.string.room_full_ok)) }
                }
            )
        }

        if (showTypingPauseConfirm) {
            GlassAlertDialog(
                onDismissRequest = { showTypingPauseConfirm = false },
                shape = MaterialTheme.shapes.large,
                title = { Text(stringResource(R.string.typing_pause_title)) },
                text = { Text(stringResource(R.string.typing_pause_confirm)) },
                confirmButton = {
                    TextButton(onClick = {
                        showTypingPauseConfirm = false
                        vm.setTypingNoPause(true)
                    }) { Text(stringResource(R.string.typing_pause_yes)) }
                },
                dismissButton = {
                    TextButton(onClick = { showTypingPauseConfirm = false }) {
                        Text(stringResource(R.string.typing_pause_no))
                    }
                }
            )
        }
    }

    if (showSourceDialog) {
        if (isMusic) {
            MusicSourceDialog(
                vm = vm,
                onDismiss = { showSourceDialog = false },
                onPickBoth = {
                    showSourceDialog = false
                    runCatching { musicBothPicker.launch(arrayOf("audio/*")) }
                }
            )
        } else {
            SourceDialog(
                ui = ui,
                mode = mode,
                onDismiss = { showSourceDialog = false },
                onPickUrl = {
                    showSourceDialog = false
                    showUrlDialog = true
                },
                onAddToLibrary = {
                    showSourceDialog = false
                    pendingPickForLibrary = true
                    picker.launch(pickerMime)
                },
                onUseLibrary = { film ->
                    showSourceDialog = false
                    vm.useLibraryFilm(film)
                },
                onDeleteLibrary = { film -> vm.deleteLibraryFilm(film) },
                onRenameLibrary = { film ->
                    renameTarget = film
                    renameDraft = film.name
                },
                onPickDeviceMedia = {
                    showSourceDialog = false
                    showDevicePicker = true
                },
                isMusic = false
            )
        }
    }
    if (showSubtitleDialog) {
        SubtitleDialog(
            ui = ui,
            hasSource = ui.hasSource,
            onDismiss = { showSubtitleDialog = false },
            onOff = vm::turnSubtitlesOff,
            onAuto = vm::enableSubtitlesAuto,
            onSelect = { idx -> vm.selectSubtitleTrack(idx) },
            onAddFile = { subtitlePicker.launch(arrayOf("*/*")) },
            onRemoveExternal = vm::removeExternalSubtitle,
            onSetSize = vm::setSubtitleSize,
            onSetLine = vm::setSubtitleLineSpacing,
            onSetBg = vm::setSubtitleBg,
            onSetOpacity = vm::setSubtitleOpacity,
            onSetTextColor = vm::setSubtitleTextColor,
            onSetBold = vm::setSubtitleBold
        )
    }
    ui.remoteBothPromptTitle?.let { title ->
        GlassAlertDialog(
            onDismissRequest = { vm.dismissRemoteBothPrompt() },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.both_remote_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.both_remote_desc),
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.dismissRemoteBothPrompt()
                    pendingPickForLibrary = false
                    runCatching { picker.launch(pickerMime) }
                }) { Text(stringResource(R.string.both_remote_pick), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissRemoteBothPrompt() }) {
                    Text(stringResource(R.string.dlg_cancel), color = Color.White.copy(alpha = 0.85f))
                }
            }
        )
    }

    if (showUrlDialog) {
        UrlDialog(
            onDismiss = { showUrlDialog = false },
            onConfirm = { url ->
                showUrlDialog = false
                vm.setUrlSource(url)
            }
        )
    }
    if (showTimeDialog) {
        TimeJumpDialog(
            durationMs = ui.durationMs,
            onDismiss = { showTimeDialog = false },
            onJump = { ms ->
                showTimeDialog = false
                vm.seekToPosition(ms)
            }
        )
    }
    if (showPeople) {
        ModalBottomSheet(onDismissRequest = { showPeople = false }) {
            MembersSheetContent(ui = ui, vm = vm, onClose = { showPeople = false })
        }
    }
    if (showDevicePicker) {
        DeviceMediaDialog(
            isMusic = isMusic,
            onDismiss = { showDevicePicker = false },
            onPick = { uri ->
                showDevicePicker = false
                vm.onLocalFilePicked(uri)
            }
        )
    }
    renameTarget?.let { target ->
        GlassAlertDialog(
            onDismissRequest = { renameTarget = null },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.rename_title)) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(120) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.rename_hint)) },
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = renameDraft.trim()
                    if (name.isNotEmpty()) vm.renameLibraryFilm(target, name)
                    renameTarget = null
                }) { Text(stringResource(R.string.watch_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel)) }
            }
        )
    }
}

private fun musicReasonText(context: Context, reason: String): String = when (reason) {
    "full" -> context.getString(R.string.music_limit)
    "duplicate" -> context.getString(R.string.music_duplicate)
    "invalid", "https", "scheme", "too_large" -> context.getString(R.string.music_link_invalid)
    "stale" -> context.getString(R.string.music_queue_conflict)
    "mismatch" -> context.getString(R.string.music_copy_mismatch)
    else -> context.getString(R.string.music_queue_failed)
}

@Composable
private fun MusicStage(
    ui: WatchUiState,
    onAddMusic: () -> Unit,
    onPickCopy: (MusicTrackUi) -> Unit,
    onPlayMusic: (MusicTrackUi) -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTogglePlay: () -> Unit,
    onOpenPeople: () -> Unit,
    onCopyCode: () -> Unit,
    onOpenMenu: () -> Unit,
    onMinimize: () -> Unit,
    onLeave: () -> Unit,
    onCloseRoom: () -> Unit,
    onDeleteMusic: (String) -> Unit,
    orientationLocked: Boolean,
    onToggleOrientationLock: () -> Unit,
    isHost: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColor = MaterialTheme.colorScheme.primary
    val tracks = ui.musicTracks
    val activeIdx = tracks.indexOfFirst { it.id == ui.currentTrackId }.let { if (it >= 0) it else 0 }
    val current = tracks.getOrNull(activeIdx)
    val coverBitmap = remember(current?.coverB64) {
        current?.coverB64?.takeIf { it.isNotBlank() }?.let { raw ->
            val clean = raw.substringAfter("base64,", raw)
            runCatching { android.util.Base64.decode(clean, android.util.Base64.DEFAULT) }
                .getOrNull()?.let { bytes -> android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        }
    }
    var dragAccum by remember { mutableStateOf(0f) }

    Box(
        modifier = modifier.fillMaxSize().background(Color(0xFF141118)),
        contentAlignment = Alignment.Center
    ) {
        // Luminous full-screen blurred track cover wash (matches reference image 1).
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (Build.VERSION.SDK_INT >= 31) it.blur(84.dp) else it }
            )
            // Soft translucent glass wash so album hues glow brightly behind the cards.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.34f)
                        )
                    )
                )
            )
        } else {
            Box(Modifier.fillMaxSize().background(themeBackgroundBrush(1.3f)))
        }
        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.05f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 68.dp, bottom = 26.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 5-card Coverflow Carousel (2 tilted left, 1 crisp center hero card, 2 tilted right)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(tracks.size, activeIdx) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccum = 0f },
                            onHorizontalDrag = { _, dx -> dragAccum += dx },
                            onDragEnd = {
                                if (tracks.size > 1) {
                                    if (dragAccum < -52f) onNext()
                                    else if (dragAccum > 52f) onPrev()
                                }
                                dragAccum = 0f
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val cardH = (maxHeight * 0.86f).coerceIn(96.dp, 316.dp)
                val cardW = minOf(maxWidth * 0.56f, cardH * 0.80f).coerceIn(88.dp, 256.dp)
                val slots = listOf(-2, -1, 1, 2, 0) // draw center card (0) last so it floats on top
                val slotMap = HashMap<Int, MusicTrackUi?>(5)
                slotMap[0] = tracks.getOrNull(activeIdx)
                if (tracks.size > 1) {
                    val fillOrder = listOf(1, -1, 2, -2)
                    for (k in fillOrder.indices) {
                        if (k >= tracks.size - 1) break
                        slotMap[fillOrder[k]] = tracks[(activeIdx + 1 + k) % tracks.size]
                    }
                }

                for (offset in slots) {
                    // Fill symmetrically (right, left, far right, far left); keep unused cards empty with + upload.
                    val trackItem = slotMap[offset]

                    val isCenter = offset == 0
                    val absOff = kotlin.math.abs(offset)
                    val scale = when (absOff) {
                        0 -> 1.0f
                        1 -> 0.84f
                        else -> 0.68f
                    }
                    val alpha = when (absOff) {
                        0 -> 1.0f
                        1 -> 0.84f
                        else -> 0.58f
                    }
                    val shiftX = when (absOff) {
                        0 -> 0.dp
                        1 -> (cardW.value * 0.50f * offset).dp
                        else -> (cardW.value * 0.44f * offset).dp
                    }
                    val rotY = (-14f * offset).coerceIn(-26f, 26f)

                    MusicCoverflowCard(
                        track = trackItem,
                        isCenter = isCenter,
                        isPlaying = isCenter && ui.isPlaying && trackItem != null,
                        themeColor = themeColor,
                        onClick = {
                            if (trackItem == null) onAddMusic()
                            else if (!isCenter) onPlayMusic(trackItem)
                        },
                        onAddMusic = onAddMusic,
                        onPickCopy = { if (trackItem != null) onPickCopy(trackItem) },
                        onDelete = { if (trackItem != null) onDeleteMusic(trackItem.id) },
                        modifier = Modifier
                            .size(width = cardW, height = cardH)
                            .offset(x = shiftX)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                                rotationY = rotY
                                cameraDistance = 12f * density
                            }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Clean floating glass control bar: no mini-track box / equalizer here (coverflow card shows it).
            // Remaining buttons are symmetric around the central play button, center -> both sides.
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = onAddMusic, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.music_room_add_hint), tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onOpenPeople, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.People, contentDescription = stringResource(R.string.watch_people_label), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onPrev, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.music_previous), tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(themeColor.copy(alpha = 0.92f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                            .clickable(role = Role.Button, onClick = onTogglePlay),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.music_play_pause),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.music_next), tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = onToggleOrientationLock, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (orientationLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = stringResource(if (orientationLocked) R.string.orientation_unlock else R.string.orientation_lock),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onMinimize, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = stringResource(R.string.pip_player), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Ultra-thin synced seek bar tucked cleanly below the glass control pill.
            if (current != null) {
                val prog = if (ui.durationMs > 0L) (ui.positionMs.toFloat() / ui.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(top = 6.dp, start = 12.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(formatTimeMs(ui.positionMs), color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp)
                    Slider(
                        value = prog,
                        onValueChange = { f -> if (ui.durationMs > 0L) onSeekTo((f * ui.durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.weight(1f).height(20.dp)
                    )
                    Text(formatTimeMs(ui.durationMs), color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun MusicCoverflowCard(
    track: MusicTrackUi?,
    isCenter: Boolean,
    isPlaying: Boolean,
    themeColor: Color,
    onClick: () -> Unit,
    onAddMusic: () -> Unit,
    onPickCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val bmp = remember(track?.coverB64) {
        track?.coverB64?.takeIf { it.isNotBlank() }?.let { raw ->
            val clean = raw.substringAfter("base64,", raw)
            runCatching { android.util.Base64.decode(clean, android.util.Base64.DEFAULT) }
                .getOrNull()?.let { bytes -> android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        }
    }
    Surface(
        modifier = modifier.clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = if (track == null) glassFillColor(0.12f) else Color(0xFF201D24).copy(alpha = 0.58f),
        border = BorderStroke(
            width = if (isCenter) 1.5.dp else 1.0.dp,
            color = glassBorderColor(if (isCenter) 0.96f else 0.55f)
        )
    ) {
        Box(Modifier.fillMaxSize()) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (track != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(themeColor.copy(alpha = 0.72f), Color(0xFF1D1828))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(58.dp))
                }
            } else {
                // Empty card: show + upload trigger instead of duplicating another track.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(glassFillColor(0.20f), Color(0xFF12101A).copy(alpha = 0.65f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(themeColor.copy(alpha = 0.25f))
                                .border(1.3.dp, glassBorderColor(0.88f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.music_add), tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        if (isCenter) {
                            Text(
                                text = stringResource(R.string.music_room_add_hint),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (track != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.85f), CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_action), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                }
            }

            if (isCenter && track != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.dp, glassBorderColor(0.8f), CircleShape)
                        .clickable(onClick = onAddMusic),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.music_room_add_hint), tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // Live bouncing equalizer bars on center card while playing.
            if (isCenter && track != null && isPlaying) {
                MusicEqualizerBars(
                    color = themeColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 66.dp)
                )
            }

            // Frosted bottom caption strip inside card.
            if (track != null || isCenter) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF282428).copy(alpha = 0.52f),
                                    Color(0xFF161318).copy(alpha = 0.86f)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track?.title ?: stringResource(R.string.music_empty_room),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = track?.artist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.music_room_add_hint),
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (isCenter && track != null && track.isBoth && !track.isReady) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = themeColor.copy(alpha = 0.90f),
                            modifier = Modifier.clickable(onClick = onPickCopy)
                        ) {
                            Text(
                                text = stringResource(R.string.music_pick_copy),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicEqualizerBars(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eq")
    val heights = listOf(
        transition.animateFloat(0.28f, 0.95f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b0").value,
        transition.animateFloat(0.88f, 0.30f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b1").value,
        transition.animateFloat(0.35f, 1.00f, infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse), label = "b2").value,
        transition.animateFloat(0.75f, 0.25f, infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse), label = "b3").value,
        transition.animateFloat(0.30f, 0.90f, infiniteRepeatable(tween(390, easing = LinearEasing), RepeatMode.Reverse), label = "b4").value
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { f ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((18f * f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun MusicRoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.10f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), modifier = Modifier.size(38.dp)) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun MusicTextAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.08f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))) {
        Row(Modifier.clickable { onClick() }.padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun MusicSourceDialog(
    vm: WatchViewModel,
    onDismiss: () -> Unit,
    onPickBoth: () -> Unit
) {
    var linksDraft by remember { mutableStateOf("") }
    var replaceTargetId by remember { mutableStateOf<String?>(null) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val themeColor = MaterialTheme.colorScheme.primary
    val remaining = (10 - ui.musicTracks.size).coerceAtLeast(0)

    val multiUploadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val capped = uris.take(remaining.coerceAtLeast(1))
            val files = capped.map { uri ->
                val name = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "music.mp3"
                uri to name
            }
            vm.uploadMusicBatchAndBroadcast(files, null)
        }
    }
    val replacePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val tid = replaceTargetId
        replaceTargetId = null
        if (uri != null && tid != null) {
            val name = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "music.mp3"
            vm.uploadMusicBatchAndBroadcast(listOf(uri to name), tid)
        }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.music_add), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                GradientButton(
                    text = if (ui.uploadBusy) stringResource(R.string.upload_progress, ui.uploadProgress)
                           else "${stringResource(R.string.upload_start)} (${ui.musicTracks.size}/10)",
                    onClick = {
                        if (!ui.uploadBusy) {
                            if (remaining <= 0) {
                                Toast.makeText(context, R.string.music_limit, Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching { multiUploadPicker.launch(arrayOf("audio/*")) }
                            }
                        }
                    },
                    height = 44.dp
                )
                if (ui.uploadBusy) {
                    LinearProgressIndicator(
                        progress = { (ui.uploadProgress / 100f).coerceIn(0f, 1f) },
                        color = themeColor,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp))
                    )
                }
                if (ui.uploadError) {
                    InlineErrorNotice(
                        message = stringResource(R.string.music_upload_failed),
                        hint = stringResource(R.string.upload_failed)
                    )
                }
                if (ui.musicTracks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ui.musicTracks.forEach { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(glassFillColor(0.14f))
                                    .border(1.dp, glassBorderColor(0.65f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, tint = themeColor, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    t.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (!ui.uploadBusy) {
                                            replaceTargetId = t.id
                                            runCatching { replacePicker.launch(arrayOf("audio/*")) }
                                        }
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { vm.removeMusicTrack(t.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_action), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
                Text(stringResource(R.string.music_add_link_hint), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = linksDraft,
                    onValueChange = { linksDraft = it.take(8000) },
                    placeholder = { Text(stringResource(R.string.music_link_placeholder)) },
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp)
                )
                GradientButton(
                    text = stringResource(R.string.music_add_link_button),
                    onClick = {
                        vm.addMusicLinks(linksDraft) { reason ->
                            if (reason == "ok") {
                                linksDraft = ""
                                onDismiss()
                            } else Toast.makeText(context, musicReasonText(context, reason), Toast.LENGTH_SHORT).show()
                        }
                    },
                    height = 44.dp
                )
                Text(stringResource(R.string.music_add_both_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = onPickBoth,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.2.dp, glassBorderColor(0.88f)),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(stringResource(R.string.music_pick_device_copies), color = Color.White)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel), color = Color.White) }
        }
    )
}

@Composable
private fun DeviceMediaDialog(
    isMusic: Boolean,
    onDismiss: () -> Unit,
    onPick: (Uri) -> Unit
) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) {
        if (isMusic) android.Manifest.permission.READ_MEDIA_AUDIO else android.Manifest.permission.READ_MEDIA_VIDEO
    } else {
        android.Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var granted by remember {
        mutableStateOf(androidx.core.content.ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
    }
    LaunchedEffect(Unit) {
        if (!granted) runCatching { permLauncher.launch(permission) }
    }
    var items by remember { mutableStateOf<List<com.famo2004.hampardeh.data.DeviceMedia>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (isMusic) com.famo2004.hampardeh.data.DeviceMediaStore.listAudio(context)
                else com.famo2004.hampardeh.data.DeviceMediaStore.listVideos(context)
            }
            loading = false
        }
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.device_media_title)) },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (!granted) {
                    Text(
                        text = stringResource(R.string.device_media_permission),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    GradientButton(
                        text = stringResource(R.string.device_media_grant),
                        onClick = { runCatching { permLauncher.launch(permission) } },
                        height = 42.dp
                    )
                } else if (loading) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                } else if (items.isEmpty()) {
                    Text(
                        text = stringResource(R.string.device_media_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPick(item.uri) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isMusic) Icons.Rounded.MusicNote else Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = (if (item.durationMs > 0) formatTimeMs(item.durationMs) + " · " else "") + formatSize(context, item.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

@Composable
private fun FadeVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
private fun WordChatRail(
    vertical: Boolean,
    compact: Boolean = false,
    unread: Int,
    onOpenChat: () -> Unit,
    onWord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val wordButtons: @Composable () -> Unit = {
        WMT_QUICK_TEXTS.forEach { word ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(if (compact) 9.dp else 12.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(1.dp, glassBorderColor(0.45f), RoundedCornerShape(if (compact) 9.dp else 12.dp))
                    .clickable(role = Role.Button) { onWord(word) }
                    .testTag("reaction_word_${word.hashCode()}")
                    .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = if (compact) 3.dp else 4.dp)
                    .alpha(0.88f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = word,
                    color = Color.White,
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
    val chatButton: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.52f))
                .border(1.dp, glassBorderColor(0.65f), CircleShape)
                .clickable(role = Role.Button, onClick = onOpenChat)
                .testTag(TestTags.OPEN_CHAT),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = stringResource(R.string.watch_chat_title),
                tint = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.size(if (compact) 19.dp else 23.dp)
            )
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(if (compact) 14.dp else 17.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unread > 9) "9+" else unread.toString(),
                        color = Color.White,
                        fontSize = if (compact) 7.sp else 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
    if (vertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            wordButtons()
            chatButton()
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            wordButtons()
            chatButton()
        }
    }
}

@Composable
private fun EmojiRail(
    vertical: Boolean,
    compact: Boolean = false,
    onEmoji: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val buttons: @Composable () -> Unit = {
        WMT_REACTIONS.forEach { (key, emoji) ->
            Box(
                modifier = Modifier
                    .size(if (compact) 26.dp else 34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.30f))
                    .clickable(role = Role.Button) { onEmoji(key) }
                    .testTag("reaction_$key")
                    .alpha(0.92f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = if (compact) 14.sp else 19.sp, color = Color.White)
            }
        }
    }
    if (vertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            buttons()
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 0.dp)
        ) {
            buttons()
        }
    }
}

@Composable
private fun ChatInputRow(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    focusRequester: FocusRequester?,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = draft,
            onValueChange = onDraftChange,
            singleLine = false,
            maxLines = 3,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Color(0xFF93C5FD)),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier
                .weight(1f)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { onFocusChanged(it.isFocused) }
        ) { inner ->
            if (draft.isEmpty()) {
                Text(
                    text = stringResource(R.string.watch_chat_hint),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 15.sp
                )
            }
            inner()
        }
        IconButton(onClick = onSend, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.watch_send),
                tint = if (draft.isNotBlank()) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(21.dp)
            )
        }
        if (onClose != null) {
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.drawer_close),
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatSplitPanel(
    ui: WatchUiState,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size) {
        if (ui.messages.isNotEmpty()) runCatching { listState.animateScrollToItem(ui.messages.size - 1) }
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        tonalElevation = 4.dp
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.watch_chat_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.drawer_close),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            if (ui.messages.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.watch_chat_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = ui.messages, key = { it.id }) { msg ->
                        HallMessageRow(msg) { }
                    }
                }
            }
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                ChatInputRow(
                    draft = draft,
                    onDraftChange = onDraftChange,
                    onSend = onSend,
                    onFocusChanged = onFocusChanged,
                    focusRequester = focusRequester,
                    onClose = null,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatLandscapePanel(
    ui: WatchUiState,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    maxHistoryHeight: Dp,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size) {
        if (ui.messages.isNotEmpty()) runCatching { listState.animateScrollToItem(ui.messages.size - 1) }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        tonalElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.watch_chat_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.drawer_close),
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
            if (ui.messages.isEmpty()) {
                Box(Modifier.fillMaxWidth().heightIn(min = 42.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.watch_chat_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().heightIn(max = maxHistoryHeight),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(items = ui.messages, key = { it.id }) { msg ->
                        HallMessageRow(msg) { }
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            ChatInputRow(
                draft = draft,
                onDraftChange = onDraftChange,
                onSend = onSend,
                onFocusChanged = onFocusChanged,
                focusRequester = focusRequester,
                onClose = null,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun LiveFeedLane(
    items: List<LiveFeedItem>,
    onExpired: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.takeLast(4).forEach { item ->
            LiveFeedLine(item, onExpired)
        }
    }
}

@Composable
private fun LiveFeedLine(item: LiveFeedItem, onExpired: (String) -> Unit) {
    var visible by remember(item.key) { mutableStateOf(false) }
    LaunchedEffect(item.key) {
        visible = true
        if (item.isReaction) {
            delay(2200)
            visible = false
            delay(800)
        } else {
            delay(3600)
            visible = false
            delay(1400)
        }
        onExpired(item.key)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) +
            slideInVertically(animationSpec = tween(220), initialOffsetY = { it / 2 }) +
            scaleIn(tween(220), initialScale = 0.9f),
        exit = fadeOut(tween(1300)) +
            slideOutVertically(animationSpec = tween(1400), targetOffsetY = { -it * 3 }) +
            scaleOut(tween(1400), targetScale = 1.08f)
    ) {
        val nameColor = laneSenderColor(item.sender)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.16f)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = nameColor, fontWeight = FontWeight.Bold)) { append(item.sender.take(12)) }
                    append("  ")
                    if (item.emoji.isNotEmpty()) append(item.emoji) else append(item.text)
                },
                color = Color.White,
                fontSize = if (item.emoji.isNotEmpty()) 18.sp else 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    shadow = Shadow(color = Color.Black, blurRadius = 6f, offset = Offset(0f, 1f)),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------ layers

@Composable
private fun WatchInitError(onLeave: () -> Unit, message: String?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.watch_init_error_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        GradientButton(text = stringResource(R.string.watch_retry), onClick = onLeave, icon = Icons.Rounded.Refresh)
    }
}

@Composable
private fun RemoteScreenLayer(vm: WatchViewModel, share: ScreenShareUi, modifier: Modifier = Modifier) {
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            vm.attachScreenSurface(Surface(st))
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            vm.attachScreenSurface(null)
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio((share.width.toFloat() / share.height.toFloat()).coerceIn(0.3f, 3f))
        )
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            contentColor = Color.White,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp)
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ScreenShare, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.share_screen_active_by, share.senderName),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun EmptyRoomLayer(
    ui: WatchUiState,
    vm: WatchViewModel,
    onPickSource: () -> Unit,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mode = vm.config.mode
    Box(
        modifier = modifier
            .background(themeBackgroundBrush(1.35f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(glassFillColor(0.22f))
                    .border(1.3.dp, glassBorderColor(0.92f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.wmt_logo),
                    contentDescription = null,
                    modifier = Modifier.size(66.dp)
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = WmtWordmarkFont,
                fontSize = androidx.compose.ui.unit.TextUnit(32f, androidx.compose.ui.unit.TextUnitType.Sp),
                lineHeight = androidx.compose.ui.unit.TextUnit(38f, androidx.compose.ui.unit.TextUnitType.Sp),
                letterSpacing = 0.6.sp,
                color = Color.White,
                fontWeight = FontWeight.Normal
            )
            if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                Text(
                    text = RoomCodes.pretty(vm.config.roomCode),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallGlassButton(text = stringResource(R.string.watch_copy), icon = Icons.Rounded.ContentCopy, onClick = onCopyCode)
                    SmallGlassButton(text = stringResource(R.string.watch_share), icon = Icons.Rounded.Share, onClick = onShareCode)
                }
            }
            if (mode == WatchMode.LAN_HOST && ui.hostIps.isNotEmpty()) {
                SmallGlassButton(
                    text = stringResource(R.string.watch_host_ready, "\u202A${ui.hostIps.first()}\u202C"),
                    icon = Icons.Rounded.Wifi,
                    onClick = { onCopyText(ui.hostIps.first()) }
                )
            }
            val prompt = if (vm.config.bothLocal) {
                stringResource(R.string.both_local_wait)
            } else when (mode) {
                WatchMode.ONLINE_HOST -> stringResource(R.string.watch_no_source_host)
                WatchMode.ONLINE_GUEST -> stringResource(R.string.watch_no_source_guest)
                WatchMode.LAN_HOST -> stringResource(R.string.watch_no_source_host)
                WatchMode.LAN_GUEST -> stringResource(R.string.watch_no_source_guest)
            }
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            if (vm.config.bothLocal) {
                GradientButton(
                    text = stringResource(R.string.both_local_pick),
                    onClick = onPickSource,
                    icon = Icons.Rounded.Movie,
                    modifier = Modifier.fillMaxWidth(0.86f).testTag(TestTags.PICK_SOURCE)
                )
            } else if (mode == WatchMode.LAN_HOST) {
                GradientButton(
                    text = stringResource(R.string.watch_pick_file),
                    onClick = onPickSource,
                    icon = Icons.Rounded.Movie,
                    modifier = Modifier.fillMaxWidth(0.86f).testTag(TestTags.PICK_SOURCE)
                )
            } else if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                GradientButton(
                    text = stringResource(R.string.watch_pick_url),
                    onClick = onPickSource,
                    icon = Icons.Rounded.Link,
                    modifier = Modifier.fillMaxWidth(0.86f).testTag(TestTags.PICK_SOURCE)
                )
            }
        }
    }
}

@Composable
private fun SmallGlassButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        contentColor = Color.White,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

// ------------------------------------------------------------------------------------------------ overlays

@Composable
private fun TopOverlay(
    ui: WatchUiState,
    vm: WatchViewModel,
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenPeople: () -> Unit,
    onCopyCode: () -> Unit,
    onCopyText: (String) -> Unit,
    onPickSource: () -> Unit,
    onJumpTime: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onToggleTypingPause: () -> Unit,
    onRetryConnection: () -> Unit,
    onMinimize: () -> Unit,
    onCloseRoom: () -> Unit,
    onLeave: () -> Unit,
    sleepTimerEndMs: Long = 0L,
    onSetSleepTimer: (Int) -> Unit = {}
) {
    val mode = vm.config.mode
    val online = mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST
    var sleepMenuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.82f), Color.Black.copy(alpha = 0.38f), Color.Transparent)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp).testTag(TestTags.WATCH_BACK)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.watch_leave),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onMinimize, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.pip_player),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (online) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onCopyCode)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (ui.conn == ConnState.CONNECTED) Color(0xFF34D399) else Color(0xFFFBBF24))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = RoomCodes.pretty(vm.config.roomCode),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.app_name),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            if (vm.config.mediaKind != MediaKind.MUSIC) {
                val on = ui.typingNoPause
                IconButton(onClick = onToggleTypingPause, modifier = Modifier.size(36.dp)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else Color.Transparent)
                            .border(
                                if (on) 1.dp else 0.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (on) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = stringResource(R.string.typing_pause_toggle),
                            tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { sleepMenuOpen = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = stringResource(R.string.sleep_timer),
                        tint = if (sleepTimerEndMs > 0L) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                GlassDropdownMenu(expanded = sleepMenuOpen, onDismissRequest = { sleepMenuOpen = false }) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sleep_minutes, mins), color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color.White) },
                            onClick = {
                                onSetSleepTimer(mins)
                                sleepMenuOpen = false
                            }
                        )
                    }
                    GlassDropdownDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sleep_off), color = Color.White) },
                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White) },
                        onClick = {
                            onSetSleepTimer(0)
                            sleepMenuOpen = false
                        }
                    )
                }
            }
            val count = ui.participants.size.coerceAtLeast(1)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenPeople)
                    .testTag(TestTags.OPEN_VOICE)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.People, contentDescription = stringResource(R.string.watch_people_label), tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "\u202A$count/8\u202C",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Box {
                IconButton(onClick = { onMoreExpandedChange(true) }, modifier = Modifier.size(40.dp).testTag(TestTags.MORE_MENU)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.watch_more), tint = Color.White, modifier = Modifier.size(21.dp))
                }
                GlassDropdownMenu(expanded = moreExpanded, onDismissRequest = { onMoreExpandedChange(false) }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (vm.config.mediaKind == MediaKind.MUSIC) R.string.music_add else R.string.watch_change_film)) },
                        leadingIcon = { Icon(if (vm.config.mediaKind == MediaKind.MUSIC) Icons.Rounded.MusicNote else if (mode == WatchMode.LAN_HOST || mode == WatchMode.LAN_GUEST) Icons.Rounded.Movie else Icons.Rounded.Link, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onPickSource()
                        }
                    )
                    GlassDropdownDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.time_jump_title)) },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onJumpTime()
                        }
                    )
                    GlassDropdownDivider()
                    if (vm.config.mediaKind != MediaKind.MUSIC) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.subtitle_title)) },
                            leadingIcon = { Icon(Icons.Rounded.Subtitles, contentDescription = null) },
                            onClick = {
                                onMoreExpandedChange(false)
                                onOpenSubtitles()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.watch_people_label)) },
                        leadingIcon = { Icon(Icons.Rounded.People, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onOpenPeople()
                        }
                    )
                    GlassDropdownDivider()
                    if (vm.isHost) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.room_close_all)) },
                            leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                            onClick = {
                                onMoreExpandedChange(false)
                                onCloseRoom()
                            }
                        )
                    }
                    if (vm.isHost) GlassDropdownDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.watch_leave)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onLeave()
                        }
                    )
                }
            }
        }
        RoomStatus(ui, vm, onCopyText, onRetryConnection)
    }
}

@Composable
private fun RoomStatus(
    ui: WatchUiState,
    vm: WatchViewModel,
    onCopyText: (String) -> Unit,
    onRetryConnection: () -> Unit
) {
    val mode = vm.config.mode
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (mode == WatchMode.LAN_HOST && ui.hostIps.isNotEmpty()) {
            val ip = ui.hostIps.first()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.14f),
                contentColor = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onCopyText(ip) }
            ) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.watch_host_ready, "\u202A$ip\u202C"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
        when (ui.conn) {
            ConnState.CONNECTING -> StatusPill(stringResource(R.string.watch_connecting_server))
            ConnState.RECONNECTING -> StatusPill(stringResource(R.string.watch_reconnecting))
            ConnState.WAITING_PEER -> {
                val text = when (mode) {
                    WatchMode.ONLINE_HOST -> stringResource(R.string.watch_waiting_partner)
                    WatchMode.ONLINE_GUEST, WatchMode.LAN_GUEST -> stringResource(R.string.watch_waiting_host)
                    WatchMode.LAN_HOST -> stringResource(R.string.watch_host_waiting)
                }
                StatusPill(text)
            }
            ConnState.CONNECTED -> Unit
            ConnState.ERROR -> {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF7F1D1D).copy(alpha = 0.88f), contentColor = Color.White) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (mode == WatchMode.LAN_GUEST) R.string.watch_lan_closed else R.string.watch_error),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (mode == WatchMode.LAN_GUEST || mode == WatchMode.LAN_HOST) {
                            TextButton(
                                onClick = onRetryConnection,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(stringResource(R.string.watch_retry), color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.14f), contentColor = Color.White) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun BottomControls(
    ui: WatchUiState,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkip: (Long) -> Unit,
    onJumpTime: () -> Unit,
    orientationLocked: Boolean,
    onToggleOrientationLock: () -> Unit,
    onMinimize: () -> Unit
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = ui.durationMs.coerceAtLeast(0L)
    val sliderMax = duration.toFloat().coerceAtLeast(1f)
    val rawPos = dragging?.toLong() ?: ui.positionMs
    val shownPos = if (duration > 0) rawPos.coerceIn(0L, duration) else 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.9f))
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "\u202A${formatTimeMs(shownPos)}\u202C",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
            val themeColor = MaterialTheme.colorScheme.primary
            Slider(
                value = shownPos.toFloat().coerceIn(0f, sliderMax),
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { onSeek(it.toLong()) }
                    dragging = null
                },
                valueRange = 0f..sliderMax,
                enabled = duration > 0,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                colors = SliderDefaults.colors(
                    thumbColor = themeColor,
                    activeTrackColor = themeColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                    disabledThumbColor = themeColor.copy(alpha = 0.65f),
                    disabledActiveTrackColor = themeColor.copy(alpha = 0.65f),
                    disabledInactiveTrackColor = Color.White.copy(alpha = 0.24f)
                )
            )
            Text(
                text = "\u202A${formatTimeMs(duration)}\u202C",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f)
            )
        }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(54.dp)) {
            val compactControls = maxWidth < 380.dp
            val playButton: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { btnSize ->
                Box(
                    modifier = Modifier
                        .size(btnSize)
                        .clip(CircleShape)
                        .background(themeGradient())
                        .border(1.2.dp, glassBorderColor(0.88f), CircleShape)
                        .clickable(role = Role.Button, onClick = onToggle)
                        .testTag(TestTags.PLAY_TOGGLE),
                    contentAlignment = Alignment.Center
                ) {
                    if (ui.isBuffering && ui.isPlaying) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 3.dp)
                    } else {
                        Icon(
                            imageVector = if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (ui.isPlaying) R.string.watch_pause else R.string.watch_play),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(if (btnSize < 46.dp) 25.dp else 28.dp)
                        )
                    }
                }
            }
            if (compactControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onSkip(-10_000L) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    playButton(42.dp)
                    IconButton(onClick = { onSkip(10_000L) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(2.dp))
                    IconButton(onClick = onMinimize, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = stringResource(R.string.pip_player), tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onJumpTime, modifier = Modifier.size(34.dp).testTag(TestTags.OPEN_TIME_JUMP)) {
                        Icon(Icons.Rounded.Timer, contentDescription = stringResource(R.string.time_jump_title), tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onToggleOrientationLock, modifier = Modifier.size(34.dp).testTag(TestTags.TOGGLE_ORIENTATION)) {
                        Icon(
                            imageVector = if (orientationLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = stringResource(if (orientationLocked) R.string.orientation_unlock else R.string.orientation_lock),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    IconButton(onClick = { onSkip(-10_000L) }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    playButton(48.dp)
                    IconButton(onClick = { onSkip(10_000L) }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Row(modifier = Modifier.align(Alignment.CenterEnd)) {
                    IconButton(onClick = onMinimize, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = stringResource(R.string.pip_player), tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onJumpTime, modifier = Modifier.size(40.dp).testTag(TestTags.OPEN_TIME_JUMP)) {
                        Icon(Icons.Rounded.Timer, contentDescription = stringResource(R.string.time_jump_title), tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onToggleOrientationLock, modifier = Modifier.size(40.dp).testTag(TestTags.TOGGLE_ORIENTATION)) {
                        Icon(
                            imageVector = if (orientationLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = stringResource(if (orientationLocked) R.string.orientation_unlock else R.string.orientation_lock),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureHudView(hud: GestureHud, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.82f),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier.width(if (hud.kind == GestureKind.Seek) 170.dp else 210.dp).padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (hud.kind) {
                GestureKind.Seek -> {
                    Icon(
                        imageVector = if (hud.positive) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = hud.text ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = hud.subtext ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                else -> {
                    Icon(
                        imageVector = if (hud.kind == GestureKind.Volume) Icons.Rounded.VolumeUp else Icons.Rounded.Brightness6,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.value.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(themeGradient())
                        )
                    }
                    Text(
                        text = "${(hud.value.coerceIn(0f, 1f) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(if (hud.kind == GestureKind.Volume) R.string.gesture_volume else R.string.gesture_brightness),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ dialogs

@Composable
private fun UrlDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.watch_url_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        error = false
                    },
                    placeholder = { Text(stringResource(R.string.watch_url_hint)) },
                    maxLines = 3,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.URL_FIELD)
                )
                Text(
                    text = stringResource(R.string.watch_url_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.watch_url_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val t = url.trim()
                if (t.startsWith("http://") || t.startsWith("https://")) onConfirm(t) else error = true
            }, modifier = Modifier.testTag(TestTags.URL_OK)) { Text(stringResource(R.string.watch_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

@Composable
private fun TimeJumpDialog(durationMs: Long, onDismiss: () -> Unit, onJump: (Long) -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val submit: () -> Unit = {
        val ms = parseTimestampToMs(input)
        if (ms == null) {
            error = true
        } else {
            onJump(ms)
        }
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.time_jump_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.time_jump_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.take(12)
                        error = false
                    },
                    placeholder = { Text(stringResource(R.string.time_jump_hint)) },
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.TIME_FIELD)
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.time_jump_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (durationMs > 0) {
                    Text(
                        text = "\u202A${formatTimeMs(durationMs)}\u202C",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, modifier = Modifier.testTag(TestTags.TIME_OK)) { Text(stringResource(R.string.watch_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

// ------------------------------------------------------------------------------------------------ helpers

@Composable
private fun Modifier.videoGestures(
    onTap: () -> Unit,
    onDoubleTapLeft: () -> Unit,
    onDoubleTapRight: () -> Unit,
    onVerticalStart: (Int) -> Unit,
    onVerticalDrag: (Int, Float) -> Unit,
    onSeekStart: () -> Long,
    onSeekDrag: (Long, Float) -> Long,
    onSeekEnd: (Long) -> Unit
): Modifier {
    val tapState = rememberUpdatedStateCompat(onTap)
    val leftState = rememberUpdatedStateCompat(onDoubleTapLeft)
    val rightState = rememberUpdatedStateCompat(onDoubleTapRight)
    val verticalStartState = rememberUpdatedStateCompat(onVerticalStart)
    val verticalDragState = rememberUpdatedStateCompat(onVerticalDrag)
    val seekStartState = rememberUpdatedStateCompat(onSeekStart)
    val seekDragState = rememberUpdatedStateCompat(onSeekDrag)
    val seekEndState = rememberUpdatedStateCompat(onSeekEnd)
    return this
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { tapState.value.invoke() },
                onDoubleTap = { offset ->
                    val w = size.width.toFloat()
                    if (w > 0f) {
                        if (offset.x >= w / 2f) rightState.value.invoke() else leftState.value.invoke()
                    }
                }
            )
        }
        .pointerInput(Unit) {
            var mode = 0 // 0 = undecided, 1 = horizontal seek, 3 = vertical
            var zone = 1 // 1 = left half (brightness), 2 = right half (volume)
            var dxTotal = 0f
            var dyTotal = 0f
            var seekStart = 0L
            var lastSeekTarget = 0L
            detectDragGestures(
                onDragStart = { offset ->
                    mode = 0
                    dxTotal = 0f
                    dyTotal = 0f
                    val w = size.width.toFloat()
                    zone = if (w > 0f && offset.x >= w / 2f) 2 else 1
                    seekStart = seekStartState.value.invoke()
                    lastSeekTarget = seekStart
                },
                onDragEnd = {
                    if (mode == 1) seekEndState.value.invoke(lastSeekTarget)
                    mode = 0
                },
                onDragCancel = { mode = 0 },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    dxTotal += dragAmount.x
                    dyTotal += dragAmount.y
                    if (mode == 0) {
                        if (kotlin.math.abs(dxTotal) + kotlin.math.abs(dyTotal) < 2f) return@detectDragGestures
                        mode = if (kotlin.math.abs(dxTotal) >= kotlin.math.abs(dyTotal)) 1 else 3
                        if (mode == 3) verticalStartState.value.invoke(zone)
                    }
                    if (mode == 1) {
                        lastSeekTarget = seekDragState.value.invoke(seekStart, dxTotal / w)
                    } else if (mode == 3) {
                        verticalDragState.value.invoke(zone, -dyTotal / h * 1.35f)
                    }
                }
            )
        }
}

@Composable
private fun <T> rememberUpdatedStateCompat(value: T) = androidx.compose.runtime.rememberUpdatedState(value)

@Composable
private fun FullscreenEffect(fullscreen: Boolean) {
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    var hadFullscreen by remember { mutableStateOf(false) }
    DisposableEffect(fullscreen, activity) {
        val act = activity
        if (act != null) {
            val controller = WindowInsetsControllerCompat(act.window, act.window.decorView)
            if (fullscreen) {
                hadFullscreen = true
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else if (hadFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (fullscreen && act != null) {
                WindowInsetsControllerCompat(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
private fun DialogActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, MaterialTheme.colorScheme.primary, size = 38.dp, corner = 12.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
private fun SourceDialog(
    ui: WatchUiState,
    mode: WatchMode,
    onDismiss: () -> Unit,
    onPickUrl: () -> Unit,
    onAddToLibrary: () -> Unit,
    onUseLibrary: (LibraryFilm) -> Unit,
    onDeleteLibrary: (LibraryFilm) -> Unit,
    onRenameLibrary: (LibraryFilm) -> Unit,
    onPickDeviceMedia: () -> Unit,
    isMusic: Boolean
) {
    val context = LocalContext.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.source_dialog_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                    DialogActionRow(
                        icon = Icons.Rounded.Link,
                        title = stringResource(R.string.watch_pick_url),
                        subtitle = stringResource(R.string.source_url_desc),
                        enabled = true,
                        onClick = onPickUrl
                    )
                }
                DialogActionRow(
                    icon = if (isMusic) Icons.Rounded.MusicNote else Icons.Rounded.VideoLibrary,
                    title = stringResource(R.string.device_media_title),
                    subtitle = "",
                    enabled = true,
                    onClick = onPickDeviceMedia
                )
                DialogActionRow(
                    icon = Icons.Rounded.Upload,
                    title = stringResource(R.string.library_add_title),
                    subtitle = stringResource(R.string.library_add_desc),
                    enabled = !ui.libraryBusy,
                    onClick = onAddToLibrary,
                    trailing = if (ui.libraryBusy) {
                        { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) }
                    } else {
                        null
                    }
                )
                if (ui.library.isNotEmpty()) {
                    Text(
                        text = stringResource(if (isMusic) R.string.music_library_title else R.string.library_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    ui.library.forEach { film ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable(enabled = !ui.libraryBusy) { onUseLibrary(film) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(if (isMusic) Icons.Rounded.MusicNote else Icons.Rounded.Movie, MaterialTheme.colorScheme.primary, size = 36.dp, corner = 10.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = film.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatSize(context, film.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRenameLibrary(film) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.rename),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteLibrary(film) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.library_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.library_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (mode == WatchMode.LAN_GUEST) {
                    Text(
                        text = stringResource(R.string.library_guest_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                    Text(
                        text = stringResource(R.string.library_online_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

@Composable
private fun SubtitleRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SubtitleDialog(
    ui: WatchUiState,
    hasSource: Boolean,
    onDismiss: () -> Unit,
    onOff: () -> Unit,
    onAuto: () -> Unit,
    onSelect: (Int) -> Unit,
    onAddFile: () -> Unit,
    onRemoveExternal: () -> Unit,
    onSetSize: (Float) -> Unit,
    onSetLine: (Float) -> Unit,
    onSetBg: (Int) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onSetTextColor: (Int) -> Unit,
    onSetBold: (Boolean) -> Unit
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.subtitle_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (!hasSource) {
                    Text(
                        text = stringResource(R.string.subtitle_need_film),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    SubtitleRow(text = stringResource(R.string.subtitle_off), selected = ui.subtitlesOff, onClick = onOff)
                    SubtitleRow(
                        text = stringResource(R.string.subtitle_auto),
                        selected = !ui.subtitlesOff && ui.subtitleTracks.none { it.selected } && ui.externalSubtitleName == null,
                        onClick = onAuto
                    )
                    ui.subtitleTracks.forEach { track ->
                        SubtitleRow(
                            text = track.label,
                            selected = !ui.subtitlesOff && track.selected,
                            onClick = { onSelect(track.groupIndex) }
                        )
                    }
                    if (ui.subtitleTracks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.subtitle_none_embedded),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                if (ui.externalSubtitleName != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ui.externalSubtitleName,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = onRemoveExternal, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text(stringResource(R.string.subtitle_remove_file))
                        }
                    }
                }
                GradientButton(
                    text = stringResource(R.string.subtitle_add_file),
                    onClick = onAddFile,
                    icon = Icons.Rounded.Upload,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
                Text(
                    text = stringResource(R.string.subtitle_add_help),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.subtitle_appearance),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val themeColor = MaterialTheme.colorScheme.primary
                val sliderColors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = themeColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                )
                Text(
                    text = stringResource(R.string.subtitle_size) + "  " + ui.subtitleSizeSp.toInt(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = ui.subtitleSizeSp,
                    onValueChange = { onSetSize(it) },
                    valueRange = 10f..40f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Text(
                    text = stringResource(R.string.subtitle_line_spacing) + "  " + String.format("%.1f", ui.subtitleLineSpacing),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = ui.subtitleLineSpacing,
                    onValueChange = { onSetLine(it) },
                    valueRange = 0.9f..2.5f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Text(
                    text = stringResource(R.string.subtitle_bg),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                // Color circles ONLY (no text labels).
                val bgColors = listOf(
                    0x00000000,
                    0xCC000000.toInt(),
                    0xCC4C1D95.toInt(),
                    0xCCB45309.toInt(),
                    0xCC1D4ED8.toInt(),
                    0xCCB91C1C.toInt(),
                    0xCC15803D.toInt()
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    bgColors.forEach { argb ->
                        val selectedBg = ui.subtitleBgArgb == argb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (argb == 0) Color.Transparent else Color(argb))
                                .border(
                                    width = if (selectedBg) 2.5.dp else 1.2.dp,
                                    color = if (selectedBg) Color.White else themeColor.copy(alpha = 0.72f),
                                    shape = CircleShape
                                )
                                .clickable { onSetBg(argb) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (argb == 0) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.subtitle_opacity) + "  " + (ui.subtitleOpacity * 100).toInt() + "٪",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = ui.subtitleOpacity,
                    onValueChange = { onSetOpacity(it) },
                    valueRange = 0f..1f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Text(
                    text = stringResource(R.string.subtitle_text_color),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                // Color circles ONLY (no text labels).
                val textColors = listOf(
                    0xFFFFFFFF.toInt(),
                    0xFFFFFF00.toInt(),
                    0xFF22D3EE.toInt(),
                    0xFF4ADE80.toInt(),
                    0xFFFB923C.toInt(),
                    0xFFF472B6.toInt(),
                    0xFFEF4444.toInt(),
                    0xFF60A5FA.toInt(),
                    0xFFA855F7.toInt()
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    textColors.forEach { argb ->
                        val selectedColor = ui.subtitleTextArgb == argb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selectedColor) 2.5.dp else 1.2.dp,
                                    color = if (selectedColor) Color.White else Color.Black.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                                .clickable { onSetTextColor(argb) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.subtitle_bold),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = ui.subtitleBold, onCheckedChange = { onSetBold(it) })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = Color.White) }
        }
    )
}

private fun laneSenderColor(name: String): Color {
    val palette = listOf(
        Color(0xFF93C5FD), Color(0xFFFCA5A5), Color(0xFF86EFAC), Color(0xFFFDE68A),
        Color(0xFFC4B5FD), Color(0xFF67E8F9), Color(0xFFF9A8D4), Color(0xFFFDBA74)
    )
    val h = name.fold(0) { acc, c -> (acc * 31 + c.code) and 0x7fffffff }
    return palette[h % palette.size]
}

private fun formatSize(context: Context, bytes: Long): String =
    if (bytes <= 0) "" else context.getString(R.string.size_mb, String.format(java.util.Locale.US, "%.1f", bytes / 1048576.0))

@Composable
private fun MusicPipCard(ui: WatchUiState, vm: WatchViewModel, modifier: Modifier = Modifier) {
    val themeColor = MaterialTheme.colorScheme.primary
    val active = ui.musicTracks.firstOrNull { it.id == ui.currentTrackId } ?: ui.musicTracks.firstOrNull()
    val coverBmp = remember(active?.coverB64) {
        active?.coverB64?.takeIf { it.isNotBlank() }?.let { raw ->
            val clean = raw.substringAfter("base64,", raw)
            runCatching { android.util.Base64.decode(clean, android.util.Base64.DEFAULT) }
                .getOrNull()?.let { bytes -> android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        }
    }
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF221B34).copy(alpha = 0.98f),
                        Color(0xFF12101B).copy(alpha = 0.98f)
                    )
                )
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(themeColor.copy(alpha = 0.28f))
                    .border(1.dp, themeColor.copy(alpha = 0.78f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (coverBmp != null) {
                    Image(
                        bitmap = coverBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = active?.title ?: stringResource(R.string.music_empty_room),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = active?.artist?.takeIf { it.isNotBlank() } ?: (RoomCodes.pretty(vm.config.roomCode) + " · " + ui.participants.size.coerceAtLeast(1) + "/8"),
                    color = Color.White.copy(alpha = 0.74f),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    IconButton(onClick = { vm.skipMusic(-1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.music_previous), tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(themeColor.copy(alpha = 0.92f))
                            .clickable(role = Role.Button) { vm.togglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.music_play_pause),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = { vm.skipMusic(1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.music_next), tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun RoomMiniPlayerPopup(
    vm: WatchViewModel,
    onRestore: () -> Unit,
    onLeave: () -> Unit
) {
    val context = LocalContext.current
    val ui by vm.ui.collectAsStateWithLifecycle()
    val isMusic = vm.config.mediaKind == MediaKind.MUSIC
    val themeColor = MaterialTheme.colorScheme.primary
    var offX by remember { mutableFloatStateOf(0f) }
    var offY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(ui.roomClosed, ui.kicked) {
        if (ui.roomClosed) {
            Toast.makeText(context, R.string.room_closed_text, Toast.LENGTH_SHORT).show()
            delay(500)
            onLeave()
        } else if (ui.kicked) {
            Toast.makeText(context, R.string.kicked_text, Toast.LENGTH_SHORT).show()
            delay(500)
            onLeave()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 72.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        val dragMod = Modifier
            .offset { IntOffset(offX.roundToInt(), offY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    offX += drag.x
                    offY += drag.y
                }
            }

        if (isMusic) {
            val active = ui.musicTracks.firstOrNull { it.id == ui.currentTrackId } ?: ui.musicTracks.firstOrNull()
            val coverBmp = remember(active?.coverB64) {
                active?.coverB64?.takeIf { it.isNotBlank() }?.let { raw ->
                    val clean = raw.substringAfter("base64,", raw)
                    runCatching { android.util.Base64.decode(clean, android.util.Base64.DEFAULT) }
                        .getOrNull()?.let { bytes -> android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF171326).copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, themeColor.copy(alpha = 0.72f)),
                shadowElevation = 12.dp,
                modifier = dragMod
                    .widthIn(min = 248.dp, max = 300.dp)
                    .clickable(onClick = onRestore)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(themeColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverBmp != null) {
                            Image(
                                bitmap = coverBmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = active?.title ?: RoomCodes.pretty(vm.config.roomCode),
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "\u202A${RoomCodes.pretty(vm.config.roomCode)}\u202C · ${(ui.participants.size).coerceAtLeast(1)}/8",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { vm.skipMusic(-1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.music_previous), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { vm.togglePlay() }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.music_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = { vm.skipMusic(1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.music_next), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRestore, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = stringResource(R.string.pip_expand), tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onLeave, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.watch_leave), tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF14111E).copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, themeColor.copy(alpha = 0.72f)),
                shadowElevation = 12.dp,
                modifier = dragMod
                    .width(204.dp)
                    .clickable(onClick = onRestore)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ui.screenShare != null && ui.jpegShare != null) {
                            Image(
                                bitmap = ui.jpegShare!!.asImageBitmap(),
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (ui.hasSource) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        player = vm.player
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                                    }
                                },
                                update = { pv ->
                                    pv.subtitleView?.visibility = android.view.View.GONE
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(30.dp))
                        }

                        if (ui.cueText.isNotBlank() && !ui.subtitlesOff && ui.hasSource) {
                            Text(
                                text = ui.cueText,
                                color = Color.White,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.64f))
                                    .clickable(onClick = onRestore),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = stringResource(R.string.pip_expand), tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.64f))
                                    .clickable(onClick = onLeave),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.watch_leave), tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = { vm.togglePlay() }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (ui.isPlaying) R.string.watch_pause else R.string.watch_play),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "\u202A${RoomCodes.pretty(vm.config.roomCode)}\u202C · ${(ui.participants.size).coerceAtLeast(1)}/8",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    var name: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0)
        }
    }
    return name ?: uri.lastPathSegment
}
