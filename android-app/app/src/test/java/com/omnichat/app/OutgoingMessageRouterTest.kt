package com.omnichat.app

import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.integration.ThreadCapabilityResolver
import com.omnichat.app.messaging.LocalPreviewTransport
import com.omnichat.app.messaging.OutgoingMessageRouter
import com.omnichat.app.messaging.OutgoingMessageStore
import com.omnichat.app.messaging.OutgoingPayload
import com.omnichat.app.messaging.OutgoingTarget
import com.omnichat.app.messaging.TelegramMessageTransport
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Unit tests covering Telegram TDLib outbound routing, reply quotes, attachments,
 * offline failure handling, retry flow, and capability resolution.
 */
class OutgoingMessageRouterTest {

    private class FakeOutgoingStore(
        var target: OutgoingTarget
    ) : OutgoingMessageStore {
        data class StoredRow(
            val id: String,
            val text: String,
            val payload: OutgoingPayload,
            val origin: DataOriginLabel,
            var status: MessageDeliveryStatus,
            var errorReason: String? = null
        )

        val rows = mutableListOf<StoredRow>()
        val statusHistory = mutableListOf<MessageDeliveryStatus>()
        private var seq = 1

        override suspend fun getConversationTarget(conversationId: String): OutgoingTarget? =
            if (conversationId == target.conversationId) target else null

        override suspend fun insertPendingOutgoing(
            conversationId: String,
            previewText: String,
            payload: OutgoingPayload,
            origin: DataOriginLabel,
            status: MessageDeliveryStatus,
            errorReason: String?,
            nowMillis: Long
        ): String {
            val id = "out_${seq++}"
            rows += StoredRow(id, previewText, payload, origin, status, errorReason)
            statusHistory += status
            return id
        }

        override suspend fun updateMessageStatus(
            messageId: String,
            status: MessageDeliveryStatus,
            errorReason: String?
        ) {
            val row = rows.first { it.id == messageId }
            row.status = status
            row.errorReason = errorReason
            statusHistory += status
        }

        override suspend fun getRetryableMessage(messageId: String): Pair<OutgoingTarget, OutgoingPayload>? {
            val row = rows.firstOrNull { it.id == messageId } ?: return null
            return target to row.payload
        }
    }

    @Test
    fun routesTelegramTextAndReplyQuoteToTdLib() = runTest {
        val store = FakeOutgoingStore(
            OutgoingTarget(
                conversationId = "tg_777",
                platform = MessagingPlatform.TELEGRAM,
                origin = DataOriginLabel.INTEGRATION,
                isNetworkConnected = true
            )
        )
        var capturedReplyId: Long? = null
        var capturedText = ""

        val router = OutgoingMessageRouter(
            store = store,
            transports = listOf(
                TelegramMessageTransport(
                    sendTextViaTdLib = { _, text, replyToId ->
                        capturedText = text
                        capturedReplyId = replyToId
                        Result.success(Unit)
                    }
                ),
                LocalPreviewTransport()
            )
        )

        val feedback = router.sendTextMessage("tg_777", "  Reply text  ", replyToMessageId = 9001L)
        assertEquals("Sent via Telegram TDLib", feedback)
        assertEquals("Reply text", capturedText)
        assertEquals(9001L, capturedReplyId)
        assertEquals(listOf(MessageDeliveryStatus.SENDING, MessageDeliveryStatus.SENT), store.statusHistory)
        assertNull(store.rows.single().errorReason)
    }

    @Test
    fun offlineTelegramSendFailsCleanlyAndSucceedsOnRetryWhenOnline() = runTest {
        val store = FakeOutgoingStore(
            OutgoingTarget(
                conversationId = "tg_777",
                platform = MessagingPlatform.TELEGRAM,
                origin = DataOriginLabel.INTEGRATION,
                isNetworkConnected = false
            )
        )
        var sendAttempts = 0
        val router = OutgoingMessageRouter(
            store = store,
            transports = listOf(
                TelegramMessageTransport(
                    sendTextViaTdLib = { _, _, _ ->
                        sendAttempts++
                        Result.success(Unit)
                    }
                ),
                LocalPreviewTransport()
            )
        )

        val errorFeedback = router.sendTextMessage("tg_777", "Check ETA")
        assertNotNull(errorFeedback)
        assertTrue(errorFeedback!!.contains("Offline", ignoreCase = true))
        assertEquals(0, sendAttempts)
        assertEquals(MessageDeliveryStatus.FAILED, store.rows.single().status)
        assertNotNull(store.rows.single().errorReason)

        store.target = store.target.copy(isNetworkConnected = true)
        val retryFeedback = router.retryFailedMessage(store.rows.single().id)
        assertEquals("Sent via Telegram TDLib", retryFeedback)
        assertEquals(1, sendAttempts)
        assertEquals(MessageDeliveryStatus.SENT, store.rows.single().status)
        assertNull(store.rows.single().errorReason)
    }

