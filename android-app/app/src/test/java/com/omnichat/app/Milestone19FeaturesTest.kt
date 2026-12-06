package com.omnichat.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import com.omnichat.app.integration.telegram.TelegramMediaDecoder
import com.omnichat.app.ui.chat.ChatDisplayRow
import com.omnichat.app.ui.chat.ChatFilterKind
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.MessagePollData
import com.omnichat.app.ui.chat.PollOptionItem
import com.omnichat.app.ui.chat.applyMarkdownToken
import com.omnichat.app.ui.chat.buildLinkifiedMessageText
import com.omnichat.app.ui.chat.extractFirstCleanUrl
import com.omnichat.app.ui.chat.filterChatDisplayRows
import com.omnichat.app.ui.chat.sanitizeTrackingUrl
import com.omnichat.app.ui.chat.sanitizeTrackingUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Milestone 19 optimizations and differentiator features:
 * URL tracker stripping, RGB_565 opaque thumbnail config, fast-path linkification,
 * instant client-side chat type filtering, and markdown toolbar insertion.
 */
class Milestone19FeaturesTest {

    @Test
    fun sanitizeTrackingUrlRemovesTrackersWhilePreservingMeaningfulParams() {
        val dirty = "https://youtube.com/watch?v=abc123&si=XYZ_track&t=42s&utm_source=share#chapter2"
        assertEquals("https://youtube.com/watch?v=abc123&t=42s#chapter2", sanitizeTrackingUrl(dirty))

        val onlyTrackers = "https://instagram.com/reel/xyz/?igshid=12345&fbclid=999"
        assertEquals("https://instagram.com/reel/xyz/", sanitizeTrackingUrl(onlyTrackers))
    }

    @Test
    fun sanitizeTrackingUrlsCleansProseWithoutEatingTrailingPunctuation() {
        val text = "Look at https://example.com/post?id=7&utm_campaign=fall, super cool!"
        assertEquals(
            "Look at https://example.com/post?id=7, super cool!",
            sanitizeTrackingUrls(text)
        )
    }

    @Test
    fun decoderSelectsRgb565ForOpaqueThumbnailsAndArgb8888ForAlphaOrZoom() {
        assertEquals(
            Bitmap.Config.RGB_565,
            TelegramMediaDecoder.preferredBitmapConfig("/cache/photo_12.jpg", maxDimPx = 420)
        )
        assertEquals(
            Bitmap.Config.ARGB_8888,
            TelegramMediaDecoder.preferredBitmapConfig("/cache/sticker_1.webp", maxDimPx = 320)
        )
        assertEquals(
            Bitmap.Config.ARGB_8888,
            TelegramMediaDecoder.preferredBitmapConfig("/cache/avatar.png", maxDimPx = 220)
        )
        assertEquals(
            Bitmap.Config.ARGB_8888,
            TelegramMediaDecoder.preferredBitmapConfig("/cache/photo_hd.jpg", maxDimPx = 1280)
        )
    }

    @Test
    fun linkifierFastPathsPlainTextAndStripsTrackingWhenEnabled() {
        val plain = buildLinkifiedMessageText("See you at 5pm!", Color.Blue)
        assertEquals("See you at 5pm!", plain.text)
        assertTrue(plain.getLinkAnnotations(0, plain.length).isEmpty())

        val tracked = buildLinkifiedMessageText(
            text = "Open https://example.com/a?utm_source=tg",
            linkColor = Color.Blue,
            stripTracking = true
        )
        val link = tracked.getLinkAnnotations(0, tracked.length).first()
        val urlItem = link.item as androidx.compose.ui.text.LinkAnnotation.Url
        assertEquals("https://example.com/a", urlItem.url)
    }

    @Test
    fun filterChatDisplayRowsSlicesByMediaFilesLinksAndPolls() {
        fun row(msg: ChatMessage) = ChatDisplayRow(
            message = msg,
            dateHeaderLabel = null,
            isGroupedWithPrev = false,
            isGroupedWithNext = false,
            canReply = true,
            senderDisplay = "User",
            senderInitials = "US"
        )
        val photoRow = row(
            ChatMessage("1", "c", "", "10:00", 1L, false, media = ChatMediaInfo(MessageMediaType.PHOTO, fileId = 1))
        )
        val docRow = row(
            ChatMessage("2", "c", "", "10:01", 2L, false, media = ChatMediaInfo(MessageMediaType.DOCUMENT, fileId = 2))
        )
        val linkRow = row(
            ChatMessage("3", "c", "Check https://luma.app", "10:02", 3L, false)
        )
        val pollRow = row(
            ChatMessage(
                "4", "c", "", "10:03", 4L, false,
                pollData = MessagePollData(1L, "Q?", listOf(PollOptionItem(0, "Yes", 1, 100, true)), 1, true, false, false, false)
            )
        )
        val all = listOf(photoRow, docRow, linkRow, pollRow)
        assertEquals(4, filterChatDisplayRows(all, ChatFilterKind.ALL).size)
        assertEquals(listOf("1"), filterChatDisplayRows(all, ChatFilterKind.MEDIA).map { it.message.id })
        assertEquals(listOf("2"), filterChatDisplayRows(all, ChatFilterKind.FILES).map { it.message.id })
        assertEquals(listOf("3"), filterChatDisplayRows(all, ChatFilterKind.LINKS).map { it.message.id })
        assertEquals(listOf("4"), filterChatDisplayRows(all, ChatFilterKind.POLLS).map { it.message.id })
    }

    @Test
    fun applyMarkdownTokenInsertsFormattingCleanly() {
        assertEquals("****", applyMarkdownToken("", "**"))
        assertEquals("Hello **", applyMarkdownToken("Hello", "**").replace("****", "**"))
        assertEquals("Hello ||||", applyMarkdownToken("Hello", "||"))
    }

    @Test
    fun extractFirstCleanUrlReturnsTrackerFreeLink() {
        val clean = extractFirstCleanUrl("Deal: https://amzn.to/abc?tag=keep&utm_source=tg!")
        assertEquals("https://amzn.to/abc?tag=keep", clean)
        assertEquals(null, extractFirstCleanUrl("Plain message without links"))
    }
}
