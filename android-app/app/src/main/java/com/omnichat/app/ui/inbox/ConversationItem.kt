package com.omnichat.app.ui.inbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.theme.OmniChatTheme
import com.omnichat.app.ui.theme.springClickable

/**
 * Clean iOS-inspired Telegram conversation row featuring circular avatar, spring press motion,
 * tabular timestamp, animated unread pill, and pin toggle.
 */
@Composable
fun ConversationCard(
    conversation: ConversationItem,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUnread = conversation.unreadCount > 0
    val borderColor by animateColorAsState(
        targetValue = when {
            conversation.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            hasUnread -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "cardBorderColor"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.975f, onClick = onClick)
            .clip(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                initials = conversation.avatarInitials,
                platform = conversation.platform,
                avatarLocalPath = conversation.avatarLocalPath,
                modifier = Modifier.size(52.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContactNameText(
                            name = conversation.contactName,
                            hasUnread = hasUnread,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (conversation.category != ConversationCategory.PERSONAL) {
                            val badge = if (conversation.category == ConversationCategory.GROUPS) "Group" else "Channel"
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ConversationTimestamp(
                            timestamp = conversation.timestamp,
                            hasUnread = hasUnread
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MessagePreviewText(
                        message = conversation.lastMessage,
                        hasUnread = hasUnread,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PinToggleButton(
                            isPinned = conversation.isPinned,
                            onClick = onTogglePin
                        )
                        AnimatedVisibility(
                            visible = hasUnread,
                            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            UnreadBadge(count = conversation.unreadCount)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smooth circular avatar showing cached Telegram contact/group photo or crisp initials.
 */
@Composable
fun ContactAvatar(
    initials: String,
    platform: MessagingPlatform,
    avatarLocalPath: String? = null,
    modifier: Modifier = Modifier
) {
    val style = platformVisualStyle(platform)
    val avatarBitmap = rememberTelegramBitmap(avatarLocalPath, maxDimPx = 160)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(style.badgeBackground)
            .border(0.8.dp, style.accentColor.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (avatarBitmap != null) {
            Image(
                bitmap = avatarBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = style.badgeForeground
            )
        }
    }
}

@Composable
fun ContactNameText(
    name: String,
    hasUnread: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = name,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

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
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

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
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PinToggleButton(
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isPinned) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        label = "pinBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isPinned) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "pinFg"
    )

    Surface(
        modifier = modifier
            .springClickable(pressedScale = 0.92f, onClick = onClick)
            .clip(MaterialTheme.shapes.extraSmall),
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor
    ) {
        Text(
            text = if (isPinned) "Pinned" else "Pin",
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConversationCardStatesPreview() {
    OmniChatTheme {
        val c1 = ConversationItem(
            id = "tg_1",
            contactName = "Aarav Mehta",
            avatarInitials = "AM",
            lastMessage = "Sent the updated sketch.",
            timestamp = "14:22",
            sortTimestampMillis = 3L,
            unreadCount = 2,
            category = ConversationCategory.PERSONAL,
            isPinned = true
        )
        val c2 = ConversationItem(
            id = "tg_2",
            contactName = "Android Study Group",
            avatarInitials = "AS",
            lastMessage = "Maya: Ready for tonight's session?",
            timestamp = "13:45",
            sortTimestampMillis = 2L,
            unreadCount = 128,
            category = ConversationCategory.GROUPS
        )
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ConversationCard(conversation = c1, onClick = {}, onTogglePin = {})
            ConversationCard(conversation = c2, onClick = {}, onTogglePin = {})
        }
    }
}
