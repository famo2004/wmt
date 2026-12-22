package com.famo2004.hampardeh.ui.watch

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Surface
import android.widget.Toast
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.data.RoomHistory
import com.famo2004.hampardeh.data.VideoProgressStore
import com.famo2004.hampardeh.net.FileUploader
import com.famo2004.hampardeh.net.LanGuestLink
import com.famo2004.hampardeh.net.LanHostLink
import com.famo2004.hampardeh.net.LanVideoServer
import com.famo2004.hampardeh.net.LinkEvent
import com.famo2004.hampardeh.net.LinkPhase
import com.famo2004.hampardeh.net.LocalVideo
import com.famo2004.hampardeh.net.OnlineLink
import com.famo2004.hampardeh.net.RoomLink
import com.famo2004.hampardeh.net.localIpv4Addresses
import com.famo2004.hampardeh.net.queryLocalVideo
import com.famo2004.hampardeh.notify.ChatNotifier
import com.famo2004.hampardeh.screenshare.RemoteScreenDecoder
import com.famo2004.hampardeh.screenshare.ScreenShareHub
import com.famo2004.hampardeh.screenshare.ScreenShareService
import com.famo2004.hampardeh.ui.music.MusicPlaybackService
import com.famo2004.hampardeh.util.MusicQueue
import com.famo2004.hampardeh.util.MusicQueueState
import com.famo2004.hampardeh.util.MusicTrackModel
import com.famo2004.hampardeh.util.SubtitleCue
import com.famo2004.hampardeh.util.SubtitleParser
import com.famo2004.hampardeh.util.SyncPolicy
import com.famo2004.hampardeh.util.normalizeLyrics
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import java.util.UUID

enum class WatchMode { ONLINE_HOST, ONLINE_GUEST, LAN_HOST, LAN_GUEST }

enum class MediaKind(val key: String) { VIDEO("video"), MUSIC("music") }

data class WatchConfig(
    val mode: WatchMode,
    val roomCode: String = "",
    val hostIp: String = "",
    val hostPort: Int = 8765,
    val localCopyUri: String? = null,
    val localCopyName: String? = null,
    val displayName: String = "",
    val bothLocal: Boolean = false,
    val mediaKind: MediaKind = MediaKind.VIDEO
)

enum class ConnState { CONNECTING, WAITING_PEER, CONNECTED, RECONNECTING, ERROR }

data class SourceUi(val title: String, val isLocalFile: Boolean, val streamedFromHost: Boolean)

data class ChatMessage(
    val id: Long,
    val mine: Boolean,
    val text: String,
    val timeMs: Long,
    val senderName: String
)

data class ReactionUi(
    val id: Long,
    val mine: Boolean,
    val emojiKey: String,
    val text: String,
    val senderName: String,
    val timeMs: Long
)

/** Supported live reaction keys shared with other clients (wire value -> emoji). */
val WMT_REACTIONS: List<Pair<String, String>> = listOf(
    "laugh" to "😂",
    "wow" to "😮",
    "fire" to "🔥",
    "bomb" to "💣",
    "cry" to "😢"
)

private val WMT_REACTION_KEYS: Set<String> = WMT_REACTIONS.map { it.first }.toSet()

/** Quick text reactions shared with other clients (shown in rounded low-opacity chips). */
val WMT_QUICK_TEXTS: List<String> = listOf("Wow!", "Wtf", "Oh, shit")
private val WMT_QUICK_TEXT_SET: Set<String> = WMT_QUICK_TEXTS.toSet()

data class ParticipantUi(
    val id: String,
    val name: String,
    val isMe: Boolean,
    val isMaster: Boolean,
    val online: Boolean
)

data class ScreenShareUi(
    val senderId: String,
    val senderName: String,
    val width: Int,
    val height: Int
)

data class SubtitleTrackUi(val groupIndex: Int, val label: String, val selected: Boolean)

private data class ExternalSub(val uri: String, val mime: String, val name: String)

data class MusicTrackUi(
    val id: String,
    val title: String,
    val url: String,
    val uploader: String = "",
    val kind: String = "url",
    val artist: String = "",
    val durMs: Long = 0L,
    val fpName: String = "",
    val fpSize: Long = 0L,
    val fpDurMs: Long = 0L,
    val coverB64: String = "",
    val localUri: String? = null
) {
    val isBoth: Boolean get() = kind == "both"
    val isReady: Boolean get() = kind != "both" || !localUri.isNullOrBlank()
}

data class WatchUiState(
    val conn: ConnState = ConnState.CONNECTING,
    val peerOnline: Boolean = false,
    val source: SourceUi? = null,
    val hasSource: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val videoAspect: Float = 16f / 9f,
    val messages: List<ChatMessage> = emptyList(),
    val reactions: List<ReactionUi> = emptyList(),
    val playbackError: Boolean = false,
    val playbackErrorDetail: String = "",
    val hostIps: List<String> = emptyList(),
    val participants: List<ParticipantUi> = emptyList(),
    val unreadCount: Int = 0,
    val sleepTimerEndMs: Long = 0L,
    val typingNames: List<String> = emptyList(),
    val iAmSharingScreen: Boolean = false,
    val screenShare: ScreenShareUi? = null,
    val roomFull: Boolean = false,
    val subtitleTracks: List<SubtitleTrackUi> = emptyList(),
    val subtitlesOff: Boolean = false,
    val externalSubtitleName: String? = null,
    val library: List<LibraryFilm> = emptyList(),
    val libraryBusy: Boolean = false,
    val roomClosed: Boolean = false,
    val uploadBusy: Boolean = false,
    val uploadProgress: Int = 0,
    val uploadUrl: String? = null,
    val uploadError: Boolean = false,
    val subtitleSizeSp: Float = 18f,
    val subtitleBgArgb: Int = 0xCC000000.toInt(),
    val subtitleOpacity: Float = 0.8f,
    val subtitleTextArgb: Int = 0xFFFFFFFF.toInt(),
    val subtitleBold: Boolean = false,
    val subtitleLineSpacing: Float = 1.35f,
    val cueText: String = "",
    val jpegShare: Bitmap? = null,
    val jpegSenderName: String? = null,
    val kicked: Boolean = false,
    val lyricsText: String = "",
    val lyricsTitle: String = "",
    val musicTracks: List<MusicTrackUi> = emptyList(),
    val currentTrackId: String = "",
    val musicRev: Int = 0,
    val musicRepeat: Int = 0
)

