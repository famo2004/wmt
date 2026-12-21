package com.famo2004.hampardeh.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Frosted-glass dropdown menu with the active theme color on its border and dividers. */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)
    val glass = Brush.verticalGradient(
        listOf(
            theme.copy(alpha = 0.34f),
            Color(0xE6141420),
            theme.copy(alpha = 0.20f)
        )
    )
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .background(glass, shape)
            .border(BorderStroke(1.2.dp, theme.copy(alpha = 0.80f)), shape),
        shape = shape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, theme.copy(alpha = 0.55f)),
        content = content
    )
}

@Composable
fun GlassDropdownDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
        modifier = Modifier.padding(horizontal = 10.dp)
    )
}
