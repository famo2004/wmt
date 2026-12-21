package com.famo2004.hampardeh.util

import java.net.URI
import java.util.Locale

/** Pure music-room queue data. Mirrors shared/wmt-core.js (rev, single-writer sequencer, fingerprint match). */
data class MusicTrackModel(
    val id: String,
    val kind: String = "url",
    val title: String = "موزیک",
    val artist: String = "",
    val url: String = "",
    val uploader: String = "",
    val durMs: Long = 0L,
    val fpName: String = "",
    val fpSize: Long = 0L,
    val fpDurMs: Long = 0L,
    val coverB64: String = ""
)

data class MusicQueueState(
    val rev: Int = 0,
    val tracks: List<MusicTrackModel> = emptyList(),
    val cur: String = "",
    val repeat: Int = 0
)

data class MusicQueueResult(
    val ok: Boolean,
    val state: MusicQueueState,
    val nackReason: String? = null,
    val pause: Boolean = false,
    val reason: String = ""
)

object MusicQueue {
    const val MAX_TRACKS = 10
    const val MAX_URL = 2048
    const val MAX_LYRICS = 60000
    const val MAX_TITLE = 120
    const val MAX_ARTIST = 80
    const val MAX_COVER_B64 = 16000
    val KINDS = setOf("url", "both", "up")

    private fun clean(value: String?, max: Int): String =
        (value ?: "").replace(Regex("[\\u0000-\\u001f\\u007f]+"), " ").trim().take(max)

    fun normalizeFpName(name: String?): String {
        var raw = (name ?: "").trim().replace('\\', '/').substringAfterLast('/')
        raw = raw.replace(Regex("\\.[A-Za-z0-9]{1,8}$"), "")
        return raw.lowercase(Locale.ROOT).replace(Regex("[\\s_.\\-]+"), " ").trim().take(MAX_TITLE)
    }

    fun sameFingerprint(nameA: String, sizeA: Long, durA: Long, nameB: String, sizeB: Long, durB: Long): Boolean {
        if (nameA.isBlank() || nameA != nameB || sizeA <= 0L || sizeA != sizeB) return false
        if (durA > 0L && durB > 0L) return kotlin.math.abs(durA - durB) <= 1500L
        return true
    }

    /** Returns a canonical http(s) URL, or null. Web rooms reject http (upgrade required). */
    fun validateLink(raw: String?, web: Boolean = false): String? {
        val text = (raw ?: "").trim()
        if (text.isEmpty() || text.length > MAX_URL) return null
        return try {
            val uri = URI(text)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (uri.host.isNullOrBlank()) return null
            if (web && scheme == "http") return null
            uri.toASCIIString()
        } catch (_: Exception) {
            null
        }
    }

    fun sanitizeTrack(raw: MusicTrackModel, web: Boolean = false): MusicTrackModel? {
        val id = clean(raw.id, 40)
        if (id.isEmpty()) return null
        val kind = if (raw.kind in KINDS) raw.kind else "url"
        if (web && kind == "up") return null
        val title = clean(raw.title, MAX_TITLE).ifBlank { "موزیک" }
        val artist = clean(raw.artist, MAX_ARTIST)
        val uploader = clean(raw.uploader, 60)
        var url = ""
        var fpName = ""
        var fpSize = 0L
        var fpDur = 0L
        var dur = raw.durMs.coerceAtLeast(0L)
        when (kind) {
            "url" -> url = validateLink(raw.url, web) ?: return null
            "up" -> url = validateLink(raw.url, web) ?: return null
            else -> {
                fpName = normalizeFpName(raw.fpName.ifBlank { raw.title })
                fpSize = raw.fpSize.coerceAtLeast(0L)
                fpDur = raw.fpDurMs.coerceAtLeast(0L)
                if (fpName.isEmpty() || fpSize <= 0L) return null
                if (dur <= 0L) dur = fpDur
            }
        }
        return MusicTrackModel(
            id, kind, title, artist, url, uploader, dur, fpName, fpSize, fpDur,
            if (raw.coverB64.length <= MAX_COVER_B64) raw.coverB64 else ""
        )
    }

    fun sanitizeLyrics(raw: String): String {
        var text = raw.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n')
        text = text.replace(Regex("[ \\t]+\\n"), "\n").replace(Regex("\\n{3,}"), "\n\n").trim()
        return text.take(MAX_LYRICS)
    }

    private fun sameTrack(a: MusicTrackModel, b: MusicTrackModel): Boolean =
        if (a.kind == "both" && b.kind == "both") sameFingerprint(a.fpName, a.fpSize, a.fpDurMs, b.fpName, b.fpSize, b.fpDurMs)
        else a.kind == b.kind && a.url == b.url

    private fun nack(state: MusicQueueState, reason: String) =
        MusicQueueResult(false, state, nackReason = reason)

