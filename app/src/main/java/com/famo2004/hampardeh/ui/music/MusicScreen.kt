package com.famo2004.hampardeh.ui.music

import android.Manifest
import android.graphics.Bitmap
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.components.KeepScreenOnWhile
import com.famo2004.hampardeh.ui.components.rememberTvMirror
import com.famo2004.hampardeh.data.AddedAudioStore
import com.famo2004.hampardeh.data.CoverLoader
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.data.MediaFolders
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.theme.LiquidBackdrop
import com.famo2004.hampardeh.ui.theme.themeBackgroundBrush
import com.famo2004.hampardeh.ui.theme.themeGradient
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.util.cleanTrackTitle
import com.famo2004.hampardeh.util.formatTimeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private data class Track(
    val uri: Uri,
    val key: String,
    val name: String,
    val title: String,
    val artist: String,
    val size: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val bucket: String,
    val film: LibraryFilm?
)

private fun trackToMediaItem(track: Track): MediaItem =
    MediaItem.Builder()
        .setUri(track.uri)
        .setMediaId(track.key)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist.ifBlank { track.bucket })
                .build()
        )
        .build()

private fun mediaItemToTrack(item: MediaItem): Track? {
    val uri = item.localConfiguration?.uri ?: return null
    val metadata = item.mediaMetadata
    val title = metadata.title?.toString()?.takeIf { it.isNotBlank() }
        ?: cleanTrackTitle(uri.lastPathSegment ?: item.mediaId)
    return Track(
        uri = uri,
        key = item.mediaId,
        name = uri.lastPathSegment ?: item.mediaId,
        title = title,
        artist = metadata.artist?.toString().orEmpty(),
        size = 0L,
        durationMs = 0L,
        dateAdded = 0L,
        bucket = "",
        film = null
    )
}

private fun uiRepeatToPlayer(mode: Int): Int = when (mode) {
    1 -> Player.REPEAT_MODE_ONE
    2 -> Player.REPEAT_MODE_ALL
    else -> Player.REPEAT_MODE_OFF
}

