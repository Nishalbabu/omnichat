package com.omnichat.app

import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.InboxFilter
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.computeFilterCounts
import com.omnichat.app.ui.inbox.filterAndSortConversations
import com.omnichat.app.ui.inbox.filterConversations
import com.omnichat.app.ui.inbox.formatUnreadCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Telegram inbox filtering, sorting, unread badge formatting, and pinning.
 */
class InboxFilterTest {

    private val chats = listOf(
        ConversationItem(
            id = "tg_1",
            contactName = "Aarav Mehta",
            avatarInitials = "AM",
            lastMessage = "Sent the updated architectural sketch for review.",
            timestamp = "14:22",
            sortTimestampMillis = 1764319920000L,
            unreadCount = 2,
            platform = MessagingPlatform.TELEGRAM,
            category = ConversationCategory.PERSONAL,
            isPinned = true,
            origin = DataOriginLabel.INTEGRATION
        ),
        ConversationItem(
            id = "tg_2",
            contactName = "Android Study Group",
            avatarInitials = "AS",
            lastMessage = "Maya: Let's cover LazyColumn keys in tonight's session.",
            timestamp = "13:45",
            sortTimestampMillis = 1764317700000L,
            unreadCount = 128,
            platform = MessagingPlatform.TELEGRAM,
            category = ConversationCategory.GROUPS,
            isPinned = false,
            origin = DataOriginLabel.INTEGRATION
        ),
        ConversationItem(
            id = "tg_3",
            contactName = "Kotlin Announcements",
            avatarInitials = "KA",
            lastMessage = "Compose BOM update released with performance fixes.",
            timestamp = "12:10",
            sortTimestampMillis = 1764312000000L,
            unreadCount = 0,
            platform = MessagingPlatform.TELEGRAM,
            category = ConversationCategory.WORK,
            isPinned = false,
            origin = DataOriginLabel.INTEGRATION
        ),
        ConversationItem(
            id = "tg_4",
            contactName = "Priya Nair",
            avatarInitials = "PN",
            lastMessage = "Are we still on for coffee around 6 PM?",
            timestamp = "11:08",
            sortTimestampMillis = 1764308280000L,
            unreadCount = 0,
            platform = MessagingPlatform.TELEGRAM,
            category = ConversationCategory.PERSONAL,
            isPinned = false,
            origin = DataOriginLabel.INTEGRATION
        )
    )

    @Test
    fun allFilterWithEmptyQueryReturnsAllConversations() {
        val result = filterConversations(chats, InboxFilter.ALL, "")
        assertEquals(chats.size, result.size)
    }

    @Test
    fun unreadFilterReturnsOnlyConversationsWithUnreadMessages() {
        val result = filterConversations(chats, InboxFilter.UNREAD, "")
        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.unreadCount > 0 })
    }

    @Test
    fun directGroupsAndChannelsFiltersMatchExpectedCategories() {
        val direct = filterConversations(chats, InboxFilter.PERSONAL, "")
        val groups = filterConversations(chats, InboxFilter.GROUPS, "")
        val channels = filterConversations(chats, InboxFilter.WORK, "")

        assertTrue(direct.isNotEmpty() && direct.all { it.category == ConversationCategory.PERSONAL })
        assertTrue(groups.isNotEmpty() && groups.all { it.category == ConversationCategory.GROUPS })
        assertTrue(channels.isNotEmpty() && channels.all { it.category == ConversationCategory.WORK })
    }

    @Test
    fun searchQueryMatchesContactNameAndMessageCaseInsensitively() {
        val byName = filterConversations(chats, InboxFilter.ALL, "aarav")
        assertEquals(listOf("tg_1"), byName.map { it.id })

        val byMessage = filterConversations(chats, InboxFilter.ALL, "lazycolumn")
        assertEquals(listOf("tg_2"), byMessage.map { it.id })
    }

    @Test
    fun filterAndSearchCombineAndReturnEmptyWhenNoMatch() {
        val combined = filterConversations(chats, InboxFilter.WORK, "compose")
        assertEquals(listOf("tg_3"), combined.map { it.id })

        val noMatch = filterConversations(chats, InboxFilter.GROUPS, "nonexistent_term_xyz")
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun whitespaceOnlyQueryBehavesLikeEmptyQueryAndTrimsSurroundingSpaces() {
        val spacesOnly = filterConversations(chats, InboxFilter.ALL, "    ")
        assertEquals(chats.size, spacesOnly.size)

        val paddedQuery = filterConversations(chats, InboxFilter.ALL, "  coffee  ")
        assertEquals(listOf("tg_4"), paddedQuery.map { it.id })
    }

    @Test
    fun formatUnreadCountHandlesZeroNormalAndLargeCounts() {
        assertNull(formatUnreadCount(-2))
        assertNull(formatUnreadCount(0))
        assertEquals("1", formatUnreadCount(1))
        assertEquals("99", formatUnreadCount(99))
        assertEquals("99+", formatUnreadCount(100))
    }

    @Test
    fun pinnedConversationsAlwaysAppearFirstFollowedByRecency() {
        val updated = chats.map {
            if (it.id == "tg_4") it.copy(isPinned = true) else it
        }
        val sorted = filterAndSortConversations(updated, InboxFilter.ALL, "")
        assertEquals("tg_1", sorted[0].id)
        assertEquals("tg_4", sorted[1].id)
        assertTrue(sorted.take(2).all { it.isPinned })
        assertTrue(sorted.drop(2).none { it.isPinned })
    }

    @Test
    fun computeFilterCountsMatchesEachFilterCategory() {
        val counts = computeFilterCounts(chats)
        assertEquals(chats.size, counts[InboxFilter.ALL])
        assertEquals(chats.count { it.unreadCount > 0 }, counts[InboxFilter.UNREAD])
        assertEquals(chats.count { it.category == ConversationCategory.PERSONAL }, counts[InboxFilter.PERSONAL])
        assertEquals(chats.count { it.category == ConversationCategory.GROUPS }, counts[InboxFilter.GROUPS])
        assertEquals(chats.count { it.category == ConversationCategory.WORK }, counts[InboxFilter.WORK])
    }

    @Test
    fun unreadConversationsAppearAtTopSortedByTimeWhenNotPinned() {
        val mixed = listOf(
            chats[2].copy(id = "read_newest", isPinned = false, unreadCount = 0, sortTimestampMillis = 3000L),
            chats[3].copy(id = "unread_older", isPinned = false, unreadCount = 1, sortTimestampMillis = 1000L),
            chats[1].copy(id = "unread_newer", isPinned = false, unreadCount = 5, sortTimestampMillis = 2000L),
            chats[0].copy(id = "read_oldest", isPinned = false, unreadCount = 0, sortTimestampMillis = 500L)
        )
        val sorted = filterAndSortConversations(mixed, InboxFilter.ALL, "")
        assertEquals(
            listOf("unread_newer", "unread_older", "read_newest", "read_oldest"),
            sorted.map { it.id }
        )
    }
}
