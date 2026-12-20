package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Liquid Glass + Y2K pastel palette, kept in sync with design/tokens.json.
val BrandBlue = Color(0xFF7C8CF5)
val BrandIndigo = Color(0xFF4F5ECB)
val BrandPurple = Color(0xFFD76BA8)
val BrandViolet = Color(0xFFB58CF0)
val BrandCyan = Color(0xFF4FC7D4)

fun brandGradient(start: Color = BrandBlue, end: Color = BrandPurple): Brush =
    Brush.linearGradient(listOf(start, BrandIndigo, end))

/** Gradient that follows the theme the user picked in Settings. */
@Composable
fun themeGradient(start: Color? = null, end: Color? = null): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(
            start ?: c.primary,
            Color(0xFFD76BA8),
            end ?: c.tertiary
        )
    )
}

/** Colourful app background derived from the active theme. */
@Composable
fun themeBackgroundBrush(strength: Float = 1f): Brush {
    val c = MaterialTheme.colorScheme
    val dark = c.background.simpleLuminance() < 0.4f
    return Brush.verticalGradient(
        listOf(
            c.background,
            c.primary.copy(alpha = (if (dark) 0.22f else 0.10f) * strength),
            c.secondary.copy(alpha = (if (dark) 0.18f else 0.08f) * strength),
            c.tertiary.copy(alpha = (if (dark) 0.12f else 0.06f) * strength),
            c.background
        )
    )
}

fun Color.simpleLuminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

data class WmtTheme(
    val id: Int,
    val name: String,
    val dark: Boolean,
    val colors: androidx.compose.material3.ColorScheme
)

private fun scheme(
    dark: Boolean,
    primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
    secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
    tertiary: Color, onTertiary: Color, background: Color, surface: Color, surfaceVariant: Color,
    onSurfaceVariant: Color, outline: Color, outlineVariant: Color, error: Color
): androidx.compose.material3.ColorScheme {
    val onBg = if (dark) Color.White else Color(0xFF171A35)
    return if (dark) darkColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = background, onTertiaryContainer = Color.White,
        background = background, onBackground = onBg, surface = surface, onSurface = onBg,
        surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
        error = error, onError = Color(0xFF3A0808), errorContainer = Color(0xFF5C1616), onErrorContainer = Color(0xFFFFD9D9)
    ) else lightColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = surfaceVariant, onTertiaryContainer = onBg,
        background = background, onBackground = onBg, surface = surface, onSurface = onBg,
        surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
        error = error, onError = Color.White, errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002)
    )
}

val WmtThemes: List<WmtTheme> = listOf(
    WmtTheme(0, "لیکویید گلس تیره", true, scheme(
        true,
        Color(0xFF4F5ECB), Color.White, Color(0xFF3B47A8), Color.White,
        Color(0xFFB83F84), Color.White, Color(0xFF7A2F58), Color.White,
        Color(0xFF1F7A84), Color.White, Color(0xFF0A0D2A), Color(0xFF141944), Color(0xFF262C63),
        Color(0xFFD5D9FF), Color(0xFF8D94D8), Color(0xFF454B8C), Color(0xFFFF8A9B)
    )),
    WmtTheme(1, "نئون شب", true, scheme(
        true,
        Color(0xFF2369B3), Color.White, Color(0xFF174A80), Color.White,
        Color(0xFF1F7F96), Color.White, Color(0xFF155A6B), Color.White,
        Color(0xFF6446DC), Color.White, Color(0xFF050B16), Color(0xFF0C1728), Color(0xFF14243B),
        Color(0xFFCFE6FF), Color(0xFF2B4A75), Color(0xFF223A5A), Color(0xFFFF8A9B)
    )),
    WmtTheme(2, "مشکی خالص", true, scheme(
        true,
        Color(0xFF68758F), Color.White, Color(0xFF3A4358), Color.White,
        Color(0xFF7A5A8A), Color.White, Color(0xFF4A3555), Color.White,
        Color(0xFF4A7A7A), Color.White, Color(0xFF000000), Color(0xFF101114), Color(0xFF1A1C21),
        Color(0xFFD9DBE3), Color(0xFF4A4D57), Color(0xFF2E3138), Color(0xFFFF8A9B)
    )),
    WmtTheme(3, "پاستلی روشن", false, scheme(
        false,
        Color(0xFF4D5BC4), Color.White, Color(0xFFDDE0FF), Color(0xFF141A55),
        Color(0xFFA8327A), Color.White, Color(0xFFFFD9EC), Color(0xFF4A0F34),
        Color(0xFF1F7F87), Color.White, Color(0xFFF4F2FB), Color(0xFFFFFFFF), Color(0xFFE6E4F5),
        Color(0xFF3F4468), Color(0xFF4D5BC4), Color(0xFFCFD2EA), Color(0xFFB3263A)
    )),
    WmtTheme(4, "نعنایی روشن", false, scheme(
        false,
        Color(0xFF1C6F64), Color.White, Color(0xFFCDEFE8), Color(0xFF08332D),
        Color(0xFF4655B8), Color.White, Color(0xFFDDE0FF), Color(0xFF141A55),
        Color(0xFF9C2F6A), Color.White, Color(0xFFEEFAF6), Color(0xFFFFFFFF), Color(0xFFDDF2EC),
        Color(0xFF31564F), Color(0xFF1C6F64), Color(0xFFBFE3D8), Color(0xFFA82436)
    )),
    WmtTheme(5, "کرم روشن", false, scheme(
        false,
        Color(0xFF8A4F16), Color.White, Color(0xFFFFE0BF), Color(0xFF3B1E00),
        Color(0xFF5A43B0), Color.White, Color(0xFFE4DDFF), Color(0xFF1E1455),
        Color(0xFFA12B5B), Color.White, Color(0xFFFFF8EF), Color(0xFFFFFFFF), Color(0xFFF4E8DA),
        Color(0xFF5B4A38), Color(0xFF8A4F16), Color(0xFFECD9C2), Color(0xFFA82436)
    ))
)

/** Liquid-glass background: soft gradient with glowing Y2K orbs (pink, sky, mint, lilac). */
@Composable
fun LiquidBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    val dark = c.background.simpleLuminance() < 0.4f
    Box(modifier.fillMaxSize().background(themeBackgroundBrush(1.6f))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            fun orb(cx: Float, cy: Float, radius: Float, col: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(col.copy(alpha = if (dark) alpha else alpha * 0.55f), col.copy(alpha = 0f)),
                        center = Offset(cx * w, cy * h),
                        radius = radius * maxOf(w, h)
                    ),
                    radius = radius * maxOf(w, h),
                    center = Offset(cx * w, cy * h)
                )
            }
            orb(0.12f, 0.08f, 0.55f, Color(0xFFE58BB8), 0.42f)
            orb(0.92f, 0.12f, 0.55f, Color(0xFF9DB0FF), 0.45f)
            orb(0.80f, 0.82f, 0.60f, Color(0xFF8FE3EA), 0.32f)
            orb(0.10f, 0.92f, 0.55f, Color(0xFFC9A7F5), 0.30f)
        }
        content()
    }
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

/** themeId = -1 means Auto (follow system dark/light). */
@Composable
fun AppTheme(
    themeId: Int = -1,
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val resolvedId = if (themeId < 0) {
        if (isSystemInDarkTheme()) 0 else 3
    } else themeId
    val colors = WmtThemes.firstOrNull { it.id == resolvedId }?.colors ?: WmtThemes[0].colors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
