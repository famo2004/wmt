package com.famo2004.hampardeh.ui.video

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.Display
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.DeviceMedia
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.data.MediaPlaylistStore
import com.famo2004.hampardeh.data.SearchHistoryStore
import com.famo2004.hampardeh.data.TrackMetaStore
import com.famo2004.hampardeh.data.UserPlaylist
import com.famo2004.hampardeh.data.VideoProgressStore
import com.famo2004.hampardeh.ui.LocalFloatingNavPadding
import com.famo2004.hampardeh.ui.components.GlassAlertDialog
import com.famo2004.hampardeh.ui.components.GlassDropdownDivider
import com.famo2004.hampardeh.ui.components.GlassDropdownMenu
import com.famo2004.hampardeh.ui.components.GlassIconButton
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.KeepScreenOnWhile
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.music.MusicPlaybackService
import com.famo2004.hampardeh.ui.theme.LiquidBackdrop
import com.famo2004.hampardeh.ui.theme.VazirFamily
import com.famo2004.hampardeh.ui.theme.glassBorderColor
import com.famo2004.hampardeh.ui.theme.glassFillColor
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.util.SubtitleCue
import com.famo2004.hampardeh.util.SubtitleParser
import com.famo2004.hampardeh.util.formatTimeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PlayItem(val key: String, val uri: Uri, val name: String)

private data class VideoEntry(
    val key: String,
    val uri: Uri,
    val name: String,
    val size: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val film: LibraryFilm?,
    val bucket: String = "Media"
)

private fun shareVideoEntries(context: Context, entries: List<VideoEntry>) {
    if (entries.isEmpty()) return
    val uris = entries.mapNotNull { e ->
        runCatching {
            if (e.uri.scheme == "file") {
                val path = e.uri.path ?: return@runCatching null
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path))
            } else {
                e.uri
            }
        }.getOrNull()
    }
    if (uris.isEmpty()) return
    val title = if (entries.size == 1) entries.first().name else context.getString(R.string.video_title)
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            clipData = ClipData.newUri(context.contentResolver, "video", uris.first())
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "video/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            val clip = ClipData.newUri(context.contentResolver, "video", uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            clipData = clip
        }
    }
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val targetCtx = context.activityOrNull()
    val chooser = Intent.createChooser(intent, title).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (targetCtx == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { (targetCtx ?: context).startActivity(chooser) }
}

