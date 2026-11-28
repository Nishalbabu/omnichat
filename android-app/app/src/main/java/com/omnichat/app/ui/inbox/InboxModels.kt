package com.omnichat.app.ui.inbox

/**
 * Supported messaging platforms represented in OMNICHAT.
 * Platform tags use OMNICHAT's original geometric glyphs and text labels.
 */
enum class MessagingPlatform(val displayName: String, val shortTag: String) {
    TELEGRAM("Telegram", "TG"),
    WHATSAPP("WhatsApp", "WA"),
    INSTAGRAM("Instagram", "IG"),
    MESSENGER("Messenger", "MSG"),
    DISCORD("Discord", "DC"),
    SLACK("Slack", "SLK")
}

/**
 * High-level conversation categories used by the inbox filter chips.
 */
enum class ConversationCategory {
    PERSONAL,
    GROUPS,
    WORK
}

/**
 * Filter chips shown above the OMNICHAT conversation list.
 */
enum class InboxFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PERSONAL("Personal"),
    GROUPS("Groups"),
    WORK("Work")
}

/**
 * Distinguishes where a conversation/message came from so sample data,
 * Android notifications, local test messages, and real integrations are never mixed silently.
 */
enum class DataOriginLabel(val badgeText: String) {
    SAMPLE("Sample"),
    LOCAL_TEST("Local Test"),
    NOTIFICATION("Notification"),
    INTEGRATION("Connected")
}

/**
 * Immutable UI model representing a single row in the OMNICHAT inbox.
 */
data class ConversationItem(
    val id: String,
    val contactName: String,
    val avatarInitials: String,
    val lastMessage: String,
    val timestamp: String,
    val sortTimestampMillis: Long,
    val unreadCount: Int,
    val platform: MessagingPlatform,
    val category: ConversationCategory,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val origin: DataOriginLabel = DataOriginLabel.SAMPLE,
    val notificationKey: String? = null
)

/**
 * Formats an unread count for badge display.
 * Returns null when count <= 0 so zero badges are hidden cleanly,
 * exact numbers for 1..99, and "99+" for larger counts.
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
    return mapOf(
        InboxFilter.ALL to conversations.size,
        InboxFilter.UNREAD to conversations.count { it.unreadCount > 0 },
        InboxFilter.PERSONAL to conversations.count { it.category == ConversationCategory.PERSONAL },
        InboxFilter.GROUPS to conversations.count { it.category == ConversationCategory.GROUPS },
        InboxFilter.WORK to conversations.count { it.category == ConversationCategory.WORK }
    )
}

/**
 * Filters [conversations] by [selectedFilter], optional [platformFilter], and [searchQuery],
 * then sorts pinned conversations first followed by most recent activity.
 */
fun filterAndSortConversations(
    conversations: List<ConversationItem>,
    selectedFilter: InboxFilter,
    searchQuery: String,
    platformFilter: MessagingPlatform? = null
): List<ConversationItem> {
    val trimmedQuery = searchQuery.trim()
    return conversations
        .filter { item ->
            val matchesFilter = when (selectedFilter) {
                InboxFilter.ALL -> true
                InboxFilter.UNREAD -> item.unreadCount > 0
                InboxFilter.PERSONAL -> item.category == ConversationCategory.PERSONAL
                InboxFilter.GROUPS -> item.category == ConversationCategory.GROUPS
                InboxFilter.WORK -> item.category == ConversationCategory.WORK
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
                .thenByDescending { it.sortTimestampMillis }
        )
}

fun filterConversations(
    conversations: List<ConversationItem>,
    selectedFilter: InboxFilter,
    searchQuery: String
): List<ConversationItem> = filterAndSortConversations(conversations, selectedFilter, searchQuery)

/**
 * Local sample data used to seed Room once on first launch.
 */
object SampleInboxData {
    val conversations = listOf(
        ConversationItem(
            id = "conv_1",
            contactName = "Aarav Mehta",
            avatarInitials = "AM",
            lastMessage = "Sent the updated architectural sketch for review.",
            timestamp = "14:22",
            sortTimestampMillis = 1764319920000L,
            unreadCount = 2,
            platform = MessagingPlatform.TELEGRAM,
            category = ConversationCategory.PERSONAL,
            isPinned = true
        ),
        ConversationItem(
            id = "conv_2",
            contactName = "Android Study Group",
            avatarInitials = "AS",
            lastMessage = "Maya: Let's cover LazyColumn keys in tonight's session.",
            timestamp = "13:45",
            sortTimestampMillis = 1764317700000L,
            unreadCount = 128,
            platform = MessagingPlatform.DISCORD,
            category = ConversationCategory.GROUPS,
            isPinned = false
        ),
        ConversationItem(
            id = "conv_3",
            contactName = "Design Ops (#releases)",
            avatarInitials = "DO",
            lastMessage = "Dark palette contrast check passed across all screens.",
            timestamp = "12:10",
            sortTimestampMillis = 1764312000000L,
            unreadCount = 1,
            platform = MessagingPlatform.SLACK,
            category = ConversationCategory.WORK,
            isPinned = false
        ),
        ConversationItem(
            id = "conv_4",
            contactName = "Priya Nair",
            avatarInitials = "PN",
            lastMessage = "Are we still on for coffee around 6 PM?",
            timestamp = "11:08",
            sortTimestampMillis = 1764308280000L,
            unreadCount = 0,
            platform = MessagingPlatform.WHATSAPP,
            category = ConversationCategory.PERSONAL,
            isPinned = false
        ),
        ConversationItem(
            id = "conv_5",
            contactName = "Karan Kapoor",
            avatarInitials = "KK",
            lastMessage = "Shared a reel from the photography walk.",
            timestamp = "Yesterday",
            sortTimestampMillis = 1764244800000L,
            unreadCount = 0,
            platform = MessagingPlatform.INSTAGRAM,
            category = ConversationCategory.PERSONAL,
            isPinned = false
        ),
        ConversationItem(
            id = "conv_6",
            contactName = "Weekend Trek Crew",
            avatarInitials = "WT",
            lastMessage = "Rohan: Meeting point is the north trailhead at 6:30.",
            timestamp = "Yesterday",
            sortTimestampMillis = 1764230400000L,
            unreadCount = 3,
            platform = MessagingPlatform.MESSENGER,
            category = ConversationCategory.GROUPS,
            isPinned = false
        ),
        ConversationItem(
            id = "conv_7",
            contactName = "Neha Verma",
            avatarInitials = "NV",
            lastMessage = "Please confirm the Q4 milestone checklist before Friday.",
            timestamp = "Nov 26",
            sortTimestampMillis = 1764144000000L,
            unreadCount = 0,
            platform = MessagingPlatform.SLACK,
            category = ConversationCategory.WORK,
            isPinned = false
        ),
        ConversationItem(
            id = "conv_8",
            contactName = "Vikram Joshi",
            avatarInitials = "VJ",
            lastMessage = "Thanks! Got the build notes and Gradle links.",
            timestamp = "Nov 25",
            sortTimestampMillis = 1764057600000L,
            unreadCount = 0,
            platform = MessagingPlatform.WHATSAPP,
            category = ConversationCategory.WORK,
            isPinned = false
        )
    )
}
