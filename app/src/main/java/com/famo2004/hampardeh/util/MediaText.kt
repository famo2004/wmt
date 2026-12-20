package com.famo2004.hampardeh.util

/** Pure text helpers shared by the music library and room lyrics (unit-tested). */
fun cleanTrackTitle(raw: String): String {
    var s = raw.trim().substringBeforeLast('.')
    s = s.replace('_', ' ').replace(Regex("\\s+"), " ")
    s = s.replace(Regex("^\\d{1,4}\\s*[\\.\\-–]\\s*"), "")
    s = s.replace(Regex("^\\d{1,4}\\s+(?=\\p{L})"), "")
    s = s.trim()
    if (s.isEmpty() || s.matches(Regex("^[\\d\\s.\\-()+]+$"))) return "Unknown title"
    return s.take(90)
}

/** Normalize pasted lyrics: Arabic y/k to Persian, strip control chars, cap at 50 KB. */
fun normalizeLyrics(raw: String): String {
    val cleaned = raw
        .replace('\u064A', '\u06CC')
        .replace('\u0643', '\u06A9')
        .replace('\u0640', '\u200D')
        .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]"), "")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    val bytes = cleaned.toByteArray(Charsets.UTF_8)
    if (bytes.size <= 50 * 1024) return cleaned
    // Trim safely on UTF-8 character boundaries.
    var end = cleaned.length
    while (end > 0 && cleaned.substring(0, end).toByteArray(Charsets.UTF_8).size > 50 * 1024) end -= 64
    return cleaned.substring(0, end.coerceAtLeast(0))
}
