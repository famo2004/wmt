package com.famo2004.hampardeh.ui.watch

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.data.RoomHistory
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
import com.famo2004.hampardeh.util.SyncPolicy
import com.famo2004.hampardeh.util.normalizeLyrics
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

data class PendingGuestUi(val id: String, val name: String)

private data class ExternalSub(val uri: String, val mime: String, val name: String)

data class MusicTrackUi(
    val id: String,
    val title: String,
    val url: String,
    val uploader: String = ""
)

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
    val hostIps: List<String> = emptyList(),
    val participants: List<ParticipantUi> = emptyList(),
    val unreadCount: Int = 0,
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
    val approved: Boolean = true,
    val joinRejected: Boolean = false,
    val pendingGuests: List<PendingGuestUi> = emptyList(),
    val cueText: String = "",
    val jpegShare: Bitmap? = null,
    val jpegSenderName: String? = null,
    val kicked: Boolean = false,
    val lyricsText: String = "",
    val lyricsTitle: String = "",
    val musicTracks: List<MusicTrackUi> = emptyList(),
    val currentTrackId: String = ""
)

class WatchViewModel(private val app: Application, val config: WatchConfig) {
    val isHost: Boolean = config.mode == WatchMode.ONLINE_HOST || config.mode == WatchMode.LAN_HOST
    val myName: String = config.displayName.trim().ifBlank { app.getString(R.string.guest_name) }
    val player: ExoPlayer = ExoPlayer.Builder(app)
        .setLoadControl(
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(2500, 40000, 800, 2200)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        )
        .build()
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
            approved = isHost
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
    private val pending = LinkedHashMap<String, PendingPeer>()
    private var joinHostId: String? = null
    @Volatile private var hostId: String? = if (isHost) clientId else null
    @Volatile private var approvedLocal = isHost

    private class PendingPeer(val id: String, var name: String, var lastSeen: Long)
    @Volatile private var typingLocal = false
    private var lastHelloAt = 0L
    private var lastTickAt = 0L
    private var lastTypingPresenceAt = 0L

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

