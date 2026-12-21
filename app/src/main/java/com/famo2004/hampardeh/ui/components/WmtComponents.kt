package com.famo2004.hampardeh.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.ui.theme.glassBorderColor
import com.famo2004.hampardeh.ui.theme.glassFillColor

/** White text input colours with theme-colored border shared across the app. */
@Composable
fun wmtFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    disabledTextColor = Color.White.copy(alpha = 0.65f),
    focusedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White.copy(alpha = 0.85f),
    focusedPlaceholderColor = Color.White.copy(alpha = 0.65f),
    unfocusedPlaceholderColor = Color.White.copy(alpha = 0.55f),
    cursorColor = Color.White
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
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = themeColor,
                spotColor = themeColor
            )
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
                        tint = if (enabled) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = text,
                color = if (enabled) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.6f),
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
