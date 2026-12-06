package com.omnichat.app.ui.inbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.integration.telegram.TelegramChatFolder
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.Ios18SheetAction
import com.omnichat.app.ui.theme.OmniChatTheme
import com.omnichat.app.ui.theme.springClickable

/**
 * Pure iOS 18 Chats inbox with collapsing title, single capsule search bar + inline deep-search
 * entry, UISegmentedControl folders, pull-to-refresh sync, and haptic long-press actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    hasLoadedInitialData: Boolean = true,
    showCategoryFilters: Boolean = true,
    chatActionLabels: Map<Long, String> = emptyMap(),
    chatFolders: List<TelegramChatFolder> = emptyList(),
    activeFolderId: Int? = null,
    onFolderSelected: (Int?) -> Unit = {},
    isGhostMode: Boolean = false,
    onToggleGhostMode: (() -> Unit)? = null,
    onChatsTitleLongPress: (() -> Unit)? = null,
    onOpenCatchUpClick: (() -> Unit)? = null,
    onHideToVault: ((ConversationItem) -> Unit)? = null,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (InboxFilter) -> Unit,
    onConversationClick: (ConversationItem) -> Unit,
    onAvatarClick: ((ConversationItem) -> Unit)? = null,
    onTogglePin: (String) -> Unit,
    onMarkRead: (String) -> Unit = {},
    onSneakPeekClick: ((ConversationItem) -> Unit)? = null,
    onArchiveConversation: (String, Boolean) -> Unit = { _, _ -> },
    onNewChatClick: (() -> Unit)? = null,
    onUnifiedSearchClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()
    val showRefreshSpinner = isSyncing || pullRefreshState.distanceFraction > 0.05f
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12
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
            isGhostMode = isGhostMode,
            onToggleGhostMode = onToggleGhostMode,
            onChatsTitleLongPress = onChatsTitleLongPress,
            onUnifiedSearchClick = onUnifiedSearchClick,
            onSyncClick = onSyncClick,
            onSettingsClick = onSettingsClick,
            onNewChatClick = onNewChatClick
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(rowSurface)
                .pullToRefresh(
                    state = pullRefreshState,
                    isRefreshing = isSyncing,
                    onRefresh = onSyncClick
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Small circular refresh indicator cleanly above the search bar without overlapping it
                AnimatedVisibility(
                    visible = showRefreshSpinner,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            CircularProgressIndicator(
                                progress = { pullRefreshState.distanceFraction.coerceIn(0f, 1f) },
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp + navBottomPadding)
                ) {
                item(key = "inbox_search_controls", contentType = "controls") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Ios18SearchField(
                            query = searchQuery,
                            placeholder = "Search",
                            onQueryChange = onSearchQueryChange
                        )

                        val filterItems = remember(showCategoryFilters) {
                            if (showCategoryFilters) {
                                InboxFilter.entries
                            } else {
                                listOf(InboxFilter.ALL, InboxFilter.UNREAD)
                            }
                        }
                        val activeFilter = if (selectedFilter in filterItems) selectedFilter else InboxFilter.ALL
                        Ios18SegmentedControl(
                            items = filterItems,
                            selectedItem = activeFilter,
                            labelOf = { filter ->
                                val count = filterCounts[filter] ?: 0
                                if (count > 0 && filter != InboxFilter.ALL) {
                                    "${filter.label} $count"
                                } else {
                                    filter.label
                                }
                            },
                            onItemSelected = { filter ->
                                if (activeFolderId != null) onFolderSelected(null)
                                onFilterSelected(filter)
                            }
                        )

                        if (chatFolders.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "folder_all") {
                                    val selected = activeFolderId == null
                                    FolderFilterChip(
                                        title = "All Folders",
                                        selected = selected,
                                        onClick = { onFolderSelected(null) }
                                    )
                                }
                                items(chatFolders, key = { it.id }) { folder ->
                                    FolderFilterChip(
                                        title = folder.title,
                                        selected = activeFolderId == folder.id,
                                        onClick = {
                                            onFolderSelected(if (activeFolderId == folder.id) null else folder.id)
                                        }
                                    )
                                }
                            }
                        }

                        val trimmedQuery = searchQuery.trim()
                        if (totalUnread >= 3 && trimmedQuery.isEmpty() && onOpenCatchUpClick != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .springClickable(pressedScale = 0.98f, onClick = onOpenCatchUpClick),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Catch-Up Briefing • $totalUnread unread",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (trimmedQuery.isNotEmpty()) {
                            val matchWord = if (visibleConversations.size == 1) "chat" else "chats"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${visibleConversations.size} $matchWord matched",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .springClickable(pressedScale = 0.98f, onClick = onUnifiedSearchClick),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Search all past messages",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (visibleConversations.isEmpty()) {
                    if (hasLoadedInitialData) {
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
                    }
                } else {
                    itemsIndexed(
                        items = visibleConversations,
                        key = { _, conv -> conv.id },
                        contentType = { _, conv -> conv.category }
                    ) { index, conversation ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val tdId = TelegramMapper.extractChatId(conversation.id)
                            val liveTyping = tdId?.let { chatActionLabels[it] }
                            ConversationCard(
                                conversation = conversation,
                                onClick = { onConversationClick(conversation) },
                                onAvatarClick = onAvatarClick?.let { cb -> { cb(conversation) } },
                                onTogglePin = { onTogglePin(conversation.id) },
                                onLongPress = { actionTarget = conversation },
                                liveTypingLabel = liveTyping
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
        }
    }

    actionTarget?.let { target ->
        Ios18ActionSheet(
            title = target.contactName,
            subtitle = target.lastMessage,
            actions = buildList {
                add(
                    Ios18SheetAction(
                        label = "Open Conversation",
                        isPrimary = true,
                        onClick = { onConversationClick(target) }
                    )
                )
                if (onSneakPeekClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Sneak Peek (No Read Receipt)",
                            subtitle = "Preview latest messages invisibly",
                            onClick = { onSneakPeekClick(target) }
                        )
                    )
                }
                if (target.unreadCount > 0) {
                    add(
                        Ios18SheetAction(
                            label = "Mark as Read",
                            onClick = { onMarkRead(target.id) }
                        )
                    )
                }
                add(
                    Ios18SheetAction(
                        label = if (target.isPinned) "Unpin Chat" else "Pin Chat to Top",
                        onClick = { onTogglePin(target.id) }
                    )
                )
                if (onHideToVault != null) {
                    add(
                        Ios18SheetAction(
                            label = "Move to Stealth Vault",
                            subtitle = "Hide from Chats, Search & Notifications",
                            onClick = { onHideToVault(target) }
                        )
                    )
                }
                add(
                    Ios18SheetAction(
                        label = if (target.isArchived) "Unarchive Chat" else "Archive Chat",
                        isDestructive = !target.isArchived,
                        onClick = { onArchiveConversation(target.id, !target.isArchived) }
                    )
                )
            },
            onDismiss = { actionTarget = null }
        )
    }
}

@Composable
private fun FolderFilterChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
        modifier = Modifier
            .clip(CircleShape)
            .springClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
