package com.famo2004.hampardeh.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
    val seconds = String.format(Locale.US, "%+.1f", clamped / 1000f)
    val direction = when {
        clamped > 0 -> stringResource(R.string.subtitle_delay_earlier)
        clamped < 0 -> stringResource(R.string.subtitle_delay_later)
        else -> ""
    }
    fun setMs(v: Int) = onSetOffsetMs(((v / 100.0).roundToInt() * 100).coerceIn(-60_000, 60_000))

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
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(-1000 to "-1", -500 to "-0.5", 0 to "0", 500 to "+0.5", 1000 to "+1").forEach { (delta, label) ->
                        OutlinedButton(
                            onClick = { setMs(if (delta == 0) 0 else clamped + delta) },
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Text(label, color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Slider(
                    value = clamped.toFloat(),
                    onValueChange = { setMs(it.toInt()) },
                    valueRange = -60_000f..60_000f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = themeColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier.fillMaxWidth().height(30.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.subtitle_delay_later) + "  -60", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(6.dp))
                    Text("+60  " + stringResource(R.string.subtitle_delay_earlier), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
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
