package com.famo2004.hampardeh.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class UserPlaylist(
    val id: String,
    val name: String,
    val coverPath: String? = null,
    val uris: List<String> = emptyList()
)

data class TrackOverride(
    val uri: String,
    val title: String? = null,
    val artist: String? = null,
    val coverPath: String? = null
)

private fun coversDir(context: Context): File =
    File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }

/** Copy a user-picked cover image URI into private persistent storage and return its path. */
fun savePersistentCover(context: Context, uri: Uri, tag: String): String? = runCatching {
    val clean = sha256Short(tag)
    val dest = File(coversDir(context), "cover_${clean}_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    dest.absolutePath
}.getOrNull()

fun sha256Short(text: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
    return bytes.take(10).joinToString("") { "%02x".format(it) }
}

/** Persistent playlists with optional user-selected cover images (for music and video). */
object MediaPlaylistStore {
    private const val PREFS = "hampardeh_prefs"

    private fun key(kind: String) = "user_playlists_$kind"

    fun load(context: Context, kind: String): List<UserPlaylist> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(kind), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<UserPlaylist>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isBlank()) continue
                val name = o.optString("name")
                if (name.isBlank()) continue
                val cover = o.optString("cover").takeIf { it.isNotBlank() && File(it).exists() }
                val urisArr = o.optJSONArray("uris") ?: JSONArray()
                val uris = mutableListOf<String>()
                for (j in 0 until urisArr.length()) {
                    val u = urisArr.optString(j)
                    if (u.isNotBlank()) uris.add(u)
                }
                list.add(UserPlaylist(id, name, cover, uris))
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun save(context: Context, kind: String, list: List<UserPlaylist>) {
        val arr = JSONArray()
        list.forEach { p ->
            val uArr = JSONArray()
            p.uris.forEach { uArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("cover", p.coverPath ?: "")
                    .put("uris", uArr)
            )
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key(kind), arr.toString()).apply()
    }

    fun create(context: Context, kind: String, name: String, coverUri: Uri?): UserPlaylist {
        val id = UUID.randomUUID().toString()
        val coverPath = coverUri?.let { savePersistentCover(context, it, id) }
        val item = UserPlaylist(id, name.trim(), coverPath, emptyList())
        save(context, kind, listOf(item) + load(context, kind))
        return item
    }

    fun delete(context: Context, kind: String, id: String) {
        val list = load(context, kind)
        list.firstOrNull { it.id == id }?.coverPath?.let { runCatching { File(it).delete() } }
        save(context, kind, list.filterNot { it.id == id })
    }

    fun rename(context: Context, kind: String, id: String, newName: String) {
        val list = load(context, kind).map {
            if (it.id == id) it.copy(name = newName.trim().ifBlank { it.name }) else it
        }
        save(context, kind, list)
    }

    fun addTrack(context: Context, kind: String, playlistId: String, uri: String) {
        val list = load(context, kind).map { p ->
            if (p.id == playlistId && uri !in p.uris) p.copy(uris = p.uris + uri) else p
        }
        save(context, kind, list)
    }

    fun removeTrack(context: Context, kind: String, playlistId: String, uri: String) {
        val list = load(context, kind).map { p ->
            if (p.id == playlistId) p.copy(uris = p.uris.filterNot { it == uri }) else p
        }
        save(context, kind, list)
    }

    fun findOrCreateByName(context: Context, kind: String, name: String): UserPlaylist {
        val clean = name.trim()
        val existing = load(context, kind).firstOrNull { it.name.equals(clean, ignoreCase = true) }
        return existing ?: create(context, kind, clean, null)
    }
}

/** Persistent metadata overrides (title, artist, custom cover) for any song or video URI. */
object TrackMetaStore {
    private const val PREFS = "hampardeh_prefs"
    private const val KEY = "track_meta_overrides"

