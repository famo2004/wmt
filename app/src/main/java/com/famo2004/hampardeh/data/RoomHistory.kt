package com.famo2004.hampardeh.data

import android.content.Context
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode
import org.json.JSONArray
import org.json.JSONObject

/** One recently visited room so the user can re-enter without typing the code again. */
data class RecentRoom(
    val code: String,
    val mode: String,
    val hostIp: String = "",
    val hostPort: Int = 8765,
    val localCopyUri: String? = null,
    val localCopyName: String? = null,
    val bothLocal: Boolean = false,
    val name: String = "",
    val roomName: String = "",
    val lastUsed: Long = 0L,
    val mediaKind: String = "VIDEO"
) {
    fun title(): String {
        if (roomName.isNotBlank()) return roomName
        return when (mode) {
            WatchMode.ONLINE_HOST.name, WatchMode.ONLINE_GUEST.name -> code
            else -> if (hostIp.isNotBlank()) "$hostIp:$hostPort" else code.ifBlank { "LAN" }
        }
    }

    fun toConfig(displayName: String): WatchConfig {
        val m = runCatching { WatchMode.valueOf(mode) }.getOrDefault(WatchMode.ONLINE_HOST)
        return WatchConfig(
            mode = m,
            roomCode = code,
            hostIp = hostIp,
            hostPort = hostPort,
            localCopyUri = localCopyUri,
            localCopyName = localCopyName,
            bothLocal = bothLocal,
            displayName = displayName,
            mediaKind = runCatching { MediaKind.valueOf(mediaKind) }.getOrDefault(MediaKind.VIDEO)
        )
    }
}

object RoomHistory {
    private const val PREFS = "hampardeh_prefs"
    private const val KEY = "recent_rooms"
    private const val CLOSED_KEY = "closed_rooms"
    private const val MAX = 8

    fun isClosed(context: Context, code: String): Boolean {
        val norm = code.trim().uppercase()
        if (norm.isEmpty()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(CLOSED_KEY, "[]") ?: "[]") }.getOrNull() ?: return false
        for (i in 0 until arr.length()) if (arr.optString(i).equals(norm, ignoreCase = true)) return true
        return false
    }

    fun markClosed(context: Context, code: String) {
        val norm = code.trim().uppercase()
        if (norm.isEmpty()) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(CLOSED_KEY, "[]") ?: "[]") }.getOrNull() ?: JSONArray()
        var found = false
        for (i in 0 until arr.length()) if (arr.optString(i).equals(norm, ignoreCase = true)) found = true
        if (!found) {
            arr.put(norm)
            if (arr.length() > 200) {
                val trimmed = JSONArray()
                for (i in arr.length() - 200 until arr.length()) trimmed.put(arr.optString(i))
                prefs.edit().putString(CLOSED_KEY, trimmed.toString()).apply()
            } else {
                prefs.edit().putString(CLOSED_KEY, arr.toString()).apply()
            }
        }
        // Remove every recent entry of a closed online room.
        val rest = load(context).filterNot { it.code.equals(norm, ignoreCase = true) && (it.mode == WatchMode.ONLINE_HOST.name || it.mode == WatchMode.ONLINE_GUEST.name) }
        save(context, rest)
    }

    fun load(context: Context): List<RecentRoom> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<RecentRoom>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val code = o.optString("code")
                val host = o.optString("hostIp")
                if (code.isBlank() && host.isBlank()) continue
                if ((o.optString("mode") == WatchMode.ONLINE_HOST.name || o.optString("mode") == WatchMode.ONLINE_GUEST.name) && code.isNotBlank() && isClosed(context, code)) continue
                out.add(
                    RecentRoom(
                        code = code,
                        mode = o.optString("mode"),
                        hostIp = host,
                        hostPort = o.optInt("hostPort", 8765),
                        localCopyUri = o.optString("localCopyUri").takeIf { it.isNotBlank() && it != "null" },
                        localCopyName = o.optString("localCopyName").takeIf { it.isNotBlank() && it != "null" },
                        bothLocal = o.optBoolean("bothLocal", false),
                        name = o.optString("name"),
                        roomName = o.optString("roomName"),
                        lastUsed = o.optLong("lastUsed", 0L),
                        mediaKind = o.optString("mediaKind", "VIDEO").ifBlank { "VIDEO" }
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun sameRoom(a: RecentRoom, b: RecentRoom): Boolean =
        a.code == b.code && a.mode == b.mode && a.hostIp == b.hostIp && a.bothLocal == b.bothLocal &&
            a.mediaKind == b.mediaKind

    fun remember(context: Context, cfg: WatchConfig) {
        val list = load(context).toMutableList()
        val probe = RecentRoom(
            code = cfg.roomCode, mode = cfg.mode.name, hostIp = cfg.hostIp, hostPort = cfg.hostPort,
            bothLocal = cfg.bothLocal, mediaKind = cfg.mediaKind.name
        )
        val oldName = list.firstOrNull { sameRoom(it, probe) }?.roomName.orEmpty()
        val entry = RecentRoom(
            code = cfg.roomCode,
            mode = cfg.mode.name,
            hostIp = cfg.hostIp,
            hostPort = cfg.hostPort,
            localCopyUri = cfg.localCopyUri,
            localCopyName = cfg.localCopyName,
            bothLocal = cfg.bothLocal,
            name = cfg.displayName,
            roomName = oldName,
            lastUsed = System.currentTimeMillis(),
            mediaKind = cfg.mediaKind.name
        )
        list.removeAll { sameRoom(it, entry) }
        list.add(0, entry)
        while (list.size > MAX) list.removeAt(list.size - 1)
        save(context, list)
    }

    fun setRoomName(context: Context, entry: RecentRoom, roomName: String) {
        val clean = roomName.trim().take(40)
        val list = load(context).map { if (sameRoom(it, entry)) it.copy(roomName = clean) else it }
        save(context, list)
    }

    fun remove(context: Context, entry: RecentRoom) {
        val list = load(context).filterNot { sameRoom(it, entry) }
        save(context, list)
    }

    private fun save(context: Context, list: List<RecentRoom>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject()
                    .put("code", r.code)
                    .put("mode", r.mode)
                    .put("hostIp", r.hostIp)
                    .put("hostPort", r.hostPort)
                    .put("localCopyUri", r.localCopyUri ?: JSONObject.NULL)
                    .put("localCopyName", r.localCopyName ?: JSONObject.NULL)
                    .put("bothLocal", r.bothLocal)
                    .put("name", r.name)
                    .put("roomName", r.roomName)
                    .put("lastUsed", r.lastUsed)
                    .put("mediaKind", r.mediaKind)
            )
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }
}
