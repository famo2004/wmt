package com.famo2004.hampardeh.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.famo2004.hampardeh.R

val VazirFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

/** Offline bundled script/cursive font (Grand Hotel, SIL OFL 1.1) for the WMT English wordmark. */
val WmtWordmarkFont = FontFamily(
    Font(R.font.grand_hotel_regular, FontWeight.Normal)
)

private val base = Typography()
val AppTypography = Typography(
    displaySmall = base.displaySmall.copy(fontFamily = VazirFamily, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = VazirFamily, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = VazirFamily, fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontFamily = VazirFamily, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = VazirFamily, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = VazirFamily, fontWeight = FontWeight.Medium),
    bodyLarge = base.bodyLarge.copy(fontFamily = VazirFamily, lineHeight = 26.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = VazirFamily, lineHeight = 22.sp),
    bodySmall = base.bodySmall.copy(fontFamily = VazirFamily, lineHeight = 18.sp),
    labelLarge = base.labelLarge.copy(fontFamily = VazirFamily, fontWeight = FontWeight.Medium),
    labelMedium = base.labelMedium.copy(fontFamily = VazirFamily, fontWeight = FontWeight.Medium),
    labelSmall = base.labelSmall.copy(fontFamily = VazirFamily)
)
