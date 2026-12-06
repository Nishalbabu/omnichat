package com.omnichat.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.omnichat.app.integration.telegram.TelegramStorageSummary
import com.omnichat.app.ui.chat.formatFileSize
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18CollapsingHeader
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.IosDownloadIcon
import com.omnichat.app.ui.theme.LumaBrandMark
import com.omnichat.app.ui.theme.springClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun IosPushTopBar(
    title: String,
    subtitle: String? = null,
    backLabel: String = "Back",
    onBackClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val headerBg = if (isDark) Color(0xEB121214) else Color(0xF5F9F9FB)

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
private fun IosSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        modifier = modifier.padding(start = 16.dp, bottom = 6.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun IosIconBadge(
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
    onQueryChange: (String) -> Unit,
    onResultClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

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

            if (query.trim().isEmpty()) {
                InfoCard(
                    title = "Instant Local Search",
                    body = "Type any keyword to search synced Telegram messages stored privately in Luma.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else if (results.isEmpty()) {
                InfoCard(
                    title = "No Matches",
                    body = "No locally stored messages matched \"${query.trim()}\".",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { it.messageId }) { hit ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .springClickable(pressedScale = 0.985f) { onResultClick(hit.conversationId) },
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
                                        Text(
                                            text = hit.contactName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = hit.timestampLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = hit.text,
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
    onBackClick: (() -> Unit)? = null
) {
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
                title = "Saved Messages",
                subtitle = if (savedMessages.isEmpty()) "Bookmarks" else "${savedMessages.size} bookmarked",
                backLabel = "Settings",
                onBackClick = onBackClick
            )
        } else {
            Ios18CollapsingHeader(
                title = "Saved",
                isCollapsed = isCollapsed,
                subtitle = if (savedMessages.isEmpty()) "Bookmarks" else "${savedMessages.size} bookmarked"
            )
        }

        if (savedMessages.isEmpty()) {
            InfoCard(
                title = "No Saved Messages Yet",
                body = "Long-press any message bubble inside a chat and tap Save Message to keep it here.",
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
                item(key = "saved_group") {
                    IosSectionLabel("Bookmarked Messages")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            savedMessages.forEachIndexed { idx, saved ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springClickable(pressedScale = 0.985f) {
                                            onOpenConversation(saved.conversationId)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(
                                        icon = Icons.Rounded.Star,
                                        tint = Color(0xFFFF9F0A)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = saved.contactName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = saved.messageText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "Remove saved",
                                            tint = Color(0xFFFF9F0A),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (idx < savedMessages.lastIndex) {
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
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenCustomize: () -> Unit = {},
    onOpenSavedMessages: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onToggleNotifyPersonal: (Boolean) -> Unit = {},
    onToggleNotifyGroups: (Boolean) -> Unit = {},
    onToggleNotifyChannels: (Boolean) -> Unit = {},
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Apple ID-style Luma profile card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable(pressedScale = 0.985f, onClick = onOpenTelegramConnect),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LumaBrandMark(size = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = telegramAccountLabel,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Telegram • $telegramStatusLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Telegram Sync & Chats")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            SettingsNavRow(
                                icon = Icons.Rounded.Person,
                                iconColor = Color(0xFF5856D6),
                                title = "Edit Profile",
                                trailingText = "DP, Name, Bio, DOB",
                                onClick = onOpenProfile
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.AccountCircle,
                                iconColor = Color(0xFF0A84FF),
                                title = "Telegram Session",
                                trailingText = telegramStatusLabel,
                                onClick = onOpenTelegramConnect
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.Refresh,
                                iconColor = Color(0xFF32ADE6),
                                title = "Sync Chats Now",
                                onClick = onSyncTelegramNow
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.Info,
                                iconColor = Color(0xFF5E5CE6),
                                title = "Archived Conversations",
                                trailingText = archivedCount.toString(),
                                onClick = onOpenArchived
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.Star,
                                iconColor = Color(0xFFFF9F0A),
                                title = "Saved Messages",
                                trailingText = savedCount.toString(),
                                onClick = onOpenSavedMessages
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.DateRange,
                                iconColor = Color(0xFFFF375F),
                                title = "Follow-Up Reminders",
                                trailingText = activeRemindersCount.toString(),
                                onClick = onOpenReminders
                            )
                            if (!customization.showDownloadsTab) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 56.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                                SettingsNavRow(
                                    icon = Icons.Rounded.Info,
                                    iconColor = Color(0xFF0A84FF),
                                    title = "Downloads/Telegram",
                                    trailingText = downloadsCount.toString(),
                                    onClick = onOpenDownloads
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Notifications & In-App Sounds")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            if (!hasNotificationPermission) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springClickable(pressedScale = 0.985f, onClick = onRequestNotificationPermission)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(
                                        icon = Icons.Rounded.Notifications,
                                        tint = Color(0xFFFF3B30)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Enable System Notifications",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Grant Android notification permission for background alerts",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 56.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                            }
                            SettingsSwitchRow(
                                title = "Personal Chats",
                                subtitle = "Direct 1-on-1 message alerts",
                                checked = customization.notifyPersonal,
                                onCheckedChange = onToggleNotifyPersonal
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Group Chats",
                                subtitle = "Messages in groups",
                                checked = customization.notifyGroups,
                                onCheckedChange = onToggleNotifyGroups
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Channels",
                                subtitle = "Broadcast channel updates",
                                checked = customization.notifyChannels,
                                onCheckedChange = onToggleNotifyChannels
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "In-App Notification Sound",
                                subtitle = "WhatsApp-style tone while inside Luma",
                                checked = customization.inAppNotificationSound,
                                onCheckedChange = onToggleInAppSound
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "In-App Tone (tap to preview)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                            )
                            Ios18SegmentedControl(
                                items = LumaInAppTone.entries,
                                selectedItem = customization.inAppTone,
                                labelOf = { it.label.replace("WhatsApp ", "") },
                                onItemSelected = onSelectInAppTone
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Tabs, Downloads & Chat Behavior")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            SettingsSwitchRow(
                                title = "Separate Groups & Channels Tab",
                                subtitle = "Split Groups & Channels out of unified Chats",
                                checked = customization.separateGroupsChannelsTab,
                                onCheckedChange = onToggleSeparateGroupsTab
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Show Profile Tab",
                                subtitle = "Dedicated pill tab for DP, Name, Bio & DOB",
                                checked = customization.showProfileTab,
                                onCheckedChange = onToggleShowProfileTab
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Show Downloads Tab",
                                subtitle = "Pill tab for active progress, available & saved files",
                                checked = customization.showDownloadsTab,
                                onCheckedChange = onToggleShowDownloadsTab
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Save Straight to Device Storage",
                                subtitle = "Export to Downloads/Telegram & purge duplicate cache",
                                checked = customization.saveDownloadsDirectToStorage,
                                onCheckedChange = onToggleDirectDownloadStorage
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Hide Unstarted Chats",
                                subtitle = "Hide contacts without messages on main Chats",
                                checked = customization.hideUnstartedChats,
                                onCheckedChange = onToggleHideUnstartedChats
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Animate DP Left on Chat Scroll",
                                subtitle = "Move avatar left & align name straight on scroll",
                                checked = customization.animateDpOnChatScroll,
                                onCheckedChange = onToggleAnimateDpOnScroll
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Show \"Chats\" Near Back Arrow",
                                subtitle = "Arrow-only navigation when disabled",
                                checked = customization.showChatBackLabel,
                                onCheckedChange = onToggleShowChatBackLabel
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "High-Quality Profile Preview",
                                subtitle = "Tap any DP to enlarge HD photo + Call/Info",
                                checked = customization.highQualityProfilePreview,
                                onCheckedChange = onToggleHighQualityProfilePreview
                            )
                        }
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Appearance & Customization")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            SettingsNavRow(
                                icon = Icons.Rounded.Star,
                                iconColor = Color(0xFFFF375F),
                                title = "Personalize Style & Wallpaper",
                                trailingText = customization.accent.label,
                                onClick = onOpenCustomize
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IosIconBadge(
                                    icon = Icons.Rounded.Star,
                                    tint = Color(0xFF1C1C1E)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Dark Mode",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "True OLED dark & iOS light surfaces",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isDarkTheme,
                                    onCheckedChange = onToggleDarkTheme,
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = Color(0xFF30D158),
                                        checkedThumbColor = Color.White,
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Privacy & Storage")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IosIconBadge(
                                    icon = Icons.Rounded.Lock,
                                    tint = Color(0xFF30D158)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Keystore AES-256-GCM",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isKeystoreReady) {
                                            "Active • Cloud auto-backup disabled"
                                        } else {
                                            "Keystore unavailable on host JVM"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.Lock,
                                iconColor = Color(0xFF0A84FF),
                                title = "Passcode & Biometric Lock",
                                trailingText = if (appLockEnabled) "Enabled" else "Off",
                                onClick = onConfigureAppLock
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            val lockTimeoutLabel = when (customization.autoLockTimeoutSecs) {
                                1 -> "Immediate"
                                60 -> "1 min"
                                300 -> "5 min"
                                else -> "Off"
                            }
                            SettingsNavRow(
                                icon = Icons.Rounded.DateRange,
                                iconColor = Color(0xFF5856D6),
                                title = "Auto-Lock Timeout",
                                trailingText = lockTimeoutLabel,
                                onClick = {
                                    val next = when (customization.autoLockTimeoutSecs) {
                                        0 -> 1
                                        1 -> 60
                                        60 -> 300
                                        else -> 0
                                    }
                                    onSelectAutoLockTimeout(next)
                                }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Screen & Recents Privacy",
                                subtitle = "Enable FLAG_SECURE to block screenshots",
                                checked = customization.flagSecureEnabled,
                                onCheckedChange = onToggleFlagSecure
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Ghost Mode (Stealth Read)",
                                subtitle = "Hide read receipts & typing indicators until you mark read",
                                checked = customization.ghostReadMode,
                                onCheckedChange = onToggleGhostReadMode
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Data & Battery Saver",
                                subtitle = "Pause background GIF & media auto-prefetching",
                                checked = customization.dataSaverMode,
                                onCheckedChange = onToggleDataSaverMode
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Strip Tracking Link Params",
                                subtitle = "Remove utm_*, fbclid, igshid & si tags from shared links",
                                checked = customization.stripTrackingParams,
                                onCheckedChange = onToggleStripTrackingParams
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            SettingsSwitchRow(
                                title = "Smart Quick-Reply Chips",
                                subtitle = "Show 1-tap reply suggestions when draft is empty",
                                checked = customization.quickReplyBarEnabled,
                                onCheckedChange = onToggleQuickReplyBar
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            val storageSubtitle = storageSummary?.let {
                                val totalBytes = it.filesSizeBytes + it.databaseSizeBytes + it.logSizeBytes
                                val sizeStr = formatFileSize(totalBytes).ifBlank { "0 B" }
                                "$sizeStr across ${it.fileCount} cached files"
                            } ?: "Inspect & trim cached TDLib media"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springClickable(pressedScale = 0.985f, onClick = onOptimizeStorage)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IosIconBadge(
                                    icon = Icons.Rounded.Delete,
                                    tint = Color(0xFF32ADE6)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "TDLib Cache Inspector",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = storageSubtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "Optimize",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springClickable(pressedScale = 0.985f) { confirmEraseDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IosIconBadge(
                                    icon = Icons.Rounded.Warning,
                                    tint = Color(0xFFFF453A)
                                )
                                Text(
                                    text = "Erase All Local Cache",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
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
private fun SettingsNavRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosIconBadge(icon = icon, tint = iconColor)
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
private fun SettingsSwitchRow(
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
                checkedTrackColor = Color(0xFF30D158),
                checkedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
