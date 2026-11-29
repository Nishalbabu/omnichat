package com.omnichat.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.preferences.LumaCustomization

val LocalLumaCustomization = staticCompositionLocalOf { LumaCustomization() }

private fun buildDarkColorScheme(customization: LumaCustomization) = darkColorScheme(
    primary = Color(customization.accent.darkColor),
    onPrimary = OmniChatColors.OnMutedBlue,
    primaryContainer = Color(customization.accent.darkColor).copy(alpha = 0.22f),
    onPrimaryContainer = OmniChatColors.OnMutedBlueContainer,

    secondary = OmniChatColors.MutedViolet,
    onSecondary = OmniChatColors.OnMutedViolet,
    secondaryContainer = OmniChatColors.MutedVioletContainer,
    onSecondaryContainer = OmniChatColors.OnMutedVioletContainer,

    tertiary = OmniChatColors.PositiveGreen,
    onTertiary = Color(0xFF052910),
    tertiaryContainer = Color(0xFF13331C),
    onTertiaryContainer = Color(0xFFC5F7D2),

    background = OmniChatColors.Charcoal950,
    onBackground = OmniChatColors.TextPrimary,

    surface = OmniChatColors.Charcoal900,
    onSurface = OmniChatColors.TextPrimary,
    surfaceVariant = OmniChatColors.Charcoal850,
    onSurfaceVariant = OmniChatColors.TextSecondary,

    surfaceContainerLowest = OmniChatColors.Charcoal950,
    surfaceContainerLow = OmniChatColors.Charcoal900,
    surfaceContainer = OmniChatColors.Charcoal850,
    surfaceContainerHigh = OmniChatColors.Charcoal800,
    surfaceContainerHighest = OmniChatColors.Charcoal800,

    outline = OmniChatColors.BorderFocused,
    outlineVariant = OmniChatColors.BorderSubtle,

    error = OmniChatColors.MutedError,
    onError = OmniChatColors.OnMutedError,
    errorContainer = OmniChatColors.MutedErrorContainer,
    onErrorContainer = OmniChatColors.OnMutedErrorContainer
)

private fun buildLightColorScheme(customization: LumaCustomization) = lightColorScheme(
    primary = Color(customization.accent.lightColor),
    onPrimary = Color.White,
    primaryContainer = Color(customization.accent.lightColor).copy(alpha = 0.16f),
    onPrimaryContainer = OmniChatColors.LightOnBlueContainer,

    secondary = OmniChatColors.LightVioletSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E6FA),
    onSecondaryContainer = Color(0xFF1E1C66),

    tertiary = Color(0xFF34C759),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDF9E2),
    onTertiaryContainer = Color(0xFF083913),

    background = OmniChatColors.LightBackground,
    onBackground = OmniChatColors.LightTextPrimary,

    surface = OmniChatColors.LightSurface,
    onSurface = OmniChatColors.LightTextPrimary,
    surfaceVariant = OmniChatColors.LightSurfaceVariant,
    onSurfaceVariant = OmniChatColors.LightTextSecondary,

    surfaceContainerLowest = OmniChatColors.LightSurface,
    surfaceContainerLow = OmniChatColors.LightSurface,
    surfaceContainer = OmniChatColors.LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFDADAE0),
    surfaceContainerHighest = Color(0xFFD1D1D6),

    outline = Color(0xFFB8B8BE),
    outlineVariant = OmniChatColors.LightBorderSubtle,

    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E4),
    onErrorContainer = Color(0xFF5C0C08)
)

/**
 * Continuous rounded squircle geometry matching iOS 18 grouped cards, controls, and dialogs.
 */
val OmniChatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun buildTypography(customization: LumaCustomization): Typography {
    val msgSp = customization.textSize.spValue
    return Typography(
        headlineLarge = TextStyle(
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.7).sp
        ),
        titleLarge = TextStyle(
            fontSize = 20.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.35).sp
        ),
        titleMedium = TextStyle(
            fontSize = 16.5.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp
        ),
        titleSmall = TextStyle(
            fontSize = 14.5.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp
        ),
        bodyLarge = TextStyle(
            fontSize = msgSp.sp,
            lineHeight = (msgSp + 6f).sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.15).sp
        ),
        bodyMedium = TextStyle(
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.1).sp
        ),
        bodySmall = TextStyle(
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.05).sp
        ),
        labelMedium = TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.05.sp
        )
    )
}

@Composable
fun OmniChatTheme(
    darkTheme: Boolean = true,
    customization: LumaCustomization = LumaCustomization(isDarkTheme = darkTheme),
    content: @Composable () -> Unit
) {
    val effective = if (customization.isDarkTheme == darkTheme) customization else customization.copy(isDarkTheme = darkTheme)
    val colorScheme = if (effective.isDarkTheme) {
        buildDarkColorScheme(effective)
    } else {
        buildLightColorScheme(effective)
    }

    CompositionLocalProvider(LocalLumaCustomization provides effective) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(effective),
            shapes = OmniChatShapes,
            content = content
        )
    }
}
