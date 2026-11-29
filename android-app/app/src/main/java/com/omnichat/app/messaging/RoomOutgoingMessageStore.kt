package com.omnichat.app.messaging

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import java.util.concurrent.ConcurrentHashMap

/**
 * Room-backed implementation of [OutgoingMessageStore] paired with Android
 * [ConnectivityManager] status checks and optimistic media attachment persistence.
 */
class RoomOutgoingMessageStore(
    context: Context,
    private val repository: OmniChatRepository
) : OutgoingMessageStore {
    private val appContext = context.applicationContext
    private val retryPayloads = ConcurrentHashMap<String, OutgoingPayload>()

    override suspend fun getConversationTarget(conversationId: String): OutgoingTarget? {
        val conv = repository.getConversationById(conversationId) ?: return null
        val platform = MessagingPlatform.entries.firstOrNull { it.name == conv.platformName }
            ?: MessagingPlatform.TELEGRAM
        val origin = DataOriginLabel.entries.firstOrNull { it.name == conv.originName }
            ?: DataOriginLabel.INTEGRATION
        return OutgoingTarget(
            conversationId = conv.id,
            platform = platform,
            origin = origin,
            isNetworkConnected = hasInternetTransport()
        )
    }

    override suspend fun insertPendingOutgoing(
        conversationId: String,
        previewText: String,
        payload: OutgoingPayload,
        origin: DataOriginLabel,
        status: MessageDeliveryStatus,
        errorReason: String?,
        nowMillis: Long
    ): String? {
        val mediaInfo = when (payload) {
            is OutgoingPayload.Attachment -> ChatMediaInfo(
                type = if (payload.isPhoto) MessageMediaType.PHOTO else MessageMediaType.DOCUMENT,
                localPath = payload.localFilePath,
                previewLocalPath = if (payload.isPhoto) payload.localFilePath else null,
                fileName = payload.displayName,
                mimeType = payload.mimeType,
                sizeBytes = payload.sizeBytes
            )
            is OutgoingPayload.Text -> null
        }

        val inserted = repository.recordOutgoingMessage(
            conversationId = conversationId,
            rawText = previewText,
            messageOrigin = origin,
            deliveryStatus = status,
            errorReason = errorReason,
            nowMillis = nowMillis,
            messageId = "out_${conversationId}_$nowMillis",
            preserveConversationOrigin = origin != DataOriginLabel.LOCAL_TEST,
            media = mediaInfo
        )
        if (inserted != null) {
            retryPayloads[inserted.id] = payload
        }
        return inserted?.id
    }

    override suspend fun updateMessageStatus(
        messageId: String,
        status: MessageDeliveryStatus,
        errorReason: String?
    ) {
        if (status == MessageDeliveryStatus.SENT || status == MessageDeliveryStatus.LOCAL_ONLY) {
            retryPayloads.remove(messageId)
        }
        repository.updateMessageDeliveryStatus(
            messageId = messageId,
            deliveryStatus = status,
            errorReason = errorReason
        )
    }

    override suspend fun getRetryableMessage(messageId: String): Pair<OutgoingTarget, OutgoingPayload>? {
        val message = repository.getMessageById(messageId) ?: return null
        if (!message.isOutgoing) return null
        val target = getConversationTarget(message.conversationId) ?: return null
        val payload = retryPayloads[messageId] ?: if (message.mediaTypeName == MessageMediaType.NONE.name) {
            OutgoingPayload.Text(message.text)
        } else if (!message.mediaLocalPath.isNullOrBlank()) {
            OutgoingPayload.Attachment(
                localFilePath = message.mediaLocalPath,
                displayName = message.mediaFileName ?: "Attachment",
                isPhoto = message.mediaTypeName == MessageMediaType.PHOTO.name,
                caption = message.text,
                sizeBytes = message.mediaSizeBytes,
                mimeType = message.mediaMimeType
            )
        } else {
            return null
        }
        return target to payload
    }

    private fun hasInternetTransport(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
