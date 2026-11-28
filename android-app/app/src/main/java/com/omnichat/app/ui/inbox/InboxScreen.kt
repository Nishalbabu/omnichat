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
 * Main OMNICHAT unified inbox content hosted inside the root navigation scaffold.
 */
@Composable
fun InboxScreen(
    conversations: List<ConversationItem>,
    visibleConversations: List<ConversationItem>,
    filterCounts: Map<InboxFilter, Int>,
    totalUnread: Int,
    searchQuery: String,
    selectedFilter: InboxFilter,
    selectedPlatform: MessagingPlatform?,
    notificationAccessEnabled: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (InboxFilter) -> Unit,
    onPlatformSelected: (MessagingPlatform?) -> Unit,
    onConversationClick: (ConversationItem) -> Unit,
    onTogglePin: (String) -> Unit,
    onUnifiedSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        InboxTopBar(
            unreadTotal = totalUnread,
            notificationAccessEnabled = notificationAccessEnabled,
            onUnifiedSearchClick = onUnifiedSearchClick,
            onNotificationsClick = onNotificationsClick,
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

        PlatformFilterRow(
            selectedPlatform = selectedPlatform,
            onPlatformSelected = onPlatformSelected
        )

        val trimmedQuery = searchQuery.trim()
        if (trimmedQuery.isNotEmpty()) {
            val matchWord = if (visibleConversations.size == 1) "match" else "matches"
            Text(
                text = "${visibleConversations.size} local $matchWord for \"$trimmedQuery\"",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            )
        }

        if (visibleConversations.isEmpty()) {
            EmptyInboxState(
                isInboxCompletelyEmpty = conversations.isEmpty(),
                selectedFilter = selectedFilter,
                selectedPlatform = selectedPlatform,
                searchQuery = searchQuery,
                onClearSearch = { onSearchQueryChange("") },
                onResetFilters = {
                    onFilterSelected(InboxFilter.ALL)
                    onPlatformSelected(null)
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = visibleConversations,
                    key = { it.id }
                ) { conversation ->
                    ConversationCard(
                        conversation = conversation,
                        onClick = { onConversationClick(conversation) },
                        onTogglePin = { onTogglePin(conversation.id) }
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
        val sample = SampleInboxData.conversations
        InboxScreen(
            conversations = sample,
            visibleConversations = filterAndSortConversations(sample, InboxFilter.ALL, ""),
            filterCounts = computeFilterCounts(sample),
            totalUnread = sample.sumOf { it.unreadCount },
            searchQuery = "",
            selectedFilter = InboxFilter.ALL,
            selectedPlatform = null,
            notificationAccessEnabled = false,
            onSearchQueryChange = {},
            onFilterSelected = {},
            onPlatformSelected = {},
            onConversationClick = {},
            onTogglePin = {},
            onUnifiedSearchClick = {},
            onNotificationsClick = {},
            onSettingsClick = {}
        )
    }
}