private fun Context.activityOrNull(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun VideoPlayerScreen(
    onOpenWatch: (WatchConfig) -> Unit = {},
    onPlayingChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val navBottom = LocalFloatingNavPadding.current
    val themeColor = MaterialTheme.colorScheme.primary
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) {
        if (!granted) runCatching { permLauncher.launch(permission) }
    }

    var deviceVideos by remember { mutableStateOf<List<DeviceMedia>>(emptyList()) }
    var library by remember { mutableStateOf(FilmLibrary.list(context, "video")) }
    var metaOverrides by remember { mutableStateOf(TrackMetaStore.loadAll(context)) }
    var playlists by remember { mutableStateOf(MediaPlaylistStore.load(context, "video")) }
    var searchHistory by remember { mutableStateOf(SearchHistoryStore.load(context, "video")) }
    var hiddenDeviceUris by remember {
        val p = context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
        mutableStateOf(p.getStringSet("video_hidden_uris", emptySet())?.toSet() ?: emptySet())
    }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            deviceVideos = withContext(Dispatchers.IO) { DeviceMediaStore.listVideos(context) }
            loading = false
        }
    }

    var playingQueue by remember { mutableStateOf<List<PlayItem>>(emptyList()) }
    var playingIndex by remember { mutableIntStateOf(-1) }
    var videoTab by remember { mutableIntStateOf(1) } // 1 = Local (shown first), 0 = Playlists
    var playlistOrder by remember {
        val raw = context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
            .getString("video_playlist_order", "") ?: ""
        mutableStateOf(raw.split(",").filter { it.isNotBlank() })
    }
    var dragPlaylistId by remember { mutableStateOf<String?>(null) }
    var dragOverPlaylistId by remember { mutableStateOf<String?>(null) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var folderPath by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableIntStateOf(0) } // 0 newest, 1 duration, 2 name
    var sortMenuOpen by remember { mutableStateOf(false) }

    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistNameDraft by remember { mutableStateOf("") }
    var playlistCoverUri by remember { mutableStateOf<Uri?>(null) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var deleteEntry by remember { mutableStateOf<VideoEntry?>(null) }
    var detailsEntry by remember { mutableStateOf<VideoEntry?>(null) }
    var pendingDeleteKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var playlistToDelete by remember { mutableStateOf<UserPlaylist?>(null) }
    var progressTick by remember { mutableIntStateOf(0) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) playlistCoverUri = uri
    }

    fun reloadPlaylists() {
        playlists = MediaPlaylistStore.load(context, "video")
        if (activePlaylistId != null && playlists.none { it.id == activePlaylistId }) {
            activePlaylistId = null
        }
    }
    fun finalizeDeletedKeys(keys: Set<String>) {
        if (keys.isEmpty()) return
        hiddenDeviceUris = hiddenDeviceUris + keys
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
            .edit().putStringSet("video_hidden_uris", hiddenDeviceUris).apply()
        deviceVideos = deviceVideos.filterNot { it.uri.toString() in keys }
        keys.forEach { k -> VideoProgressStore.reset(context, k) }
        playlists.forEach { pl -> keys.forEach { k -> MediaPlaylistStore.removeTrack(context, "video", pl.id, k) } }
        reloadPlaylists()
        selected = selected - keys
        progressTick++
    }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val keys = pendingDeleteKeys
        pendingDeleteKeys = emptySet()
        if (res.resultCode == Activity.RESULT_OK) finalizeDeletedKeys(keys)
    }
    val orderedPlaylists = remember(playlists, playlistOrder) {
        if (playlistOrder.isEmpty()) playlists
        else {
            val idxMap = playlistOrder.withIndex().associate { it.value to it.index }
            playlists.sortedBy { idxMap[it.id] ?: Int.MAX_VALUE }
        }
    }
    fun savePlaylistOrder(list: List<UserPlaylist>) {
        val ids = list.map { it.id }
        playlistOrder = ids
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
            .edit().putString("video_playlist_order", ids.joinToString(",")).apply()
    }
    fun movePlaylist(fromId: String, toId: String) {
        if (fromId == toId) return
        val cur = orderedPlaylists.toMutableList()
        val fromIdx = cur.indexOfFirst { it.id == fromId }
        val toIdx = cur.indexOfFirst { it.id == toId }
        if (fromIdx < 0 || toIdx < 0) return
        val item = cur.removeAt(fromIdx)
        cur.add(toIdx, item)
        savePlaylistOrder(cur)
    }

    fun reloadMeta() {
        metaOverrides = TrackMetaStore.loadAll(context)
        library = FilmLibrary.list(context, "video")
    }

    val libraryEntries = library.map { film ->
        val uri = Uri.fromFile(File(film.path))
        val key = uri.toString()
        val display = metaOverrides[key]?.title ?: film.name
        VideoEntry(key, uri, display, film.size, 0L, film.addedAt, film, "Library")
    }
    val deviceEntries = deviceVideos.filterNot { it.uri.toString() in hiddenDeviceUris }.map { media ->
        val key = media.uri.toString()
        val display = metaOverrides[key]?.title ?: media.name
        VideoEntry(key, media.uri, display, media.size, media.durationMs, media.dateAdded, null, media.bucket.ifBlank { "Media" })
    }
    val allEntries = remember(libraryEntries, deviceEntries) { libraryEntries + deviceEntries }

    val segmentsOf: (VideoEntry) -> List<String> = { e ->
        e.bucket.split("/").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Media") }
    }

    val sortEntries: (List<VideoEntry>) -> List<VideoEntry> = { list ->
        when (sortMode) {
            1 -> list.sortedByDescending { it.durationMs }
            2 -> list.sortedBy { it.name.lowercase() }
            else -> list.sortedByDescending { it.dateAdded }
        }
    }

    val activePlaylist = playlists.firstOrNull { it.id == activePlaylistId }
    val activePlaylistEntries = if (activePlaylist != null) {
        val map = allEntries.associateBy { it.key }
        sortEntries(activePlaylist.uris.mapNotNull { map[it] })
    } else emptyList()

    val preparingFolder = videoTab == 1 && folderPath.isNotEmpty()
    val folderEntries = if (preparingFolder) {
        allEntries.filter { e ->
            val seg = segmentsOf(e)
            seg.size >= folderPath.size && seg.take(folderPath.size) == folderPath
        }
    } else emptyList()
    val subFolders = if (preparingFolder) {
        folderEntries.filter { segmentsOf(it).size > folderPath.size }
            .map { segmentsOf(it)[folderPath.size] }
            .distinct()
            .sortedBy { it.lowercase() }
    } else emptyList()
    val directEntries = if (preparingFolder) {
        sortEntries(folderEntries.filter { segmentsOf(it).size == folderPath.size })
    } else emptyList()
    val rootFolders = allEntries.groupBy { segmentsOf(it).first() }.toList().sortedBy { it.first.lowercase() }

    val searchResults = if (searchQuery.isNotBlank()) {
        sortEntries(allEntries.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.bucket.contains(searchQuery, ignoreCase = true)
        })
    } else emptyList()

    fun openPlayer(list: List<VideoEntry>, index: Int) {
        if (index !in list.indices) return
        playingQueue = list.map { PlayItem(it.key, it.uri, it.name) }
        playingIndex = index
    }

    fun toggleSelect(key: String) {
        selected = if (key in selected) selected - key else selected + key
    }

    fun deleteEntries(entries: List<VideoEntry>) {
        if (entries.isEmpty()) return
        val libs = entries.filter { it.film != null }
        if (libs.isNotEmpty()) {
            val libKeys = libs.map { it.key }.toSet()
            libs.forEach { e ->
                e.film?.let { FilmLibrary.delete(context, it.id) }
                VideoProgressStore.reset(context, e.key)
            }
            library = FilmLibrary.list(context, "video")
            playlists.forEach { pl -> libKeys.forEach { k -> MediaPlaylistStore.removeTrack(context, "video", pl.id, k) } }
            reloadPlaylists()
            selected = selected - libKeys
            progressTick++
        }
        val devs = entries.filter { it.film == null }
        if (devs.isEmpty()) return
        val uris = devs.map { it.uri }
        val keys = devs.map { it.key }.toSet()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, uris)
                pendingDeleteKeys = keys
                deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                val gone = devs.filter { e -> runCatching { context.contentResolver.delete(e.uri, null, null) > 0 }.getOrDefault(false) }.map { it.key }.toSet()
                finalizeDeletedKeys(gone)
            }
        } else {
            val gone = devs.filter { e -> runCatching { context.contentResolver.delete(e.uri, null, null) > 0 }.getOrDefault(false) }.map { it.key }.toSet()
            finalizeDeletedKeys(gone)
        }
    }

    fun deleteVideoEntry(entry: VideoEntry) = deleteEntries(listOf(entry))

    fun deleteSelected() {
        val keys = selected
        deleteEntries(allEntries.filter { it.key in keys })
        selected = emptySet()
        deleteConfirm = false
    }

    val tabSwipeModifier = if (activePlaylistId == null && folderPath.isEmpty() && selected.isEmpty()) {
        Modifier.pointerInput(videoTab) {
            var totalX = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalX = 0f },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    totalX += dragAmount
                },
                onDragEnd = {
                    if (abs(totalX) > 64.dp.toPx()) {
                        val dir = if (totalX < 0f) 1 else -1
                        videoTab = ((videoTab + dir) % 2 + 2) % 2
                        selected = emptySet()
                    }
                }
            )
        }
    } else Modifier

    val currentPlayingItem = playingQueue.getOrNull(playingIndex)
    if (currentPlayingItem != null) {
        LocalVideoPlayer(
            item = currentPlayingItem,
            hasPrev = playingQueue.size > 1,
            hasNext = playingQueue.size > 1,
            onPrev = {
                if (playingQueue.isNotEmpty()) {
                    playingIndex = (playingIndex - 1 + playingQueue.size) % playingQueue.size
                    progressTick++
                }
            },
            onNext = {
                if (playingQueue.isNotEmpty()) {
                    playingIndex = (playingIndex + 1) % playingQueue.size
                    progressTick++
                }
            },
            onBack = {
                playingIndex = -1
                playingQueue = emptyList()
                progressTick++
            },
            onTransfer = { transferTarget = TransferTarget(it.uri.toString(), it.name, MediaKind.VIDEO) },
            onDelete = { item ->
                val entry = allEntries.firstOrNull { it.key == item.key }
                if (entry != null) deleteEntries(listOf(entry)) else {
                    runCatching { context.contentResolver.delete(item.uri, null, null) }
                    VideoProgressStore.reset(context, item.key)
                    progressTick++
                }
                playingIndex = -1
                playingQueue = emptyList()
            },
            onPlayingChanged = onPlayingChanged
        )
        if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
        return
    }

    // Internal Back stack inside Video Player tab (runs before MainTabs BackHandler).
    BackHandler(enabled = selected.isNotEmpty() || searchOpen || activePlaylistId != null || folderPath.isNotEmpty()) {
        when {
            selected.isNotEmpty() -> selected = emptySet()
            searchOpen -> searchOpen = false
            activePlaylistId != null -> activePlaylistId = null
            folderPath.isNotEmpty() -> folderPath = folderPath.dropLast(1)
        }
    }

    if (searchOpen) {
        VideoSearchScreen(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            history = searchHistory,
            results = searchResults,
            progressTick = progressTick,
            navBottom = navBottom,
            onSubmit = { q ->
                SearchHistoryStore.add(context, "video", q)
                searchHistory = SearchHistoryStore.load(context, "video")
            },
            onPickHistory = { q ->
                searchQuery = q
                SearchHistoryStore.add(context, "video", q)
                searchHistory = SearchHistoryStore.load(context, "video")
            },
            onRemoveHistory = { q ->
                SearchHistoryStore.remove(context, "video", q)
                searchHistory = SearchHistoryStore.load(context, "video")
            },
            onClearHistory = {
                SearchHistoryStore.clear(context, "video")
                searchHistory = emptyList()
            },
            onPlay = { list, idx ->
                if (searchQuery.isNotBlank()) {
                    SearchHistoryStore.add(context, "video", searchQuery)
                    searchHistory = SearchHistoryStore.load(context, "video")
                }
                openPlayer(list, idx)
            },
            onTransfer = { entry -> transferTarget = TransferTarget(entry.uri.toString(), entry.name, MediaKind.VIDEO) },
            onAddPlaylist = { entry ->
                selected = setOf(entry.key)
                showAddToPlaylist = true
            },
            onShare = { entry -> shareVideoEntries(context, listOf(entry)) },
            onDetails = { entry -> detailsEntry = entry },
            onDelete = { entry -> deleteEntry = entry },
            onBack = { searchOpen = false }
        )
    } else {
        LiquidBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(tabSwipeModifier)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Video Player on start, + (new playlist), Search, Sort on end.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.video_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.video_new_playlist),
                        onClick = {
                            playlistNameDraft = ""
                            playlistCoverUri = null
                            showCreatePlaylist = true
                        }
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search),
                        onClick = { searchOpen = true }
                    )
                    Box {
                        GlassIconButton(
                            icon = Icons.Rounded.Sort,
                            contentDescription = stringResource(R.string.video_sort_default),
                            onClick = { sortMenuOpen = true }
                        )
                        GlassDropdownMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false }
                        ) {
                            val options = listOf(
                                0 to R.string.sort_date,
                                1 to R.string.sort_duration,
                                2 to R.string.sort_name
                            )
                            options.forEachIndexed { index, (mode, labelRes) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(labelRes),
                                            color = Color.White,
                                            fontWeight = if (sortMode == mode) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (sortMode == mode) {
                                        { Icon(Icons.Rounded.CheckCircle, null, tint = themeColor, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        sortMode = mode
                                        sortMenuOpen = false
                                    }
                                )
                                if (index != options.lastIndex) GlassDropdownDivider()
                            }
                        }
                    }
                }

                // Floating curved glass sub-tabs: Playlists / Local
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0A0A12).copy(alpha = 0.45f),
                    border = BorderStroke(1.2.dp, glassBorderColor(0.85f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(glassFillColor(0.14f))
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1 to R.string.video_tab_local,
                            0 to R.string.video_tab_playlists
                        ).forEach { (idx, labelRes) ->
                            val active = videoTab == idx
                            val tabBg by animateColorAsState(
                                if (active) themeColor else Color.Transparent,
                                animationSpec = tween(220),
                                label = "videoTabBg"
                            )
                            val tabScale by animateFloatAsState(
                                if (active) 1f else 0.96f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "videoTabScale"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = tabScale
                                        scaleY = tabScale
                                    }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tabBg)
                                    .clickable {
                                        videoTab = idx
                                        selected = emptySet()
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Current folder / playlist breadcrumb bar
                val inPlaylist = videoTab == 0 && activePlaylist != null
                val inFolder = videoTab == 1 && folderPath.isNotEmpty()
                if (inPlaylist || inFolder) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            size = 36.dp,
                            onClick = {
                                if (inPlaylist) activePlaylistId = null
                                else folderPath = folderPath.dropLast(1)
                                selected = emptySet()
                            }
                        )
                        Text(
                            text = if (inPlaylist) activePlaylist!!.name else folderPath.joinToString(" / "),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (inPlaylist) {
                            GlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete_action),
                                size = 36.dp,
                                onClick = { playlistToDelete = activePlaylist }
                            )
                        }
                    }
                }

                // Selection toolbar (allows renaming ANY video persistently!)
                if (selected.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = glassFillColor(0.24f),
                        border = BorderStroke(1.2.dp, glassBorderColor(0.92f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.selected_count, selected.size),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { showAddToPlaylist = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = stringResource(R.string.playlist_add), tint = Color.White)
                            }
                            IconButton(onClick = {
                                shareVideoEntries(context, allEntries.filter { it.key in selected })
                                selected = emptySet()
                            }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.music_share), tint = Color.White)
                            }
                            if (selected.size == 1) {
                                val e = allEntries.firstOrNull { it.key == selected.first() }
                                if (e != null) {
                                    IconButton(onClick = {
                                        transferTarget = TransferTarget(e.uri.toString(), e.name, MediaKind.VIDEO)
                                        selected = emptySet()
                                    }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White)
                                    }
                                    IconButton(onClick = { detailsEntry = e }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.video_details_title), tint = Color.White)
                                    }
                                }
                            }
                            if (selected.isNotEmpty()) {
                                IconButton(onClick = { deleteConfirm = true }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_action), tint = Color.White)
                                }
                            }
                            IconButton(onClick = { selected = emptySet() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.watch_cancel), tint = Color.White)
                            }
                        }
                    }
                }

                if (!granted && videoTab == 1) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = glassFillColor(0.16f),
                        border = BorderStroke(1.2.dp, glassBorderColor(0.85f))
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.device_media_permission),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { runCatching { permLauncher.launch(permission) } }) {
                                Text(stringResource(R.string.device_media_grant), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Content area
                Crossfade(targetState = videoTab, modifier = Modifier.fillMaxWidth().weight(1f), animationSpec = tween(220), label = "videoTab") { activeTab ->
                if (activeTab == 0) {
                    if (activePlaylist == null) {
                        // 2-column curved glass Playlists grid
                        BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight()) {
                            val cell = (maxWidth - 10.dp) / 2
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val hapticPl = LocalHapticFeedback.current
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    orderedPlaylists.chunked(2).forEach { rowItems ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            rowItems.forEach { p ->
                                                val entryMap = allEntries.associateBy { it.key }
                                                val thumbs = p.uris.mapNotNull { entryMap[it]?.uri }.take(4)
                                                val isDragged = dragPlaylistId == p.id
                                                val isTarget = dragOverPlaylistId == p.id && dragPlaylistId != null && dragPlaylistId != p.id
                                                PlaylistFolderCard(
                                                    playlist = p,
                                                    videoCount = p.uris.count { it in entryMap },
                                                    fallbackThumbs = thumbs,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .graphicsLayer {
                                                            scaleX = if (isDragged) 1.04f else 1f
                                                            scaleY = if (isDragged) 1.04f else 1f
                                                            alpha = if (isDragged) 0.92f else 1f
                                                        }
                                                        .then(
                                                            if (isTarget) Modifier.border(2.dp, themeColor, RoundedCornerShape(22.dp))
                                                            else Modifier
                                                        ),
                                                    onClick = {
                                                        if (dragPlaylistId != null) {
                                                            movePlaylist(dragPlaylistId!!, p.id)
                                                            dragPlaylistId = null
                                                            dragOverPlaylistId = null
                                                        } else {
                                                            activePlaylistId = p.id
                                                            selected = emptySet()
                                                        }
                                                    },
                                                    onLongClick = {
                                                        hapticPl.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        if (dragPlaylistId == null && orderedPlaylists.size > 1) {
                                                            dragPlaylistId = p.id
                                                            Toast.makeText(context, R.string.watch_ok, Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            dragPlaylistId = null
                                                            playlistToDelete = p
                                                        }
                                                    }
                                                )
                                            }
                                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (dragPlaylistId != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(themeColor.copy(alpha = 0.22f))
                                                .border(1.dp, glassBorderColor(0.88f), RoundedCornerShape(14.dp))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val idx = orderedPlaylists.indexOfFirst { it.id == dragPlaylistId }
                                                    if (idx > 0) movePlaylist(dragPlaylistId!!, orderedPlaylists[idx - 1].id)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White)
                                            }
                                            Text(
                                                text = orderedPlaylists.firstOrNull { it.id == dragPlaylistId }?.name ?: "",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val idx = orderedPlaylists.indexOfFirst { it.id == dragPlaylistId }
                                                    if (idx >= 0 && idx < orderedPlaylists.lastIndex) movePlaylist(dragPlaylistId!!, orderedPlaylists[idx + 1].id)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Rounded.SkipNext, null, tint = Color.White)
                                            }
                                            TextButton(onClick = {
                                                val pl = orderedPlaylists.firstOrNull { it.id == dragPlaylistId }
                                                dragPlaylistId = null
                                                if (pl != null) playlistToDelete = pl
                                            }) {
                                                Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                            TextButton(onClick = { dragPlaylistId = null }) {
                                                Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                if (playlists.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = glassFillColor(0.14f),
                                        border = BorderStroke(1.2.dp, glassBorderColor(0.75f)),
                                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.VideoLibrary, null, tint = Color.White, modifier = Modifier.size(36.dp))
                                            Text(stringResource(R.string.playlist_empty), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                            TextButton(onClick = {
                                                playlistNameDraft = ""
                                                playlistCoverUri = null
                                                showCreatePlaylist = true
                                            }) {
                                                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.video_new_playlist), color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(navBottom + 12.dp))
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = navBottom + 12.dp)
                        ) {
                            if (activePlaylistEntries.isEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.device_media_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            items(activePlaylistEntries.size, key = { activePlaylistEntries[it].key }) { idx ->
                                val entry = activePlaylistEntries[idx]
                                VideoRow(
                                    entry = entry,
                                    selected = entry.key in selected,
                                    progressTick = progressTick,
                                    showFolder = false,
                                    onClick = {
                                        if (selected.isEmpty()) openPlayer(activePlaylistEntries, idx)
                                        else toggleSelect(entry.key)
                                    },
                                    onLongClick = { toggleSelect(entry.key) },
                                    onTransfer = { transferTarget = TransferTarget(entry.uri.toString(), entry.name, MediaKind.VIDEO) },
                                    onAddPlaylist = {
                                        selected = setOf(entry.key)
                                        showAddToPlaylist = true
                                    },
                                    onShare = { shareVideoEntries(context, listOf(entry)) },
                                    onDetails = { detailsEntry = entry },
                                    onDelete = { deleteEntry = entry }
                                )
                            }
                        }
                    }
                } else {
                    // Local tab: 2-column folder boxes at root, or subfolders + video rows inside a folder.
                    if (folderPath.isEmpty()) {
                        BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight()) {
                            val cell = (maxWidth - 10.dp) / 2
                            Column(
                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rootFolders.chunked(2).forEach { rowItems ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            rowItems.forEach { (name, list) ->
                                                FolderBox(
                                                    title = name,
                                                    count = list.size,
                                                    thumbnails = list.sortedByDescending { it.dateAdded }.take(4).map { it.uri },
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { folderPath = listOf(name); selected = emptySet() }
                                                )
                                            }
                                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                                if (loading) {
                                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = Color.White)
                                    }
                                } else if (rootFolders.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.device_media_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Spacer(Modifier.height(navBottom + 12.dp))
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = navBottom + 12.dp)
                        ) {
                            if (subFolders.isNotEmpty()) {
                                item {
                                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                                        val cell = (maxWidth - 10.dp) / 2
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            subFolders.chunked(2).forEach { rowItems ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                                    rowItems.forEach { sub ->
                                                        val subList = folderEntries.filter {
                                                            segmentsOf(it).getOrNull(folderPath.size) == sub && segmentsOf(it).size > folderPath.size
                                                        }
                                                        FolderBox(
                                                            title = sub,
                                                            count = subList.size,
                                                            thumbnails = subList.sortedByDescending { it.dateAdded }.take(4).map { it.uri },
                                                            modifier = Modifier.weight(1f),
                                                            onClick = { folderPath = folderPath + sub; selected = emptySet() }
                                                        )
                                                    }
                                                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (!loading && directEntries.isEmpty() && subFolders.isEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.device_media_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            items(directEntries.size, key = { directEntries[it].key }) { idx ->
                                val entry = directEntries[idx]
                                VideoRow(
                                    entry = entry,
                                    selected = entry.key in selected,
                                    progressTick = progressTick,
                                    showFolder = false,
                                    onClick = {
                                        if (selected.isEmpty()) openPlayer(directEntries, idx)
                                        else toggleSelect(entry.key)
                                    },
                                    onLongClick = { toggleSelect(entry.key) },
                                    onTransfer = { transferTarget = TransferTarget(entry.uri.toString(), entry.name, MediaKind.VIDEO) },
                                    onAddPlaylist = {
                                        selected = setOf(entry.key)
                                        showAddToPlaylist = true
                                    },
                                    onShare = { shareVideoEntries(context, listOf(entry)) },
                                    onDetails = { detailsEntry = entry },
                                    onDelete = { deleteEntry = entry }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }

    // Create playlist dialog with optional cover picker
    if (showCreatePlaylist) {
        GlassAlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.video_new_playlist), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = playlistNameDraft,
                        onValueChange = { playlistNameDraft = it.take(40) },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.music_playlist_name)) },
                        shape = RoundedCornerShape(16.dp),
                        colors = wmtFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glassFillColor(0.16f),
                        border = BorderStroke(1.2.dp, glassBorderColor(0.88f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { runCatching { coverPicker.launch(arrayOf("image/*")) } }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Text(
                                text = if (playlistCoverUri != null) "✓" else stringResource(R.string.music_pick_cover),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = playlistNameDraft.trim()
                    if (clean.isNotEmpty()) {
                        MediaPlaylistStore.create(context, "video", clean, playlistCoverUri)
                        reloadPlaylists()
                        videoTab = 0
                        Toast.makeText(context, R.string.playlist_created, Toast.LENGTH_SHORT).show()
                    }
                    showCreatePlaylist = false
                }) { Text(stringResource(R.string.watch_ok), color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White.copy(alpha = 0.8f)) }
            }
        )
    }

    // Add selected videos to a playlist
    if (showAddToPlaylist) {
        GlassAlertDialog(
            onDismissRequest = { showAddToPlaylist = false },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.playlist_add), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (playlists.isEmpty()) {
                        Text(stringResource(R.string.playlist_empty), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                    } else {
                        playlists.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = glassFillColor(0.16f),
                                border = BorderStroke(1.dp, glassBorderColor(0.7f)),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                    selected.forEach { uriKey -> MediaPlaylistStore.addTrack(context, "video", p.id, uriKey) }
                                    reloadPlaylists()
                                    selected = emptySet()
                                    showAddToPlaylist = false
                                    Toast.makeText(context, R.string.saved_to_folder, Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text(p.name, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
                            }
                        }
                    }
                    TextButton(onClick = {
                        showAddToPlaylist = false
                        playlistNameDraft = ""
                        playlistCoverUri = null
                        showCreatePlaylist = true
                    }) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.video_new_playlist), color = Color.White)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddToPlaylist = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) }
            }
        )
    }

    // Delete playlist confirmation
    playlistToDelete?.let { pl ->
        GlassAlertDialog(
            onDismissRequest = { playlistToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.delete_action), color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(pl.name, color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    MediaPlaylistStore.delete(context, "video", pl.id)
                    reloadPlaylists()
                    playlistToDelete = null
                }) { Text(stringResource(R.string.delete_action), color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text(stringResource(R.string.watch_cancel), color = Color.White.copy(alpha = 0.8f)) }
            }
        )
    }

    if (deleteConfirm) {
        GlassAlertDialog(
            onDismissRequest = { deleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.delete_action), color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.library_multi_delete_confirm), color = Color.White) },
            confirmButton = {
                TextButton(onClick = { deleteSelected() }) {
                    Text(stringResource(R.string.watch_ok), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White.copy(alpha = 0.8f)) }
            }
        )
    }

    deleteEntry?.let { entry ->
        GlassAlertDialog(
            onDismissRequest = { deleteEntry = null },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.delete_action), color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(entry.name, color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    deleteEntries(listOf(entry))
                    selected = selected - entry.key
                    deleteEntry = null
                }) {
                    Text(stringResource(R.string.delete_action), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteEntry = null }) { Text(stringResource(R.string.watch_cancel), color = Color.White.copy(alpha = 0.8f)) }
            }
        )
    }

    detailsEntry?.let { entry ->
        VideoDetailsDialog(
            entry = entry,
            onDismiss = { detailsEntry = null },
            onSave = { newTitle, newDesc ->
                entry.film?.let { FilmLibrary.rename(context, it.id, newTitle) }
                TrackMetaStore.update(context, entry.key, newTitle, newDesc, null)
                reloadMeta()
                detailsEntry = null
                Toast.makeText(context, R.string.track_saved, Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun VideoDetailsDialog(
    entry: VideoEntry,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val context = LocalContext.current
    val existing = remember(entry.key) { TrackMetaStore.loadAll(context)[entry.key] }
    var title by remember(entry.key) { mutableStateOf(entry.name) }
    var desc by remember(entry.key) { mutableStateOf(existing?.artist.orEmpty()) }
    val sizeText = if (entry.size > 0L) formatSize(entry.size) else ""
    val durText = if (entry.durationMs > 0L) formatTimeMs(entry.durationMs) else ""
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.video_details_title), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text(stringResource(R.string.video_edit_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it.take(200) },
                    label = { Text(stringResource(R.string.video_edit_desc)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (entry.bucket.isNotBlank() || sizeText.isNotBlank() || durText.isNotBlank()) {
                    val info = listOf(entry.bucket, sizeText, durText).filter { it.isNotBlank() }.joinToString(" · ")
                    Text(info, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(title.trim().ifBlank { entry.name }, desc.trim())
            }) { Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel), color = Color.White) }
        }
    )
}

@Composable
private fun VideoSearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    history: List<String>,
    results: List<VideoEntry>,
    progressTick: Int,
    navBottom: androidx.compose.ui.unit.Dp,
    onSubmit: (String) -> Unit,
    onPickHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlay: (List<VideoEntry>, Int) -> Unit,
    onTransfer: (VideoEntry) -> Unit,
    onAddPlaylist: (VideoEntry) -> Unit,
    onShare: (VideoEntry) -> Unit,
    onDetails: (VideoEntry) -> Unit,
    onDelete: (VideoEntry) -> Unit,
    onBack: () -> Unit
) {
    LiquidBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { onQueryChange(it.take(60)) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
                    shape = RoundedCornerShape(18.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            if (query.isBlank()) {
                if (history.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.music_search_history),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearHistory) {
                            Text(stringResource(R.string.music_clear_history), color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = navBottom + 12.dp)
                    ) {
                        items(history, key = { it }) { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = glassFillColor(0.14f),
                                border = BorderStroke(1.dp, glassBorderColor(0.75f)),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onPickHistory(item) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text(item, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onRemoveHistory(item) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.search_hint), color = Color.White.copy(alpha = 0.7f))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = navBottom + 12.dp)
                ) {
                    if (results.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.device_media_empty),
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    items(results.size, key = { results[it].key }) { idx ->
                        val entry = results[idx]
                        VideoRow(
                            entry = entry,
                            selected = false,
                            progressTick = progressTick,
                            showFolder = true,
                            onClick = { onPlay(results, idx) },
                            onLongClick = { onDetails(entry) },
                            onTransfer = { onTransfer(entry) },
                            onAddPlaylist = { onAddPlaylist(entry) },
                            onShare = { onShare(entry) },
                            onDetails = { onDetails(entry) },
                            onDelete = { onDelete(entry) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistFolderCard(
    playlist: UserPlaylist,
    videoCount: Int,
    fallbackThumbs: List<Uri>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val coverBmp = remember(playlist.coverPath) {
        playlist.coverPath?.let { p -> runCatching { BitmapFactory.decodeFile(p) }.getOrNull() }
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(glassFillColor(0.16f))
            .border(1.2.dp, glassBorderColor(0.88f), RoundedCornerShape(22.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            when {
                coverBmp != null -> Image(
                    bitmap = coverBmp.asImageBitmap(),
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                fallbackThumbs.isEmpty() -> Icon(
                    Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
                fallbackThumbs.size == 1 -> VideoThumb(fallbackThumbs[0])
                else -> Column(Modifier.fillMaxSize()) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(fallbackThumbs[0]) }
                        Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(fallbackThumbs.getOrNull(1) ?: fallbackThumbs[0]) }
                    }
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(fallbackThumbs.getOrNull(2) ?: fallbackThumbs[0]) }
                        Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(fallbackThumbs.getOrNull(3) ?: fallbackThumbs[0]) }
                    }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = playlist.name,
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.video_items_count, videoCount),
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoRow(
    entry: VideoEntry,
    selected: Boolean,
    progressTick: Int,
    showFolder: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTransfer: () -> Unit,
    onAddPlaylist: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val themeColor = MaterialTheme.colorScheme.primary
    val progress = remember(entry.key, progressTick) { VideoProgressStore.get(context, entry.key) }
    val cleanName = remember(entry.name) {
        val raw = entry.name.substringBeforeLast('.').ifBlank { entry.name }
        raw.replace('_', ' ').trim().ifBlank { entry.name }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) themeColor.copy(alpha = 0.36f) else glassFillColor(0.14f))
            .border(
                width = if (selected) 1.6.dp else 1.1.dp,
                color = glassBorderColor(if (selected) 1f else 0.78f),
                shape = RoundedCornerShape(20.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            })
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(100.dp, 58.dp).clip(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            VideoThumb(entry.uri)
            if (entry.durationMs > 0L) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(formatTimeMs(entry.durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                }
            }
            if (progress != null && progress.durMs > 0L) {
                val frac = if (progress.completed) 1f else progress.fraction.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(4.dp)
                            .background(themeColor)
                    )
                }
                if (progress.completed) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(themeColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = cleanName,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val details = buildString {
                if (showFolder) append(entry.bucket)
                val sz = formatSize(entry.size)
                if (sz.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(sz)
                }
            }
            Text(
                text = details.ifBlank { entry.bucket },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTransfer()
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White, modifier = Modifier.size(19.dp))
        }
        var menuOpen by remember(entry.key) { mutableStateOf(false) }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.watch_more), tint = Color.White, modifier = Modifier.size(20.dp))
            }
            GlassDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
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
                    text = { Text(stringResource(R.string.video_details_title), color = Color.White) },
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

@Composable
private fun FolderBox(
    title: String,
    count: Int,
    thumbnails: List<Uri>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val themeColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(glassFillColor(0.16f))
            .border(1.2.dp, glassBorderColor(0.88f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(themeColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            when {
                thumbnails.isEmpty() -> Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                thumbnails.size == 1 -> VideoThumb(thumbnails[0])
                else -> {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(thumbnails[0]) }
                            Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(thumbnails.getOrNull(1) ?: thumbnails[0]) }
                        }
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(thumbnails.getOrNull(2) ?: thumbnails[0]) }
                            Box(Modifier.weight(1f).fillMaxSize()) { VideoThumb(thumbnails.getOrNull(3) ?: thumbnails[0]) }
                        }
                    }
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.16f)))
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("$count", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(title, color = Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LocalVideoPlayer(
    item: PlayItem,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onTransfer: (PlayItem) -> Unit,
    onDelete: (PlayItem) -> Unit,
    onPlayingChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val view = LocalView.current
    val activity = remember(view) { view.context.activityOrNull() }
    val themeColor = MaterialTheme.colorScheme.primary
    var locked by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableIntStateOf(0) }
    val speeds = listOf(1f, 1.5f, 2f, 3f, 0.5f)
    val initialBrightness = remember {
        activity?.window?.attributes?.screenBrightness?.takeIf { it in 0.01f..1f } ?: 1f
    }
    var brightness by remember { mutableFloatStateOf(initialBrightness) }
    DisposableEffect(activity) {
        onDispose {
            val w = activity?.window
            if (w != null) runCatching {
                val lp = w.attributes
                lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
        }
    }
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val player = remember { ExoPlayer.Builder(context.applicationContext).build() }
    val currentKeyState = rememberUpdatedState(item.key)
    var playing by remember { mutableStateOf(true) }
    var sleepEndMs by remember { mutableLongStateOf(0L) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    KeepScreenOnWhile(playing || (player.playWhenReady && player.playbackState != Player.STATE_ENDED))
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var cueText by remember { mutableStateOf("") }
    val restored = remember { booleanArrayOf(false) }

    // Vertical gesture bars (icon only, NO text or percentage).
    var brightnessBarVisible by remember { mutableStateOf(false) }
    var volumeBarVisible by remember { mutableStateOf(false) }
    var volumeFraction by remember {
        mutableFloatStateOf(
            audio?.let {
                it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
                    it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            } ?: 0.5f
        )
    }

    // Subtitle state (shared with room player through the same prefs keys).
    val coroutineScope = rememberCoroutineScope()
    var subUri by remember(item.key) { mutableStateOf<Uri?>(null) }
    var subMime by remember(item.key) { mutableStateOf<String?>(null) }
    var subName by remember(item.key) { mutableStateOf<String?>(null) }
    var externalCues by remember(item.key) { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    val bufferedEmbeddedCues = remember(item.key) { ArrayList<SubtitleCue>(512) }
    var subSize by remember { mutableFloatStateOf(prefs.getFloat("sub_size", 18f).coerceIn(10f, 40f)) }
    var subBg by remember { mutableIntStateOf(prefs.getInt("sub_bg", 0xCC000000.toInt())) }
    var subOpacity by remember { mutableFloatStateOf(prefs.getFloat("sub_opacity", 0.8f).coerceIn(0f, 1f)) }
    var subText by remember { mutableIntStateOf(prefs.getInt("sub_text", 0xFFFFFFFF.toInt())) }
    var subBold by remember { mutableStateOf(prefs.getBoolean("sub_bold", false)) }
    var subLine by remember { mutableFloatStateOf(prefs.getFloat("sub_line", 1.35f).coerceIn(0.9f, 2.5f)) }
    val subOffsetMs = 0
    var showSubtitleDialog by remember { mutableStateOf(false) }

    // Smart View / TV Casting state (Wireless Display Presentation + TV Browser HTTP server).
    var tvDisplay by remember { mutableStateOf<Display?>(findPresentationDisplay(context)) }
    var tvPresentation by remember { mutableStateOf<WmtTvPresentation?>(null) }
    val tvCastServer = remember(context) { SmartTvCastServer(context.applicationContext) }
    var tvWebUrl by remember { mutableStateOf<String?>(null) }
    var showCastDialog by remember { mutableStateOf(false) }

    fun evalCueAt(posMs: Long) {
        runCatching {
            val next = when {
                externalCues.isNotEmpty() -> SubtitleParser.findTextAt(externalCues, posMs + subOffsetMs.toLong())
                subOffsetMs != 0 && bufferedEmbeddedCues.isNotEmpty() -> SubtitleParser.findTextAt(bufferedEmbeddedCues, posMs + subOffsetMs.toLong())
                else -> return
            }
            if (next != cueText) cueText = next
        }
    }

    fun buildItem(): MediaItem {
        val u = subUri
        val m = subMime
        if (u != null && m != null && externalCues.isEmpty()) {
            val config = MediaItem.SubtitleConfiguration.Builder(u)
                .setMimeType(m)
                .setLanguage("und")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            return MediaItem.Builder().setUri(item.uri).setSubtitleConfigurations(listOf(config)).build()
        }
        return MediaItem.fromUri(item.uri)
    }

    fun reloadWithSubtitle(wasPlaying: Boolean, pos: Long) {
        player.setMediaItem(buildItem())
        player.setPlaybackSpeed(speeds[speedIdx])
        player.prepare()
        if (pos > 0L) player.seekTo(pos)
        player.playWhenReady = wasPlaying
        if (wasPlaying) player.play()
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, externalCues.isNotEmpty())
            .setSelectUndeterminedTextLanguage(true)
            .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
            .build()
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "subtitle"
            val lower = name.lowercase()
            val mime = when {
                lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                lower.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
                else -> null
            }
            if (mime == null) {
                Toast.makeText(context, R.string.subtitle_unsupported, Toast.LENGTH_LONG).show()
            } else {
                coroutineScope.launch {
                    val bytes = withContext(Dispatchers.IO) {
                        runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                    }
                    if (bytes == null) {
                        Toast.makeText(context, R.string.subtitle_unsupported, Toast.LENGTH_LONG).show()
                        return@launch
                    }
                    val parsed = withContext(Dispatchers.Default) {
                        SubtitleParser.parse(SubtitleParser.decodeBytes(bytes))
                    }
                    subUri = uri
                    subMime = mime
                    subName = name
                    if (parsed.isNotEmpty()) {
                        externalCues = parsed
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                        evalCueAt(player.currentPosition.coerceAtLeast(0L))
                    } else {
                        externalCues = emptyList()
                        val wasPlaying = player.playWhenReady
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        reloadWithSubtitle(wasPlaying, pos)
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onPlayingChanged(true)
        onDispose { onPlayingChanged(false) }
    }

    DisposableEffect(context) {
        val dm = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) { tvDisplay = findPresentationDisplay(context) }
            override fun onDisplayRemoved(displayId: Int) { tvDisplay = findPresentationDisplay(context) }
            override fun onDisplayChanged(displayId: Int) { tvDisplay = findPresentationDisplay(context) }
        }
        dm?.registerDisplayListener(listener, null)
        onDispose { dm?.unregisterDisplayListener(listener) }
    }

    DisposableEffect(tvDisplay, item.key) {
        val disp = tvDisplay
        var pres: WmtTvPresentation? = null
        if (disp != null) {
            runCatching {
                pres = WmtTvPresentation(activity ?: context, disp, player).apply { show() }
            }
        }
        tvPresentation = pres
        onDispose {
            runCatching { pres?.releasePlayerSurface() }
            runCatching { pres?.dismiss() }
            if (tvPresentation === pres) tvPresentation = null
        }
    }

    LaunchedEffect(tvPresentation, cueText, subSize, subText, subBg, subOpacity, subBold, subLine) {
        tvPresentation?.updateSubtitle(cueText, subSize, subText, subBg, subOpacity, subBold, subLine)
    }

    LaunchedEffect(item.key, externalCues, subOffsetMs, cueText, subSize, subText, subBg, subOpacity, subBold) {
        tvCastServer.configureMedia(item.uri.toString(), item.name)
        tvCastServer.webVttBytes = if (externalCues.isNotEmpty()) {
            SubtitleParser.toWebVtt(externalCues, subOffsetMs).toByteArray(Charsets.UTF_8)
        } else {
            "WEBVTT\n\n".toByteArray(Charsets.UTF_8)
        }
        tvCastServer.cueText = cueText
        tvCastServer.subSizeSp = subSize
        tvCastServer.subTextArgb = subText
        tvCastServer.subBgArgb = subBg
        tvCastServer.subOpacity = subOpacity
        tvCastServer.subBold = subBold
    }

    // Load & AUTO-PLAY immediately whenever item changes, starting at the saved resume position.
    LaunchedEffect(item.key) {
        MusicPlaybackService.stopForOtherMedia(context)
        bufferedEmbeddedCues.clear()
        cueText = ""
        duration = 0L
        val saved = VideoProgressStore.get(context, item.key)
        val resumeAt = saved?.takeIf {
            !it.completed && it.posMs >= 1500L && it.durMs > 0L && it.posMs < it.durMs - 3000L
        }?.posMs ?: 0L
        position = resumeAt
        restored[0] = true
        player.setMediaItem(MediaItem.fromUri(item.uri), resumeAt)
        player.setPlaybackSpeed(speeds[speedIdx])
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setSelectUndeterminedTextLanguage(true)
            .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
            .build()
        player.prepare()
        player.playWhenReady = true
        player.play()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) {
                val d = player.duration
                duration = if (d == C.TIME_UNSET || d < 0) 0L else d
                val activeKey = currentKeyState.value
                if (state == Player.STATE_ENDED) {
                    VideoProgressStore.save(context, activeKey, duration.coerceAtLeast(1L), duration.coerceAtLeast(1L), immediate = true)
                }
            }
            override fun onCues(cueGroup: CueGroup) {
                if (externalCues.isNotEmpty()) return
                val text = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                val pos = player.currentPosition.coerceAtLeast(0L)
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
                if (subOffsetMs == 0) {
                    if (text != cueText) cueText = text
                } else {
                    evalCueAt(pos)
                }
            }
        }
        player.addListener(listener)
        runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR }
        onDispose {
            val d = player.duration
            val safeDur = if (d != C.TIME_UNSET && d > 0) d else duration
            if (safeDur > 0L) VideoProgressStore.save(context, currentKeyState.value, player.currentPosition.coerceAtLeast(0L), safeDur, immediate = true)
            runCatching { tvPresentation?.releasePlayerSurface() }
            runCatching { tvPresentation?.dismiss() }
            tvCastServer.stop()
            player.removeListener(listener)
            player.release()
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }

    LaunchedEffect(player, item.key) {
        var lastSave = 0L
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d != C.TIME_UNSET && d > 0) duration = d
            evalCueAt(position)
            tvCastServer.posMs = position
            tvCastServer.durMs = duration
            tvCastServer.isPlaying = playing
            val now = System.currentTimeMillis()
            if (sleepEndMs > 0L && now >= sleepEndMs) {
                sleepEndMs = 0L
                runCatching { player.pause() }
                Toast.makeText(context, R.string.sleep_timer, Toast.LENGTH_SHORT).show()
            }
            if (duration > 0L && now - lastSave > 1000L) {
                val savePos = position.coerceIn(0L, duration)
                if (!(savePos <= 1000L && lastSave > 0L)) {
                    VideoProgressStore.save(context, item.key, savePos, duration)
                }
                lastSave = now
            }
            delay(250)
        }
    }

    val saveNow: () -> Unit = {
        val d = player.duration
        val safeDur = if (d != C.TIME_UNSET && d > 0) d else duration
        if (safeDur > 0L) VideoProgressStore.save(context, item.key, player.currentPosition.coerceAtLeast(0L), safeDur, immediate = true)
    }

    BackHandler {
        saveNow()
        onBack()
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var seekTarget by remember { mutableStateOf<Long?>(null) }
    var controlsHeightDp by remember { mutableStateOf(132.dp) }
    val subBottom by animateDpAsState(if (controlsVisible) controlsHeightDp + 8.dp else 22.dp, label = "subBottom")
    val density = LocalDensity.current
    val edgePx = with(density) { 24.dp.toPx() }
    val slopPx = with(density) { 8.dp.toPx() }

    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(3500)
            controlsVisible = false
        }
    }
    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1300)
            hudText = null
        }
    }

    DisposableEffect(activity, controlsVisible) {
        val w = activity?.window
        if (w != null) {
            val c = WindowInsetsControllerCompat(w, w.decorView)
            if (!controlsVisible) {
                c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                runCatching { c.hide(WindowInsetsCompat.Type.systemBars()) }
            } else {
                runCatching { c.show(WindowInsetsCompat.Type.systemBars()) }
            }
        }
        onDispose {
            val w2 = activity?.window
            if (w2 != null) runCatching { WindowInsetsControllerCompat(w2, w2.decorView).show(WindowInsetsCompat.Type.systemBars()) }
        }
    }

    val exo = player
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                var lastDoubleAt = 0L
                var lastSide = 0
                var burst = 0
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { off ->
                        val w = size.width.toFloat()
                        val now = System.currentTimeMillis()
                        val side = when {
                            off.x < w / 3f -> -1
                            off.x > w * 2f / 3f -> 1
                            else -> 0
                        }
                        if (side == 0) {
                            if (player.isPlaying) player.pause()
                            else {
                                if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                                player.play()
                            }
                            burst = 0
                        } else {
                            if (side == lastSide && now - lastDoubleAt < 700L) burst++ else burst = 0
                            lastSide = side
                            lastDoubleAt = now
                            val amount = 10000L * (burst + 1)
                            val target = (player.currentPosition + side * amount).coerceIn(0L, duration.coerceAtLeast(0L))
                            player.seekTo(target)
                            position = target
                            hudText = (if (side < 0) "-" else "+") + formatTimeMs(amount)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                var startVol = 0
                var startBri = 1f
                var startPos = 0L
                var startX = 0f
                var totalX = 0f
                var totalY = 0f
                var mode = 0 // 0 unknown, 1 brightness, 2 volume, 3 seek
                var targetPos = 0L
                detectDragGestures(
                    onDragStart = { off ->
                        startX = off.x
                        totalX = 0f
                        totalY = 0f
                        mode = if (off.x < edgePx || off.x > size.width - edgePx || off.y < edgePx || off.y > size.height - edgePx) -1 else 0
                        startPos = player.currentPosition.coerceAtLeast(0L)
                        startVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                        startBri = brightness
                        targetPos = startPos
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        if (mode == -1) return@detectDragGestures
                        totalX += drag.x
                        totalY += drag.y
                        if (mode == 0 && (abs(totalX) > slopPx || abs(totalY) > slopPx)) {
                            mode = if (abs(totalX) > abs(totalY)) 3
                            else if (startX > size.width / 2f) 2 else 1
                        }
                        when (mode) {
                            3 -> {
                                val dur = duration.coerceAtLeast(0L)
                                if (dur > 0L) {
                                    val delta = (totalX / size.width.toFloat() * 90_000f).toLong()
                                    targetPos = (startPos + delta).coerceIn(0L, dur)
                                    seekTarget = targetPos
                                    val shownDelta = targetPos - startPos
                                    hudText = (if (shownDelta >= 0) "+" else "-") + formatTimeMs(abs(shownDelta)) + " / " + formatTimeMs(targetPos)
                                }
                            }
                            2 -> {
                                val am = audio
                                if (am != null) {
                                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val next = (startVol + (-totalY / size.height * max).roundToInt()).coerceIn(0, max)
                                    runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
                                    volumeFraction = next.toFloat() / max.toFloat()
                                    volumeBarVisible = true
                                    brightnessBarVisible = false
                                }
                            }
                            1 -> {
                                val next = (startBri + (-totalY / size.height)).coerceIn(0.01f, 1f)
                                brightness = next
                                val act = activity
                                if (act != null) runCatching {
                                    val lp = act.window.attributes
                                    lp.screenBrightness = next
                                    act.window.attributes = lp
                                }
                                brightnessBarVisible = true
                                volumeBarVisible = false
                            }
                        }
                    },
                    onDragEnd = {
                        if (mode == 3) {
                            val target = seekTarget
                            if (target != null) {
                                player.seekTo(target)
                                position = target
                            }
                        }
                        hudText = null
                        seekTarget = null
                        brightnessBarVisible = false
                        volumeBarVisible = false
                    },
                    onDragCancel = {
                        hudText = null
                        seekTarget = null
                        brightnessBarVisible = false
                        volumeBarVisible = false
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = if (tvPresentation != null) null else exo
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { pv ->
                pv.player = if (tvPresentation != null) null else exo
                pv.subtitleView?.visibility = android.view.View.GONE
            },
            modifier = Modifier.fillMaxSize()
        )
        if (tvPresentation != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xCC12121F),
                border = BorderStroke(1.dp, themeColor.copy(alpha = 0.65f)),
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Tv, contentDescription = null, tint = themeColor, modifier = Modifier.size(26.dp))
                    Text(
                        text = stringResource(R.string.smart_view_tv_playing),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Rounded Compose subtitle overlay.
        if (cueText.isNotBlank()) {
            val baseBg = subBg
            val baseAlpha = android.graphics.Color.alpha(baseBg)
            val finalAlpha = ((baseAlpha / 255f) * subOpacity * 255f).toInt().coerceIn(0, 255)
            val bgColor = android.graphics.Color.argb(
                finalAlpha,
                android.graphics.Color.red(baseBg),
                android.graphics.Color.green(baseBg),
                android.graphics.Color.blue(baseBg)
            )
            val lineHeightSp = (subSize * subLine).sp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = subBottom),
                contentAlignment = Alignment.Center
            ) {
                val subWeight = if (subBold) FontWeight.Bold else FontWeight.Normal
                Surface(shape = RoundedCornerShape(12.dp), color = Color(bgColor)) {
                    Text(
                        text = cueText,
                        color = Color(subText),
                        fontSize = subSize.sp,
                        lineHeight = lineHeightSp,
                        fontWeight = subWeight,
                        fontFamily = VazirFamily,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = VazirFamily,
                            fontWeight = subWeight,
                            fontSize = subSize.sp,
                            lineHeight = lineHeightSp
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Left vertical brightness bar (icon only, NO text or percentage).
        if (brightnessBarVisible) {
            VerticalGestureBar(
                icon = Icons.Rounded.LightMode,
                fraction = brightness.coerceIn(0f, 1f),
                barColor = themeColor,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp)
            )
        }

        // Right vertical volume bar (icon only, NO text or percentage).
        if (volumeBarVisible) {
            VerticalGestureBar(
                icon = Icons.Rounded.VolumeUp,
                fraction = volumeFraction.coerceIn(0f, 1f),
                barColor = themeColor,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp)
            )
        }

        // Center seek HUD only.
        hudText?.let { txt ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.72f),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(txt, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
            }
        }

        if (controlsVisible) {
            // Top bar (clean, rotation lock moved down to bottom 6-button bar).
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { saveNow(); onBack() }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
                }
                Text(
                    text = item.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { showSleepMenu = true }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = stringResource(R.string.sleep_timer),
                            tint = if (sleepEndMs > 0L) themeColor else Color.White
                        )
                    }
                    GlassDropdownMenu(expanded = showSleepMenu, onDismissRequest = { showSleepMenu = false }) {
                        listOf(15, 30, 45, 60).forEach { mins ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sleep_minutes, mins), color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color.White) },
                                onClick = {
                                    sleepEndMs = System.currentTimeMillis() + mins * 60_000L
                                    showSleepMenu = false
                                }
                            )
                        }
                        GlassDropdownDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sleep_off), color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White) },
                            onClick = {
                                sleepEndMs = 0L
                                showSleepMenu = false
                            }
                        )
                    }
                }
                IconButton(onClick = { showSubtitleDialog = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.subtitle_title), tint = Color.White)
                }
                IconButton(onClick = { showCastDialog = true }, modifier = Modifier.size(40.dp)) {
                    val casting = tvPresentation != null || tvWebUrl != null
                    Icon(
                        if (casting) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                        contentDescription = stringResource(R.string.smart_view_title),
                        tint = if (casting) themeColor else Color.White
                    )
                }
                IconButton(onClick = { saveNow(); onTransfer(item) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White)
                }
                IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_action), tint = Color.White)
                }
            }

            // Bottom bar: simple gray/theme timeline + minimal centered 6 buttons (Prev, -10, Play/Pause, +10, Next, Lock).
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onGloballyPositioned { coords -> controlsHeightDp = with(density) { coords.size.height.toDp() } }
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(formatTimeMs(position), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac ->
                                if (duration > 0) {
                                    val target = (frac * duration).toLong()
                                    player.seekTo(target)
                                    position = target
                                }
                            },
                            enabled = duration > 0,
                            colors = SliderDefaults.colors(
                                thumbColor = themeColor,
                                activeTrackColor = themeColor,
                                inactiveTrackColor = Color.Gray.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(26.dp)
                        )
                        Text(formatTimeMs(duration), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    val speedValue = speeds[speedIdx]
                    val speedLabel = if (speedValue % 1f == 0f) "${speedValue.toInt()}x" else "${speedValue}x"
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                speedIdx = (speedIdx + 1) % speeds.size
                                player.setPlaybackSpeed(speeds[speedIdx])
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(
                                    Icons.Rounded.Speed,
                                    contentDescription = stringResource(R.string.speed),
                                    tint = if (speedValue != 1f) themeColor else Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    speedLabel,
                                    color = if (speedValue != 1f) themeColor else Color.White,
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            enabled = hasPrev,
                            onClick = { saveNow(); onPrev() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.video_prev),
                                tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0L)) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(themeColor)
                                .border(1.2.dp, glassBorderColor(0.85f), CircleShape)
                                .clickable {
                                    if (player.isPlaying) player.pause()
                                    else {
                                        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                                        player.play()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (playing) R.string.watch_pause else R.string.watch_play),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        IconButton(
                            onClick = { player.seekTo((player.currentPosition + 10000).coerceAtMost(duration.coerceAtLeast(0L))) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = Color.White)
                        }
                        IconButton(
                            enabled = hasNext,
                            onClick = { saveNow(); onNext() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.video_next),
                                tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val act = activity ?: return@IconButton
                                locked = !locked
                                runCatching {
                                    act.requestedOrientation = if (locked) ActivityInfo.SCREEN_ORIENTATION_LOCKED
                                    else ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                                }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = stringResource(if (locked) R.string.orientation_unlock else R.string.orientation_lock),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.delete_action), color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(item.name, color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    saveNow()
                    onDelete(item)
                    onBack()
                }) { Text(stringResource(R.string.delete_action), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.watch_cancel), color = Color.White.copy(alpha = 0.8f))
                }
            }
        )
    }

    if (showSubtitleDialog) {
        LocalSubtitleDialog(
            subName = subName,
            sizeSp = subSize,
            bgArgb = subBg,
            opacity = subOpacity,
            textArgb = subText,
            bold = subBold,
            lineSpacing = subLine,
            onPickFile = { runCatching { subtitlePicker.launch(arrayOf("*/*")) } },
            onRemove = {
                val hadExternalCues = externalCues.isNotEmpty()
                val wasPlaying = player.playWhenReady
                val pos = player.currentPosition.coerceAtLeast(0L)
                subUri = null
                subMime = null
                subName = null
                externalCues = emptyList()
                cueText = ""
                if (hadExternalCues) {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setSelectUndeterminedTextLanguage(true)
                        .setPreferredTextLanguages("fa", "per", "fas", "en", "eng")
                        .build()
                } else {
                    reloadWithSubtitle(wasPlaying, pos)
                }
            },
            onSetSize = { v -> subSize = v; prefs.edit().putFloat("sub_size", v).apply() },
            onSetBg = { v -> subBg = v; prefs.edit().putInt("sub_bg", v).apply() },
            onSetOpacity = { v -> subOpacity = v; prefs.edit().putFloat("sub_opacity", v).apply() },
            onSetText = { v -> subText = v; prefs.edit().putInt("sub_text", v).apply() },
            onSetBold = { v -> subBold = v; prefs.edit().putBoolean("sub_bold", v).apply() },
            onSetLine = { v -> subLine = v; prefs.edit().putFloat("sub_line", v).apply() },
            onDismiss = { showSubtitleDialog = false }
        )
    }

    if (showCastDialog) {
        SmartViewCastDialog(
            hasPresentation = tvPresentation != null,
            hasSubs = subName != null || cueText.isNotBlank() || externalCues.isNotEmpty(),
            webUrl = tvWebUrl,
            onOpenPhoneCast = { openSmartViewSettings(context) },
            onStartWeb = { tvWebUrl = tvCastServer.start() },
            onStopWeb = {
                tvCastServer.stop()
                tvWebUrl = null
            },
            onDismiss = { showCastDialog = false }
        )
    }
}

