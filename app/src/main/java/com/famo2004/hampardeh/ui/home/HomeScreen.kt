package com.famo2004.hampardeh.ui.home

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.RecentRoom
import com.famo2004.hampardeh.data.RoomHistory
import com.famo2004.hampardeh.net.LanDiscovery
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.net.queryLocalVideo
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.ui.components.GlassAlertDialog
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.components.SoftCard
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.theme.LiquidBackdrop
import com.famo2004.hampardeh.ui.theme.themeBackgroundBrush
import com.famo2004.hampardeh.ui.theme.themeGradient
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchMode
import com.famo2004.hampardeh.update.UpdateChecker
import com.famo2004.hampardeh.update.UpdateInfo
import com.famo2004.hampardeh.util.AppLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    lang: String,
    onSetLang: (String) -> Unit,
    onToggleLang: () -> Unit,
    onOpenWatch: (WatchConfig) -> Unit,
    onOpenSupport: () -> Unit,
    themeId: Int = 0,
    onSetTheme: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    var name by remember { mutableStateOf(prefs.getString("display_name", "") ?: "") }
    var nameError by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(name.isBlank()) }
    var mode by remember { mutableStateOf(0) } // 0 = online, 1 = Wi-Fi
    var bothLocal by remember { mutableStateOf(false) }
    var showJoinOnline by remember { mutableStateOf(false) }
    var joinBothLocal by remember { mutableStateOf(false) }
    var showJoinLan by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    var showJoinMusic by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(RoomHistory.load(context)) }
    var renameRoom by remember { mutableStateOf<RecentRoom?>(null) }
    var renameRoomDraft by remember { mutableStateOf("") }
    val currentVersion = remember(context) { UpdateChecker.currentVersion(context) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val updateAvailable = updateInfo != null && UpdateChecker.isNewer(updateInfo!!.androidVersion, currentVersion)
    LaunchedEffect(Unit) {
        val info = withContext(Dispatchers.IO) { runCatching { UpdateChecker.fetch() }.getOrNull() }
        if (info != null) {
            if (UpdateChecker.isNewer(info.androidVersion, currentVersion)) {
                updateInfo = info
                runCatching { UpdateChecker.notifyIfNeeded(context, info) }
            }
        }
    }
    val checkUpdates: () -> Unit = {
        if (!checkingUpdate) {
            checkingUpdate = true
            updateMessage = null
            scope.launch {
                val info = withContext(Dispatchers.IO) { runCatching { UpdateChecker.fetch() }.getOrNull() }
                checkingUpdate = false
                if (info == null) {
                    updateMessage = context.getString(R.string.update_check_failed)
                } else if (UpdateChecker.isNewer(info.androidVersion, currentVersion)) {
                    updateInfo = info
                    updateMessage = context.getString(R.string.update_available_text, info.androidVersion)
                } else {
                    updateMessage = context.getString(R.string.update_up_to_date)
                }
            }
        }
    }
    val hasName: () -> Boolean = {
        if (name.trim().isEmpty()) {
            nameError = true
            editingName = true
            false
        } else true
    }
    val openWatch: (WatchConfig) -> Unit = { cfg ->
        val clean = cfg.copy(displayName = name.trim())
        RoomHistory.remember(context, clean)
        recent = RoomHistory.load(context)
        onOpenWatch(clean)
    }

    LiquidBackdrop {
        Scaffold(containerColor = Color.Transparent) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: themed glass logo badge + cursive WMT wordmark + settings icon
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.famo2004.hampardeh.ui.theme.glassFillColor(0.24f))
                            .border(BorderStroke(1.3.dp, com.famo2004.hampardeh.ui.theme.glassBorderColor(0.95f)), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.wmt_logo),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = com.famo2004.hampardeh.ui.theme.WmtWordmarkFont,
                        fontSize = androidx.compose.ui.unit.TextUnit(28f, androidx.compose.ui.unit.TextUnitType.Sp),
                        lineHeight = androidx.compose.ui.unit.TextUnit(34f, androidx.compose.ui.unit.TextUnitType.Sp),
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        com.famo2004.hampardeh.ui.components.GlassIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.open_settings),
                            onClick = { showSettings = true },
                            size = 44.dp,
                            corner = 14.dp,
                            modifier = Modifier.testTag(TestTags.HOME_SETTINGS)
                        )
                        if (updateAvailable) {
                            Box(Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp).size(10.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.error))
                        }
                    }
                }

                // Compact name (editable chip; input only when empty or editing)
                if (editingName) {
                    Column {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                val next = it.take(24)
                                name = next
                                nameError = false
                                prefs.edit().putString("display_name", next).apply()
                            },
                            label = { Text(stringResource(R.string.home_name_label)) },
                            placeholder = { Text(stringResource(R.string.guest_name)) },
                            singleLine = true,
                            isError = nameError,
                            shape = RoundedCornerShape(14.dp),
                            colors = wmtFieldColors(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth().testTag(TestTags.NAME_FIELD)
                        )
                        if (nameError) {
                            Text(
                                text = stringResource(R.string.home_name_required),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag(TestTags.NAME_ERROR)
                            )
                        }
                        if (name.isNotBlank()) {
                            TextButton(onClick = { editingName = false }, modifier = Modifier.align(Alignment.End)) {
                                Text(stringResource(R.string.watch_ok))
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = com.famo2004.hampardeh.ui.theme.glassFillColor(0.14f),
                        border = BorderStroke(1.1.dp, com.famo2004.hampardeh.ui.theme.glassBorderColor(0.85f)),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { editingName = true }
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(name, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.home_name_label), tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Single mode selector + one primary / one secondary CTA (above the fold)
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Movie, Color.White, size = 36.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.video_room_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ModeTab(
                            text = stringResource(R.string.home_mode_online),
                            icon = Icons.Rounded.Videocam,
                            selected = mode == 0,
                            onClick = { mode = 0 },
                            modifier = Modifier.weight(1f).testTag(TestTags.HOME_MODE_ONLINE)
                        )
                        ModeTab(
                            text = stringResource(R.string.home_mode_wifi),
                            icon = Icons.Rounded.Wifi,
                            selected = mode == 1,
                            onClick = { mode = 1 },
                            modifier = Modifier.weight(1f).testTag(TestTags.HOME_MODE_WIFI)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (mode == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(com.famo2004.hampardeh.ui.theme.glassFillColor(0.26f))
                                .border(BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(14.dp))
                                .clickable { bothLocal = !bothLocal }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(18.dp).clip(RoundedCornerShape(5.dp))
                                    .background(if (bothLocal) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f))
                                    .border(BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(5.dp))
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bothLocal) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.home_both_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    GradientButton(
                        text = stringResource(if (mode == 0) R.string.home_create_room else R.string.home_host_offline),
                        onClick = {
                            if (hasName()) {
                                if (mode == 0) {
                                    var code = RoomCodes.generate()
                                    var guard = 0
                                    while (RoomHistory.isClosed(context, code) && guard < 50) { code = RoomCodes.generate(); guard++ }
                                    openWatch(WatchConfig(mode = WatchMode.ONLINE_HOST, roomCode = code, displayName = name.trim(), bothLocal = bothLocal))
                                } else {
                                    openWatch(WatchConfig(mode = WatchMode.LAN_HOST, displayName = name.trim()))
                                }
                            }
                        },
                        icon = if (mode == 0) Icons.Rounded.Add else Icons.Rounded.Movie,
                        height = 50.dp,
                        modifier = Modifier.fillMaxWidth().testTag(TestTags.HOME_CREATE_ROOM)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (hasName()) {
                                if (mode == 0) {
                                    joinBothLocal = bothLocal
                                    showJoinOnline = true
                                } else {
                                    showJoinLan = true
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag(TestTags.HOME_JOIN_ROOM)
                    ) {
                        Text(
                            text = stringResource(if (mode == 0) R.string.home_join_room else R.string.home_join_host),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                // Music room section (curved glassmorphism card with theme-colored border).
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.MusicNote, Color.White, size = 36.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.music_room_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GradientButton(
                        text = stringResource(R.string.home_create_room),
                        onClick = {
                            if (hasName()) {
                                prefs.edit().putString("display_name", name.trim()).apply()
                                var code = RoomCodes.generate()
                                var guard = 0
                                while (RoomHistory.isClosed(context, code) && guard < 50) { code = RoomCodes.generate(); guard++ }
                                openWatch(WatchConfig(mode = WatchMode.ONLINE_HOST, roomCode = code, displayName = name.trim(), mediaKind = MediaKind.MUSIC))
                            }
                        },
                        icon = Icons.Rounded.MusicNote,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (hasName()) {
                                prefs.edit().putString("display_name", name.trim()).apply()
                                showJoinMusic = true
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_join_room),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                if (recent.isNotEmpty()) {
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.History, MaterialTheme.colorScheme.secondary, size = 30.dp, corner = 10.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.recent_rooms_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        val recentVideo = recent.filter { it.mediaKind != "MUSIC" }
                        val recentMusic = recent.filter { it.mediaKind == "MUSIC" }
                        val rejoinRoom: (RecentRoom) -> Unit = { r ->
                            if ((r.mode == WatchMode.ONLINE_HOST.name || r.mode == WatchMode.ONLINE_GUEST.name) && RoomHistory.isClosed(context, r.code)) {
                                Toast.makeText(context, R.string.room_code_closed, Toast.LENGTH_LONG).show()
                            } else if (hasName()) openWatch(r.toConfig(name.trim()))
                        }
                        val renameRecent: (RecentRoom) -> Unit = { r ->
                            renameRoom = r
                            renameRoomDraft = r.roomName
                        }
                        val deleteRecent: (RecentRoom) -> Unit = { r ->
                            RoomHistory.remove(context, r)
                            recent = RoomHistory.load(context)
                        }
                        RecentRoomSection(
                            titleRes = R.string.video_room_section_title,
                            rooms = recentVideo,
                            onRejoin = rejoinRoom,
                            onRename = renameRecent,
                            onDelete = deleteRecent
                        )
                        if (recentVideo.isNotEmpty() && recentMusic.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            Spacer(Modifier.height(6.dp))
                        }
                        RecentRoomSection(
                            titleRes = R.string.music_room_section_title,
                            rooms = recentMusic,
                            onRejoin = rejoinRoom,
                            onRename = renameRecent,
                            onDelete = deleteRecent
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }

    renameRoom?.let { target ->
        GlassAlertDialog(
            onDismissRequest = { renameRoom = null },
            title = { Text(stringResource(R.string.rename), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameRoomDraft,
                    onValueChange = { renameRoomDraft = it.take(40) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.rename_hint)) },
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameRoomDraft.isNotBlank()) RoomHistory.setRoomName(context, target, renameRoomDraft)
                    renameRoom = null
                    recent = RoomHistory.load(context)
                }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameRoom = null }) { Text(stringResource(R.string.watch_cancel), color = Color.White) }
            }
        )
    }

    if (showLangDialog) {
        LanguageDialog(
            current = lang,
            onDismiss = { showLangDialog = false },
            onPick = { code -> showLangDialog = false; onSetLang(code) }
        )
    }
    if (showSettings) {
        SettingsDialog(
            themeId = themeId,
            lang = lang,
            currentVersion = currentVersion,
            updateAvailable = updateAvailable,
            updateInfo = updateInfo,
            checkingUpdate = checkingUpdate,
            updateMessage = updateMessage,
            onCheckUpdate = checkUpdates,
            onOpenLanguage = { showSettings = false; showLangDialog = true },
            onOpenTheme = { showSettings = false; showTheme = true },
            onOpenSupport = { showSettings = false; onOpenSupport() },
            onDownloadApk = { updateInfo?.let { UpdateChecker.downloadApk(context, it) } },
            onOpenWin = { updateInfo?.windowsUrl?.let { UpdateChecker.openUrl(context, it) } },
            onOpenWeb = { UpdateChecker.openUrl(context, updateInfo?.webUrl ?: UpdateChecker.WEB_URL) },
            onDismiss = { showSettings = false }
        )
    }
    if (showJoinOnline) {
        JoinOnlineDialog(
            onDismiss = { showJoinOnline = false },
            onJoin = { code ->
                showJoinOnline = false
                if (RoomHistory.isClosed(context, code)) {
                    Toast.makeText(context, R.string.room_code_closed, Toast.LENGTH_LONG).show()
                } else if (hasName()) {
                    openWatch(WatchConfig(mode = WatchMode.ONLINE_GUEST, roomCode = code, displayName = name.trim(), bothLocal = joinBothLocal))
                }
            }
        )
    }
    if (showJoinLan) {
        JoinLanDialog(
            onDismiss = { showJoinLan = false },
            onJoin = { cfg ->
                showJoinLan = false
                if (hasName()) openWatch(cfg.copy(displayName = name.trim()))
            }
        )
    }
    if (showTheme) ThemeDialog(current = themeId, onPick = { onSetTheme(it) }, onDismiss = { showTheme = false })
    if (showJoinMusic) {
        var code by remember { mutableStateOf("") }
        var error by remember { mutableStateOf(false) }
        GlassAlertDialog(
            onDismissRequest = { showJoinMusic = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.music_room_join), color = Color.White) },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(12); error = false },
                    singleLine = true,
                    placeholder = { Text("ABCD-EFGH") },
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val n = RoomCodes.normalize(code)
                    if (!RoomCodes.isValid(n)) { error = true; return@TextButton }
                    showJoinMusic = false
                    if (RoomHistory.isClosed(context, n)) {
                        Toast.makeText(context, R.string.room_code_closed, Toast.LENGTH_LONG).show()
                    } else if (hasName()) {
                        prefs.edit().putString("display_name", name.trim()).apply()
                        openWatch(WatchConfig(mode = WatchMode.ONLINE_GUEST, roomCode = n, displayName = name.trim(), mediaKind = MediaKind.MUSIC))
                    }
                }) { Text(stringResource(R.string.dlg_join), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { showJoinMusic = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
}

@Composable
private fun CapabilityChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ModeTab(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val themeColor = MaterialTheme.colorScheme.primary
    val ink = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = if (selected) themeColor else Color.White.copy(alpha = 0.08f),
        contentColor = ink,
        border = BorderStroke(1.1.dp, themeColor.copy(alpha = if (selected) 1f else 0.65f)),
        modifier = modifier.clip(shape).clickable(role = androidx.compose.ui.semantics.Role.Tab, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, color = ink, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingsDialog(
    themeId: Int,
    lang: String,
    currentVersion: String,
    updateAvailable: Boolean,
    updateInfo: UpdateInfo?,
    checkingUpdate: Boolean,
    updateMessage: String?,
    onCheckUpdate: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenSupport: () -> Unit,
    onDownloadApk: () -> Unit,
    onOpenWin: () -> Unit,
    onOpenWeb: () -> Unit,
    onDismiss: () -> Unit
) {
    val ink = if (normalizeThemeIdForInk(themeId)) Color.Black else Color.White
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.settings_title), color = ink) },
        text = {
            val btnColors = ButtonDefaults.outlinedButtonColors(contentColor = ink)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedButton(onClick = onOpenLanguage, colors = btnColors, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag(TestTags.SETTINGS_LANG)) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.language_title) + " · " + AppLanguages.byCode(lang).nativeName, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onOpenTheme, colors = btnColors, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.theme_title), color = ink, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCheckUpdate,
                    enabled = !checkingUpdate,
                    colors = btnColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.SETTINGS_UPDATE)
                ) {
                    if (checkingUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = ink)
                    else Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_check), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (updateMessage != null) {
                    Text(updateMessage, style = MaterialTheme.typography.bodySmall, color = ink)
                }
                if (updateAvailable && updateInfo != null) {
                    val info = updateInfo
                    Text(
                        text = stringResource(R.string.update_available_text, info.androidVersion) +
                            if (!info.publishedAt.isNullOrBlank()) "  ·  📅 " + info.publishedAt else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ink
                    )
                    GradientButton(text = stringResource(R.string.update_download_apk), onClick = onDownloadApk, icon = Icons.Rounded.SystemUpdate, modifier = Modifier.fillMaxWidth(), height = 44.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!info.windowsUrl.isNullOrBlank()) {
                            OutlinedButton(onClick = onOpenWin, colors = btnColors, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.update_download_windows), color = ink, style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center)
                            }
                        }
                        OutlinedButton(onClick = onOpenWeb, colors = btnColors, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.update_download_web), color = ink, style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center)
                        }
                    }
                }
                OutlinedButton(onClick = onOpenSupport, colors = btnColors, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag(TestTags.SETTINGS_SUPPORT)) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.home_support_title), color = ink, maxLines = 1)
                }
                HorizontalDivider(color = ink.copy(alpha = 0.22f))
                Text(
                    text = stringResource(R.string.app_name) + " · " + currentVersion + " — " + stringResource(R.string.home_watch_together),
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.settings_same_version_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.9f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = ink) } }
    )
}

