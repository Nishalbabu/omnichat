package com.omnichat.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Refined iOS-inspired dark & light color system for OMNICHAT.
 *
 * - True deep obsidian dark canvas with layered grouped slate cards
 * - Crisp iOS-inspired System Blue primary tint & subtle emerald positive indicators
 * - Hairline separator tokens cleanly separating grouped cards without heavy drop shadows
 */
object OmniChatColors {
    // Dark canvas & grouped elevated matte surfaces (inspired by iOS Dark)
    val Charcoal950 = Color(0xFF000000)
    val Charcoal900 = Color(0xFF111318)
    val Charcoal850 = Color(0xFF1A1D24)
    val Charcoal800 = Color(0xFF232732)

    // Hairline borders & subtle dividers
    val BorderSubtle = Color(0xFF262A36)
    val BorderFocused = Color(0xFF3E475B)

    // Soft crisp text hierarchy
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFF9BA3B4)
    val TextMuted = Color(0xFF6B7385)

    // Primary accent: iOS-inspired System Blue
    val MutedBlue = Color(0xFF409CFF)
    val OnMutedBlue = Color(0xFFFFFFFF)
    val MutedBlueContainer = Color(0xFF163257)
    val OnMutedBlueContainer = Color(0xFFD5E8FF)
    val OutgoingBubbleDark = Color(0xFF1B64D8)
    val OutgoingBubbleLight = Color(0xFF007AFF)

    // Secondary accent: Calm Indigo/Violet & Positive Mint
    val MutedViolet = Color(0xFF7D7AFF)
    val OnMutedViolet = Color(0xFFFFFFFF)
    val MutedVioletContainer = Color(0xFF221F44)
    val OnMutedVioletContainer = Color(0xFFE0DFFF)
    val PositiveGreen = Color(0xFF30D158)

    // Refined semantic error tones
    val MutedError = Color(0xFFFF453A)
    val OnMutedError = Color(0xFFFFFFFF)
    val MutedErrorContainer = Color(0xFF3A181A)
    val OnMutedErrorContainer = Color(0xFFFFD6D3)

    // Light palette (clean iOS grouped off-white + crisp white inset rows)
    val LightBackground = Color(0xFFF2F2F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE9E9EF)
    val LightTextPrimary = Color(0xFF111216)
    val LightTextSecondary = Color(0xFF6C6C72)
    val LightBorderSubtle = Color(0xFFDCDCE2)
    val LightBluePrimary = Color(0xFF007AFF)
    val LightBlueContainer = Color(0xFFDCEBFF)
    val LightOnBlueContainer = Color(0xFF003B7E)
    val LightVioletSecondary = Color(0xFF5856D6)
}
