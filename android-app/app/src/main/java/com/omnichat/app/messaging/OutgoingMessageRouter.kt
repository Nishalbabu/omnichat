package com.omnichat.app.messaging

import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class OutgoingTarget(
    val conversationId: String,
    val platform: MessagingPlatform = MessagingPlatform.TELEGRAM,
    val origin: DataOriginLabel = DataOriginLabel.INTEGRATION,
    val isNetworkConnected: Boolean = true
)

sealed interface OutgoingPayload {
    data class Text(
        val text: String,
        val replyToMessageId: Long? = null
    ) : OutgoingPayload

    data class Attachment(
        val localFilePath: String,
        val displayName: String,
        val isPhoto: Boolean,
        val caption: String = "",
        val sizeBytes: Long = 0L,
        val mimeType: String? = null
    ) : OutgoingPayload
}

sealed class TransportSendResult {
    data class Sent(
        val messageOrigin: DataOriginLabel,
        val feedbackMessage: String
    ) : TransportSendResult()

    data class LocalSaved(
        val messageOrigin: DataOriginLabel,
        val feedbackMessage: String
    ) : TransportSendResult()

    data class Failed(
        val userErrorMessage: String
    ) : TransportSendResult()
}

interface PlatformMessageTransport {
    fun supports(target: OutgoingTarget): Boolean
    suspend fun send(target: OutgoingTarget, payload: OutgoingPayload): TransportSendResult
}

/**
 * Storage boundary for persisting outbound delivery states (`SENDING` -> `SENT`/`FAILED`).
 */
interface OutgoingMessageStore {
    suspend fun getConversationTarget(conversationId: String): OutgoingTarget?
    suspend fun insertPendingOutgoing(
        conversationId: String,
        previewText: String,
        payload: OutgoingPayload,
        origin: DataOriginLabel,
        status: MessageDeliveryStatus,
        errorReason: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): String?

    suspend fun updateMessageStatus(
        messageId: String,
        status: MessageDeliveryStatus,
        errorReason: String? = null
    )

    suspend fun getRetryableMessage(messageId: String): Pair<OutgoingTarget, OutgoingPayload>?
}

class TelegramMessageTransport(
    private val sendTextViaTdLib: suspend (tdChatId: Long, text: String, replyToMessageId: Long?) -> Result<Unit>,
    private val sendAttachmentViaTdLib: suspend (tdChatId: Long, localFilePath: String, isPhoto: Boolean, caption: String) -> Result<Unit> = { _, _, _, _ ->
        Result.failure(UnsupportedOperationException("Attachment upload handler not configured"))
    },
    private val formatError: (Throwable) -> String = { TelegramMapper.formatTelegramError(it) }
) : PlatformMessageTransport {
    override fun supports(target: OutgoingTarget): Boolean =
        target.origin == DataOriginLabel.INTEGRATION &&
            target.platform == MessagingPlatform.TELEGRAM &&
            TelegramMapper.extractChatId(target.conversationId) != null

    override suspend fun send(target: OutgoingTarget, payload: OutgoingPayload): TransportSendResult {
        val tdChatId = TelegramMapper.extractChatId(target.conversationId)
            ?: return TransportSendResult.Failed("Invalid Telegram chat ID.")
        if (!target.isNetworkConnected) {
            return TransportSendResult.Failed("Offline — connect to the internet and tap to retry.")
        }

        val result = when (payload) {
            is OutgoingPayload.Text -> sendTextViaTdLib(tdChatId, payload.text, payload.replyToMessageId)
            is OutgoingPayload.Attachment -> sendAttachmentViaTdLib(
                tdChatId,
                payload.localFilePath,
                payload.isPhoto,
                payload.caption
            )
        }

        return result.fold(
            onSuccess = {
                val feedback = when (payload) {
                    is OutgoingPayload.Text -> "Sent via Telegram TDLib"
                    is OutgoingPayload.Attachment -> if (payload.isPhoto) {
                        "Photo uploaded via Telegram"
                    } else {
                        "Document uploaded via Telegram"
                    }
                }
                TransportSendResult.Sent(
                    messageOrigin = DataOriginLabel.INTEGRATION,
                    feedbackMessage = feedback
                )
            },
            onFailure = { err ->
                val friendly = when (err) {
                    is UnknownHostException, is SocketTimeoutException ->
                        "Network timeout reaching Telegram. Tap to retry."
                    is IOException -> err.message ?: "Network error reaching Telegram. Tap to retry."
                    else -> formatError(err)
                }
                TransportSendResult.Failed(friendly)
            }
        )
    }
}

