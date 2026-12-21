package com.famo2004.hampardeh.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** User-created folders for local videos and music (stored as URI lists in prefs). */
object MediaFolders {
    private const val PREFS = "hampardeh_prefs"
    private const val KEY = "wmt_folders"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun root(context: Context): JSONObject =
        runCatching { JSONObject(prefs(context).getString(KEY, "{}") ?: "{}") }.getOrDefault(JSONObject())

    private fun save(context: Context, root: JSONObject) {
        prefs(context).edit().putString(KEY, root.toString()).apply()
    }

    private fun kindObj(root: JSONObject, kind: String): JSONObject =
        root.optJSONObject(kind) ?: JSONObject()

    fun createFolder(context: Context, kind: String, name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        val root = root(context)
        val obj = kindObj(root, kind)
        if (!obj.has(clean)) obj.put(clean, JSONArray())
        root.put(kind, obj)
        save(context, root)
    }

    fun folders(context: Context, kind: String): List<String> {
        val obj = kindObj(root(context), kind)
        return obj.keys().asSequence().filter { it.isNotBlank() }.sortedBy { it.lowercase() }.toList()
    }

    fun itemsIn(context: Context, kind: String, folder: String): Set<String> {
        val arr = kindObj(root(context), kind).optJSONArray(folder) ?: return emptySet()
        val out = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i)
            if (v.isNotBlank()) out.add(v)
        }
        return out
    }

    fun folderOf(context: Context, kind: String, uri: String): String? {
        val obj = kindObj(root(context), kind)
        for (name in obj.keys()) {
            val arr = obj.optJSONArray(name) ?: continue
            for (i in 0 until arr.length()) if (arr.optString(i) == uri) return name
        }
        return null
    }

    fun assign(context: Context, kind: String, uris: Collection<String>, folder: String) {
        val clean = folder.trim().take(40)
        if (clean.isEmpty() || uris.isEmpty()) return
        val root = root(context)
        val obj = kindObj(root, kind)
        val wanted = uris.toSet()
        // Remove selected URIs from every existing folder first.
        val names = ArrayList<String>()
        val keysIt = obj.keys()
        while (keysIt.hasNext()) names.add(keysIt.next())
        for (name in names) {
            val arr = obj.optJSONArray(name) ?: continue
            val kept = JSONArray()
            for (i in 0 until arr.length()) {
                val v = arr.optString(i)
                if (v.isNotBlank() && v !in wanted) kept.put(v)
            }
            obj.put(name, kept)
        }
        val target = obj.optJSONArray(clean) ?: JSONArray()
        val existing = LinkedHashSet<String>()
        for (i in 0 until target.length()) existing.add(target.optString(i))
        for (u in uris) if (u.isNotBlank()) existing.add(u)
        val merged = JSONArray()
        existing.forEach { merged.put(it) }
        obj.put(clean, merged)
        root.put(kind, obj)
        save(context, root)
    }

    fun remove(context: Context, kind: String, uris: Collection<String>) {
        if (uris.isEmpty()) return
        val root = root(context)
        val obj = kindObj(root, kind)
        val wanted = uris.toSet()
        val names = ArrayList<String>()
        val keysIt = obj.keys()
        while (keysIt.hasNext()) names.add(keysIt.next())
        for (name in names) {
            val arr = obj.optJSONArray(name) ?: continue
            val kept = JSONArray()
            for (i in 0 until arr.length()) {
                val v = arr.optString(i)
                if (v.isNotBlank() && v !in wanted) kept.put(v)
            }
            if (kept.length() == 0) obj.remove(name) else obj.put(name, kept)
        }
        root.put(kind, obj)
        save(context, root)
    }

    fun renameFolder(context: Context, kind: String, oldName: String, newName: String) {
        val clean = newName.trim().take(40)
        if (clean.isEmpty() || clean == oldName) return
        val root = root(context)
        val obj = kindObj(root, kind)
        val moved = obj.optJSONArray(oldName) ?: return
        val existing = obj.optJSONArray(clean) ?: JSONArray()
        val set = LinkedHashSet<String>()
        for (i in 0 until existing.length()) set.add(existing.optString(i))
        for (i in 0 until moved.length()) set.add(moved.optString(i))
        val merged = JSONArray()
        set.forEach { merged.put(it) }
        obj.remove(oldName)
        obj.put(clean, merged)
        root.put(kind, obj)
        save(context, root)
    }

    fun deleteFolder(context: Context, kind: String, name: String) {
        val root = root(context)
        val obj = kindObj(root, kind)
        obj.remove(name)
        root.put(kind, obj)
        save(context, root)
    }
}

/** Last playback position and completion for local videos (per URI). */
object VideoProgressStore {
    data class Progress(val posMs: Long, val durMs: Long) {
        val fraction: Float
            get() = if (durMs > 0L) (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f) else 0f
        val completed: Boolean
            get() = durMs > 0L && (posMs >= durMs - 3000L || fraction >= 0.95f)
    }

    private const val PREFS = "hampardeh_prefs"
    private const val KEY = "wmt_video_progress"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun root(context: Context): JSONObject =
        runCatching { JSONObject(prefs(context).getString(KEY, "{}") ?: "{}") }.getOrDefault(JSONObject())

    fun get(context: Context, uri: String): Progress? {
        val o = root(context).optJSONObject(uri) ?: return null
        val dur = o.optLong("d", 0L)
        val pos = o.optLong("p", 0L)
        if (dur <= 0L && pos <= 0L) return null
        return Progress(pos, dur)
    }

    fun save(context: Context, uri: String, posMs: Long, durMs: Long, immediate: Boolean = false) {
        if (uri.isBlank() || durMs <= 0L) return
        val obj = root(context)
        obj.put(uri, JSONObject().put("p", posMs.coerceAtLeast(0L)).put("d", durMs))
        val edit = prefs(context).edit().putString(KEY, obj.toString())
        if (immediate) edit.commit() else edit.apply()
    }

    fun reset(context: Context, uri: String) {
        val obj = root(context)
        obj.remove(uri)
        prefs(context).edit().putString(KEY, obj.toString()).apply()
    }
}
