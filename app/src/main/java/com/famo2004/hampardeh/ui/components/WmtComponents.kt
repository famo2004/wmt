package com.famo2004.hampardeh.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.theme.glassBorderColor
import com.famo2004.hampardeh.ui.theme.glassFillColor
import com.famo2004.hampardeh.util.SubtitleParser
import kotlin.math.roundToInt

/** White text input colours with theme-colored border shared across the app. */
@Composable
fun wmtFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.Black,
    unfocusedTextColor = Color.Black,
    disabledTextColor = Color.Black.copy(alpha = 0.65f),
    focusedContainerColor = Color.White.copy(alpha = 0.36f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.28f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
    focusedLabelColor = Color.Black,
    unfocusedLabelColor = Color.Black.copy(alpha = 0.85f),
    focusedPlaceholderColor = Color.Black.copy(alpha = 0.72f),
    unfocusedPlaceholderColor = Color.Black.copy(alpha = 0.68f),
    cursorColor = Color.Black
)

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    brush: Brush? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val themeColor = MaterialTheme.colorScheme.primary
    val activeBrush = brush ?: Brush.linearGradient(
        listOf(themeColor.copy(alpha = 0.92f), themeColor.copy(alpha = 0.72f))
    )
    Box(
        modifier = modifier
            .heightIn(min = height)
            .clip(shape)
            .background(
                if (enabled) activeBrush else Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.10f))
                )
            )
            .border(
                BorderStroke(1.2.dp, glassBorderColor(if (enabled) 0.95f else 0.35f)),
                shape
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f))
                        .border(1.dp, glassBorderColor(0.85f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) MaterialTheme.colorScheme.onPrimary else Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = text,
                color = if (enabled) MaterialTheme.colorScheme.onPrimary else Color.Black.copy(alpha = 0.68f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Curved luminous frosted glass card whose border strictly uses the selected theme color. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val base = modifier
        .clip(shape)
        .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
    Surface(
        modifier = base,
        shape = shape,
        color = glassFillColor(0.16f),
        border = BorderStroke(1.1.dp, glassBorderColor(0.88f)),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

/** White icon inside a curved glass badge bordered strictly with the active theme color. */
@Composable
fun IconBadge(
    icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") tint: Color = Color.White,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    corner: Dp = 14.dp
) {
    val shape = RoundedCornerShape(corner)
    val themeColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(themeColor.copy(alpha = 0.18f))
            .border(1.3.dp, themeColor.copy(alpha = 0.92f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

/** Frosted circular/curved glass icon button with white icon and theme-colored border stroke. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    corner: Dp = 999.dp,
    filled: Boolean = false
) {
    val shape = RoundedCornerShape(corner)
    val themeColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (filled) themeColor.copy(alpha = 0.90f) else glassFillColor(0.24f))
            .border(1.1.dp, themeColor.copy(alpha = 0.90f), shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (filled) MaterialTheme.colorScheme.onPrimary else Color.White,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleDelayControl(
    offsetMs: Int,
    onOffsetChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColor = MaterialTheme.colorScheme.primary
    val secSuffix = stringResource(R.string.subtitle_delay_sec)
    val dirLabel = when {
        offsetMs > 0 -> "+${SubtitleParser.formatDelaySeconds(offsetMs)} $secSuffix (${stringResource(R.string.subtitle_delay_earlier)})"
        offsetMs < 0 -> "${SubtitleParser.formatDelaySeconds(offsetMs)} $secSuffix (${stringResource(R.string.subtitle_delay_later)})"
        else -> "0 $secSuffix"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.subtitle_delay),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = dirLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (offsetMs == 0) Color.White.copy(alpha = 0.72f) else themeColor,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, themeColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(vertical = 9.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${SubtitleParser.formatDelaySeconds(offsetMs)} $secSuffix",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val deltas = listOf(-5000 to "-5s", -1000 to "-1s", -500 to "-0.5s", 0 to "0", 500 to "+0.5s", 1000 to "+1s", 5000 to "+5s")
            deltas.forEach { (delta, label) ->
                val isReset = delta == 0
                val shape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (isReset) themeColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
                        .border(1.dp, if (isReset) themeColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.20f), shape)
                        .clickable {
                            val next = if (isReset) 0 else (offsetMs + delta).coerceIn(-300_000, 300_000)
                            onOffsetChange(next)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Slider(
            value = offsetMs.coerceIn(-60_000, 60_000).toFloat(),
            onValueChange = { v ->
                val snapped = (v / 100f).roundToInt() * 100
                onOffsetChange(snapped)
            },
            valueRange = -60_000f..60_000f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = themeColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
            ),
            modifier = Modifier.fillMaxWidth().height(26.dp)
        )
    }
}


/** Shared glass dialog: frosted theme-tinted surface with a visible theme-colored stroke. */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable (() -> Unit)? = null,
    text: (@Composable (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(26.dp),
    containerColor: Color = Color.Transparent,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties()
) {
    val theme = MaterialTheme.colorScheme.primary
    val glass = Brush.verticalGradient(
        listOf(
            theme.copy(alpha = 0.34f),
            Color(0xD9141420),
            theme.copy(alpha = 0.22f)
        )
    )
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier
            .background(glass, shape)
            .border(1.4.dp, theme.copy(alpha = 0.95f), shape),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = Color.Transparent,
        tonalElevation = tonalElevation,
        properties = properties
    )
}
