package com.famo2004.hampardeh.ui.music

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.CoverLoader
import com.famo2004.hampardeh.data.DeviceMedia
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.LyricsStore
import com.famo2004.hampardeh.data.MediaPlaylistStore
import com.famo2004.hampardeh.data.MusicPlaybackStore
import com.famo2004.hampardeh.data.SearchHistoryStore
import com.famo2004.hampardeh.data.TrackMetaStore
import com.famo2004.hampardeh.data.UserPlaylist
import com.famo2004.hampardeh.ui.LocalFloatingNavPadding
import com.famo2004.hampardeh.ui.components.GlassAlertDialog
import com.famo2004.hampardeh.ui.components.GlassDropdownDivider
import com.famo2004.hampardeh.ui.components.GlassDropdownMenu
import com.famo2004.hampardeh.ui.components.GlassIconButton
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.SoftCard
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.theme.LiquidBackdrop
import com.famo2004.hampardeh.ui.theme.glassBorderColor
import com.famo2004.hampardeh.ui.theme.glassFillColor
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.util.formatTimeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

private enum class MusicSort { DATE, NAME, ARTIST, MOST }
private enum class MusicSection { PLAYLISTS, SONGS, ALBUMS, ARTISTS }

private data class MusicTrackView(
    val media: DeviceMedia,
    val displayTitle: String,
    val displayArtist: String,
    val displayAlbum: String,
    val customCoverPath: String?,
    val playCount: Int
) {
    val uriStr: String get() = media.uri.toString()
}

private fun cleanTrackName(raw: String): String =
    raw.substringBeforeLast('.').replace('_', ' ').trim().ifBlank { raw }

private fun loadPlayCounts(context: Context): Map<String, Int> {
    val raw = context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
        .getString("music_play_counts", null) ?: return emptyMap()
    return runCatching {
        val obj = JSONObject(raw)
        val out = mutableMapOf<String, Int>()
        obj.keys().forEach { k -> out[k] = obj.optInt(k, 0) }
        out
    }.getOrDefault(emptyMap())
}

private fun bumpPlayCount(context: Context, uriStr: String): Map<String, Int> {
    val map = loadPlayCounts(context).toMutableMap()
    map[uriStr] = (map[uriStr] ?: 0) + 1
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
        .edit().putString("music_play_counts", obj.toString()).apply()
    return map
}

private fun loadCoverBitmap(context: Context, track: MusicTrackView, maxPx: Int = 512): Bitmap? {
    val custom = track.customCoverPath
    if (!custom.isNullOrBlank() && File(custom).exists()) {
        runCatching { BitmapFactory.decodeFile(custom) }.getOrNull()?.let { return it }
    }
    return CoverLoader.load(context, track.media.uri, track.uriStr, maxPx)
}

