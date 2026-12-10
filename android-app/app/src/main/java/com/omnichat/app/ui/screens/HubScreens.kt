package com.omnichat.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.dao.SearchResultFilter
import com.omnichat.app.data.local.dao.filterSearchHits
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.integration.telegram.TelegramStorageSummary
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.chat.formatFileSize
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.buildAvatarInitials
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18CollapsingHeader
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.IosDownloadIcon
import com.omnichat.app.ui.theme.LumaBrandMark
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.springClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun IosPushTopBar(
    title: String,
    subtitle: String? = null,
    backLabel: String = "Back",
    onBackClick: () -> Unit
) {
    val headerBg = LumaTheme.tokens.glassHeaderBg

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = headerBg,
        tonalElevation = 0.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .springClickable(pressedScale = 0.92f, onClick = onBackClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = backLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = backLabel,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 84.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
internal fun IosSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        modifier = modifier.padding(start = 16.dp, bottom = 6.dp),
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun IosGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LumaTheme.tokens
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.55.dp, tokens.cardBorder)
    ) {
        Column(content = content)
    }
}

@Composable
internal fun SettingsDivider(startPaddingDp: Int = 16) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startPaddingDp.dp),
        thickness = 0.5.dp,
        color = LumaTheme.tokens.cardBorder
    )
}

@Composable
internal fun IosIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(tint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
internal fun InfoCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(4.dp))
                action()
            }
        }
    }
}

/**
 * Pure iOS 18 local message search across synced Telegram threads.
 */
