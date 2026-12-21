package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R

// Exact 6 theme brand colors requested by user.
val ThemePurple = Color(0xFF5A3B8C)
val ThemeGreen = Color(0xFF3E5A3F)
val ThemeOrange = Color(0xFFD97706)
val ThemePink = Color(0xFFD6598F)
val ThemeBlue = Color(0xFF356BCE)
val ThemeYellow = Color(0xFFFFC933)

fun brandGradient(start: Color = ThemePurple, end: Color = ThemeBlue): Brush =
    Brush.linearGradient(listOf(start, end))

/** Gradient follows the active theme color. */
@Composable
fun themeGradient(start: Color? = null, end: Color? = null): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(
            start ?: c.primary,
            end ?: c.primary.copy(alpha = 0.85f)
        )
    )
}

/** Tinted frosted glassmorphism backdrop derived from the selected theme color (matches luminous reference aesthetic). */
@Composable
fun themeBackgroundBrush(strength: Float = 1f): Brush {
    val c = MaterialTheme.colorScheme
    val top = blend(c.background, c.primary, (0.48f * strength).coerceIn(0f, 0.72f))
    val mid = blend(c.surface, c.secondary, (0.42f * strength).coerceIn(0f, 0.68f))
    val bot = blend(c.background, c.primary, (0.32f * strength).coerceIn(0f, 0.56f))
    return Brush.verticalGradient(listOf(top, mid, bot))
}

/** Airy frosted translucent glass card fill tinted gently with white + active theme color. */
@Composable
fun glassFillColor(alpha: Float = 0.18f): Color {
    val p = MaterialTheme.colorScheme.primary
    return blend(Color.White, p, 0.28f).copy(alpha = alpha.coerceIn(0.10f, 0.42f))
}

/** Theme-colored card/item stroke strictly matching the selected theme. */
@Composable
fun glassBorderColor(alpha: Float = 0.85f): Color =
    MaterialTheme.colorScheme.primary.copy(alpha = alpha)

private fun blend(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)

fun Color.simpleLuminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

data class WmtTheme(
    val id: Int,
    val nameRes: Int,
    val name: String,
    val swatch: Color,
    val dark: Boolean,
    val colors: ColorScheme
)

private fun glassScheme(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onPrimary: Color = Color.White,
    onSecondary: Color = Color.White
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primary.copy(alpha = 0.28f),
    onPrimaryContainer = Color.White,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondary.copy(alpha = 0.24f),
    onSecondaryContainer = Color.White,
    tertiary = tertiary,
    onTertiary = Color.White,
    tertiaryContainer = surfaceVariant,
    onTertiaryContainer = Color.White,
    background = background,
    onBackground = Color.White,
    surface = surface,
    onSurface = Color.White,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = Color.White.copy(alpha = 0.90f),
    outline = primary,
    outlineVariant = primary.copy(alpha = 0.55f),
    error = Color(0xFFFF6B81),
    onError = Color.White,
    errorContainer = Color(0xFF5C1620),
    onErrorContainer = Color.White
)

