package com.omnichat.app.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.omnichat.app.data.preferences.LumaCustomization

val LocalLumaCustomization = staticCompositionLocalOf { LumaCustomization() }
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Semantic design tokens bridging iOS 18 glass/surface chrome, status semantics,
 * bubble fills, and dynamic density/corner/motion preferences.
 */
@Immutable
data class LumaTokens(
    val isDark: Boolean = true,
    val statusSuccess: Color = OmniChatColors.PositiveGreen,
    val statusWarning: Color = OmniChatColors.SystemOrange,
    val statusDestructive: Color = OmniChatColors.MutedError,
    val statusInfo: Color = OmniChatColors.SystemCyan,
    val stealthAccent: Color = OmniChatColors.StealthAccentDark,
    val glassHeaderBg: Color = OmniChatColors.GlassHeaderDark,
    val glassBarBg: Color = OmniChatColors.GlassBarDark,
    val glassThumbBg: Color = OmniChatColors.GlassThumbDark,
    val glassRim: Color = OmniChatColors.GlassRimDark,
    val sheetBg: Color = OmniChatColors.SheetDark,
    val dialogBg: Color = OmniChatColors.DialogDark,
    val scrimBg: Color = OmniChatColors.ScrimDark,
    val incomingBubble: Color = OmniChatColors.IncomingBubbleDark,
    val outgoingBubbleStart: Color = OmniChatColors.OutgoingBubbleDark,
    val outgoingBubbleEnd: Color = OmniChatColors.OutgoingBubbleDarkEnd,
    val spacingScale: Float = 1.0f,
    val cornerScale: Float = 1.0f,
    val reducedMotion: Boolean = false
)

val LocalLumaTokens = staticCompositionLocalOf { LumaTokens() }

object LumaTheme {
    val tokens: LumaTokens
        @Composable get() = LocalLumaTokens.current
}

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

    tertiary = OmniChatColors.LightGreen,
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

    error = OmniChatColors.LightRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E4),
    onErrorContainer = Color(0xFF5C0C08)
)

/**
 * Continuous rounded squircle geometry matching iOS 18 grouped cards, controls, and dialogs,
 * scaled dynamically by [cornerScale].
 */
fun buildLumaShapes(cornerScale: Float = 1.0f): Shapes {
    val s = cornerScale.coerceIn(0.65f, 1.35f)
    return Shapes(
        extraSmall = RoundedCornerShape((8f * s).dp),
        small = RoundedCornerShape((10f * s).dp),
        medium = RoundedCornerShape((14f * s).dp),
        large = RoundedCornerShape((18f * s).dp),
        extraLarge = RoundedCornerShape((28f * s).dp)
    )
}

val OmniChatShapes = buildLumaShapes(1.0f)

private fun buildLumaTokens(
    customization: LumaCustomization,
    effectiveReducedMotion: Boolean
): LumaTokens {
    val isDark = customization.isDarkTheme
    return LumaTokens(
        isDark = isDark,
        statusSuccess = if (isDark) OmniChatColors.PositiveGreen else OmniChatColors.LightGreen,
        statusWarning = if (isDark) OmniChatColors.SystemOrange else OmniChatColors.LightOrange,
        statusDestructive = if (isDark) OmniChatColors.MutedError else OmniChatColors.LightRed,
        statusInfo = if (isDark) OmniChatColors.SystemCyan else OmniChatColors.LightBluePrimary,
        stealthAccent = if (isDark) OmniChatColors.StealthAccentDark else OmniChatColors.StealthAccentLight,
        glassHeaderBg = if (isDark) OmniChatColors.GlassHeaderDark else OmniChatColors.GlassHeaderLight,
        glassBarBg = if (isDark) OmniChatColors.GlassBarDark else OmniChatColors.GlassBarLight,
        glassThumbBg = if (isDark) OmniChatColors.GlassThumbDark else OmniChatColors.GlassThumbLight,
        glassRim = if (isDark) OmniChatColors.GlassRimDark else OmniChatColors.GlassRimLight,
        sheetBg = if (isDark) OmniChatColors.SheetDark else OmniChatColors.SheetLight,
        dialogBg = if (isDark) OmniChatColors.DialogDark else OmniChatColors.DialogLight,
        scrimBg = OmniChatColors.ScrimDark,
        incomingBubble = if (isDark) OmniChatColors.IncomingBubbleDark else OmniChatColors.IncomingBubbleLight,
        outgoingBubbleStart = Color(if (isDark) customization.accent.darkColor else customization.accent.lightColor),
        outgoingBubbleEnd = Color(if (isDark) customization.accent.bubbleEndDark else customization.accent.bubbleEndLight),
        spacingScale = customization.uiDensity.spacingScale,
        cornerScale = customization.cornerStyle.cornerScale,
        reducedMotion = effectiveReducedMotion
    )
}

@Composable
fun OmniChatTheme(
    darkTheme: Boolean = true,
    customization: LumaCustomization = LumaCustomization(isDarkTheme = darkTheme),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemAnimDisabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            ) == 0f
        }.getOrDefault(false)
    }
    val effective = if (customization.isDarkTheme == darkTheme) customization else customization.copy(isDarkTheme = darkTheme)
    val effectiveReducedMotion = effective.reducedMotion || systemAnimDisabled
    val colorScheme = if (effective.isDarkTheme) {
        buildDarkColorScheme(effective)
    } else {
        buildLightColorScheme(effective)
    }
    val tokens = remember(effective, effectiveReducedMotion) {
        buildLumaTokens(effective, effectiveReducedMotion)
    }

    CompositionLocalProvider(
        LocalLumaCustomization provides effective,
        LocalLumaTokens provides tokens,
        LocalReducedMotion provides effectiveReducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildLumaTypography(effective.textSize),
            shapes = buildLumaShapes(tokens.cornerScale),
            content = content
        )
    }
}
