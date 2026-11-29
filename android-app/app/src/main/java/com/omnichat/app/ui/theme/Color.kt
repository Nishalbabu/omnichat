package com.omnichat.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Authentic iOS 18 system dark & light color tokens for Luma.
 *
 * Dark: True OLED black (#000000), grouped systemGray6 (#1C1C1E), elevated systemGray5 (#2C2C2E),
 * systemBlue (#0A84FF), and hairline separator (#38383A).
 * Light: System grouped gray (#F2F2F7), pure white (#FFFFFF) cells, fill (#E5E5EA),
 * systemBlue (#007AFF), and separator (#C6C6C8).
 */
object OmniChatColors {
    // Dark canvas & grouped iOS 18 dark surfaces
    val Charcoal950 = Color(0xFF000000)
    val Charcoal900 = Color(0xFF1C1C1E)
    val Charcoal850 = Color(0xFF2C2C2E)
    val Charcoal800 = Color(0xFF3A3A3C)

    // Hairline iOS separators
    val BorderSubtle = Color(0xFF38383A)
    val BorderFocused = Color(0xFF48484A)

    // Dark text hierarchy
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0x99EBEBF5)
    val TextMuted = Color(0x5CEBEBF5)

    // iOS 18 system accents
    val MutedBlue = Color(0xFF0A84FF)
    val OnMutedBlue = Color(0xFFFFFFFF)
    val MutedBlueContainer = Color(0xFF112C4E)
    val OnMutedBlueContainer = Color(0xFFD6E9FF)
    val SystemCyan = Color(0xFF64D2FF)

    // Outgoing iMessage-style vibrant blues & incoming fills
    val OutgoingBubbleDark = Color(0xFF0A84FF)
    val OutgoingBubbleDarkEnd = Color(0xFF006AE6)
    val OutgoingBubbleLight = Color(0xFF007AFF)
    val OutgoingBubbleLightEnd = Color(0xFF0062CC)
    val IncomingBubbleDark = Color(0xFF262629)
    val IncomingBubbleLight = Color(0xFFE9E9EB)

    // Secondary accents & iOS semantic colors
    val MutedViolet = Color(0xFF5E5CE6)
    val OnMutedViolet = Color(0xFFFFFFFF)
    val MutedVioletContainer = Color(0xFF242352)
    val OnMutedVioletContainer = Color(0xFFE1E0FF)
    val PositiveGreen = Color(0xFF30D158)
    val SystemOrange = Color(0xFFFF9F0A)
    val SystemYellow = Color(0xFFFFD60A)
    val SystemTeal = Color(0xFF40C8E0)

    // iOS destructive red
    val MutedError = Color(0xFFFF453A)
    val OnMutedError = Color(0xFFFFFFFF)
    val MutedErrorContainer = Color(0xFF3B1514)
    val OnMutedErrorContainer = Color(0xFFFFD4D1)

    // Light palette (iOS 18 systemGroupedBackground + pure white grouped cells)
    val LightBackground = Color(0xFFF2F2F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE5E5EA)
    val LightTextPrimary = Color(0xFF000000)
    val LightTextSecondary = Color(0x993C3C43)
    val LightBorderSubtle = Color(0xFFC6C6C8)
    val LightBluePrimary = Color(0xFF007AFF)
    val LightBlueContainer = Color(0xFFDCEBFF)
    val LightOnBlueContainer = Color(0xFF003B7E)
    val LightVioletSecondary = Color(0xFF5856D6)
}
