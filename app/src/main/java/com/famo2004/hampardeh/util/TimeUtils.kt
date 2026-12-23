package com.famo2004.hampardeh.util

import kotlin.math.abs

/** Parses "SS", "MM:SS" or "HH:MM:SS" (Persian/Arabic digits accepted) into milliseconds. */
fun parseTimestampToMs(input: String): Long? {
    val normalized = buildString {
        for (ch in input.trim()) {
            append(
                when (ch) {
                    in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                    in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                    else -> ch
                }
            )
        }
    }.trim()
    if (normalized.isEmpty()) return null
    val parts = normalized.split(":")
    if (parts.size > 3) return null
    val nums = ArrayList<Long>(parts.size)
    for (p in parts) {
        val v = p.trim().toLongOrNull() ?: return null
        if (v < 0) return null
        nums.add(v)
    }
    return when (nums.size) {
        1 -> nums[0] * 1000L
        2 -> if (nums[1] in 0..59) (nums[0] * 60L + nums[1]) * 1000L else null
        3 -> if (nums[1] in 0..59 && nums[2] in 0..59) {
            (nums[0] * 3600L + nums[1] * 60L + nums[2]) * 1000L
        } else {
            null
        }
        else -> null
    }
}

fun formatTimeMs(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }
}

/** Pure decision helpers for the shared playback clock so they can be unit tested on the JVM. */
object SyncPolicy {
    const val MAX_PARTICIPANTS = 8
    const val PEER_TIMEOUT_MS = 9000L
    const val HEARTBEAT_MS = 1800L
    const val TICK_MS = 1000L
    const val DRIFT_COOLDOWN_MS = 1200L

    /** The participant with the smallest client id keeps the room clock. */
    fun masterId(selfId: String, peerIds: Collection<String>): String =
        (listOf(selfId) + peerIds).filter { it.isNotEmpty() }.minOrNull() ?: selfId

    fun tickTarget(hostPos: Long, playing: Boolean, latencyMs: Long): Long {
        val base = hostPos.coerceAtLeast(0L)
        return if (playing) base + latencyMs else base
    }

    fun driftThreshold(playing: Boolean, lan: Boolean): Long =
        if (playing) {
            if (lan) 160L else 400L
        } else {
            260L
        }


    /** Estimate remoteClock - localClock from a hello/time ping-pong. */
    fun estimateClockOffset(sentLocalMs: Long, remoteTs: Long, echoTs: Long, recvLocalMs: Long): Long {
        val rtt = (recvLocalMs - sentLocalMs).coerceAtLeast(0L)
        val localAtRemote = echoTs + rtt / 2
        return remoteTs - localAtRemote
    }

    /** Timestamped tick: elapsed is measured from the master's event time converted to local clock. */
    fun tickTargetAt(pos: Long, playing: Boolean, at: Long, now: Long, clockOffsetMs: Long, latencyMs: Long = 0L): Long {
        val base = pos.coerceAtLeast(0L)
        if (!playing) return base
        var elapsed = now - (at - clockOffsetMs)
        if (elapsed < 0L) elapsed = 0L
        if (elapsed > 10_000L) elapsed = 10_000L
        return base + elapsed + latencyMs.coerceAtLeast(0L)
    }

    data class SyncDecision(val action: String, val target: Long, val rate: Float, val reason: String)

    /** Shared decision table (mirrors shared/wmt-core.js decideSync and docs/sync-vectors.json). */
    fun decideSync(
        playing: Boolean,
        target: Long,
        current: Long,
        ready: Boolean,
        playWhenReady: Boolean,
        sinceRemoteSeek: Long,
        lan: Boolean
    ): SyncDecision {
        val t = target.coerceAtLeast(0L)
        if (playWhenReady != playing) return SyncDecision("seek", t, 1f, "state")
        if (!playing || !ready) return SyncDecision("none", t, 1f, if (ready) "paused" else "buffering")
        val diff = t - current.coerceAtLeast(0L)
        val absDiff = abs(diff)
        // Online guests can lag behind while their connection buffers; seeking every second
        // reconnects the stream and causes cuts. Use slow speed correction and seek only on big drift.
        val seekThreshold = if (lan) 700L else 3500L
        val seekCooldown = if (lan) 2500L else 12000L
        val rateStart = if (lan) 80L else 300L
        if (absDiff > seekThreshold) {
            return if (sinceRemoteSeek > seekCooldown) SyncDecision("seek", t, 1f, "drift")
            else SyncDecision("none", t, 1f, "cooldown")
        }
        if (absDiff > rateStart) {
            val rate = (1f + diff / 4500f).coerceIn(0.92f, 1.08f)
            return SyncDecision("rate", t, rate, "smooth")
        }
        return SyncDecision("none", t, 1f, "close")
    }

    fun shouldCorrectDrift(
        currentPos: Long,
        target: Long,
        playing: Boolean,
        lan: Boolean,
        playbackReady: Boolean,
        msSinceLastRemoteSeek: Long
    ): Boolean =
        playbackReady &&
            msSinceLastRemoteSeek > DRIFT_COOLDOWN_MS &&
            abs(currentPos - target) > driftThreshold(playing, lan)
}
