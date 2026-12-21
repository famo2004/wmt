package com.famo2004.hampardeh.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedMusicTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String
)

data class SavedMusicState(
    val tracks: List<SavedMusicTrack>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
    val wasPlaying: Boolean
)

/**
 * Persists the last local-music queue and playback position so closing and reopening the app
 * can continue from the same place instead of starting over.
 */
object MusicPlaybackStore {
    private const val PREFS = "hampardeh_prefs"
    private const val KEY = "music_last_playback_v1"

    fun load(context: Context): SavedMusicState? {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("tracks") ?: return null
            val tracks = ArrayList<SavedMusicTrack>()
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val uri = t.optString("uri").trim()
                if (uri.isEmpty()) continue
                tracks.add(
                    SavedMusicTrack(
                        uri = uri,
                        title = t.optString("title", ""),
                        artist = t.optString("artist", ""),
                        album = t.optString("album", "")
                    )
                )
            }
            if (tracks.isEmpty()) return null
            SavedMusicState(
                tracks = tracks,
                index = o.optInt("index", 0).coerceIn(0, tracks.lastIndex),
                positionMs = o.optLong("positionMs", 0L).coerceAtLeast(0L),
                shuffle = o.optBoolean("shuffle", false),
                repeatMode = o.optInt("repeatMode", 0).coerceIn(0, 2),
                wasPlaying = o.optBoolean("wasPlaying", false)
            )
        }.getOrNull()
    }

    fun save(context: Context, state: SavedMusicState) {
        if (state.tracks.isEmpty()) return
        val arr = JSONArray()
        state.tracks.forEach { t ->
            arr.put(
                JSONObject()
                    .put("uri", t.uri)
                    .put("title", t.title)
                    .put("artist", t.artist)
                    .put("album", t.album)
            )
        }
        val obj = JSONObject()
            .put("tracks", arr)
            .put("index", state.index)
            .put("positionMs", state.positionMs.coerceAtLeast(0L))
            .put("shuffle", state.shuffle)
            .put("repeatMode", state.repeatMode)
            .put("wasPlaying", state.wasPlaying)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, obj.toString()).apply()
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}
