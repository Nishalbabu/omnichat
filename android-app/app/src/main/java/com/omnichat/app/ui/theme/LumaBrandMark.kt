package com.omnichat.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Original Luma dark-mode tinted iOS 18 emblem: obsidian glass squircle with
 * subtle cyan rim and luminous swift-wing messaging mark.
 */
@Composable
fun LumaBrandMark(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.24f

        // Obsidian tinted squircle tile
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF171E2E), Color(0xFF07090F)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(corner, corner),
            size = Size(w, h)
        )

        // Subtle ambient blue aura behind glyph
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4D0A84FF), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = w * 0.46f
            ),
            radius = w * 0.46f,
            center = Offset(w * 0.5f, h * 0.48f)
        )

        // Metallic dark-mode tinted glass rim
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0x7070D7FF), Color(0x18FFFFFF), Color(0x450A84FF)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(corner, corner),
            size = Size(w, h),
            style = Stroke(width = w * 0.025f)
        )

        // Swift luminous Luma mark
        val wing = Path().apply {
            moveTo(w * 0.74f, h * 0.29f)
            lineTo(w * 0.61f, h * 0.72f)
            lineTo(w * 0.48f, h * 0.59f)
            lineTo(w * 0.39f, h * 0.67f)
            lineTo(w * 0.39f, h * 0.54f)
            lineTo(w * 0.25f, h * 0.47f)
            close()
        }
        drawPath(
            path = wing,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF70D7FF), Color(0xFF0A84FF)),
                start = Offset(w * 0.25f, h * 0.30f),
                end = Offset(w * 0.72f, h * 0.72f)
            )
        )

        // Inner highlight ridge
        val facet = Path().apply {
            moveTo(w * 0.68f, h * 0.34f)
            lineTo(w * 0.44f, h * 0.54f)
            lineTo(w * 0.41f, h * 0.63f)
            lineTo(w * 0.42f, h * 0.52f)
            close()
        }
        drawPath(
            path = facet,
            color = Color(0xFFDDF6FF)
        )
    }
}

/**
 * Clean iOS curved reply arrow rendered via Canvas so zero extended icon deps are needed.
 */
@Composable
fun IosReplyIcon(
    tint: Color,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f

        val arrowHead = Path().apply {
            moveTo(w * 0.42f, h * 0.24f)
            lineTo(w * 0.16f, h * 0.46f)
            lineTo(w * 0.42f, h * 0.68f)
        }
        drawPath(
            path = arrowHead,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val curve = Path().apply {
            moveTo(w * 0.18f, h * 0.46f)
            lineTo(w * 0.58f, h * 0.46f)
            cubicTo(w * 0.78f, h * 0.46f, w * 0.86f, h * 0.58f, w * 0.86f, h * 0.78f)
        }
        drawPath(
            path = curve,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
