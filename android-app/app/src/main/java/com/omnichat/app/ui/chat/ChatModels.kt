package com.omnichat.app.ui.chat

import com.omnichat.app.ui.inbox.DataOriginLabel

/**
 * Honest outbound delivery status for Telegram messages.
 * `READ` is set strictly when TDLib confirms `messageId <= chat.lastReadOutboxMessageId`.
 */
enum class MessageDeliveryStatus(val label: String) {
    NONE(""),
    LOCAL_ONLY("Local draft"),
    SENDING("Sending..."),
    SENT("Sent"),
    READ("Read"),
    FAILED("Failed")
}

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val timestamp: String,
    val sortTimestampMillis: Long,
    val isOutgoing: Boolean,
    val origin: DataOriginLabel = DataOriginLabel.INTEGRATION,
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.NONE,
    val errorReason: String? = null
)

/**
 * Supported Telegram TDLib attachment actions triggered from the chat composer.
 */
enum class AttachmentPlaceholderOption(val title: String, val subtitle: String) {
    IMAGE("Send Photo", "Select an image to upload via Telegram TDLib"),
    DOCUMENT("Send File / Document", "Select any document or file to send via Telegram TDLib")
}

object SampleChatMessages {
    val initialMessages: List<ChatMessage> = emptyList()
}
