package com.famo2004.hampardeh.util

import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleParser {
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val ASS_TAG_REGEX = Regex("""\{\\[^}]*}""")
    private val TS_LINE_REGEX = Regex("""^(\S+)\s*-->\s*(\S+).*$""")

    fun decodeBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        runCatching {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            return decoder.decode(ByteBuffer.wrap(bytes)).toString()
        }
        runCatching {
            return String(bytes, Charset.forName("windows-1256"))
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun toLatinDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseTimeMs(raw: String): Long? {
        val clean = toLatinDigits(raw).trim().replace(',', '.')
        val parts = clean.split(':')
        if (parts.size < 2 || parts.size > 3) return null
        val h: Long
        val m: Long
        val secPart: String
        if (parts.size == 3) {
            h = parts[0].toLongOrNull() ?: return null
            m = parts[1].toLongOrNull() ?: return null
            secPart = parts[2]
        } else {
            h = 0L
            m = parts[0].toLongOrNull() ?: return null
            secPart = parts[1]
        }
        val dot = secPart.indexOf('.')
        val sec: Long
        val ms: Long
        if (dot >= 0) {
            sec = secPart.substring(0, dot).toLongOrNull() ?: return null
            val fracRaw = secPart.substring(dot + 1)
            val frac3 = (fracRaw + "000").substring(0, 3)
            ms = frac3.toLongOrNull() ?: 0L
        } else {
            sec = secPart.toLongOrNull() ?: return null
            ms = 0L
        }
        return ((h * 3600L) + (m * 60L) + sec) * 1000L + ms
    }

    private fun cleanCueText(raw: String): String {
        return raw
            .replace(Regex("""<\s*br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(ASS_TAG_REGEX, "")
            .replace(HTML_TAG_REGEX, "")
            .replace(Regex("""[ \t]+\n"""), "\n")
            .trim()
    }

    fun parse(raw: String): List<SubtitleCue> {
        val normalized = raw
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        if (normalized.isBlank()) return emptyList()
        val blocks = normalized.split(Regex("""\n{2,}"""))
        val out = ArrayList<SubtitleCue>(blocks.size)
        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val firstUpper = lines.first().trim().uppercase(Locale.ROOT)
            if (firstUpper.startsWith("WEBVTT") || firstUpper.startsWith("NOTE") ||
                firstUpper.startsWith("STYLE") || firstUpper.startsWith("REGION")
            ) {
                continue
            }
            var timeIdx = -1
            for (i in lines.indices) {
                if (lines[i].contains("-->")) {
                    timeIdx = i
                    break
                }
            }
            if (timeIdx < 0) continue
            val m = TS_LINE_REGEX.matchEntire(lines[timeIdx].trim()) ?: continue
            val startMs = parseTimeMs(m.groupValues[1]) ?: continue
            val endMs = parseTimeMs(m.groupValues[2]) ?: continue
            if (endMs <= startMs) continue
            val text = cleanCueText(lines.drop(timeIdx + 1).joinToString("\n"))
            if (text.isEmpty()) continue
            out.add(SubtitleCue(startMs, endMs, text))
        }
        out.sortWith(compareBy<SubtitleCue> { it.startMs }.thenBy { it.endMs })
        return out
    }

    fun findCue(cues: List<SubtitleCue>, timeMs: Long): SubtitleCue? {
        if (cues.isEmpty() || timeMs < 0L) return null
        var lo = 0
        var hi = cues.size - 1
        var candidate = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (cues[mid].startMs <= timeMs) {
                candidate = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        if (candidate < 0) return null
        for (i in candidate downTo (candidate - 16).coerceAtLeast(0)) {
            val c = cues[i]
            if (c.startMs <= timeMs && timeMs <= c.endMs) return c
        }
        return null
    }

    fun findTextAt(cues: List<SubtitleCue>, timeMs: Long): String {
        if (cues.isEmpty() || timeMs < 0L) return ""
        var lo = 0
        var hi = cues.size - 1
        var candidate = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (cues[mid].startMs <= timeMs) {
                candidate = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        if (candidate < 0) return ""
        val active = ArrayList<String>(2)
        for (i in candidate downTo (candidate - 16).coerceAtLeast(0)) {
            val c = cues[i]
            if (c.startMs <= timeMs && timeMs <= c.endMs) {
                if (c.text.isNotEmpty() && c.text !in active) active.add(0, c.text)
            }
        }
        return active.joinToString("\n")
    }

    fun toWebVtt(cues: List<SubtitleCue>, offsetMs: Int): String {
        val sb = StringBuilder(cues.size * 48 + 32)
        sb.append("WEBVTT\n\n")
        for (cue in cues) {
            val rawEnd = cue.endMs - offsetMs.toLong()
            if (rawEnd <= 0L) continue
            val s = (cue.startMs - offsetMs.toLong()).coerceAtLeast(0L)
            val e = rawEnd.coerceAtLeast(s + 200L)
            sb.append(formatVttTime(s)).append(" --> ").append(formatVttTime(e)).append('\n')
            sb.append(cue.text).append("\n\n")
        }
        return sb.toString()
    }

    private fun formatVttTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSec = safe / 1000L
        val millis = (safe % 1000L).toInt()
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", h, m, s, millis)
    }

    fun parseDelaySecondsToMs(input: String): Int? {
        val clean = toLatinDigits(input).trim()
            .replace('−', '-')
            .replace('–', '-')
            .replace('—', '-')
            .replace(',', '.')
            .replace('٫', '.')
            .replace('،', '.')
            .replace('/', '.')
        if (clean.isEmpty() || clean == "-" || clean == "+") return null
        val sec = clean.toDoubleOrNull() ?: return null
        if (!sec.isFinite()) return null
        return (sec * 1000.0).roundToInt().coerceIn(-300_000, 300_000)
    }

    fun formatDelaySeconds(offsetMs: Int): String {
        if (offsetMs == 0) return "0"
        val sec = offsetMs / 1000.0
        val raw = if (abs(offsetMs) % 1000 == 0) {
            String.format(Locale.US, "%d", offsetMs / 1000)
        } else {
            String.format(Locale.US, "%.2f", sec).trimEnd('0').trimEnd('.')
        }
        return raw.ifEmpty { "0" }
    }
}
