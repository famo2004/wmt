package com.famo2004.hampardeh.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class DeviceMedia(
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val size: Long,
    val mime: String,
    val bucket: String = "",
    val dateAdded: Long = 0L,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumId: Long = 0L
)

/** Lists videos or audio files stored on the phone through MediaStore (with tags for music). */
object DeviceMediaStore {
    fun listVideos(context: Context, limit: Int = 500): List<DeviceMedia> = query(
        context = context,
        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        fallbackMime = "video/mp4",
        limit = limit,
        audio = false
    )

    fun listAudio(context: Context, limit: Int = 1000): List<DeviceMedia> = query(
        context = context,
        collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        fallbackMime = "audio/mpeg",
        limit = limit,
        audio = true
    )

    private fun query(context: Context, collection: Uri, fallbackMime: String, limit: Int, audio: Boolean): List<DeviceMedia> {
        val out = ArrayList<DeviceMedia>()
        val base = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.MediaColumns.DATE_ADDED
        )
        if (audio) {
            base.add(MediaStore.Audio.Media.TITLE)
            base.add(MediaStore.Audio.Media.ARTIST)
            base.add(MediaStore.Audio.Media.ALBUM)
            base.add(MediaStore.Audio.Media.ALBUM_ID)
        }
        val projection = base.toTypedArray()
        val sort = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        runCatching {
            context.applicationContext.contentResolver.query(collection, projection, null, null, sort)?.use { c ->
                val idIdx = c.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val mimeIdx = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val durIdx = c.getColumnIndex(MediaStore.MediaColumns.DURATION)
                val bucketIdx = runCatching { c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) }.getOrDefault(-1)
                val dateIdx = runCatching { c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED) }.getOrDefault(-1)
                val titleIdx = if (audio) runCatching { c.getColumnIndex(MediaStore.Audio.Media.TITLE) }.getOrDefault(-1) else -1
                val artistIdx = if (audio) runCatching { c.getColumnIndex(MediaStore.Audio.Media.ARTIST) }.getOrDefault(-1) else -1
                val albumIdx = if (audio) runCatching { c.getColumnIndex(MediaStore.Audio.Media.ALBUM) }.getOrDefault(-1) else -1
                val albumIdIdx = if (audio) runCatching { c.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID) }.getOrDefault(-1) else -1
                while (c.moveToNext() && out.size < limit) {
                    if (idIdx < 0) continue
                    val id = c.getLong(idIdx)
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else null
                    if (name.isNullOrBlank()) continue
                    val size = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
                    if (size <= 0L) continue
                    val mime = if (mimeIdx >= 0) c.getString(mimeIdx) ?: fallbackMime else fallbackMime
                    val dur = if (durIdx >= 0) c.getLong(durIdx) else 0L
                    val bucket = if (bucketIdx >= 0) c.getString(bucketIdx) ?: "" else ""
                    val date = if (dateIdx >= 0) c.getLong(dateIdx) else 0L
                    val title = if (titleIdx >= 0) c.getString(titleIdx) ?: "" else ""
                    val artist = if (artistIdx >= 0) c.getString(artistIdx) ?: "" else ""
                    val album = if (albumIdx >= 0) c.getString(albumIdx) ?: "" else ""
                    val albumId = if (albumIdIdx >= 0) c.getLong(albumIdIdx) else 0L
                    val uri = ContentUris.withAppendedId(collection, id)
                    out.add(
                        DeviceMedia(
                            uri = uri,
                            name = name,
                            durationMs = dur,
                            size = size,
                            mime = mime,
                            bucket = bucket.trim('/').ifBlank { "Media" },
                            dateAdded = date,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId
                        )
                    )
                }
            }
        }
        return out
    }
}
