package com.omnichat.app.ui.chat

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Immutable
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.buildAvatarInitials
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Thread-safe time formatter synchronized to the user's Android 12h / 24h system clock setting.
 */
object LumaTimeFormatter {
    @Volatile
    var use24HourFormat: Boolean = true

    private val _version = MutableStateFlow(0)
    val versionFlow: StateFlow<Int> = _version.asStateFlow()

    private val fmt24h = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    private val fmt12h = ThreadLocal.withInitial { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    fun syncWithSystem(context: Context) {
        val is24Hour = DateFormat.is24HourFormat(context.applicationContext)
        if (use24HourFormat != is24Hour) {
            use24HourFormat = is24Hour
            _version.value = _version.value + 1
        }
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        val formatter = if (use24HourFormat) fmt24h.get()!! else fmt12h.get()!!
        return formatter.format(Date(millis))
    }
}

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
@Immutable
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

@Immutable
data class MessageReactionItem(
    val emoji: String,
    val count: Int,
    val isChosen: Boolean = false
)

val IOS_REACTION_EMOJIS = listOf(
    "❤️", "👍", "👎", "🔥", "🥰", "👏", "😁", "🤔",
    "🤯", "😱", "🤬", "😢", "🎉", "🤩", "🙏", "💯"
)

fun encodeReactions(reactions: List<MessageReactionItem>): String? {
    if (reactions.isEmpty()) return null
    return reactions.joinToString("\u001F") { "${it.emoji}\u001E${it.count}\u001E${if (it.isChosen) 1 else 0}" }
}

fun decodeReactions(encoded: String?): List<MessageReactionItem> {
    if (encoded.isNullOrBlank()) return emptyList()
    return encoded.split("\u001F").mapNotNull { token ->
        val parts = token.split("\u001E")
        if (parts.size >= 2 && parts[0].isNotBlank()) {
            MessageReactionItem(
                emoji = parts[0],
                count = parts[1].toIntOrNull()?.coerceAtLeast(1) ?: 1,
                isChosen = parts.getOrNull(2) == "1"
            )
        } else null
    }
}

@Immutable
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
    val senderAvatarLocalPath: String? = null,
    val reactions: List<MessageReactionItem> = emptyList(),
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val replyToMessageId: Long = 0L,
    val replyPreviewText: String? = null,
    val forwardFromName: String? = null
)

/**
 * Precomputed immutable timeline row so LazyColumn scrolling skips Calendar lookups,
 * date formatting, and grouping neighbor math on the UI thread.
 */
@Immutable
data class ChatDisplayRow(
    val message: ChatMessage,
    val dateHeaderLabel: String?,
    val isGroupedWithPrev: Boolean,
    val isGroupedWithNext: Boolean,
    val canReply: Boolean,
    val senderDisplay: String,
    val senderInitials: String
)

fun buildChatDisplayRows(
    messages: List<ChatMessage>,
    isGroupChat: Boolean,
    nowMillis: Long = System.currentTimeMillis()
): List<ChatDisplayRow> {
    if (messages.isEmpty()) return emptyList()
    val size = messages.size
    return List(size) { index ->
        val msg = messages[index]
        val prev = if (index > 0) messages[index - 1] else null
        val next = if (index + 1 < size) messages[index + 1] else null
        val showDateHeader = prev == null || !isSameCalendarDay(prev.sortTimestampMillis, msg.sortTimestampMillis)
        val sameSenderAsPrev = !isGroupChat || prev?.senderName == msg.senderName
        val sameSenderAsNext = !isGroupChat || next?.senderName == msg.senderName
        val groupedWithPrev = prev != null &&
            !showDateHeader &&
            prev.isOutgoing == msg.isOutgoing &&
            sameSenderAsPrev &&
            (msg.sortTimestampMillis - prev.sortTimestampMillis) < 180_000L
        val groupedWithNext = next != null &&
            isSameCalendarDay(msg.sortTimestampMillis, next.sortTimestampMillis) &&
            next.isOutgoing == msg.isOutgoing &&
            sameSenderAsNext &&
            (next.sortTimestampMillis - msg.sortTimestampMillis) < 180_000L
        val senderDisplay = msg.senderName?.takeIf { it.isNotBlank() } ?: "Member"
        ChatDisplayRow(
            message = msg,
            dateHeaderLabel = if (showDateHeader) formatChatDateSection(msg.sortTimestampMillis, nowMillis) else null,
            isGroupedWithPrev = groupedWithPrev,
            isGroupedWithNext = groupedWithNext,
            canReply = msg.id.startsWith("tg_msg_") && msg.id.substringAfterLast('_').toLongOrNull() != null,
            senderDisplay = senderDisplay,
            senderInitials = if (isGroupChat && !msg.isOutgoing && !groupedWithNext) {
                buildAvatarInitials(senderDisplay)
            } else {
                ""
            }
        )
    }
}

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

private val chatDateSameYearFormat = ThreadLocal.withInitial {
    SimpleDateFormat("EEE, MMM d", Locale.getDefault())
}
private val chatDateOtherYearFormat = ThreadLocal.withInitial {
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
}
private val calAThreadLocal = ThreadLocal.withInitial { Calendar.getInstance() }
private val calBThreadLocal = ThreadLocal.withInitial { Calendar.getInstance() }

fun formatChatDateSection(
    timestampMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    if (timestampMillis <= 0L) return "Recent"
    val msgCal = calAThreadLocal.get()!!.apply { timeInMillis = timestampMillis }
    val nowCal = calBThreadLocal.get()!!.apply { timeInMillis = nowMillis }

    val sameYear = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
    val msgDay = msgCal.get(Calendar.DAY_OF_YEAR)
    val nowDay = nowCal.get(Calendar.DAY_OF_YEAR)

    if (sameYear && msgDay == nowDay) return "Today"

    nowCal.add(Calendar.DAY_OF_YEAR, -1)
    val isYesterday = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        msgDay == nowCal.get(Calendar.DAY_OF_YEAR)

    return when {
        isYesterday -> "Yesterday"
        sameYear -> chatDateSameYearFormat.get()!!.format(Date(timestampMillis))
        else -> chatDateOtherYearFormat.get()!!.format(Date(timestampMillis))
    }
}

fun isSameCalendarDay(aMillis: Long, bMillis: Long): Boolean {
    if (aMillis <= 0L || bMillis <= 0L) return true
    val calA = calAThreadLocal.get()!!.apply { timeInMillis = aMillis }
    val calB = calBThreadLocal.get()!!.apply { timeInMillis = bMillis }
    return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
        calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
}

object SampleChatMessages {
    val initialMessages: List<ChatMessage> = emptyList()
}
