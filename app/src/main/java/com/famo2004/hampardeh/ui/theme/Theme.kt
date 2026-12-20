package com.famo2004.hampardeh.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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
import com.famo2004.hampardeh.R

// Brand logo palette (blue -> indigo -> violet with a magenta highlight), kept in sync with design/tokens.json.
val BrandBlue = Color(0xFF3B82F6)
val BrandIndigo = Color(0xFF4F46E5)
val BrandPurple = Color(0xFF7C3AED)
val BrandViolet = Color(0xFF9333EA)
val BrandMagenta = Color(0xFFE879F9)

fun brandGradient(start: Color = BrandBlue, end: Color = BrandPurple): Brush =
    Brush.linearGradient(listOf(start, BrandIndigo, end, BrandMagenta))

/** Gradient follows the active token set (no hard-coded theme colors). */
@Composable
fun themeGradient(start: Color? = null, end: Color? = null): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(
            start ?: c.primary,
            c.secondary,
            end ?: c.tertiary
        )
    )
}

/** Colourful app background derived from the active theme tokens. */
@Composable
fun themeBackgroundBrush(strength: Float = 1f): Brush {
    val c = MaterialTheme.colorScheme
    val dark = c.background.simpleLuminance() < 0.4f
    return Brush.verticalGradient(
        listOf(
            c.background,
            c.backgroundEnd(),
            c.background
        )
    )
}

private fun ColorScheme.backgroundEnd(): Color =
    if (background.simpleLuminance() < 0.4f) {
        listOf(primary, secondary, tertiary).fold(background) { acc, col -> blend(acc, col, 0.16f) }
    } else {
        listOf(primary, secondary, tertiary).fold(background) { acc, col -> blend(acc, col, 0.12f) }
    }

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
    val dark: Boolean,
    val colors: ColorScheme
)

private fun darkScheme(
    primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
    secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
    tertiary: Color, onTertiary: Color, background: Color, surface: Color, surfaceVariant: Color,
    onSurface: Color, onSurfaceVariant: Color, outline: Color, outlineVariant: Color, error: Color
): ColorScheme = darkColorScheme(
    primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
    secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = background, onTertiaryContainer = onSurface,
    background = background, onBackground = onSurface, surface = surface, onSurface = onSurface,
    surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
    error = error, onError = Color(0xFF3A0808), errorContainer = Color(0xFF5C1616), onErrorContainer = Color(0xFFFFD9D9)
)

private fun lightScheme(
    primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
    secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
    tertiary: Color, onTertiary: Color, background: Color, surface: Color, surfaceVariant: Color,
    onSurface: Color, onSurfaceVariant: Color, outline: Color, outlineVariant: Color, error: Color
): ColorScheme = lightColorScheme(
    primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
    secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = surfaceVariant, onTertiaryContainer = onSurface,
    background = background, onBackground = onSurface, surface = surface, onSurface = onSurface,
    surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
    error = error, onError = Color.White, errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002)
)

