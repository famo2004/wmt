package com.famo2004.hampardeh.ui.music

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata as Media3Metadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.famo2004.hampardeh.MainActivity
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.MusicPlaybackStore
import com.famo2004.hampardeh.data.SavedMusicState
import com.famo2004.hampardeh.data.SavedMusicTrack
import com.famo2004.hampardeh.ui.theme.themePrimaryArgb
import com.famo2004.hampardeh.util.formatTimeMs
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Manual previous/next that always wraps around the queue (last -> first and first -> last).
 * ExoPlayer's own seekToNext/seekToPrevious stop at queue edges, which made the buttons feel stuck.
 */
fun skipTrackWrapped(player: Player, delta: Int) {
    val count = player.mediaItemCount
    if (count <= 0) return
    var idx = player.currentMediaItemIndex
    if (idx !in 0 until count) idx = if (delta >= 0) -1 else 0
    val target = ((idx + delta) % count + count) % count
    val shouldPlay = player.playWhenReady || player.playbackState == Player.STATE_ENDED
    runCatching { player.seekTo(target, 0L) }
    if (player.playbackState == Player.STATE_IDLE) runCatching { player.prepare() }
    if (shouldPlay) runCatching { player.play() }
}

class MusicPlaybackService : Service() {

    inner class LocalBinder : Binder() {
        val service: MusicPlaybackService get() = this@MusicPlaybackService
    }

    lateinit var player: ExoPlayer
        private set

    private val binder = LocalBinder()
    private lateinit var notificationManager: NotificationManager
    private lateinit var mediaSession: MediaSession
    private val handler = Handler(Looper.getMainLooper())
    private var tickScheduled = false
    private var inForeground = false
    private var foregroundRequested = false
    private var hasBoundClient = false
    private var restoredWasPlaying = false
    private var wavePhase = 0f

    private var cachedArtUri: String? = null
    private var cachedArtBitmap: Bitmap? = null

    private val rowIds = intArrayOf(
        R.id.notif_row_0, R.id.notif_row_1, R.id.notif_row_2, R.id.notif_row_3
    )
    private val rowIdxIds = intArrayOf(
        R.id.notif_row_idx_0, R.id.notif_row_idx_1, R.id.notif_row_idx_2, R.id.notif_row_idx_3
    )
    private val rowTitleIds = intArrayOf(
        R.id.notif_row_title_0, R.id.notif_row_title_1, R.id.notif_row_title_2, R.id.notif_row_title_3
    )
    private val rowArtistIds = intArrayOf(
        R.id.notif_row_artist_0, R.id.notif_row_artist_1, R.id.notif_row_artist_2, R.id.notif_row_artist_3
    )
    private val seekZoneIds = intArrayOf(
        R.id.notif_seek_0, R.id.notif_seek_1, R.id.notif_seek_2, R.id.notif_seek_3, R.id.notif_seek_4,
        R.id.notif_seek_5, R.id.notif_seek_6, R.id.notif_seek_7, R.id.notif_seek_8, R.id.notif_seek_9
    )

    private val ticker = object : Runnable {
        override fun run() {
            tickScheduled = false
            if (player.mediaItemCount > 0 && player.isPlaying && (inForeground || foregroundRequested)) {
                wavePhase += 0.45f
                persistState()
                updateMediaSession()
                postNotification()
                scheduleTick()
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            handlePlayerChanged()
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        ensureChannel()
        mediaSession = MediaSession(this, "WmtMusicSession").apply {
            setFlags(
                MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (player.mediaItemCount == 0) return
                    if (player.playbackState == Player.STATE_ENDED) {
                        player.seekTo(player.currentMediaItemIndex.coerceAtLeast(0), 0L)
                    }
                    if (player.playbackState == Player.STATE_IDLE) player.prepare()
                    player.play()
                    refreshNow()
                }
                override fun onPause() {
                    player.pause()
                    refreshNow()
                }
                override fun onSkipToNext() {
                    skipTrackWrapped(player, 1)
                    refreshNow()
                }
                override fun onSkipToPrevious() {
                    skipTrackWrapped(player, -1)
                    refreshNow()
                }
                override fun onSeekTo(pos: Long) {
                    runCatching { player.seekTo(pos.coerceAtLeast(0L)) }
                    refreshNow()
                }
                override fun onStop() {
                    stopPlaybackAndSelf()
                }
            })
            setSessionActivity(appPendingIntent())
            isActive = true
        }
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(playerListener)
        restoreSaved(autoPlay = false)
    }

