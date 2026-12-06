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
    STICKER,
    ANIMATION,
    LOCATION,
    CONTACT,
    VIDEO_NOTE,
    CALL
}

@Immutable
data class BotInlineButton(
    val text: String,
    val callbackData: String? = null,
    val url: String? = null
)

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

enum class LumaTextEntityKind {
    BOLD,
    ITALIC,
    UNDERLINE,
    STRIKE,
    CODE,
    PRE,
    SPOILER,
    BLOCKQUOTE,
    URL,
    MENTION
}

@Immutable
data class LumaTextEntity(
    val offset: Int,
    val length: Int,
    val kind: LumaTextEntityKind,
    val extra: String? = null
)

fun encodeTextEntities(entities: List<LumaTextEntity>): String? {
    if (entities.isEmpty()) return null
    return entities.joinToString("\u001F") { e ->
        val safeExtra = (e.extra ?: "").replace("\u001F", "").replace("\u001E", "")
        "${e.offset}\u001E${e.length}\u001E${e.kind.name}\u001E$safeExtra"
    }
}

fun decodeTextEntities(encoded: String?): List<LumaTextEntity> {
    if (encoded.isNullOrBlank()) return emptyList()
    return encoded.split("\u001F").mapNotNull { token ->
        val parts = token.split("\u001E")
        if (parts.size < 3) return@mapNotNull null
        val off = parts[0].toIntOrNull() ?: return@mapNotNull null
        val len = parts[1].toIntOrNull() ?: return@mapNotNull null
        val kind = LumaTextEntityKind.entries.firstOrNull { it.name == parts[2] } ?: return@mapNotNull null
        if (len <= 0 || off < 0) return@mapNotNull null
        LumaTextEntity(offset = off, length = len, kind = kind, extra = parts.getOrNull(3)?.takeIf { it.isNotBlank() })
    }
}

/**
 * Lightweight markdown parser converting `**bold**`, `__italic__`, `~~strike~~`, `` `code` ``,
 * and `||spoiler||` in outgoing user text into clean plain text plus [LumaTextEntity] offsets.
 */
fun parseFormattedOutgoingText(raw: String): Pair<String, List<LumaTextEntity>> {
    if (raw.isEmpty()) return "" to emptyList()
    val markers = listOf(
        "**" to LumaTextEntityKind.BOLD,
        "__" to LumaTextEntityKind.ITALIC,
        "~~" to LumaTextEntityKind.STRIKE,
        "||" to LumaTextEntityKind.SPOILER,
        "`" to LumaTextEntityKind.CODE
    )
    val sb = StringBuilder(raw.length)
    val outEntities = ArrayList<LumaTextEntity>()
    var i = 0
    while (i < raw.length) {
        var matched = false
        for ((delim, kind) in markers) {
            if (raw.startsWith(delim, i)) {
                val closeIdx = raw.indexOf(delim, i + delim.length)
                if (closeIdx > i + delim.length) {
                    val inner = raw.substring(i + delim.length, closeIdx)
                    if (!inner.contains('\n')) {
                        val startOut = sb.length
                        sb.append(inner)
                        outEntities.add(LumaTextEntity(offset = startOut, length = inner.length, kind = kind))
                        i = closeIdx + delim.length
                        matched = true
                        break
                    }
                }
            }
        }
        if (!matched) {
            sb.append(raw[i])
            i++
        }
    }
    return sb.toString() to outEntities
}

@Immutable
data class PollOptionItem(
    val id: Int,
    val text: String,
    val voterCount: Int,
    val votePercentage: Int,
    val isChosen: Boolean,
    val isCorrect: Boolean = false
)

@Immutable
data class MessagePollData(
    val pollId: Long,
    val question: String,
    val options: List<PollOptionItem>,
    val totalVoterCount: Int,
    val isAnonymous: Boolean,
    val allowsMultipleAnswers: Boolean,
    val isQuiz: Boolean,
    val isClosed: Boolean,
    val explanation: String? = null
)

