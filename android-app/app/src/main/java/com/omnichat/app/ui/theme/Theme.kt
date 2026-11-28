package com.omnichat.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Primary dark Material 3 color scheme for OMNICHAT.
 * Deep charcoal surfaces paired with muted blue and violet accents.
 */
private val OmniChatDarkColorScheme = darkColorScheme(
    primary = OmniChatColors.MutedBlue,
    onPrimary = OmniChatColors.OnMutedBlue,
    primaryContainer = OmniChatColors.MutedBlueContainer,
    onPrimaryContainer = OmniChatColors.OnMutedBlueContainer,

    secondary = OmniChatColors.MutedViolet,
    onSecondary = OmniChatColors.OnMutedViolet,
    secondaryContainer = OmniChatColors.MutedVioletContainer,
    onSecondaryContainer = OmniChatColors.OnMutedVioletContainer,

    tertiary = OmniChatColors.MutedViolet,
    onTertiary = OmniChatColors.OnMutedViolet,
    tertiaryContainer = OmniChatColors.MutedVioletContainer,
    onTertiaryContainer = OmniChatColors.OnMutedVioletContainer,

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

/**
 * Minimal light fallback scheme kept for future user preference support.
 */
private val OmniChatLightColorScheme = lightColorScheme(
    primary = OmniChatColors.LightBluePrimary,
    onPrimary = Color.White,
    secondary = OmniChatColors.LightVioletSecondary,
    onSecondary = Color.White,
    background = OmniChatColors.LightBackground,
    onBackground = OmniChatColors.LightTextPrimary,
    surface = OmniChatColors.LightSurface,
    onSurface = OmniChatColors.LightTextPrimary,
    surfaceVariant = OmniChatColors.LightSurfaceVariant,
    onSurfaceVariant = OmniChatColors.LightTextSecondary,
    outlineVariant = OmniChatColors.LightBorderSubtle
)

/**
 * Soft rounded geometry across cards, chips, inputs, and sheets.
 */
val OmniChatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/**
 * Clean, readable typography scale for OMNICHAT.
 */
val OmniChatTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.15.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    )
)

/**
 * Root Material 3 theme for OMNICHAT.
 *
 * Defaults to the premium minimal dark charcoal interface without dynamic
 * wallpaper overrides so the intentional muted palette stays consistent.
 */
@Composable
fun OmniChatTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OmniChatDarkColorScheme else OmniChatLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = OmniChatShapes,
        typography = OmniChatTypography,
        content = content
    )
}
