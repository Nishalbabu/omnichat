package com.omnichat.app

import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.InboxFilter
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.SampleInboxData
import com.omnichat.app.ui.inbox.computeFilterCounts
import com.omnichat.app.ui.inbox.filterAndSortConversations
import com.omnichat.app.ui.inbox.filterConversations
import com.omnichat.app.ui.inbox.formatUnreadCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying OMNICHAT Milestone 03 inbox filtering, sorting,
 * unread badge formatting, and pinning logic.
 */
class InboxFilterTest {

    private val sample = SampleInboxData.conversations

    @Test
    fun allFilterWithEmptyQueryReturnsAllConversations() {
        val result = filterConversations(sample, InboxFilter.ALL, "")
        assertEquals(sample.size, result.size)
    }

    @Test
    fun unreadFilterReturnsOnlyConversationsWithUnreadMessages() {
        val result = filterConversations(sample, InboxFilter.UNREAD, "")
        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.unreadCount > 0 })
    }

    @Test
    fun personalGroupsAndWorkFiltersMatchExpectedCategories() {
        val personal = filterConversations(sample, InboxFilter.PERSONAL, "")
        val groups = filterConversations(sample, InboxFilter.GROUPS, "")
        val work = filterConversations(sample, InboxFilter.WORK, "")

        assertTrue(personal.isNotEmpty() && personal.all { it.category == ConversationCategory.PERSONAL })
        assertTrue(groups.isNotEmpty() && groups.all { it.category == ConversationCategory.GROUPS })
        assertTrue(work.isNotEmpty() && work.all { it.category == ConversationCategory.WORK })
    }

    @Test
    fun searchQueryMatchesContactNameMessageAndPlatformCaseInsensitively() {
        val byName = filterConversations(sample, InboxFilter.ALL, "aarav")
        assertEquals(listOf("conv_1"), byName.map { it.id })

        val byMessage = filterConversations(sample, InboxFilter.ALL, "lazycolumn")
        assertEquals(listOf("conv_2"), byMessage.map { it.id })

        val byPlatform = filterConversations(sample, InboxFilter.ALL, "slack")
        assertTrue(byPlatform.isNotEmpty() && byPlatform.all { it.platform == MessagingPlatform.SLACK })
    }

    @Test
    fun filterAndSearchCombineAndReturnEmptyWhenNoMatch() {
        val combined = filterConversations(sample, InboxFilter.WORK, "neha")
        assertEquals(listOf("conv_7"), combined.map { it.id })

        val noMatch = filterConversations(sample, InboxFilter.GROUPS, "nonexistent_term_xyz")
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun whitespaceOnlyQueryBehavesLikeEmptyQueryAndTrimsSurroundingSpaces() {
        val spacesOnly = filterConversations(sample, InboxFilter.ALL, "    ")
        assertEquals(sample.size, spacesOnly.size)

        val paddedQuery = filterConversations(sample, InboxFilter.ALL, "  coffee  ")
        assertEquals(listOf("conv_4"), paddedQuery.map { it.id })

        val partialWord = filterConversations(sample, InboxFilter.ALL, "archi")
        assertEquals(listOf("conv_1"), partialWord.map { it.id })
    }

    @Test
    fun formatUnreadCountHandlesZeroNormalAndLargeCounts() {
        assertNull(formatUnreadCount(-2))
        assertNull(formatUnreadCount(0))
        assertEquals("1", formatUnreadCount(1))
        assertEquals("99", formatUnreadCount(99))
        assertEquals("99+", formatUnreadCount(100))
        assertEquals("99+", formatUnreadCount(450))
    }

    @Test
    fun pinnedConversationsAlwaysAppearFirstFollowedByRecency() {
        val updated = sample.map {
            if (it.id == "conv_8") it.copy(isPinned = true) else it
        }
        val sorted = filterAndSortConversations(updated, InboxFilter.ALL, "")
        // Both conv_1 (newer) and conv_8 (older) are pinned, so they come first in recency order.
        assertEquals("conv_1", sorted[0].id)
        assertEquals("conv_8", sorted[1].id)
        assertTrue(sorted.take(2).all { it.isPinned })
        assertTrue(sorted.drop(2).none { it.isPinned })
    }

    @Test
    fun computeFilterCountsMatchesEachFilterCategory() {
        val counts = computeFilterCounts(sample)
        assertEquals(sample.size, counts[InboxFilter.ALL])
        assertEquals(sample.count { it.unreadCount > 0 }, counts[InboxFilter.UNREAD])
        assertEquals(sample.count { it.category == ConversationCategory.PERSONAL }, counts[InboxFilter.PERSONAL])
        assertEquals(sample.count { it.category == ConversationCategory.GROUPS }, counts[InboxFilter.GROUPS])
        assertEquals(sample.count { it.category == ConversationCategory.WORK }, counts[InboxFilter.WORK])
    }

    @Test
    fun platformFilterRestrictsResultsToSelectedPlatform() {
        val slackOnly = filterAndSortConversations(
            conversations = sample,
            selectedFilter = InboxFilter.ALL,
            searchQuery = "",
            platformFilter = MessagingPlatform.SLACK
        )
        assertTrue(slackOnly.isNotEmpty())
        assertTrue(slackOnly.all { it.platform == MessagingPlatform.SLACK })
    }
}
