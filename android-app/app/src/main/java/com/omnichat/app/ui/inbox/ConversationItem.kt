package com.omnichat.app.ui.inbox

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.omnichat.app.data.preferences.InboxSwipeAction
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.theme.LocalLumaCustomization
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.OmniChatTheme

private val AVATAR_MONOG_BRUSHES = listOf(
    Brush.linearGradient(listOf(Color(0xFF5AC8FA), Color(0xFF0A84FF))),
    Brush.linearGradient(listOf(Color(0xFF7D7AFF), Color(0xFF5E5CE6))),
    Brush.linearGradient(listOf(Color(0xFF63E6BE), Color(0xFF30D158))),
    Brush.linearGradient(listOf(Color(0xFFFFB340), Color(0xFFFF9500))),
    Brush.linearGradient(listOf(Color(0xFFA0A8B8), Color(0xFF6E7787)))
)

/**
 * Full-bleed iOS 18 Messages / Telegram conversation row optimized for zero-allocation LazyColumn scroll:
 * - Blue unread indicator dot on left edge
 * - Crisp circular contact photo or pre-cached Apple-style gradient monogram
 * - Contact title, subtle category badge, right timestamp & chevron
 * - 2-line preview, subtle pinned indicator, unread badge
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationCard(
    conversation: ConversationItem,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    liveTypingLabel: String? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isMuted: Boolean = false,
    isVip: Boolean = false,
    leftSwipeAction: InboxSwipeAction = InboxSwipeAction.ARCHIVE,
    rightSwipeAction: InboxSwipeAction = InboxSwipeAction.TOGGLE_READ,
    onSwipeLeftArchive: (() -> Unit)? = null,
    onSwipeRightToggleRead: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hasUnread = conversation.unreadCount > 0
    val customization = LocalLumaCustomization.current
    val tokens = LumaTheme.tokens
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isCompact = customization.compactRows || customization.uiDensity == LumaUiDensity.COMPACT
    val basePad = if (isCompact) 7f else 11f
    val verticalPad = (basePad * tokens.spacingScale).dp
    val avatarSize = if (isCompact) 44.dp else 54.dp

    val maxSwipePx = remember(density) { with(density) { 104.dp.toPx() } }
    val triggerPx = remember(density) { with(density) { 68.dp.toPx() } }
    var rawSwipePx by remember(conversation.id, isSelectionMode) { mutableFloatStateOf(0f) }
    var thresholdHapticFired by remember(conversation.id, isSelectionMode) { mutableStateOf(false) }
    val animatedSwipePx by animateFloatAsState(
        targetValue = if (isSelectionMode) 0f else rawSwipePx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "inboxSwipeOffset"
    )
    val isDark = tokens.isDark
    val surfaceBg = if (isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface
    val rowBg = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
        abs(animatedSwipePx) > 1f -> surfaceBg
        conversation.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.045f else 0.03f)
        else -> Color.Transparent
    }

    val swipeModifier = if (!isSelectionMode && (onSwipeLeftArchive != null || onSwipeRightToggleRead != null)) {
        Modifier.pointerInput(conversation.id, onSwipeLeftArchive, onSwipeRightToggleRead) {
            detectHorizontalDragGestures(
                onHorizontalDrag = { _, dragAmount ->
                    val next = (rawSwipePx + dragAmount).coerceIn(
                        if (onSwipeLeftArchive != null) -maxSwipePx else 0f,
                        if (onSwipeRightToggleRead != null) maxSwipePx else 0f
                    )
                    rawSwipePx = next
                    if (abs(next) >= triggerPx && !thresholdHapticFired) {
                        thresholdHapticFired = true
                        if (customization.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    } else if (abs(next) < triggerPx) {
                        thresholdHapticFired = false
                    }
                },
                onDragEnd = {
                    val delta = rawSwipePx
                    rawSwipePx = 0f
                    thresholdHapticFired = false
                    when {
                        delta >= triggerPx && onSwipeRightToggleRead != null -> onSwipeRightToggleRead()
                        delta <= -triggerPx && onSwipeLeftArchive != null -> onSwipeLeftArchive()
                    }
                },
                onDragCancel = {
                    rawSwipePx = 0f
                    thresholdHapticFired = false
                }
            )
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxWidth().then(swipeModifier)) {
        if (abs(animatedSwipePx) > 4f) {
            val swipingRight = animatedSwipePx > 0f
            val chosenAction = if (swipingRight) rightSwipeAction else leftSwipeAction
            val swipeProgress = (abs(animatedSwipePx) / triggerPx).coerceIn(0f, 1f)
            val bgColor = when (chosenAction) {
                InboxSwipeAction.TOGGLE_READ -> MaterialTheme.colorScheme.primary
                InboxSwipeAction.ARCHIVE -> tokens.statusWarning
                InboxSwipeAction.PIN -> tokens.stealthAccent
                InboxSwipeAction.MUTE -> MaterialTheme.colorScheme.surfaceVariant
            }
            val fgTint = when (chosenAction) {
                InboxSwipeAction.TOGGLE_READ -> tokens.onAccentContent
                InboxSwipeAction.MUTE -> MaterialTheme.colorScheme.onSurface
                else -> Color.White
            }
            val actionIcon = when (chosenAction) {
                InboxSwipeAction.TOGGLE_READ -> if (hasUnread) Icons.Rounded.Check else Icons.Rounded.Notifications
                InboxSwipeAction.ARCHIVE -> if (conversation.isArchived) Icons.Rounded.Refresh else Icons.Rounded.Email
                InboxSwipeAction.PIN -> Icons.Rounded.Star
                InboxSwipeAction.MUTE -> Icons.Rounded.Notifications
            }
            val actionLabel = when (chosenAction) {
                InboxSwipeAction.TOGGLE_READ -> if (hasUnread) "Read" else "Unread"
                InboxSwipeAction.ARCHIVE -> if (conversation.isArchived) "Unarchive" else "Archive"
                InboxSwipeAction.PIN -> if (conversation.isPinned) "Unpin" else "Pin"
                InboxSwipeAction.MUTE -> if (isMuted) "Unmute" else "Mute"
            }
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor.copy(alpha = 0.65f + (0.3f * swipeProgress)))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (swipingRight) Arrangement.Start else Arrangement.End
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = actionLabel,
                        tint = fgTint,
                        modifier = Modifier.size((17f + (4f * swipeProgress)).dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fgTint
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedSwipePx.roundToInt(), 0) }
                .background(rowBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (customization.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        if (onLongPress != null) {
                            onLongPress()
                        } else {
                            onTogglePin()
                        }
                    }
                )
                .padding(start = 6.dp, end = 16.dp, top = verticalPad, bottom = verticalPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Selection indicator or authentic iOS Messages unread dot column
            Box(
                modifier = Modifier.width(if (isSelectionMode) 28.dp else 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = tokens.onAccentContent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                } else if (hasUnread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }

        ContactAvatar(
            initials = conversation.avatarInitials,
            platform = conversation.platform,
            avatarLocalPath = conversation.avatarLocalPath,
            modifier = Modifier
                .size(avatarSize)
                .then(
                    if (onAvatarClick != null) {
                        Modifier
                            .clip(tokens.avatarShape)
                            .clickable(onClick = onAvatarClick)
                    } else {
                        Modifier
                    }
                )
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
                    if (isVip) {
                        val vipInk = if (isDark) tokens.statusWarning else Color(0xFF9A5700)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tokens.statusWarning.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "VIP",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = vipInk,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (conversation.category != ConversationCategory.PERSONAL) {
                        val badge = if (conversation.category == ConversationCategory.GROUPS) "Group" else "Channel"
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isMuted) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "Muted",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                    if (conversation.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(13.dp)
                                .clickable(onClick = onTogglePin)
                        )
                    }
                    ConversationTimestamp(
                        timestamp = conversation.timestamp,
                        hasUnread = hasUnread
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!liveTypingLabel.isNullOrBlank()) {
                    Text(
                        text = liveTypingLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = tokens.statusSuccess,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else if (!conversation.draftText.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Draft: ",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = tokens.statusDestructive,
                            maxLines = 1
                        )
                        Text(
                            text = conversation.draftText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    MessagePreviewText(
                        message = conversation.lastMessage,
                        hasUnread = hasUnread,
                        maxLines = if (isCompact) 1 else 2,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (conversation.unreadMentionCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "@",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (hasUnread) {
                        UnreadBadge(count = conversation.unreadCount)
                    }
                }
            }
        }
    }
    }
}

/**
 * Circular contact avatar with Telegram photo or smooth Apple Contacts-style gradient monogram.
 */
