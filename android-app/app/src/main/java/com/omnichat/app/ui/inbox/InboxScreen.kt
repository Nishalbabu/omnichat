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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.preferences.InboxSwipeAction
import com.omnichat.app.data.preferences.LumaFocusSpace
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.integration.telegram.ActiveStoryChatItem
import com.omnichat.app.integration.telegram.TelegramChatFolder
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.Ios18SheetAction
import com.omnichat.app.ui.theme.LocalLumaCustomization
import com.omnichat.app.ui.theme.LumaTheme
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
    onMarkUnread: (String) -> Unit = {},
    mutedByChatId: Map<Long, Boolean> = emptyMap(),
    vipConversationIds: Set<String> = emptySet(),
    activeSpace: LumaFocusSpace = LumaFocusSpace.ALL,
    activeStoryChats: List<ActiveStoryChatItem> = emptyList(),
    onStoryClick: ((ActiveStoryChatItem) -> Unit)? = null,
    onOpenContactsClick: (() -> Unit)? = null,
    onOpenCallsClick: (() -> Unit)? = null,
    leftSwipeAction: InboxSwipeAction = InboxSwipeAction.ARCHIVE,
    rightSwipeAction: InboxSwipeAction = InboxSwipeAction.TOGGLE_READ,
    onSelectSpace: ((LumaFocusSpace) -> Unit)? = null,
    onToggleVip: ((String) -> Unit)? = null,
    onToggleChatMuted: ((String) -> Unit)? = null,
    onBatchPin: ((Set<String>, Boolean) -> Unit)? = null,
    onBatchArchive: ((Set<String>, Boolean) -> Unit)? = null,
    onBatchMarkRead: ((Set<String>, Boolean) -> Unit)? = null,
    onBatchHideToVault: ((Set<String>) -> Unit)? = null,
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
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val tokens = LumaTheme.tokens
    val customization = LocalLumaCustomization.current
    val isDark = tokens.isDark
    val rowSurface = if (isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dividerStart = if (customization.compactRows || customization.uiDensity == LumaUiDensity.COMPACT) 72.dp else 84.dp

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

        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selectedIds.size} selected",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedIds.size >= visibleConversations.size && visibleConversations.isNotEmpty()) {
                                "Clear"
                            } else {
                                "Select All"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.springClickable {
                                selectedIds = if (selectedIds.size >= visibleConversations.size) {
                                    emptySet()
                                } else {
                                    visibleConversations.map { it.id }.toSet()
                                }
                            }
                        )
                        Text(
                            text = "Done",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.springClickable {
                                isSelectionMode = false
                                selectedIds = emptySet()
                            }
                        )
                    }
                }
            }
        }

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

                        if (onSelectSpace != null || onOpenContactsClick != null || onOpenCallsClick != null) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onOpenContactsClick != null) {
                                    item(key = "quick_contacts") {
                                        DirectoryShortcutChip(
                                            icon = Icons.Rounded.Person,
                                            title = "Contacts",
                                            onClick = onOpenContactsClick
                                        )
                                    }
                                }
                                if (onOpenCallsClick != null) {
                                    item(key = "quick_calls") {
                                        DirectoryShortcutChip(
                                            icon = Icons.Rounded.Phone,
                                            title = "Calls",
                                            onClick = onOpenCallsClick
                                        )
                                    }
                                }
                                if ((onOpenContactsClick != null || onOpenCallsClick != null) && onSelectSpace != null) {
                                    item(key = "quick_sep") {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(18.dp)
                                                .background(tokens.cardBorder)
                                        )
                                    }
                                }
                                if (onSelectSpace != null) {
                                    items(LumaFocusSpace.entries, key = { it.name }) { space ->
                                        FolderFilterChip(
                                            title = space.label,
                                            selected = activeSpace == space,
                                            onClick = { onSelectSpace(space) }
                                        )
                                    }
                                }
                            }
                        }

                        if (activeStoryChats.isNotEmpty() && onStoryClick != null) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(activeStoryChats, key = { it.chatId }) { story ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(62.dp)
                                            .springClickable { onStoryClick(story) }
                                    ) {
                                        val bmp = rememberTelegramBitmap(story.avatarLocalPath, maxDimPx = 128)
                                        val ringModifier = if (story.unreadCount > 0) {
                                            Modifier.background(
                                                Brush.linearGradient(
                                                    listOf(tokens.outgoingBubbleStart, tokens.stealthAccent)
                                                )
                                            )
                                        } else {
                                            Modifier.background(MaterialTheme.colorScheme.outlineVariant)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(tokens.avatarShape)
                                                .then(ringModifier)
                                                .padding(2.5.dp)
                                                .clip(tokens.avatarShape)
                                                .background(MaterialTheme.colorScheme.surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bmp != null) {
                                                androidx.compose.foundation.Image(
                                                    bitmap = bmp,
                                                    contentDescription = story.chatTitle,
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(tokens.avatarShape)
                                                )
                                            } else {
                                                Text(
                                                    text = story.avatarInitials,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = story.chatTitle,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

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
                    } else {
                        item(key = "loading_skeleton") {
                            InboxLoadingSkeletonRows()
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
                            val isMuted = tdId != null && mutedByChatId[tdId] == true
                            val isVip = vipConversationIds.contains(conversation.id)
                            val runSwipeAction: (InboxSwipeAction) -> Unit = { action ->
                                when (action) {
                                    InboxSwipeAction.ARCHIVE -> onArchiveConversation(conversation.id, !conversation.isArchived)
                                    InboxSwipeAction.TOGGLE_READ -> if (conversation.unreadCount > 0) {
                                        onMarkRead(conversation.id)
                                    } else {
                                        onMarkUnread(conversation.id)
                                    }
                                    InboxSwipeAction.PIN -> onTogglePin(conversation.id)
                                    InboxSwipeAction.MUTE -> onToggleChatMuted?.invoke(conversation.id)
                                }
                            }
                            ConversationCard(
                                conversation = conversation,
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedIds = if (selectedIds.contains(conversation.id)) {
                                            selectedIds - conversation.id
                                        } else {
                                            selectedIds + conversation.id
                                        }
                                    } else {
                                        onConversationClick(conversation)
                                    }
                                },
                                onAvatarClick = if (isSelectionMode) {
                                    null
                                } else {
                                    onAvatarClick?.let { cb -> { cb(conversation) } }
                                },
                                onTogglePin = { onTogglePin(conversation.id) },
                                onLongPress = {
                                    if (isSelectionMode) {
                                        selectedIds = selectedIds + conversation.id
                                    } else {
                                        actionTarget = conversation
                                    }
                                },
                                liveTypingLabel = liveTyping,
                                isSelectionMode = isSelectionMode,
                                isSelected = selectedIds.contains(conversation.id),
                                isMuted = isMuted,
                                isVip = isVip,
                                leftSwipeAction = leftSwipeAction,
                                rightSwipeAction = rightSwipeAction,
                                onSwipeLeftArchive = { runSwipeAction(leftSwipeAction) },
                                onSwipeRightToggleRead = { runSwipeAction(rightSwipeAction) }
                            )
                            if (index < visibleConversations.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = dividerStart, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = tokens.cardBorder
                                )
                            }
                        }
                    }
                }
            }
            }

            if (isSelectionMode && selectedIds.isNotEmpty()) {
                val chosen = visibleConversations.filter { selectedIds.contains(it.id) }
                val allPinned = chosen.isNotEmpty() && chosen.all { it.isPinned }
                val anyUnread = chosen.any { it.unreadCount > 0 }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(
                        0.6.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = navBottomPadding + 68.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BatchDockAction(
                            icon = Icons.Rounded.Star,
                            label = if (allPinned) "Unpin" else "Pin",
                            onClick = {
                                onBatchPin?.invoke(selectedIds, !allPinned)
                                isSelectionMode = false
                                selectedIds = emptySet()
                            }
                        )
                        BatchDockAction(
                            icon = if (anyUnread) Icons.Rounded.Check else Icons.Rounded.Notifications,
                            label = if (anyUnread) "Read" else "Unread",
                            onClick = {
                                onBatchMarkRead?.invoke(selectedIds, anyUnread)
                                isSelectionMode = false
                                selectedIds = emptySet()
                            }
                        )
                        BatchDockAction(
                            icon = Icons.Rounded.Email,
                            label = "Archive",
                            onClick = {
                                onBatchArchive?.invoke(selectedIds, true)
                                isSelectionMode = false
                                selectedIds = emptySet()
                            }
                        )
                        if (onBatchHideToVault != null) {
                            BatchDockAction(
                                icon = Icons.Rounded.Lock,
                                label = "Vault",
                                onClick = {
                                    onBatchHideToVault(selectedIds)
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                }
                            )
                        }
                        BatchDockAction(
                            icon = Icons.Rounded.Close,
                            label = "Cancel",
                            onClick = {
                                isSelectionMode = false
                                selectedIds = emptySet()
                            }
                        )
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
                add(
                    Ios18SheetAction(
                        label = "Select Multiple Chats",
                        onClick = {
                            isSelectionMode = true
                            selectedIds = setOf(target.id)
                        }
                    )
                )
                add(
                    Ios18SheetAction(
                        label = if (target.unreadCount > 0) "Mark as Read" else "Mark as Unread",
                        onClick = {
                            if (target.unreadCount > 0) {
                                onMarkRead(target.id)
                            } else {
                                onMarkUnread(target.id)
                            }
                        }
                    )
                )
                val targetTdId = TelegramMapper.extractChatId(target.id)
                if (onToggleChatMuted != null && targetTdId != null) {
                    val isMutedNow = mutedByChatId[targetTdId] == true
                    add(
                        Ios18SheetAction(
                            label = if (isMutedNow) "Unmute Notifications" else "Mute Notifications",
                            onClick = { onToggleChatMuted(target.id) }
                        )
                    )
                }
                if (onToggleVip != null) {
                    val isVipNow = vipConversationIds.contains(target.id)
                    add(
                        Ios18SheetAction(
                            label = if (isVipNow) "Remove VIP Priority" else "Mark VIP Priority",
                            subtitle = "Always alert even during Quiet Hours",
                            onClick = { onToggleVip(target.id) }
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
private fun BatchDockAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .springClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DirectoryShortcutChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.6.dp, LumaTheme.tokens.cardBorder),
        modifier = Modifier
            .clip(CircleShape)
            .springClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FolderFilterChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LumaTheme.tokens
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
            BorderStroke(0.5.dp, tokens.cardBorder)
        },
        modifier = Modifier
            .clip(CircleShape)
            .springClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) tokens.onAccentContent else MaterialTheme.colorScheme.onSurface,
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
