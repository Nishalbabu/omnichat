package com.omnichat.app.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

private val LUMA_LINK_PATTERN = Regex(
    "(https?://[^\\s<>()]+|www\\.[^\\s<>()]+|t\\.me/[A-Za-z0-9_/+]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}|(?<![A-Za-z0-9._])@[A-Za-z0-9_]{5,})"
)

/**
 * Converts URLs, `t.me/` handles, `@usernames`, and emails into interactive [LinkAnnotation.Url] spans
 * without intercepting long-press gestures on surrounding message text.
 */
fun buildLinkifiedMessageText(
    text: String,
    linkColor: Color,
    stripTracking: Boolean = true
): AnnotatedString {
    if (!text.contains("http", ignoreCase = true) &&
        !text.contains("www.", ignoreCase = true) &&
        !text.contains("t.me/", ignoreCase = true) &&
        !text.contains('@')
    ) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        LUMA_LINK_PATTERN.findAll(text).forEach { match ->
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')')) {
                raw = raw.dropLast(1)
                end--
            }
            if (raw.isEmpty()) return@forEach
            val resolvedUrl = resolveLinkUrl(raw)
            val targetUrl = if (stripTracking) sanitizeTrackingUrl(resolvedUrl) else resolvedUrl
            addLink(
                url = LinkAnnotation.Url(
                    url = targetUrl,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    )
                ),
                start = match.range.first,
                end = end
            )
        }
    }
}

/**
 * Formats TDLib text entities (bold, italic, underline, strikethrough, code/pre, blockquote,
 * tap-to-reveal spoilers, URLs, mentions) plus auto-detected fallback links.
 */
fun buildRichMessageText(
    text: String,
    entities: List<LumaTextEntity>,
    linkColor: Color,
    codeBg: Color,
    revealSpoilers: Boolean = false,
    stripTracking: Boolean = true
): AnnotatedString {
    if (entities.isEmpty()) return buildLinkifiedMessageText(text, linkColor, stripTracking)
    return buildAnnotatedString {
        append(text)
        val coveredUrlRanges = mutableListOf<IntRange>()
        entities.forEach { entity ->
            val start = entity.offset.coerceIn(0, text.length)
            val end = (entity.offset + entity.length).coerceIn(start, text.length)
            if (end <= start) return@forEach
            when (entity.kind) {
                LumaTextEntityKind.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                LumaTextEntityKind.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                LumaTextEntityKind.UNDERLINE -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                LumaTextEntityKind.STRIKE -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, end)
                LumaTextEntityKind.CODE, LumaTextEntityKind.PRE -> addStyle(
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg),
                    start,
                    end
                )
                LumaTextEntityKind.BLOCKQUOTE -> addStyle(
                    SpanStyle(fontStyle = FontStyle.Italic, background = codeBg.copy(alpha = 0.45f)),
                    start,
                    end
                )
                LumaTextEntityKind.SPOILER -> if (!revealSpoilers) {
                    addStyle(
                        SpanStyle(
                            color = Color.Transparent,
                            background = linkColor.copy(alpha = 0.55f)
                        ),
                        start,
                        end
                    )
                }
                LumaTextEntityKind.URL, LumaTextEntityKind.MENTION -> {
                    val raw = entity.extra?.takeIf { it.isNotBlank() } ?: text.substring(start, end)
                    val resolvedUrl = when {
                        raw.startsWith("http://", ignoreCase = true) ||
                            raw.startsWith("https://", ignoreCase = true) -> raw
                        raw.startsWith("@") -> "https://t.me/${raw.removePrefix("@")}"
                        raw.contains("@") && !raw.contains("/") -> "mailto:$raw"
                        else -> "https://$raw"
                    }
                    val targetUrl = if (stripTracking) sanitizeTrackingUrl(resolvedUrl) else resolvedUrl
                    coveredUrlRanges.add(start until end)
                    addLink(
                        url = LinkAnnotation.Url(
                            url = targetUrl,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        ),
                        start = start,
                        end = end
                    )
                }
            }
        }
        LUMA_LINK_PATTERN.findAll(text).forEach { match ->
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')')) {
                raw = raw.dropLast(1)
                end--
            }
            if (raw.isEmpty()) return@forEach
            val start = match.range.first
            val overlaps = coveredUrlRanges.any { r -> start < r.last + 1 && end > r.first }
            if (overlaps) return@forEach
            val resolvedFallback = resolveLinkUrl(raw)
            val targetUrl = if (stripTracking) sanitizeTrackingUrl(resolvedFallback) else resolvedFallback
            addLink(
                url = LinkAnnotation.Url(
                    url = targetUrl,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    )
                ),
                start = start,
                end = end
            )
        }
    }
}

private fun resolveLinkUrl(raw: String): String = when {
    raw.startsWith("http://", ignoreCase = true) ||
        raw.startsWith("https://", ignoreCase = true) -> raw
    raw.startsWith("www.", ignoreCase = true) -> "https://$raw"
    raw.startsWith("t.me/", ignoreCase = true) -> "https://$raw"
    raw.startsWith("@") -> "https://t.me/${raw.removePrefix("@")}"
    raw.contains("@") -> "mailto:$raw"
    else -> "https://$raw"
}

/**
 * Wraps the current draft (or inserts an empty pair) with markdown formatting markers.
 */
fun applyMarkdownToken(draft: String, marker: String): String {
    if (draft.isBlank()) return "$marker$marker"
    val trimmedEnd = draft.trimEnd()
    return if (trimmedEnd.endsWith(" ")) "$draft$marker$marker" else "$draft $marker$marker"
}
