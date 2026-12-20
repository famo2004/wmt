package com.famo2004.hampardeh

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.famo2004.hampardeh.ui.AppRoot

class MainActivity : ComponentActivity() {
    var onUserLeave: (() -> Boolean)? = null
    var onPipChanged: ((Boolean) -> Unit)? = null
    var onPipTogglePlay: (() -> Unit)? = null
    var onPipSkip: ((Long) -> Unit)? = null
    var alarmRoomCode: String? = null
    val openMusicSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        readAlarmIntent(intent)
        readMusicIntent(intent)
        handlePipIntent(intent)
        disablePipAutoEnter()
        setContent { AppRoot() }
    }

    fun disablePipAutoEnter() {
        onUserLeave = null
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            runCatching {
                setPictureInPictureParams(
                    android.app.PictureInPictureParams.Builder()
                        .setAutoEnterEnabled(false)
                        .build()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readAlarmIntent(intent)
        readMusicIntent(intent)
        handlePipIntent(intent)
    }

    private fun readAlarmIntent(intent: Intent?) {
        if (intent?.action == ACTION_OPEN_ALARM_ROOM) {
            alarmRoomCode = intent.getStringExtra(EXTRA_ROOM_CODE)
            intent.action = null
        }
    }

    private fun readMusicIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_MUSIC, false) == true) {
            openMusicSignal.intValue += 1
            intent.removeExtra(EXTRA_OPEN_MUSIC)
        }
    }

    private fun handlePipIntent(intent: Intent?) {
        val i = intent ?: return
        when (i.action) {
            ACTION_PIP_TOGGLE -> { onPipTogglePlay?.invoke() }
            ACTION_PIP_BACK -> { onPipSkip?.invoke(-10_000L) }
            ACTION_PIP_FORWARD -> { onPipSkip?.invoke(10_000L) }
            else -> return
        }
        i.action = null
    }

    override fun onUserLeaveHint() {
        if (onUserLeave?.invoke() == true) return
        super.onUserLeaveHint()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        onPipChanged?.invoke(isInPictureInPictureMode)
    }

    companion object {
        const val ACTION_PIP_TOGGLE = "com.famo2004.hampardeh.PIP_TOGGLE"
        const val ACTION_PIP_BACK = "com.famo2004.hampardeh.PIP_BACK"
        const val ACTION_PIP_FORWARD = "com.famo2004.hampardeh.PIP_FORWARD"
        const val ACTION_OPEN_ALARM_ROOM = "com.famo2004.hampardeh.OPEN_ALARM_ROOM"
        const val EXTRA_ROOM_CODE = "room_code"
        const val EXTRA_OPEN_MUSIC = "open_music"
    }
}