    override fun onBind(intent: Intent?): IBinder {
        hasBoundClient = true
        return binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hasBoundClient = false
        if (player.mediaItemCount == 0) stopSelf()
        return super.onUnbind(intent)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            if (player.mediaItemCount == 0) restoreSaved(autoPlay = true)
            if (player.mediaItemCount > 0) {
                if (restoredWasPlaying) {
                    restoredWasPlaying = false
                    foregroundRequested = true
                    player.playWhenReady = true
                    runCatching { player.play() }
                }
                foregroundRequested = true
                updateMediaSession()
                runCatching { postNotification() }
                updateTicker()
                return START_STICKY
            }
            stopSelf()
            return START_NOT_STICKY
        }
        restoredWasPlaying = false
        when (intent.action) {
            ACTION_BEGIN -> {
                foregroundRequested = true
                runCatching { updateMediaSession() }
                postNotification()
                runCatching { updateTicker() }
                return stickyResult()
            }
            ACTION_TOGGLE_PLAY -> {
                togglePlay()
                refreshNow()
                return stickyResult()
            }
            ACTION_REWIND -> {
                seekBy(-SEEK_STEP_MS)
                refreshNow()
                return stickyResult()
            }
            ACTION_FORWARD -> {
                seekBy(SEEK_STEP_MS)
                refreshNow()
                return stickyResult()
            }
            ACTION_NEXT -> {
                skipTrackWrapped(player, 1)
                refreshNow()
                return stickyResult()
            }
            ACTION_PREVIOUS -> {
                skipTrackWrapped(player, -1)
                refreshNow()
                return stickyResult()
            }
            ACTION_TOGGLE_SHUFFLE -> {
                player.shuffleModeEnabled = !player.shuffleModeEnabled
                refreshNow()
                return stickyResult()
            }
            ACTION_CYCLE_REPEAT -> {
                player.repeatMode = when (player.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                refreshNow()
                return stickyResult()
            }
            ACTION_JUMP_TRACK -> {
                val index = intent.getIntExtra(EXTRA_TRACK_INDEX, -1)
                if (index in 0 until player.mediaItemCount) {
                    if (player.playbackState == Player.STATE_IDLE) player.prepare()
                    player.seekTo(index, 0L)
                    player.play()
                }
                refreshNow()
                return stickyResult()
            }
            ACTION_SEEK_PERCENT -> {
                val pct = intent.getIntExtra(EXTRA_SEEK_PERCENT, -1)
                val dur = player.duration
                if (pct in 0..100 && dur != C.TIME_UNSET && dur > 0L) {
                    runCatching { player.seekTo((dur * pct) / 100L) }
                }
                refreshNow()
                return stickyResult()
            }
            ACTION_STOP -> {
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            else -> return stickyResult()
        }
    }

    private fun stickyResult(): Int = if (player.mediaItemCount > 0) START_STICKY else START_NOT_STICKY

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (player.mediaItemCount > 0) {
            persistState()
            foregroundRequested = true
            updateMediaSession()
            if (inForeground) runCatching { postNotification() }
            updateTicker()
        } else {
            stopPlaybackAndSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        persistState()
        handler.removeCallbacks(ticker)
        tickScheduled = false
        player.removeListener(playerListener)
        runCatching { player.release() }
        runCatching {
            mediaSession.isActive = false
            mediaSession.release()
        }
        cachedArtBitmap = null
        cachedArtUri = null
        if (inForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            inForeground = false
        }
        notificationManager.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun currentThemeColor(): Int {
        val prefs = getSharedPreferences("hampardeh_prefs", MODE_PRIVATE)
        return themePrimaryArgb(prefs.getInt("theme_id_v2", 0))
    }

    private fun loadCoverArt(uriStr: String?): Bitmap? {
        if (uriStr.isNullOrBlank()) return null
        if (uriStr == cachedArtUri) return cachedArtBitmap
        cachedArtUri = uriStr
        cachedArtBitmap = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this, Uri.parse(uriStr))
                val pic = retriever.embeddedPicture
                if (pic != null && pic.isNotEmpty()) decodeCoverSampled(pic, 512) else null
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
        return cachedArtBitmap
    }

    private fun decodeCoverSampled(bytes: ByteArray, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / sample > maxPx * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val big = maxOf(bmp.width, bmp.height)
        if (big <= maxPx) return bmp
        val ratio = maxPx.toFloat() / big
        return runCatching {
            Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt().coerceAtLeast(1), (bmp.height * ratio).toInt().coerceAtLeast(1), true)
        }.getOrDefault(bmp)
    }

