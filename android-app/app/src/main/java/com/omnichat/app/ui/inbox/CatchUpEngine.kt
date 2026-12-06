package com.omnichat.app.ui.inbox

import androidx.compose.runtime.Immutable
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.extractFirstCleanUrl

@Immutable
data class BriefingOtpHit(
    val code: String,
    val conversationId: String,
    val chatTitle: String,
    val preview: String
)

@Immutable
data class BriefingPriorityChat(
    val conversation: ConversationItem,
    val latestSnippet: String
)

@Immutable
data class BriefingDealOrLinkHit(
    val cleanUrl: String,
    val highlightTag: String?,
    val conversationId: String,
    val chatTitle: String,
    val snippet: String
)

@Immutable
data class CatchUpBriefing(
    val totalUnreadChats: Int,
    val totalUnreadMessages: Int,
    val otpHits: List<BriefingOtpHit>,
    val priorityChats: List<BriefingPriorityChat>,
    val linkOrDealHits: List<BriefingDealOrLinkHit>,
    val channelDigestCount: Int,
    val channelDigestUnread: Int
)

/**
 * Pure on-device analyzer transforming unread Telegram conversations and synced messages
 * into a 30-second Catch-Up Briefing (OTPs, direct mentions/chats, clean deal links, channel counts)
 * with zero network calls or AI APIs.
 */
object CatchUpEngine {
    private val OTP_KEYWORD_CODE = Regex(
        "(?i)(?:otp|code|pin|verify|verification|passcode|login)\\D{0,16}(\\d{4,8})\\b"
    )
    private val CODE_BEFORE_KEYWORD = Regex(
        "(?i)\\b(\\d{4,8})\\D{0,16}(?:is your|otp|verification|code|login)"
    )
    private val PRICE_OR_DISCOUNT = Regex(
        "(?i)(₹\\s?[\\d,]+|\\$\\s?[\\d,.]+|@\\s?\\d{2,6}|\\d{1,2}%\\s?off)"
    )

    fun buildBriefing(
        conversations: List<ConversationItem>,
        recentMessages: List<ChatMessage>
    ): CatchUpBriefing {
        val visibleUnread = conversations.filter { !it.isHiddenVault && it.unreadCount > 0 }
        val convById = visibleUnread.associateBy { it.id }

        val otpHits = ArrayList<BriefingOtpHit>(4)
        val seenOtps = HashSet<String>()
        val dealHits = ArrayList<BriefingDealOrLinkHit>(8)
        val seenUrls = HashSet<String>()

        for (msg in recentMessages) {
            val conv = convById[msg.conversationId] ?: continue
            val text = msg.text.trim()
            if (text.isEmpty()) continue

            val otpMatch = OTP_KEYWORD_CODE.find(text)?.groupValues?.getOrNull(1)
                ?: CODE_BEFORE_KEYWORD.find(text)?.groupValues?.getOrNull(1)
            if (otpMatch != null && seenOtps.add("${conv.id}:$otpMatch")) {
                otpHits.add(
                    BriefingOtpHit(
                        code = otpMatch,
                        conversationId = conv.id,
                        chatTitle = conv.contactName,
                        preview = text.replace('\n', ' ').take(90)
                    )
                )
            }

            val cleanUrl = extractFirstCleanUrl(text, msg.textEntities)
            if (cleanUrl != null && seenUrls.add(cleanUrl) && dealHits.size < 10) {
                val tag = PRICE_OR_DISCOUNT.find(text)?.value?.trim()
                dealHits.add(
                    BriefingDealOrLinkHit(
                        cleanUrl = cleanUrl,
                        highlightTag = tag,
                        conversationId = conv.id,
                        chatTitle = conv.contactName,
                        snippet = text.replace('\n', ' ').take(100)
                    )
                )
            }
        }

        val priority = visibleUnread
            .filter { it.category == ConversationCategory.PERSONAL || it.unreadMentionCount > 0 }
            .sortedWith(
                compareByDescending<ConversationItem> { it.unreadMentionCount }
                    .thenByDescending { it.sortTimestampMillis }
            )
            .take(8)
            .map { conv ->
                val latest = recentMessages.firstOrNull { it.conversationId == conv.id }?.text
                    ?.replace('\n', ' ')
                    ?.takeIf { it.isNotBlank() }
                    ?: conv.lastMessage
                BriefingPriorityChat(conversation = conv, latestSnippet = latest.take(100))
            }

        val channelDigest = visibleUnread.filter {
            it.category == ConversationCategory.WORK || it.category == ConversationCategory.GROUPS
        }

        return CatchUpBriefing(
            totalUnreadChats = visibleUnread.size,
            totalUnreadMessages = visibleUnread.sumOf { it.unreadCount },
            otpHits = otpHits.take(4),
            priorityChats = priority,
            linkOrDealHits = dealHits,
            channelDigestCount = channelDigest.size,
            channelDigestUnread = channelDigest.sumOf { it.unreadCount }
        )
    }
}
