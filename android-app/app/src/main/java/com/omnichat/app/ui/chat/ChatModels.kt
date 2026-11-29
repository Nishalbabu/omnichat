package com.omnichat.app.ui.chat

import com.omnichat.app.ui.inbox.DataOriginLabel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

/**
 * Rich media payload kind attached to a Telegram message.
 */
enum class MessageMediaType {
    NONE,
    PHOTO,
    DOCUMENT,
    VOICE_NOTE,
    AUDIO,
    VIDEO,
    STICKER
}

/**
 * Immutable lightweight media descriptor carried on [ChatMessage] for fast UI rendering
 * and on-demand TDLib file downloads without blocking main-thread scrolling.
 */
data class ChatMediaInfo(
    val type: MessageMediaType,
    val fileId: Int = 0,
    val localPath: String? = null,
    val previewFileId: Int = 0,
    val previewLocalPath: String? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val durationSecs: Int = 0
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val timestamp: String,
    val sortTimestampMillis: Long,
    val isOutgoing: Boolean,
    val origin: DataOriginLabel = DataOriginLabel.INTEGRATION,
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.NONE,
    val errorReason: String? = null,
    val media: ChatMediaInfo? = null,
    val senderName: String? = null,
    val senderAvatarFileId: Int = 0,
    val senderAvatarLocalPath: String? = null
)

/**
 * Supported Telegram TDLib attachment actions triggered from the chat composer.
 */
enum class AttachmentPlaceholderOption(val title: String, val subtitle: String) {
    IMAGE("Send Photo", "Select an image to upload via Telegram TDLib"),
    DOCUMENT("Send File / Document", "Select any document or file to send via Telegram TDLib")
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

fun formatMediaDuration(seconds: Int): String {
    if (seconds <= 0) return "0:00"
    val mins = seconds / 60
    val secs = seconds % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

fun formatChatDateSection(
    timestampMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    if (timestampMillis <= 0L) return "Recent"
    val msgCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

    val sameYear = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
    val msgDay = msgCal.get(Calendar.DAY_OF_YEAR)
    val nowDay = nowCal.get(Calendar.DAY_OF_YEAR)

    val yesterdayCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
    }
    val isYesterday = msgCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
        msgDay == yesterdayCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && msgDay == nowDay -> "Today"
        isYesterday -> "Yesterday"
        sameYear -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(timestampMillis))
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
    }
}

fun isSameCalendarDay(aMillis: Long, bMillis: Long): Boolean {
    if (aMillis <= 0L || bMillis <= 0L) return true
    val calA = Calendar.getInstance().apply { timeInMillis = aMillis }
    val calB = Calendar.getInstance().apply { timeInMillis = bMillis }
    return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
        calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
}

object SampleChatMessages {
    val initialMessages: List<ChatMessage> = emptyList()
}
