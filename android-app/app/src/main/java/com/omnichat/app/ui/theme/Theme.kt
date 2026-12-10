package com.omnichat.app.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omnichat.app.data.preferences.LumaAvatarShape
import com.omnichat.app.data.preferences.LumaBubbleFill
import com.omnichat.app.data.preferences.LumaChatHeaderStyle
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaTabBarStyle
import com.omnichat.app.data.preferences.LumaThemePreset
import com.omnichat.app.data.preferences.LumaTimestampStyle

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
    val incomingBubbleBorder: Color = Color(0x17FFFFFF),
    val outgoingBubbleStart: Color = OmniChatColors.OutgoingBubbleDark,
    val outgoingBubbleEnd: Color = OmniChatColors.OutgoingBubbleDarkEnd,
    val onAccentContent: Color = Color.White,
    val cardBorder: Color = OmniChatColors.BorderSubtle,
    val avatarShape: Shape = CircleShape,
    val bubbleCornerDp: Dp = 18.dp,
    val bubbleFill: LumaBubbleFill = LumaBubbleFill.GRADIENT,
    val timestampStyle: LumaTimestampStyle = LumaTimestampStyle.INLINE,
    val chatHeaderStyle: LumaChatHeaderStyle = LumaChatHeaderStyle.DYNAMIC,
    val tabBarStyle: LumaTabBarStyle = LumaTabBarStyle.FLOATING_PILL,
    val preset: LumaThemePreset = LumaThemePreset.CLASSIC,
    val spacingScale: Float = 1.0f,
    val cornerScale: Float = 1.0f,
    val reducedMotion: Boolean = false
)

fun computeContrastOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.33f) Color(0xFF0A1014) else Color.White

val LocalLumaTokens = staticCompositionLocalOf { LumaTokens() }

object LumaTheme {
    val tokens: LumaTokens
        @Composable get() = LocalLumaTokens.current
}

private fun buildDarkColorScheme(customization: LumaCustomization): androidx.compose.material3.ColorScheme {
    val accent = Color(customization.accent.darkColor)
    val onAccent = computeContrastOnAccent(accent)
    val preset = customization.themePreset
    val bg = Color(preset.darkBg)
    val surf = Color(preset.darkSurface)
    val surfVar = Color(preset.darkSurfaceVar)
    return darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.22f),
        onPrimaryContainer = OmniChatColors.OnMutedBlueContainer,

        secondary = OmniChatColors.MutedViolet,
        onSecondary = OmniChatColors.OnMutedViolet,
        secondaryContainer = OmniChatColors.MutedVioletContainer,
        onSecondaryContainer = OmniChatColors.OnMutedVioletContainer,

        tertiary = OmniChatColors.PositiveGreen,
        onTertiary = Color(0xFF052910),
        tertiaryContainer = Color(0xFF13331C),
        onTertiaryContainer = Color(0xFFC5F7D2),

        background = bg,
        onBackground = OmniChatColors.TextPrimary,

        surface = surf,
        onSurface = OmniChatColors.TextPrimary,
        surfaceVariant = surfVar,
        onSurfaceVariant = OmniChatColors.TextSecondary,

        surfaceContainerLowest = bg,
        surfaceContainerLow = surf,
        surfaceContainer = surfVar,
        surfaceContainerHigh = OmniChatColors.Charcoal800,
        surfaceContainerHighest = Color(0xFF444448),

        outline = OmniChatColors.BorderFocused,
        outlineVariant = OmniChatColors.BorderSubtle,

        error = OmniChatColors.MutedError,
        onError = OmniChatColors.OnMutedError,
        errorContainer = OmniChatColors.MutedErrorContainer,
        onErrorContainer = OmniChatColors.OnMutedErrorContainer
    )
}

