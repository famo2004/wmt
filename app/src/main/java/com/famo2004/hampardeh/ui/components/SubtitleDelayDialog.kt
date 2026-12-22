package com.famo2004.hampardeh.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Safe subtitle-delay dialog: no text field / keyboard path (which previously crashed some devices),
 * only +/− buttons and a slider. Offset is stored in milliseconds; positive = subtitles earlier, negative = later.
 */
@Composable
fun SubtitleDelayDialog(
    offsetMs: Int,
    onSetOffsetMs: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val themeColor = MaterialTheme.colorScheme.primary
    val clamped = offsetMs.coerceIn(-60_000, 60_000)
    val seconds = runCatching { String.format(Locale.US, "%+.1f", clamped / 1000f) }.getOrDefault("0.0")
    val direction = when {
        clamped > 0 -> stringResource(R.string.subtitle_delay_earlier)
        clamped < 0 -> stringResource(R.string.subtitle_delay_later)
        else -> ""
    }
    fun setMs(v: Int) {
        runCatching { onSetOffsetMs(((v / 100.0).roundToInt() * 100).coerceIn(-60_000, 60_000)) }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SyncAlt, contentDescription = null, tint = themeColor, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.subtitle_delay), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = seconds + " " + stringResource(R.string.subtitle_delay_sec) +
                        if (direction.isNotEmpty()) "  ·  " + direction else "",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { setMs(clamped - 100) }) {
                        Text("−۰٫۱", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = { setMs(clamped + 100) }) {
                        Text("+۰٫۱", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(-5000 to "−۵ ثانیه", -1000 to "−۱ ثانیه", -500 to "−۰٫۵ ثانیه").forEach { (delta, label) ->
                        TextButton(onClick = { setMs(clamped + delta) }, modifier = Modifier.weight(1f)) {
                            Text(label, color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(500 to "+۰٫۵ ثانیه", 1000 to "+۱ ثانیه", 5000 to "+۵ ثانیه").forEach { (delta, label) ->
                        TextButton(onClick = { setMs(clamped + delta) }, modifier = Modifier.weight(1f)) {
                            Text(label, color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                TextButton(onClick = { setMs(0) }, modifier = Modifier.fillMaxWidth()) {
                    Text("صفر کردن", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = stringResource(R.string.subtitle_delay_hint),
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = Color.White, fontWeight = FontWeight.Bold) }
        }
    )
}