@Composable
fun MusicScreen(
    onOpenWatch: (WatchConfig) -> Unit,
    onFullscreenChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navBottom = LocalFloatingNavPadding.current

    val audioPerm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    var rawAudio by remember { mutableStateOf<List<DeviceMedia>>(emptyList()) }
    var overrides by remember { mutableStateOf(TrackMetaStore.loadAll(context)) }
    var playCounts by remember { mutableStateOf(loadPlayCounts(context)) }
    var playlists by remember { mutableStateOf(MediaPlaylistStore.load(context, "music")) }
    var searchHistory by remember { mutableStateOf(SearchHistoryStore.load(context, "music")) }
    var deletedUris by remember {
        val prefs = context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
        mutableStateOf(prefs.getStringSet("music_hidden_uris", emptySet())?.toSet() ?: emptySet())
    }

    fun reloadAudio() {
        if (!hasPermission) return
        scope.launch {
            val list = withContext(Dispatchers.IO) { DeviceMediaStore.listAudio(context) }
            rawAudio = list
        }
    }
    LaunchedEffect(hasPermission) { reloadAudio() }

    val unknownArtist = stringResource(R.string.music_unknown_artist)
    val unknownAlbum = stringResource(R.string.music_unknown_album)

    val allTracks = remember(rawAudio, overrides, playCounts, deletedUris, unknownArtist, unknownAlbum) {
        rawAudio.filterNot { it.uri.toString() in deletedUris }.map { m ->
            val ov = overrides[m.uri.toString()]
            val title = ov?.title?.takeIf { it.isNotBlank() }
                ?: m.title.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                ?: cleanTrackName(m.name)
            val artist = ov?.artist?.takeIf { it.isNotBlank() }
                ?: m.artist.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                ?: unknownArtist
            val album = m.album.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) } ?: unknownAlbum
            MusicTrackView(
                media = m,
                displayTitle = title,
                displayArtist = artist,
                displayAlbum = album,
                customCoverPath = ov?.coverPath,
                playCount = playCounts[m.uri.toString()] ?: 0
            )
        }
    }

    var section by remember { mutableStateOf(MusicSection.SONGS) }
    var sort by remember { mutableStateOf(MusicSort.DATE) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    var openedPlaylistId by remember { mutableStateOf<String?>(null) }
    var openedAlbumName by remember { mutableStateOf<String?>(null) }
    var openedArtistName by remember { mutableStateOf<String?>(null) }

    var fullPlayerOpen by remember { mutableStateOf(false) }
    var showLyricsInPlayer by remember { mutableStateOf(false) }
    var showQueueInPlayer by remember { mutableStateOf(false) }

    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    var addToPlaylistTracks by remember { mutableStateOf<List<MusicTrackView>>(emptyList()) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var detailsTrack by remember { mutableStateOf<MusicTrackView?>(null) }
    var deleteTrack by remember { mutableStateOf<MusicTrackView?>(null) }
    var lyricsEditorTrack by remember { mutableStateOf<MusicTrackView?>(null) }
    var playlistPickerId by remember { mutableStateOf<String?>(null) }
    var playlistPickerSelected by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(fullPlayerOpen) { onFullscreenChanged(fullPlayerOpen) }
    DisposableEffect(Unit) { onDispose { onFullscreenChanged(false) } }

    // Bind to persistent MusicPlaybackService so the live notification stays active.
    var service by remember { mutableStateOf<MusicPlaybackService?>(null) }
    val connection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = (binder as? MusicPlaybackService.LocalBinder)?.service
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
    }
    DisposableEffect(context) {
        val intent = Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_BIND_LOCAL)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        onDispose { runCatching { context.unbindService(connection) } }
    }

    val player = service?.player
    var currentQueue by remember { mutableStateOf<List<MusicTrackView>>(emptyList()) }
    var currentTrack by remember { mutableStateOf<MusicTrackView?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var shuffleOn by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var equalizer by remember { mutableStateOf<Equalizer?>(null) }
    var sleepEndMs by remember { mutableLongStateOf(0L) }
    var activeLyrics by remember { mutableStateOf<String?>(null) }

    // Track continuous hold-to-seek on Prev / Next buttons.
    var holdSeekDir by remember { mutableIntStateOf(0) } // -1 rewind, +1 forward
    LaunchedEffect(holdSeekDir, player) {
        val p = player ?: return@LaunchedEffect
        while (holdSeekDir != 0) {
            val dur = p.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: Long.MAX_VALUE
            p.seekTo((p.currentPosition + holdSeekDir * 2500L).coerceIn(0L, dur))
            positionMs = p.currentPosition.coerceAtLeast(0L)
            delay(180L)
        }
    }

    // Load saved permanent lyrics when current track changes.
    LaunchedEffect(currentTrack?.uriStr) {
        val t = currentTrack ?: run { activeLyrics = null; return@LaunchedEffect }
        activeLyrics = withContext(Dispatchers.IO) { LyricsStore.load(context, t.uriStr) }
    }

    fun trackFromPlayerItem(index: Int, p: ExoPlayer): MusicTrackView? {
        val item = runCatching { p.getMediaItemAt(index) }.getOrNull() ?: return null
        val uri = item.localConfiguration?.uri ?: return null
        val uriStr = uri.toString()
        allTracks.firstOrNull { it.uriStr == uriStr }?.let { return it }
        val md = item.mediaMetadata
        val title = md.title?.toString()?.takeIf { it.isNotBlank() }
            ?: cleanTrackName(uri.lastPathSegment ?: "")
        val artist = md.artist?.toString()?.takeIf { it.isNotBlank() } ?: unknownArtist
        val album = md.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: unknownAlbum
        return MusicTrackView(
            media = DeviceMedia(
                uri = uri,
                name = title,
                durationMs = 0L,
                size = 0L,
                mime = "audio/*",
                title = title,
                artist = artist,
                album = album
            ),
            displayTitle = title,
            displayArtist = artist,
            displayAlbum = album,
            customCoverPath = null,
            playCount = 0
        )
    }

    // Poll player state smoothly, restore the queue after reopening, and enforce sleep timer.
    LaunchedEffect(player, allTracks) {
        val p = player ?: return@LaunchedEffect
        while (true) {
            isPlaying = p.isPlaying
            positionMs = p.currentPosition.coerceAtLeast(0L)
            val d = p.duration
            durationMs = if (d == C.TIME_UNSET || d < 0L) 0L else d
            shuffleOn = p.shuffleModeEnabled
            repeatMode = p.repeatMode
            val count = p.mediaItemCount
            val curUri = p.currentMediaItem?.localConfiguration?.uri?.toString()
            if (count > 0) {
                if (currentQueue.isEmpty()) {
                    val restored = (0 until count).mapNotNull { i -> trackFromPlayerItem(i, p) }
                    if (restored.isNotEmpty()) currentQueue = restored
                } else if (currentQueue.size == count) {
                    val refreshed = currentQueue.map { t -> allTracks.firstOrNull { it.uriStr == t.uriStr } ?: t }
                    if (refreshed != currentQueue) currentQueue = refreshed
                }
                if (curUri != null && currentTrack?.uriStr != curUri) {
                    currentTrack = currentQueue.firstOrNull { it.uriStr == curUri }
                        ?: allTracks.firstOrNull { it.uriStr == curUri }
                        ?: trackFromPlayerItem(p.currentMediaItemIndex, p)
                }
            } else if (service != null) {
                if (currentTrack != null || currentQueue.isNotEmpty()) {
                    currentTrack = null
                    currentQueue = emptyList()
                    fullPlayerOpen = false
                }
            }
            if (sleepEndMs > 0L && System.currentTimeMillis() >= sleepEndMs) {
                sleepEndMs = 0L
                p.pause()
            }
            delay(350L)
        }
    }

    // Attach equalizer when audio session becomes available.
    LaunchedEffect(player?.audioSessionId) {
        val sessionId = player?.audioSessionId ?: return@LaunchedEffect
        if (sessionId <= 0 || equalizer != null) return@LaunchedEffect
        runCatching {
            equalizer = Equalizer(0, sessionId).apply { enabled = true }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { equalizer?.release() } }
    }

    fun startForegroundServiceNow() {
        runCatching {
            val intent = Intent(context, MusicPlaybackService::class.java)
                .setAction(MusicPlaybackService.ACTION_BEGIN)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun buildMediaItem(t: MusicTrackView): MediaItem =
        MediaItem.Builder()
            .setUri(t.media.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.displayTitle)
                    .setArtist(t.displayArtist)
                    .setAlbumTitle(t.displayAlbum)
                    .build()
            )
            .build()

    fun playFromList(list: List<MusicTrackView>, index: Int) {
        val p = player ?: return
        if (list.isEmpty() || index !in list.indices) return
        currentQueue = list
        val target = list[index]
        currentTrack = target
        playCounts = bumpPlayCount(context, target.uriStr)
        p.setMediaItems(list.map { buildMediaItem(it) }, index, 0L)
        p.prepare()
        p.playWhenReady = true
        p.play()
        startForegroundServiceNow()
    }

    fun shareTargetContext(): Pair<Context, Boolean> {
        var c: Context = context
        while (c is ContextWrapper) {
            if (c is Activity) return c to true
            c = c.baseContext
        }
        return context to false
    }

    suspend fun toShareableAudioUri(t: MusicTrackView): Uri? = withContext(Dispatchers.IO) {
        val u = t.media.uri
        if (u.scheme == "content" && !u.authority.isNullOrBlank()) {
            val readable = runCatching {
                context.contentResolver.openFileDescriptor(u, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (readable) return@withContext u
        }
        runCatching {
            val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
            val ext = t.media.name.substringAfterLast('.', "").lowercase().takeIf { it.length in 2..5 } ?: "mp3"
            val safe = t.displayTitle.replace(Regex("[^A-Za-z0-9._-]"), "_").take(40).ifBlank { "track" }
            val dest = File(shareDir, "${safe}_${u.toString().hashCode().toUInt()}.$ext")
            if (u.scheme == "file" && !u.path.isNullOrBlank()) {
                val src = File(u.path!!)
                if (src.exists() && src.length() > 0L) src.copyTo(dest, overwrite = true)
            } else {
                context.contentResolver.openInputStream(u)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: return@runCatching null
            }
            if (!dest.exists() || dest.length() <= 0L) return@runCatching null
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
        }.getOrNull()
    }

    fun launchAudioShareChooser(intent: Intent, title: String) {
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val (targetCtx, isActivity) = shareTargetContext()
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!isActivity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { targetCtx.startActivity(chooser) }.onFailure {
            Toast.makeText(context, R.string.music_share, Toast.LENGTH_SHORT).show()
        }
    }

    fun shareTrack(t: MusicTrackView) {
        scope.launch {
            val shareUri = toShareableAudioUri(t)
            if (shareUri == null) {
                Toast.makeText(context, R.string.upload_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val mime = t.media.mime.takeIf { it.startsWith("audio/") } ?: "audio/*"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, t.displayTitle)
                putExtra(Intent.EXTRA_TITLE, t.displayTitle)
                clipData = ClipData.newUri(context.contentResolver, t.displayTitle, shareUri)
            }
            launchAudioShareChooser(intent, t.displayTitle)
        }
    }

    fun hideOrDeleteTracks(tracks: List<MusicTrackView>) {
        if (tracks.isEmpty()) return
        val keys = tracks.map { it.uriStr }.toSet()
        val next = deletedUris + keys
        deletedUris = next
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
            .edit().putStringSet("music_hidden_uris", next).apply()
        tracks.forEach { t -> runCatching { context.contentResolver.delete(t.media.uri, null, null) } }
        selectedKeys = selectedKeys - keys
        if (currentTrack?.uriStr in keys) {
            player?.stop()
            player?.clearMediaItems()
            MusicPlaybackStore.clear(context)
            currentTrack = null
            currentQueue = emptyList()
            fullPlayerOpen = false
        }
    }

    fun hideOrDeleteTrack(t: MusicTrackView) = hideOrDeleteTracks(listOf(t))

    fun removeFromOpenedPlaylist(tracks: List<MusicTrackView>) {
        val pid = openedPlaylistId ?: return
        if (tracks.isEmpty()) return
        tracks.forEach { MediaPlaylistStore.removeTrack(context, "music", pid, it.uriStr) }
        playlists = MediaPlaylistStore.load(context, "music")
        selectedKeys = emptySet()
    }

    fun shareTracks(tracks: List<MusicTrackView>) {
        if (tracks.isEmpty()) return
        if (tracks.size == 1) { shareTrack(tracks.first()); return }
        scope.launch {
            val uris = ArrayList<Uri>()
            for (t in tracks) {
                toShareableAudioUri(t)?.let { uris.add(it) }
            }
            if (uris.isEmpty()) {
                Toast.makeText(context, R.string.upload_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (uris.size == 1) {
                val single = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                    clipData = ClipData.newUri(context.contentResolver, "audio", uris.first())
                }
                launchAudioShareChooser(single, context.getString(R.string.music_share))
                return@launch
            }
            val clip = ClipData.newUri(context.contentResolver, "audio", uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                clipData = clip
            }
            launchAudioShareChooser(intent, context.getString(R.string.music_share))
        }
    }

    fun toggleSelected(key: String) {
        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
    }

    val sortedSongs = remember(allTracks, sort) {
        when (sort) {
            MusicSort.DATE -> allTracks.sortedByDescending { it.media.dateAdded }
            MusicSort.NAME -> allTracks.sortedBy { it.displayTitle.lowercase() }
            MusicSort.ARTIST -> allTracks.sortedBy { it.displayArtist.lowercase() }
            MusicSort.MOST -> allTracks.sortedByDescending { it.playCount }
        }
    }

    val albumGroups = remember(sortedSongs) {
        sortedSongs.groupBy { it.displayAlbum }.toList().sortedBy { it.first.lowercase() }
    }
    val artistGroups = remember(sortedSongs) {
        sortedSongs.groupBy { it.displayArtist }.toList().sortedBy { it.first.lowercase() }
    }
    val selectionList: List<MusicTrackView> = when {
        openedPlaylistId != null -> {
            val uris = playlists.firstOrNull { it.id == openedPlaylistId }?.uris?.toSet() ?: emptySet()
            sortedSongs.filter { it.uriStr in uris }
        }
        openedAlbumName != null -> albumGroups.firstOrNull { it.first == openedAlbumName }?.second ?: emptyList()
        openedArtistName != null -> artistGroups.firstOrNull { it.first == openedArtistName }?.second ?: emptyList()
        section == MusicSection.SONGS -> sortedSongs
        else -> emptyList()
    }

    // Internal back stack: Search -> Full Player -> Opened Detail -> falls through to MainTabs.
    BackHandler(enabled = showSearch) { showSearch = false }
    BackHandler(enabled = !showSearch && fullPlayerOpen) {
        if (showQueueInPlayer || showLyricsInPlayer) {
            showQueueInPlayer = false
            showLyricsInPlayer = false
        } else {
            fullPlayerOpen = false
        }
    }
    BackHandler(enabled = !showSearch && !fullPlayerOpen && (openedPlaylistId != null || openedAlbumName != null || openedArtistName != null)) {
        openedPlaylistId = null
        openedAlbumName = null
        openedArtistName = null
    }
    BackHandler(enabled = !showSearch && !fullPlayerOpen && selectedKeys.isNotEmpty()) {
        selectedKeys = emptySet()
    }

    val themeColor = MaterialTheme.colorScheme.primary
    val sectionRoot = openedPlaylistId == null && openedAlbumName == null && openedArtistName == null && selectedKeys.isEmpty()
    val sectionSwipeModifier = if (sectionRoot) {
        Modifier.pointerInput(section) {
            var totalX = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalX = 0f },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    totalX += dragAmount
                },
                onDragEnd = {
                    if (abs(totalX) > 64.dp.toPx()) {
                        val values = MusicSection.values()
                        val idx = values.indexOf(section)
                        val dir = if (totalX < 0f) 1 else -1
                        section = values[(idx + dir + values.size) % values.size]
                        selectedKeys = emptySet()
                    }
                }
            )
        }
    } else Modifier

    LiquidBackdrop {
        if (showSearch) {
            MusicSearchScreen(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                history = searchHistory,
                allTracks = sortedSongs,
                onSubmitSearch = { q ->
                    if (q.isNotBlank()) {
                        SearchHistoryStore.add(context, "music", q)
                        searchHistory = SearchHistoryStore.load(context, "music")
                    }
                },
                onRemoveHistory = { q ->
                    SearchHistoryStore.remove(context, "music", q)
                    searchHistory = SearchHistoryStore.load(context, "music")
                },
                onClearHistory = {
                    SearchHistoryStore.clear(context, "music")
                    searchHistory = emptyList()
                },
                onPickTrack = { track, list ->
                    if (searchQuery.isNotBlank()) {
                        SearchHistoryStore.add(context, "music", searchQuery)
                        searchHistory = SearchHistoryStore.load(context, "music")
                    }
                    playFromList(list, list.indexOfFirst { it.uriStr == track.uriStr }.coerceAtLeast(0))
                },
                onTransfer = { transferTarget = TransferTarget(it.uriStr, it.displayTitle, MediaKind.MUSIC) },
                onAddPlaylist = { addToPlaylistTracks = listOf(it) },
                onDelete = { deleteTrack = it },
                onShare = { shareTrack(it) },
                onDetails = { detailsTrack = it },
                onBack = { showSearch = false }
            )
        } else if (fullPlayerOpen && currentTrack != null) {
            val active = currentTrack!!
            FullScreenMusicPlayer(
                track = active,
                queue = if (currentQueue.isNotEmpty()) currentQueue else sortedSongs,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                shuffleOn = shuffleOn,
                repeatMode = repeatMode,
                lyrics = activeLyrics,
                showLyrics = showLyricsInPlayer,
                showQueue = showQueueInPlayer,
                onToggleLyrics = {
                    showQueueInPlayer = false
                    showLyricsInPlayer = !showLyricsInPlayer
                },
                onToggleQueue = {
                    showLyricsInPlayer = false
                    showQueueInPlayer = !showQueueInPlayer
                },
                onCreateLyrics = { lyricsEditorTrack = active },
                onCollapse = { fullPlayerOpen = false },
                onPlayPause = {
                    val p = player ?: return@FullScreenMusicPlayer
                    if (p.isPlaying) p.pause() else { p.play(); startForegroundServiceNow() }
                },
                onPrev = {
                    player?.let { skipTrackWrapped(it, -1) }
                    startForegroundServiceNow()
                },
                onNext = {
                    player?.let { skipTrackWrapped(it, 1) }
                    startForegroundServiceNow()
                },
                onHoldSeekChange = { holdSeekDir = it },
                onSeekTo = { ms -> player?.seekTo(ms); positionMs = ms },
                onToggleShuffle = { player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } },
                onCycleRepeat = {
                    player?.let {
                        it.repeatMode = when (it.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                },
                onPickQueueTrack = { idx ->
                    val q = if (currentQueue.isNotEmpty()) currentQueue else sortedSongs
                    playFromList(q, idx)
                },
                onDelete = { deleteTrack = active },
                onShare = { shareTrack(active) },
                onDetails = { detailsTrack = active },
                onTransfer = { transferTarget = TransferTarget(active.uriStr, active.displayTitle, MediaKind.MUSIC) },
                onOpenSettings = { showSettingsDialog = true }
            )
        } else {
            val miniVisible = currentTrack != null
            val listBottomPad = navBottom + if (miniVisible) 114.dp else 18.dp

            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                Column(Modifier.fillMaxSize().then(sectionSwipeModifier)) {
                    // Top bar: normal navigation, or multi-select action bar when tracks are selected.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedKeys.isNotEmpty()) {
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.watch_cancel),
                                onClick = { selectedKeys = emptySet() },
                                size = 38.dp,
                                corner = 12.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.selected_count, selectedKeys.size),
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val allSelected = selectionList.isNotEmpty() && selectionList.all { it.uriStr in selectedKeys }
                                GlassIconButton(
                                    icon = Icons.Rounded.SelectAll,
                                    contentDescription = stringResource(R.string.all),
                                    onClick = {
                                        selectedKeys = if (allSelected) emptySet() else selectionList.map { it.uriStr }.toSet()
                                    },
                                    size = 38.dp,
                                    corner = 12.dp
                                )
                                if (selectionList.isNotEmpty()) {
                                    GlassIconButton(
                                        icon = Icons.Rounded.PlaylistAdd,
                                        contentDescription = stringResource(R.string.add_playlist),
                                        onClick = {
                                            addToPlaylistTracks = sortedSongs.filter { it.uriStr in selectedKeys }
                                        },
                                        size = 38.dp,
                                        corner = 12.dp
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.music_share),
                                        onClick = { shareTracks(selectionList.filter { it.uriStr in selectedKeys }) },
                                        size = 38.dp,
                                        corner = 12.dp
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete_action),
                                        onClick = { showBulkDeleteConfirm = true },
                                        size = 38.dp,
                                        corner = 12.dp
                                    )
                                }
                            }
                        } else {
                            if (openedPlaylistId != null || openedAlbumName != null || openedArtistName != null) {
                                GlassIconButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    onClick = {
                                        openedPlaylistId = null
                                        openedAlbumName = null
                                        openedArtistName = null
                                    },
                                    size = 38.dp,
                                    corner = 12.dp
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = when {
                                    openedPlaylistId != null -> playlists.firstOrNull { it.id == openedPlaylistId }?.name ?: stringResource(R.string.music_tab_playlists)
                                    openedAlbumName != null -> openedAlbumName!!
                                    openedArtistName != null -> openedArtistName!!
                                    else -> stringResource(R.string.music_player_title)
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (section == MusicSection.PLAYLISTS && openedPlaylistId == null) {
                                    GlassIconButton(
                                        icon = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.music_create_playlist),
                                        onClick = { showCreatePlaylist = true },
                                        size = 38.dp,
                                        corner = 12.dp
                                    )
                                }
                                if (openedPlaylistId != null) {
                                    GlassIconButton(
                                        icon = Icons.Rounded.PlaylistAdd,
                                        contentDescription = stringResource(R.string.playlist_add),
                                        onClick = {
                                            playlistPickerSelected = emptySet()
                                            playlistPickerId = openedPlaylistId
                                        },
                                        size = 38.dp,
                                        corner = 12.dp
                                    )
                                }
                                GlassIconButton(
                                    icon = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search),
                                    onClick = { showSearch = true },
                                    size = 38.dp,
                                    corner = 12.dp
                                )
                                Box {
                                    GlassIconButton(
                                        icon = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = stringResource(R.string.video_sort_label),
                                        onClick = { showSortMenu = true },
                                        size = 38.dp,
                                        corner = 12.dp
                                    )
                                    GlassDropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        val sortOptions = listOf(
                                            MusicSort.DATE to R.string.sort_date,
                                            MusicSort.NAME to R.string.sort_name,
                                            MusicSort.ARTIST to R.string.sort_artist,
                                            MusicSort.MOST to R.string.sort_most
                                        )
                                        sortOptions.forEachIndexed { index, (s, labelRes) ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        stringResource(labelRes),
                                                        color = Color.White,
                                                        fontWeight = if (sort == s) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                trailingIcon = if (sort == s) {
                                                    { Icon(Icons.Rounded.CheckCircle, null, tint = themeColor, modifier = Modifier.size(18.dp)) }
                                                } else null,
                                                onClick = { sort = s; showSortMenu = false }
                                            )
                                            if (index != sortOptions.lastIndex) GlassDropdownDivider()
                                        }
                                    }
                                }
                                GlassIconButton(
                                    icon = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.music_settings),
                                    onClick = { showSettingsDialog = true },
                                    size = 38.dp,
                                    corner = 12.dp
                                )
                            }
                        }
                    }

                    // Floating curved glass tab bar: Play List | Songs | Albums | Artists
                    if (openedPlaylistId == null && openedAlbumName == null && openedArtistName == null && selectedKeys.isEmpty()) {
                        val tabsShape = RoundedCornerShape(22.dp)
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            shape = tabsShape,
                            color = glassFillColor(0.14f),
                            border = BorderStroke(1.2.dp, glassBorderColor(0.88f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    MusicSection.PLAYLISTS to R.string.music_tab_playlists,
                                    MusicSection.SONGS to R.string.music_tab_songs,
                                    MusicSection.ALBUMS to R.string.music_tab_albums,
                                    MusicSection.ARTISTS to R.string.music_tab_artists
                                ).forEach { (sec, labelRes) ->
                                    val selected = section == sec
                                    val pillShape = RoundedCornerShape(17.dp)
                                    val tabBg by animateColorAsState(
                                        if (selected) themeColor else Color.Transparent,
                                        animationSpec = tween(220),
                                        label = "musicTabBg"
                                    )
                                    val tabScale by animateFloatAsState(
                                        if (selected) 1f else 0.96f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "musicTabScale"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = tabScale
                                                scaleY = tabScale
                                            }
                                            .clip(pillShape)
                                            .background(tabBg)
                                            .clickable(role = Role.Tab) { section = sec; selectedKeys = emptySet() }
                                            .padding(vertical = 9.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    if (!hasPermission) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            SoftCard {
                                Text(stringResource(R.string.device_media_permission), color = Color.White, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(12.dp))
                                GradientButton(
                                    text = stringResource(R.string.device_media_grant),
                                    onClick = { permLauncher.launch(audioPerm) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else if (openedPlaylistId != null) {
                        val pl = playlists.firstOrNull { it.id == openedPlaylistId }
                        val plTracks = remember(pl, sortedSongs) {
                            val set = pl?.uris?.toSet() ?: emptySet()
                            sortedSongs.filter { it.uriStr in set }
                        }
                        SongListContent(
                            tracks = plTracks,
                            bottomPad = listBottomPad,
                            activeUri = currentTrack?.uriStr,
                            selectedKeys = selectedKeys,
                            onPlay = { idx -> playFromList(plTracks, idx) },
                            onToggleSelect = { toggleSelected(it) },
                            onLongSelect = { toggleSelected(it) },
                            onTransfer = { transferTarget = TransferTarget(it.uriStr, it.displayTitle, MediaKind.MUSIC) },
                            onAddPlaylist = { addToPlaylistTracks = listOf(it) },
                            onDelete = { deleteTrack = it },
                            onShare = { shareTrack(it) },
                            onDetails = { detailsTrack = it }
                        )
                    } else if (openedAlbumName != null) {
                        val list = albumGroups.firstOrNull { it.first == openedAlbumName }?.second ?: emptyList()
                        SongListContent(
                            tracks = list,
                            bottomPad = listBottomPad,
                            activeUri = currentTrack?.uriStr,
                            selectedKeys = selectedKeys,
                            onPlay = { idx -> playFromList(list, idx) },
                            onToggleSelect = { toggleSelected(it) },
                            onLongSelect = { toggleSelected(it) },
                            onTransfer = { transferTarget = TransferTarget(it.uriStr, it.displayTitle, MediaKind.MUSIC) },
                            onAddPlaylist = { addToPlaylistTracks = listOf(it) },
                            onDelete = { deleteTrack = it },
                            onShare = { shareTrack(it) },
                            onDetails = { detailsTrack = it }
                        )
                    } else if (openedArtistName != null) {
                        val list = artistGroups.firstOrNull { it.first == openedArtistName }?.second ?: emptyList()
                        SongListContent(
                            tracks = list,
                            bottomPad = listBottomPad,
                            activeUri = currentTrack?.uriStr,
                            selectedKeys = selectedKeys,
                            onPlay = { idx -> playFromList(list, idx) },
                            onToggleSelect = { toggleSelected(it) },
                            onLongSelect = { toggleSelected(it) },
                            onTransfer = { transferTarget = TransferTarget(it.uriStr, it.displayTitle, MediaKind.MUSIC) },
                            onAddPlaylist = { addToPlaylistTracks = listOf(it) },
                            onDelete = { deleteTrack = it },
                            onShare = { shareTrack(it) },
                            onDetails = { detailsTrack = it }
                        )
                    } else {
                        Crossfade(
                            targetState = section,
                            animationSpec = tween(220),
                            label = "musicSection"
                        ) { activeSection ->
                            when (activeSection) {
                            MusicSection.PLAYLISTS -> {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = listBottomPad),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Prominent frosted Create New Playlist card (matches reference image 2).
                                    item(key = "create_playlist_card") {
                                        val cShape = RoundedCornerShape(22.dp)
                                        Surface(
                                            modifier = Modifier.fillMaxWidth().clip(cShape).clickable { showCreatePlaylist = true },
                                            shape = cShape,
                                            color = glassFillColor(0.24f),
                                            border = BorderStroke(1.2.dp, glassBorderColor(0.88f))
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.White.copy(alpha = 0.22f))
                                                        .border(1.dp, glassBorderColor(0.9f), RoundedCornerShape(14.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = stringResource(R.string.music_create_playlist),
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.music_playlist_name),
                                                        color = Color.White.copy(alpha = 0.78f),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (playlists.isEmpty()) {
                                        item(key = "empty_playlists") {
                                            Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                                                Text(stringResource(R.string.playlist_empty), color = Color.White.copy(alpha = 0.80f))
                                            }
                                        }
                                    } else {
                                        items(playlists, key = { it.id }) { pl ->
                                            val plTracks = pl.uris.mapNotNull { u -> sortedSongs.firstOrNull { it.uriStr == u } }
                                            PlaylistRowCard(
                                                playlist = pl,
                                                songCount = plTracks.size,
                                                onClick = { openedPlaylistId = pl.id },
                                                onPlay = {
                                                    if (plTracks.isNotEmpty()) playFromList(plTracks, 0)
                                                    else openedPlaylistId = pl.id
                                                },
                                                onDelete = {
                                                    MediaPlaylistStore.delete(context, "music", pl.id)
                                                    playlists = MediaPlaylistStore.load(context, "music")
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            MusicSection.SONGS -> SongListContent(
                                tracks = sortedSongs,
                                bottomPad = listBottomPad,
                                activeUri = currentTrack?.uriStr,
                                selectedKeys = selectedKeys,
                                onPlay = { idx -> playFromList(sortedSongs, idx) },
                                onToggleSelect = { toggleSelected(it) },
                                onLongSelect = { toggleSelected(it) },
                                onTransfer = { transferTarget = TransferTarget(it.uriStr, it.displayTitle, MediaKind.MUSIC) },
                                onAddPlaylist = { addToPlaylistTracks = listOf(it) },
                                onDelete = { deleteTrack = it },
                                onShare = { shareTrack(it) },
                                onDetails = { detailsTrack = it }
                            )
                            MusicSection.ALBUMS -> MusicGroupGrid(
                                groups = albumGroups,
                                fallbackIcon = Icons.Rounded.Album,
                                bottomPad = listBottomPad,
                                onOpen = { openedAlbumName = it }
                            )
                            MusicSection.ARTISTS -> MusicGroupGrid(
                                groups = artistGroups,
                                fallbackIcon = Icons.Rounded.Person,
                                bottomPad = listBottomPad,
                                onOpen = { openedArtistName = it }
                            )
                            }
                        }
                    }
                }

                // Mini player bar above the floating bottom navigation bar (tap or drag UP to expand).
                if (currentTrack != null) {
                    MiniPlayerBar(
                        track = currentTrack!!,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onExpand = { fullPlayerOpen = true },
                        onPlayPause = {
                            val p = player ?: return@MiniPlayerBar
                            if (p.isPlaying) p.pause() else { p.play(); startForegroundServiceNow() }
                        },
                        onPrev = { player?.let { skipTrackWrapped(it, -1) }; startForegroundServiceNow() },
                        onNext = { player?.let { skipTrackWrapped(it, 1) }; startForegroundServiceNow() },
                        onHoldSeekChange = { holdSeekDir = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 16.dp, bottom = navBottom + 20.dp)
                    )
                }
            }
        }
    }

    // Dialogs
    transferTarget?.let { target ->
        TransferDialog(target = target, onOpenWatch = onOpenWatch, onDismiss = { transferTarget = null })
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name, coverUri ->
                MediaPlaylistStore.create(context, "music", name, coverUri)
                playlists = MediaPlaylistStore.load(context, "music")
                showCreatePlaylist = false
                Toast.makeText(context, R.string.playlist_created, Toast.LENGTH_SHORT).show()
            }
        )
    }

    addToPlaylistTracks.takeIf { it.isNotEmpty() }?.let { tracks ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { addToPlaylistTracks = emptyList() },
            onPick = { pl ->
                tracks.forEach { MediaPlaylistStore.addTrack(context, "music", pl.id, it.uriStr) }
                playlists = MediaPlaylistStore.load(context, "music")
                selectedKeys = emptySet()
                addToPlaylistTracks = emptyList()
                Toast.makeText(context, R.string.music_added, Toast.LENGTH_SHORT).show()
            },
            onCreateNew = { name ->
                val pl = MediaPlaylistStore.create(context, "music", name, null)
                tracks.forEach { MediaPlaylistStore.addTrack(context, "music", pl.id, it.uriStr) }
                playlists = MediaPlaylistStore.load(context, "music")
                selectedKeys = emptySet()
                addToPlaylistTracks = emptyList()
                Toast.makeText(context, R.string.playlist_created, Toast.LENGTH_SHORT).show()
            }
        )
    }

    playlistPickerId?.let { pickerId ->
        val pickerPl = playlists.firstOrNull { it.id == pickerId }
        if (pickerPl != null) {
            val existing = pickerPl.uris.toSet()
            GlassAlertDialog(
                onDismissRequest = {
                    playlistPickerId = null
                    playlistPickerSelected = emptySet()
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(26.dp),
                title = {
                    Text(
                        stringResource(R.string.playlist_add),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    if (sortedSongs.isEmpty()) {
                        Text(
                            stringResource(R.string.playlist_empty),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 390.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(sortedSongs, key = { it.uriStr }) { t ->
                                val already = t.uriStr in existing
                                val picked = t.uriStr in playlistPickerSelected
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (picked) themeColor.copy(alpha = 0.28f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .clickable(enabled = !already) {
                                            playlistPickerSelected = if (picked) {
                                                playlistPickerSelected - t.uriStr
                                            } else {
                                                playlistPickerSelected + t.uriStr
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackCoverImage(track = t, size = 38.dp, corner = 10.dp)
                                    Spacer(Modifier.width(9.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            t.displayTitle,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (already) stringResource(R.string.music_added) else t.displayArtist,
                                            color = Color.White.copy(alpha = 0.75f),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        if (already || picked) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = if (already) Color.White.copy(alpha = 0.45f) else themeColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = playlistPickerSelected.isNotEmpty(),
                        onClick = {
                            playlistPickerSelected.forEach {
                                MediaPlaylistStore.addTrack(context, "music", pickerId, it)
                            }
                            playlists = MediaPlaylistStore.load(context, "music")
                            playlistPickerId = null
                            playlistPickerSelected = emptySet()
                            Toast.makeText(context, R.string.music_added, Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(
                            stringResource(R.string.watch_ok),
                            color = if (playlistPickerSelected.isNotEmpty()) themeColor else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        playlistPickerId = null
                        playlistPickerSelected = emptySet()
                    }) {
                        Text(stringResource(R.string.dlg_cancel), color = Color.White)
                    }
                }
            )
        }
    }

    detailsTrack?.let { track ->
        TrackDetailsDialog(
            track = track,
            onDismiss = { detailsTrack = null },
            onSave = { newTitle, newArtist, newCoverUri ->
                TrackMetaStore.update(context, track.uriStr, newTitle, newArtist, newCoverUri)
                overrides = TrackMetaStore.loadAll(context)
                if (currentTrack?.uriStr == track.uriStr) {
                    val ov = overrides[track.uriStr]
                    currentTrack = track.copy(
                        displayTitle = ov?.title ?: newTitle,
                        displayArtist = ov?.artist ?: newArtist,
                        customCoverPath = ov?.coverPath ?: track.customCoverPath
                    )
                }
                detailsTrack = null
                Toast.makeText(context, R.string.track_saved, Toast.LENGTH_SHORT).show()
            }
        )
    }

    deleteTrack?.let { track ->
        val playlistContext = openedPlaylistId != null && !showSearch
        GlassAlertDialog(
            onDismissRequest = { deleteTrack = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    stringResource(if (playlistContext) R.string.playlist_remove else R.string.delete_action),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text(track.displayTitle, color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    if (playlistContext) removeFromOpenedPlaylist(listOf(track)) else hideOrDeleteTrack(track)
                    deleteTrack = null
                }) {
                    Text(
                        stringResource(if (playlistContext) R.string.playlist_remove else R.string.delete_action),
                        color = if (playlistContext) themeColor else MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTrack = null }) { Text(stringResource(R.string.dlg_cancel), color = Color.White) }
            }
        )
    }

    if (showBulkDeleteConfirm) {
        val playlistContext = openedPlaylistId != null && !showSearch
        GlassAlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    stringResource(if (playlistContext) R.string.playlist_remove else R.string.delete_action),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    stringResource(if (playlistContext) R.string.playlist_remove else R.string.library_multi_delete_confirm),
                    color = Color.White
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val tracks = sortedSongs.filter { it.uriStr in selectedKeys }
                    if (playlistContext) removeFromOpenedPlaylist(tracks) else hideOrDeleteTracks(tracks)
                    showBulkDeleteConfirm = false
                }) {
                    Text(
                        stringResource(if (playlistContext) R.string.playlist_remove else R.string.delete_action),
                        color = if (playlistContext) themeColor else MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text(stringResource(R.string.dlg_cancel), color = Color.White) }
            }
        )
    }

    lyricsEditorTrack?.let { track ->
        LyricsEditorDialog(
            initial = activeLyrics ?: "",
            onDismiss = { lyricsEditorTrack = null },
            onSave = { text ->
                val ok = LyricsStore.savePermanent(context, track.uriStr, text)
                activeLyrics = text.trim().takeIf { it.isNotEmpty() }
                showLyricsInPlayer = activeLyrics != null
                lyricsEditorTrack = null
                if (ok) Toast.makeText(context, R.string.lyrics_saved_permanent, Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showSettingsDialog) {
        MusicSettingsDialog(
            equalizer = equalizer,
            sleepEndMs = sleepEndMs,
            onSetSleepMinutes = { mins ->
                sleepEndMs = if (mins <= 0) 0L else System.currentTimeMillis() + mins * 60_000L
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun SongListContent(
    tracks: List<MusicTrackView>,
    bottomPad: Dp,
    activeUri: String?,
    selectedKeys: Set<String>,
    onPlay: (Int) -> Unit,
    onToggleSelect: (String) -> Unit,
    onLongSelect: (String) -> Unit,
    onTransfer: (MusicTrackView) -> Unit,
    onAddPlaylist: (MusicTrackView) -> Unit,
    onDelete: (MusicTrackView) -> Unit,
    onShare: (MusicTrackView) -> Unit,
    onDetails: (MusicTrackView) -> Unit
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(bottom = bottomPad), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.device_media_empty), color = Color.White.copy(alpha = 0.85f))
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        itemsIndexed(tracks, key = { _, t -> t.uriStr }) { index, track ->
            SongRowCard(
                track = track,
                active = track.uriStr == activeUri,
                selected = track.uriStr in selectedKeys,
                selectionMode = selectedKeys.isNotEmpty(),
                onClick = { if (selectedKeys.isNotEmpty()) onToggleSelect(track.uriStr) else onPlay(index) },
                onLongClick = { onLongSelect(track.uriStr) },
                onTransfer = { onTransfer(track) },
                onAddPlaylist = { onAddPlaylist(track) },
                onDelete = { onDelete(track) },
                onShare = { onShare(track) },
                onDetails = { onDetails(track) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongRowCard(
    track: MusicTrackView,
    active: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTransfer: () -> Unit,
    onAddPlaylist: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(18.dp)
    val themeColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = if (selected) themeColor.copy(alpha = 0.36f) else if (active) themeColor.copy(alpha = 0.28f) else glassFillColor(0.13f),
        border = BorderStroke(if (selected || active) 1.6.dp else 1.1.dp, glassBorderColor(if (selected || active) 1f else 0.78f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackCoverImage(track = track, size = 50.dp, corner = 13.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.displayTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.displayArtist,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (selected) themeColor else Color.White.copy(alpha = 0.10f))
                        .border(1.2.dp, if (selected) Color.White.copy(alpha = 0.9f) else glassBorderColor(0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                IconButton(onClick = onTransfer, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.watch_more), tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    GlassDropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.music_add_to_album_playlist), color = Color.White) },
                            onClick = { menuOpen = false; onAddPlaylist() }
                        )
                        GlassDropdownDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.music_share), color = Color.White) },
                            onClick = { menuOpen = false; onShare() }
                        )
                        GlassDropdownDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.music_track_details), color = Color.White) },
                            onClick = { menuOpen = false; onDetails() }
                        )
                        GlassDropdownDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_action), color = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: UserPlaylist,
    songCount: Int,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val bmp = remember(playlist.coverPath) {
        playlist.coverPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = glassFillColor(0.20f),
        border = BorderStroke(1.1.dp, glassBorderColor(0.85f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    .border(1.dp, glassBorderColor(0.85f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (bmp != null) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(playlist.name, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.music_songs_count, songCount), color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(1.dp, glassBorderColor(0.85f), CircleShape)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.music_play_pause), tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_action), tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun MusicGroupGrid(
    groups: List<Pair<String, List<MusicTrackView>>>,
    fallbackIcon: ImageVector,
    bottomPad: Dp,
    onOpen: (String) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight()) {
        val cell = (maxWidth - 10.dp) / 2
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (groups.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.device_media_empty), color = Color.White.copy(alpha = 0.78f))
                }
            } else {
                groups.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { (title, tracks) ->
                            GroupRowCard(
                                title = title,
                                subtitle = stringResource(R.string.music_songs_count, tracks.size),
                                sampleTrack = tracks.firstOrNull(),
                                fallbackIcon = fallbackIcon,
                                onClick = { onOpen(title) },
                                modifier = Modifier.width(cell)
                            )
                        }
                        if (rowItems.size == 1) Spacer(Modifier.width(cell))
                    }
                }
            }
            Spacer(Modifier.height(bottomPad))
        }
    }
}

@Composable
private fun GroupRowCard(
    title: String,
    subtitle: String,
    sampleTrack: MusicTrackView?,
    fallbackIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier.clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = glassFillColor(0.14f),
        border = BorderStroke(1.1.dp, glassBorderColor(0.80f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sampleTrack != null) {
                TrackCoverImage(sampleTrack, size = 42.dp, corner = 12.dp, fallbackIcon = fallbackIcon)
            } else {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(fallbackIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TrackCoverImage(
    track: MusicTrackView,
    size: Dp,
    corner: Dp,
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bmp by remember(track.uriStr, track.customCoverPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(track.uriStr, track.customCoverPath) {
        bmp = withContext(Dispatchers.IO) { loadCoverBitmap(context, track, 512) }
    }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
            .border(1.dp, glassBorderColor(0.75f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(bitmap = bmp!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(fallbackIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.45f))
        }
    }
}

@Composable
private fun MiniPlayerBar(
    track: MusicTrackView,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onHoldSeekChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val themeColor = MaterialTheme.colorScheme.primary
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onExpand)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dy ->
                        dragAccum += dy
                        if (dragAccum < -42f) {
                            dragAccum = 0f
                            onExpand()
                        }
                    }
                )
            },
        shape = shape,
        color = glassFillColor(0.14f),
        border = BorderStroke(1.2.dp, glassBorderColor(0.86f))
    ) {
        Column(Modifier.background(Color.White.copy(alpha = 0.04f))) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackCoverImage(track = track, size = 44.dp, corner = 12.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.displayTitle, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.displayArtist, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HoldSeekIconButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.prev_track),
                    onTap = onPrev,
                    onHoldStart = { onHoldSeekChange(-1) },
                    onHoldEnd = { onHoldSeekChange(0) },
                    size = 34.dp
                )
                IconButton(onClick = onPlayPause, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.music_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                HoldSeekIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.next_track),
                    onTap = onNext,
                    onHoldStart = { onHoldSeekChange(1) },
                    onHoldEnd = { onHoldSeekChange(0) },
                    size = 34.dp
                )
            }
            Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxWidth(progress).height(3.dp).background(themeColor))
            }
        }
    }
}

@Composable
private fun HoldSeekIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    size: Dp = 42.dp
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnHoldStart by rememberUpdatedState(onHoldStart)
    val currentOnHoldEnd by rememberUpdatedState(onHoldEnd)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onLongPress = { currentOnHoldStart() },
                    onPress = {
                        tryAwaitRelease()
                        currentOnHoldEnd()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(size * 0.62f))
    }
}

