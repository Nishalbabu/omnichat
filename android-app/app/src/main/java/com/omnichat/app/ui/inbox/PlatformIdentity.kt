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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.theme.OmniChatColors

/**
 * Visual styling tokens using OMNICHAT's own muted palette and original geometric glyphs.
 */
data class PlatformVisualStyle(
    val accentColor: Color,
    val badgeBackground: Color,
    val badgeForeground: Color
)

@Composable
fun platformVisualStyle(platform: MessagingPlatform): PlatformVisualStyle {
    return when (platform) {
        MessagingPlatform.TELEGRAM -> PlatformVisualStyle(
            accentColor = OmniChatColors.MutedBlue,
            badgeBackground = MaterialTheme.colorScheme.primaryContainer,
            badgeForeground = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/**
 * Minimal paper-dart geometric glyph rendered via Compose Canvas (no proprietary logos).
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
                val path = Path().apply {
                    moveTo(size.width * 0.15f, size.height * 0.50f)
                    lineTo(size.width * 0.85f, size.height * 0.20f)
                    lineTo(size.width * 0.62f, size.height * 0.85f)
                    lineTo(size.width * 0.45f, size.height * 0.58f)
                    close()
                }
                drawPath(path = path, color = tint, style = stroke)
            }
        }
    }
}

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
        border = BorderStroke(1.dp, style.accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OriginalPlatformGlyph(
                platform = platform,
                tint = style.badgeForeground
            )
            Text(
                text = platform.shortTag,
                style = MaterialTheme.typography.labelMedium,
                color = style.badgeForeground
            )
        }
    }
}