    fun loadAll(context: Context): Map<String, TrackOverride> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, TrackOverride>()
            obj.keys().forEach { k ->
                val o = obj.optJSONObject(k) ?: return@forEach
                val cover = o.optString("c").takeIf { it.isNotBlank() && File(it).exists() }
                out[k] = TrackOverride(
                    uri = k,
                    title = o.optString("t").takeIf { it.isNotBlank() },
                    artist = o.optString("a").takeIf { it.isNotBlank() },
                    coverPath = cover
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun saveAll(context: Context, map: Map<String, TrackOverride>) {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            obj.put(
                k,
                JSONObject()
                    .put("t", v.title ?: "")
                    .put("a", v.artist ?: "")
                    .put("c", v.coverPath ?: "")
            )
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, obj.toString()).apply()
    }

    fun get(context: Context, uri: String): TrackOverride? = loadAll(context)[uri]

    fun update(context: Context, uri: String, title: String? = null, artist: String? = null, coverUri: Uri? = null) {
        val map = loadAll(context).toMutableMap()
        val prev = map[uri]
        val newCover = if (coverUri != null) savePersistentCover(context, coverUri, uri) else prev?.coverPath
        map[uri] = TrackOverride(
            uri = uri,
            title = title?.trim()?.takeIf { it.isNotBlank() } ?: prev?.title,
            artist = artist?.trim()?.takeIf { it.isNotBlank() } ?: prev?.artist,
            coverPath = newCover
        )
        saveAll(context, map)
    }

    fun rename(context: Context, uri: String, newTitle: String) {
        val map = loadAll(context).toMutableMap()
        val prev = map[uri]
        map[uri] = TrackOverride(uri, newTitle.trim().takeIf { it.isNotBlank() }, prev?.artist, prev?.coverPath)
        saveAll(context, map)
    }
}

/** Persistent search history per media tab ("music" or "video"). */
object SearchHistoryStore {
    private const val PREFS = "hampardeh_prefs"
    private const val MAX = 20

    private fun key(kind: String) = "search_history_$kind"

    fun load(context: Context, kind: String): List<String> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(kind), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, kind: String, query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + load(context, kind).filterNot { it.equals(clean, ignoreCase = true) }).take(MAX)
        save(context, kind, next)
    }

    fun remove(context: Context, kind: String, query: String) {
        save(context, kind, load(context, kind).filterNot { it == query })
    }

    fun clear(context: Context, kind: String) {
        save(context, kind, emptyList())
    }

    private fun save(context: Context, kind: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key(kind), arr.toString()).apply()
    }
}

/**
 * Permanent lyrics store: writes to public Documents/WMT/Lyrics via MediaStore (survives app uninstall)
 * and mirrors to internal filesDir/lyrics for fast offline lookup.
 */
object LyricsStore {
    private const val SUBDIR = "WMT/Lyrics"

    private fun fileName(trackKey: String): String = "lyric_${sha256Short(trackKey)}.txt"

    private fun internalFile(context: Context, trackKey: String): File {
        val dir = File(context.filesDir, "lyrics").apply { if (!exists()) mkdirs() }
        return File(dir, fileName(trackKey))
    }

    fun load(context: Context, trackKey: String): String? {
        val local = internalFile(context, trackKey)
        if (local.exists()) {
            val txt = runCatching { local.readText(Charsets.UTF_8) }.getOrNull()
            if (!txt.isNullOrBlank()) return txt
        }
        // Fallback: look up public Documents/WMT/Lyrics (persists across reinstall).
        return runCatching {
            val name = fileName(trackKey)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val proj = arrayOf(MediaStore.MediaColumns._ID)
                val sel = "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
                val args = arrayOf(name, "%$SUBDIR%")
                resolver.query(MediaStore.Files.getContentUri("external"), proj, sel, args, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val id = c.getLong(0)
                        val uri = Uri.withAppendedPath(MediaStore.Files.getContentUri("external"), id.toString())
                        val text = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        if (!text.isNullOrBlank()) {
                            runCatching { local.writeText(text, Charsets.UTF_8) }
                            return@runCatching text
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val pub = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "$SUBDIR/$name")
                if (pub.exists()) return@runCatching pub.readText(Charsets.UTF_8)
            }
            null
        }.getOrNull()
    }

    fun savePermanent(context: Context, trackKey: String, lyrics: String): Boolean {
        val clean = lyrics.trim()
        val local = internalFile(context, trackKey)
        if (clean.isEmpty()) {
            runCatching { local.delete() }
            return false
        }
        val internalOk = runCatching { local.writeText(clean, Charsets.UTF_8) }.isSuccess
        // Also persist to public Documents/WMT/Lyrics so uninstalling the app does not delete lyrics.
        val publicOk = runCatching {
            val name = fileName(trackKey)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val sel = "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
                val args = arrayOf(name, "%$SUBDIR%")
                resolver.query(MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.MediaColumns._ID), sel, args, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val existing = Uri.withAppendedPath(MediaStore.Files.getContentUri("external"), c.getLong(0).toString())
                        resolver.openOutputStream(existing, "wt")?.use { it.write(clean.toByteArray(Charsets.UTF_8)) }
                        return@runCatching true
                    }
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/$SUBDIR")
                }
                val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { it.write(clean.toByteArray(Charsets.UTF_8)) }
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), SUBDIR).apply { if (!exists()) mkdirs() }
                File(dir, name).writeText(clean, Charsets.UTF_8)
                true
            }
        }.getOrDefault(false)
        return internalOk || publicOk
    }
}