fun encodePollData(poll: MessagePollData?): String? {
    if (poll == null) return null
    fun clean(s: String?) = (s ?: "").replace("\u001D", " ").replace("\u001E", " ").replace("\u001F", " ")
    val header = listOf(
        poll.pollId.toString(),
        clean(poll.question),
        poll.totalVoterCount.toString(),
        if (poll.isAnonymous) "1" else "0",
        if (poll.allowsMultipleAnswers) "1" else "0",
        if (poll.isQuiz) "1" else "0",
        if (poll.isClosed) "1" else "0",
        clean(poll.explanation)
    ).joinToString("\u001E")
    val opts = poll.options.joinToString("\u001D") { o ->
        listOf(
            o.id.toString(),
            clean(o.text),
            o.voterCount.toString(),
            o.votePercentage.toString(),
            if (o.isChosen) "1" else "0",
            if (o.isCorrect) "1" else "0"
        ).joinToString("\u001E")
    }
    return "$header\u001F$opts"
}

fun decodePollData(encoded: String?): MessagePollData? {
    if (encoded.isNullOrBlank()) return null
    val sections = encoded.split("\u001F")
    if (sections.isEmpty()) return null
    val h = sections[0].split("\u001E")
    if (h.size < 7) return null
    val opts = sections.getOrNull(1)
        ?.takeIf { it.isNotBlank() }
        ?.split("\u001D")
        ?.mapNotNull { tok ->
            val p = tok.split("\u001E")
            if (p.size < 5) return@mapNotNull null
            PollOptionItem(
                id = p[0].toIntOrNull() ?: return@mapNotNull null,
                text = p[1],
                voterCount = p[2].toIntOrNull() ?: 0,
                votePercentage = p[3].toIntOrNull() ?: 0,
                isChosen = p[4] == "1",
                isCorrect = p.getOrNull(5) == "1"
            )
        }.orEmpty()
    return MessagePollData(
        pollId = h[0].toLongOrNull() ?: 0L,
        question = h[1],
        options = opts,
        totalVoterCount = h[2].toIntOrNull() ?: 0,
        isAnonymous = h[3] == "1",
        allowsMultipleAnswers = h[4] == "1",
        isQuiz = h[5] == "1",
        isClosed = h[6] == "1",
        explanation = h.getOrNull(7)?.takeIf { it.isNotBlank() }
    )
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
    val forwardFromName: String? = null,
    val mediaAlbumId: Long = 0L,
    val textEntities: List<LumaTextEntity> = emptyList(),
    val pollData: MessagePollData? = null,
    val replyThreadCount: Int = 0,
    val botButtonRows: List<List<BotInlineButton>> = emptyList()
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
    val senderInitials: String,
    val albumMessages: List<ChatMessage> = emptyList(),
    val isFirstUnread: Boolean = false
)