@Composable
private fun RecentRoomSection(
    titleRes: Int,
    rooms: List<RecentRoom>,
    onRejoin: (RecentRoom) -> Unit,
    onRename: (RecentRoom) -> Unit,
    onDelete: (RecentRoom) -> Unit
) {
    if (rooms.isEmpty()) return
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
    rooms.take(5).forEach { r ->
        RecentRoomRow(
            room = r,
            onRejoin = { onRejoin(r) },
            onRename = { onRename(r) },
            onDelete = { onDelete(r) }
        )
    }
}

@Composable
private fun RecentRoomRow(room: RecentRoom, onRejoin: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val modeKey = when (room.mode) {
        WatchMode.ONLINE_HOST.name -> R.string.recent_mode_online_host
        WatchMode.ONLINE_GUEST.name -> R.string.recent_mode_online_guest
        WatchMode.LAN_HOST.name -> R.string.recent_mode_lan_host
        else -> R.string.recent_mode_lan_guest
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(onClick = onRejoin)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (room.roomName.isNotBlank()) room.roomName else if (room.code.isNotBlank()) RoomCodes.pretty(room.code) else room.title(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = (if (room.roomName.isNotBlank() && room.code.isNotBlank()) RoomCodes.pretty(room.code) + " · " else "") +
                    stringResource(modeKey) + if (room.bothLocal) " · " + stringResource(R.string.home_both_title) else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onRejoin)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.recent_rejoin),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = Color.White)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.recent_remove), tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.language_title)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(AppLanguages.list, key = { it.code }) { item ->
                    val selected = item.code == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { onPick(item.code) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.nativeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = item.englishName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(TestTags.DIALOG_CANCEL)) {
                Text(stringResource(R.string.dlg_cancel))
            }
        }
    )
}

