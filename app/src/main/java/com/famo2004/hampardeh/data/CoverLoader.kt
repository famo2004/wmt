package com.famo2004.hampardeh.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream

/** Album cover cache: embedded art -> MediaStore thumbnail -> disk JPEG cache (<= 512 px). */
object CoverLoader {
    private val memory = LruCache<String, Bitmap>(80)

    private fun keyHash(key: String): String = Integer.toHexString(key.hashCode()) + "_" + key.length

    fun load(context: Context, uri: Uri, key: String, maxPx: Int = 512): Bitmap? {
        memory.get(key)?.let { return it }
        val dir = File(context.applicationContext.filesDir, "covers").apply { mkdirs() }
        val file = File(dir, keyHash(key) + ".jpg")
        if (file.exists()) {
            val disk = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (disk != null) {
                memory.put(key, disk)
                return disk
            }
        }
        var bmp: Bitmap? = null
        runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                if (uri.scheme == "content") mmr.setDataSource(context.applicationContext, uri)
                else mmr.setDataSource(uri.path ?: return@runCatching)
                val bytes = mmr.embeddedPicture
                if (bytes != null && bytes.isNotEmpty()) bmp = decodeSampled(bytes, maxPx)
            } finally {
                runCatching { mmr.release() }
            }
        }
        if (bmp == null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= 29) {
                    bmp = context.applicationContext.contentResolver.loadThumbnail(uri, android.util.Size(maxPx, maxPx), null)
                }
            }
        }
        val result = bmp ?: return null
        val scaled = scaleToMax(result, maxPx)
        runCatching { FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) } }
        memory.put(key, scaled)
        return scaled
    }

    private fun decodeSampled(bytes: ByteArray, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / sample > maxPx * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun scaleToMax(b: Bitmap, max: Int): Bitmap {
        val largest = maxOf(b.width, b.height)
        if (largest <= max || largest <= 0) return b
        val ratio = max.toFloat() / largest
        return Bitmap.createScaledBitmap(
            b,
            (b.width * ratio).toInt().coerceAtLeast(1),
            (b.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
