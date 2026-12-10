package com.omnichat.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.preferences.LumaFontFamily
import com.omnichat.app.data.preferences.LumaMessageTextSize

/**
 * Scales Luma's complete typographic hierarchy smoothly around the user's message text size
 * and selected font personality while preserving clean tracking and line-height proportions.
 */
fun buildLumaTypography(
    textSize: LumaMessageTextSize = LumaMessageTextSize.MEDIUM,
    fontFamilyChoice: LumaFontFamily = LumaFontFamily.SYSTEM
): Typography {
    val msgSp = textSize.spValue
    val scale = (msgSp / 16f).coerceIn(0.88f, 1.18f)
    fun s(base: Float) = (base * scale).sp
    val family = when (fontFamilyChoice) {
        LumaFontFamily.SYSTEM -> FontFamily.Default
        LumaFontFamily.EDITORIAL -> FontFamily.Serif
        LumaFontFamily.MONO -> FontFamily.Monospace
    }

    return Typography(
        headlineLarge = TextStyle(
            fontFamily = family,
            fontSize = s(34f),
            lineHeight = s(40f),
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.7).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontSize = s(20f),
            lineHeight = s(25f),
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.35).sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontSize = s(16.5f),
            lineHeight = s(21f),
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontSize = s(14.5f),
            lineHeight = s(19f),
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontSize = msgSp.sp,
            lineHeight = (msgSp + 6f).sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.15).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontSize = s(14.5f),
            lineHeight = s(20f),
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.1).sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontSize = s(12.5f),
            lineHeight = s(17f),
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontSize = s(13.5f),
            lineHeight = s(18f),
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.05).sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontSize = s(12f),
            lineHeight = s(16f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontSize = s(11f),
            lineHeight = s(13f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.05.sp
        )
    )
}
