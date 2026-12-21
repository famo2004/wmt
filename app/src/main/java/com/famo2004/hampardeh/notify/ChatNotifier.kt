package com.famo2004.hampardeh.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.famo2004.hampardeh.MainActivity
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.theme.themePrimaryArgb

object ChatNotifier {
    const val CHANNEL_MESSAGES = "wmt_messages"
    const val CHANNEL_SCREEN = "wmt_screenshare"
    const val CHANNEL_UPDATES = "wmt_updates"
    private const val MESSAGE_NOTIFICATION_ID = 2001

    private fun themeColor(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
        return themePrimaryArgb(prefs.getInt("theme_id_v2", 0))
    }

    private fun glassBackground(width: Int, height: Int, radius: Float, color: Int): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val rect = RectF(2f, 2f, width - 2f, height - 2f)
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(path)
        val r = Color.red(color); val g = Color.green(color); val b = Color.blue(color)
        val grad = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
            Color.argb(72, r, g, b), Color.argb(84, 12, 12, 22), Shader.TileMode.CLAMP)
        c.drawRect(rect, Paint().apply { shader = grad })
        c.drawRect(rect, Paint().apply { this.color = Color.argb(46, 0, 0, 0) })
        c.restore()
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            this.color = Color.argb(255, r, g, b)
        })
        return out
    }

    fun glassNotification(
        context: Context,
        channel: String,
        title: String,
        text: String,
        textPi: PendingIntent,
        extraPi: PendingIntent? = null,
        extraLabel: String? = null,
        smallIcon: Int = R.drawable.ic_stat_message,
        ongoing: Boolean = false,
        autoCancel: Boolean = true,
        highPriority: Boolean = true
    ): Notification {
        val color = themeColor(context)
        val views = RemoteViews(context.packageName, R.layout.notification_glass)
        val bg = runCatching { glassBackground(720, 200, 40f, color) }.getOrNull()
        if (bg != null) views.setImageViewBitmap(R.id.notif_glass_bg, bg)
        views.setImageViewResource(R.id.notif_glass_logo, R.drawable.wmt_logo)
        views.setInt(R.id.notif_glass_logo, "setColorFilter", color)
        views.setTextViewText(R.id.notif_glass_title, title)
        views.setTextViewText(R.id.notif_glass_text, text)
        views.setOnClickPendingIntent(R.id.notif_glass_root, textPi)
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(smallIcon)
            .setColor(color)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(ongoing)
            .setAutoCancel(autoCancel)
            .setContentIntent(textPi)
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setCustomContentView(views)
            .setCustomBigContentView(views)
        if (extraPi != null && !extraLabel.isNullOrBlank()) {
            builder.addAction(0, extraLabel, extraPi)
        }
        return builder.build()
    }

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MESSAGES,
                context.getString(R.string.notif_channel_messages),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_messages_desc)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SCREEN,
                context.getString(R.string.notif_channel_screenshare),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_UPDATES,
                context.getString(R.string.notif_channel_updates),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
    }

    fun notifyMember(context: Context, name: String, joined: Boolean) {
        try {
            val nm = NotificationManagerCompat.from(context)
            if (!nm.areNotificationsEnabled()) return
            val title = context.getString(if (joined) R.string.notif_join_title else R.string.notif_leave_title)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = glassNotification(context, CHANNEL_MESSAGES, title, name, pi)
            nm.notify(2002, notification)
        } catch (_: Exception) {
        }
    }

    fun notifyChatMessage(context: Context, sender: String, text: String) {
        try {
            val nm = NotificationManagerCompat.from(context)
            if (!nm.areNotificationsEnabled()) return
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = glassNotification(context, CHANNEL_MESSAGES, sender, text, pi)
            nm.notify(MESSAGE_NOTIFICATION_ID, notification)
        } catch (_: Exception) {
        }
    }

    fun notifyUpdate(context: Context, version: String, downloadUrl: String?) {
        try {
            val nm = NotificationManagerCompat.from(context)
            if (!nm.areNotificationsEnabled()) return
            val url = downloadUrl ?: return
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pi = PendingIntent.getActivity(context, 3, viewIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val actionIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val actionPi = PendingIntent.getActivity(context, 4, actionIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = glassNotification(
                context, CHANNEL_UPDATES,
                context.getString(R.string.notif_update_title),
                context.getString(R.string.notif_update_text, version),
                pi, actionPi, context.getString(R.string.update_download_apk), R.drawable.ic_notification
            )
            nm.notify(2003, notification)
        } catch (_: Exception) {
        }
    }
}
