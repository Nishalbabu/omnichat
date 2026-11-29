package com.omnichat.app.ui.inbox

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.theme.Ios18CollapsingHeader

/**
 * Clean iOS 18 Chats header without redundant top Search/Refresh/Settings buttons
 * or top unread count clutter. Pull down on the list to sync.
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
    val pulseAlpha = if (!isConnected || isSyncing) {
        val pulseTransition = rememberInfiniteTransition(label = "statusPulseTransition")
        val alpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "statusPulse"
        )
        alpha
    } else {
        1f
    }

    val dotColor = if (isConnected && !isSyncing) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val statusText = if (isSyncing && isConnected) "Syncing..." else connectionLabel

    Ios18CollapsingHeader(
        title = "Chats",
        isCollapsed = isCollapsed,
        subtitle = statusText,
        statusDotColor = dotColor,
        statusPulseAlpha = pulseAlpha,
        trailingContent = null,
        modifier = modifier
    )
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
