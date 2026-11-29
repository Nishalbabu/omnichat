package com.omnichat.app.ui.inbox

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Single-row iOS 18 Chats header placing "Chats" and the live "Connected" indicator
 * cleanly on the exact same horizontal line.
 */
@Composable
fun InboxTopBar(
    unreadTotal: Int = 0,
    connectionLabel: String,
    isSyncing: Boolean,
    isCollapsed: Boolean = false,
    onUnifiedSearchClick: () -> Unit = {},
    onSyncClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isConnected = connectionLabel.equals("Connected", ignoreCase = true)
    val dotColor by animateColorAsState(
        targetValue = if (isConnected && !isSyncing) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "inboxStatusDot"
    )
    val statusText = if (isSyncing && isConnected) "Syncing..." else connectionLabel
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val headerBg by animateColorAsState(
        targetValue = if (isCollapsed) {
            if (isDark) Color(0xEB121214) else Color(0xF2F9F9FB)
        } else {
            MaterialTheme.colorScheme.background
        },
        label = "inboxHeaderBg"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Chats",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isCollapsed) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun EmptyInboxState(
    isInboxCompletelyEmpty: Boolean,
    selectedFilter: InboxFilter,
    searchQuery: String,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
    onClearSearch: () -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmedQuery = searchQuery.trim()
    val title: String
    val subtitle: String

    when {
        isInboxCompletelyEmpty -> {
            title = "No Chats Synced Yet"
            subtitle = "Pull down to refresh or tap below to fetch your Telegram chats."
        }
        trimmedQuery.isNotEmpty() -> {
            title = "No Matches for \"$trimmedQuery\""
            subtitle = "Try another keyword, clear the filter, or search inside all messages."
        }
        selectedFilter == InboxFilter.UNREAD -> {
            title = "All Caught Up"
            subtitle = "You have no unread conversations in this folder."
        }
        else -> {
            title = "No ${selectedFilter.label} Chats"
            subtitle = "Pull down to refresh or switch back to All."
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (isInboxCompletelyEmpty) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onSyncClick,
                    enabled = !isSyncing,
                    shape = CircleShape
                ) {
                    Text(
                        text = if (isSyncing) "Syncing..." else "Sync Chats Now",
                        color = Color.White
                    )
                }
            } else if (trimmedQuery.isNotEmpty() || selectedFilter != InboxFilter.ALL) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (trimmedQuery.isNotEmpty()) {
                        TextButton(onClick = onClearSearch) {
                            Text("Clear search")
                        }
                    }
                    if (selectedFilter != InboxFilter.ALL) {
                        TextButton(onClick = onResetFilters) {
                            Text("Show all")
                        }
                    }
                }
            }
        }
    }
}
