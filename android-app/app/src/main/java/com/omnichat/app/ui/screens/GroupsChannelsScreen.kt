package com.omnichat.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationCard
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18CollapsingHeader
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.Ios18SheetAction

enum class GroupChannelFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    GROUPS("Groups"),
    CHANNELS("Channels")
}

/**
 * Dedicated iOS 18 Groups & Channels hub keeping the main Chats inbox cleanly focused on personal threads.
 */
@Composable
fun GroupsChannelsScreen(
    conversations: List<ConversationItem>,
    onConversationClick: (ConversationItem) -> Unit,
    onAvatarClick: (ConversationItem) -> Unit,
    onTogglePin: (String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(GroupChannelFilter.ALL) }
    var actionTarget by remember { mutableStateOf<ConversationItem?>(null) }

    val visibleList = remember(conversations, searchQuery, selectedFilter) {
        val q = searchQuery.trim()
        conversations.filter { item ->
            val matchesFilter = when (selectedFilter) {
                GroupChannelFilter.ALL -> true
                GroupChannelFilter.UNREAD -> item.unreadCount > 0
                GroupChannelFilter.GROUPS -> item.category == ConversationCategory.GROUPS
                GroupChannelFilter.CHANNELS -> item.category == ConversationCategory.WORK
            }
            val matchesQuery = q.isEmpty() ||
                item.contactName.contains(q, ignoreCase = true) ||
                item.lastMessage.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val counts = remember(conversations) {
        mapOf(
            GroupChannelFilter.ALL to conversations.size,
            GroupChannelFilter.UNREAD to conversations.count { it.unreadCount > 0 },
            GroupChannelFilter.GROUPS to conversations.count { it.category == ConversationCategory.GROUPS },
            GroupChannelFilter.CHANNELS to conversations.count { it.category == ConversationCategory.WORK }
        )
    }

    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12
        }
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rowSurface = if (isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(rowSurface)
    ) {
        Ios18CollapsingHeader(
            title = "Groups & Channels",
            isCollapsed = isCollapsed
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp + navBottomPadding)
        ) {
            item(key = "groups_controls") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Ios18SearchField(
                        query = searchQuery,
                        placeholder = "Search groups & channels",
                        onQueryChange = { searchQuery = it }
                    )
                    Ios18SegmentedControl(
                        items = GroupChannelFilter.entries,
                        selectedItem = selectedFilter,
                        labelOf = { filter ->
                            val c = counts[filter] ?: 0
                            if (c > 0 && filter != GroupChannelFilter.ALL) "${filter.label} $c" else filter.label
                        },
                        onItemSelected = { selectedFilter = it }
                    )
                }
            }

            if (visibleList.isEmpty()) {
                item(key = "groups_empty") {
                    InfoCard(
                        title = when {
                            conversations.isEmpty() -> "No Groups or Channels"
                            selectedFilter == GroupChannelFilter.UNREAD -> "All Caught Up"
                            else -> "No Matches"
                        },
                        body = if (conversations.isEmpty()) {
                            "Groups and channels you join on Telegram appear here automatically."
                        } else {
                            "Try another filter or clear your search."
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = visibleList,
                    key = { _, conv -> conv.id },
                    contentType = { _, conv -> conv.category }
                ) { index, conversation ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ConversationCard(
                            conversation = conversation,
                            onClick = { onConversationClick(conversation) },
                            onAvatarClick = { onAvatarClick(conversation) },
                            onTogglePin = { onTogglePin(conversation.id) },
                            onLongPress = { actionTarget = conversation }
                        )
                        if (index < visibleList.lastIndex) {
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
                    label = "Open",
                    isPrimary = true,
                    onClick = { onConversationClick(target) }
                ),
                Ios18SheetAction(
                    label = "View Info & Photo",
                    onClick = { onAvatarClick(target) }
                ),
                Ios18SheetAction(
                    label = if (target.isPinned) "Unpin" else "Pin to Top",
                    onClick = { onTogglePin(target.id) }
                )
            ),
            onDismiss = { actionTarget = null }
        )
    }
}
