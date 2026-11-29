package com.omnichat.app

import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.integration.telegram.TelegramMediaDecoder
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.formatFileSize
import com.omnichat.app.ui.chat.formatMediaDuration
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.DataOriginLabel
import io.github.tdlibandroid.ktx.TdException
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Telegram TDLib chat/message mapping, delivery/read states, and error translation.
 */
class TelegramMapperTest {

    @Test
    fun conversationIdAndMessageIdExtractionWorkRoundTrip() {
        val convId = TelegramMapper.conversationIdFor(-100123456L)
        assertEquals("tg_-100123456", convId)
        assertEquals(-100123456L, TelegramMapper.extractChatId(convId))
        assertNull(TelegramMapper.extractChatId("conv_1"))

        assertEquals(99L, TelegramMapper.extractMessageId("tg_msg_555_99"))
        assertNull(TelegramMapper.extractMessageId("out_tg_555_12345"))
    }

    @Test
    fun mapChatCategoryMapsPrivateGroupsAndChannels() {
        assertEquals(ConversationCategory.PERSONAL, TelegramMapper.mapChatCategory(TdApi.ChatTypePrivate(1L)))
        assertEquals(ConversationCategory.PERSONAL, TelegramMapper.mapChatCategory(TdApi.ChatTypeSecret(1, 2L)))
        assertEquals(ConversationCategory.GROUPS, TelegramMapper.mapChatCategory(TdApi.ChatTypeBasicGroup(10L)))
        assertEquals(ConversationCategory.GROUPS, TelegramMapper.mapChatCategory(TdApi.ChatTypeSupergroup(20L, false)))
        assertEquals(ConversationCategory.WORK, TelegramMapper.mapChatCategory(TdApi.ChatTypeSupergroup(30L, true)))
    }

    @Test
    fun extractMessagePreviewHandlesTextMediaAndEmptyContent() {
        val textContent = TdApi.MessageText(TdApi.FormattedText("Hello from TDLib", emptyArray()), null, null)
        assertEquals("Hello from TDLib", TelegramMapper.extractMessagePreview(textContent))

        val photoCaption = TdApi.MessagePhoto(null, null, TdApi.FormattedText("Sunrise", emptyArray()), false, false, false)
        assertEquals("[Photo] Sunrise", TelegramMapper.extractMessagePreview(photoCaption))

        assertEquals("[Sticker]", TelegramMapper.extractMessagePreview(TdApi.MessageSticker()))
        assertEquals("[Message unavailable]", TelegramMapper.extractMessagePreview(null))
    }

    @Test
    fun mapMessageToEntityMarksOriginAndHonestSentVsReadStatus() {
        val unreadOutgoing = TdApi.Message().apply {
            id = 120L
            chatId = 555L
            isOutgoing = true
            date = 1764320000
            content = TdApi.MessageText(TdApi.FormattedText("Test real send", emptyArray()), null, null)
        }
        val sentEntity = TelegramMapper.mapMessageToEntity(unreadOutgoing, lastReadOutboxMessageId = 100L)
        assertEquals("tg_msg_555_120", sentEntity.id)
        assertEquals("tg_555", sentEntity.conversationId)
        assertTrue(sentEntity.isOutgoing)
        assertEquals(DataOriginLabel.INTEGRATION.name, sentEntity.originName)
        assertEquals(MessageDeliveryStatus.SENT.name, sentEntity.deliveryStatusName)

        val readEntity = TelegramMapper.mapMessageToEntity(unreadOutgoing, lastReadOutboxMessageId = 120L)
        assertEquals(MessageDeliveryStatus.READ.name, readEntity.deliveryStatusName)

        val pendingOutgoing = TdApi.Message().apply {
            id = 121L
            chatId = 555L
            isOutgoing = true
            date = 1764320005
            sendingState = TdApi.MessageSendingStatePending(1)
            content = TdApi.MessageText(TdApi.FormattedText("Sending", emptyArray()), null, null)
        }
        assertEquals(
            MessageDeliveryStatus.SENDING.name,
            TelegramMapper.mapMessageToEntity(pendingOutgoing).deliveryStatusName
        )
    }