    // Playback bookkeeping
    private var loadedKey: String? = null
    private var hasLoaded = false
    private var currentPlayUri: String? = null
    private var externalSubtitle: ExternalSub? = null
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
            updateSnapshot()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateSnapshot()
        }

        override fun onPlayerError(error: PlaybackException) {
            _ui.update { it.copy(playbackError = true, isBuffering = false) }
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
            val text = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
            if (text != _ui.value.cueText) _ui.update { it.copy(cueText = text) }
        }
    }

    init {
        android.util.Log.i("WMT", "VM init start mode=${config.mode}")
        player.addListener(playerListener)
        runCatching { player.setAudioAttributes(AudioAttributes.DEFAULT, true) }
        player.setHandleAudioBecomingNoisy(true)
        runCatching { player.setSeekParameters(SeekParameters.CLOSEST_SYNC) }
        if (config.roomCode.isNotBlank() || config.hostIp.isNotBlank()) {
            runCatching { RoomHistory.remember(app, config) }
        }
        if (config.mode == WatchMode.LAN_HOST) {
            videoServer = LanVideoServer(app)
        }
        setupScreenShare()
        refreshLibrary()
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

    private fun buildHello(): JSONObject = JSONObject()
        .put("t", "hello")
        .put("from", clientId)
        .put("name", myName)
        .put("role", if (isHost) "host" else "guest")
        .put("typing", typingLocal)
        .put("pending", !approvedLocal)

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
                if (isLan()) {
                    send(buildHello())
                }
            }
            LinkPhase.PEER_ONLINE -> {
                transportReady = true
                _ui.update { it.copy(conn = ConnState.CONNECTED) }
                if (isLan()) send(buildHello())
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
        if (!isHost) {
            when (type) {
                "join_pending" -> {
                    if (joinHostId == null) joinHostId = from
                    return
                }
                "join_ok" -> {
                    if (joinHostId != null && joinHostId != from && peers[from] == null) return
                    joinHostId = from
                    if (!approvedLocal) {
                        approvedLocal = true
                        hostId = from
                        val hostName = msgName.ifBlank { app.getString(R.string.voice_badge_host) }
                        if (!peers.containsKey(from)) {
                            peers[from] = Peer(from, hostName, now, isHostRole = true)
                        } else {
                            peers[from]?.isHostRole = true
                        }
                        send(buildHello())
                        updateParticipantsUi()
                        _ui.update { it.copy(approved = true, joinRejected = false) }
                    }
                    return
                }
                "join_reject" -> {
                    _ui.update { it.copy(joinRejected = true, approved = false) }
                    return
                }
            }
            if (!approvedLocal) return
        }
        var peer = peers[from]
        if (peer == null) {
            if (isHost) {
                if (json.optBoolean("noapproval", false)) {
                    if (peers.size >= SyncPolicy.MAX_PARTICIPANTS - 1) {
                        send(JSONObject().put("t", "full").put("to", from))
                        return
                    }
                    val fallback = if (json.optString("role") == "host") app.getString(R.string.voice_badge_host) else app.getString(R.string.guest_name)
                    val quick = Peer(from, msgName.ifBlank { fallback }, now)
                    peers[from] = quick
                    ChatNotifier.notifyMember(app, quick.name, true)
                    send(JSONObject().put("t", "join_ok").put("to", from).put("name", myName).put("role", "host"))
                    sendStateTo(from)
                    updatePendingUi()
                    updateParticipantsUi()
                    return
                }
                val pend = pending[from]
                if (pend == null) {
                    val fallback = if (json.optString("role") == "host") app.getString(R.string.voice_badge_host) else app.getString(R.string.guest_name)
                    pending[from] = PendingPeer(from, msgName.ifBlank { fallback }, now)
                    send(JSONObject().put("t", "join_pending").put("to", from).put("name", myName).put("role", "host"))
                    updatePendingUi()
                } else {
                    pend.lastSeen = now
                    if (msgName.isNotBlank()) pend.name = msgName
                }
                return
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
            val screenCfg = lastScreenConfigB64
            if (ScreenShareHub.sharing.value && screenCfg != null) {
                send(
                    JSONObject().put("t", "screen_cfg")
                        .put("width", lastScreenWidth)
                        .put("height", lastScreenHeight)
                        .put("data", screenCfg)
                )
                ScreenShareHub.syncRequest?.invoke()
            }
            updateParticipantsUi()
        } else {
            peer.lastSeen = now
            if (json.optString("role") == "host") { peer.isHostRole = true; hostId = from }
            if (msgName.isNotBlank() && msgName != peer.name) {
                peer.name = msgName
                updateParticipantsUi()
            }
            if (isHost && json.optBoolean("pending", false)) {
                // Guest still thinks it is waiting (join_ok may have been lost): resend approval.
                send(JSONObject().put("t", "join_ok").put("to", from).put("name", myName).put("role", "host"))
                sendStateTo(from)
            }
        }
        val p = peer
        var dirty = false
        if (json.has("typing")) {
            val newTyping = json.optBoolean("typing", false)
            p.typing = newTyping
            p.typingUntil = if (newTyping) now + 4500L else 0L
            if (newTyping) onSomeoneStartedTalking()
            dirty = true
        }
        when (type) {
            "hello", "presence" -> Unit
            "chat" -> {
                val text = json.optString("text").trim()
                if (text.isNotEmpty()) {
                    val cut = text.take(2000)
                    addChatMessage(cut, mine = false, senderName = p.name)
                    ChatNotifier.notifyChatMessage(app, p.name, cut)
                }
            }
            "lyrics" -> {
                val text = normalizeLyrics(json.optString("text"))
                val title = json.optString("title").trim().take(80)
                _ui.update { it.copy(lyricsText = text, lyricsTitle = title) }
            }
            "music_list" -> {
                val arr = json.optJSONArray("tracks")
                val list = ArrayList<MusicTrackUi>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        if (list.size >= 10) break
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim()
                        val title = o.optString("title").trim()
                        val url = o.optString("url").trim()
                        if (id.isNotEmpty() && url.isNotEmpty()) list.add(MusicTrackUi(id, title.ifBlank { url }, url, o.optString("uploader")))
                    }
                }
                _ui.update { it.copy(musicTracks = list) }
            }
            "reaction" -> {
                val key = json.optString("emoji").trim()
                val txt = json.optString("text").trim()
                if (key in WMT_REACTION_KEYS) addReaction(key, "", mine = false, senderName = p.name)
                else if (txt in WMT_QUICK_TEXT_SET) addReaction("", txt, mine = false, senderName = p.name)
            }
            "sync" -> applyRemoteSync(json.optLong("pos", 0L), json.optBoolean("playing", false), json.optBoolean("seek", false))
            "tick" -> if (!isMasterNow()) applyTick(json.optLong("pos", 0L), json.optBoolean("playing", false))
            "source" -> {
                val src = json.optJSONObject("source")
                if (src != null) {
                    if (config.mode == WatchMode.LAN_HOST && src.optString("kind") != "lan") {
                        // LAN host is the source authority.
                    } else {
                        currentSourceJson = src
                        applySourceInternal(src)
                    }
                }
            }
            "state" -> {
                if (json.has("lyricsText")) {
                    val lt = json.optString("lyricsText").take(60000)
                    val ltitle = json.optString("lyricsTitle").trim().take(80)
                    _ui.update { it.copy(lyricsText = lt, lyricsTitle = ltitle) }
                }
                val mArr = json.optJSONArray("musicTracks")
                if (mArr != null) {
                    val list = ArrayList<MusicTrackUi>()
                    for (i in 0 until mArr.length()) {
                        if (list.size >= 10) break
                        val o = mArr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim()
                        val url = o.optString("url").trim()
                        if (id.isNotEmpty() && url.isNotEmpty()) list.add(MusicTrackUi(id, o.optString("title").ifBlank { url }, url, o.optString("uploader")))
                    }
                    _ui.update { it.copy(musicTracks = list) }
                }
                val src = json.optJSONObject("source")
                if (src != null) {
                    currentSourceJson = src
                    applySourceInternal(src)
                }
                if (hasLoaded) {
                    val playing = json.optBoolean("playing", false)
                    val pos = json.optLong("pos", 0L).coerceAtLeast(0L)
                    player.seekTo(pos)
                    if (playing) player.play() else player.pause()
                    lastRemoteSeekAt = SystemClock.elapsedRealtime()
                    updateSnapshot()
                }
            }
            "screen_cfg" -> {
                val active = _ui.value.screenShare
                if (active == null || active.senderId == from) {
                    val data = decodeB64(json.optString("data"))
                    val w = json.optInt("width", 0)
                    val h = json.optInt("height", 0)
                    if (data != null && w > 0 && h > 0) {
                        screenSenderId = from
                        incomingScreen?.onConfig(data, w, h)
                        _ui.update { it.copy(screenShare = ScreenShareUi(from, p.name, w, h)) }
                        send(JSONObject().put("t", "screen_key").put("to", from))
                    }
                }
            }
            "screen_frame" -> {
                if (screenSenderId == from) {
                    decodeB64(json.optString("data"))?.let {
                        incomingScreen?.onFrame(it, json.optBoolean("key", false))
                    }
                }
            }
            "screen_stop" -> if (screenSenderId == from) stopIncomingScreen()
            "jpeg_cfg" -> {
                _ui.update { it.copy(jpegShare = null, jpegSenderName = p.name, screenShare = ScreenShareUi(from, p.name, 16, 9)) }
                send(JSONObject().put("t", "screen_key").put("to", from))
            }
            "jpeg_frame" -> {
                val data = decodeB64(json.optString("data"))
                if (data != null) {
                    val bmp = runCatching { BitmapFactory.decodeByteArray(data, 0, data.size) }.getOrNull()
                    if (bmp != null) _ui.update { it.copy(jpegShare = bmp, jpegSenderName = p.name) }
                }
            }
            "jpeg_stop" -> if (_ui.value.screenShare?.senderId == from || uiSenderJpeg(from)) {
                _ui.update { it.copy(jpegShare = null, jpegSenderName = null, screenShare = null) }
            }
            "screen_key" -> if (to == clientId && ScreenShareHub.sharing.value) {
                ScreenShareHub.syncRequest?.invoke()
            }
            "full" -> if (to == clientId) _ui.update { it.copy(roomFull = true) }
            "bye" -> removePeer(from)
        }
        if (dirty) updateParticipantsUi()
    }

    private fun uiSenderJpeg(id: String): Boolean = _ui.value.screenShare?.senderId == id && _ui.value.jpegShare != null

    private fun removePeer(id: String) {
        val removed = peers.remove(id) ?: return
        ChatNotifier.notifyMember(app, removed.name, false)
        if (screenSenderId == id) stopIncomingScreen()
        if (_ui.value.screenShare?.senderId == id) _ui.update { it.copy(jpegShare = null, jpegSenderName = null, screenShare = null) }
        updateParticipantsUi()
    }

    private fun sendStateTo(toId: String) {
        val msg = JSONObject()
            .put("t", "state")
            .put("to", toId)
            .put("playing", wantsToPlay())
            .put("pos", if (hasLoaded) player.currentPosition.coerceAtLeast(0L) else 0L)
        val src = currentSourceJson
        if (src != null) msg.put("source", src) else msg.put("source", JSONObject.NULL)
        if (_ui.value.lyricsText.isNotEmpty()) {
            msg.put("lyricsText", _ui.value.lyricsText).put("lyricsTitle", _ui.value.lyricsTitle)
        }
        if (_ui.value.musicTracks.isNotEmpty()) {
            msg.put("musicTracks", musicTracksJson(_ui.value.musicTracks))
        }
        send(msg)
    }

    private fun onSomeoneStartedTalking() {
        if (!hasLoaded) return
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            player.pause()
            updateSnapshot()
        }
    }

    private fun pauseForTalk() {
        if (!hasLoaded) return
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
            )
        }
        if (pending.isNotEmpty()) {
            val itp = pending.values.iterator()
            var pendChanged = false
            while (itp.hasNext()) {
                val p = itp.next()
                if (now - p.lastSeen > 120_000L) { itp.remove(); pendChanged = true }
            }
            if (pendChanged) updatePendingUi()
        }
        val typingNow = peers.values.filter { it.typing && it.typingUntil > now }.map { it.name }
        if (typingNow != _ui.value.typingNames) _ui.update { it.copy(typingNames = typingNow) }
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
        val builder = MediaItem.Builder().setUri(uri)
        val sub = externalSubtitle
        if (sub != null) {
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
        currentPlayUri = uri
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
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, 0))
            .build()
        _ui.update { it.copy(subtitlesOff = false) }
    }

    fun enableSubtitlesAuto() {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        _ui.update { it.copy(subtitlesOff = false) }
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
        val readable = runCatching { app.contentResolver.openInputStream(uri)?.use { } != null }.getOrDefault(false)
        if (!readable) {
            Toast.makeText(app, R.string.subtitle_unsupported, Toast.LENGTH_LONG).show()
            return
        }
        externalSubtitle = ExternalSub(uri.toString(), mime, name)
        _ui.update { it.copy(externalSubtitleName = name, subtitlesOff = false) }
        reloadCurrentMedia(enableSubtitles = true)
    }

    fun removeExternalSubtitle() {
        if (externalSubtitle == null) return
        externalSubtitle = null
        _ui.update { it.copy(externalSubtitleName = null) }
        reloadCurrentMedia(enableSubtitles = false)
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
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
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

    fun setLyrics(raw: String, title: String = "") {
        if (closed) return
        val text = normalizeLyrics(raw)
        val cleanTitle = title.trim().take(80)
        _ui.update { it.copy(lyricsText = text, lyricsTitle = cleanTitle) }
        send(JSONObject().put("t", "lyrics").put("text", text).put("title", cleanTitle))
    }

    fun clearLyrics() {
        if (closed) return
        _ui.update { it.copy(lyricsText = "", lyricsTitle = "") }
        send(JSONObject().put("t", "lyrics").put("text", "").put("title", ""))
    }

    private fun musicTracksJson(tracks: List<MusicTrackUi>): JSONArray {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(JSONObject().put("id", t.id).put("title", t.title).put("url", t.url).put("uploader", t.uploader))
        }
        return arr
    }

    private fun broadcastMusicList(tracks: List<MusicTrackUi>) {
        send(JSONObject().put("t", "music_list").put("tracks", musicTracksJson(tracks)))
    }

    fun addMusicTracks(newTracks: List<MusicTrackUi>) {
        if (closed || newTracks.isEmpty()) return
        val merged = (_ui.value.musicTracks + newTracks).take(10)
        _ui.update { it.copy(musicTracks = merged) }
        broadcastMusicList(merged)
    }

    fun removeMusicTrack(id: String) {
        if (closed) return
        val next = _ui.value.musicTracks.filterNot { it.id == id }
        _ui.update { it.copy(musicTracks = next) }
        broadcastMusicList(next)
    }

    fun playMusicTrack(track: MusicTrackUi) {
        if (closed) return
        val url = track.url.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val src = JSONObject().put("kind", "url").put("url", url).put("title", track.title)
        currentKind = "url"
        currentUrl = url
        currentTitle = track.title
        currentSourceJson = src
        loadedKey = "url|$url|${track.title}|$url"
        hasLoaded = true
        player.pause()
        setMedia(url)
        _ui.update {
            it.copy(
                source = SourceUi(track.title, false, false),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L,
                currentTrackId = track.id
            )
        }
        send(JSONObject().put("t", "source").put("source", src))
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
        loadedKey = "both|${video.uri}"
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
        loadedKey = "local|${video.uri}"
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

    fun setUrlSource(raw: String) {
        val url = raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val title = url.substringBefore('?').trimEnd('/').substringAfterLast('/').ifBlank { url }
        val src = JSONObject().put("kind", "url").put("url", url).put("title", title)
        currentKind = "url"
        currentUrl = url
        currentTitle = title
        currentSourceJson = src
        loadedKey = "url|$url|$title|$url"
        hasLoaded = true
        player.pause()
        setMedia(url)
        _ui.update {
            it.copy(
                source = SourceUi(title, false, false),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        send(JSONObject().put("t", "source").put("source", src))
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
            loadedKey = "guestlocal|${video.uri}"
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
        val url = src.optString("url", "")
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
            val localUri = guestLocalUri
            if (localUri != null) {
                playUri = localUri
                displayTitle = guestLocalName ?: titleRaw
                isLocalFile = true
            } else {
                currentKind = "both"
                currentTitle = titleRaw
                _ui.update { it.copy(source = SourceUi(titleRaw, true, false)) }
                return
            }
        }
        if (playUri.isBlank()) return
        val key = "$kind|$url|$titleRaw|$playUri"
        if (key == loadedKey && hasLoaded) {
            _ui.update { it.copy(source = SourceUi(displayTitle, isLocalFile, streamed)) }
            return
        }
        loadedKey = key
        hasLoaded = true
        player.pause()
        setMedia(playUri)
        _ui.update {
            it.copy(
                source = SourceUi(displayTitle, isLocalFile, streamed),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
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
        )
    }

    fun togglePlay() {
        if (!hasLoaded) return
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

    private fun applyTick(pos: Long, playing: Boolean) {
        if (!hasLoaded) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLocalActionAt < 900) return
        val safePos = pos.coerceAtLeast(0L)
        val lan = isLan()
        val latency = if (lan) 25L else 120L
        val target = SyncPolicy.tickTarget(safePos, playing, latency)
        val state = player.playbackState
        val ready = state == Player.STATE_READY || state == Player.STATE_ENDED
        if (player.playWhenReady != playing) {
            setSpeed(1f)
            player.seekTo(target)
            if (playing) player.play() else player.pause()
            lastRemoteSeekAt = now
            updateSnapshot()
            return
        }
        if (!playing || !ready) {
            setSpeed(1f)
            return
        }
        val diff = target - player.currentPosition
        val absDiff = kotlin.math.abs(diff)
        val seekThreshold = if (lan) 700L else 1400L
        if (absDiff > seekThreshold) {
            if (now - lastRemoteSeekAt > 1800L) {
                setSpeed(1f)
                player.seekTo(target)
                lastRemoteSeekAt = now
            }
        } else if (absDiff > (if (lan) 80L else 160L)) {
            // Smooth drift correction without resetting the buffer: gently speed up or slow down.
            val speed = (1f + (diff / 4500f)).coerceIn(0.92f, 1.08f)
            setSpeed(speed)
        } else {
            setSpeed(1f)
        }
    }

    private fun updateSnapshot() {
        if (closed) return
        val state = player.playbackState
        val duration = player.duration.let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        val ended = hasLoaded && state == Player.STATE_ENDED
        val pos = if (hasLoaded) player.currentPosition.coerceAtLeast(0L) else 0L
        val buffering = hasLoaded && (state == Player.STATE_BUFFERING || (state == Player.STATE_IDLE && player.playWhenReady))
        val playing = hasLoaded && player.playWhenReady && !ended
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
        if (!hasLoaded) return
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
    }

    fun stopTyping() {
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
        _ui.update { it.copy(playbackError = false) }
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

    private fun updatePendingUi() {
        _ui.update { it.copy(pendingGuests = pending.values.map { p -> PendingGuestUi(p.id, p.name) }) }
    }

    fun approveGuest(id: String) {
        if (closed || !isHost) return
        val p = pending.remove(id) ?: return
        val now = SystemClock.elapsedRealtime()
        if (peers.size >= SyncPolicy.MAX_PARTICIPANTS - 1) {
            send(JSONObject().put("t", "join_reject").put("to", id).put("name", myName))
            updatePendingUi()
            return
        }
        val peer = Peer(id, p.name.ifBlank { app.getString(R.string.guest_name) }, now)
        peers[id] = peer
        ChatNotifier.notifyMember(app, peer.name, true)
        send(JSONObject().put("t", "join_ok").put("to", id).put("name", myName).put("role", "host"))
        sendStateTo(id)
        updatePendingUi()
        updateParticipantsUi()
    }

    fun kickPeer(id: String) {
        if (closed || !isHost || id == clientId) return
        blockedIds.add(id)
        pending.remove(id)
        send(JSONObject().put("t", "kick").put("to", id).put("name", myName))
        removePeer(id)
        updatePendingUi()
    }

    fun rejectGuest(id: String) {
        if (closed || !isHost) return
        pending.remove(id) ?: return
        send(JSONObject().put("t", "join_reject").put("to", id).put("name", myName))
        updatePendingUi()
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

    fun uploadFilmAndSetSource(uri: Uri, name: String, service: String) {
        if (_ui.value.uploadBusy) return
        _ui.update { it.copy(uploadBusy = true, uploadProgress = 0, uploadUrl = null, uploadError = false) }
        FileUploader.upload(
            context = app,
            uri = uri,
            name = name,
            service = service,
            onProgress = { p ->
                mainHandler.post { if (!closed) _ui.update { it.copy(uploadProgress = (p * 100).toInt().coerceIn(0, 100)) } }
            },
            onResult = { result ->
                mainHandler.post {
                    if (closed) return@post
                    result.onSuccess { r ->
                        _ui.update { it.copy(uploadBusy = false, uploadProgress = 100, uploadUrl = r.url, uploadError = false) }
                        Toast.makeText(app, R.string.upload_done, Toast.LENGTH_LONG).show()
                        setUrlSource(r.url)
                        _ui.update { it.copy(uploadUrl = r.url) }
                    }.onFailure {
                        _ui.update { it.copy(uploadBusy = false, uploadError = true) }
                        Toast.makeText(app, R.string.upload_failed, Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    fun clearUploadResult() {
        _ui.update { it.copy(uploadUrl = null, uploadError = false, uploadProgress = 0) }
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
        runCatching { incomingScreen?.release() }
        incomingScreen = null
        if (ScreenShareHub.sharing.value) runCatching { ScreenShareService.stop(app) }
        runCatching { link?.stop() }
        link = null
        runCatching { videoServer?.stop() }
        videoServer = null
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