    /**
     * Single-writer queue reducer. [baseRev] is the revision the caller observed (null for local ops).
     * Returns a new immutable state; revision increases once per accepted request.
     */
    fun reduce(
        stateIn: MusicQueueState,
        op: String,
        reqId: String = "",
        baseRev: Int? = null,
        tracks: List<MusicTrackModel> = emptyList(),
        ids: List<String> = emptyList(),
        cur: String = "",
        repeat: Int = 0,
        by: String = "",
        seenReqIds: Set<String> = emptySet(),
        isMaster: Boolean = true,
        web: Boolean = false
    ): MusicQueueResult {
        val base = MusicQueueState(
            rev = stateIn.rev.coerceAtLeast(0),
            tracks = stateIn.tracks.mapNotNull { sanitizeTrack(it, web = false) }.take(MAX_TRACKS),
            cur = clean(stateIn.cur, 40),
            repeat = if (stateIn.repeat in 0..2) stateIn.repeat else 0
        )
        if (!isMaster) return nack(base, "not_master")
        if (reqId.isNotEmpty() && reqId in seenReqIds) return nack(base, "duplicate")
        if (baseRev != null && baseRev != base.rev) return nack(base, "stale")
        var next = base
        var pause = false
        var reason = op
        when (op) {
            "add" -> {
                if (tracks.isEmpty()) return nack(base, "invalid")
                val cleaned = tracks.take(MAX_TRACKS).map { sanitizeTrack(it, web) ?: return nack(base, "invalid") }
                val added = ArrayList<MusicTrackModel>()
                for (t in cleaned) {
                    val tt = if (t.uploader.isBlank()) t.copy(uploader = clean(by, 60)) else t
                    if (next.tracks.any { it.id == tt.id || sameTrack(it, tt) }) continue
                    added.add(tt)
                }
                if (added.isEmpty()) return nack(base, "duplicate")
                if (next.tracks.size + added.size > MAX_TRACKS) return nack(base, "full")
                val newTracks = next.tracks + added
                val requestedCur = clean(cur, 40)
                val newCur = when {
                    requestedCur.isNotEmpty() && newTracks.any { it.id == requestedCur } -> requestedCur
                    else -> next.cur.ifBlank { added.first().id }
                }
                next = next.copy(tracks = newTracks, cur = newCur)
            }
            "remove" -> {
                val cleanIds = ids.map { clean(it, 40) }.filter { it.isNotEmpty() }
                if (cleanIds.isEmpty()) return nack(base, "invalid")
                val before = next.tracks
                val after = before.filterNot { it.id in cleanIds }
                if (after.size == before.size) return nack(base, "missing")
                next = next.copy(tracks = after)
                if (base.cur in cleanIds) {
                    if (after.isNotEmpty()) {
                        val oldIdx = before.indexOfFirst { it.id == base.cur }.coerceAtLeast(0)
                        next = next.copy(cur = after[oldIdx.coerceAtMost(after.size - 1)].id)
                    } else next = next.copy(cur = "")
                    pause = true
                    reason = "current_removed"
                }
            }
            "replace_all" -> {
                if (tracks.size > MAX_TRACKS) return nack(base, "full")
                val cleaned = tracks.map { sanitizeTrack(it, web) ?: return nack(base, "invalid") }
                val dedup = cleaned.distinctBy { it.id }
                val newCur = if (dedup.any { it.id == base.cur }) base.cur else (dedup.firstOrNull()?.id ?: "")
                next = next.copy(tracks = dedup, cur = newCur)
                pause = true
                reason = "replaced"
            }
            "set_current" -> {
                val cid = clean(cur, 40)
                if (next.tracks.none { it.id == cid }) return nack(base, "missing")
                next = next.copy(cur = cid)
                reason = "select"
            }
            "set_repeat" -> {
                if (repeat !in 0..2) return nack(base, "invalid")
                next = next.copy(repeat = repeat)
            }
            "noop" -> return MusicQueueResult(true, base, reason = "noop")
            else -> return nack(base, "unsupported")
        }
        next = next.copy(rev = base.rev + 1)
        return MusicQueueResult(true, next, pause = pause, reason = reason)
    }

    fun onTrackEnded(state: MusicQueueState): Pair<String, String> {
        if (state.tracks.isEmpty() || state.cur.isEmpty()) return "stop" to ""
        if (state.repeat == 2) return "replay" to state.cur
        val i = state.tracks.indexOfFirst { it.id == state.cur }
        if (i < 0) return "stop" to ""
        if (i + 1 < state.tracks.size) return "play" to state.tracks[i + 1].id
        if (state.repeat == 1) return "play" to state.tracks.first().id
        return "stop" to ""
    }

    fun step(state: MusicQueueState, delta: Int): String? {
        if (state.tracks.isEmpty()) return null
        val i = state.tracks.indexOfFirst { it.id == state.cur }
        val n = state.tracks.size
        return when {
            i < 0 -> if (delta >= 0) state.tracks.first().id else state.tracks.last().id
            else -> state.tracks[((i + delta) % n + n) % n].id
        }
    }
}
