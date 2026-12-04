package com.omnichat.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageReactionItem
import com.omnichat.app.ui.chat.buildLinkifiedMessageText
import com.omnichat.app.ui.chat.decodeReactions
import com.omnichat.app.ui.chat.encodeReactions
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.screens.formatTransferSpeed
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Milestone 15 & 16 features:
 * emoji reaction codec, clickable URL/@handle/email linkification, download speed formatting,
 * live chat action/presence formatting, and edited/pinned/replied/forwarded message mapping.
 */
class Milestone15And16FeaturesTest {

    @Test
    fun reactionsEncodeAndDecodeRoundTripPreservesCountsAndChosenState() {
        assertNull(encodeReactions(emptyList()))
        assertTrue(decodeReactions(null).isEmpty())
        assertTrue(decodeReactions("").isEmpty())

        val input = listOf(
            MessageReactionItem(emoji = "❤️", count = 5, isChosen = true),
            MessageReactionItem(emoji = "🔥", count = 12, isChosen = false),
            MessageReactionItem(emoji = "👍", count = 1, isChosen = true)
        )
        val encoded = encodeReactions(input)
        val decoded = decodeReactions(encoded)
        assertEquals(input, decoded)
    }

    @Test
    fun buildLinkifiedMessageTextDetectsUrlsTelegramHandlesAndEmails() {
        val sample = "Check https://example.com/docs, www.kotlinlang.org, t.me/omnichat, @nishal_dev and hi@luma.app!"
        val annotated = buildLinkifiedMessageText(sample, Color.Blue)
        val links = annotated.getLinkAnnotations(0, annotated.length)

        val urls = links.mapNotNull { (it.item as? LinkAnnotation.Url)?.url }
        assertEquals(
            listOf(
                "https://example.com/docs",
                "https://www.kotlinlang.org",
                "https://t.me/omnichat",
                "https://t.me/nishal_dev",
                "mailto:hi@luma.app"
            ),
            urls
        )
    }

    @Test
    fun formatTransferSpeedAndFileProgressHandleBoundaries() {
        assertEquals("", formatTransferSpeed(0L))
        assertEquals("512 KB/s", formatTransferSpeed(512 * 1024L))
        assertEquals("4.5 MB/s", formatTransferSpeed((4.5 * 1024 * 1024).toLong()))

        val fileState = TelegramFileState(
            fileId = 1,
            isDownloading = true,
            downloadedBytes = 250L,
            expectedBytes = 1000L,
            speedBytesPerSec = 1024 * 1024L
        )
        assertEquals(0.25f, fileState.progress, 0.001f)
    }

    @Test
    fun chatActionAndUserPresenceFormatCleanStatusStrings() {
        assertEquals("typing...", TelegramMapper.formatChatActionLabel(TdApi.ChatActionTyping()))
        assertEquals("recording voice...", TelegramMapper.formatChatActionLabel(TdApi.ChatActionRecordingVoiceNote()))
        assertEquals("sending photo...", TelegramMapper.formatChatActionLabel(TdApi.ChatActionUploadingPhoto(40)))
        assertNull(TelegramMapper.formatChatActionLabel(TdApi.ChatActionCancel()))

        assertEquals("Online", TelegramMapper.formatUserStatusLabel(TdApi.UserStatusOnline(2000), nowSecs = 1000L))
        assertEquals("last seen recently", TelegramMapper.formatUserStatusLabel(TdApi.UserStatusRecently(false)))
        assertEquals("last seen 5m ago", TelegramMapper.formatUserStatusLabel(TdApi.UserStatusOffline(1000), nowSecs = 1300L))
    }

    @Test
    fun editedPinnedReplyAndForwardFieldsRoundTripThroughEntityAndTdMapper() {
        val tdMsg = TdApi.Message().apply {
            id = 888L
            chatId = 123L
            isOutgoing = true
            isPinned = true
            date = 1764320000
            editDate = 1764320120
            content = TdApi.MessageText(TdApi.FormattedText("Updated text", emptyArray()), null, null)
            replyTo = TdApi.MessageReplyToMessage().apply {
                messageId = 777L
                content = TdApi.MessageText(TdApi.FormattedText("Original question", emptyArray()), null, null)
            }
            forwardInfo = TdApi.MessageForwardInfo().apply {
                origin = TdApi.MessageOriginHiddenUser("Aarav")
            }
        }
        val entity = TelegramMapper.mapMessageToEntity(tdMsg, lastReadOutboxMessageId = 900L)
        assertTrue(entity.isEdited)
        assertTrue(entity.isPinned)
        assertEquals(777L, entity.replyToMessageId)
        assertEquals("Original question", entity.replyPreviewText)
        assertEquals("Aarav", entity.forwardFromName)

        val uiModel = entity.toUiModel()
        val backToEntity = uiModel.toEntity()
        assertEquals(entity.isEdited, backToEntity.isEdited)
        assertEquals(entity.isPinned, backToEntity.isPinned)
        assertEquals(entity.replyToMessageId, backToEntity.replyToMessageId)
        assertEquals(entity.replyPreviewText, backToEntity.replyPreviewText)
        assertEquals(entity.forwardFromName, backToEntity.forwardFromName)

        val plainMsg = ChatMessage(
            id = "m1",
            conversationId = "c1",
            text = "Plain",
            timestamp = "12:00",
            sortTimestampMillis = 1000L,
            isOutgoing = false,
            origin = DataOriginLabel.INTEGRATION
        )
        assertFalse(plainMsg.toEntity().toUiModel().isEdited)
    }
}
