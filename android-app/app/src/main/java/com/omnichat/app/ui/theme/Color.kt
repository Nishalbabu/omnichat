package com.omnichat.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized color tokens for OMNICHAT.
 *
 * Design direction:
 * - Deep charcoal backgrounds for low eye strain and high focus
 * - Muted blue and violet accents without harsh neon saturation
 * - Subtle slate borders to separate surfaces without heavy drop shadows
 */
object OmniChatColors {
    // Deep charcoal backgrounds & layered matte surfaces
    val Charcoal950 = Color(0xFF0C0E12)
    val Charcoal900 = Color(0xFF13161D)
    val Charcoal850 = Color(0xFF191D26)
    val Charcoal800 = Color(0xFF212632)

    // Subtle borders & dividers
    val BorderSubtle = Color(0xFF282F3D)
    val BorderFocused = Color(0xFF3A4356)

    // Neutral text hierarchy (soft off-white to prevent harsh glare)
    val TextPrimary = Color(0xFFE6EAF2)
    val TextSecondary = Color(0xFF9AA4B8)
    val TextMuted = Color(0xFF6B758A)

    // Primary accent: Muted Blue
    val MutedBlue = Color(0xFF6E93D6)
    val OnMutedBlue = Color(0xFF0B1528)
    val MutedBlueContainer = Color(0xFF1B273D)
    val OnMutedBlueContainer = Color(0xFFC7DAFA)

    // Secondary / Tertiary accent: Muted Violet
    val MutedViolet = Color(0xFF9584D6)
    val OnMutedViolet = Color(0xFF17102E)
    val MutedVioletContainer = Color(0xFF251F3D)
    val OnMutedVioletContainer = Color(0xFFDCD4FA)

    // Muted semantic error tones
    val MutedError = Color(0xFFD97B7B)
    val OnMutedError = Color(0xFF2B0E0E)
    val MutedErrorContainer = Color(0xFF3A1B1E)
    val OnMutedErrorContainer = Color(0xFFF6CACA)

    // Optional light fallback tokens (if light mode is explicitly requested)
    val LightBackground = Color(0xFFF6F7FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFECEFF5)
    val LightTextPrimary = Color(0xFF13161D)
    val LightTextSecondary = Color(0xFF525D73)
    val LightBorderSubtle = Color(0xFFDCE1EB)
    val LightBluePrimary = Color(0xFF3F66AD)
    val LightVioletSecondary = Color(0xFF6A5AA8)
}