@Composable
fun ContactAvatar(
    initials: String,
    platform: MessagingPlatform,
    avatarLocalPath: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LumaTheme.tokens
    val avatarBitmap = rememberTelegramBitmap(avatarLocalPath, maxDimPx = 160)
    val monogramBrush = remember(initials) {
        val hash = initials.hashCode() and 0x7FFFFFFF
        AVATAR_MONOG_BRUSHES[hash % AVATAR_MONOG_BRUSHES.size]
    }

    Box(
        modifier = modifier
            .size(50.dp)
            .clip(tokens.avatarShape)
            .background(monogramBrush),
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
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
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
        fontSize = 16.sp,
        fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
        letterSpacing = (-0.25).sp,
        color = MaterialTheme.colorScheme.onBackground,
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
        fontSize = 13.sp,
        fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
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
    maxLines: Int = 2,
    modifier: Modifier = Modifier
) {
    Text(
        text = message,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = if (hasUnread) {
            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = maxLines,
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
    val tokens = LumaTheme.tokens

    Surface(
        modifier = modifier.semantics {
            contentDescription = "$count unread messages"
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary
    ) {
        Text(
            text = badgeText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = tokens.onAccentContent,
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
            lastMessage = "Sent the updated Luma iOS 18 prototype.",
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
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ConversationCard(conversation = c1, onClick = {}, onTogglePin = {})
            ConversationCard(conversation = c2, onClick = {}, onTogglePin = {})
        }
    }
}
