package com.famo2004.hampardeh.screenshare

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.famo2004.hampardeh.MainActivity
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.notify.ChatNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ScreenPacket(val config: Boolean, val keyFrame: Boolean, val data: ByteArray)

object ScreenShareHub {
    private val _packets = MutableSharedFlow<ScreenPacket>(extraBufferCapacity = 128)
    val packets: SharedFlow<ScreenPacket> = _packets
    private val _sharing = MutableStateFlow(false)
    val sharing: StateFlow<Boolean> = _sharing
    @Volatile var width: Int = 0
    @Volatile var height: Int = 0
    @Volatile var syncRequest: (() -> Unit)? = null

    fun emit(packet: ScreenPacket) {
        _packets.tryEmit(packet)
    }

    fun setSharing(on: Boolean) {
        _sharing.value = on
    }
}

/**
 * Foreground service that captures the screen with MediaProjection and encodes it to H.264 frames.
 * Encoded frames are published on [ScreenShareHub.packets]; the room view model sends them to peers.
 */
class ScreenShareService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var encoder: MediaCodec? = null
    private var encoderJob: Job? = null
    @Volatile private var sharing = false
    @Volatile private var cleaned = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                cleanup()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                ensureChannel()
                try {
                    startForegroundCompat()
                } catch (_: Exception) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (sharing) return START_NOT_STICKY
                val resultCode = intent.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED)
                val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_DATA)
                }
                if (data == null) {
                    cleanup()
                    stopSelf()
                    return START_NOT_STICKY
                }
                try {
                    startProjection(resultCode, data)
                } catch (_: Exception) {
                    cleanup()
                    stopSelf()
                }
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cleanup()
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel_screenshare), NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, ScreenShareService::class.java).setAction(ACTION_STOP)
        val stopPi = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(this, 2, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return ChatNotifier.glassNotification(
            context = this,
            channel = CHANNEL_ID,
            title = getString(R.string.notif_screen_title),
            text = getString(R.string.notif_screen_text),
            textPi = openPi,
            extraPi = stopPi,
            extraLabel = getString(R.string.notif_screen_stop),
            smallIcon = R.drawable.ic_notification,
            ongoing = true,
            autoCancel = false,
            highPriority = false
        )
    }

    private fun startForegroundCompat() {
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        val mpm = getSystemService(MediaProjectionManager::class.java) ?: throw IllegalStateException("no projection manager")
        val mp = mpm.getMediaProjection(resultCode, data) ?: throw IllegalStateException("projection denied")
        projection = mp
        mp.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                cleanup()
                stopSelf()
            }
        }, Handler(Looper.getMainLooper()))

        val dm = resources.displayMetrics
        val sw = dm.widthPixels.coerceAtLeast(2)
        val sh = dm.heightPixels.coerceAtLeast(2)
        val scale = minOf(1f, 960f / maxOf(sw, sh))
        var w = ((sw * scale).toInt() / 2) * 2
        var h = ((sh * scale).toInt() / 2) * 2
        if (w < 2) w = 2
        if (h < 2) h = 2

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 800_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 15)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = enc.createInputSurface()
        enc.start()
        encoder = enc
        ScreenShareHub.width = w
        ScreenShareHub.height = h
        ScreenShareHub.syncRequest = {
            runCatching {
                val b = Bundle()
                b.putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0)
                enc.setParameters(b)
            }
        }
        virtualDisplay = mp.createVirtualDisplay(
            /* name = */ "WMT-Screen",
            /* width = */ w,
            /* height = */ h,
            /* densityDpi = */ dm.densityDpi,
            /* flags = */ DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            /* surface = */ inputSurface,
            /* callback = */ null as VirtualDisplay.Callback?,
            /* handler = */ null
        )
        sharing = true
        ScreenShareHub.setSharing(true)
        encoderJob = scope.launch(Dispatchers.IO) { drainEncoder(enc) }
    }

    private suspend fun drainEncoder(enc: MediaCodec) {
        val info = MediaCodec.BufferInfo()
        try {
            while (currentCoroutineContext().isActive && sharing) {
                val outIdx = enc.dequeueOutputBuffer(info, 20_000)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) continue
                if (outIdx < 0) continue
                val buf = enc.getOutputBuffer(outIdx)
                if (buf != null && info.size > 0) {
                    buf.position(info.offset)
                    buf.limit(info.offset + info.size)
                    val bytes = ByteArray(info.size)
                    buf.get(bytes)
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        ScreenShareHub.emit(ScreenPacket(config = true, keyFrame = true, data = bytes))
                    } else {
                        val key = info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
                        ScreenShareHub.emit(ScreenPacket(config = false, keyFrame = key, data = bytes))
                    }
                }
                enc.releaseOutputBuffer(outIdx, false)
            }
        } catch (_: Exception) {
        }
    }

    private fun cleanup() {
        if (cleaned) return
        cleaned = true
        sharing = false
        encoderJob?.cancel()
        encoderJob = null
        ScreenShareHub.syncRequest = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { encoder?.stop() }
        runCatching { encoder?.release() }
        encoder = null
        val mp = projection
        projection = null
        runCatching { mp?.stop() }
        ScreenShareHub.setSharing(false)
    }

    companion object {
        const val ACTION_START = "com.famo2004.hampardeh.action.START_SCREEN_SHARE"
        const val ACTION_STOP = "com.famo2004.hampardeh.action.STOP_SCREEN_SHARE"
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val CHANNEL_ID = "wmt_screenshare"
        private const val NOTIF_ID = 3001

        fun start(context: Context, resultCode: Int, data: Intent) {
            val i = Intent(context, ScreenShareService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
            ContextCompat.startForegroundService(context, i)
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, ScreenShareService::class.java)) }
        }
    }
}