    private fun updateMediaSession() {
        if (!::mediaSession.isInitialized || !::player.isInitialized) return
        val total = player.mediaItemCount
        if (total <= 0) {
            mediaSession.isActive = false
            return
        }
        mediaSession.isActive = true
        val l10n = localizedContext()
        val idx = player.currentMediaItemIndex.coerceIn(0, total - 1)
        val item = player.getMediaItemAt(idx)
        val md = item.mediaMetadata
        val uriStr = item.localConfiguration?.uri?.toString()
        val art = loadCoverArt(uriStr)
        val title = md.title?.toString()?.takeIf { it.isNotBlank() }
            ?: item.localConfiguration?.uri?.lastPathSegment
            ?: l10n.getString(R.string.music_notif_unknown_track)
        val artist = md.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: l10n.getString(R.string.music_notif_now_playing)
        val dur = player.duration.let { if (it == C.TIME_UNSET || it < 0L) 0L else it }
        val meta = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, md.albumTitle?.toString().orEmpty())
            .putLong(MediaMetadata.METADATA_KEY_DURATION, dur)
            .apply {
                if (art != null) {
                    putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
                    putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
                }
            }
            .build()
        mediaSession.setMetadata(meta)
        val stateCode = if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            PlaybackState.STATE_PLAYING
        } else {
            PlaybackState.STATE_PAUSED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        mediaSession.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(stateCode, player.currentPosition.coerceAtLeast(0L), if (stateCode == PlaybackState.STATE_PLAYING) 1f else 0f)
                .build()
        )
    }

    /** Draws a rounded frosted-glass card with cover-art background (no app logo) and theme-colored stroke. */
    private fun renderGlassBackground(widthPx: Int, heightPx: Int, radiusPx: Float, cover: Bitmap?, themeColor: Int): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(1.5f, 1.5f, widthPx - 1.5f, heightPx - 1.5f)
        val path = Path().apply { addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)

        if (cover != null) {
            val scale = maxOf(widthPx.toFloat() / cover.width, heightPx.toFloat() / cover.height)
            val dw = (cover.width * scale).toInt()
            val dh = (cover.height * scale).toInt()
            val left = (widthPx - dw) / 2
            val top = (heightPx - dh) / 2
            val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 78 }
            canvas.drawBitmap(cover, Rect(0, 0, cover.width, cover.height), Rect(left, top, left + dw, top + dh), p)
        } else {
            val r = Color.red(themeColor)
            val g = Color.green(themeColor)
            val b = Color.blue(themeColor)
            val grad = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                Color.argb(74, r, g, b),
                Color.argb(92, 18, 12, 26),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(rect, Paint().apply { shader = grad })
        }

        // Dark glassy scrim so white title/controls stay crisp on any cover art.
        val scrim = LinearGradient(
            0f, 0f, 0f, heightPx.toFloat(),
            Color.argb(42, 10, 8, 16),
            Color.argb(72, 10, 8, 16),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), Paint().apply { shader = scrim })
        // Soft glass sheen tinted with theme color.
        val tint = Color.argb(36, Color.red(themeColor), Color.green(themeColor), Color.blue(themeColor))
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), Paint().apply { color = tint })
        canvas.restore()

        // Crisp theme-colored border stroke.
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(145, Color.red(themeColor), Color.green(themeColor), Color.blue(themeColor))
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, strokePaint)
        return out
    }

    /** Draws a squiggly waveform progress timeline matching the user's attached reference. */
    private fun renderWaveTimeline(widthPx: Int, heightPx: Int, fraction: Float, themeColor: Int): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cy = heightPx / 2f
        val pad = 16f
        val usable = (widthPx - pad * 2f).coerceAtLeast(10f)
        val f = fraction.coerceIn(0f, 1f)
        val thumbX = pad + usable * f

        // Soft light accent blended with theme color (warm glowing feel like reference).
        val ar = ((Color.red(themeColor) + 255) / 2).coerceIn(0, 255)
        val ag = ((Color.green(themeColor) + 225) / 2).coerceIn(0, 255)
        val ab = ((Color.blue(themeColor) + 225) / 2).coerceIn(0, 255)
        val activeColor = Color.rgb(ar, ag, ab)

        // Inactive flat track
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(85, 255, 255, 255)
        }
        canvas.drawLine(thumbX, cy, pad + usable, cy, trackPaint)

        // Soft filled wave crest along active section
        val fillPath = Path().apply {
            moveTo(pad, cy)
            val steps = 80
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = pad + (thumbX - pad) * t
                val env = sin(t * PI).toFloat()
                val amp = (heightPx * 0.34f) * (0.35f + 0.65f * env)
                val y = cy - kotlin.math.abs(sin(t * 7.5f + wavePhase)).toFloat() * amp
                lineTo(x, y)
            }
            lineTo(thumbX, cy)
            close()
        }
        val waveFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(110, ar, ag, ab)
        }
        canvas.drawPath(fillPath, waveFillPaint)

        // Solid active baseline
        val activeLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
            color = activeColor
        }
        canvas.drawLine(pad, cy, thumbX, cy, activeLine)

        // Glowing thumb circle
        val thumbGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(80, ar, ag, ab)
        }
        canvas.drawCircle(thumbX, cy, 13f, thumbGlow)
        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = activeColor
        }
        canvas.drawCircle(thumbX, cy, 9f, thumbPaint)
        return out
    }

    private fun persistState() {
        if (!::player.isInitialized) return
        val count = player.mediaItemCount
        if (count <= 0) return
        val tracks = ArrayList<SavedMusicTrack>(count)
        for (i in 0 until count) {
            val item = player.getMediaItemAt(i)
            val uri = item.localConfiguration?.uri?.toString() ?: continue
            val md = item.mediaMetadata
            tracks.add(
                SavedMusicTrack(
                    uri = uri,
                    title = md.title?.toString().orEmpty(),
                    artist = md.artist?.toString().orEmpty(),
                    album = md.albumTitle?.toString().orEmpty()
                )
            )
        }
        if (tracks.isEmpty()) return
        val idx = player.currentMediaItemIndex.coerceIn(0, tracks.lastIndex)
        val dur = player.duration
        val safePos = if (player.playbackState == Player.STATE_ENDED && dur != C.TIME_UNSET && dur > 0L) {
            dur
        } else {
            player.currentPosition.coerceAtLeast(0L)
        }
        MusicPlaybackStore.save(
            this,
            SavedMusicState(
                tracks = tracks,
                index = idx,
                positionMs = safePos,
                shuffle = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                wasPlaying = player.playWhenReady && player.playbackState != Player.STATE_ENDED
            )
        )
    }

    private fun restoreSaved(autoPlay: Boolean) {
        if (player.mediaItemCount > 0) return
        val saved = MusicPlaybackStore.load(this) ?: return
        if (saved.tracks.isEmpty()) return
        val items = saved.tracks.map { t ->
            MediaItem.Builder()
                .setUri(Uri.parse(t.uri))
                .setMediaMetadata(
                    Media3Metadata.Builder()
                        .setTitle(t.title.takeIf { it.isNotBlank() })
                        .setArtist(t.artist.takeIf { it.isNotBlank() })
                        .setAlbumTitle(t.album.takeIf { it.isNotBlank() })
                        .build()
                )
                .build()
        }
        val idx = saved.index.coerceIn(0, items.lastIndex)
        player.setMediaItems(items, idx, saved.positionMs.coerceAtLeast(0L))
        player.shuffleModeEnabled = saved.shuffle
        player.repeatMode = saved.repeatMode
        player.prepare()
        restoredWasPlaying = saved.wasPlaying
        if (autoPlay && saved.wasPlaying) {
            restoredWasPlaying = false
            foregroundRequested = true
            player.playWhenReady = true
            runCatching { player.play() }
        } else {
            player.pause()
        }
    }

    private fun handlePlayerChanged() {
        if (player.mediaItemCount == 0) {
            handleQueueCleared()
            return
        }
        runCatching { persistState() }
        runCatching { updateMediaSession() }
        if (inForeground || foregroundRequested) postNotification()
        runCatching { updateTicker() }
    }

    private fun handleQueueCleared() {
        handler.removeCallbacks(ticker)
        tickScheduled = false
        foregroundRequested = false
        if (::mediaSession.isInitialized) mediaSession.isActive = false
        if (inForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            inForeground = false
        }
        notificationManager.cancel(NOTIFICATION_ID)
        if (!hasBoundClient) stopSelf()
    }

    private fun refreshNow() {
        if (player.mediaItemCount == 0) {
            handleQueueCleared()
            return
        }
        runCatching { updateMediaSession() }
        if (inForeground || foregroundRequested) postNotification()
        runCatching { updateTicker() }
    }

    private fun togglePlay() {
        if (player.isPlaying || player.playWhenReady) {
            player.pause()
            return
        }
        if (player.mediaItemCount == 0) return
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(player.currentMediaItemIndex.coerceAtLeast(0), 0L)
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    private fun seekBy(deltaMs: Long) {
        if (player.mediaItemCount == 0) return
        val duration = player.duration
        val max = if (duration == C.TIME_UNSET || duration <= 0L) Long.MAX_VALUE else duration
        val target = (player.currentPosition + deltaMs).coerceIn(0L, max)
        runCatching { player.seekTo(target) }
    }

    private fun stopPlaybackAndSelf() {
        persistState()
        handler.removeCallbacks(ticker)
        tickScheduled = false
        foregroundRequested = false
        runCatching {
            player.pause()
            player.clearMediaItems()
        }
        if (::mediaSession.isInitialized) mediaSession.isActive = false
        if (inForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            inForeground = false
        }
        notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun scheduleTick() {
        if (tickScheduled) return
        tickScheduled = true
        handler.postDelayed(ticker, 1000L)
    }

    private fun updateTicker() {
        val shouldTick = player.mediaItemCount > 0 && player.isPlaying
        if (shouldTick) scheduleTick() else {
            handler.removeCallbacks(ticker)
            tickScheduled = false
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        inForeground = true
    }

    private fun postNotification() {
        runCatching { ensureChannel() }
        val notification = runCatching { buildNotification() }.getOrElse {
            runCatching { buildSimpleNotification() }.getOrNull() ?: return
        }
        runCatching {
            if (inForeground) notificationManager.notify(NOTIFICATION_ID, notification)
            else startForegroundCompat(notification)
        }.onFailure {
            // Never let a notification/FGS restriction crash playback; keep bound playback alive.
            foregroundRequested = false
            if (hasBoundClient) stopSelf()
        }
    }

    private fun buildSimpleNotification(): Notification {
        val l10n = localizedContext()
        val total = player.mediaItemCount
        val idx = if (total > 0) player.currentMediaItemIndex.coerceIn(0, total - 1) else 0
        val item = if (total > 0) player.getMediaItemAt(idx) else null
        val md = item?.mediaMetadata
        val title = md?.title?.toString()?.takeIf { it.isNotBlank() }
            ?: l10n.getString(R.string.music_notif_unknown_track)
        val artist = md?.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: l10n.getString(R.string.music_notif_now_playing)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_music)
            .setColor(currentThemeColor())
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(appPendingIntent())
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setOngoing(player.playWhenReady && player.playbackState != Player.STATE_ENDED)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun buildNotification(): Notification {
        ensureChannel()
        val l10n = localizedContext()
        val total = player.mediaItemCount
        val currentIndex = if (total > 0) player.currentMediaItemIndex.coerceIn(0, total - 1) else 0
        val currentItem = if (total > 0) player.getMediaItemAt(currentIndex) else null
        val metadata = currentItem?.mediaMetadata
        val uriStr = currentItem?.localConfiguration?.uri?.toString()
        val cover = loadCoverArt(uriStr)
        val themeColor = currentThemeColor()

        val fallbackTitle = l10n.getString(R.string.music_notif_unknown_track)
        val title = metadata?.title?.toString()?.takeIf { it.isNotBlank() }
            ?: currentItem?.localConfiguration?.uri?.lastPathSegment
            ?: if (total > 0) fallbackTitle else l10n.getString(R.string.music_notif_preparing)
        val artist = metadata?.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: l10n.getString(R.string.music_notif_now_playing)
        val showPause = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        val durationMs = player.duration.let { if (it == C.TIME_UNSET || it < 0L) 0L else it }
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        val contentIntent = appPendingIntent()

        val small = RemoteViews(packageName, R.layout.notification_music_small)
        val big = RemoteViews(packageName, R.layout.notification_music_big)

        val smallBg = runCatching { renderGlassBackground(720, 140, 36f, cover, themeColor) }.getOrNull()
        val bigBg = runCatching { renderGlassBackground(720, 420, 44f, cover, themeColor) }.getOrNull()
        val waveBmp = runCatching { renderWaveTimeline(640, 48, fraction, themeColor) }.getOrNull()
        if (smallBg != null) small.setImageViewBitmap(R.id.notif_small_bg, smallBg)
        if (bigBg != null) big.setImageViewBitmap(R.id.notif_big_bg, bigBg)
        if (waveBmp != null) big.setImageViewBitmap(R.id.notif_wave_progress, waveBmp)
        val barColor = Color.argb(78, Color.red(themeColor), Color.green(themeColor), Color.blue(themeColor))
        small.setInt(R.id.notif_small_bar, "setBackgroundColor", barColor)
        big.setInt(R.id.notif_big_bar, "setBackgroundColor", barColor)

        small.setTextViewText(R.id.notif_small_title, title)
        small.setTextViewText(R.id.notif_small_artist, artist)
        big.setTextViewText(R.id.notif_title, title)
        big.setTextViewText(R.id.notif_artist, artist)
        big.setTextViewText(R.id.notif_source_label, l10n.getString(R.string.music_notif_now_playing))
        big.setTextViewText(
            R.id.notif_queue_pos,
            if (total > 0) l10n.getString(R.string.music_notif_queue_position, currentIndex + 1, total) else ""
        )
        big.setTextViewText(R.id.notif_pos, formatTimeMs(positionMs))
        big.setTextViewText(R.id.notif_dur, formatTimeMs(durationMs))

        val toggleIcon = if (showPause) R.drawable.ic_notif_pause_filled else R.drawable.ic_notif_play_filled
        small.setImageViewResource(R.id.notif_small_toggle, toggleIcon)
        big.setImageViewResource(R.id.notif_toggle, toggleIcon)

        val shuffleOn = player.shuffleModeEnabled
        val repeatOn = player.repeatMode != Player.REPEAT_MODE_OFF
        big.setInt(R.id.notif_shuffle, "setImageAlpha", if (shuffleOn) 255 else 145)
        big.setInt(R.id.notif_repeat, "setImageAlpha", if (repeatOn) 255 else 145)

        val toggleIntent = actionPendingIntent(ACTION_TOGGLE_PLAY, REQ_TOGGLE)
        val shuffleIntent = actionPendingIntent(ACTION_TOGGLE_SHUFFLE, REQ_SHUFFLE)
        val repeatIntent = actionPendingIntent(ACTION_CYCLE_REPEAT, REQ_REPEAT)
        val stopIntent = actionPendingIntent(ACTION_STOP, REQ_STOP)

        small.setOnClickPendingIntent(R.id.notif_small_root, contentIntent)
        small.setOnClickPendingIntent(R.id.notif_small_prev, actionPendingIntent(ACTION_PREVIOUS, REQ_PREVIOUS))
        small.setOnClickPendingIntent(R.id.notif_small_toggle, toggleIntent)
        small.setOnClickPendingIntent(R.id.notif_small_next, actionPendingIntent(ACTION_NEXT, REQ_NEXT))
        big.setOnClickPendingIntent(R.id.notif_header, contentIntent)
        big.setOnClickPendingIntent(R.id.notif_prev, actionPendingIntent(ACTION_PREVIOUS, REQ_PREVIOUS))
        big.setOnClickPendingIntent(R.id.notif_next, actionPendingIntent(ACTION_NEXT, REQ_NEXT))
        big.setOnClickPendingIntent(R.id.notif_toggle, toggleIntent)
        big.setOnClickPendingIntent(R.id.notif_shuffle, shuffleIntent)
        big.setOnClickPendingIntent(R.id.notif_repeat, repeatIntent)
        big.setOnClickPendingIntent(R.id.notif_stop, stopIntent)
        for (i in seekZoneIds.indices) {
            val pct = (i * 10) + 5
            val seekIntent = Intent(this, MusicPlaybackService::class.java)
                .setAction(ACTION_SEEK_PERCENT)
                .putExtra(EXTRA_SEEK_PERCENT, pct)
            val pi = PendingIntent.getService(
                this, REQ_SEEK_BASE + i, seekIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            big.setOnClickPendingIntent(seekZoneIds[i], pi)
        }

        val windowStart = if (total <= 4) 0 else (currentIndex - 1).coerceIn(0, total - 4)
        for (slot in 0 until 4) {
            val itemIndex = windowStart + slot
            if (itemIndex !in 0 until total) {
                big.setViewVisibility(rowIds[slot], View.GONE)
            } else {
                big.setViewVisibility(rowIds[slot], View.VISIBLE)
                val item = player.getMediaItemAt(itemIndex)
                val itemMeta = item.mediaMetadata
                val itemTitle = itemMeta.title?.toString()?.takeIf { it.isNotBlank() }
                    ?: item.localConfiguration?.uri?.lastPathSegment
                    ?: fallbackTitle
                val itemArtist = itemMeta.artist?.toString().orEmpty()
                big.setTextViewText(rowIdxIds[slot], (itemIndex + 1).toString())
                big.setTextViewText(rowTitleIds[slot], itemTitle)
                big.setTextViewText(rowArtistIds[slot], itemArtist)
                big.setInt(
                    rowIds[slot], "setBackgroundResource",
                    if (itemIndex == currentIndex) R.drawable.notif_row_active_bg else R.drawable.notif_row_bg
                )
                big.setOnClickPendingIntent(
                    rowIds[slot],
                    actionPendingIntent(ACTION_JUMP_TRACK, REQ_JUMP + itemIndex, itemIndex)
                )
            }
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_music)
            .setColor(themeColor)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentIntent)
            .setDeleteIntent(stopIntent)
            .setOngoing(showPause)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setCustomContentView(small)
            .setCustomBigContentView(big)
        return builder.build()
    }

    private fun actionPendingIntent(action: String, requestCode: Int, trackIndex: Int? = null): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).setAction(action)
        if (trackIndex != null) intent.putExtra(EXTRA_TRACK_INDEX, trackIndex)
        return PendingIntent.getService(
            this, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun appPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_MUSIC, true)
        }
        return PendingIntent.getActivity(
            this, REQ_OPEN_APP, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun localizedContext(): Context {
        val prefs = getSharedPreferences("hampardeh_prefs", MODE_PRIVATE)
        val tag = prefs.getString("lang", "fa") ?: "fa"
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return createConfigurationContext(config)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (notificationManager.getNotificationChannel(CHANNEL_ID) != null) return
            val l10n = localizedContext()
            val channel = NotificationChannel(
                CHANNEL_ID,
                l10n.getString(R.string.music_notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = l10n.getString(R.string.music_notif_channel_desc)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(false)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_BIND_LOCAL = "com.famo2004.hampardeh.action.BIND_MUSIC_SERVICE"
        const val ACTION_BEGIN = "com.famo2004.hampardeh.action.MUSIC_BEGIN"
        const val ACTION_TOGGLE_PLAY = "com.famo2004.hampardeh.action.MUSIC_TOGGLE_PLAY"
        const val ACTION_PREVIOUS = "com.famo2004.hampardeh.action.MUSIC_PREVIOUS"
        const val ACTION_NEXT = "com.famo2004.hampardeh.action.MUSIC_NEXT"
        const val ACTION_REWIND = "com.famo2004.hampardeh.action.MUSIC_REWIND"
        const val ACTION_FORWARD = "com.famo2004.hampardeh.action.MUSIC_FORWARD"
        const val ACTION_TOGGLE_SHUFFLE = "com.famo2004.hampardeh.action.MUSIC_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "com.famo2004.hampardeh.action.MUSIC_CYCLE_REPEAT"
        const val ACTION_JUMP_TRACK = "com.famo2004.hampardeh.action.MUSIC_JUMP_TRACK"
        const val ACTION_SEEK_PERCENT = "com.famo2004.hampardeh.action.MUSIC_SEEK_PERCENT"
        const val ACTION_STOP = "com.famo2004.hampardeh.action.MUSIC_STOP"
        const val EXTRA_TRACK_INDEX = "track_index"
        const val EXTRA_SEEK_PERCENT = "seek_percent"

        const val CHANNEL_ID = "wmt_music_playback"
        const val NOTIFICATION_ID = 2101
        private const val SEEK_STEP_MS = 10_000L

        private const val REQ_TOGGLE = 1
        private const val REQ_REWIND = 2
        private const val REQ_FORWARD = 3
        private const val REQ_SHUFFLE = 4
        private const val REQ_REPEAT = 5
        private const val REQ_STOP = 6
        private const val REQ_OPEN_APP = 7
        private const val REQ_PREVIOUS = 8
        private const val REQ_NEXT = 9
        private const val REQ_JUMP = 100
        private const val REQ_SEEK_BASE = 200

        /** Stops the local-music background service when a video or room starts playing. */
        fun stopForOtherMedia(context: Context) {
            runCatching { context.stopService(Intent(context, MusicPlaybackService::class.java)) }
        }
    }
}