@Composable
private fun VerticalGestureBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .border(1.dp, barColor.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(126.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.24f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(99.dp))
                    .background(barColor)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalSubtitleDialog(
    subName: String?,
    sizeSp: Float,
    bgArgb: Int,
    opacity: Float,
    textArgb: Int,
    bold: Boolean,
    lineSpacing: Float,
    onPickFile: () -> Unit,
    onRemove: () -> Unit,
    onSetSize: (Float) -> Unit,
    onSetBg: (Int) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onSetText: (Int) -> Unit,
    onSetBold: (Boolean) -> Unit,
    onSetLine: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val themeColor = MaterialTheme.colorScheme.primary
    val sliderColors = SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = themeColor,
        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
    )
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14141F),
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.subtitle_settings), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = subName ?: stringResource(R.string.subtitle_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onPickFile, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.subtitle_add), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (subName != null) {
                        TextButton(onClick = onRemove, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.subtitle_remove), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.subtitle_size) + "  " + sizeSp.toInt(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = sizeSp,
                    onValueChange = onSetSize,
                    valueRange = 10f..40f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Text(
                    text = stringResource(R.string.subtitle_line_spacing) + "  " + String.format("%.1f", lineSpacing),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = lineSpacing,
                    onValueChange = onSetLine,
                    valueRange = 0.9f..2.5f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Text(stringResource(R.string.subtitle_bg), style = MaterialTheme.typography.labelMedium, color = Color.White)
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    bgColors.forEach { argb ->
                        val selectedBg = bgArgb == argb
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
                    text = stringResource(R.string.subtitle_opacity) + "  " + (opacity * 100).toInt() + "٪",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = opacity,
                    onValueChange = onSetOpacity,
                    valueRange = 0f..1f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Text(stringResource(R.string.subtitle_text_color), style = MaterialTheme.typography.labelMedium, color = Color.White)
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    textColors.forEach { argb ->
                        val selectedColor = textArgb == argb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selectedColor) 2.5.dp else 1.2.dp,
                                    color = if (selectedColor) Color.White else themeColor.copy(alpha = 0.72f),
                                    shape = CircleShape
                                )
                                .clickable { onSetText(argb) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.subtitle_bold),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = bold, onCheckedChange = onSetBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = Color.White, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun SmartViewCastDialog(
    hasPresentation: Boolean,
    hasSubs: Boolean,
    webUrl: String?,
    onOpenPhoneCast: () -> Unit,
    onStartWeb: () -> Unit,
    onStopWeb: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val themeColor = MaterialTheme.colorScheme.primary
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14141F),
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Cast, contentDescription = null, tint = themeColor, modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.smart_view_title), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (hasPresentation) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, themeColor.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Tv, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.smart_view_display_connected),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                if (hasSubs) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF16A34A).copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = Color(0xFF86EFAC), modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.smart_view_subs_ready),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
                GradientButton(
                    text = stringResource(R.string.smart_view_open_settings),
                    icon = Icons.Rounded.Cast,
                    onClick = onOpenPhoneCast,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.smart_view_settings_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Text(
                    text = stringResource(R.string.smart_view_web_cast),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.smart_view_web_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                if (webUrl == null) {
                    GradientButton(
                        text = stringResource(R.string.smart_view_web_start),
                        icon = Icons.Rounded.Tv,
                        onClick = onStartWeb,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, themeColor.copy(alpha = 0.55f))
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = webUrl,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(webUrl))
                                Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.copy_selected), color = Color.White)
                        }
                        TextButton(
                            onClick = onStopWeb,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.smart_view_web_stop), color = Color(0xFFFCA5A5))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.watch_ok), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun formatSize(bytes: Long): String =
    if (bytes <= 0) "" else if (bytes >= 1048576) String.format("%.1f MB", bytes / 1048576.0) else String.format("%.0f KB", bytes / 1024.0)

private fun queryDisplayName(context: Context, uri: Uri): String? {
    var name: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0)
        }
    }
    return name ?: uri.lastPathSegment
}

@Composable
private fun VideoThumb(uri: Uri) {
    val context = LocalContext.current
    var bmp by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        bmp = withContext(Dispatchers.IO) {
            runCatching {
                if (uri.scheme == "content") {
                    context.contentResolver.loadThumbnail(uri, android.util.Size(160, 100), null)
                } else if (uri.scheme == "file") {
                    @Suppress("DEPRECATION")
                    ThumbnailUtils.createVideoThumbnail(uri.path ?: "", android.provider.MediaStore.Video.Thumbnails.MINI_KIND)
                } else null
            }.getOrNull()
        }
    }
    val b = bmp
    if (b != null) {
        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    } else {
        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
        }
    }
}
