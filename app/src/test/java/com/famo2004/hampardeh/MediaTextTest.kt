package com.famo2004.hampardeh

import com.famo2004.hampardeh.util.cleanTrackTitle
import com.famo2004.hampardeh.util.normalizeLyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaTextTest {
    @Test
    fun cleansJunkFilenames() {
        assertEquals("Dorcci - EDGEBAR", cleanTrackTitle("01. Dorcci - EDGEBAR.m4a"))
        assertEquals("Etemad Nadarm Bet - Dorcci (320)", cleanTrackTitle("11_-_Etemad_Nadarm_Bet_-_Dorcci_(320).mp3"))
        assertEquals("Unknown title", cleanTrackTitle("-2517147607672479998_1886"))
        assertEquals("Unknown title", cleanTrackTitle("12345.mp3"))
        assertEquals("Song Name", cleanTrackTitle("  Song   Name  .mp3"))
        assertEquals("آهنگ فارسی", cleanTrackTitle("02 - آهنگ فارسی.mp3"))
    }

    @Test
    fun normalizesLyrics() {
        assertEquals("سلام\nدنیای من کتاب", normalizeLyrics("سلام\r\nدنيای من \u0007كتاب"))
    }

    @Test
    fun capsLyricsAt50Kb() {
        val huge = "سلام ".repeat(30000)
        val out = normalizeLyrics(huge)
        assertTrue(out.toByteArray(Charsets.UTF_8).size <= 50 * 1024)
        assertTrue(out.isNotEmpty())
        val ascii = normalizeLyrics("x".repeat(120000))
        assertTrue(ascii.length <= 50 * 1024)
    }
}