@Composable
private fun FullScreenMusicPlayer(
    track: MusicTrackView,
    queue: List<MusicTrackView>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleOn: Boolean,
    repeatMode: Int,
    lyrics: String?,
    showLyrics: Boolean,
    showQueue: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onCreateLyrics: () -> Unit,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onHoldSeekChange: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPickQueueTrack: (Int) -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onTransfer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val themeColor = MaterialTheme.colorScheme.primary
    var bmp by remember(track.uriStr, track.customCoverPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(track.uriStr, track.customCoverPath) {
        bmp = withContext(Dispatchers.IO) { loadCoverBitmap(context, track, 768) }
    }
    var menuOpen by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var coverDragX by remember(track.uriStr) { mutableFloatStateOf(0f) }
    var coverRestTarget by remember(track.uriStr) { mutableFloatStateOf(0f) }
    var coverDragging by remember(track.uriStr) { mutableStateOf(false) }
    val coverVisual by animateFloatAsState(
        targetValue = if (coverDragging) coverDragX else coverRestTarget,
        animationSpec = if (coverDragging) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "coverSwipe"
    )
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "playButtonScale"
    )
    val shuffleBg by animateColorAsState(
        if (shuffleOn) themeColor.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(220),
        label = "shuffleBg"
    )
    val shuffleBorder by animateColorAsState(
        if (shuffleOn) themeColor else Color.Transparent,
        animationSpec = tween(220),
        label = "shuffleBorder"
    )
    val repeatBg by animateColorAsState(
        if (repeatMode != Player.REPEAT_MODE_OFF) themeColor.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(220),
        label = "repeatBg"
    )
    val repeatBorder by animateColorAsState(
        if (repeatMode != Player.REPEAT_MODE_OFF) themeColor else Color.Transparent,
        animationSpec = tween(220),
        label = "repeatBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dy ->
                        dragAccum += dy
                        if (dragAccum > 100f) {
                            dragAccum = 0f
                            onCollapse()
                        }
                    }
                )
            }
    ) {
        // Luminous frosted blurred cover backdrop (matches reference image 2 center phone).
        if (bmp != null) {
            Image(
                bitmap = bmp!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (Build.VERSION.SDK_INT >= 31) it.blur(72.dp) else it }
            )
            Box(Modifier.fillMaxSize().background(themeColor.copy(alpha = 0.34f)))
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.08f)))
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: minimize on start, centered Now Playing header, 3-dots on end.
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.back),
                    onClick = onCollapse,
                    size = 40.dp,
                    corner = 999.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        text = stringResource(R.string.music_player_title),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = track.displayAlbum,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    GlassIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.watch_more),
                        onClick = { menuOpen = true },
                        size = 40.dp,
                        corner = 999.dp
                    )
                    GlassDropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.music_share), color = Color.White) },
                            onClick = { menuOpen = false; onShare() }
                        )
                        GlassDropdownDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.music_track_details), color = Color.White) },
                            onClick = { menuOpen = false; onDetails() }
                        )
                        GlassDropdownDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_action), color = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }

            // Center stage: Large square-rounded cover (tap toggles Lyrics) OR Queue list.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val stageShape = RoundedCornerShape(30.dp)
                when {
                    showQueue -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = stageShape,
                            color = glassFillColor(0.24f),
                            border = BorderStroke(1.2.dp, glassBorderColor(0.9f))
                        ) {
                            LazyColumn(
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(queue, key = { idx, t -> "${t.uriStr}_$idx" }) { idx, item ->
                                    val active = item.uriStr == track.uriStr
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) themeColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, if (active) themeColor else Color.Transparent, RoundedCornerShape(16.dp))
                                            .clickable { onPickQueueTrack(idx) }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TrackCoverImage(item, size = 40.dp, corner = 10.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(item.displayTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                                            Text(item.displayArtist, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    showLyrics -> {
                        Surface(
                            modifier = Modifier.fillMaxSize().clip(stageShape).clickable(onClick = onToggleLyrics),
                            shape = stageShape,
                            color = glassFillColor(0.26f),
                            border = BorderStroke(1.2.dp, glassBorderColor(0.9f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (!lyrics.isNullOrBlank()) {
                                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = lyrics,
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center,
                                            lineHeight = androidx.compose.ui.unit.TextUnit(28f, androidx.compose.ui.unit.TextUnitType.Sp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    TextButton(onClick = onCreateLyrics) {
                                        Text(stringResource(R.string.lyrics_manual), color = Color.White)
                                    }
                                } else {
                                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                                    Spacer(Modifier.height(12.dp))
                                    Text(stringResource(R.string.lyrics_none), color = Color.White.copy(alpha = 0.85f))
                                    Spacer(Modifier.height(14.dp))
                                    GradientButton(
                                        text = stringResource(R.string.music_create_lyrics),
                                        onClick = onCreateLyrics,
                                        height = 46.dp
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val coverSide = minOf(maxWidth * 0.92f, maxHeight * 0.98f).coerceAtLeast(96.dp)
                        Box(
                            modifier = Modifier
                                .size(coverSide)
                                .graphicsLayer {
                                    translationX = coverVisual
                                    rotationZ = (coverVisual / 55f).coerceIn(-9f, 9f)
                                }
                                .pointerInput(track.uriStr, queue.size) {
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            coverDragX = 0f
                                            coverRestTarget = 0f
                                            coverDragging = true
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            coverDragX = (coverDragX + dragAmount).coerceIn(-460f, 460f)
                                        },
                                        onDragEnd = {
                                            coverDragging = false
                                            if (abs(coverDragX) > 70.dp.toPx() && queue.size > 1) {
                                                val forward = coverDragX < 0f
                                                coverRestTarget = if (forward) -520f else 520f
                                                if (forward) onNext() else onPrev()
                                            } else {
                                                coverRestTarget = 0f
                                            }
                                        },
                                        onDragCancel = {
                                            coverDragging = false
                                            coverRestTarget = 0f
                                        }
                                    )
                                }
                                .clip(stageShape)
                                .background(glassFillColor(0.24f))
                                .border(1.4.dp, Color.White.copy(alpha = 0.42f), stageShape)
                                .clickable(onClick = onToggleLyrics),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Image(bitmap = bmp!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(84.dp))
                            }
                        }
                        }
                    }
                }
            }

            // Title + artist on start, circular frosted Lyrics toggle on end.
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(track.displayTitle, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(track.displayArtist, color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GlassIconButton(
                    icon = Icons.Rounded.Lyrics,
                    contentDescription = stringResource(R.string.lyrics_manual),
                    onClick = onToggleLyrics,
                    size = 42.dp,
                    corner = 999.dp,
                    filled = showLyrics
                )
            }

            Spacer(Modifier.height(12.dp))

            // Sleek timeline slider with elapsed time on left and duration on right.
            val sliderVal = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            Slider(
                value = sliderVal,
                onValueChange = { f -> if (durationMs > 0L) onSeekTo((f * durationMs).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.30f)
                ),
                modifier = Modifier.fillMaxWidth().height(26.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTimeMs(positionMs), color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall)
                Text(formatTimeMs(durationMs), color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall)
            }

            Spacer(Modifier.height(10.dp))

            // Transport row: Shuffle | Prev (hold=rewind) | Play/Pause | Next (hold=forward) | Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(shuffleBg)
                        .border(1.dp, shuffleBorder, CircleShape)
                        .clickable(onClick = onToggleShuffle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.shuffle), tint = Color.White, modifier = Modifier.size(22.dp))
                }
                HoldSeekIconButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.prev_track),
                    onTap = onPrev,
                    onHoldStart = { onHoldSeekChange(-1) },
                    onHoldEnd = { onHoldSeekChange(0) },
                    size = 50.dp
                )
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(themeColor)
                        .border(2.dp, Color.White.copy(alpha = 0.90f), CircleShape)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.music_play_pause),
                        tint = Color.White,
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                    )
                }
                HoldSeekIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.next_track),
                    onTap = onNext,
                    onHoldStart = { onHoldSeekChange(1) },
                    onHoldEnd = { onHoldSeekChange(0) },
                    size = 50.dp
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(repeatBg)
                        .border(1.dp, repeatBorder, CircleShape)
                        .clickable(onClick = onCycleRepeat),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = stringResource(R.string.repeat_mode),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom floating frosted glass pill dock: Transfer | EQ/Settings | Queue (matches reference image 2).
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = glassFillColor(0.24f),
                border = BorderStroke(1.1.dp, glassBorderColor(0.85f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onTransfer, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.music_settings), tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onToggleQueue, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.queue_title),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicSearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    history: List<String>,
    allTracks: List<MusicTrackView>,
    onSubmitSearch: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPickTrack: (MusicTrackView, List<MusicTrackView>) -> Unit,
    onTransfer: (MusicTrackView) -> Unit,
    onAddPlaylist: (MusicTrackView) -> Unit,
    onDelete: (MusicTrackView) -> Unit,
    onShare: (MusicTrackView) -> Unit,
    onDetails: (MusicTrackView) -> Unit,
    onBack: () -> Unit
) {
    val results = remember(query, allTracks) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else allTracks.filter {
            it.displayTitle.lowercase().contains(q) ||
                it.displayArtist.lowercase().contains(q) ||
                it.displayAlbum.lowercase().contains(q)
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                onClick = onBack,
                size = 42.dp,
                corner = 14.dp
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = wmtFieldColors(),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                        }
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        if (query.isBlank()) {
            if (history.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.music_search_history), color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onClearHistory) {
                        Text(stringResource(R.string.music_clear_history), color = Color.White.copy(alpha = 0.85f))
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(history, key = { it }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                onQueryChange(item)
                                onSubmitSearch(item)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = glassFillColor(0.12f),
                            border = BorderStroke(1.dp, glassBorderColor(0.75f))
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(item, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                IconButton(onClick = { onRemoveHistory(item) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else if (results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.music_no_results), color = Color.White.copy(alpha = 0.85f))
            }
        } else {
            SongListContent(
                tracks = results,
                bottomPad = 100.dp,
                activeUri = null,
                selectedKeys = emptySet(),
                onPlay = { idx -> onPickTrack(results[idx], results) },
                onToggleSelect = {},
                onLongSelect = {},
                onTransfer = onTransfer,
                onAddPlaylist = onAddPlaylist,
                onDelete = onDelete,
                onShare = onShare,
                onDetails = onDetails
            )
        }
    }
}

@Composable
private fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String, Uri?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) coverUri = uri
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.music_create_playlist), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.music_playlist_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (coverUri != null) "✓ " + stringResource(R.string.music_pick_cover) else stringResource(R.string.music_pick_cover),
                        color = Color.White
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onCreate(name.trim(), coverUri) }) {
                Text(stringResource(R.string.create), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel), color = Color.White) }
        }
    )
}