/** Final 6-theme set (3 dark + 3 light) matching design/tokens.json. Only tokens differ between themes. */
val WmtThemes: List<WmtTheme> = listOf(
    WmtTheme(0, R.string.theme_logo_dark, "Logo Dark", true, darkScheme(
        Color(0xFF7C8CF5), Color(0xFF0B0B24), Color(0xFF2B2F79), Color(0xFFF3F1FF),
        Color(0xFFE879F9), Color(0xFF2A0B36), Color(0xFF5B2A6B), Color(0xFFF3F1FF),
        Color(0xFF7C3AED), Color.White, Color(0xFF0B0B24), Color(0xFF141438), Color(0xFF242451),
        Color(0xFFF3F1FF), Color(0xFFD5D9FF), Color(0xFF8D94D8), Color(0xFF4A4D8F), Color(0xFFFF8A9B)
    )),
    WmtTheme(1, R.string.theme_ember, "Ember", true, darkScheme(
        Color(0xFFFF7A45), Color(0xFF1A0B08), Color(0xFF5A2A18), Color(0xFF1A0B08),
        Color(0xFFE5484D), Color(0xFF1A0B08), Color(0xFF5B1D20), Color(0xFFF3F1FF),
        Color(0xFFE5484D), Color(0xFF1A0B08), Color(0xFF0A0706), Color(0xFF1B0D0A), Color(0xFF2F1A15),
        Color(0xFFF3F1FF), Color(0xFFF5D5CB), Color(0xFFFF7A45), Color(0xFF6B3A2E), Color(0xFFFF8A9B)
    )),
    WmtTheme(2, R.string.theme_amber_dusk, "Amber Dusk", true, darkScheme(
        Color(0xFFFBBF24), Color(0xFF1A0B08), Color(0xFF5A3D0C), Color(0xFF1A0B08),
        Color(0xFFF97316), Color(0xFF1A0B08), Color(0xFF5A2B0C), Color(0xFFF3F1FF),
        Color(0xFFF97316), Color(0xFF1A0B08), Color(0xFF140C04), Color(0xFF241609), Color(0xFF3A2510),
        Color(0xFFF3F1FF), Color(0xFFF1DFC2), Color(0xFFFBBF24), Color(0xFF6B4D1E), Color(0xFFFF8A9B)
    )),
    WmtTheme(3, R.string.theme_logo_light, "Logo Light", false, lightScheme(
        Color(0xFF4F46E5), Color.White, Color(0xFFDDE0FF), Color(0xFF141A55),
        Color(0xFFC026D3), Color.White, Color(0xFFF8D6FA), Color(0xFF4A0F52),
        Color(0xFF7C3AED), Color.White, Color(0xFFF3F2FF), Color.White, Color(0xFFE4E2FA),
        Color(0xFF17153B), Color(0xFF3F4468), Color(0xFF4F46E5), Color(0xFFC7C5F0), Color(0xFFB3263A)
    )),
    WmtTheme(4, R.string.theme_peach_blush, "Peach Blush", false, lightScheme(
        Color(0xFFC2410C), Color.White, Color(0xFFFFE0D0), Color(0xFF3B1400),
        Color(0xFFBE185D), Color.White, Color(0xFFFFD9E8), Color(0xFF4A0A28),
        Color(0xFFBE185D), Color.White, Color(0xFFFFF4EF), Color.White, Color(0xFFFCE3DA),
        Color(0xFF2E1A16), Color(0xFF5D4038), Color(0xFFC2410C), Color(0xFFEBC9BE), Color(0xFFB3263A)
    )),
    WmtTheme(5, R.string.theme_mint_aqua, "Mint Aqua", false, lightScheme(
        Color(0xFF0F766E), Color.White, Color(0xFFCDEFE8), Color(0xFF08332D),
        Color(0xFF0E7490), Color.White, Color(0xFFD5EEF5), Color(0xFF0A2A36),
        Color(0xFF0E7490), Color.White, Color(0xFFEDFCF7), Color.White, Color(0xFFD7F2EB),
        Color(0xFF102B26), Color(0xFF31564F), Color(0xFF0F766E), Color(0xFFA7DED2), Color(0xFFA82436)
    ))
)

/** Old numeric ids (-1..5 used by previous builds) all migrate to Logo Dark. */
fun normalizeThemeId(raw: Int): Int = if (raw in 0..5) raw else 0

/** Liquid-glass backdrop: one shared recipe (soft theme blobs), parameterized only by tokens. */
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
            val a = 0.42f
            orb(0.12f, 0.08f, 0.55f, c.primary, a)
            orb(0.92f, 0.12f, 0.55f, c.secondary, a)
            orb(0.80f, 0.82f, 0.60f, c.tertiary, a * 0.8f)
            orb(0.10f, 0.92f, 0.55f, c.primary, a * 0.75f)
        }
        content()
    }
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

/** Default 0 = Logo Dark. Android has no Auto theme; old auto ids migrate to Logo Dark. */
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
