package com.omnichat.app.ui.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.Ios18SheetAction
import com.omnichat.app.ui.theme.OmniChatTheme

/**
 * Pure iOS 18 Chats inbox with collapsing large header, capsule search + animated "Cancel",
 * UISegmentedControl folder bar, edge-to-edge indented hairline rows, and haptic action sheet.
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
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    var actionTarget by remember { mutableStateOf<ConversationItem?>(null) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rowSurface = if (isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(rowSurface)
    ) {
        InboxTopBar(
            unreadTotal = totalUnread,
            connectionLabel = connectionLabel,
            isSyncing = isSyncing,
            isCollapsed = isCollapsed,
            onUnifiedSearchClick = onUnifiedSearchClick,
            onSyncClick = onSyncClick,
            onSettingsClick = onSettingsClick
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(rowSurface),
            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp + navBottomPadding)
        ) {
            item(key = "inbox_search_controls") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Ios18SearchField(
                        query = searchQuery,
                        placeholder = "Search chats",
                        onQueryChange = onSearchQueryChange
                    )

                    Ios18SegmentedControl(
                        items = InboxFilter.entries,
                        selectedItem = selectedFilter,
                        labelOf = { filter ->
                            val count = filterCounts[filter] ?: 0
                            if (count > 0 && filter != InboxFilter.ALL) {
                                "${filter.label} $count"
                            } else {
                                filter.label
                            }
                        },
                        onItemSelected = onFilterSelected
                    )

                    val trimmedQuery = searchQuery.trim()
                    if (trimmedQuery.isNotEmpty()) {
                        val matchWord = if (visibleConversations.size == 1) "result" else "results"
                        Text(
                            text = "${visibleConversations.size} $matchWord for \"$trimmedQuery\"",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (visibleConversations.isEmpty()) {
                item(key = "empty_inbox") {
                    EmptyInboxState(
                        isInboxCompletelyEmpty = conversations.isEmpty(),
                        selectedFilter = selectedFilter,
                        searchQuery = searchQuery,
                        isSyncing = isSyncing,
                        onSyncClick = onSyncClick,
                        onClearSearch = { onSearchQueryChange("") },
                        onResetFilters = { onFilterSelected(InboxFilter.ALL) }
                    )
                }
            } else {
                itemsIndexed(
                    items = visibleConversations,
                    key = { _, conv -> conv.id }
                ) { index, conversation ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        ConversationCard(
                            conversation = conversation,
                            onClick = { onConversationClick(conversation) },
                            onTogglePin = { onTogglePin(conversation.id) },
                            onLongPress = { actionTarget = conversation }
                        )
                        if (index < visibleConversations.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 84.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
    }

    actionTarget?.let { target ->
        Ios18ActionSheet(
            title = target.contactName,
            subtitle = target.lastMessage,
            actions = listOf(
                Ios18SheetAction(
                    label = "Open Conversation",
                    isPrimary = true,
                    onClick = { onConversationClick(target) }
                ),
                Ios18SheetAction(
                    label = if (target.isPinned) "Unpin Chat" else "Pin Chat to Top",
                    onClick = { onTogglePin(target.id) }
                )
            ),
            onDismiss = { actionTarget = null }
        )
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