    @Test
    fun formatTelegramErrorTranslatesFloodWaitAndAuthErrors() {
        val flood = TdException(429, "FLOOD_WAIT_45")
        assertTrue(TelegramMapper.formatTelegramError(flood).contains("45 seconds"))

        val invalidPhone = TdException(400, "PHONE_NUMBER_INVALID")
        assertTrue(TelegramMapper.formatTelegramError(invalidPhone).contains("country code"))

        val unauthorized = TdException(401, "UNAUTHORIZED")
        assertTrue(TelegramMapper.formatTelegramError(unauthorized).contains("session expired"))
    }

    @Test
    fun extractsRichPhotoDocumentVoiceAndAvatarMetadataAndDownsamplesSafely() {
        val smallFile = TdApi.File(11, 2048L, 2048L, TdApi.LocalFile("/cache/small.jpg", true, true, false, true, 0L, 2048L, 2048L), null)
        val largeFile = TdApi.File(12, 950000L, 950000L, TdApi.LocalFile("", true, true, false, false, 0L, 0L, 0L), null)
        val sizes = arrayOf(
            TdApi.PhotoSize("m", smallFile, 320, 240, intArrayOf()),
            TdApi.PhotoSize("y", largeFile, 2560, 1920, intArrayOf())
        )
        val photoMsg = TdApi.Message().apply {
            id = 500L
            chatId = 10L
            isOutgoing = false
            date = 1764320010
            content = TdApi.MessagePhoto(TdApi.Photo(false, null, sizes), null, TdApi.FormattedText("Sunset", emptyArray()), false, false, false)
        }
        val entity = TelegramMapper.mapMessageToEntity(photoMsg)
        assertEquals(MessageMediaType.PHOTO.name, entity.mediaTypeName)
        assertEquals(12, entity.mediaFileId)
        org.junit.Assert.assertNull(entity.mediaLocalPath)
        assertEquals(11, entity.mediaPreviewFileId)
        assertEquals("/cache/small.jpg", entity.mediaPreviewLocalPath)
        assertEquals("Sunset", entity.text)

        val docFile = TdApi.File(21, 150_000L, 150_000L, null, null)
        val docMsg = TdApi.Message().apply {
            id = 501L
            chatId = 10L
            date = 1764320011
            content = TdApi.MessageDocument(TdApi.Document("report.pdf", "application/pdf", null, null, docFile), TdApi.FormattedText("", emptyArray()))
        }
        val docEntity = TelegramMapper.mapMessageToEntity(docMsg)
        assertEquals(MessageMediaType.DOCUMENT.name, docEntity.mediaTypeName)
        assertEquals("report.pdf", docEntity.mediaFileName)
        assertEquals("application/pdf", docEntity.mediaMimeType)
        assertEquals(150_000L, docEntity.mediaSizeBytes)

        val voiceMsg = TdApi.Message().apply {
            id = 502L
            chatId = 10L
            date = 1764320012
            content = TdApi.MessageVoiceNote(TdApi.VoiceNote(65, byteArrayOf(), "audio/ogg", null, TdApi.File(31, 40_000L, 40_000L, null, null)), TdApi.FormattedText("", emptyArray()), false)
        }
        val voiceEntity = TelegramMapper.mapMessageToEntity(voiceMsg)
        assertEquals(MessageMediaType.VOICE_NOTE.name, voiceEntity.mediaTypeName)
        assertEquals(65, voiceEntity.mediaDurationSecs)

        assertEquals(4, TelegramMediaDecoder.computeInSampleSize(4000, 3000, 640))
        assertEquals(1, TelegramMediaDecoder.computeInSampleSize(400, 300, 640))
        assertEquals("146 KB", formatFileSize(150_000L))
        assertEquals("1:05", formatMediaDuration(65))
    }
}
