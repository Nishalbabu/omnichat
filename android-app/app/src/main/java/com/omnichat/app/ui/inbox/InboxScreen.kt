package com.omnichat.app.ui.inbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.theme.OmniChatTheme

/**
 * Main Telegram inbox content with iOS-inspired grouped cards and smooth item placement animations.
 */
@Composable
fun InboxScreen(
    conversations: List<ConversationItem>,
    visibleConversations: List<ConversationItem>,
    filterCounts: Map<InboxFilter, Int>,
    totalUnread: Int,
    searchQuery: String,
    selectedFilter: InboxFilter,
    connectionLabel: String,
    isSyncing: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (InboxFilter) -> Unit,
    onConversationClick: (ConversationItem) -> Unit,
    onTogglePin: (String) -> Unit,
    onUnifiedSearchClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        InboxTopBar(
            unreadTotal = totalUnread,
            connectionLabel = connectionLabel,
            isSyncing = isSyncing,
            onUnifiedSearchClick = onUnifiedSearchClick,
            onSyncClick = onSyncClick,
            onSettingsClick = onSettingsClick
        )

        InboxSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange
        )

        InboxFilterRow(
            selectedFilter = selectedFilter,
            filterCounts = filterCounts,
            onFilterSelected = onFilterSelected
        )

        val trimmedQuery = searchQuery.trim()
        if (trimmedQuery.isNotEmpty()) {
            val matchWord = if (visibleConversations.size == 1) "result" else "results"
            Text(
                text = "${visibleConversations.size} $matchWord for \"$trimmedQuery\"",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            )
        }

        if (visibleConversations.isEmpty()) {
            EmptyInboxState(
                isInboxCompletelyEmpty = conversations.isEmpty(),
                selectedFilter = selectedFilter,
                searchQuery = searchQuery,
                isSyncing = isSyncing,
                onSyncClick = onSyncClick,
                onClearSearch = { onSearchQueryChange("") },
                onResetFilters = { onFilterSelected(InboxFilter.ALL) }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = visibleConversations,
                    key = { it.id }
                ) { conversation ->
                    ConversationCard(
                        conversation = conversation,
                        onClick = { onConversationClick(conversation) },
                        onTogglePin = { onTogglePin(conversation.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InboxScreenPreview() {
    OmniChatTheme {
        val sample = listOf(
            ConversationItem(
                id = "tg_1",
                contactName = "Aarav Mehta",
                avatarInitials = "AM",
                lastMessage = "See you in 10 minutes!",
                timestamp = "14:22",
                sortTimestampMillis = 1764319920000L,
                unreadCount = 2,
                category = ConversationCategory.PERSONAL,
                isPinned = true
            )
        )
        InboxScreen(
            conversations = sample,
            visibleConversations = sample,
            filterCounts = computeFilterCounts(sample),
            totalUnread = 2,
            searchQuery = "",
            selectedFilter = InboxFilter.ALL,
            connectionLabel = "Connected",
            isSyncing = false,
            onSearchQueryChange = {},
            onFilterSelected = {},
            onConversationClick = {},
            onTogglePin = {},
            onUnifiedSearchClick = {},
            onSyncClick = {},
            onSettingsClick = {}
        )
    }
}
