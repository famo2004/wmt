package com.famo2004.hampardeh.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject

data class AddedAudio(
    val uri: String,
    val name: String,
    val size: Long,
    val durationMs: Long,
    val artist: String,
    val dateAdded: Long
)

/** Music-room Round 3: local "Add music" stores persistable URIs only — never copies or uploads files. */
object AddedAudioStore {
    private const val PREFS = "wmt_added_audio"
    private const val KEY = "items"

    fun list(context: Context): List<AddedAudio> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val uri = o.optString("uri")
                if (uri.isBlank()) null else AddedAudio(
                    uri, o.optString("name"), o.optLong("size"), o.optLong("durationMs"),
                    o.optString("artist"), o.optLong("dateAdded")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addAll(context: Context, uris: List<Uri>): Int {
        val existing = list(context).toMutableList()
        val known = existing.map { it.uri }.toMutableSet()
        var added = 0
        for (uri in uris) {
            val s = uri.toString()
            if (s in known) continue
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            var name = uri.lastPathSegment ?: "music.mp3"
            var size = 0L
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val si = c.getColumnIndex(OpenableColumns.SIZE)
                        if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                        if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                    }
                }
            }
            var dur = 0L
            var artist = ""
            runCatching {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, uri)
                    dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: ""
                    if (artist.equals("<unknown>", true)) artist = ""
                } finally { runCatching { mmr.release() } }
            }
            if (size <= 0L && dur <= 0L) continue
            existing.add(AddedAudio(s, name, size, dur, artist, System.currentTimeMillis()))
            known.add(s)
            added++
        }
        val arr = JSONArray()
        existing.forEach { a ->
            arr.put(JSONObject().put("uri", a.uri).put("name", a.name).put("size", a.size)
                .put("durationMs", a.durationMs).put("artist", a.artist).put("dateAdded", a.dateAdded))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
        return added
    }

    fun remove(context: Context, uri: String) {
        val remaining = list(context).filterNot { it.uri == uri }
        val arr = JSONArray()
        remaining.forEach { a -> arr.put(JSONObject().put("uri", a.uri).put("name", a.name).put("size", a.size).put("durationMs", a.durationMs).put("artist", a.artist).put("dateAdded", a.dateAdded)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}