@Composable
private fun AddToPlaylistDialog(
    playlists: List<UserPlaylist>,
    onDismiss: () -> Unit,
    onPick: (UserPlaylist) -> Unit,
    onCreateNew: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.music_add_to_album_playlist), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                playlists.forEach { pl ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onPick(pl) }
                    ) {
                        Text(pl.name, color = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(40) },
                    label = { Text(stringResource(R.string.music_playlist_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                GradientButton(
                    text = stringResource(R.string.create),
                    onClick = { if (newName.isNotBlank()) onCreateNew(newName.trim()) },
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel), color = Color.White) } }
    )
}

@Composable
private fun TrackDetailsDialog(
    track: MusicTrackView,
    onDismiss: () -> Unit,
    onSave: (String, String, Uri?) -> Unit
) {
    var title by remember { mutableStateOf(track.displayTitle) }
    var artist by remember { mutableStateOf(track.displayArtist) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) coverUri = uri
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.music_track_details), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(stringResource(R.string.music_edit_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it.take(80) },
                    label = { Text(stringResource(R.string.music_edit_artist)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (coverUri != null) "✓ " + stringResource(R.string.music_pick_cover) else stringResource(R.string.music_pick_cover),
                        color = Color.White
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title.trim().ifBlank { track.displayTitle }, artist.trim().ifBlank { track.displayArtist }, coverUri) }) {
                Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel), color = Color.White) }
        }
    )
}

