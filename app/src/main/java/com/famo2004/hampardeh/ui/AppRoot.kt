package com.famo2004.hampardeh.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.content.res.Configuration
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.support.SupportScreen
import com.famo2004.hampardeh.ui.theme.AppTheme
import com.famo2004.hampardeh.ui.theme.normalizeThemeId
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchScreen
import com.famo2004.hampardeh.ui.watch.WatchViewModel
import com.famo2004.hampardeh.ui.watch.RoomMiniPlayerPopup
import com.famo2004.hampardeh.util.AppLanguages
import kotlinx.coroutines.delay
import java.util.Locale

sealed interface Screen {
    data object Tabs : Screen
    data object Support : Screen
}

@Composable
fun AppRoot() {
    val baseContext = LocalContext.current
    val app = baseContext.applicationContext as Application
    val prefs = remember(baseContext) {
        baseContext.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    val lang = remember { mutableStateOf(prefs.getString("lang", "fa") ?: "fa") }
    var currentLang by lang
    // Track the live system configuration so rotation / resize updates Compose layouts.
    val systemConfig = LocalConfiguration.current
    val config = remember(currentLang, systemConfig) {
        val locale = Locale.forLanguageTag(currentLang)
        Locale.setDefault(locale)
        Configuration(systemConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localizedContext = remember(currentLang, baseContext, config) {
        baseContext.createConfigurationContext(config)
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val asked = prefs.getBoolean("notif_asked", false)
            val granted = ContextCompat.checkSelfPermission(localizedContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!asked && !granted) {
                prefs.edit().putBoolean("notif_asked", true).apply()
                delay(500)
                runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    // Clear legacy theme setting once so the new 6 color themes start cleanly.
    var themeId by remember {
        if (prefs.contains("theme_id")) {
            prefs.edit().remove("theme_id").putInt("theme_id_v2", 0).apply()
        }
        mutableStateOf(normalizeThemeId(prefs.getInt("theme_id_v2", 0)))
    }
    val savedScreen = prefs.getString("last_screen", "tabs") ?: "tabs"
    var screen by remember { mutableStateOf(if (savedScreen == "support") Screen.Support else Screen.Tabs) }
    var tab by remember { mutableStateOf(prefs.getInt("last_tab", 0).let { if (it in 0..2) it else 0 }) }
    var tabHistory by remember { mutableStateOf(listOf<Int>()) }
    var roomVm by remember { mutableStateOf<WatchViewModel?>(null) }
    var roomMinimized by remember { mutableStateOf(false) }
    val direction = if (AppLanguages.isRtl(currentLang)) LayoutDirection.Rtl else LayoutDirection.Ltr
    val mainActivity = baseContext as? com.famo2004.hampardeh.MainActivity

    // Ensure PiP auto-enter is strictly disabled whenever outside a full-screen room.
    LaunchedEffect(roomVm, roomMinimized) {
        if (roomVm == null || roomMinimized) {
            mainActivity?.disablePipAutoEnter()
        }
    }

    val closeRoom: () -> Unit = {
        mainActivity?.disablePipAutoEnter()
        roomMinimized = false
        runCatching { roomVm?.close() }
        roomVm = null
        screen = Screen.Tabs
        tab = 0
        tabHistory = emptyList()
    }
    val minimizeRoom: () -> Unit = {
        mainActivity?.disablePipAutoEnter()
        roomMinimized = true
    }
    val restoreRoom: () -> Unit = {
        roomMinimized = false
    }
    val musicRequest = mainActivity?.openMusicSignal?.intValue ?: 0
    LaunchedEffect(musicRequest) {
        if (musicRequest > 0) {
            closeRoom()
            screen = Screen.Tabs
            tab = 2
            tabHistory = emptyList()
            prefs.edit().putInt("last_tab", 2).putString("last_screen", "tabs").apply()
        }
    }
    val openWatch: (WatchConfig) -> Unit = openWatch@{ cfg ->
        val active = roomVm
        if (active != null && cfg.mediaKind == MediaKind.MUSIC && !cfg.localCopyUri.isNullOrBlank() &&
            cfg.roomCode.isNotBlank() && active.config.roomCode == cfg.roomCode) {
            roomMinimized = false
            runCatching {
                active.transferLocalMusic(Uri.parse(cfg.localCopyUri), cfg.localCopyName?.takeIf { it.isNotBlank() } ?: "music.mp3")
            }
            return@openWatch
        }
        val created = runCatching { WatchViewModel(app, cfg) }.getOrNull()
        if (created != null) {
            roomMinimized = false
            runCatching { roomVm?.close() }
            roomVm = created
            screen = Screen.Tabs
        }
    }
    val selectTab: (Int) -> Unit = { next ->
        if (next != tab) {
            tabHistory = (tabHistory + tab).takeLast(20)
            tab = next
            prefs.edit().putInt("last_tab", next).apply()
        }
    }
    val backInTabs: () -> Unit = {
        if (tabHistory.isNotEmpty()) {
            tab = tabHistory.last()
            tabHistory = tabHistory.dropLast(1)
            prefs.edit().putInt("last_tab", tab).apply()
        } else if (tab != 0) {
            tab = 0
            prefs.edit().putInt("last_tab", 0).apply()
        }
    }

    val content: @Composable () -> Unit = {
        AppTheme(themeId = themeId) {
            Box(Modifier.fillMaxSize()) {
                val vm = roomVm
                val act = baseContext as? com.famo2004.hampardeh.MainActivity
                LaunchedEffect(act?.alarmRoomCode) {
                    val code = act?.alarmRoomCode
                    if (vm == null && !code.isNullOrBlank()) {
                        act.alarmRoomCode = null
                        val name = prefs.getString("display_name", "") ?: ""
                        val fallback = localizedContext.getString(com.famo2004.hampardeh.R.string.member_guest)
                        openWatch(WatchConfig(mode = com.famo2004.hampardeh.ui.watch.WatchMode.ONLINE_GUEST, roomCode = code, displayName = name.ifBlank { fallback }))
                    }
                }
                if (vm != null && !roomMinimized) {
                    WatchScreen(vm = vm, onMinimize = minimizeRoom, onLeave = closeRoom)
                } else {
                    when (screen) {
                        Screen.Tabs -> MainTabs(
                            lang = currentLang,
                            tab = tab,
                            onTabSelected = selectTab,
                            onBack = backInTabs,
                            onSetLang = { next ->
                                prefs.edit().putString("lang", next).apply()
                                currentLang = next
                            },
                            onToggleLang = {
                                val next = if (currentLang == "fa") "en" else "fa"
                                prefs.edit().putString("lang", next).apply()
                                currentLang = next
                            },
                            onOpenWatch = openWatch,
                            onOpenSupport = { screen = Screen.Support; prefs.edit().putString("last_screen", "support").apply() },
                            themeId = themeId,
                            onSetTheme = { id ->
                                val clean = normalizeThemeId(id)
                                prefs.edit().putInt("theme_id_v2", clean).apply()
                                themeId = clean
                            }
                        )
                        Screen.Support -> SupportScreen(onBack = {
                            screen = Screen.Tabs
                            prefs.edit().putString("last_screen", "tabs").apply()
                        })
                    }
                    if (vm != null && roomMinimized) {
                        RoomMiniPlayerPopup(
                            vm = vm,
                            onRestore = restoreRoom,
                            onLeave = closeRoom
                        )
                    }
                }
            }
        }
    }

    val activity = baseContext as? ComponentActivity
    if (activity != null) {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides config,
            LocalLayoutDirection provides direction,
            LocalActivityResultRegistryOwner provides activity,
            LocalOnBackPressedDispatcherOwner provides activity,
            content = content
        )
    } else {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides config,
            LocalLayoutDirection provides direction,
            content = content
        )
    }
}