    @Test
    fun attachmentSendRoutesPhotoAndDocumentAndSupportsRetryOnNetworkFailure() = runTest {
        val store = FakeOutgoingStore(
            OutgoingTarget(
                conversationId = "tg_55",
                platform = MessagingPlatform.TELEGRAM,
                origin = DataOriginLabel.INTEGRATION,
                isNetworkConnected = true
            )
        )
        var failNext = true
        var lastIsPhoto: Boolean? = null

        val router = OutgoingMessageRouter(
            store = store,
            transports = listOf(
                TelegramMessageTransport(
                    sendTextViaTdLib = { _, _, _ -> Result.success(Unit) },
                    sendAttachmentViaTdLib = { _, _, isPhoto, _ ->
                        lastIsPhoto = isPhoto
                        if (failNext) Result.failure(IOException("Upload reset")) else Result.success(Unit)
                    }
                )
            )
        )

        val firstFeedback = router.sendAttachmentMessage(
            conversationId = "tg_55",
            localFilePath = "/tmp/sketch.jpg",
            displayName = "sketch.jpg",
            isPhoto = true,
            sizeBytes = 12345L,
            mimeType = "image/jpeg"
        )
        assertTrue(firstFeedback!!.contains("Upload reset"))
        assertEquals("", store.rows.single().text)
        assertEquals(12345L, (store.rows.single().payload as OutgoingPayload.Attachment).sizeBytes)
        assertEquals(MessageDeliveryStatus.FAILED, store.rows.single().status)

        failNext = false
        val retryFeedback = router.retryFailedMessage(store.rows.single().id)
        assertEquals("Photo uploaded via Telegram", retryFeedback)
        assertEquals(true, lastIsPhoto)
        assertEquals(MessageDeliveryStatus.SENT, store.rows.single().status)
    }

    @Test
    fun messageEntityRoundTripsDeliveryStatusAndReadSafely() {
        val msg = ChatMessage(
            id = "tg_msg_1_5",
            conversationId = "tg_1",
            text = "Hello",
            timestamp = "12:00",
            sortTimestampMillis = 123456L,
            isOutgoing = true,
            origin = DataOriginLabel.INTEGRATION,
            deliveryStatus = MessageDeliveryStatus.FAILED,
            errorReason = "Network timeout"
        )
        val roundTripped = msg.toEntity().toUiModel()
        assertEquals(MessageDeliveryStatus.FAILED, roundTripped.deliveryStatus)
        assertEquals("Network timeout", roundTripped.errorReason)

        val unknownEntity = MessageEntity(
            id = "m2",
            conversationId = "tg_1",
            text = "Hi",
            timestampLabel = "12:01",
            sortTimestampMillis = 123457L,
            isOutgoing = false,
            originName = "INTEGRATION",
            deliveryStatusName = "UNKNOWN_STATUS"
        )
        assertEquals(MessageDeliveryStatus.NONE, unknownEntity.toUiModel().deliveryStatus)
    }

    @Test
    fun threadCapabilityResolverEnablesAttachmentsAndReadStatusForTelegram() {
        val tgCaps = ThreadCapabilityResolver.resolve(
            platform = MessagingPlatform.TELEGRAM,
            origin = DataOriginLabel.INTEGRATION
        )
        assertTrue(tgCaps.canSendExternally)
        assertTrue(tgCaps.canUploadAttachments)
        assertEquals("Sent / Read", tgCaps.statusLabel)

        val draftCaps = ThreadCapabilityResolver.resolve(
            platform = MessagingPlatform.TELEGRAM,
            origin = DataOriginLabel.LOCAL_TEST
        )
        assertFalse(draftCaps.canSendExternally)
        assertFalse(draftCaps.canUploadAttachments)
    }
}