@Composable
fun UnifiedSearchScreen(
    results: List<MessageSearchHit>,
    recentQueries: List<String> = emptyList(),
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit = {},
    onClearRecentQueries: () -> Unit = {},
    onResultClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(SearchResultFilter.ALL) }
    val filteredResults = remember(results, activeFilter) {
        filterSearchHits(results, activeFilter)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            IosPushTopBar(
                title = "Search Messages",
                subtitle = "Local Luma index",
                backLabel = "Chats",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Ios18SearchField(
                query = query,
                placeholder = "Search message text or contact",
                onQueryChange = {
                    query = it
                    onQueryChange(it)
                }
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchResultFilter.entries, key = { it.name }) { filter ->
                    val selected = activeFilter == filter
                    val count = if (query.trim().isEmpty()) {
                        0
                    } else {
                        filterSearchHits(results, filter).size
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .springClickable { activeFilter = filter }
                    ) {
                        Text(
                            text = if (query.trim().isEmpty()) {
                                filter.label
                            } else {
                                "${filter.label} ($count)"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) LumaTheme.tokens.onAccentContent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (query.trim().isEmpty()) {
                if (recentQueries.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Searches",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Clear",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.springClickable { onClearRecentQueries() }
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentQueries, key = { it }) { recent ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        0.5.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .springClickable {
                                            query = recent
                                            onQueryChange(recent)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = recent,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                InfoCard(
                    title = "Instant Local Search",
                    body = "Filter by Text, Media, Files, or Links across synced Telegram conversations stored privately in Luma.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else if (filteredResults.isEmpty()) {
                InfoCard(
                    title = "No Matches",
                    body = "No ${activeFilter.label.lowercase()} messages matched \"${query.trim()}\".",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredResults, key = { it.messageId }) { hit ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .springClickable(pressedScale = 0.985f) {
                                    onSubmitQuery(query)
                                    onResultClick(hit.conversationId)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = hit.contactName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (hit.mediaTypeName != "NONE") {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = hit.mediaTypeName.replace("_", " ").lowercase()
                                                            .replaceFirstChar { it.uppercase() },
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = hit.timestampLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = hit.text.ifBlank { "[${hit.mediaTypeName}]" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure iOS 18 Saved bookmarks screen with collapsing header and inset grouped cards.
 */
@Composable
fun SavedMessagesScreen(
    savedMessages: List<SavedMessageEntity>,
    onOpenConversation: (String) -> Unit,
    onUnsave: (String) -> Unit,
    onUpdateMetadata: ((String, String, String, String) -> Unit)? = null,
    onTogglePin: ((String, Boolean) -> Unit)? = null,
    onBackClick: (() -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var memoryQuery by rememberSaveable { mutableStateOf("") }
    var selectedCollection by rememberSaveable { mutableStateOf("All") }
    var editingMemory by remember { mutableStateOf<SavedMessageEntity?>(null) }

    val collections = remember(savedMessages) {
        val dynamicCols = savedMessages.map { it.collectionName.ifBlank { "General" } }.distinct().sorted()
        listOf("All", "Pinned") + dynamicCols
    }
    val visibleMemories = remember(savedMessages, memoryQuery, selectedCollection) {
        val q = memoryQuery.trim().lowercase()
        savedMessages.filter { item ->
            val colOk = when (selectedCollection) {
                "All" -> true
                "Pinned" -> item.isPinned
                else -> item.collectionName.equals(selectedCollection, ignoreCase = true)
            }
            val textOk = q.isEmpty() ||
                item.messageText.lowercase().contains(q) ||
                item.contactName.lowercase().contains(q) ||
                item.tagsCsv.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.collectionName.lowercase().contains(q)
            colOk && textOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (onBackClick != null) {
            IosPushTopBar(
                title = "Message Memory",
                subtitle = if (savedMessages.isEmpty()) "Knowledge Base" else "${savedMessages.size} memories",
                backLabel = "Settings",
                onBackClick = onBackClick
            )
        } else {
            Ios18CollapsingHeader(
                title = "Memory",
                isCollapsed = isCollapsed,
                subtitle = if (savedMessages.isEmpty()) "Knowledge Base" else "${savedMessages.size} saved"
            )
        }

        if (savedMessages.isEmpty()) {
            InfoCard(
                title = "No Saved Memories Yet",
                body = "Long-press any message bubble inside a chat and tap Save Message to organize notes, tags, and collections here.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else {
            Ios18SearchField(
                query = memoryQuery,
                placeholder = "Search text, #tags, notes, or collections",
                onQueryChange = { memoryQuery = it }
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(collections, key = { it }) { col ->
                    val active = selectedCollection == col
                    Surface(
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .springClickable { selectedCollection = col }
                    ) {
                        Text(
                            text = col,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) LumaTheme.tokens.onAccentContent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            if (visibleMemories.isEmpty()) {
                InfoCard(
                    title = "No Matching Memories",
                    body = "Try another keyword or switch collection.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 104.dp + navBottomPadding
                    )
                ) {
                    item(key = "saved_group") {
                        IosSectionLabel("${visibleMemories.size} Saved Items")
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            Column {
                                visibleMemories.forEachIndexed { idx, saved ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .springClickable(pressedScale = 0.985f) {
                                                onOpenConversation(saved.conversationId)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            IosIconBadge(
                                                icon = Icons.Rounded.Star,
                                                tint = if (saved.isPinned) Color(0xFFFF9F0A) else MaterialTheme.colorScheme.primary
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = saved.contactName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                    ) {
                                                        Text(
                                                            text = saved.collectionName.ifBlank { "General" },
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = saved.messageText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (saved.note.isNotBlank()) {
                                                    Text(
                                                        text = "Note: ${saved.note}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                if (saved.tagsCsv.isNotBlank()) {
                                                    Text(
                                                        text = saved.tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                                                            .joinToString("  ") { if (it.startsWith("#")) it else "#$it" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF34C759)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                                    .springClickable(pressedScale = 0.85f) {
                                                        onUnsave(saved.messageId)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "Remove saved",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        if (onUpdateMetadata != null || onTogglePin != null) {
                                            Row(
                                                modifier = Modifier.padding(start = 42.dp),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                if (onTogglePin != null) {
                                                    Text(
                                                        text = if (saved.isPinned) "Unpin" else "Pin",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFFFF9F0A),
                                                        modifier = Modifier.springClickable {
                                                            onTogglePin(saved.messageId, saved.isPinned)
                                                        }
                                                    )
                                                }
                                                if (onUpdateMetadata != null) {
                                                    Text(
                                                        text = "Edit Note & Tags",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.springClickable { editingMemory = saved }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (idx < visibleMemories.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 56.dp),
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
    }

    editingMemory?.let { target ->
        var colInput by remember(target.messageId) { mutableStateOf(target.collectionName.ifBlank { "General" }) }
        var tagsInput by remember(target.messageId) { mutableStateOf(target.tagsCsv) }
        var noteInput by remember(target.messageId) { mutableStateOf(target.note) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingMemory = null },
            title = { Text("Organize Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = colInput,
                        onValueChange = { colInput = it },
                        label = { Text("Collection (e.g. Work, Finance, Ideas)") },
                        singleLine = true
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Personal note") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        onUpdateMetadata?.invoke(target.messageId, colInput, tagsInput, noteInput)
                        editingMemory = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { editingMemory = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Pure iOS 18 Reminders screen inspired by Apple Reminders circular checkboxes & grouped sections.
 */
@Composable
fun RemindersScreen(
    reminders: List<FollowUpReminderEntity>,
    onToggleComplete: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val activeCount = reminders.count { !it.isCompleted }
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (onBackClick != null) {
            IosPushTopBar(
                title = "Reminders",
                subtitle = if (reminders.isEmpty()) "Scheduled" else "$activeCount active",
                backLabel = "Settings",
                onBackClick = onBackClick
            )
        } else {
            Ios18CollapsingHeader(
                title = "Reminders",
                isCollapsed = isCollapsed,
                subtitle = if (reminders.isEmpty()) "Scheduled" else "$activeCount active"
            )
        }

        if (reminders.isEmpty()) {
            InfoCard(
                title = "No Follow-Up Reminders",
                body = "Open any conversation, tap ••• in the top bar, and choose Schedule Follow-Up Reminder.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 104.dp + navBottomPadding
                )
            ) {
                item(key = "reminders_header") {
                    IosSectionLabel("Follow-Ups")
                }
                itemsIndexed(reminders, key = { _, r -> r.id }) { index, reminder ->
                    val checkBg by animateColorAsState(
                        targetValue = if (reminder.isCompleted) MaterialTheme.colorScheme.primary else Color.Transparent,
                        label = "reminderCheckBg"
                    )
                    val checkScale by animateFloatAsState(
                        targetValue = if (reminder.isCompleted) 1.05f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "reminderCheckScale"
                    )
                    val topCorner = if (index == 0) 14.dp else 0.dp
                    val bottomCorner = if (index == reminders.lastIndex) 14.dp else 0.dp

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springClickable(pressedScale = 0.985f) {
                                onOpenConversation(reminder.conversationId)
                            },
                        shape = RoundedCornerShape(
                            topStart = topCorner,
                            topEnd = topCorner,
                            bottomStart = bottomCorner,
                            bottomEnd = bottomCorner
                        ),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(23.dp)
                                        .graphicsLayer {
                                            scaleX = checkScale
                                            scaleY = checkScale
                                        }
                                        .clip(CircleShape)
                                        .background(checkBg)
                                        .border(
                                            width = 1.6.dp,
                                            color = if (reminder.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .springClickable(pressedScale = 0.85f) {
                                            onToggleComplete(reminder.id, !reminder.isCompleted)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (reminder.isCompleted) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Completed",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = reminder.contactName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else null
                                        ),
                                        color = if (reminder.isCompleted) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (reminder.note.isNotBlank()) {
                                        Text(
                                            text = reminder.note,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DateRange,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = formatter.format(Date(reminder.dueAtMillis)),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .springClickable(pressedScale = 0.85f) {
                                            onDeleteReminder(reminder.id)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete reminder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (index < reminders.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 50.dp),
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

/**
 * Archived conversations screen with iOS push header and one-tap Restore.
 */
@Composable
fun ArchivedChatsScreen(
    archivedConversations: List<ConversationItem>,
    onRestore: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            IosPushTopBar(
                title = "Archived Chats",
                subtitle = "${archivedConversations.size} hidden",
                backLabel = "Settings",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        if (archivedConversations.isEmpty()) {
            InfoCard(
                title = "No Archived Chats",
                body = "Archive any conversation from its chat ••• menu to keep your main inbox focused.",
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(archivedConversations, key = { it.id }) { conv ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springClickable(pressedScale = 0.985f) { onOpenConversation(conv.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = conv.contactName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                modifier = Modifier.springClickable(pressedScale = 0.92f) {
                                    onRestore(conv.id)
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Restore",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure iOS 18 Settings screen featuring Luma Apple-ID-style profile card,
 * inset grouped cells, and iOS 18 alert confirmation.
 */
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    isKeystoreReady: Boolean,
    telegramStatusLabel: String,
    telegramAccountLabel: String,
    archivedCount: Int,
    savedCount: Int = 0,
    activeRemindersCount: Int = 0,
    downloadsCount: Int = 0,
    hasNotificationPermission: Boolean = true,
    customization: LumaCustomization = LumaCustomization(isDarkTheme = isDarkTheme),
    accountDisplayName: String? = null,
    accountAvatarPath: String? = null,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectThemeMode: (LumaThemeMode) -> Unit = { mode ->
        onToggleDarkTheme(mode == LumaThemeMode.DARK)
    },
    onOpenCustomize: () -> Unit = {},
    onOpenNotifications: (() -> Unit)? = null,
    onOpenPrivacy: (() -> Unit)? = null,
    onOpenStorage: (() -> Unit)? = null,
    onOpenSavedMessages: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onToggleNotifyPersonal: (Boolean) -> Unit = {},
    onToggleNotifyGroups: (Boolean) -> Unit = {},
    onToggleNotifyChannels: (Boolean) -> Unit = {},
    onToggleNotifyShowPreview: (Boolean) -> Unit = {},
    onToggleNotifyMentionsOnly: (Boolean) -> Unit = {},
    onToggleQuietHours: (Boolean) -> Unit = {},
    onToggleDailyDigest: (Boolean) -> Unit = {},
    onToggleBackgroundLiveSync: (Boolean) -> Unit = {},
    onToggleInAppSound: (Boolean) -> Unit = {},
    onSelectInAppTone: (LumaInAppTone) -> Unit = {},
    onToggleSeparateGroupsTab: (Boolean) -> Unit = {},
    onToggleShowDownloadsTab: (Boolean) -> Unit = {},
    onToggleShowProfileTab: (Boolean) -> Unit = {},
    onToggleDirectDownloadStorage: (Boolean) -> Unit = {},
    onToggleHideUnstartedChats: (Boolean) -> Unit = {},
    onToggleAnimateDpOnScroll: (Boolean) -> Unit = {},
    onToggleShowChatBackLabel: (Boolean) -> Unit = {},
    onToggleHighQualityProfilePreview: (Boolean) -> Unit = {},
    onOpenTelegramConnect: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onSyncTelegramNow: () -> Unit,
    onOpenArchived: () -> Unit,
    appLockEnabled: Boolean = false,
    storageSummary: TelegramStorageSummary? = null,
    onConfigureAppLock: () -> Unit = {},
    onSelectAutoLockTimeout: (Int) -> Unit = {},
    onToggleFlagSecure: (Boolean) -> Unit = {},
    onToggleGhostReadMode: (Boolean) -> Unit = {},
    onToggleDataSaverMode: (Boolean) -> Unit = {},
    onToggleStripTrackingParams: (Boolean) -> Unit = {},
    onToggleQuickReplyBar: (Boolean) -> Unit = {},
    onRefreshStorage: () -> Unit = {},
    onOptimizeStorage: () -> Unit = {},
    onEraseAllData: () -> Unit
) {
    val tokens = LumaTheme.tokens
    var confirmEraseDialog by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        onRefreshStorage()
    }
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val resolvedName = accountDisplayName?.takeIf { it.isNotBlank() } ?: telegramAccountLabel
    val avatarBmp = rememberTelegramBitmap(accountAvatarPath, maxDimPx = 192)
    val sectionGap = (18f * tokens.spacingScale).dp

    val notificationsSummary = when {
        !hasNotificationPermission -> "Off"
        customization.quietHoursEnabled -> "Quiet Hours"
        !customization.notifyPersonal && !customization.notifyGroups && !customization.notifyChannels -> "Muted"
        else -> "Active"
    }
    val privacySummary = when {
        customization.ghostReadMode && appLockEnabled -> "Ghost • Locked"
        customization.ghostReadMode -> "Ghost Mode"
        appLockEnabled -> "Locked"
        else -> "Standard"
    }
    val storageSummaryLabel = storageSummary?.let {
        formatFileSize(it.filesSizeBytes + it.databaseSizeBytes + it.logSizeBytes).ifBlank { "0 B" }
    } ?: if (customization.dataSaverMode) "Data Saver" else "Manage"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Ios18CollapsingHeader(
            title = "Settings",
            isCollapsed = isCollapsed
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 104.dp + navBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            if (!hasNotificationPermission) {
                item {
                    IosGroupedCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.Notifications,
                            iconColor = tokens.statusDestructive,
                            title = "Enable System Notifications",
                            subtitle = "Allow Android alerts for incoming chats",
                            trailingBadge = "Enable",
                            onClick = onRequestNotificationPermission
                        )
                    }
                }
            }

            // Card 1: Apple-ID style Account & Telegram Hero Card
            item {
                IosGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springClickable(pressedScale = 0.985f, onClick = onOpenProfile)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(tokens.avatarShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(tokens.outgoingBubbleStart, tokens.outgoingBubbleEnd)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBmp != null) {
                                Image(
                                    bitmap = avatarBmp,
                                    contentDescription = resolvedName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = buildAvatarInitials(resolvedName),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.onAccentContent
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = resolvedName,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$telegramAccountLabel • $telegramStatusLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Profile",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SettingsDivider(startPaddingDp = 82)
                    SettingsNavRow(
                        icon = Icons.Rounded.AccountCircle,
                        iconColor = MaterialTheme.colorScheme.primary,
                        title = "Telegram Session & Keys",
                        trailingText = telegramStatusLabel,
                        onClick = onOpenTelegramConnect,
                        customBadge = {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                LumaBrandMark(size = 18.dp)
                            }
                        }
                    )
                    SettingsDivider(startPaddingDp = 56)
                    SettingsActionRow(
                        icon = Icons.Rounded.Refresh,
                        iconColor = tokens.statusInfo,
                        title = "Sync Chats Now",
                        subtitle = "Refresh folders, drafts, and recent threads",
                        trailingBadge = "Sync",
                        onClick = onSyncTelegramNow
                    )
                }
            }

            // Card 2: Workspace & Knowledge
            item {
                Column {
                    IosSectionLabel("Workspace & Knowledge")
                    IosGroupedCard {
                        SettingsNavRow(
                            icon = Icons.Rounded.Star,
                            iconColor = Color(0xFFFF9F0A),
                            title = "Saved Memories",
                            trailingText = savedCount.toString(),
                            onClick = onOpenSavedMessages
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsNavRow(
                            icon = Icons.Rounded.DateRange,
                            iconColor = Color(0xFFFF6B35),
                            title = "Follow-Up Reminders",
                            trailingText = activeRemindersCount.toString(),
                            onClick = onOpenReminders
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsNavRow(
                            icon = Icons.Rounded.Email,
                            iconColor = Color(0xFF5E5CE6),
                            title = "Archived Chats",
                            trailingText = archivedCount.toString(),
                            onClick = onOpenArchived
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsNavRow(
                            icon = Icons.Rounded.Info,
                            iconColor = tokens.statusInfo,
                            title = "Downloads",
                            trailingText = downloadsCount.toString(),
                            onClick = onOpenDownloads,
                            customBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(tokens.statusInfo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IosDownloadIcon(tint = Color.White, size = 16.dp)
                                }
                            }
                        )
                    }
                }
            }

            // Card 3: Appearance & Customize Studio
            item {
                Column {
                    IosSectionLabel("Appearance")
                    IosGroupedCard {
                        SettingsNavRow(
                            icon = Icons.Rounded.Star,
                            iconColor = Color(0xFFFF375F),
                            title = "Customize Studio",
                            trailingText = "${customization.themePreset.label} • ${customization.accent.label}",
                            onClick = onOpenCustomize,
                            customBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(0xFFFF375F),
                                                    MaterialTheme.colorScheme.primary,
                                                    Color(0xFF30D158)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f))
                                    )
                                }
                            }
                        )
                        SettingsDivider()
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Theme Appearance",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Ios18SegmentedControl(
                                items = LumaThemeMode.entries,
                                selectedItem = customization.themeMode,
                                labelOf = { it.label },
                                onItemSelected = onSelectThemeMode
                            )
                        }
                    }
                }
            }

            // Card 4: Preferences & Controls
            item {
                Column {
                    IosSectionLabel("Preferences")
                    IosGroupedCard {
                        SettingsNavRow(
                            icon = Icons.Rounded.Notifications,
                            iconColor = Color(0xFFFF3B30),
                            title = "Notifications & Sounds",
                            trailingText = notificationsSummary,
                            onClick = { onOpenNotifications?.invoke() }
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsNavRow(
                            icon = Icons.Rounded.Lock,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = "Privacy & Stealth",
                            trailingText = privacySummary,
                            onClick = { onOpenPrivacy?.invoke() }
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsNavRow(
                            icon = Icons.Rounded.Delete,
                            iconColor = Color(0xFF30D158),
                            title = "Storage & Data",
                            trailingText = storageSummaryLabel,
                            onClick = { onOpenStorage?.invoke() },
                            customBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF30D158)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .width(15.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color.White)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(11.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color.White.copy(alpha = 0.85f))
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (confirmEraseDialog) {
        Ios18AlertDialog(
            title = "Erase Local Cache?",
            message = "This removes cached Telegram chats, messages, bookmarks, and reminders stored locally in Luma.",
            confirmLabel = "Erase",
            isDestructive = true,
            onDismiss = { confirmEraseDialog = false },
            onConfirm = {
                confirmEraseDialog = false
                onEraseAllData()
            }
        )
    }
}

@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit,
    customBadge: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (customBadge != null) {
            customBadge()
        } else {
            IosIconBadge(icon = icon, tint = iconColor)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun SettingsActionRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String? = null,
    trailingBadge: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosIconBadge(icon = icon, tint = iconColor)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = LumaTheme.tokens.statusSuccess,
                checkedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