private fun buildLightColorScheme(customization: LumaCustomization): androidx.compose.material3.ColorScheme {
    val accent = Color(customization.accent.lightColor)
    val onAccent = computeContrastOnAccent(accent)
    val preset = customization.themePreset
    val bg = Color(preset.lightBg)
    val surf = Color(preset.lightSurface)
    val surfVar = Color(preset.lightSurfaceVar)
    return lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.16f),
        onPrimaryContainer = OmniChatColors.LightOnBlueContainer,

        secondary = OmniChatColors.LightVioletSecondary,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE7E6FA),
        onSecondaryContainer = Color(0xFF1E1C66),

        tertiary = OmniChatColors.LightGreen,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDDF9E2),
        onTertiaryContainer = Color(0xFF083913),

        background = bg,
        onBackground = OmniChatColors.LightTextPrimary,

        surface = surf,
        onSurface = OmniChatColors.LightTextPrimary,
        surfaceVariant = surfVar,
        onSurfaceVariant = OmniChatColors.LightTextSecondary,

        surfaceContainerLowest = surf,
        surfaceContainerLow = bg,
        surfaceContainer = surfVar,
        surfaceContainerHigh = Color(0xFFDADAE0),
        surfaceContainerHighest = Color(0xFFD1D1D6),

        outline = Color(0xFFB8B8BE),
        outlineVariant = OmniChatColors.LightBorderSubtle,

        error = OmniChatColors.LightRed,
        onError = Color.White,
        errorContainer = Color(0xFFFFE5E4),
        onErrorContainer = Color(0xFF5C0C08)
    )
}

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
    val preset = customization.themePreset
    val accent = Color(if (isDark) customization.accent.darkColor else customization.accent.lightColor)
    val avatarShape = when (customization.avatarShape) {
        LumaAvatarShape.CIRCLE -> CircleShape
        LumaAvatarShape.SQUIRCLE,
        LumaAvatarShape.ROUNDED -> RoundedCornerShape(percent = customization.avatarShape.cornerPercent)
    }
    return LumaTokens(
        isDark = isDark,
        statusSuccess = if (isDark) OmniChatColors.PositiveGreen else OmniChatColors.LightGreen,
        statusWarning = if (isDark) OmniChatColors.SystemOrange else OmniChatColors.LightOrange,
        statusDestructive = if (isDark) OmniChatColors.MutedError else OmniChatColors.LightRed,
        statusInfo = if (isDark) OmniChatColors.SystemCyan else OmniChatColors.LightBluePrimary,
        stealthAccent = if (isDark) OmniChatColors.StealthAccentDark else OmniChatColors.StealthAccentLight,
        glassHeaderBg = if (isDark) Color(preset.darkBg).copy(alpha = 0.90f) else Color(preset.lightSurface).copy(alpha = 0.94f),
        glassBarBg = if (isDark) Color(preset.darkSurface).copy(alpha = 0.92f) else Color(preset.lightSurface).copy(alpha = 0.94f),
        glassThumbBg = if (isDark) Color(preset.darkSurfaceVar) else OmniChatColors.GlassThumbLight,
        glassRim = if (isDark) OmniChatColors.GlassRimDark else OmniChatColors.GlassRimLight,
        sheetBg = if (isDark) Color(preset.darkSurface).copy(alpha = 0.96f) else Color(preset.lightSurface).copy(alpha = 0.98f),
        dialogBg = if (isDark) Color(preset.darkSurface).copy(alpha = 0.97f) else Color(preset.lightSurface).copy(alpha = 0.98f),
        scrimBg = OmniChatColors.ScrimDark,
        incomingBubble = if (isDark) Color(preset.darkSurfaceVar) else OmniChatColors.IncomingBubbleLight,
        incomingBubbleBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
        outgoingBubbleStart = accent,
        outgoingBubbleEnd = Color(if (isDark) customization.accent.bubbleEndDark else customization.accent.bubbleEndLight),
        onAccentContent = computeContrastOnAccent(accent),
        cardBorder = if (isDark) OmniChatColors.BorderSubtle.copy(alpha = 0.65f) else OmniChatColors.LightBorderSubtle.copy(alpha = 0.55f),
        avatarShape = avatarShape,
        bubbleCornerDp = (18f * customization.cornerStyle.cornerScale).coerceIn(10f, 24f).dp,
        bubbleFill = customization.bubbleFill,
        timestampStyle = customization.timestampStyle,
        chatHeaderStyle = customization.chatHeaderStyle,
        tabBarStyle = customization.tabBarStyle,
        preset = preset,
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
            typography = buildLumaTypography(effective.textSize, effective.fontFamily),
            shapes = buildLumaShapes(tokens.cornerScale),
            content = content
        )
    }
}
