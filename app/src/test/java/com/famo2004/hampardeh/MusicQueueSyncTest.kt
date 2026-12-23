package com.famo2004.hampardeh

import com.famo2004.hampardeh.util.MusicQueue
import com.famo2004.hampardeh.util.MusicQueueState
import com.famo2004.hampardeh.util.MusicTrackModel
import com.famo2004.hampardeh.util.SyncPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicQueueSyncTest {
    private fun url(id: String, raw: String) = MusicTrackModel(id = id, kind = "url", title = id, url = raw)

    @Test fun addLinkIncrementsRevOnceAndDedupes() {
        val r1 = MusicQueue.reduce(MusicQueueState(), "add", "r1", tracks = listOf(url("a", "https://e.com/a.mp3")), by = "u1")
        assertTrue(r1.ok); assertEquals(1, r1.state.rev); assertEquals("a", r1.state.cur)
        val dup = MusicQueue.reduce(r1.state, "add", "r2", tracks = listOf(url("a2", "https://e.com/a.mp3")), by = "u1")
        assertFalse(dup.ok); assertEquals("duplicate", dup.nackReason); assertEquals(1, dup.state.rev)
    }

    @Test fun webRejectsHttpAndAllowsHttps() {
        assertNull(MusicQueue.validateLink("http://e.com/a.mp3", web = true))
        assertEquals("https://e.com/a.mp3", MusicQueue.validateLink("https://e.com/a.mp3", web = true))
        val r = MusicQueue.reduce(MusicQueueState(), "add", "r", tracks = listOf(url("a", "http://e.com/a.mp3")), web = true)
        assertFalse(r.ok); assertEquals("invalid", r.nackReason)
    }

    @Test fun bothTrackFingerprintNormalizedAndDeduped() {
        val a = MusicTrackModel(id = "a", kind = "both", title = "My Song.mp3", fpName = "My  Song.MP3", fpSize = 100, fpDurMs = 5000)
        val r = MusicQueue.reduce(MusicQueueState(), "add", "r", tracks = listOf(a))
        assertTrue(r.ok); assertEquals("my song", r.state.tracks[0].fpName)
        val b = a.copy(id = "b", fpName = "my song")
        val d = MusicQueue.reduce(r.state, "add", "r2", tracks = listOf(b))
        assertFalse(d.ok); assertEquals("duplicate", d.nackReason)
    }

    @Test fun capTenAtomicAndRemoveCurrentPicksNextPause() {
        val ten = (1..10).map { url("t$it", "https://e.com/$it.mp3") }
        val full = MusicQueue.reduce(MusicQueueState(tracks = ten, cur = "t1", rev = 1), "add", "r", tracks = listOf(url("t11", "https://e.com/11.mp3")))
        assertFalse(full.ok); assertEquals("full", full.nackReason)
        val rm = MusicQueue.reduce(MusicQueueState(tracks = ten.take(2), cur = "t1", rev = 3), "remove", "x", ids = listOf("t1"))
        assertTrue(rm.ok); assertTrue(rm.pause); assertEquals("t2", rm.state.cur); assertEquals("current_removed", rm.reason); assertEquals(4, rm.state.rev)
    }

    @Test fun staleDuplicateFollowerRejected() {
        val stale = MusicQueue.reduce(MusicQueueState(rev = 4), "add", "r", baseRev = 3, tracks = listOf(url("a", "https://e.com/a.mp3")))
        assertEquals("stale", stale.nackReason)
        val dup = MusicQueue.reduce(MusicQueueState(rev = 4), "add", "same", tracks = listOf(url("a", "https://e.com/a.mp3")), seenReqIds = setOf("same"))
        assertEquals("duplicate", dup.nackReason)
        val follower = MusicQueue.reduce(MusicQueueState(), "add", "r", tracks = listOf(url("a", "https://e.com/a.mp3")), isMaster = false)
        assertEquals("not_master", follower.nackReason)
    }

    @Test fun repeatAndStepSemantics() {
        val tracks = listOf(url("a", "https://e.com/a.mp3"), url("b", "https://e.com/b.mp3"))
        assertEquals("replay" to "a", MusicQueue.onTrackEnded(MusicQueueState(tracks = tracks, cur = "a", repeat = 2)))
        assertEquals("play" to "a", MusicQueue.onTrackEnded(MusicQueueState(tracks = tracks, cur = "b", repeat = 1)))
        assertEquals("stop" to "", MusicQueue.onTrackEnded(MusicQueueState(tracks = tracks, cur = "b", repeat = 0)))
        assertEquals("a", MusicQueue.step(MusicQueueState(tracks = tracks, cur = "b"), 1))
        assertEquals("b", MusicQueue.step(MusicQueueState(tracks = tracks, cur = "a"), -1))
    }

    @Test fun timestampAndClockOffsetVectors() {
        assertEquals(3500L, SyncPolicy.tickTargetAt(1000L, true, 10000L, 12500L, 0L, 0L))
        assertEquals(5000L, SyncPolicy.tickTargetAt(5000L, false, 10000L, 12500L, 0L, 0L))
        assertEquals(2000L, SyncPolicy.tickTargetAt(2000L, true, 11000L, 10000L, 1000L, 0L))
        assertEquals(2000L, SyncPolicy.tickTargetAt(2000L, true, 9000L, 10000L, -1000L, 0L))
        assertEquals(10000L, SyncPolicy.tickTargetAt(0L, true, 0L, 999999L, 0L, 0L))
        assertEquals(250L, SyncPolicy.estimateClockOffset(1000L, 1500L, 1000L, 1500L))
        assertEquals(3600250L, SyncPolicy.estimateClockOffset(1000L, 3601500L, 1000L, 1500L))
        assertEquals(1060L, SyncPolicy.estimateClockOffset(1000L, 2120L, 1000L, 1120L))
    }

    @Test fun decideSyncVectors() {
        val st = SyncPolicy.decideSync(true, 5000, 5000, ready = true, playWhenReady = false, sinceRemoteSeek = 0, lan = false)
        assertEquals("seek", st.action); assertEquals("state", st.reason)
        assertEquals("drift", SyncPolicy.decideSync(true, 9000, 5000, ready = true, playWhenReady = true, sinceRemoteSeek = 15000, lan = false).reason)
        assertEquals("cooldown", SyncPolicy.decideSync(true, 9000, 5000, ready = true, playWhenReady = true, sinceRemoteSeek = 5000, lan = false).reason)
        val smooth = SyncPolicy.decideSync(true, 7000, 6700, ready = true, playWhenReady = true, sinceRemoteSeek = 5000, lan = true)
        assertEquals("smooth", smooth.reason); assertEquals("rate", smooth.action); assertEquals(1.067f, smooth.rate, 0.001f)
        assertEquals("buffering", SyncPolicy.decideSync(true, 9000, 1000, ready = false, playWhenReady = true, sinceRemoteSeek = 5000, lan = false).reason)
    }
}