fun buildChatDisplayRows(
    messages: List<ChatMessage>,
    isGroupChat: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
    lastReadInboxMessageId: Long = 0L
): List<ChatDisplayRow> {
    if (messages.isEmpty()) return emptyList()
    // Group consecutive media-album photos/videos sharing the same non-zero mediaAlbumId
    val clustered = ArrayList<Pair<ChatMessage, List<ChatMessage>>>(messages.size)
    var i = 0
    while (i < messages.size) {
        val head = messages[i]
        val albumId = head.mediaAlbumId
        val isAlbumEligible = albumId != 0L &&
            (head.media?.type == MessageMediaType.PHOTO || head.media?.type == MessageMediaType.VIDEO)
        if (isAlbumEligible) {
            val group = mutableListOf(head)
            var j = i + 1
            while (j < messages.size &&
                messages[j].mediaAlbumId == albumId &&
                (messages[j].media?.type == MessageMediaType.PHOTO || messages[j].media?.type == MessageMediaType.VIDEO) &&
                group.size < 10
            ) {
                group.add(messages[j])
                j++
            }
            if (group.size > 1) {
                val primary = group.firstOrNull { it.text.isNotBlank() }?.let { captioned ->
                    head.copy(text = captioned.text, textEntities = captioned.textEntities)
                } ?: head
                clustered.add(primary to group)
                i = j
                continue
            }
        }
        clustered.add(head to emptyList())
        i++
    }

    var markedFirstUnread = false
    val size = clustered.size
    return List(size) { index ->
        val (msg, album) = clustered[index]
        val prev = if (index > 0) clustered[index - 1].first else null
        val next = if (index + 1 < size) clustered[index + 1].first else null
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
        val msgTdId = msg.id.substringAfterLast('_').toLongOrNull()
        val isUnreadIncoming = !markedFirstUnread &&
            lastReadInboxMessageId > 0L &&
            !msg.isOutgoing &&
            msgTdId != null &&
            msgTdId > lastReadInboxMessageId
        if (isUnreadIncoming) {
            markedFirstUnread = true
        }
        ChatDisplayRow(
            message = msg,
            dateHeaderLabel = if (showDateHeader) formatChatDateSection(msg.sortTimestampMillis, nowMillis) else null,
            isGroupedWithPrev = groupedWithPrev,
            isGroupedWithNext = groupedWithNext,
            canReply = msg.id.startsWith("tg_msg_") && msgTdId != null,
            senderDisplay = senderDisplay,
            senderInitials = if (isGroupChat && !msg.isOutgoing && !groupedWithNext) {
                buildAvatarInitials(senderDisplay)
            } else {
                ""
            },
            albumMessages = album,
            isFirstUnread = isUnreadIncoming
        )
    }
}

/**
 * Supported Telegram TDLib attachment actions triggered from the chat composer.
 */
enum class AttachmentPlaceholderOption(val title: String, val subtitle: String) {
    IMAGE("Send Photo (with Editor)", "Crop, rotate, add caption or View-Once timer"),
    ALBUM("Send Photo/Video Album", "Group up to 10 photos & videos in one bubble"),
    DOCUMENT("Send File / Document", "Select any document or file to send via Telegram TDLib"),
    STICKER_GIF("Emoji, Stickers & GIFs", "Send Telegram stickers, GIFs, or emojis"),
    LOCATION("Share Current Location", "Send GPS coordinates card to this chat"),
    CONTACT("Share Contact", "Pick a device contact to share"),
    POLL("Create Poll", "Launch an interactive Telegram poll or quiz")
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

/**
 * Instant client-side chat timeline filters matching media, files, links, or polls.
 */
enum class ChatFilterKind(val label: String) {
    ALL("All"),
    MEDIA("Media"),
    FILES("Files"),
    LINKS("Links"),
    POLLS("Polls")
}

private val TRACKING_QUERY_KEYS = setOf(
    "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
    "fbclid", "gclid", "dclid", "msclkid", "igshid", "igsh", "si", "mc_cid", "mc_eid",
    "ref_src", "ref_url", "spm", "_hsenc", "_hsmi", "oly_anon_id", "oly_enc_id"
)

private val URL_FINDER_REGEX = Regex("https?://[^\\s<>()]+")

/**
 * Strips common ad/analytics tracking query parameters from a URL while preserving real parameters
 * and fragments. Pure-Kotlin implementation so JVM unit tests run without android.net.Uri.
 */
fun sanitizeTrackingUrl(url: String): String {
    val qIndex = url.indexOf('?')
    if (qIndex < 0) return url
    val hashIndex = url.indexOf('#', startIndex = qIndex)
    val base = url.substring(0, qIndex)
    val queryRaw = if (hashIndex >= 0) url.substring(qIndex + 1, hashIndex) else url.substring(qIndex + 1)
    val fragment = if (hashIndex >= 0) url.substring(hashIndex) else ""
    if (queryRaw.isEmpty()) return url

    val kept = queryRaw.split('&').filter { pair ->
        val key = pair.substringBefore('=').lowercase(Locale.US)
        key.isNotEmpty() && !TRACKING_QUERY_KEYS.contains(key) && !key.startsWith("utm_")
    }
    return when {
        kept.isEmpty() -> base + fragment
        else -> "$base?${kept.joinToString("&")}$fragment"
    }
}

/**
 * Replaces URLs inside outgoing message text with tracker-cleaned URLs.
 */
fun sanitizeTrackingUrls(text: String): String {
    if (!text.contains("http://", ignoreCase = true) && !text.contains("https://", ignoreCase = true)) {
        return text
    }
    return URL_FINDER_REGEX.replace(text) { match ->
        var raw = match.value
        var suffix = ""
        while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')')) {
            suffix = raw.last() + suffix
            raw = raw.dropLast(1)
        }
        sanitizeTrackingUrl(raw) + suffix
    }
}