class LocalPreviewTransport : PlatformMessageTransport {
    override fun supports(target: OutgoingTarget): Boolean =
        target.origin == DataOriginLabel.LOCAL_TEST || target.origin == DataOriginLabel.SAMPLE

    override suspend fun send(target: OutgoingTarget, payload: OutgoingPayload): TransportSendResult {
        return TransportSendResult.LocalSaved(
            messageOrigin = DataOriginLabel.LOCAL_TEST,
            feedbackMessage = "Saved locally (preview)"
        )
    }
}

/**
 * Outbound coordinator routing Telegram TDLib text, reply quotes, and photo/file attachments
 * with offline detection, status tracking, and tap-to-retry support.
 */
class OutgoingMessageRouter(
    private val store: OutgoingMessageStore,
    private val transports: List<PlatformMessageTransport>
) {
    suspend fun sendTextMessage(
        conversationId: String,
        rawText: String,
        replyToMessageId: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        val text = rawText.trim()
        if (text.isEmpty()) return null
        return sendPayload(
            conversationId = conversationId,
            previewText = text,
            payload = OutgoingPayload.Text(text = text, replyToMessageId = replyToMessageId),
            nowMillis = nowMillis
        )
    }

    suspend fun sendAttachmentMessage(
        conversationId: String,
        localFilePath: String,
        displayName: String,
        isPhoto: Boolean,
        caption: String = "",
        sizeBytes: Long = 0L,
        mimeType: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        return sendPayload(
            conversationId = conversationId,
            previewText = caption.trim(),
            payload = OutgoingPayload.Attachment(
                localFilePath = localFilePath,
                displayName = displayName,
                isPhoto = isPhoto,
                caption = caption.trim(),
                sizeBytes = sizeBytes,
                mimeType = mimeType
            ),
            nowMillis = nowMillis
        )
    }

    private suspend fun sendPayload(
        conversationId: String,
        previewText: String,
        payload: OutgoingPayload,
        nowMillis: Long
    ): String? {
        val target = store.getConversationTarget(conversationId) ?: return null
        val transport = transports.firstOrNull { it.supports(target) }
            ?: return "Telegram account not connected."

        val initialOrigin = if (transport is LocalPreviewTransport) {
            DataOriginLabel.LOCAL_TEST
        } else {
            DataOriginLabel.INTEGRATION
        }
        val initialStatus = if (transport is LocalPreviewTransport) {
            MessageDeliveryStatus.LOCAL_ONLY
        } else {
            MessageDeliveryStatus.SENDING
        }

        val messageId = store.insertPendingOutgoing(
            conversationId = conversationId,
            previewText = previewText,
            payload = payload,
            origin = initialOrigin,
            status = initialStatus,
            nowMillis = nowMillis
        ) ?: return null

        return executeTransportAndPersist(messageId = messageId, target = target, payload = payload, transport = transport)
    }

    suspend fun retryFailedMessage(messageId: String): String? {
        val (target, payload) = store.getRetryableMessage(messageId)
            ?: return "Select file or compose again to retry."
        val transport = transports.firstOrNull {
            it !is LocalPreviewTransport && it.supports(target)
        }
        if (transport == null) {
            val reason = "Telegram session unavailable. Sign in again and retry."
            store.updateMessageStatus(
                messageId = messageId,
                status = MessageDeliveryStatus.FAILED,
                errorReason = reason
            )
            return reason
        }

        store.updateMessageStatus(
            messageId = messageId,
            status = MessageDeliveryStatus.SENDING,
            errorReason = null
        )
        return executeTransportAndPersist(messageId = messageId, target = target, payload = payload, transport = transport)
    }

    private suspend fun executeTransportAndPersist(
        messageId: String,
        target: OutgoingTarget,
        payload: OutgoingPayload,
        transport: PlatformMessageTransport
    ): String? {
        return when (val result = transport.send(target, payload)) {
            is TransportSendResult.Sent -> {
                store.updateMessageStatus(
                    messageId = messageId,
                    status = MessageDeliveryStatus.SENT,
                    errorReason = null
                )
                result.feedbackMessage
            }
            is TransportSendResult.LocalSaved -> {
                store.updateMessageStatus(
                    messageId = messageId,
                    status = MessageDeliveryStatus.LOCAL_ONLY,
                    errorReason = null
                )
                result.feedbackMessage
            }
            is TransportSendResult.Failed -> {
                store.updateMessageStatus(
                    messageId = messageId,
                    status = MessageDeliveryStatus.FAILED,
                    errorReason = result.userErrorMessage
                )
                result.userErrorMessage
            }
        }
    }
}