class WatchViewModel(private val app: Application, val config: WatchConfig) {
    val isHost: Boolean = config.mode == WatchMode.ONLINE_HOST || config.mode == WatchMode.LAN_HOST
    val myName: String = config.displayName.trim().ifBlank { app.getString(R.string.guest_name) }
    @androidx.annotation.OptIn(UnstableApi::class)
    val player: ExoPlayer = run {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "*/*",
                    "Accept-Language" to "en-US,en;q=0.9,fa;q=0.8"
                )
            )
        val dataSourceFactory = DefaultDataSource.Factory(app, httpFactory)
        ExoPlayer.Builder(app)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(2500, 40000, 800, 2200)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            )
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = app.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    val clientId: String = run {
        val saved = prefs.getString("client_id", null)
        if (saved != null) {
            saved
        } else {
            val fresh = "hp" + UUID.randomUUID().toString().replace("-", "").take(20)
            prefs.edit().putString("client_id", fresh).apply()
            fresh
        }
    }

    private val _ui = MutableStateFlow(
        WatchUiState(
            participants = listOf(ParticipantUi(clientId, myName, isMe = true, isMaster = true, online = true)),
            subtitleSizeSp = prefs.getFloat("sub_size", 18f).coerceIn(10f, 40f),
            subtitleBgArgb = prefs.getInt("sub_bg", 0xCC000000.toInt()),
            subtitleOpacity = prefs.getFloat("sub_opacity", 0.8f).coerceIn(0f, 1f),
            subtitleTextArgb = prefs.getInt("sub_text", 0xFFFFFFFF.toInt()),
            subtitleBold = prefs.getBoolean("sub_bold", false),
            subtitleLineSpacing = prefs.getFloat("sub_line", 1.35f).coerceIn(0.9f, 2.5f),
        )
    )
    val ui: StateFlow<WatchUiState> = _ui.asStateFlow()

    @Volatile private var link: RoomLink? = null
    private var videoServer: LanVideoServer? = null
    private var transportReady = false
    private var everReady = false
    private var closed = false

    private class Peer(
        val id: String,
        var name: String,
        var lastSeen: Long,
        var typing: Boolean = false,
        var typingUntil: Long = 0L,
        var isHostRole: Boolean = false
    )

    private val peers = LinkedHashMap<String, Peer>()
    private val blockedIds = HashSet<String>()
    @Volatile private var hostId: String? = if (isHost) clientId else null
    @Volatile private var typingLocal = false
    private var lastHelloAt = 0L
    private var lastTickAt = 0L
    private var lastTypingPresenceAt = 0L
    private var typingTimeoutJob: kotlinx.coroutines.Job? = null

    // Music room sequencer (single writer = masterId) + per-track lyrics + clock sync
    private var musicQueueState = MusicQueueState()
    private var musicReqCounter = 0
    private val musicSeenReqIds = LinkedHashSet<String>()
    private val musicLocalUris = HashMap<String, String>()
    private val helloSentTs = LinkedHashSet<Long>()
    private var clockOffsetMs = 0L // remote master clock - local clock
    @Volatile private var hasClockSync = false
    private var sleepTimerJob: kotlinx.coroutines.Job? = null
    @Volatile private var sleepHold = false

    // Source selection
    private var currentKind: String? = null // "url" or "lan"
    private var currentUrl: String? = null
    private var currentTitle: String? = null
    private var currentSourceJson: JSONObject? = null

    // LAN state
    private var lanGuestHostIp: String? = null
    private var lanHttpPort: Int = 0
    private var guestLocalUri: String? = config.localCopyUri
    private var guestLocalName: String? = config.localCopyName
    private var pendingInitialMusicUpload: Boolean =
        config.mediaKind == MediaKind.MUSIC && !config.localCopyUri.isNullOrBlank()
    private var pendingInitialVideoBroadcast: Boolean =
        config.bothLocal && config.mediaKind == MediaKind.VIDEO && !config.localCopyUri.isNullOrBlank()

    // Playback bookkeeping
    private var loadedKey: String? = null
    private var hasLoaded = false
    private var currentPlayUri: String? = null
    private var triedProxyForUri: String? = null
    private var progressKey: String? = null
    private var resumeTargetMs: Long = 0L
    private var resumeApplied: Boolean = true
    private var lastProgressSaveAt = 0L
    private var externalSubtitle: ExternalSub? = null
    @Volatile private var externalCues: List<SubtitleCue> = emptyList()
    private val bufferedEmbeddedCues = ArrayList<SubtitleCue>(512)
    private var autoSelectedSubKey: String? = null
    private var lastLocalActionAt = 0L
    private var lastRemoteSeekAt = 0L
    private var nextMessageId = 1L
    private var nextReactionId = 1L
    private var composerPausedPlayback = false

    // Screen share
    private var lastScreenConfigB64: String? = null
    private var lastScreenWidth = 0
    private var lastScreenHeight = 0
    private var incomingScreen: RemoteScreenDecoder? = null
    private var screenSurface: Surface? = null
    private var screenSenderId: String? = null
    private var wasSharingScreen = false

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY && !isMusicRoom() && !resumeApplied) {
                resumeApplied = true
                if (resumeTargetMs > 0L) {
                    runCatching { player.seekTo(resumeTargetMs) }
                    lastLocalActionAt = SystemClock.elapsedRealtime()
                    if (isMasterNow() && peers.isNotEmpty() && wantsToPlay()) broadcastSync(resumeTargetMs, true, true)
                }
            }
            if (playbackState == Player.STATE_ENDED && !isMusicRoom()) saveVideoProgress(completed = true)
            updateSnapshot()
            if (playbackState == Player.STATE_ENDED && config.mediaKind == MediaKind.MUSIC && isMasterNow() && !closed) {
                val (action, tid) = MusicQueue.onTrackEnded(musicQueueState)
                if (action == "play" || action == "replay") {
                    val next = _ui.value.musicTracks.firstOrNull { it.id == tid }
                    if (next != null) {
                        if (config.mediaKind == MediaKind.MUSIC && next.isBoth && !next.isReady) {
                            Toast.makeText(app, R.string.music_pick_copy, Toast.LENGTH_SHORT).show()
                        } else {
                            playMusicTrack(next)
                        }
                    }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateSnapshot()
        }

        override fun onPlayerError(error: PlaybackException) {
            android.util.Log.e("WMT", "playerError code=${error.errorCodeName} uri=$currentPlayUri msg=${error.message}", error)
            val orig = currentPlayUri
            val isRemote = orig != null && (orig.startsWith("http://", ignoreCase = true) || orig.startsWith("https://", ignoreCase = true))
            val isLocalLan = orig != null && Regex("^https?://(localhost|127\\.|10\\.|192\\.168\\.|172\\.(1[6-9]|2\\d|3[01])\\.)", RegexOption.IGNORE_CASE).containsMatchIn(orig)
            val alreadyProxied = orig != null && orig.contains("wmt-media-proxy.", ignoreCase = true)
            if (isRemote && !isLocalLan && !alreadyProxied && orig != null && triedProxyForUri != orig &&
                error.errorCode != PlaybackException.ERROR_CODE_DECODER_INIT_FAILED &&
                error.errorCode != PlaybackException.ERROR_CODE_DECODING_FAILED
            ) {
                triedProxyForUri = orig
                val wasPlaying = player.playWhenReady
                val pos = player.currentPosition.coerceAtLeast(0L)
                val proxied = "https://wmt-media-proxy.ssosohmjpt509mj6ie5lzl.workers.dev/?url=" +
                    java.net.URLEncoder.encode(orig, "UTF-8")
                android.util.Log.i("WMT", "retrying playback via media proxy for $orig")
                runCatching {
                    player.setMediaItem(buildMediaItem(proxied))
                    player.prepare()
                    if (pos > 0L) player.seekTo(pos)
                    if (wasPlaying) player.play()
                }.onSuccess {
                    _ui.update { it.copy(playbackError = false, playbackErrorDetail = "", isBuffering = true) }
                    return
                }
            }
            _ui.update { it.copy(playbackError = true, playbackErrorDetail = error.errorCodeName, isBuffering = false) }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateSubtitleTracks(tracks)
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            val w = (videoSize.width * videoSize.pixelWidthHeightRatio).coerceAtLeast(0f)
            val h = videoSize.height.toFloat()
            if (w > 1f && h > 1f) {
                val aspect = (w / h).coerceIn(0.3f, 4f)
                if (kotlin.math.abs(aspect - _ui.value.videoAspect) > 0.01f) _ui.update { it.copy(videoAspect = aspect) }
            }
        }

        override fun onCues(cueGroup: CueGroup) {
            if (externalCues.isNotEmpty() || _ui.value.subtitlesOff) return
            val text = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
            val pos = player.currentPosition.coerceAtLeast(0L)
            if (hasLoaded) {
                val lastIdx = bufferedEmbeddedCues.lastIndex
                if (lastIdx >= 0) {
                    val prev = bufferedEmbeddedCues[lastIdx]
                    if (pos > prev.startMs && prev.endMs > pos) {
                        bufferedEmbeddedCues[lastIdx] = prev.copy(endMs = pos)
                    }
                }
                if (text.isNotEmpty()) {
                    if (bufferedEmbeddedCues.size >= 4000) bufferedEmbeddedCues.removeAt(0)
                    bufferedEmbeddedCues.add(SubtitleCue(pos, pos + 4500L, text))
                }
            }
            if (text != _ui.value.cueText) _ui.update { it.copy(cueText = text) }
        }
    }

    init {
        android.util.Log.i("WMT", "VM init start mode=${config.mode}")
        runCatching { prefs.edit().remove("sub_offset_ms").apply() }
        player.addListener(playerListener)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(if (isMusicRoom()) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        runCatching { player.setAudioAttributes(audioAttrs, true) }
        player.setHandleAudioBecomingNoisy(true)
        runCatching { player.setSeekParameters(SeekParameters.CLOSEST_SYNC) }
        runCatching {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setSelectUndeterminedTextLanguage(true)
                .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
                .build()
        }
        if (config.roomCode.isNotBlank() || config.hostIp.isNotBlank()) {
            runCatching { RoomHistory.remember(app, config) }
        }
        if (config.mode == WatchMode.LAN_HOST) {
            videoServer = LanVideoServer(app)
        }
        refreshLibrary()
        if (config.bothLocal && config.mediaKind == MediaKind.VIDEO && !config.localCopyUri.isNullOrBlank()) {
            val videoUri = config.localCopyUri
            val videoName = config.localCopyName?.takeIf { it.isNotBlank() } ?: "Video"
            runCatching { useBothLocalVideo(LocalVideo(videoUri, videoName, 0L, "video/*")) }
        }
        startLink()
        scope.launch {
            while (isActive) {
                delay(400)
                updateSnapshot()
            }
        }
        scope.launch {
            while (isActive) {
                delay(500)
                housekeeping()
            }
        }
        android.util.Log.i("WMT", "VM init done mode=${config.mode}")
    }

    // ------------------------------------------------------------------ transport

    private fun startLink() {
        link?.stop()
        val newLink: RoomLink = when (config.mode) {
            WatchMode.ONLINE_HOST, WatchMode.ONLINE_GUEST -> OnlineLink(
                roomCode = config.roomCode,
                clientId = clientId,
                scope = scope,
                emit = ::onLinkEvent,
                makeHello = { buildHello() }
            )
            WatchMode.LAN_HOST -> LanHostLink(videoServer!!, scope, ::onLinkEvent)
            WatchMode.LAN_GUEST -> LanGuestLink(config.hostIp, config.hostPort, scope, ::onLinkEvent)
        }
        link = newLink
        newLink.start()
    }

    private fun isOnline(): Boolean =
        config.mode == WatchMode.ONLINE_HOST || config.mode == WatchMode.ONLINE_GUEST

    private fun isLan(): Boolean =
        config.mode == WatchMode.LAN_HOST || config.mode == WatchMode.LAN_GUEST

    private fun buildHello(): JSONObject {
        val ts = System.currentTimeMillis()
        synchronized(helloSentTs) {
            helloSentTs.add(ts)
            while (helloSentTs.size > 16) helloSentTs.remove(helloSentTs.first())
        }
        return JSONObject()
            .put("t", "hello")
            .put("from", clientId)
            .put("name", myName)
            .put("role", if (isHost) "host" else "guest")
            .put("typing", typingLocal)
            .put("ts", ts)
    }

    private fun send(json: JSONObject) {
        if (closed) return
        if (!json.has("from")) json.put("from", clientId)
        if (!json.has("name")) json.put("name", myName)
        val l = link ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            l.send(json)
        } else {
            mainHandler.post { if (!closed) link?.send(json) }
        }
    }

    private fun sendPresence() {
        send(JSONObject().put("t", "presence").put("typing", typingLocal))
    }

    private fun onLinkEvent(event: LinkEvent) {
        if (closed) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            handleLinkEvent(event)
        } else {
            mainHandler.post { if (!closed) handleLinkEvent(event) }
        }
    }

    private fun handleLinkEvent(event: LinkEvent) {
        when (event) {
            is LinkEvent.Phase -> onPhase(event)
            is LinkEvent.Message -> onMessage(event.json)
            is LinkEvent.HostReady -> {
                _ui.update { it.copy(hostIps = event.ips) }
            }
            is LinkEvent.GuestAddress -> {
                lanGuestHostIp = event.hostIp
                lanHttpPort = event.httpPort
                if (currentKind == "lan") {
                    currentSourceJson = buildLocalSourceJson()
                }
            }
        }
    }

    private fun onPhase(event: LinkEvent.Phase) {
        when (event.phase) {
            LinkPhase.CONNECTING -> {
                transportReady = false
                val wasReady = everReady
                _ui.update { it.copy(conn = if (wasReady) ConnState.RECONNECTING else ConnState.CONNECTING) }
            }
            LinkPhase.READY -> {
                transportReady = true
                everReady = true
                _ui.update {
                    it.copy(conn = if (peers.isNotEmpty()) ConnState.CONNECTED else ConnState.WAITING_PEER)
                }
                send(buildHello())
                if (!isHost) send(JSONObject().put("t", "state_req"))
                if (pendingInitialVideoBroadcast && currentSourceJson != null) {
                    pendingInitialVideoBroadcast = false
                    send(JSONObject().put("t", "source").put("source", currentSourceJson))
                }
                if (pendingInitialMusicUpload && !config.localCopyUri.isNullOrBlank()) {
                    pendingInitialMusicUpload = false
                    val uri = Uri.parse(config.localCopyUri)
                    val name = config.localCopyName?.takeIf { it.isNotBlank() }
                        ?: uri.lastPathSegment?.takeIf { it.isNotBlank() }
                        ?: "music.mp3"
                    uploadMusicBatchAndBroadcast(listOf(uri to name))
                }
            }
            LinkPhase.PEER_ONLINE -> {
                transportReady = true
                _ui.update { it.copy(conn = ConnState.CONNECTED) }
                send(buildHello())
                if (!isHost) send(JSONObject().put("t", "state_req"))
            }
            LinkPhase.PEER_OFFLINE -> {
                if (config.mode == WatchMode.LAN_HOST) {
                    clearAllPeers()
                    _ui.update { it.copy(conn = ConnState.WAITING_PEER) }
                } else if (config.mode == WatchMode.LAN_GUEST) {
                    clearAllPeers()
                    _ui.update { it.copy(conn = ConnState.ERROR) }
                }
            }
            LinkPhase.ERROR -> {
                transportReady = false
                _ui.update { it.copy(conn = ConnState.ERROR) }
            }
        }
    }

    private fun clearAllPeers() {
        peers.clear()
        stopIncomingScreen()
        updateParticipantsUi()
    }

    // ------------------------------------------------------------------ participants & messages

    private fun masterId(): String = if (isHost) clientId else (hostId ?: SyncPolicy.masterId(clientId, peers.keys))

    private fun isMasterNow(): Boolean = masterId() == clientId

    private fun peerName(id: String): String? = peers[id]?.name

    private fun updateParticipantsUi() {
        val master = masterId()
        val now = SystemClock.elapsedRealtime()
        val list = ArrayList<ParticipantUi>(peers.size + 1)
        list.add(ParticipantUi(clientId, myName, isMe = true, isMaster = master == clientId, online = true))
        for (p in peers.values) {
            list.add(ParticipantUi(p.id, p.name, isMe = false, isMaster = master == p.id, online = true))
        }
        val typing = peers.values.filter { it.typing && it.typingUntil > now }.map { it.name }
        _ui.update {
            val newConn = when {
                !transportReady -> it.conn
                peers.isNotEmpty() -> ConnState.CONNECTED
                it.conn == ConnState.CONNECTED -> ConnState.WAITING_PEER
                else -> it.conn
            }
            it.copy(
                participants = list,
                peerOnline = peers.isNotEmpty(),
                typingNames = typing,
                conn = newConn
            )
        }
    }

    private fun onMessage(json: JSONObject) {
        val type = json.optString("t")
        if (type == "room_full") {
            _ui.update { it.copy(roomFull = true) }
            return
        }
        if (type == "room_closed") {
            runCatching { RoomHistory.markClosed(app, config.roomCode) }
            _ui.update { it.copy(roomClosed = true) }
            return
        }
        val from = json.optString("from")
        if (from.isEmpty() || from == clientId) return
        val to = json.optString("to")
        if (to.isNotEmpty() && to != clientId) return
        if (from in blockedIds) return
        val now = SystemClock.elapsedRealtime()
        val msgName = json.optString("name").trim()
        if (type == "kick") {
            if (!isHost && to == clientId) _ui.update { it.copy(kicked = true) }
            return
        }
        var peer = peers[from]
        if (peer == null) {
            if (isHost) {
                if (peers.size >= SyncPolicy.MAX_PARTICIPANTS - 1) {
                    send(JSONObject().put("t", "full").put("to", from))
                    return
                }
                val fallback = if (json.optString("role") == "host") app.getString(R.string.voice_badge_host) else app.getString(R.string.guest_name)
                val accepted = Peer(from, msgName.ifBlank { fallback }, now)
                peers[from] = accepted
                ChatNotifier.notifyMember(app, accepted.name, true)
                send(JSONObject().put("t", "join_ok").put("to", from).put("name", myName).put("role", "host"))
                sendStateTo(from)
                updateParticipantsUi()
                if (type == "hello" || type == "presence" || type == "state_req") return
            }
            if (peers.size >= SyncPolicy.MAX_PARTICIPANTS - 1) {
                blockedIds.add(from)
                if (to.isEmpty()) {
                    send(JSONObject().put("t", "full").put("to", from))
                }
                return
            }
            val isHostMsg = json.optString("role") == "host"
            if (isHostMsg) hostId = from
            val fallback = if (isHostMsg) app.getString(R.string.voice_badge_host) else app.getString(R.string.guest_name)
            peer = Peer(from, msgName.ifBlank { fallback }, now, isHostRole = isHostMsg)
            peers[from] = peer
            ChatNotifier.notifyMember(app, peer.name, true)
            if (isHost) sendStateTo(from)
            updateParticipantsUi()
        } else {
            peer.lastSeen = now
            if (json.optString("role") == "host") { peer.isHostRole = true; hostId = from }
            if (msgName.isNotBlank() && msgName != peer.name) {
                peer.name = msgName
                updateParticipantsUi()
            }
        }
        val p = peer
        var dirty = false
        if (json.has("typing")) {
            val wasTyping = p.typing
            val newTyping = json.optBoolean("typing", false)
            p.typing = newTyping
            p.typingUntil = if (newTyping) now + 4500L else 0L
            if (newTyping && !wasTyping) onSomeoneStartedTalking()
            dirty = true
        }
        when (type) {
            "hello" -> {
                val ts = json.optLong("ts", 0L)
                if (ts > 0L) send(JSONObject().put("t", "time").put("to", from).put("echoTs", ts).put("ts", System.currentTimeMillis()))
            }
            "state_req" -> if (isHost) sendStateTo(from)
            "presence" -> Unit
            "time" -> {
                val echo = json.optLong("echoTs", 0L)
                val remoteTs = json.optLong("ts", 0L)
                val known = synchronized(helloSentTs) { helloSentTs.remove(echo) }
                if (known && echo > 0L && remoteTs > 0L) {
                    clockOffsetMs = SyncPolicy.estimateClockOffset(echo, remoteTs, echo, System.currentTimeMillis())
                    hasClockSync = true
                }
            }
            "music_req" -> handleMusicRequest(from, json)
            "music_q" -> handleMusicBroadcast(json)
            "music_nack" -> {
                if (to == clientId) Toast.makeText(app, musicNackText(json.optString("reason")), Toast.LENGTH_SHORT).show()
            }
            "music_ready" -> {
                val tid = json.optString("trackId")
                if (tid.isNotEmpty() && json.optBoolean("ready", true)) {
                    val fp = json.optJSONObject("fp")
                    if (fp != null) {
                        val list = _ui.value.musicTracks.map { t ->
                            if (t.id == tid && t.kind == "both" && !t.isReady) t.copy(fpName = fp.optString("name", t.fpName), fpSize = fp.optLong("size", t.fpSize), fpDurMs = fp.optLong("durMs", t.fpDurMs)) else t
                        }
                        _ui.update { it.copy(musicTracks = list) }
                    }
                }
            }
            "chat" -> {
                val text = json.optString("text").trim()
                if (text.isNotEmpty()) {
                    val cut = text.take(2000)
                    addChatMessage(cut, mine = false, senderName = p.name)
                    ChatNotifier.notifyChatMessage(app, p.name, cut)
                }
            }
            "lyrics" -> {
                // Song lyrics do not belong in the Film Room overlay.
            }
            "music_list" -> {
                // Legacy bridge: old clients send a full list; only the master applies it and re-broadcasts v2.
                if (isMasterNow()) {
                    val arr = json.optJSONArray("tracks")
                    val models = ArrayList<MusicTrackModel>()
                    if (arr != null) for (i in 0 until arr.length()) {
                        if (models.size >= MusicQueue.MAX_TRACKS) break
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim(); val url = o.optString("url").trim()
                        if (id.isNotEmpty() && url.isNotEmpty()) models.add(MusicTrackModel(id, "url", o.optString("title").ifBlank { url }, "", url, o.optString("uploader")))
                    }
                    val res = MusicQueue.reduce(musicQueueState, "replace_all", "legacy-${from.take(8)}", tracks = models, by = p.name, isMaster = true, web = false)
                    if (res.ok) {
                        applyMusicQueueState(res.state, pause = res.pause, reason = res.reason)
                        broadcastMusicQueue(res.reason)
                    }
                }
            }
            "reaction" -> {
                val key = json.optString("emoji").trim()
                val txt = json.optString("text").trim()
                if (key in WMT_REACTION_KEYS) addReaction(key, "", mine = false, senderName = p.name)
                else if (txt in WMT_QUICK_TEXT_SET) addReaction("", txt, mine = false, senderName = p.name)
            }
            "sync" -> applyRemoteSync(json.optLong("pos", 0L), json.optBoolean("playing", false), json.optBoolean("seek", false))
            "tick" -> if (!isMasterNow()) applyTick(json.optLong("pos", 0L), json.optBoolean("playing", false), json.optLong("at", 0L))
            "source" -> {
                val src = json.optJSONObject("source")
                if (src != null) {
                    if (config.mode == WatchMode.LAN_HOST && src.optString("kind") != "lan") {
                        // LAN host is the source authority.
                    } else {
                        currentSourceJson = src
                        val tid = src.optString("trackId", "")
                        if (tid.isNotEmpty() && config.mediaKind == MediaKind.MUSIC) {
                            musicQueueState = musicQueueState.copy(cur = tid)
                            _ui.update { it.copy(currentTrackId = tid) }
                        }
                        applySourceInternal(src)
                    }
                }
            }
            "state" -> {
                val mq = json.optJSONObject("musicQ")
                if (mq != null && config.mediaKind == MediaKind.MUSIC) {
                    val parsed = parseMusicQueue(mq)
                    if (parsed.rev > musicQueueState.rev) applyMusicQueueState(parsed, pause = mq.optString("reason") in setOf("current_removed", "replaced"), reason = mq.optString("reason"))
                }
                if (json.has("lyricsText") && !isMusicRoom()) {
                    val lt = json.optString("lyricsText").take(60000)
                    val ltitle = json.optString("lyricsTitle").trim().take(80)
                    _ui.update { it.copy(lyricsText = lt, lyricsTitle = ltitle) }
                }
                val mArr = json.optJSONArray("musicTracks")
                if (mArr != null && mq == null && mArr.length() > 0 && musicQueueState.rev == 0) {
                    val models = ArrayList<MusicTrackModel>()
                    for (i in 0 until mArr.length()) {
                        if (models.size >= MusicQueue.MAX_TRACKS) break
                        val o = mArr.optJSONObject(i) ?: continue
                        parseTrackJson(o)?.let { models.add(it) }
                    }
                    val parsed = MusicQueueState(rev = 1, tracks = models, cur = models.firstOrNull()?.id ?: "", repeat = 0)
                    applyMusicQueueState(parsed, pause = false, reason = "state")
                }
                val prevLoadedKey = loadedKey
                val src = json.optJSONObject("source")
                if (src != null) {
                    currentSourceJson = src
                    val tid = src.optString("trackId", "")
                    if (tid.isNotEmpty() && config.mediaKind == MediaKind.MUSIC) _ui.update { it.copy(currentTrackId = tid) }
                    applySourceInternal(src)
                }
                val sameSource = prevLoadedKey != null && prevLoadedKey == loadedKey
                val recentLocal = sameSource && (SystemClock.elapsedRealtime() - lastLocalActionAt < 2500L)
                if (hasLoaded && !sleepHold && !recentLocal) {
                    val playing = json.optBoolean("playing", false)
                    val pos = json.optLong("pos", 0L).coerceAtLeast(0L)
                    val samePlayState = (player.playWhenReady && player.playbackState != Player.STATE_ENDED) == playing
                    val drift = kotlin.math.abs(player.currentPosition.coerceAtLeast(0L) - pos)
                    if (!samePlayState || drift > 1400L || pos == 0L) {
                        player.seekTo(pos)
                        lastRemoteSeekAt = SystemClock.elapsedRealtime()
                    }
                    if (playing) player.play() else player.pause()
                    updateSnapshot()
                }
            }
            "full" -> if (to == clientId) _ui.update { it.copy(roomFull = true) }
            "bye" -> removePeer(from)
        }
        if (dirty) updateParticipantsUi()
    }

    private fun removePeer(id: String) {
        val removed = peers.remove(id) ?: return
        ChatNotifier.notifyMember(app, removed.name, false)
        updateParticipantsUi()
    }

    private fun sendStateTo(toId: String) {
        val msg = JSONObject()
            .put("t", "state")
            .put("to", toId)
            .put("playing", hasLoaded && player.playWhenReady && player.playbackState != Player.STATE_ENDED)
            .put("pos", if (hasLoaded) player.currentPosition.coerceAtLeast(0L) else 0L)
        val src = currentSourceJson
        if (src != null) msg.put("source", src) else msg.put("source", JSONObject.NULL)
        if (!isMusicRoom() && _ui.value.lyricsText.isNotEmpty()) {
            msg.put("lyricsText", _ui.value.lyricsText).put("lyricsTitle", _ui.value.lyricsTitle)
        }
        if (_ui.value.musicTracks.isNotEmpty()) {
            msg.put("musicTracks", musicTracksJson(_ui.value.musicTracks))
        }
        if (config.mediaKind == MediaKind.MUSIC) {
            msg.put("musicQ", musicQueueJson(musicQueueState))
        }
        send(msg)
    }

    private fun onSomeoneStartedTalking() {
        if (!hasLoaded || isMusicRoom()) return
        // Ignore stale typing presences that arrive right after the local user pressed play.
        if (SystemClock.elapsedRealtime() - lastLocalActionAt < 1500L) return
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            player.pause()
            updateSnapshot()
        }
    }

    private fun pauseForTalk() {
        if (!hasLoaded || isMusicRoom()) return
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.pause()
            lastLocalActionAt = SystemClock.elapsedRealtime()
            broadcastSync(pos, false)
            updateSnapshot()
        }
    }

    private fun housekeeping() {
        if (closed) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastHelloAt >= SyncPolicy.HEARTBEAT_MS) {
            lastHelloAt = now
            send(buildHello())
        }
        var changed = false
        val expired = ArrayList<String>()
        for (p in peers.values) {
            if (now - p.lastSeen > SyncPolicy.PEER_TIMEOUT_MS) {
                expired.add(p.id)
            } else if (p.typing && p.typingUntil in 1..now) {
                p.typing = false
                p.typingUntil = 0L
                changed = true
            }
        }
        for (id in expired) {
            val gone = peers.remove(id)
            if (gone != null) ChatNotifier.notifyMember(app, gone.name, false)
            if (screenSenderId == id) stopIncomingScreen()
            changed = true
        }
        if (changed) updateParticipantsUi()
        if (isMasterNow() && hasLoaded && transportReady && peers.isNotEmpty() && now - lastTickAt >= SyncPolicy.TICK_MS) {
            lastTickAt = now
            send(
                JSONObject().put("t", "tick")
                    .put("pos", player.currentPosition.coerceAtLeast(0L))
                    .put("playing", wantsToPlay())
                    .put("at", System.currentTimeMillis())
            )
        }
        if (!isMusicRoom() && hasLoaded && now - lastProgressSaveAt >= 1000L) {
            saveVideoProgress()
        }
        val typingNow = peers.values.filter { it.typing && it.typingUntil > now }.map { it.name }
        if (typingNow != _ui.value.typingNames) _ui.update { it.copy(typingNames = typingNow) }
    }

    private fun saveVideoProgress(completed: Boolean = false) {
        if (isMusicRoom()) return
        val key = progressKey ?: return
        if (!hasLoaded) return
        val rawDur = player.duration
        val dur = if (rawDur == C.TIME_UNSET || rawDur <= 0L) _ui.value.durationMs else rawDur
        if (dur <= 0L) return
        val pos = if (completed || player.playbackState == Player.STATE_ENDED) {
            dur
        } else {
            player.currentPosition.coerceAtLeast(0L)
        }
        if (pos <= 0L && !completed) return
        VideoProgressStore.save(app, key, pos, dur)
        lastProgressSaveAt = SystemClock.elapsedRealtime()
    }

    // ------------------------------------------------------------------ source selection

    private fun buildLocalSourceJson(): JSONObject? {
        val ip = if (config.mode == WatchMode.LAN_HOST) lanGuestHostIp else (lanGuestHostIp ?: localIpv4Addresses().firstOrNull())
        if (ip == null || lanHttpPort <= 0) return null
        return JSONObject()
            .put("kind", "lan")
            .put("url", "http://$ip:$lanHttpPort/video")
            .put("title", currentTitle ?: "video")
    }

    private fun ensureVideoServerStarted() {
        val existing = videoServer
        if (existing != null && lanHttpPort > 0) return
        val server = existing ?: LanVideoServer(app).also { videoServer = it }
        runCatching { lanHttpPort = server.start() }.onFailure {
            Toast.makeText(app, R.string.watch_error_playback, Toast.LENGTH_LONG).show()
        }
    }

    private fun buildMediaItem(uri: String): MediaItem {
        val clean = uri.trim()
        val builder = MediaItem.Builder().setUri(clean)
        val lower = clean.lowercase()
        val decodedLower = runCatching { java.net.URLDecoder.decode(lower, "UTF-8") }.getOrDefault(lower)
        if (Regex("\\.m3u8(\\?|$|&)").containsMatchIn(lower) || Regex("\\.m3u8(\\?|$|&)").containsMatchIn(decodedLower)) {
            builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        val sub = externalSubtitle
        if (sub != null && externalCues.isEmpty()) {
            val config = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.uri))
                .setMimeType(sub.mime)
                .setLanguage("und")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(config))
        }
        return builder.build()
    }

    private fun setMedia(uri: String) {
        // Any room video or room music starts here: stop local background music so they never overlap.
        MusicPlaybackService.stopForOtherMedia(app)
        if (!isMusicRoom()) {
            if (progressKey != null && progressKey != uri) saveVideoProgress()
            progressKey = uri
            val canResume = isMasterNow()
            val saved = if (canResume) VideoProgressStore.get(app, uri) else null
            resumeTargetMs = saved?.let { p ->
                if (!p.completed && p.durMs > 0L && p.posMs in 1500L until p.durMs) p.posMs else 0L
            } ?: 0L
            resumeApplied = !canResume
        } else {
            progressKey = null
            resumeTargetMs = 0L
            resumeApplied = true
        }
        bufferedEmbeddedCues.clear()
        currentPlayUri = uri
        autoSelectedSubKey = null
        player.setMediaItem(buildMediaItem(uri))
        player.prepare()
    }

    private fun updateSubtitleTracks(tracks: Tracks) {
        val list = ArrayList<SubtitleTrackUi>()
        val groups = tracks.groups
        for (i in groups.indices) {
            val g = groups[i]
            if (g.type != C.TRACK_TYPE_TEXT || g.length <= 0) continue
            val fmt = g.mediaTrackGroup.getFormat(0)
            val label = fmt.label?.takeIf { it.isNotBlank() }
                ?: fmt.language?.takeIf { it.isNotBlank() && it != "und" }
                ?: app.getString(R.string.subtitle_track_n, list.size + 1)
            list.add(SubtitleTrackUi(i, label, g.isSelected))
        }
        val mediaKey = currentPlayUri
        if (
            !_ui.value.subtitlesOff &&
            externalSubtitle == null &&
            list.isNotEmpty() &&
            list.none { it.selected } &&
            mediaKey != null &&
            autoSelectedSubKey != mediaKey
        ) {
            autoSelectedSubKey = mediaKey
            val preferred = list.firstOrNull { tr ->
                val lang = groups.getOrNull(tr.groupIndex)?.mediaTrackGroup?.getFormat(0)?.language?.lowercase().orEmpty()
                lang == "fa" || lang == "per" || lang == "fas"
            } ?: list.firstOrNull { tr ->
                val lang = groups.getOrNull(tr.groupIndex)?.mediaTrackGroup?.getFormat(0)?.language?.lowercase().orEmpty()
                lang == "en" || lang == "eng"
            } ?: list.first()
            val g = groups[preferred.groupIndex]
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setSelectUndeterminedTextLanguage(true)
                .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
                .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, 0))
                .build()
            val updated = list.map { it.copy(selected = it.groupIndex == preferred.groupIndex) }
            _ui.update { it.copy(subtitleTracks = updated) }
            return
        }
        _ui.update { it.copy(subtitleTracks = list) }
    }

    fun turnSubtitlesOff() {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        _ui.update { it.copy(subtitlesOff = true, cueText = "") }
    }

    fun selectSubtitleTrack(groupIndex: Int) {
        val groups = player.currentTracks.groups
        if (groupIndex !in groups.indices) return
        val g = groups[groupIndex]
        if (g.type != C.TRACK_TYPE_TEXT || g.length <= 0) return
        externalCues = emptyList()
        externalSubtitle = null
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, 0))
            .build()
        _ui.update { it.copy(subtitlesOff = false, externalSubtitleName = null) }
    }

    fun enableSubtitlesAuto() {
        autoSelectedSubKey = null
        externalCues = emptyList()
        externalSubtitle = null
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setSelectUndeterminedTextLanguage(true)
            .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        _ui.update { it.copy(subtitlesOff = false, externalSubtitleName = null) }
        updateSubtitleTracks(player.currentTracks)
    }

    fun addExternalSubtitle(uri: Uri, name: String) {
        val lower = name.lowercase()
        val mime = when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
            else -> {
                Toast.makeText(app, R.string.subtitle_unsupported, Toast.LENGTH_LONG).show()
                return
            }
        }
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { app.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null) {
                Toast.makeText(app, R.string.subtitle_unsupported, Toast.LENGTH_LONG).show()
                return@launch
            }
            val parsed = withContext(Dispatchers.Default) {
                SubtitleParser.parse(SubtitleParser.decodeBytes(bytes))
            }
            externalSubtitle = ExternalSub(uri.toString(), mime, name)
            if (parsed.isNotEmpty()) {
                externalCues = parsed
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                _ui.update { it.copy(externalSubtitleName = name, subtitlesOff = false) }
                refreshCueText(player.currentPosition.coerceAtLeast(0L))
            } else {
                externalCues = emptyList()
                _ui.update { it.copy(externalSubtitleName = name, subtitlesOff = false) }
                reloadCurrentMedia(enableSubtitles = true)
            }
        }
    }

    fun removeExternalSubtitle() {
        if (externalSubtitle == null && externalCues.isEmpty()) return
        val hadLoadedCues = externalCues.isNotEmpty()
        externalSubtitle = null
        externalCues = emptyList()
        _ui.update { it.copy(externalSubtitleName = null, cueText = "") }
        if (hadLoadedCues) {
            autoSelectedSubKey = null
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setSelectUndeterminedTextLanguage(true)
                .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()
            updateSubtitleTracks(player.currentTracks)
        } else {
            reloadCurrentMedia(enableSubtitles = false)
        }
    }

    private fun reloadCurrentMedia(enableSubtitles: Boolean) {
        val uri = currentPlayUri ?: return
        val wasPlaying = player.playWhenReady
        val pos = player.currentPosition.coerceAtLeast(0L)
        player.pause()
        player.setMediaItem(buildMediaItem(uri))
        player.prepare()
        if (pos > 0) player.seekTo(pos)
        if (enableSubtitles) {
            autoSelectedSubKey = null
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setSelectUndeterminedTextLanguage(true)
                .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()
        }
        if (wasPlaying) player.play() else player.pause()
        lastRemoteSeekAt = SystemClock.elapsedRealtime()
        updateSnapshot()
    }

    private fun kindKey(): String = config.mediaKind.key

    fun refreshLibrary() {
        scope.launch {
            val list = withContext(Dispatchers.IO) { FilmLibrary.list(app, kindKey()) }
            if (!closed) _ui.update { it.copy(library = list) }
        }
    }

    fun addFilmToLibraryAndUse(uri: Uri) {
        if (_ui.value.libraryBusy) return
        _ui.update { it.copy(libraryBusy = true) }
        scope.launch {
            val film = withContext(Dispatchers.IO) { FilmLibrary.add(app, uri, kind = kindKey()) }
            val list = withContext(Dispatchers.IO) { FilmLibrary.list(app, kindKey()) }
            if (closed) return@launch
            _ui.update { it.copy(libraryBusy = false, library = list) }
            if (film == null) {
                Toast.makeText(app, R.string.library_add_failed, Toast.LENGTH_LONG).show()
            } else {
                useLibraryFilm(film)
            }
        }
    }

    fun deleteLibraryFilm(film: LibraryFilm) {
        scope.launch {
            withContext(Dispatchers.IO) { FilmLibrary.delete(app, film.id) }
            val list = withContext(Dispatchers.IO) { FilmLibrary.list(app, kindKey()) }
            if (!closed) _ui.update { it.copy(library = list) }
        }
    }

    fun renameLibraryFilm(film: LibraryFilm, newName: String) {
        scope.launch {
            withContext(Dispatchers.IO) { FilmLibrary.rename(app, film.id, newName) }
            val list = withContext(Dispatchers.IO) { FilmLibrary.list(app, kindKey()) }
            if (!closed) _ui.update { it.copy(library = list) }
        }
    }

    private fun isMusicRoom(): Boolean = config.mediaKind == MediaKind.MUSIC

    private fun musicNackText(reason: String): String = when (reason) {
        "full" -> app.getString(R.string.music_limit)
        "duplicate" -> app.getString(R.string.music_duplicate)
        "invalid", "https", "scheme", "too_large" -> app.getString(R.string.music_link_invalid)
        "stale" -> app.getString(R.string.music_queue_conflict)
        "missing" -> app.getString(R.string.music_track_missing)
        else -> app.getString(R.string.music_queue_failed)
    }

    private fun trackToModel(t: MusicTrackUi): MusicTrackModel = MusicTrackModel(
        id = t.id, kind = t.kind, title = t.title, artist = t.artist, url = t.url,
        uploader = t.uploader, durMs = t.durMs, fpName = t.fpName, fpSize = t.fpSize,
        fpDurMs = t.fpDurMs, coverB64 = t.coverB64
    )

    private fun modelToUi(m: MusicTrackModel): MusicTrackUi = MusicTrackUi(
        id = m.id, title = m.title, url = m.url, uploader = m.uploader, kind = m.kind,
        artist = m.artist, durMs = m.durMs, fpName = m.fpName, fpSize = m.fpSize,
        fpDurMs = m.fpDurMs, coverB64 = m.coverB64, localUri = musicLocalUris[m.id]
    )

    private fun parseTrackJson(o: JSONObject): MusicTrackModel? {
        val id = o.optString("id", "").trim().take(40)
        if (id.isEmpty()) return null
        val fp = o.optJSONObject("fp")
        val raw = MusicTrackModel(
            id = id,
            kind = o.optString("kind", "url").let { if (it in MusicQueue.KINDS) it else "url" },
            title = o.optString("title", ""),
            artist = o.optString("artist", ""),
            url = o.optString("url", ""),
            uploader = o.optString("uploader", o.optString("by", "")),
            durMs = o.optLong("durMs", 0L),
            fpName = fp?.optString("name", "") ?: o.optString("fpName", ""),
            fpSize = fp?.optLong("size", 0L) ?: o.optLong("fpSize", 0L),
            fpDurMs = fp?.optLong("durMs", 0L) ?: o.optLong("fpDurMs", 0L),
            coverB64 = o.optString("coverB64", "")
        )
        return MusicQueue.sanitizeTrack(raw, web = false)
    }

    private fun trackJson(t: MusicTrackModel): JSONObject {
        val o = JSONObject()
            .put("id", t.id).put("kind", t.kind).put("title", t.title).put("artist", t.artist)
            .put("url", t.url).put("uploader", t.uploader).put("durMs", t.durMs)
        if (t.kind == "both") {
            o.put("fp", JSONObject().put("name", t.fpName).put("size", t.fpSize).put("durMs", t.fpDurMs))
                .put("fpName", t.fpName).put("fpSize", t.fpSize).put("fpDurMs", t.fpDurMs)
        }
        if (t.coverB64.isNotEmpty()) o.put("coverB64", t.coverB64)
        return o
    }

    private fun musicQueueJson(state: MusicQueueState): JSONObject {
        val arr = JSONArray()
        state.tracks.forEach { arr.put(trackJson(it)) }
        return JSONObject()
            .put("rev", state.rev).put("tracks", arr).put("cur", state.cur)
            .put("repeat", state.repeat).put("reason", "state")
    }

    private fun parseMusicQueue(o: JSONObject): MusicQueueState {
        val arr = o.optJSONArray("tracks")
        val list = ArrayList<MusicTrackModel>()
        if (arr != null) for (i in 0 until arr.length()) {
            if (list.size >= MusicQueue.MAX_TRACKS) break
            val t = arr.optJSONObject(i)?.let { parseTrackJson(it) } ?: continue
            if (list.none { it.id == t.id }) list.add(t)
        }
        val curRaw = o.optString("cur", "")
        val cur = if (list.any { it.id == curRaw }) curRaw else (list.firstOrNull()?.id ?: "")
        return MusicQueueState(
            rev = o.optInt("rev", 0).coerceAtLeast(0),
            tracks = list,
            cur = cur,
            repeat = o.optInt("repeat", 0).coerceIn(0, 2)
        )
    }

    private fun refreshMusicUi() {
        val state = musicQueueState
        val mapped = state.tracks.map { modelToUi(it) }
        _ui.update {
            it.copy(
                musicTracks = mapped,
                currentTrackId = if (isMusicRoom()) state.cur else it.currentTrackId,
                musicRev = state.rev,
                musicRepeat = state.repeat
            )
        }
    }

    /** Apply a validated queue state. Removing/replacing the current track stops every player. */
    private fun applyMusicQueueState(newState: MusicQueueState, pause: Boolean, reason: String) {
        musicQueueState = newState
        val ids = newState.tracks.map { it.id }.toSet()
        musicLocalUris.keys.retainAll(ids)
        if (pause) stopMusicSourceForQueue()
        refreshMusicUi()
        // Both-have-file tracks: auto-match against this device's MediaStore audio.
        newState.tracks.filter { it.kind == "both" && it.id !in musicLocalUris }.forEach { t ->
            scope.launch {
                val found = withContext(Dispatchers.IO) {
                    runCatching {
                        DeviceMediaStore.listAudio(app, 1000).firstOrNull { m ->
                            MusicQueue.sameFingerprint(MusicQueue.normalizeFpName(m.name), m.size, m.durationMs, t.fpName, t.fpSize, t.fpDurMs)
                        }
                    }.getOrNull()
                }
                if (!closed && found != null && musicQueueState.tracks.any { it.id == t.id }) {
                    musicLocalUris[t.id] = found.uri.toString()
                    refreshMusicUi()
                }
            }
        }
    }

    private fun stopMusicSourceForQueue() {
        if (!isMusicRoom()) return
        val wasLoaded = hasLoaded
        if (wasLoaded) runCatching { player.pause(); player.clearMediaItems() }
        hasLoaded = false
        loadedKey = null
        currentSourceJson = null
        currentKind = null
        currentUrl = null
        currentTitle = null
        _ui.update {
            it.copy(
                hasSource = false, source = null, isPlaying = false, isBuffering = false,
                isEnded = false, positionMs = 0L, durationMs = 0L
            )
        }
    }

    private fun broadcastMusicQueue(reason: String, reqId: String = "") {
        val state = musicQueueState
        val msg = JSONObject()
            .put("t", "music_q")
            .put("rev", state.rev)
            .put("cur", state.cur)
            .put("repeat", state.repeat)
            .put("reqId", reqId)
            .put("by", myName)
            .put("reason", reason)
            .put("tracks", JSONArray().also { arr -> state.tracks.forEach { arr.put(trackJson(it)) } })
        send(msg)
        if (isMusicRoom()) link?.sendRetainedMusic(msg)
        // Legacy clients still receive music_list (url tracks only).
        send(JSONObject().put("t", "music_list").put("tracks", musicTracksJson(_ui.value.musicTracks)))
    }

    private fun newMusicReqId(): String = "q-${clientId.take(6)}-${++musicReqCounter}"

    private fun sendMusicRequest(op: String, reqId: String, tracks: List<MusicTrackModel> = emptyList(), ids: List<String> = emptyList(), cur: String = "", repeat: Int = 0, includeBaseRev: Boolean = true) {
        val msg = JSONObject().put("t", "music_req").put("to", masterId()).put("reqId", reqId).put("op", op)
        if (includeBaseRev) msg.put("baseRev", musicQueueState.rev)
        if (tracks.isNotEmpty()) msg.put("tracks", JSONArray().also { arr -> tracks.forEach { arr.put(trackJson(it)) } })
        if (ids.isNotEmpty()) msg.put("ids", JSONArray().also { arr -> ids.forEach { arr.put(it) } })
        if ((op == "set_current" || op == "add") && cur.isNotEmpty()) msg.put("cur", cur)
        if (op == "set_repeat") msg.put("repeat", repeat)
        send(msg)
    }

    /** Send a queue request. Master applies via the pure reducer; guests wait for the single-writer broadcast. */
    fun requestMusic(
        op: String,
        tracks: List<MusicTrackModel> = emptyList(),
        ids: List<String> = emptyList(),
        cur: String = "",
        repeat: Int = 0,
        onError: ((String) -> Unit)? = null
    ) {
        if (closed) return
        val reqId = newMusicReqId()
        if (isMasterNow()) {
            val res = MusicQueue.reduce(
                musicQueueState, op, reqId, baseRev = null, tracks = tracks, ids = ids, cur = cur, repeat = repeat,
                by = myName, seenReqIds = musicSeenReqIds, isMaster = true, web = false
            )
            if (!res.ok) {
                onError?.invoke(res.nackReason ?: "invalid")
                return
            }
            musicSeenReqIds.add(reqId)
            while (musicSeenReqIds.size > 100) musicSeenReqIds.remove(musicSeenReqIds.first())
            applyMusicQueueState(res.state, res.pause, res.reason)
            broadcastMusicQueue(res.reason, reqId)
        } else {
            // Optimistic failure only for obvious local validation; authoritative check is on master.
            sendMusicRequest(op, reqId, tracks, ids, cur, repeat, includeBaseRev = false)
        }
    }

    private fun handleMusicRequest(from: String, json: JSONObject) {
        if (!isMasterNow()) return
        val reqId = json.optString("reqId", "").take(48)
        val op = json.optString("op", "")
        val arr = json.optJSONArray("tracks")
        val tracks = ArrayList<MusicTrackModel>()
        if (arr != null) for (i in 0 until arr.length()) {
            if (tracks.size >= MusicQueue.MAX_TRACKS) break
            arr.optJSONObject(i)?.let { parseTrackJson(it) }?.let { tracks.add(it) }
        }
        val ids = ArrayList<String>()
        val ia = json.optJSONArray("ids")
        if (ia != null) for (i in 0 until ia.length()) {
            if (ids.size >= MusicQueue.MAX_TRACKS) break
            ia.optString(i).takeIf { it.isNotBlank() }?.let { ids.add(it) }
        }
        val baseRev = if (json.has("baseRev")) json.optInt("baseRev", -1).takeIf { it >= 0 } else null
        val res = MusicQueue.reduce(
            musicQueueState, op, reqId, baseRev = baseRev, tracks = tracks, ids = ids,
            cur = json.optString("cur", ""), repeat = json.optInt("repeat", 0),
            by = peers[from]?.name ?: json.optString("name", ""), seenReqIds = musicSeenReqIds,
            isMaster = true, web = false
        )
        if (!res.ok) {
            send(JSONObject().put("t", "music_nack").put("to", from).put("reqId", reqId).put("reason", res.nackReason ?: "invalid"))
            return
        }
        if (reqId.isNotEmpty()) {
            musicSeenReqIds.add(reqId)
            while (musicSeenReqIds.size > 100) musicSeenReqIds.remove(musicSeenReqIds.first())
        }
        applyMusicQueueState(res.state, res.pause, res.reason)
        broadcastMusicQueue(res.reason, reqId)
    }

    private fun handleMusicBroadcast(json: JSONObject) {
        val parsed = parseMusicQueue(json)
        // Allow master to restore a retained music queue when joining with an empty queue (rev == 0).
        if (isMasterNow() && (musicQueueState.rev > 0 || parsed.rev <= 0)) return
        if (parsed.rev <= musicQueueState.rev) return
        val reason = json.optString("reason", "")
        applyMusicQueueState(parsed, pause = reason == "current_removed" || reason == "replaced", reason = reason)
    }

    private fun parseFpFromArray(json: JSONObject): List<String> {
        val arr = json.optJSONArray("links") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) { val v = arr.optString(i).trim(); if (v.isNotEmpty()) out.add(v) }
        return out
    }

    fun addMusicLinks(rawText: String, onResult: (String) -> Unit = {}) {
        if (closed || !isMusicRoom()) return
        val tokens = rawText.split(Regex("[\\r\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) { onResult("empty"); return }
        if (musicQueueState.tracks.size + tokens.size > MusicQueue.MAX_TRACKS) { onResult("full"); return }
        val models = ArrayList<MusicTrackModel>()
        for (line in tokens) {
            val url = MusicQueue.validateLink(line, web = false)
            if (url == null) { onResult("invalid"); return }
            val title = url.substringBefore('?').trimEnd('/').substringAfterLast('/').ifBlank { url }
            val id = "m" + UUID.randomUUID().toString().replace("-", "").take(12)
            models.add(MusicTrackModel(id, "url", title, "", url, myName))
        }
        requestMusic("add", tracks = models, onError = { reason -> onResult(reason) })
    }

    private fun queryAudioMeta(uri: Uri, fallbackName: String? = null): Tuple4<String, Long, Long, String>? {
        return runCatching {
            var name = fallbackName
            var size = 0L
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
            val mmr = MediaMetadataRetriever()
            var dur = 0L
            var artist = ""
            try {
                mmr.setDataSource(app, uri)
                dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: ""
            } finally { runCatching { mmr.release() } }
            val finalName = (name ?: uri.lastPathSegment ?: "music.mp3").trim().ifEmpty { "music.mp3" }
            if (size <= 0L && dur <= 0L) null else Tuple4(finalName, size, dur, artist)
        }.getOrNull()
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    /** Add "we both have this file" tracks. No upload, no copy; persistable URI permission only. */
    fun addBothMusic(uris: List<Uri>, onResult: (String) -> Unit = {}) {
        if (closed || !isMusicRoom() || uris.isEmpty()) return
        val remaining = MusicQueue.MAX_TRACKS - musicQueueState.tracks.size
        if (remaining <= 0) { onResult("full"); return }
        scope.launch {
            val models = withContext(Dispatchers.IO) {
                val out = ArrayList<MusicTrackModel>()
                for (uri in uris.take(remaining)) {
                    runCatching { app.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    val meta = queryAudioMeta(uri) ?: continue
                    val name = meta.a
                    val size = meta.b
                    val dur = meta.c
                    if (size <= 0L || dur <= 0L) continue
                    val fpName = MusicQueue.normalizeFpName(name)
                    val id = "b" + UUID.randomUUID().toString().replace("-", "").take(12)
                    val title = name.substringBeforeLast('.').ifBlank { name }.take(MusicQueue.MAX_TITLE)
                    val cover = runCatching { extractAudioMetaAndCover(uri, name).coverB64 }.getOrDefault("")
                    val m = MusicTrackModel(id, "both", title, meta.d.take(80), "", myName, dur, fpName, size, dur, cover)
                    musicLocalUris[id] = uri.toString()
                    out.add(m)
                }
                out
            }
            if (closed) return@launch
            if (models.isEmpty()) { onResult("invalid"); return@launch }
            requestMusic("add", tracks = models, onError = { r -> onResult(r) })
            refreshMusicUi()
        }
    }

    /** User picked their copy for an incoming "both" track: verify name + size + duration. */
    fun bindMusicLocal(trackId: String, uri: Uri, onResult: (String) -> Unit = {}) {
        val track = musicQueueState.tracks.firstOrNull { it.id == trackId } ?: return
        scope.launch {
            val meta = withContext(Dispatchers.IO) { queryAudioMeta(uri) }
            if (meta == null) { onResult("invalid"); return@launch }
            val ok = MusicQueue.sameFingerprint(MusicQueue.normalizeFpName(meta.a), meta.b, meta.c, track.fpName, track.fpSize, track.fpDurMs)
            if (!ok) { onResult("mismatch"); return@launch }
            runCatching { app.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            musicLocalUris[trackId] = uri.toString()
            refreshMusicUi()
            send(JSONObject().put("t", "music_ready").put("trackId", trackId).put("fp", JSONObject().put("name", track.fpName).put("size", track.fpSize).put("durMs", track.fpDurMs)))
            onResult("ok")
        }
    }

    fun setLyrics(raw: String, title: String = "") {
        if (closed || isMusicRoom()) return
        val text = normalizeLyrics(raw)
        val cleanTitle = title.trim().take(80)
        _ui.update { it.copy(lyricsText = text, lyricsTitle = cleanTitle) }
        send(JSONObject().put("t", "lyrics").put("text", text).put("title", cleanTitle))
    }

    fun clearLyrics() {
        if (closed || isMusicRoom()) return
        _ui.update { it.copy(lyricsText = "", lyricsTitle = "") }
        send(JSONObject().put("t", "lyrics").put("text", "").put("title", ""))
    }

    private fun musicTracksJson(tracks: List<MusicTrackUi>): JSONArray {
        val arr = JSONArray()
        tracks.forEach { t -> arr.put(trackJson(trackToModel(t))) }
        return arr
    }

    fun addMusicTracks(newTracks: List<MusicTrackUi>, cur: String = "") {
        if (closed || newTracks.isEmpty()) return
        val models = newTracks.map { t ->
            val fpName = if (t.kind == "both") MusicQueue.normalizeFpName(t.fpName.ifBlank { t.title }) else ""
            trackToModel(t).copy(uploader = t.uploader.ifBlank { myName }, fpName = fpName)
        }
        requestMusic("add", tracks = models, cur = cur)
    }

    fun removeMusicTrack(id: String) {
        if (closed) return
        requestMusic("remove", ids = listOf(id))
    }

    fun cycleMusicRepeat() {
        if (closed) return
        requestMusic("set_repeat", repeat = (musicQueueState.repeat + 1) % 3)
    }

    fun skipMusic(delta: Int) {
        if (closed || !isMusicRoom()) return
        val id = MusicQueue.step(musicQueueState, delta) ?: return
        val track = _ui.value.musicTracks.firstOrNull { it.id == id } ?: return
        playMusicTrack(track)
    }

    fun playMusicTrack(track: MusicTrackUi) {
        if (closed) return
        if (track.isBoth) {
            if (!track.isReady) {
                Toast.makeText(app, R.string.music_pick_copy, Toast.LENGTH_SHORT).show()
                return
            }
            requestMusic("set_current", cur = track.id)
            val src = JSONObject().put("kind", "both").put("trackId", track.id).put("title", track.title)
                .put("fp", JSONObject().put("name", track.fpName).put("size", track.fpSize).put("durMs", track.fpDurMs))
            currentSourceJson = src
            applySourceInternal(src)
            send(JSONObject().put("t", "source").put("source", src))
            player.play()
            lastLocalActionAt = SystemClock.elapsedRealtime()
            broadcastSync(0L, true, true)
            updateSnapshot()
            refreshMusicUi()
            return
        }
        val url = MusicQueue.validateLink(track.url, web = false) ?: return
        val src = JSONObject().put("kind", "url").put("url", url).put("title", track.title)
            .put("trackId", track.id).put("trackKind", if (track.kind == "up") "up" else "url")
        currentKind = "url"
        currentUrl = url
        currentTitle = track.title
        currentSourceJson = src
        loadedKey = sourceKey("url", url, track.id, url)
        hasLoaded = true
        player.pause()
        setMedia(url)
        _ui.update {
            it.copy(
                source = SourceUi(track.title, false, false), hasSource = true,
                playbackError = false, isEnded = false, positionMs = 0L, durationMs = 0L,
                currentTrackId = track.id
            )
        }
        requestMusic("set_current", cur = track.id)
        send(JSONObject().put("t", "source").put("source", src))
        player.play()
        lastLocalActionAt = SystemClock.elapsedRealtime()
        broadcastSync(0L, true, true)
        updateSnapshot()
        refreshMusicUi()
    }

    fun useLibraryFilm(film: LibraryFilm) {
        val video = LocalVideo(Uri.fromFile(java.io.File(film.path)).toString(), film.name, film.size, film.mime)
        if (config.bothLocal) {
            useBothLocalVideo(video)
        } else if (config.mode == WatchMode.LAN_GUEST) {
            useGuestLocalVideo(video)
        } else {
            playServedLocalVideo(video)
        }
    }

    private fun useBothLocalVideo(video: LocalVideo) {
        guestLocalUri = video.uri
        guestLocalName = video.name
        val src = JSONObject().put("kind", "both").put("title", video.name).put("url", "")
        currentKind = "both"
        currentTitle = video.name
        currentSourceJson = src
        loadedKey = sourceKey("both", "", "", video.uri)
        hasLoaded = true
        player.pause()
        setMedia(video.uri)
        _ui.update {
            it.copy(
                source = SourceUi(video.name, true, false),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        send(JSONObject().put("t", "source").put("source", src))
    }

    private fun playServedLocalVideo(video: LocalVideo) {
        if (config.bothLocal) {
            useBothLocalVideo(video)
            return
        }
        ensureVideoServerStarted()
        videoServer?.setSource(video)
        currentKind = "lan"
        currentTitle = video.name
        currentSourceJson = buildLocalSourceJson()
        loadedKey = sourceKey("lan", "", "", video.uri)
        hasLoaded = true
        player.pause()
        setMedia(video.uri)
        _ui.update {
            it.copy(
                source = SourceUi(video.name, true, false),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        currentSourceJson?.let { send(JSONObject().put("t", "source").put("source", it)) }
    }

    private fun normalizeMediaUrl(raw: String): String {
        val t = raw.trim()
        return when {
            t.startsWith("https://", ignoreCase = true) -> "https://" + t.substring(8)
            t.startsWith("http://", ignoreCase = true) -> "http://" + t.substring(7)
            else -> t
        }.replace(" ", "%20")
    }

    fun setUrlSource(raw: String) {
        val url = normalizeMediaUrl(raw)
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val title = url.substringBefore('?').trimEnd('/').substringAfterLast('/').ifBlank { url }
        val src = JSONObject().put("kind", "url").put("url", url).put("title", title)
        currentKind = "url"
        currentUrl = url
        currentTitle = title
        currentSourceJson = src
        loadedKey = sourceKey("url", url, "", url)
        triedProxyForUri = null
        hasLoaded = true
        setMedia(url)
        player.play()
        lastLocalActionAt = SystemClock.elapsedRealtime()
        _ui.update {
            it.copy(
                source = SourceUi(title, false, false),
                hasSource = true,
                playbackError = false,
                playbackErrorDetail = "",
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        send(JSONObject().put("t", "source").put("source", src))
        broadcastSync(0L, true, true)
        updateSnapshot()
    }

    fun onLocalFilePicked(uri: Uri) {
        scope.launch {
            val video = withContext(Dispatchers.IO) { queryLocalVideo(app, uri) }
            if (closed) return@launch
            if (video == null) {
                _ui.update { it.copy(playbackError = true) }
                return@launch
            }
            if (config.bothLocal) {
                useBothLocalVideo(video)
            } else if (config.mode == WatchMode.LAN_GUEST) {
                useGuestLocalVideo(video)
            } else {
                playServedLocalVideo(video)
            }
        }
    }

    private fun useGuestLocalVideo(video: LocalVideo) {
        guestLocalUri = video.uri
        guestLocalName = video.name
        val wasPlaying = player.playWhenReady
        val pos = player.currentPosition.coerceAtLeast(0L)
        val src = currentSourceJson
        if (src != null && src.optString("kind") == "lan") {
            loadedKey = null
            applySourceInternal(src)
            if (hasLoaded) {
                player.seekTo(pos)
                if (wasPlaying) player.play() else player.pause()
                lastRemoteSeekAt = SystemClock.elapsedRealtime()
                updateSnapshot()
            }
        } else if (!hasLoaded) {
            loadedKey = sourceKey("lan", "", "", video.uri)
            hasLoaded = true
            player.pause()
            setMedia(video.uri)
            _ui.update {
                it.copy(
                    source = SourceUi(video.name, true, false),
                    hasSource = true,
                    playbackError = false,
                    isEnded = false,
                    positionMs = 0L,
                    durationMs = 0L
                )
            }
        }
    }

    private fun applySourceInternal(src: JSONObject) {
        val kind = src.optString("kind", "url")
        val rawUrl = src.optString("url", "")
        val url = if (kind == "url" || kind == "lan") normalizeMediaUrl(rawUrl) else rawUrl
        val titleRaw = src.optString("title", "").ifBlank { url.ifBlank { "video" } }
        var playUri = url
        var displayTitle = titleRaw
        var isLocalFile = false
        var streamed = false
        if (kind == "lan") {
            val localUri = guestLocalUri
            if (localUri != null) {
                playUri = localUri
                displayTitle = guestLocalName ?: titleRaw
                isLocalFile = true
            } else {
                streamed = true
            }
        } else if (kind == "both") {
            val tid = src.optString("trackId", "")
            val localUri = if (config.mediaKind == MediaKind.MUSIC) musicLocalUris[tid] else guestLocalUri
            if (localUri != null) {
                playUri = localUri
                displayTitle = if (config.mediaKind == MediaKind.MUSIC) titleRaw else (guestLocalName ?: titleRaw)
                isLocalFile = true
            } else {
                currentKind = "both"
                currentTitle = titleRaw
                _ui.update { it.copy(source = SourceUi(titleRaw, true, false)) }
                return
            }
        }
        if (playUri.isBlank()) return
        currentKind = kind
        currentUrl = url
        currentTitle = displayTitle
        val key = sourceKey(kind, url, src.optString("trackId", ""), playUri)
        if (key == loadedKey && hasLoaded) {
            _ui.update { it.copy(source = SourceUi(displayTitle, isLocalFile, streamed)) }
            return
        }
        loadedKey = key
        triedProxyForUri = null
        hasLoaded = true
        player.pause()
        setMedia(playUri)
        _ui.update {
            it.copy(
                source = SourceUi(displayTitle, isLocalFile, streamed),
                hasSource = true,
                playbackError = false,
                playbackErrorDetail = "",
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
    }

    private fun sourceKey(kind: String, url: String, trackId: String, playUri: String): String =
        when (kind) {
            "both" -> "both|$trackId|$playUri"
            "lan" -> "lan|$playUri"
            else -> if (trackId.isNotEmpty()) "$kind|$trackId|$url" else "$kind|$url"
        }

    // ------------------------------------------------------------------ playback sync

    private fun wantsToPlay(): Boolean =
        hasLoaded && player.playWhenReady &&
            player.playbackState != Player.STATE_ENDED && player.playbackState != Player.STATE_IDLE

    private fun broadcastSync(pos: Long, playing: Boolean, seek: Boolean = false) {
        send(
            JSONObject()
                .put("t", "sync")
                .put("pos", pos.coerceAtLeast(0L))
                .put("playing", playing)
                .put("seek", seek)
                .put("at", System.currentTimeMillis())
        )
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes <= 0) {
            _ui.update { it.copy(sleepTimerEndMs = 0L) }
            return
        }
        val end = System.currentTimeMillis() + minutes * 60_000L
        _ui.update { it.copy(sleepTimerEndMs = end) }
        sleepTimerJob = scope.launch {
            val waitMs = (end - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(waitMs)
            sleepPauseAtTimer()
        }
    }

    private fun sleepPauseAtTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepHold = true
        _ui.update { it.copy(sleepTimerEndMs = 0L) }
        if (hasLoaded) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            if (isMasterNow() && peers.isNotEmpty()) broadcastSync(pos, false, false)
            runCatching { player.pause() }
            updateSnapshot()
        }
    }

    fun togglePlay() {
        if (!hasLoaded) return
        sleepHold = false
        val now = SystemClock.elapsedRealtime()
        setSpeed(1f)
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.play()
            lastLocalActionAt = now
            broadcastSync(0L, true, true)
        } else if (player.playWhenReady) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.pause()
            lastLocalActionAt = now
            broadcastSync(pos, false)
        } else {
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.play()
            lastLocalActionAt = now
            broadcastSync(pos, true)
        }
        updateSnapshot()
    }

    fun seekToPosition(ms: Long) {
        if (!hasLoaded) return
        sleepHold = false
        val duration = player.duration.let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        var target = ms.coerceAtLeast(0L)
        if (duration > 0) target = target.coerceAtMost(duration)
        setSpeed(1f)
        player.seekTo(target)
        lastLocalActionAt = SystemClock.elapsedRealtime()
        broadcastSync(target, wantsToPlay(), true)
        updateSnapshot()
    }

    fun skipBy(deltaMs: Long) {
        if (!hasLoaded) return
        seekToPosition(player.currentPosition + deltaMs)
    }

    private fun setSpeed(speed: Float) {
        val target = speed.coerceIn(0.9f, 1.1f)
        if (kotlin.math.abs(player.playbackParameters.speed - target) > 0.008f) {
            runCatching { player.setPlaybackSpeed(target) }
        }
    }

    private fun applyRemoteSync(pos: Long, playing: Boolean, seek: Boolean) {
        if (!hasLoaded) return
        val nowMs = SystemClock.elapsedRealtime()
        if (!playing && nowMs - lastLocalActionAt < 1500L) return
        if (!playing && sleepHold) return
        if (playing) sleepHold = false
        setSpeed(1f)
        val safePos = pos.coerceAtLeast(0L)
        val diff = kotlin.math.abs(player.currentPosition - safePos)
        if (seek || diff > 1800L) {
            player.seekTo(safePos)
            lastRemoteSeekAt = SystemClock.elapsedRealtime()
        }
        if (playing) player.play() else player.pause()
        updateSnapshot()
    }

    private fun applyTick(pos: Long, playing: Boolean, at: Long = 0L) {
        if (!hasLoaded || sleepHold) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLocalActionAt < 1600) return
        val safePos = pos.coerceAtLeast(0L)
        val lan = isLan()
        // Use simple latency compensation rather than wall-clock timestamps: phone/PC clock skew
        // previously produced wrong tick targets and repeated seeks/pauses when Android joined Web.
        val target = SyncPolicy.tickTarget(safePos, playing, if (lan) 25L else 120L)
        // Ticks only smooth drift while play/pause state already matches; explicit sync changes state.
        if (player.playWhenReady != playing) return
        val state = player.playbackState
        val ready = state == Player.STATE_READY || state == Player.STATE_ENDED
        val decision = SyncPolicy.decideSync(playing, target, player.currentPosition, ready, player.playWhenReady, now - lastRemoteSeekAt, lan)
        when (decision.action) {
            "seek" -> {
                setSpeed(1f)
                player.seekTo(decision.target)
                lastRemoteSeekAt = now
                updateSnapshot()
            }
            "rate" -> setSpeed(decision.rate)
            else -> if (!playing || !ready) setSpeed(1f)
        }
    }

    private fun refreshCueText(posMs: Long) {
        if (closed || !hasLoaded) return
        val cur = _ui.value
        if (cur.subtitlesOff) {
            if (cur.cueText.isNotEmpty()) _ui.update { it.copy(cueText = "") }
            return
        }
        val cues = externalCues
        if (cues.isEmpty()) return
        val next = runCatching { SubtitleParser.findTextAt(cues, posMs) }.getOrNull() ?: ""
        if (next != cur.cueText) runCatching { _ui.update { it.copy(cueText = next) } }
    }

    private fun updateSnapshot() {
        if (closed) return
        val state = player.playbackState
        val duration = player.duration.let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        val ended = hasLoaded && state == Player.STATE_ENDED
        val pos = if (hasLoaded) player.currentPosition.coerceAtLeast(0L) else 0L
        val buffering = hasLoaded && (state == Player.STATE_BUFFERING || (state == Player.STATE_IDLE && player.playWhenReady))
        val playing = hasLoaded && player.playWhenReady && !ended
        refreshCueText(pos)
        _ui.update {
            it.copy(
                isPlaying = playing,
                isBuffering = buffering,
                isEnded = ended,
                positionMs = if (ended && duration > 0) duration else pos,
                durationMs = duration
            )
        }
    }

    // ------------------------------------------------------------------ chat / typing / reactions

    private fun addChatMessage(text: String, mine: Boolean, senderName: String) {
        val msg = ChatMessage(nextMessageId++, mine, text, System.currentTimeMillis(), senderName)
        _ui.update {
            it.copy(
                messages = (it.messages + msg).takeLast(300),
                unreadCount = if (mine) it.unreadCount else it.unreadCount + 1
            )
        }
    }

    fun sendChat(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val cut = text.take(2000)
        typingTimeoutJob?.cancel()
        typingTimeoutJob = null
        if (typingLocal) typingLocal = false
        send(JSONObject().put("t", "chat").put("text", cut))
        addChatMessage(cut, mine = true, senderName = myName)
        sendPresence()
    }

    private fun addReaction(emojiKey: String, text: String, mine: Boolean, senderName: String) {
        val id = nextReactionId++
        val item = ReactionUi(id, mine, emojiKey, text, senderName, System.currentTimeMillis())
        _ui.update { it.copy(reactions = (it.reactions + item).takeLast(24)) }
        scope.launch {
            delay(4200)
            if (!closed) _ui.update { state -> state.copy(reactions = state.reactions.filterNot { it.id == id }) }
        }
    }

    fun sendReaction(key: String) {
        if (key !in WMT_REACTION_KEYS) return
        send(JSONObject().put("t", "reaction").put("emoji", key))
        addReaction(key, "", mine = true, senderName = myName)
    }

    fun sendTextReaction(text: String) {
        if (text !in WMT_QUICK_TEXT_SET) return
        send(JSONObject().put("t", "reaction").put("text", text))
        addReaction("", text, mine = true, senderName = myName)
    }

    /** Pause film the moment the inline message composer opens; remember whether to resume on send. */
    fun beginChatComposer() {
        if (!hasLoaded || isMusicRoom()) { composerPausedPlayback = false; return }
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            composerPausedPlayback = true
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.pause()
            lastLocalActionAt = SystemClock.elapsedRealtime()
            broadcastSync(pos, false)
            updateSnapshot()
        } else {
            composerPausedPlayback = false
        }
    }

    /** Close the inline composer and resume playback if opening it paused the film. */
    fun endChatComposer() {
        if (isMusicRoom()) { composerPausedPlayback = false; return }
        val wasPaused = composerPausedPlayback
        composerPausedPlayback = false
        if (!wasPaused || !hasLoaded || closed) return
        if (player.playbackState == Player.STATE_ENDED) return
        val pos = player.currentPosition.coerceAtLeast(0L)
        player.play()
        lastLocalActionAt = SystemClock.elapsedRealtime()
        broadcastSync(pos, true)
        updateSnapshot()
    }

    fun notifyTyping() {
        if (closed) return
        val now = SystemClock.elapsedRealtime()
        if (!typingLocal) {
            typingLocal = true
            lastTypingPresenceAt = now
            pauseForTalk()
            sendPresence()
        } else if (now - lastTypingPresenceAt > 1200L) {
            lastTypingPresenceAt = now
            sendPresence()
        }
        typingTimeoutJob?.cancel()
        typingTimeoutJob = scope.launch {
            delay(2500L)
            stopTyping()
        }
    }

    fun stopTyping() {
        typingTimeoutJob?.cancel()
        typingTimeoutJob = null
        if (closed || !typingLocal) return
        typingLocal = false
        sendPresence()
    }

    fun clearUnread() {
        if (_ui.value.unreadCount != 0) _ui.update { it.copy(unreadCount = 0) }
    }

    // ------------------------------------------------------------------ screen share

    private fun setupScreenShare() {
        incomingScreen = RemoteScreenDecoder { msg ->
            mainHandler.post {
                if (!closed && _ui.value.screenShare != null) {
                    Toast.makeText(app, R.string.share_screen_error, Toast.LENGTH_SHORT).show()
                    stopIncomingScreen()
                }
            }
        }
        scope.launch {
            ScreenShareHub.packets.collect { p ->
                if (closed) return@collect
                if (p.config) {
                    lastScreenWidth = ScreenShareHub.width
                    lastScreenHeight = ScreenShareHub.height
                    lastScreenConfigB64 = encodeB64(p.data)
                    send(
                        JSONObject().put("t", "screen_cfg")
                            .put("width", lastScreenWidth)
                            .put("height", lastScreenHeight)
                            .put("data", lastScreenConfigB64)
                    )
                } else {
                    send(
                        JSONObject().put("t", "screen_frame")
                            .put("key", p.keyFrame)
                            .put("data", encodeB64(p.data))
                    )
                }
            }
        }
        scope.launch {
            ScreenShareHub.sharing.collect { on ->
                if (closed) return@collect
                if (on) {
                    wasSharingScreen = true
                    _ui.update { it.copy(iAmSharingScreen = true) }
                } else {
                    lastScreenConfigB64 = null
                    _ui.update { it.copy(iAmSharingScreen = false) }
                    if (wasSharingScreen) {
                        wasSharingScreen = false
                        send(JSONObject().put("t", "screen_stop"))
                    }
                }
            }
        }
    }

    fun attachScreenSurface(surface: Surface?) {
        screenSurface = surface
        incomingScreen?.attachSurface(surface)
    }

    private fun stopIncomingScreen() {
        if (screenSenderId == null && _ui.value.screenShare == null) return
        screenSenderId = null
        _ui.update { it.copy(screenShare = null) }
        incomingScreen?.release()
        incomingScreen = RemoteScreenDecoder { msg ->
            mainHandler.post {
                if (!closed && _ui.value.screenShare != null) {
                    Toast.makeText(app, R.string.share_screen_error, Toast.LENGTH_SHORT).show()
                    stopIncomingScreen()
                }
            }
        }
        screenSurface?.let { incomingScreen?.attachSurface(it) }
    }

    // ------------------------------------------------------------------ misc actions

    fun retryPlayback() {
        if (!hasLoaded) return
        triedProxyForUri = null
        _ui.update { it.copy(playbackError = false, playbackErrorDetail = "") }
        val uri = currentPlayUri
        if (uri != null && player.playbackState == Player.STATE_IDLE) {
            player.setMediaItem(buildMediaItem(uri))
        }
        player.prepare()
    }

    fun retryConnection() {
        if (closed) return
        if (config.mode == WatchMode.LAN_GUEST || config.mode == WatchMode.LAN_HOST) {
            clearAllPeers()
            transportReady = false
            everReady = false
            _ui.update { it.copy(conn = ConnState.CONNECTING) }
            startLink()
        }
    }

    fun kickPeer(id: String) {
        if (closed || !isHost || id == clientId) return
        blockedIds.add(id)
        send(JSONObject().put("t", "kick").put("to", id).put("name", myName))
        removePeer(id)
    }

    fun closeRoomForAll() {
        if (closed || !isHost) return
        runCatching { RoomHistory.markClosed(app, config.roomCode) }
        runCatching {
            if (config.mode == WatchMode.ONLINE_HOST) {
                link?.sendRetained(JSONObject().put("t", "room_closed").put("from", clientId).put("name", myName))
            } else {
                link?.send(JSONObject().put("t", "room_closed").put("from", clientId).put("name", myName))
            }
        }
        _ui.update { it.copy(roomClosed = true) }
    }

    private data class AudioMeta(val title: String, val artist: String, val durMs: Long, val coverB64: String)

    private fun readHeadBytes(uri: Uri, cap: Int): ByteArray {
        return try {
            app.contentResolver.openInputStream(uri)?.use { ins ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(64 * 1024)
                var total = 0
                while (total < cap) {
                    val n = ins.read(buf, 0, minOf(buf.size, cap - total))
                    if (n <= 0) break
                    out.write(buf, 0, n)
                    total += n
                }
                out.toByteArray()
            } ?: ByteArray(0)
        } catch (_: Throwable) { ByteArray(0) }
    }

    private fun parseId3Apic(u: ByteArray): ByteArray? {
        if (u.size < 10 || u[0] != 0x49.toByte() || u[1] != 0x44.toByte() || u[2] != 0x33.toByte()) return null
        val ver = u[3].toInt() and 0xFF
        val tagSize = ((u[6].toInt() and 0x7F) shl 21) or ((u[7].toInt() and 0x7F) shl 14) or
            ((u[8].toInt() and 0x7F) shl 7) or (u[9].toInt() and 0x7F)
        val limit = minOf(u.size, 10 + tagSize)
        var pos = 10
        while (pos + 10 <= limit) {
            val id = String(u, pos, 4, Charsets.ISO_8859_1)
            if (!Regex("[A-Z0-9]{4}").matches(id)) break
            val size: Long = if (ver == 4) {
                (((u[pos + 4].toInt() and 0x7F) shl 21) or ((u[pos + 5].toInt() and 0x7F) shl 14) or
                    ((u[pos + 6].toInt() and 0x7F) shl 7) or (u[pos + 7].toInt() and 0x7F)).toLong()
            } else {
                (((u[pos + 4].toInt() and 0xFF).toLong() shl 24) or ((u[pos + 5].toInt() and 0xFF).toLong() shl 16) or
                    ((u[pos + 6].toInt() and 0xFF).toLong() shl 8) or (u[pos + 7].toInt() and 0xFF).toLong())
            }
            if (size <= 0L || pos + 10L + size > u.size.toLong()) break
            val fe = (pos + 10 + size).toInt()
            if (id == "APIC") {
                val fs = pos + 10
                val enc = u[fs].toInt() and 0xFF
                var p = fs + 1
                while (p < fe && u[p].toInt() != 0) p++
                p += 2 // null terminator + picture type
                if (enc == 1 || enc == 2) {
                    while (p + 1 < fe && !(u[p].toInt() == 0 && u[p + 1].toInt() == 0)) p += 2
                    p += 2
                } else {
                    while (p < fe && u[p].toInt() != 0) p++
                    p += 1
                }
                if (p in 0 until fe) return u.copyOfRange(p, fe)
            }
            pos = fe
        }
        return null
    }

    private fun parseMp4Covr(u: ByteArray): ByteArray? {
        var i = 0
        while (i + 16 < u.size) {
            if (u[i] == 0x63.toByte() && u[i + 1] == 0x6F.toByte() && u[i + 2] == 0x76.toByte() && u[i + 3] == 0x72.toByte()) {
                val covrSize: Long = if (i >= 4) {
                    (((u[i - 4].toInt() and 0xFF).toLong() shl 24) or ((u[i - 3].toInt() and 0xFF).toLong() shl 16) or
                        ((u[i - 2].toInt() and 0xFF).toLong() shl 8) or (u[i - 1].toInt() and 0xFF).toLong())
                } else 0L
                val end = minOf(u.size, if (covrSize > 16L) (i - 4 + covrSize).toInt().coerceAtLeast(i + 8) else i + 512 * 1024)
                var p = i + 4
                while (p + 16 <= end) {
                    val dSizeLong = (((u[p].toInt() and 0xFF).toLong() shl 24) or ((u[p + 1].toInt() and 0xFF).toLong() shl 16) or
                        ((u[p + 2].toInt() and 0xFF).toLong() shl 8) or (u[p + 3].toInt() and 0xFF).toLong())
                    if (dSizeLong < 16L || p + dSizeLong > end.toLong()) break
                    val dSize = dSizeLong.toInt()
                    val dt = String(u, p + 4, 4, Charsets.ISO_8859_1)
                    if (dt == "data") return u.copyOfRange(p + 16, p + dSize)
                    p += dSize
                }
            }
            i++
        }
        return null
    }

    private fun decodeScaledCover(pic: ByteArray): String {
        return try {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return ""
            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > 512) sample *= 2
            val decoded = android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) ?: return ""
            var coverB64 = ""
            val sizes = intArrayOf(180, 144, 112)
            val quals = intArrayOf(72, 56, 42)
            outer@ for (sz in sizes) {
                val scaled = android.graphics.Bitmap.createScaledBitmap(decoded, sz, sz, true)
                for (q in quals) {
                    val baos = java.io.ByteArrayOutputStream()
                    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, q, baos)
                    val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                    if (b64.length <= MusicQueue.MAX_COVER_B64) {
                        coverB64 = b64
                        if (scaled !== decoded) scaled.recycle()
                        break@outer
                    }
                }
                if (scaled !== decoded) scaled.recycle()
            }
            if (!decoded.isRecycled) decoded.recycle()
            coverB64
        } catch (_: Throwable) { "" }
    }

    private fun extractAudioMetaAndCover(uri: Uri, fallbackName: String): AudioMeta {
        val baseName = fallbackName.substringAfterLast('/').substringBeforeLast('.').replace('_', ' ').trim().ifBlank { "Music" }
        var title = baseName
        var artist = ""
        var durMs = 0L
        var coverB64 = ""
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(app, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotEmpty() }?.let { title = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.takeIf { it.isNotEmpty() }?.let { artist = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durMs = it.coerceAtLeast(0L) }
            val pic = mmr.embeddedPicture
            if (pic != null && pic.isNotEmpty()) coverB64 = decodeScaledCover(pic)
        } catch (_: Throwable) {
        } finally {
            runCatching { mmr.release() }
        }
        if (coverB64.isEmpty()) {
            try {
                val head = readHeadBytes(uri, 4 * 1024 * 1024)
                val pic = parseId3Apic(head) ?: parseMp4Covr(head)
                if (pic != null && pic.size >= 32) coverB64 = decodeScaledCover(pic)
            } catch (_: Throwable) {}
        }
        if (artist.isEmpty() && title.contains(" - ")) {
            artist = title.substringBefore(" - ").trim()
            title = title.substringAfter(" - ").trim().ifBlank { title }
        }
        return AudioMeta(title.take(MusicQueue.MAX_TITLE), artist.take(MusicQueue.MAX_ARTIST), durMs, coverB64)
    }

    fun uploadMusicAndBroadcast(uri: Uri, name: String, replaceId: String? = null) {
        uploadMusicBatchAndBroadcast(listOf(uri to name), replaceId)
    }

    /** Same upload path as the room upload button, used when transferring a chosen local track into this room. */
    fun transferLocalMusic(uri: Uri, name: String) {
        uploadMusicBatchAndBroadcast(listOf(uri to name), null)
    }

    fun uploadMusicBatchAndBroadcast(files: List<Pair<Uri, String>>, replaceId: String? = null) {
        if (_ui.value.uploadBusy || files.isEmpty()) return
        val remaining = if (replaceId != null) 1 else (MusicQueue.MAX_TRACKS - musicQueueState.tracks.size).coerceAtLeast(0)
        if (remaining <= 0) {
            Toast.makeText(app, R.string.music_limit, Toast.LENGTH_SHORT).show()
            return
        }
        val batch = files.take(remaining)
        _ui.update { it.copy(uploadBusy = true, uploadProgress = 0, uploadUrl = null, uploadError = false) }
        Thread {
            val uploaded = ArrayList<Pair<MusicTrackUi, Uri>>()
            val total = batch.size
            for ((idx, pair) in batch.withIndex()) {
                if (closed) break
                val (uri, name) = pair
                val meta = extractAudioMetaAndCover(uri, name)
                val baseP = idx.toFloat() / total.toFloat()
                val res = kotlin.runCatching {
                    FileUploader.uploadBlocking(
                        context = app,
                        uri = uri,
                        name = name,
                        onProgress = { p ->
                            val overall = ((baseP + p / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
                            mainHandler.post { if (!closed) _ui.update { it.copy(uploadProgress = overall) } }
                        }
                    )
                }.getOrNull()
                if (res != null) {
                    val trackId = replaceId ?: ("m" + java.util.UUID.randomUUID().toString().replace("-", "").take(10))
                    val track = MusicTrackUi(
                        id = trackId,
                        title = meta.title,
                        url = res.url,
                        uploader = myName,
                        kind = "url",
                        artist = meta.artist,
                        durMs = meta.durMs,
                        coverB64 = meta.coverB64
                    )
                    uploaded.add(track to uri)
                }
            }
            mainHandler.post {
                if (closed) return@post
                if (uploaded.isEmpty()) {
                    _ui.update { it.copy(uploadBusy = false, uploadError = true) }
                    Toast.makeText(app, R.string.upload_failed, Toast.LENGTH_LONG).show()
                    return@post
                }
                _ui.update { it.copy(uploadBusy = false, uploadProgress = 100, uploadUrl = uploaded.last().first.url, uploadError = false) }
                if (replaceId != null) {
                    val (newTrack, uri) = uploaded.first()
                    musicLocalUris[newTrack.id] = uri.toString()
                    val replaced = musicQueueState.tracks.map { if (it.id == replaceId) trackToModel(newTrack) else it }
                    requestMusic("replace_all", tracks = replaced, cur = newTrack.id)
                    playMusicTrack(newTrack)
                } else {
                    val tracksOnly = uploaded.map { it.first }
                    uploaded.forEach { (t, u) -> musicLocalUris[t.id] = u.toString() }
                    val first = tracksOnly.first()
                    val hasCurrent = musicQueueState.tracks.isNotEmpty() && musicQueueState.cur.isNotEmpty()
                    if (hasCurrent) {
                        addMusicTracks(tracksOnly, cur = "")
                    } else {
                        addMusicTracks(tracksOnly, cur = first.id)
                        if (!hasLoaded) playMusicTrack(first)
                    }
                }
                Toast.makeText(app, R.string.upload_done, Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    fun setSubtitleSize(sp: Float) {
        val v = sp.coerceIn(10f, 40f)
        prefs.edit().putFloat("sub_size", v).apply()
        _ui.update { it.copy(subtitleSizeSp = v) }
    }

    fun setSubtitleBg(argb: Int) {
        prefs.edit().putInt("sub_bg", argb).apply()
        _ui.update { it.copy(subtitleBgArgb = argb) }
    }

    fun setSubtitleOpacity(value: Float) {
        val v = value.coerceIn(0f, 1f)
        prefs.edit().putFloat("sub_opacity", v).apply()
        _ui.update { it.copy(subtitleOpacity = v) }
    }

    fun setSubtitleTextColor(argb: Int) {
        prefs.edit().putInt("sub_text", argb).apply()
        _ui.update { it.copy(subtitleTextArgb = argb) }
    }

    fun setSubtitleBold(on: Boolean) {
        prefs.edit().putBoolean("sub_bold", on).apply()
        _ui.update { it.copy(subtitleBold = on) }
    }

    fun setSubtitleLineSpacing(value: Float) {
        val v = value.coerceIn(0.9f, 2.5f)
        prefs.edit().putFloat("sub_line", v).apply()
        _ui.update { it.copy(subtitleLineSpacing = v) }
    }

    fun close() {
        if (closed) return
        val l = link
        runCatching {
            l?.send(JSONObject().put("t", "bye").put("from", clientId).put("name", myName))
        }
        closed = true
        typingTimeoutJob?.cancel()
        typingTimeoutJob = null
        runCatching { link?.stop() }
        link = null
        runCatching { videoServer?.stop() }
        videoServer = null
        runCatching { saveVideoProgress() }
        runCatching { player.removeListener(playerListener) }
        runCatching { player.release() }
        scope.cancel()
    }

    private fun encodeB64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decodeB64(text: String): ByteArray? = try {
        if (text.isEmpty()) null else Base64.getDecoder().decode(text)
    } catch (_: Exception) {
        null
    }
}
