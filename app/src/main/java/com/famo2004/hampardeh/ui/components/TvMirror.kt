package com.famo2004.hampardeh.ui.components

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.famo2004.hampardeh.R

data class TvMirrorState(val mirroring: Boolean, val open: () -> Unit)

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun hasExternalDisplay(context: Context): Boolean {
    return runCatching {
        val dm = context.getSystemService(DisplayManager::class.java) ?: return false
        dm.displays.any { it.displayId != Display.DEFAULT_DISPLAY && it.state == Display.STATE_ON }
    }.getOrDefault(false)
}

/**
 * TV-2 M1 mirror shortcut: opens the system cast / wireless display screen.
 * While mirroring the TV shows this phone's screen, including the app's own subtitle overlay.
 */
fun launchTvMirror(context: Context) {
    val candidates = listOf(
        Intent(Settings.ACTION_CAST_SETTINGS),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent().setComponent(ComponentName("com.samsung.android.smartmirroring", "com.samsung.android.smartmirroring.SmartMirroringActivity")),
        Intent().setComponent(ComponentName("com.samsung.android.smartmirroring", "com.samsung.android.smartmirroring.SmartMirroringMenuActivity"))
    )
    for (intent in candidates) {
        val launched = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
    Toast.makeText(context, R.string.tv_mirror_open_failed, Toast.LENGTH_LONG).show()
}

@Composable
fun rememberTvMirror(): TvMirrorState {
    val context = LocalContext.current
    var mirroring by remember { mutableStateOf(hasExternalDisplay(context)) }
    DisposableEffect(context) {
        val dm = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) { mirroring = hasExternalDisplay(context) }
            override fun onDisplayRemoved(displayId: Int) { mirroring = hasExternalDisplay(context) }
            override fun onDisplayChanged(displayId: Int) { mirroring = hasExternalDisplay(context) }
        }
        runCatching { dm?.registerDisplayListener(listener, null) }
        onDispose { runCatching { dm?.unregisterDisplayListener(listener) } }
    }
    return TvMirrorState(mirroring) { launchTvMirror(context) }
}

/** Keeps the screen on while playing so a mirrored TV does not go dark. */
@Composable
fun KeepScreenOnWhile(playing: Boolean) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, playing) {
        val window = activity?.window
        if (window != null && playing) runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        onDispose {
            if (window != null && playing) runCatching { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        }
    }
}