/** 6 color-named glassmorphism themes replacing all previous themes. */
val WmtThemes: List<WmtTheme> = listOf(
    WmtTheme(
        id = 0, nameRes = R.string.theme_purple, name = "Purple", swatch = ThemePurple, dark = true,
        colors = glassScheme(
            primary = ThemePurple,
            secondary = Color(0xFF7B57B5),
            tertiary = Color(0xFF3E2666),
            background = Color(0xFF0E0818),
            surface = Color(0xFF191029),
            surfaceVariant = Color(0xFF24173B)
        )
    ),
    WmtTheme(
        id = 1, nameRes = R.string.theme_green, name = "Green", swatch = ThemeGreen, dark = true,
        colors = glassScheme(
            primary = ThemeGreen,
            secondary = Color(0xFF557D57),
            tertiary = Color(0xFF273D28),
            background = Color(0xFF081009),
            surface = Color(0xFF101D12),
            surfaceVariant = Color(0xFF192B1B)
        )
    ),
    WmtTheme(
        id = 2, nameRes = R.string.theme_orange, name = "Orange", swatch = ThemeOrange, dark = true,
        colors = glassScheme(
            primary = ThemeOrange,
            secondary = Color(0xFFEA8A1A),
            tertiary = Color(0xFF7A4104),
            background = Color(0xFF120A03),
            surface = Color(0xFF1F1206),
            surfaceVariant = Color(0xFF2E1B09),
            onPrimary = Color(0xFF140A02),
            onSecondary = Color(0xFF140A02)
        )
    ),
    WmtTheme(
        id = 3, nameRes = R.string.theme_pink, name = "Pink", swatch = ThemePink, dark = true,
        colors = glassScheme(
            primary = ThemePink,
            secondary = Color(0xFFE274A4),
            tertiary = Color(0xFF732548),
            background = Color(0xFF13070E),
            surface = Color(0xFF210E18),
            surfaceVariant = Color(0xFF311524)
        )
    ),
    WmtTheme(
        id = 4, nameRes = R.string.theme_blue, name = "Blue", swatch = ThemeBlue, dark = true,
        colors = glassScheme(
            primary = ThemeBlue,
            secondary = Color(0xFF4E84E4),
            tertiary = Color(0xFF1A3A75),
            background = Color(0xFF060D1A),
            surface = Color(0xFF0B172B),
            surfaceVariant = Color(0xFF122544)
        )
    ),
    WmtTheme(
        id = 5, nameRes = R.string.theme_yellow, name = "Yellow", swatch = ThemeYellow, dark = true,
        colors = glassScheme(
            primary = ThemeYellow,
            secondary = Color(0xFFFFD45C),
            tertiary = Color(0xFF755A0C),
            background = Color(0xFF120F03),
            surface = Color(0xFF1F1A06),
            surfaceVariant = Color(0xFF2E2609),
            onPrimary = Color(0xFF171202),
            onSecondary = Color(0xFF171202)
        )
    )
)

fun normalizeThemeId(raw: Int): Int = if (raw in 0..5) raw else 0

/** Returns ARGB int for the currently saved theme primary color (for RemoteViews/notifications). */
fun themePrimaryArgb(themeId: Int): Int = when (normalizeThemeId(themeId)) {
    1 -> 0xFF3E5A3F.toInt()
    2 -> 0xFFD97706.toInt()
    3 -> 0xFFD6598F.toInt()
    4 -> 0xFF356BCE.toInt()
    5 -> 0xFFFFC933.toInt()
    else -> 0xFF5A3B8C.toInt()
}

/** Luminous frosted mesh glassmorphism backdrop matching the selected theme color across all screens. */
@Composable
fun LiquidBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().background(themeBackgroundBrush(1.1f))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            fun orb(cx: Float, cy: Float, radius: Float, col: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(col.copy(alpha = alpha), col.copy(alpha = 0f)),
                        center = Offset(cx * w, cy * h),
                        radius = radius * maxOf(w, h)
                    ),
                    radius = radius * maxOf(w, h),
                    center = Offset(cx * w, cy * h)
                )
            }
            orb(0.18f, 0.08f, 0.68f, c.secondary, 0.56f)
            orb(0.88f, 0.16f, 0.62f, Color.White, 0.24f)
            orb(0.82f, 0.80f, 0.68f, c.primary, 0.58f)
            orb(0.10f, 0.78f, 0.58f, Color.White, 0.16f)
            orb(0.50f, 0.44f, 0.55f, c.primary, 0.36f)
        }
        // Soft frosted milk-glass veil unifying the whole background.
        Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.08f)))
        content()
    }
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp)
)

/** Default 0 = Purple (#5A3B8C). All text/icons are white with theme-colored borders. */
@Composable
fun AppTheme(
    themeId: Int = 0,
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val resolvedId = normalizeThemeId(themeId)
    val colors = WmtThemes.firstOrNull { it.id == resolvedId }?.colors ?: WmtThemes[0].colors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