/**
 * Extracts the first HTTP(S) URL from text or entity extras and returns its tracker-stripped form.
 */
fun extractFirstCleanUrl(text: String, entities: List<LumaTextEntity> = emptyList()): String? {
    val entityUrl = entities.firstOrNull {
        it.kind == LumaTextEntityKind.URL && !it.extra.isNullOrBlank()
    }?.extra
    if (!entityUrl.isNullOrBlank()) {
        return sanitizeTrackingUrl(entityUrl)
    }
    val match = URL_FINDER_REGEX.find(text) ?: return null
    var raw = match.value
    while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')')) {
        raw = raw.dropLast(1)
    }
    return if (raw.isNotEmpty()) sanitizeTrackingUrl(raw) else null
}

fun filterChatDisplayRows(
    rows: List<ChatDisplayRow>,
    filterKind: ChatFilterKind
): List<ChatDisplayRow> {
    if (filterKind == ChatFilterKind.ALL) return rows
    return rows.filter { row ->
        val msg = row.message
        when (filterKind) {
            ChatFilterKind.ALL -> true
            ChatFilterKind.MEDIA -> msg.media?.type in setOf(
                MessageMediaType.PHOTO,
                MessageMediaType.VIDEO,
                MessageMediaType.ANIMATION,
                MessageMediaType.VIDEO_NOTE
            ) || row.albumMessages.isNotEmpty()
            ChatFilterKind.FILES -> msg.media?.type in setOf(
                MessageMediaType.DOCUMENT,
                MessageMediaType.AUDIO,
                MessageMediaType.VOICE_NOTE
            )
            ChatFilterKind.LINKS -> msg.text.contains("http", ignoreCase = true) ||
                msg.text.contains("www.", ignoreCase = true) ||
                msg.text.contains("t.me/", ignoreCase = true) ||
                msg.textEntities.any { it.kind == LumaTextEntityKind.URL }
            ChatFilterKind.POLLS -> msg.pollData != null
        }
    }
}

private const val BOT_ROW_SEP = "\u001E"
private const val BOT_BTN_SEP = "\u001F"
private const val BOT_FIELD_SEP = "\u001D"

fun encodeBotButtonRows(rows: List<List<BotInlineButton>>): String? {
    if (rows.isEmpty()) return null
    return rows.joinToString(BOT_ROW_SEP) { row ->
        row.joinToString(BOT_BTN_SEP) { btn ->
            listOf(
                btn.text.replace(BOT_ROW_SEP, " ").replace(BOT_BTN_SEP, " ").replace(BOT_FIELD_SEP, " "),
                btn.callbackData.orEmpty().replace(BOT_ROW_SEP, "").replace(BOT_BTN_SEP, "").replace(BOT_FIELD_SEP, ""),
                btn.url.orEmpty().replace(BOT_ROW_SEP, "").replace(BOT_BTN_SEP, "").replace(BOT_FIELD_SEP, "")
            ).joinToString(BOT_FIELD_SEP)
        }
    }
}

fun decodeBotButtonRows(encoded: String?): List<List<BotInlineButton>> {
    if (encoded.isNullOrBlank()) return emptyList()
    return encoded.split(BOT_ROW_SEP).mapNotNull { rowRaw ->
        val btns = rowRaw.split(BOT_BTN_SEP).mapNotNull { btnRaw ->
            val parts = btnRaw.split(BOT_FIELD_SEP)
            val label = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val cb = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
            val u = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
            BotInlineButton(text = label, callbackData = cb, url = u)
        }
        btns.takeIf { it.isNotEmpty() }
    }
}