@Composable
private fun LyricsEditorDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.music_create_lyrics), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.lyrics_hint)) },
                shape = RoundedCornerShape(16.dp),
                colors = wmtFieldColors(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 300.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text(stringResource(R.string.lyrics_save), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel), color = Color.White) }
        }
    )
}

@Composable
private fun MusicSettingsDialog(
    equalizer: Equalizer?,
    sleepEndMs: Long,
    onSetSleepMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val themeColor = MaterialTheme.colorScheme.primary
    val ink = if (themeColor == Color(0xFFFFC933) || themeColor == Color(0xFFD97706)) Color.Black else Color.White
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.music_settings), color = ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.equalizer_title), color = ink, fontWeight = FontWeight.Bold)
                }
                if (equalizer != null) {
                    val range = runCatching { equalizer.bandLevelRange }.getOrNull() ?: shortArrayOf(-1500, 1500)
                    val bands = runCatching { equalizer.numberOfBands.toInt() }.getOrDefault(0)
                    for (b in 0 until bands.coerceAtMost(5)) {
                        var level by remember(b) {
                            mutableFloatStateOf(runCatching { equalizer.getBandLevel(b.toShort()).toFloat() }.getOrDefault(0f))
                        }
                        val hz = runCatching { equalizer.getCenterFreq(b.toShort()) / 1000 }.getOrDefault(0)
                        Column {
                            Text(if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz", color = ink.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = level,
                                valueRange = range[0].toFloat()..range[1].toFloat(),
                                onValueChange = { v ->
                                    level = v
                                    runCatching { equalizer.setBandLevel(b.toShort(), v.toInt().toShort()) }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = themeColor,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                )
                            )
                        }
                    }
                } else {
                    Text(stringResource(R.string.equalizer_unsupported), color = ink.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.sleep_timer), color = ink, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(0, 15, 30, 45, 60).forEach { mins ->
                        val active = if (mins == 0) sleepEndMs <= 0L else sleepEndMs > 0L
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active && mins == 0) themeColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, themeColor.copy(alpha = 0.85f)),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onSetSleepMinutes(mins) }
                        ) {
                            Text(
                                text = if (mins == 0) stringResource(R.string.sleep_off) else "${mins}m",
                                color = ink,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = ink) }
        }
    )
}
