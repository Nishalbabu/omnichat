package com.omnichat.app

import com.omnichat.app.ui.chat.AttachmentPlaceholderOption
import com.omnichat.app.ui.chat.BotInlineButton
import com.omnichat.app.ui.chat.ChatDisplayRow
import com.omnichat.app.ui.chat.ChatFilterKind
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.decodeBotButtonRows
import com.omnichat.app.ui.chat.encodeBotButtonRows
import com.omnichat.app.ui.chat.filterChatDisplayRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Milestone26FeaturesTest {

    @Test
    fun `bot inline keyboard serialization preserves rows callbacks and urls`() {
        val original = listOf(
            listOf(
                BotInlineButton(text = "Confirm", callbackData = "act:ok"),
                BotInlineButton(text = "Docs", url = "https://example.com")
            ),
            listOf(
                BotInlineButton(text = "Cancel", callbackData = "act:no")
            )
        )
        val json = encodeBotButtonRows(original)
        val decoded = decodeBotButtonRows(json)
        assertEquals(2, decoded.size)
        assertEquals("Confirm", decoded[0][0].text)
        assertEquals("act:ok", decoded[0][0].callbackData)
        assertNull(decoded[0][0].url)
        assertEquals("https://example.com", decoded[0][1].url)
        assertEquals("act:no", decoded[1][0].callbackData)
        assertNull(encodeBotButtonRows(emptyList()))
    }

    @Test
    fun `video note is included in media filter and new composer attachments exist`() {
        val msg = ChatMessage(
            id = "m1",
            conversationId = "tg_1",
            text = "",
            timestamp = "18:00",
            sortTimestampMillis = 1000L,
            isOutgoing = false,
            media = ChatMediaInfo(type = MessageMediaType.VIDEO_NOTE, durationSecs = 9)
        )
        val rows = listOf(
            ChatDisplayRow(
                message = msg,
                dateHeaderLabel = null,
                isGroupedWithPrev = false,
                isGroupedWithNext = false,
                canReply = true,
                senderDisplay = "Alex",
                senderInitials = "AL"
            )
        )
        assertEquals(1, filterChatDisplayRows(rows, ChatFilterKind.MEDIA).size)
        val opts = AttachmentPlaceholderOption.entries.toSet()
        assertTrue(opts.contains(AttachmentPlaceholderOption.STICKER_GIF))
        assertTrue(opts.contains(AttachmentPlaceholderOption.LOCATION))
        assertTrue(opts.contains(AttachmentPlaceholderOption.CONTACT))
    }
}