private fun playerRepeatToUi(mode: Int): Int = when (mode) {
    Player.REPEAT_MODE_ONE -> 1
    Player.REPEAT_MODE_ALL -> 2
    else -> 0
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MusicScreen(@Suppress("UNUSED_PARAMETER") onOpenWatch: (WatchConfig) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) { if (!granted) runCatching { permLauncher.launch(permission) } }
    var library by remember { mutableStateOf(FilmLibrary.list(context, MediaKind.MUSIC.key)) }
    var deviceSongs by remember { mutableStateOf<List<com.famo2004.hampardeh.data.DeviceMedia>>(emptyList()) }
    var addedSongs by remember { mutableStateOf(AddedAudioStore.list(context)) }
    val mirror = rememberTvMirror()
    LaunchedEffect(granted) {
        if (granted) deviceSongs = withContext(Dispatchers.IO) { DeviceMediaStore.listAudio(context) }
    }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(0) }
    var playlistOnly by remember { mutableStateOf(false) }
    var playlist by remember { mutableStateOf(runCatching { JSONObject(prefs.getString("wmt_playlist", "{}") ?: "{}") }.getOrDefault(JSONObject())) }
    var playCounts by remember { mutableStateOf(runCatching { JSONObject(prefs.getString("wmt_play_counts", "{}") ?: "{}") }.getOrDefault(JSONObject())) }
    var current by remember { mutableStateOf<Track?>(null) }
    var lyricsText by remember { mutableStateOf("") }
    var lyricsTitle by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<LibraryFilm?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    var speedIdx by remember { mutableStateOf(0) }
    val speeds = listOf(1f, 1.5f, 2f, 3f, 0.5f)
    var repeatMode by remember { mutableIntStateOf(0) } // 0 off, 1 one, 2 all
    var shuffleOn by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf<List<Track>>(emptyList()) }
    var favOnly by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(runCatching { JSONObject(prefs.getString("wmt_favorites", "{}") ?: "{}") }.getOrDefault(JSONObject())) }
    val lastPositions = remember { runCatching { JSONObject(prefs.getString("wmt_music_last", "{}") ?: "{}") }.getOrDefault(JSONObject()) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var lyricsDraft by remember { mutableStateOf("") }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }

    var folders by remember { mutableStateOf(MediaFolders.folders(context, MediaKind.MUSIC.key)) }
    var currentFolder by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoveFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showNewFolder by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }

    fun reloadFolders() {
        folders = MediaFolders.folders(context, MediaKind.MUSIC.key)
        if (currentFolder != null && currentFolder !in folders) currentFolder = null
    }

    // No copy / no upload: persistable audio URIs are added straight to the library list.
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val n = withContext(Dispatchers.IO) { AddedAudioStore.addAll(context, uris) }
            addedSongs = withContext(Dispatchers.IO) { AddedAudioStore.list(context) }
            if (n == 0) Toast.makeText(context, R.string.library_add_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            if (!text.isNullOrBlank()) { lyricsText = text.take(60000); lyricsTitle = uri.lastPathSegment ?: "" }
        }
    }
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    KeepScreenOnWhile(playing || mirror.mirroring)
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    DisposableEffect(context) {
        val app = context.applicationContext
        var bound = false
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val local = binder as? MusicPlaybackService.LocalBinder ?: return
                player = local.service.player
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                player = null
            }
        }
        bound = runCatching {
            app.bindService(
                Intent(app, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_BIND_LOCAL),
                conn,
                Context.BIND_AUTO_CREATE
            )
        }.getOrDefault(false)
        onDispose {
            if (bound) runCatching { app.unbindService(conn) }
        }
    }
    val equalizer = remember(player) {
        val p = player
        if (p == null) null else runCatching { android.media.audiofx.Equalizer(0, p.audioSessionId) }.getOrNull()
    }
    DisposableEffect(equalizer) {
        onDispose { runCatching { equalizer?.release() } }
    }
    DisposableEffect(player) {
        val p = player
        if (p == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                }

                override fun onPlaybackStateChanged(state: Int) {
                    val d = p.duration
                    duration = if (d == C.TIME_UNSET || d < 0) 0L else d
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val key = mediaItem?.mediaId ?: return
                    val found = queue.firstOrNull { it.key == key }
                        ?: mediaItem?.let { mediaItemToTrack(it) }
                    if (found != null) current = found
                    if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                        val n = playCounts.optInt(key, 0) + 1
                        playCounts.put(key, n)
                        prefs.edit().putString("wmt_play_counts", playCounts.toString()).apply()
                    }
                }

                override fun onRepeatModeChanged(mode: Int) {
                    repeatMode = playerRepeatToUi(mode)
                }

                override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                    shuffleOn = enabled
                }
            }
            p.addListener(listener)
            playing = p.isPlaying
            repeatMode = playerRepeatToUi(p.repeatMode)
            shuffleOn = p.shuffleModeEnabled
            if (p.mediaItemCount > 0) {
                val restored = (0 until p.mediaItemCount).mapNotNull { mediaItemToTrack(p.getMediaItemAt(it)) }
                if (queue.isEmpty()) queue = restored
                val curKey = p.currentMediaItem?.mediaId
                val cur = queue.firstOrNull { it.key == curKey } ?: restored.firstOrNull { it.key == curKey }
                if (cur != null) current = cur
            }
            onDispose {
                val c = current
                if (c != null && p.mediaItemCount > 0) {
                    val pos = runCatching { p.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
                    lastPositions.put(c.key, pos)
                    prefs.edit().putString("wmt_music_last", lastPositions.toString()).apply()
                }
                p.removeListener(listener)
            }
        }
    }
    LaunchedEffect(player) {
        val p = player ?: return@LaunchedEffect
        var lastSave = 0L
        while (true) {
            if (p.mediaItemCount == 0) {
                if (current != null) current = null
                position = 0L
                duration = 0L
            } else {
                position = p.currentPosition.coerceAtLeast(0L)
                val d = p.duration
                if (d != C.TIME_UNSET && d > 0) duration = d
                val curKey = p.currentMediaItem?.mediaId
                val c = current
                if (curKey != null && c?.key != curKey) {
                    val curItem = p.currentMediaItem
                    current = queue.firstOrNull { it.key == curKey }
                        ?: curItem?.let { mediaItemToTrack(it) }
                }
                val active = current
                val now = System.currentTimeMillis()
                if (active != null && duration > 0L && now - lastSave > 1000L) {
                    lastPositions.put(active.key, position)
                    prefs.edit().putString("wmt_music_last", lastPositions.toString()).apply()
                    lastSave = now
                }
            }
            repeatMode = playerRepeatToUi(p.repeatMode)
            shuffleOn = p.shuffleModeEnabled
            delay(400)
        }
    }
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes > 0) {
            delay(sleepMinutes * 60_000L)
            player?.let { p -> runCatching { p.pause() } }
            sleepMinutes = 0
        }
    }

    val libraryTracks = library.map {
        val uri = Uri.fromFile(File(it.path))
        Track(uri, uri.toString(), it.name, cleanTrackTitle(it.name), "", it.size, 0L, it.addedAt, "کتابخانه", it)
    }
    val deviceTracks = deviceSongs.map {
        val ttl = it.title.trim().ifBlank { cleanTrackTitle(it.name) }
        val art = it.artist.trim().let { a -> if (a.isBlank() || a.equals("<unknown>", true)) "" else a }
        Track(it.uri, it.uri.toString(), it.name, ttl, art, it.size, it.durationMs, it.dateAdded, it.bucket, null)
    }.filter { d -> addedSongs.none { it.uri == d.uri.toString() } }
    val addedTracks = addedSongs.map {
        val uri = Uri.parse(it.uri)
        val ttl = cleanTrackTitle(it.name)
        Track(uri, it.uri, it.name, ttl, it.artist.trim(), it.size, it.durationMs, it.dateAdded, context.getString(R.string.music_added_source), null)
    }
    val folderSet = currentFolder?.let { MediaFolders.itemsIn(context, MediaKind.MUSIC.key, it) }
    val baseTracks = (libraryTracks + addedTracks + deviceTracks).filter { t ->
        (folderSet == null || t.key in folderSet) &&
            (!playlistOnly || playlist.has(t.key)) &&
            (!favOnly || favorites.has(t.key)) &&
            (query.isBlank() || t.title.contains(query, true) || t.artist.contains(query, true) || t.bucket.contains(query, true))
    }
    val tracks = when (sortMode) {
        1 -> baseTracks.sortedByDescending { it.dateAdded }
        2 -> baseTracks.sortedByDescending { playCounts.optInt(it.key, 0) }
        3 -> baseTracks.sortedByDescending { it.durationMs }
        4 -> baseTracks.sortedBy { it.bucket.lowercase() + "|" + it.title.lowercase() }
        else -> baseTracks.sortedBy { it.title.lowercase() }
    }
    val sortLabelRes = when (sortMode) {
        1 -> R.string.sort_date
        2 -> R.string.sort_most
        3 -> R.string.sort_duration
        4 -> R.string.sort_folder
        else -> R.string.sort_name
    }

    fun saveLastPosition() {
        val p = player ?: return
        val c = current
        if (c != null && p.mediaItemCount > 0) {
            val pos = runCatching { p.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
            lastPositions.put(c.key, pos)
            prefs.edit().putString("wmt_music_last", lastPositions.toString()).apply()
        }
    }
    fun playTrack(t: Track) {
        val p = player ?: return
        saveLastPosition()
        val q = tracks.ifEmpty { listOf(t) }
        queue = q
        val idx = q.indexOfFirst { it.key == t.key }.coerceAtLeast(0)
        val saved = lastPositions.optLong(t.key, 0L)
        val startPos = if (saved > 1500L) saved else 0L
        p.setPlaybackSpeed(speeds[speedIdx])
        p.setMediaItems(q.map { trackToMediaItem(it) }, idx, startPos)
        current = t
        ContextCompat.startForegroundService(
            context.applicationContext,
            Intent(context.applicationContext, MusicPlaybackService::class.java)
                .setAction(MusicPlaybackService.ACTION_BEGIN)
        )
        p.prepare()
        p.play()
    }
    fun playToggle() {
        val p = player ?: return
        if (p.isPlaying || p.playWhenReady) {
            p.pause()
        } else {
            if (p.mediaItemCount == 0) {
                current?.let { playTrack(it) }
                return
            }
            if (p.playbackState == Player.STATE_ENDED) p.seekTo(p.currentMediaItemIndex.coerceAtLeast(0), 0L)
            if (p.playbackState == Player.STATE_IDLE) p.prepare()
            p.play()
        }
    }
    fun playNext() {
        val p = player ?: return
        if (p.mediaItemCount > 0) runCatching { p.seekToNext() }
    }
    fun playPrev() {
        val p = player ?: return
        if (p.mediaItemCount > 0) runCatching { p.seekToPrevious() }
    }
    fun seekBy(deltaMs: Long) {
        val p = player ?: return
        if (p.mediaItemCount == 0) return
        val d = p.duration
        val max = if (d == C.TIME_UNSET || d <= 0L) Long.MAX_VALUE else d
        runCatching { p.seekTo((p.currentPosition + deltaMs).coerceIn(0L, max)) }
    }
    fun cycleRepeat() {
        val p = player ?: return
        val next = (repeatMode + 1) % 3
        repeatMode = next
        p.repeatMode = uiRepeatToPlayer(next)
    }
    fun toggleShuffle() {
        val p = player ?: return
        val next = !shuffleOn
        shuffleOn = next
        p.shuffleModeEnabled = next
    }
    fun toggleFavorite(key: String) {
        if (favorites.has(key)) favorites.remove(key) else favorites.put(key, true)
        prefs.edit().putString("wmt_favorites", favorites.toString()).apply()
        favorites = JSONObject(favorites.toString())
    }

    fun toggleSelect(key: String) {
        selected = if (key in selected) selected - key else selected + key
    }

    fun savePlaylist() {
        prefs.edit().putString("wmt_playlist", playlist.toString()).apply()
        playlist = JSONObject(playlist.toString())
    }

    fun assignSelectedToFolder(folder: String) {
        MediaFolders.assign(context, MediaKind.MUSIC.key, selected, folder)
        reloadFolders()
        selected = emptySet()
        Toast.makeText(context, R.string.saved_to_folder, Toast.LENGTH_SHORT).show()
    }

    fun removeSelectedFromFolder() {
        val folder = currentFolder ?: return
        val inFolder = MediaFolders.itemsIn(context, MediaKind.MUSIC.key, folder)
        val remaining = inFolder - selected
        MediaFolders.remove(context, MediaKind.MUSIC.key, inFolder)
        if (remaining.isNotEmpty()) MediaFolders.assign(context, MediaKind.MUSIC.key, remaining, folder)
        reloadFolders()
        selected = emptySet()
    }

    fun deleteSelected() {
        val keys = selected
        keys.forEach { k -> playlist.remove(k) }
        savePlaylist()
        val films = (libraryTracks + deviceTracks).filter { it.key in keys }.mapNotNull { it.film }
        films.forEach { FilmLibrary.delete(context, it.id) }
        library = FilmLibrary.list(context, MediaKind.MUSIC.key)
        MediaFolders.remove(context, MediaKind.MUSIC.key, keys)
        val p = player
        if (p != null) {
            if (current?.key in keys) {
                p.pause()
                p.clearMediaItems()
                current = null
            } else {
                for (i in p.mediaItemCount - 1 downTo 0) {
                    if (p.getMediaItemAt(i).mediaId in keys) p.removeMediaItem(i)
                }
            }
        }
        queue = queue.filterNot { it.key in keys }
        reloadFolders()
        selected = emptySet()
        deleteConfirm = false
    }

    val gradient = themeGradient()
    LiquidBackdrop {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF7C8CF5), Color(0xFFD76BA8), Color(0xFF4FC7D4)))),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.music_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = mirror.open, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Cast, contentDescription = stringResource(if (mirror.mirroring) R.string.tv_mirroring else R.string.tv_mirror), tint = if (mirror.mirroring) MaterialTheme.colorScheme.primary else Color.White, modifier = Modifier.size(20.dp))
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { audioPicker.launch(arrayOf("audio/*")) }
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.music_add), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.music_add), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(40) }, singleLine = true, placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }, shape = RoundedCornerShape(12.dp),
                    colors = wmtFieldColors(), modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { sortMode = (sortMode + 1) % 5; selected = emptySet() }) {
                    Icon(Icons.Rounded.Sort, contentDescription = stringResource(R.string.video_sort_default), tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { playlistOnly = !playlistOnly }) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = stringResource(R.string.playlist), tint = if (playlistOnly) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f))
                }
                IconButton(onClick = { favOnly = !favOnly }) {
                    Icon(if (favOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = stringResource(R.string.favorites), tint = if (favOnly) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.video_sort_label) + ": " + stringResource(sortLabelRes),
                    color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f)
                )
                if (playlistOnly) {
                    Text(stringResource(R.string.playlist), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                }
            }
            // Folders row (gallery-like categories; tap to enter)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FolderChip(text = stringResource(R.string.folder_all), selected = currentFolder == null, onClick = { currentFolder = null; selected = emptySet() })
                folders.forEach { f ->
                    FolderChip(text = f, selected = currentFolder == f, onClick = { currentFolder = if (currentFolder == f) null else f; selected = emptySet() })
                }
                FolderChip(text = "+ " + stringResource(R.string.folder_new), selected = false, onClick = { newFolderName = ""; showNewFolder = true })
            }
            if (selected.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.selected_count, selected.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { newFolderName = ""; showMoveFolder = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = stringResource(R.string.folder_move), tint = Color.White)
                        }
                        if (currentFolder != null) {
                            IconButton(onClick = { removeSelectedFromFolder() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.folder_remove), tint = Color.White)
                            }
                        }
                        IconButton(onClick = {
                            selected.forEach { k ->
                                val t = (libraryTracks + deviceTracks).firstOrNull { it.key == k }
                                if (playlist.has(k)) playlist.remove(k) else playlist.put(k, t?.name ?: k)
                            }
                            savePlaylist()
                        }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.PlaylistAdd, contentDescription = stringResource(R.string.add_playlist), tint = Color.White)
                        }
                        if (selected.size == 1) {
                            val t = (libraryTracks + deviceTracks).firstOrNull { it.key == selected.first() }
                            if (t != null) {
                                IconButton(onClick = { transferTarget = TransferTarget(t.uri.toString(), t.name, MediaKind.MUSIC); selected = emptySet() }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White)
                                }
                            }
                            if (t?.film != null) {
                                IconButton(onClick = { renameTarget = t.film; renameDraft = t.film.name }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = Color.White)
                                }
                            }
                        }
                        val anyLibrary = selected.any { k -> libraryTracks.any { it.key == k } }
                        if (anyLibrary) {
                            IconButton(onClick = { deleteConfirm = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.library_delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        IconButton(onClick = { selected = emptySet() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.watch_cancel), tint = Color.White)
                        }
                    }
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (!granted && currentFolder == null) {
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.device_media_permission), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { runCatching { permLauncher.launch(permission) } }) { Text(stringResource(R.string.device_media_grant), color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                    }
                }
                items(tracks, key = { it.key }) { t ->
                    val isSelected = t.key in selected
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                if (isSelected) 1.4.dp else 0.8.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.18f),
                                RoundedCornerShape(16.dp)
                            )
                            .combinedClickable(
                                onClick = { if (selected.isEmpty()) playTrack(t) else toggleSelect(t.key) },
                                onLongClick = { toggleSelect(t.key) }
                            ).padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                if (selected.isEmpty()) playTrack(t) else toggleSelect(t.key)
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            TrackCover(uri = t.uri, key = t.key, size = 48.dp, corner = 12.dp)
                            if (current?.key == t.key) {
                                Box(Modifier.size(20.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.play_local),
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = buildString {
                                if (t.artist.isNotBlank()) append(t.artist)
                                if (t.durationMs > 0L) {
                                    if (isNotEmpty()) append(" · ")
                                    append(formatTimeMs(t.durationMs))
                                }
                                if (isEmpty()) append(t.bucket)
                            }
                            Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (playlist.has(t.key)) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = stringResource(R.string.playlist), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { toggleFavorite(t.key) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                if (favorites.has(t.key)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.favorites),
                                tint = if (favorites.has(t.key)) Color(0xFFE58BB8) else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { transferTarget = TransferTarget(t.uri.toString(), t.name, MediaKind.MUSIC) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.Send,
                                contentDescription = stringResource(R.string.transfer_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(6.dp)) }
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        current?.let { t ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp).align(Alignment.BottomCenter),
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF12163F).copy(alpha = 0.82f),
                border = BorderStroke(1.2.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.12f)))),
                tonalElevation = 0.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).clickable {
                                lyricsDraft = lyricsText
                                showLyricsDialog = true
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            TrackCover(uri = t.uri, key = t.key, size = 72.dp, corner = 20.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                t.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    lyricsDraft = lyricsText
                                    showLyricsDialog = true
                                }
                            )
                            Text(
                                t.artist.ifBlank { t.bucket },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { toggleFavorite(t.key) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (favorites.has(t.key)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.favorites),
                                tint = if (favorites.has(t.key)) Color(0xFFE58BB8) else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = { transferTarget = TransferTarget(t.uri.toString(), t.name, MediaKind.MUSIC) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    // Lens-player waveform scrubber
                    val frac = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.matchParentSize()) {
                            val bars = 56
                            val gap = size.width / bars
                            val bw = gap * 0.55f
                            for (i in 0 until bars) {
                                val pseudo = ((i * 37) % 23 + (i * 11) % 17 + 8) / 40f
                                val bh = size.height * (0.22f + 0.78f * pseudo)
                                val x = i * gap + (gap - bw) / 2f
                                val col = if (i.toFloat() / bars <= frac) Color(0xFFE58BB8) else Color.White.copy(alpha = 0.30f)
                                drawRoundRect(
                                    color = col,
                                    topLeft = Offset(x, (size.height - bh) / 2f),
                                    size = androidx.compose.ui.geometry.Size(bw, bh),
                                    cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                                )
                            }
                        }
                        Slider(
                            value = frac,
                            onValueChange = { f -> if (duration > 0) player?.seekTo((f * duration).toLong()) },
                            enabled = duration > 0,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(formatTimeMs(position), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.weight(1f))
                        Text(formatTimeMs(duration), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        IconButton(onClick = { playPrev() }, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.prev_track), tint = Color.White) }
                        IconButton(onClick = { seekBy(-10_000L) }, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.Replay10, contentDescription = null, tint = Color.White) }
                        Box(
                            modifier = Modifier.size(58.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF7C8CF5), Color(0xFFD76BA8), Color(0xFF4FC7D4))))
                                .clickable { playToggle() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(onClick = { seekBy(10_000L) }, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.Forward10, contentDescription = null, tint = Color.White) }
                        IconButton(onClick = { playNext() }, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.next_track), tint = Color.White) }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        TextButton(onClick = { speedIdx = (speedIdx + 1) % speeds.size; player?.setPlaybackSpeed(speeds[speedIdx]) }) { Text(String.format("%.1fx", speeds[speedIdx]), color = Color.White, fontWeight = FontWeight.Bold) }
                        IconButton(onClick = { cycleRepeat() }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                when (repeatMode) { 1 -> Icons.Rounded.RepeatOne; 2 -> Icons.Rounded.Repeat; else -> Icons.Rounded.Repeat },
                                contentDescription = stringResource(R.string.repeat_mode),
                                tint = if (repeatMode == 0) Color.White.copy(alpha = 0.5f) else Color(0xFF9DB0FF)
                            )
                        }
                        IconButton(onClick = { toggleShuffle() }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.shuffle), tint = if (shuffleOn) Color(0xFFE58BB8) else Color.White.copy(alpha = 0.5f))
                        }
                        IconButton(onClick = { lyricsPicker.launch(arrayOf("*/*")) }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.lyrics_pick), tint = Color(0xFF9DB0FF)) }
                        IconButton(onClick = { lyricsDraft = lyricsText; showLyricsDialog = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.lyrics_manual), tint = Color(0xFF8FE3EA)) }
                        IconButton(onClick = { showSleepDialog = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Timer, contentDescription = stringResource(R.string.sleep_timer), tint = if (sleepMinutes > 0) Color(0xFFE58BB8) else Color.White.copy(alpha = 0.7f)) }
                        IconButton(onClick = { showEqualizer = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Equalizer, contentDescription = stringResource(R.string.equalizer_title), tint = Color(0xFF9DB0FF)) }
                        if (lyricsText.isNotBlank()) IconButton(onClick = { lyricsText = ""; lyricsTitle = "" }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.lyrics_clear), tint = Color.White) }
                    }
                    if (sleepMinutes > 0) {
                        Text(stringResource(R.string.sleep_timer) + ": " + stringResource(R.string.sleep_minutes, sleepMinutes), color = Color(0xFFE58BB8), style = MaterialTheme.typography.labelSmall)
                    }
                    if (lyricsText.isNotBlank()) {
                        Text(lyricsText, style = MaterialTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center, lineHeight = 20.sp, modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp))
                    }
                }
            }
        }
    }

    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.folder_new), color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it.take(40) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.folder_name_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newFolderName.trim()
                    if (clean.isNotEmpty()) {
                        MediaFolders.createFolder(context, MediaKind.MUSIC.key, clean)
                        reloadFolders()
                        currentFolder = clean
                    }
                    showNewFolder = false
                }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (showMoveFolder) {
        AlertDialog(
            onDismissRequest = { showMoveFolder = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.folder_move), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    folders.forEach { f ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                assignSelectedToFolder(f)
                                showMoveFolder = false
                            }
                        ) {
                            Text(f, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it.take(40) },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.folder_new)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = wmtFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        val clean = newFolderName.trim()
                        if (clean.isNotEmpty()) assignSelectedToFolder(clean)
                        showMoveFolder = false
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.folder_move), color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = { TextButton(onClick = { showMoveFolder = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (deleteConfirm) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.library_delete), color = Color.White) },
            text = { Text(stringResource(R.string.library_multi_delete_confirm), color = Color.White) },
            confirmButton = { TextButton(onClick = { deleteSelected() }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteConfirm = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
    renameTarget?.let { target ->
        AlertDialog(onDismissRequest = { renameTarget = null }, shape = MaterialTheme.shapes.large, title = { Text(stringResource(R.string.rename_title), color = Color.White) }, text = {
            OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it.take(120) }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = wmtFieldColors(), modifier = Modifier.fillMaxWidth())
        }, confirmButton = {
            TextButton(onClick = {
                val c = renameDraft.trim(); if (c.isNotEmpty()) { FilmLibrary.rename(context, target.id, c); library = FilmLibrary.list(context, MediaKind.MUSIC.key) }
                renameTarget = null
                selected = emptySet()
            }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
        }, dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } })
    }
    if (showLyricsDialog) {
        val manualLyricsTitle = stringResource(R.string.lyrics_manual)
        AlertDialog(
            onDismissRequest = { showLyricsDialog = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.lyrics_manual), color = Color.White) },
            text = {
                OutlinedTextField(
                    value = lyricsDraft,
                    onValueChange = { lyricsDraft = it.take(60000) },
                    placeholder = { Text(stringResource(R.string.lyrics_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    lyricsText = lyricsDraft
                    lyricsTitle = if (lyricsDraft.isNotBlank()) manualLyricsTitle else ""
                    showLyricsDialog = false
                }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { showLyricsDialog = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.sleep_timer), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 10, 20, 30, 60).forEach { m ->
                        val selected = (m == 0 && sleepMinutes == 0) || (m > 0 && sleepMinutes == m)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                sleepMinutes = m
                                showSleepDialog = false
                            }
                        ) {
                            Text(
                                text = if (m == 0) stringResource(R.string.sleep_off) else stringResource(R.string.sleep_minutes, m),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (showEqualizer) {
        val eq = equalizer
        AlertDialog(
            onDismissRequest = { showEqualizer = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.equalizer_title), color = Color.White) },
            text = {
                if (eq == null) {
                    Text(stringResource(R.string.equalizer_unsupported), color = Color.White)
                } else {
                    val bandCount = remember(eq) { runCatching { eq.numberOfBands.toInt() }.getOrDefault(0) }
                    val range = remember(eq) { runCatching { eq.bandLevelRange }.getOrDefault(shortArrayOf(-1500, 1500)) }
                    var eqEnabled by remember(eq) { mutableStateOf(runCatching { eq.enabled }.getOrDefault(false)) }
                    var levels by remember(eq) { mutableStateOf(IntArray(bandCount) { i -> runCatching { eq.getBandLevel(i.toShort()).toInt() }.getOrDefault(0) }) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.equalizer_title), color = Color.White, modifier = Modifier.weight(1f))
                            Switch(checked = eqEnabled, onCheckedChange = { on ->
                                eqEnabled = on
                                runCatching { eq.enabled = on }
                            })
                        }
                        for (i in 0 until bandCount) {
                            val freqHz = remember(eq, i) { runCatching { eq.getCenterFreq(i.toShort()) / 1000 }.getOrDefault(0) }
                            Text(String.format("%d Hz", freqHz), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = levels.getOrElse(i) { 0 }.toFloat(),
                                onValueChange = { v ->
                                    val next = levels.copyOf()
                                    next[i] = v.toInt()
                                    levels = next
                                    runCatching {
                                        eq.setBandLevel(i.toShort(), v.toInt().toShort())
                                        if (!eqEnabled) { eqEnabled = true; eq.enabled = true }
                                    }
                                },
                                valueRange = range[0].toFloat()..range[1].toFloat(),
                                modifier = Modifier.fillMaxWidth().height(28.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEqualizer = false }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) } }
        )
    }
}

@Composable
private fun FolderChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.9f else 0.35f)),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TrackCover(uri: Uri, key: String, size: Dp, corner: Dp = 12.dp) {
    val context = LocalContext.current
    var bmp by remember(key) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(key) {
        bmp = withContext(Dispatchers.IO) { runCatching { CoverLoader.load(context.applicationContext, uri, key) }.getOrNull() }
    }
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF7C8CF5), Color(0xFFD76BA8), Color(0xFF4FC7D4)))),
        contentAlignment = Alignment.Center
    ) {
        val b = bmp
        if (b != null) {
            Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(size * 0.45f))
        }
    }
}
