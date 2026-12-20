package com.famo2004.hampardeh.ui.video

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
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
import com.famo2004.hampardeh.ui.components.KeepScreenOnWhile
import com.famo2004.hampardeh.ui.components.rememberTvMirror
import com.famo2004.hampardeh.data.DeviceMedia
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.data.MediaFolders
import com.famo2004.hampardeh.data.VideoProgressStore
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.theme.LiquidBackdrop
import com.famo2004.hampardeh.ui.theme.themeBackgroundBrush
import com.famo2004.hampardeh.ui.theme.themeGradient
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.util.formatTimeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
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
    val bucket: String = "کتابخانه"
)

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
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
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
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            deviceVideos = withContext(Dispatchers.IO) { DeviceMediaStore.listVideos(context) }
            loading = false
        }
    }
    var playingItem by remember { mutableStateOf<PlayItem?>(null) }
    var renameTarget by remember { mutableStateOf<LibraryFilm?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableIntStateOf(0) } // 0 newest, 1 name, 2 duration
    var folders by remember { mutableStateOf(MediaFolders.folders(context, MediaKind.VIDEO.key)) }
    var folderPath by remember { mutableStateOf<List<String>>(emptyList()) }
    var userFolder by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoveFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showNewFolder by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var progressTick by remember { mutableIntStateOf(0) }

    fun reloadFolders() {
        folders = MediaFolders.folders(context, MediaKind.VIDEO.key)
        if (userFolder != null && userFolder !in folders) userFolder = null
    }

    val libraryEntries = library.map { film ->
        val uri = Uri.fromFile(File(film.path))
        VideoEntry(uri.toString(), uri, film.name, film.size, 0L, film.addedAt, film, "کتابخانه")
    }
    val deviceEntries = deviceVideos.map { media ->
        VideoEntry(media.uri.toString(), media.uri, media.name, media.size, media.durationMs, media.dateAdded, null, media.bucket.ifBlank { "Media" })
    }
    val allEntries = libraryEntries + deviceEntries
    val segmentsOf: (VideoEntry) -> List<String> = { e ->
        e.bucket.split("/").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Media") }
    }
    val preparingFolder = folderPath.isNotEmpty()
    val folderEntries = if (preparingFolder) allEntries.filter { e ->
        val seg = segmentsOf(e)
        seg.size >= folderPath.size && seg.take(folderPath.size) == folderPath
    } else emptyList()
    val subFolders = if (preparingFolder) folderEntries.filter { segmentsOf(it).size > folderPath.size }
        .map { segmentsOf(it)[folderPath.size] }.distinct().sortedBy { it.lowercase() } else emptyList()
    val directEntries = if (preparingFolder) folderEntries.filter { segmentsOf(it).size == folderPath.size } else emptyList()
    val rootFolders = allEntries.groupBy { segmentsOf(it).first() }.toList().sortedBy { it.first.lowercase() }
    val userEntries = userFolder?.let { f ->
        val set = MediaFolders.itemsIn(context, MediaKind.VIDEO.key, f)
        allEntries.filter { it.key in set }
    } ?: emptyList()
    val visibleEntries = when {
        query.isNotBlank() -> allEntries.filter { it.name.contains(query, true) }
        userFolder != null -> userEntries
        else -> directEntries
    }
    val shownEntries = when (sortMode) {
        1 -> visibleEntries.sortedBy { it.name.lowercase() }
        2 -> visibleEntries.sortedByDescending { it.durationMs }
        else -> visibleEntries.sortedByDescending { it.dateAdded }
    }
    val sortLabelRes = when (sortMode) {
        1 -> R.string.sort_name
        2 -> R.string.sort_duration
        else -> R.string.sort_date
    }

    fun toggleSelect(key: String) {
        selected = if (key in selected) selected - key else selected + key
    }

    fun assignSelectedToFolder(folder: String) {
        MediaFolders.assign(context, MediaKind.VIDEO.key, selected, folder)
        reloadFolders()
        selected = emptySet()
        Toast.makeText(context, R.string.saved_to_folder, Toast.LENGTH_SHORT).show()
    }

    fun removeSelectedFromFolder() {
        val folder = userFolder ?: return
        val inFolder = MediaFolders.itemsIn(context, MediaKind.VIDEO.key, folder)
        val remaining = inFolder - selected
        MediaFolders.remove(context, MediaKind.VIDEO.key, inFolder)
        if (remaining.isNotEmpty()) MediaFolders.assign(context, MediaKind.VIDEO.key, remaining, folder)
        reloadFolders()
        selected = emptySet()
    }

    fun deleteSelected() {
        val keys = selected
        val films = allEntries.filter { it.key in keys }.mapNotNull { it.film }
        films.forEach { FilmLibrary.delete(context, it.id) }
        library = FilmLibrary.list(context, "video")
        MediaFolders.remove(context, MediaKind.VIDEO.key, keys)
        keys.forEach { k -> VideoProgressStore.reset(context, k) }
        reloadFolders()
        selected = emptySet()
        deleteConfirm = false
        progressTick++
    }

    if (playingItem != null) {
        val item = playingItem!!
        LocalVideoPlayer(
            item = item,
            onBack = {
                playingItem = null
                progressTick++
            },
            onTransfer = { transferTarget = TransferTarget(it.uri.toString(), it.name, MediaKind.VIDEO) },
            onPlayingChanged = onPlayingChanged
        )
        if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
        return
    }

    LiquidBackdrop {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(themeGradient()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.video_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(40) }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp), colors = wmtFieldColors(), modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { sortMode = (sortMode + 1) % 3 }) {
                    Icon(Icons.Rounded.Sort, contentDescription = stringResource(R.string.video_sort_default), tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(
                text = stringResource(R.string.video_sort_label) + ": " + stringResource(sortLabelRes),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall
            )
            val inAnyFolder = preparingFolder || userFolder != null
            if (inAnyFolder || query.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (inAnyFolder && query.isBlank()) {
                        FolderChip(
                            text = "‹",
                            selected = true,
                            onClick = {
                                if (userFolder != null) userFolder = null
                                else if (folderPath.isNotEmpty()) folderPath = folderPath.dropLast(1)
                                selected = emptySet()
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = when {
                            query.isNotBlank() -> stringResource(R.string.search)
                            userFolder != null -> userFolder!!
                            else -> folderPath.joinToString(" / ")
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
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
                        if (userFolder != null) {
                            IconButton(onClick = { removeSelectedFromFolder() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.folder_remove), tint = Color.White)
                            }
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
                                if (e.film != null) {
                                    IconButton(onClick = { renameTarget = e.film; renameDraft = e.film.name }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = Color.White)
                                    }
                                }
                            }
                        }
                        if (selected.any { k -> libraryEntries.any { it.key == k } }) {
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
            if (!granted) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.device_media_permission),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { runCatching { permLauncher.launch(permission) } }) {
                            Text(stringResource(R.string.device_media_grant))
                        }
                    }
                }
            }
            val showingRoot = !preparingFolder && userFolder == null && query.isBlank()
            if (showingRoot) {
                // Root: real Android folder hierarchy as 2-column folder boxes (plus user folders).
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val cell = (maxWidth - 10.dp) / 2
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rootFolders.forEach { (name, list) ->
                                FolderBox(
                                    title = name,
                                    count = list.size,
                                    thumbnails = list.sortedByDescending { it.dateAdded }.take(4).map { it.uri },
                                    selected = false,
                                    modifier = Modifier.width(cell),
                                    onClick = { folderPath = listOf(name); selected = emptySet(); query = "" }
                                )
                            }
                            folders.forEach { f ->
                                val count = MediaFolders.itemsIn(context, MediaKind.VIDEO.key, f).count { k -> allEntries.any { it.key == k } }
                                val thumbs = allEntries.filter { it.key in MediaFolders.itemsIn(context, MediaKind.VIDEO.key, f) }.take(4).map { it.uri }
                                FolderBox(
                                    title = f,
                                    count = count,
                                    thumbnails = thumbs,
                                    selected = false,
                                    modifier = Modifier.width(cell),
                                    onClick = { userFolder = f; folderPath = emptyList(); selected = emptySet(); query = "" }
                                )
                            }
                            FolderBox(
                                title = "+ " + stringResource(R.string.folder_new),
                                count = 0,
                                thumbnails = emptyList(),
                                selected = false,
                                modifier = Modifier.width(cell),
                                onClick = { newFolderName = ""; showNewFolder = true }
                            )
                        }
                        if (loading) {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        } else if (rootFolders.isEmpty() && folders.isEmpty()) {
                            Text(
                                text = stringResource(R.string.device_media_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (loading) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                    // Sub-folder boxes first (2 columns) when browsing the real hierarchy.
                    if (preparingFolder && query.isBlank() && subFolders.isNotEmpty()) {
                        item {
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val cell = (maxWidth - 10.dp) / 2
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    subFolders.forEach { sub ->
                                        val subList = folderEntries.filter { segmentsOf(it).getOrNull(folderPath.size) == sub && segmentsOf(it).size > folderPath.size }
                                        FolderBox(
                                            title = sub,
                                            count = subList.size,
                                            thumbnails = subList.sortedByDescending { it.dateAdded }.take(4).map { it.uri },
                                            selected = false,
                                            modifier = Modifier.width(cell),
                                            onClick = { folderPath = folderPath + sub; selected = emptySet() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (!loading && shownEntries.isEmpty() && !(preparingFolder && query.isBlank() && subFolders.isNotEmpty())) {
                        item {
                            Text(
                                text = stringResource(R.string.device_media_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    items(shownEntries, key = { it.key }) { entry ->
                        val isSelected = entry.key in selected
                        VideoRow(
                            entry = entry,
                            selected = isSelected,
                            progressTick = progressTick,
                            showFolder = query.isNotBlank(),
                            onClick = { if (selected.isEmpty()) playingItem = PlayItem(entry.key, entry.uri, entry.name) else toggleSelect(entry.key) },
                            onLongClick = { toggleSelect(entry.key) },
                            onTransfer = { transferTarget = TransferTarget(entry.uri.toString(), entry.name, MediaKind.VIDEO) }
                        )
                    }
                    item { Spacer(Modifier.size(8.dp)) }
                }
            }
        }
    }
    if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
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
                        MediaFolders.createFolder(context, MediaKind.VIDEO.key, clean)
                        reloadFolders()
                        userFolder = clean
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
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.rename_title), color = Color.White) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(120) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.rename_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameDraft.trim()
                    if (clean.isNotEmpty()) FilmLibrary.rename(context, target.id, clean)
                    renameTarget = null
                    library = FilmLibrary.list(context, "video")
                    selected = emptySet()
                }) { Text(stringResource(R.string.watch_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel)) }
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoRow(
    entry: VideoEntry,
    selected: Boolean,
    progressTick: Int,
    showFolder: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTransfer: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val progress = remember(entry.key, progressTick) { VideoProgressStore.get(context, entry.key) }
    val cleanName = remember(entry.name) {
        val raw = entry.name.substringBeforeLast('.').ifBlank { entry.name }
        raw.replace('_', ' ').trim().ifBlank { entry.name }
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                else Color.White.copy(alpha = 0.07f)
            )
            .border(
                if (selected) 1.4.dp else 0.8.dp,
                if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.18f),
                RoundedCornerShape(16.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            })
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(96.dp, 54.dp).clip(RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            VideoThumb(entry.uri)
            if (entry.durationMs > 0L) {
                Box(Modifier.align(Alignment.BottomEnd).padding(3.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                    Text(formatTimeMs(entry.durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                }
            }
            if (progress != null && progress.durMs > 0L) {
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(progress.fraction).height(4.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                if (progress.completed) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(cleanName, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val details = buildString {
                if (showFolder) {
                    append(entry.bucket)
                }
                val sz = formatSize(entry.size)
                if (sz.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(sz)
                }
            }
            Text(
                text = details.ifBlank { entry.bucket },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTransfer()
            },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun FolderBox(
    title: String,
    count: Int,
    thumbnails: List<Uri>,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier = modifier) {
        // Folder tab shape
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .width(54.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        )
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (selected) 0.55f else 0.32f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF7C8CF5).copy(alpha = 0.55f), Color(0xFFD76BA8).copy(alpha = 0.45f), Color(0xFF4FC7D4).copy(alpha = 0.45f)))),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnails.isEmpty()) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(40.dp))
                } else if (thumbnails.size == 1) {
                    VideoThumb(thumbnails[0])
                } else {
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
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("$count", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(title, color = Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoTile(
    entry: VideoEntry,
    selected: Boolean,
    progressTick: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTransfer: () -> Unit
) {
    val context = LocalContext.current
    val progress = remember(entry.key, progressTick) { VideoProgressStore.get(context, entry.key) }
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(if (selected) 1.4.dp else 0.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(6.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(94.dp).clip(RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
            VideoThumb(entry.uri)
            if (progress != null && progress.durMs > 0L) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(Color.Black.copy(alpha = 0.55f))) {
                    Box(Modifier.fillMaxWidth(progress.fraction).height(4.dp).background(MaterialTheme.colorScheme.primary))
                }
                if (progress.completed) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                    }
                }
            }
            IconButton(
                onClick = onTransfer,
                modifier = Modifier.align(Alignment.TopEnd).size(30.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(entry.name, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (entry.durationMs > 0L) {
            Text(formatTimeMs(entry.durationMs), color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun LocalVideoPlayer(
    item: PlayItem,
    onBack: () -> Unit,
    onTransfer: (PlayItem) -> Unit,
    onPlayingChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val view = LocalView.current
    val activity = remember(view) { view.context.activityOrNull() }
    var locked by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableStateOf(0) }
    val speeds = listOf(1f, 1.5f, 2f, 3f, 0.5f)
    val initialBrightness = remember {
        activity?.window?.attributes?.screenBrightness?.takeIf { it in 0.01f..1f } ?: 1f
    }
    var brightness by remember { mutableFloatStateOf(initialBrightness) }
    val mirror = rememberTvMirror()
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
    var dragZone by remember { mutableIntStateOf(0) }
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val player = remember { ExoPlayer.Builder(context.applicationContext).build() }
    var playing by remember { mutableStateOf(false) }
    KeepScreenOnWhile(playing || mirror.mirroring)
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var cueText by remember { mutableStateOf("") }
    val restored = remember { booleanArrayOf(false) }

    // Subtitle state (shared with the room player through the same prefs keys).
    var subUri by remember { mutableStateOf<Uri?>(null) }
    var subMime by remember { mutableStateOf<String?>(null) }
    var subName by remember { mutableStateOf<String?>(null) }
    var subSize by remember { mutableFloatStateOf(prefs.getFloat("sub_size", 18f).coerceIn(10f, 40f)) }
    var subBg by remember { mutableIntStateOf(prefs.getInt("sub_bg", 0xCC000000.toInt())) }
    var subOpacity by remember { mutableFloatStateOf(prefs.getFloat("sub_opacity", 0.8f).coerceIn(0f, 1f)) }
    var subText by remember { mutableIntStateOf(prefs.getInt("sub_text", 0xFFFFFFFF.toInt())) }
    var subBold by remember { mutableStateOf(prefs.getBoolean("sub_bold", false)) }
    var subLine by remember { mutableFloatStateOf(prefs.getFloat("sub_line", 1.35f).coerceIn(0.9f, 2.5f)) }
    var showSubtitleDialog by remember { mutableStateOf(false) }

    fun buildItem(): MediaItem {
        val u = subUri
        val m = subMime
        if (u != null && m != null) {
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
        player.prepare()
        if (pos > 0L) player.seekTo(pos)
        if (wasPlaying) player.play()
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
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
                val wasPlaying = player.playWhenReady
                val pos = player.currentPosition.coerceAtLeast(0L)
                subUri = uri
                subMime = mime
                subName = name
                reloadWithSubtitle(wasPlaying, pos)
            }
        }
    }

    DisposableEffect(Unit) {
        onPlayingChanged(true)
        onDispose { onPlayingChanged(false) }
    }

    DisposableEffect(player) {
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) {
                val d = player.duration
                duration = if (d == C.TIME_UNSET || d < 0) 0L else d
                if (state == Player.STATE_READY && !restored[0]) {
                    restored[0] = true
                    val saved = VideoProgressStore.get(context, item.key)
                    val total = duration
                    if (saved != null && !saved.completed && total > 0L && saved.posMs in 1500L until total) {
                        player.seekTo(saved.posMs)
                    }
                }
                if (state == Player.STATE_ENDED) {
                    VideoProgressStore.save(context, item.key, duration.coerceAtLeast(1L), duration.coerceAtLeast(1L))
                }
            }
            override fun onCues(cueGroup: CueGroup) {
                val text = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                if (text != cueText) cueText = text
            }
        }
        player.addListener(listener)
        runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR }
        onDispose {
            val d = player.duration
            val safeDur = if (d != C.TIME_UNSET && d > 0) d else duration
            if (safeDur > 0L) VideoProgressStore.save(context, item.key, player.currentPosition.coerceAtLeast(0L), safeDur)
            player.removeListener(listener)
            player.release()
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }
    LaunchedEffect(player) {
        var lastSave = 0L
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d != C.TIME_UNSET && d > 0) duration = d
            val now = System.currentTimeMillis()
            if (duration > 0L && now - lastSave > 1000L) {
                VideoProgressStore.save(context, item.key, position, duration)
                lastSave = now
            }
            delay(400)
        }
    }
    val saveNow: () -> Unit = {
        val d = player.duration
        val safeDur = if (d != C.TIME_UNSET && d > 0) d else duration
        if (safeDur > 0L) VideoProgressStore.save(context, item.key, player.currentPosition.coerceAtLeast(0L), safeDur)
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
    // Auto-hide chrome after ~3.5 seconds (subtitles then drop back to base position).
    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible) {
            delay(3500)
            controlsVisible = false
        }
    }
    // Immersive system bars while chrome is hidden.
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
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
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
    }.pointerInput(Unit) {
        var startVol = 0
        var startBri = 1f
        var startPos = 0L
        var startX = 0f
        var startY = 0f
        var totalX = 0f
        var totalY = 0f
        var mode = 0 // 0 unknown, 1 brightness, 2 volume, 3 seek
        var targetPos = 0L
        detectDragGestures(
            onDragStart = { off ->
                startX = off.x
                startY = off.y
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
                if (mode == 0 && (kotlin.math.abs(totalX) > slopPx || kotlin.math.abs(totalY) > slopPx)) {
                    mode = if (kotlin.math.abs(totalX) > kotlin.math.abs(totalY)) 3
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
                            hudText = (if (shownDelta >= 0) "+" else "-") + formatTimeMs(kotlin.math.abs(shownDelta)) + " / " + formatTimeMs(targetPos)
                        }
                    }
                    2 -> {
                        val am = audio
                        if (am != null) {
                            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val next = (startVol + (-totalY / size.height * max).roundToInt()).coerceIn(0, max)
                            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
                            hudText = "صدا " + (next * 100 / max) + "%"
                        }
                    }
                    1 -> {
                        val next = (startBri + (-totalY / size.height)).coerceIn(0.01f, 1f)
                        brightness = next
                        val act = activity
                        if (act != null) runCatching { val lp = act.window.attributes; lp.screenBrightness = next; act.window.attributes = lp }
                        hudText = "نور " + (next * 100).roundToInt() + "%"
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
            },
            onDragCancel = { hudText = null; seekTarget = null }
        )
    }) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = exo
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { pv ->
                pv.player = exo
                val sv = pv.subtitleView
                if (sv != null) sv.visibility = android.view.View.GONE
            },
            modifier = Modifier.fillMaxSize()
        )
        // Rounded Compose subtitle overlay; slides down from above the timeline when controls hide.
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
                Surface(shape = RoundedCornerShape(12.dp), color = Color(bgColor)) {
                    Text(
                        text = cueText,
                        color = Color(subText),
                        fontSize = subSize.sp,
                        lineHeight = lineHeightSp,
                        fontWeight = if (subBold) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = subSize.sp, lineHeight = lineHeightSp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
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
            Row(
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { saveNow(); onBack() }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
                }
                Text(item.name, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = mirror.open, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Cast, contentDescription = stringResource(if (mirror.mirroring) R.string.tv_mirroring else R.string.tv_mirror), tint = if (mirror.mirroring) MaterialTheme.colorScheme.primary else Color.White)
                }
                IconButton(onClick = { showSubtitleDialog = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.subtitle_title), tint = if (subUri != null) MaterialTheme.colorScheme.primary else Color.White)
                }
                IconButton(onClick = { saveNow(); onTransfer(item) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White)
                }
                IconButton(onClick = {
                    val act = activity ?: return@IconButton
                    locked = !locked
                    runCatching { act.requestedOrientation = if (locked) ActivityInfo.SCREEN_ORIENTATION_LOCKED else ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR }
                }, modifier = Modifier.size(40.dp)) {
                    Icon(if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = stringResource(if (locked) R.string.orientation_unlock else R.string.orientation_lock), tint = Color.White)
                }
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .onGloballyPositioned { coords -> controlsHeightDp = with(density) { coords.size.height.toDp() } }
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                        )
                        Text(formatTimeMs(duration), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    IconButton(onClick = { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0L)) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = Color.White)
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(themeGradient())
                            .clickable {
                                if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.watch_pause else R.string.watch_play),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(onClick = { player.seekTo((player.currentPosition + 10000).coerceAtMost(duration.coerceAtLeast(0L))) }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = Color.White)
                    }
                    TextButton(onClick = {
                        speedIdx = (speedIdx + 1) % speeds.size
                        player.setPlaybackSpeed(speeds[speedIdx])
                    }) { Text(String.format("%.1fx", speeds[speedIdx]), color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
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
                val wasPlaying = player.playWhenReady
                val pos = player.currentPosition.coerceAtLeast(0L)
                subUri = null
                subMime = null
                subName = null
                cueText = ""
                reloadWithSubtitle(wasPlaying, pos)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.subtitle_settings), color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = subName ?: stringResource(R.string.subtitle_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onPickFile, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.subtitle_add), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (subName != null) {
                        TextButton(onClick = onRemove, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.subtitle_remove), color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.subtitle_size) + "  " + sizeSp.toInt(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(value = sizeSp, onValueChange = onSetSize, valueRange = 10f..40f, modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.subtitle_line_spacing) + "  " + String.format("%.1f", lineSpacing),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(value = lineSpacing, onValueChange = onSetLine, valueRange = 0.9f..2.5f, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.subtitle_bg), style = MaterialTheme.typography.labelMedium, color = Color.White)
                val bgOptions = listOf(
                    0x00000000 to R.string.subtitle_bg_none,
                    0xCC000000.toInt() to R.string.subtitle_bg_black,
                    0xCC4C1D95.toInt() to R.string.subtitle_bg_purple,
                    0xCCB45309.toInt() to R.string.subtitle_bg_yellow,
                    0xCC1D4ED8.toInt() to R.string.subtitle_bg_blue,
                    0xCCB91C1C.toInt() to R.string.subtitle_color_red,
                    0xCC15803D.toInt() to R.string.subtitle_color_green
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    bgOptions.forEach { (argb, labelRes) ->
                        val selectedBg = bgArgb == argb
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedBg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            contentColor = if (selectedBg) MaterialTheme.colorScheme.onPrimary else Color.White,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onSetBg(argb) }
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.subtitle_opacity) + "  " + (opacity * 100).toInt() + "٪",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(value = opacity, onValueChange = onSetOpacity, valueRange = 0f..1f, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.subtitle_text_color), style = MaterialTheme.typography.labelMedium, color = Color.White)
                val textOptions = listOf(
                    0xFFFFFFFF.toInt() to R.string.subtitle_color_white,
                    0xFFFFFF00.toInt() to R.string.subtitle_color_yellow,
                    0xFF22D3EE.toInt() to R.string.subtitle_color_cyan,
                    0xFF4ADE80.toInt() to R.string.subtitle_color_green,
                    0xFFFB923C.toInt() to R.string.subtitle_color_orange,
                    0xFFF472B6.toInt() to R.string.subtitle_color_pink,
                    0xFFEF4444.toInt() to R.string.subtitle_color_red,
                    0xFF60A5FA.toInt() to R.string.subtitle_color_blue,
                    0xFFA855F7.toInt() to R.string.subtitle_color_purple
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    textOptions.forEach { (argb, labelRes) ->
                        val selectedColor = textArgb == argb
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            contentColor = if (selectedColor) MaterialTheme.colorScheme.onPrimary else Color.White,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onSetText(argb) }
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(argb)))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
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
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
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
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
