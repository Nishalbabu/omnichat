package com.omnichat.app.ui.inbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.theme.OmniChatColors

/**
 * Visual styling tokens for each platform using OMNICHAT's own muted palette
 * and original geometric glyphs (no proprietary brand assets).
 */
data class PlatformVisualStyle(
    val accentColor: Color,
    val badgeBackground: Color,
    val badgeForeground: Color
)

@Composable
fun platformVisualStyle(platform: MessagingPlatform): PlatformVisualStyle {
    return when (platform) {
        MessagingPlatform.TELEGRAM,
        MessagingPlatform.WHATSAPP,
        MessagingPlatform.MESSENGER -> PlatformVisualStyle(
            accentColor = OmniChatColors.MutedBlue,
            badgeBackground = MaterialTheme.colorScheme.primaryContainer,
            badgeForeground = MaterialTheme.colorScheme.onPrimaryContainer
        )
        MessagingPlatform.INSTAGRAM,
        MessagingPlatform.DISCORD,
        MessagingPlatform.SLACK -> PlatformVisualStyle(
            accentColor = OmniChatColors.MutedViolet,
            badgeBackground = MaterialTheme.colorScheme.secondaryContainer,
            badgeForeground = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

/**
 * Original geometric glyph drawn with Compose Canvas to identify each
 * messaging category/platform cleanly without copying third-party logos.
 */
@Composable
fun OriginalPlatformGlyph(
    platform: MessagingPlatform,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(12.dp)) {
        val strokeWidth = size.minDimension * 0.14f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

        when (platform) {
            MessagingPlatform.TELEGRAM -> {
                // Minimal forward-arrow / paper-dart outline
                val path = Path().apply {
                    moveTo(size.width * 0.15f, size.height * 0.50f)
                    lineTo(size.width * 0.85f, size.height * 0.20f)
                    lineTo(size.width * 0.62f, size.height * 0.85f)
                    lineTo(size.width * 0.45f, size.height * 0.58f)
                    close()
                }
                drawPath(path = path, color = tint, style = stroke)
            }
            MessagingPlatform.WHATSAPP -> {
                // Simple rounded chat bubble outline
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.36f,
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.10f
                )
            }
            MessagingPlatform.INSTAGRAM -> {
                // Minimal rounded lens frame
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.15f, size.height * 0.15f),
                    size = Size(size.width * 0.70f, size.height * 0.70f),
                    cornerRadius = CornerRadius(size.minDimension * 0.22f),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.14f,
                    style = stroke
                )
            }
            MessagingPlatform.MESSENGER -> {
                // Minimal twin-line message pulse
                val path = Path().apply {
                    moveTo(size.width * 0.20f, size.height * 0.65f)
                    lineTo(size.width * 0.45f, size.height * 0.35f)
                    lineTo(size.width * 0.58f, size.height * 0.55f)
                    lineTo(size.width * 0.82f, size.height * 0.30f)
                }
                drawPath(path = path, color = tint, style = stroke)
            }
            MessagingPlatform.DISCORD -> {
                // Minimal twin-node headset/community badge
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.14f, size.height * 0.24f),
                    size = Size(size.width * 0.72f, size.height * 0.52f),
                    cornerRadius = CornerRadius(size.minDimension * 0.20f),
                    style = stroke
                )
                drawCircle(color = tint, radius = size.minDimension * 0.08f, center = Offset(size.width * 0.38f, size.height * 0.50f))
                drawCircle(color = tint, radius = size.minDimension * 0.08f, center = Offset(size.width * 0.62f, size.height * 0.50f))
            }
            MessagingPlatform.SLACK -> {
                // Minimal channel hash grid (#)
                drawLine(tint, Offset(size.width * 0.36f, size.height * 0.16f), Offset(size.width * 0.30f, size.height * 0.84f), strokeWidth)
                drawLine(tint, Offset(size.width * 0.68f, size.height * 0.16f), Offset(size.width * 0.62f, size.height * 0.84f), strokeWidth)
                drawLine(tint, Offset(size.width * 0.16f, size.height * 0.38f), Offset(size.width * 0.84f, size.height * 0.38f), strokeWidth)
                drawLine(tint, Offset(size.width * 0.16f, size.height * 0.64f), Offset(size.width * 0.84f, size.height * 0.64f), strokeWidth)
            }
        }
    }
}

/**
 * Muted pill pairing an original geometric icon with the platform's name.
 */
@Composable
fun PlatformTag(
    platform: MessagingPlatform,
    modifier: Modifier = Modifier
) {
    val style = platformVisualStyle(platform)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = style.badgeBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OriginalPlatformGlyph(
                platform = platform,
                tint = style.accentColor
            )
            Text(
                text = platform.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = style.badgeForeground
            )
        }
    }
}
