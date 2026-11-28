package com.omnichat.app.ui.inbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omnichat.app.ui.theme.OmniChatTheme

/**
 * Reusable conversation row composed of smaller, single-purpose components:
 * [ContactAvatar], [ContactNameText], [PlatformTag], [ConversationTimestamp],
 * [MessagePreviewText], [PinChip], and [UnreadBadge].
 */
@Composable
fun ConversationCard(
    conversation: ConversationItem,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUnread = conversation.unreadCount > 0
    val borderColor = when {
        conversation.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        hasUnread -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                initials = conversation.avatarInitials,
                platform = conversation.platform
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactNameText(
                            name = conversation.contactName,
                            hasUnread = hasUnread,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        PlatformTag(platform = conversation.platform)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PinToggleButton(
                            isPinned = conversation.isPinned,
                            onClick = onTogglePin
                        )
                        ConversationTimestamp(
                            timestamp = conversation.timestamp,
                            hasUnread = hasUnread
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MessagePreviewText(
                        message = conversation.lastMessage,
                        hasUnread = hasUnread,
                        modifier = Modifier.weight(1f)
                    )

                    UnreadBadge(
                        count = conversation.unreadCount,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }
        }
    }
}

/**
 * Circular initials avatar styled with platform-matching muted container colors.
 */
@Composable
fun ContactAvatar(
    initials: String,
    platform: MessagingPlatform,
    modifier: Modifier = Modifier
) {
    val style = platformVisualStyle(platform)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(style.badgeBackground)
            .border(1.dp, style.accentColor.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium,
            color = style.badgeForeground
        )
    }
}

/**
 * Single-line contact/group title that truncates cleanly without crowding timestamps.
 */
@Composable
fun ContactNameText(
    name: String,
    hasUnread: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = name,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Timestamp label highlighted when a conversation has unread messages.
 */
@Composable
fun ConversationTimestamp(
    timestamp: String,
    hasUnread: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = timestamp,
        style = MaterialTheme.typography.labelMedium,
        color = if (hasUnread) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
    )
}

/**
 * Single-line message preview snippet with clear read/unread contrast.
 */
@Composable
fun MessagePreviewText(
    message: String,
    hasUnread: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = if (hasUnread) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Compact pill showing unread count when > 0 and capped at "99+".
 * Renders nothing when count <= 0.
 */
@Composable
fun UnreadBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    val badgeText = formatUnreadCount(count) ?: return

    Surface(
        modifier = modifier.semantics {
            contentDescription = "$count unread messages"
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary
    ) {
        Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Subtle pin/unpin toggle pill inside the conversation header row.
 */
@Composable
fun PinToggleButton(
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isPinned) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (isPinned) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = if (isPinned) "Pinned" else "Pin",
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConversationCardStatesPreview() {
    OmniChatTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ConversationCard(
                conversation = SampleInboxData.conversations.first(),
                onClick = {},
                onTogglePin = {}
            )
            ConversationCard(
                conversation = SampleInboxData.conversations[1],
                onClick = {},
                onTogglePin = {}
            )
            ConversationCard(
                conversation = SampleInboxData.conversations[3].copy(
                    contactName = "Very Long Contact Name For Ellipsis Verification"
                ),
                onClick = {},
                onTogglePin = {}
            )
        }
    }
}
