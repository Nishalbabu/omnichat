package com.omnichat.app.ui.inbox

import androidx.compose.runtime.Immutable
import com.omnichat.app.data.preferences.LumaFocusSpace

/**
 * Messaging platform identity used across inbox cards and Room persistence.
 * Focused exclusively on official Telegram (TDLib) integration.
 */
enum class MessagingPlatform(val displayName: String, val shortTag: String) {
    TELEGRAM("Telegram", "TG")
}

/**
 * Conversation categories mapped from TDLib chat types:
 * Direct (Private/Secret), Groups (Basic/Supergroup), Channels (Broadcast supergroups).
 */
enum class ConversationCategory {
    PERSONAL,
    GROUPS,
    WORK
}

/**
 * Filter chips shown above the Telegram inbox conversation list.
 */
enum class InboxFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PERSONAL("Direct"),
    GROUPS("Groups"),
    WORK("Channels")
}

/**
 * Attribution origin for Room messages and chats.
 */
enum class DataOriginLabel(val badgeText: String) {
    SAMPLE("Preview"),
    LOCAL_TEST("Local Draft"),
    INTEGRATION("Telegram")
}

/**
 * Immutable UI model representing a single row in the Telegram inbox.
 */
@Immutable
data class ConversationItem(
    val id: String,
    val contactName: String,
    val avatarInitials: String,
    val lastMessage: String,
    val timestamp: String,
    val sortTimestampMillis: Long,
    val unreadCount: Int,
    val platform: MessagingPlatform = MessagingPlatform.TELEGRAM,
    val category: ConversationCategory,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val origin: DataOriginLabel = DataOriginLabel.INTEGRATION,
    val notificationKey: String? = null,
    val avatarFileId: Int = 0,
    val avatarLocalPath: String? = null,
    val draftText: String? = null,
    val folderIds: List<Int> = emptyList(),
    val unreadMentionCount: Int = 0,
    val lastReadInboxMessageId: Long = 0L,
    val messageAutoDeleteTime: Int = 0,
    val isHiddenVault: Boolean = false
)

fun buildAvatarInitials(displayName: String): String {
    val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

/**
 * Formats an unread count for badge display.
 * Returns null when count <= 0, exact numbers for 1..99, and "99+" above 99.
 */
fun formatUnreadCount(unreadCount: Int): String? {
    return when {
        unreadCount <= 0 -> null
        unreadCount > 99 -> "99+"
        else -> unreadCount.toString()
    }
}

/**
 * Computes item counts for each [InboxFilter] chip from the current conversation list.
 */
fun computeFilterCounts(conversations: List<ConversationItem>): Map<InboxFilter, Int> {
    var unread = 0
    var personal = 0
    var groups = 0
    var work = 0
    for (item in conversations) {
        if (item.unreadCount > 0) unread++
        when (item.category) {
            ConversationCategory.PERSONAL -> personal++
            ConversationCategory.GROUPS -> groups++
            ConversationCategory.WORK -> work++
        }
    }
    return mapOf(
        InboxFilter.ALL to conversations.size,
        InboxFilter.UNREAD to unread,
        InboxFilter.PERSONAL to personal,
        InboxFilter.GROUPS to groups,
        InboxFilter.WORK to work
    )
}

/**
 * Filters [conversations] by [selectedFilter] and [searchQuery],
 * then sorts pinned conversations first followed by most recent activity.
 */
fun filterAndSortConversations(
    conversations: List<ConversationItem>,
    selectedFilter: InboxFilter,
    searchQuery: String,
    platformFilter: MessagingPlatform? = null,
    activeFolderId: Int? = null
): List<ConversationItem> {
    val trimmedQuery = searchQuery.trim()
    return conversations
        .filter { item ->
            val matchesFilter = when {
                activeFolderId != null -> item.folderIds.contains(activeFolderId)
                else -> when (selectedFilter) {
                    InboxFilter.ALL -> true
                    InboxFilter.UNREAD -> item.unreadCount > 0
                    InboxFilter.PERSONAL -> item.category == ConversationCategory.PERSONAL
                    InboxFilter.GROUPS -> item.category == ConversationCategory.GROUPS
                    InboxFilter.WORK -> item.category == ConversationCategory.WORK
                }
            }

            val matchesPlatform = platformFilter == null || item.platform == platformFilter

            val matchesSearch = trimmedQuery.isEmpty() ||
                item.contactName.contains(trimmedQuery, ignoreCase = true) ||
                item.lastMessage.contains(trimmedQuery, ignoreCase = true) ||
                item.platform.displayName.contains(trimmedQuery, ignoreCase = true)

            matchesFilter && matchesPlatform && matchesSearch
        }
        .sortedWith(
            compareByDescending<ConversationItem> { it.isPinned }
                .thenByDescending { it.unreadCount > 0 }
                .thenByDescending { it.sortTimestampMillis }
        )
}

fun filterConversations(
    conversations: List<ConversationItem>,
    selectedFilter: InboxFilter,
    searchQuery: String
): List<ConversationItem> = filterAndSortConversations(conversations, selectedFilter, searchQuery)

/**
 * Applies Focus Space filtering while keeping VIP conversations pinned into active view.
 */
fun filterConversationsBySpace(
    conversations: List<ConversationItem>,
    space: LumaFocusSpace,
    vipConversationIds: Set<String> = emptySet()
): List<ConversationItem> = when (space) {
    LumaFocusSpace.ALL -> conversations
    LumaFocusSpace.WORK -> conversations.filter {
        it.category == ConversationCategory.PERSONAL ||
            it.category == ConversationCategory.GROUPS ||
            it.unreadMentionCount > 0 ||
            vipConversationIds.contains(it.id)
    }
    LumaFocusSpace.STUDY -> conversations.filter {
        it.category == ConversationCategory.WORK ||
            it.category == ConversationCategory.GROUPS ||
            vipConversationIds.contains(it.id)
    }
    LumaFocusSpace.PERSONAL -> conversations.filter {
        it.category == ConversationCategory.PERSONAL || vipConversationIds.contains(it.id)
    }
    LumaFocusSpace.GAMING -> conversations.filter {
        it.category == ConversationCategory.GROUPS ||
            it.category == ConversationCategory.WORK ||
            vipConversationIds.contains(it.id)
    }
}

/**
 * No multi-platform sample rows are seeded into Room on first launch.
 */
object SampleInboxData {
    val conversations: List<ConversationItem> = emptyList()
}