@Composable
private fun HeroChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun JoinOnlineDialog(onDismiss: () -> Unit, onJoin: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.dlg_join_online_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.uppercase().take(12)
                        error = false
                    },
                    label = { Text(stringResource(R.string.dlg_room_code_label)) },
                    placeholder = { Text("ABCD-EFGH") },
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.JOIN_CODE_FIELD)
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.dlg_code_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val code = RoomCodes.normalize(input)
                if (RoomCodes.isValid(code)) onJoin(code) else error = true
            }) { Text(stringResource(R.string.dlg_join)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(TestTags.DIALOG_CANCEL)) { Text(stringResource(R.string.dlg_cancel)) }
        }
    )
}

@Composable
private fun JoinLanDialog(onDismiss: () -> Unit, onJoin: (WatchConfig) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ip by remember { mutableStateOf("") }
    var port by remember { mutableStateOf(8765) }
    var error by remember { mutableStateOf(false) }
    var notFound by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileUri = uri
            fileName = uri.lastPathSegment ?: "video"
            scope.launch {
                val info = withContext(Dispatchers.IO) { queryLocalVideo(context.applicationContext, uri) }
                if (info != null) fileName = info.name
            }
        }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.dlg_join_lan_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dlg_lan_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = ip,
                    onValueChange = {
                        ip = it
                        error = false
                        notFound = false
                    },
                    label = { Text(stringResource(R.string.dlg_host_ip_label)) },
                    placeholder = { Text("192.168.43.1") },
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    colors = wmtFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.dlg_ip_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (notFound) {
                    Text(
                        text = stringResource(R.string.dlg_not_found),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedButton(
                    onClick = {
                        finding = true
                        notFound = false
                        scope.launch {
                            val found = withContext(Dispatchers.IO) { LanDiscovery.find(3000) }
                            finding = false
                            if (found != null) {
                                ip = found.ip
                                port = found.port
                                error = false
                            } else {
                                notFound = true
                            }
                        }
                    },
                    enabled = !finding,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (finding) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(if (finding) R.string.dlg_finding else R.string.dlg_auto_find),
                        textAlign = TextAlign.Center
                    )
                }
                HorizontalDivider()
                if (fileUri == null) {
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("video/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dlg_pick_my_file), maxLines = 2, textAlign = TextAlign.Center)
                    }
                } else {
                    Text(
                        text = stringResource(R.string.dlg_picked_file, fileName ?: "video"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = {
                        fileUri = null
                        fileName = null
                    }) { Text(stringResource(R.string.dlg_remove_file)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val host = ip.trim()
                if (host.isEmpty()) {
                    error = true
                } else {
                    onJoin(
                        WatchConfig(
                            mode = WatchMode.LAN_GUEST,
                            hostIp = host,
                            hostPort = port,
                            localCopyUri = fileUri?.toString(),
                            localCopyName = fileName
                        )
                    )
                }
            }) { Text(stringResource(R.string.dlg_connect)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel)) }
        }
    )

}

private fun normalizeThemeIdForInk(themeId: Int): Boolean = themeId == 2 || themeId == 5

@Composable
private fun ThemeDialog(current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val ink = if (normalizeThemeIdForInk(current)) Color.Black else Color.White
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.theme_title), color = ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                com.famo2004.hampardeh.ui.theme.WmtThemes.forEach { t ->
                    val selected = t.id == current
                    val shape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = shape,
                        color = if (selected) t.swatch.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(if (selected) 1.8.dp else 1.dp, t.swatch.copy(alpha = if (selected) 1f else 0.72f)),
                        modifier = Modifier.fillMaxWidth().clip(shape).clickable { onPick(t.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(22.dp).clip(RoundedCornerShape(8.dp)).background(t.swatch))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(t.nameRes), color = ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = ink) } }
    )
}
