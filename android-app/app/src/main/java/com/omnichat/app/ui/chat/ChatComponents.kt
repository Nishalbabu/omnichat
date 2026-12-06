package com.omnichat.app.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.data.preferences.LumaBubbleStyle
import com.omnichat.app.integration.ThreadCapabilities
import com.omnichat.app.integration.telegram.MessageViewerItem
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.VoicePlaybackState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.inbox.ContactAvatar
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.buildAvatarInitials
import com.omnichat.app.ui.screens.formatTransferSpeed
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18SheetAction
import com.omnichat.app.ui.theme.IosDownloadIcon
import com.omnichat.app.ui.theme.IosReplyIcon
import com.omnichat.app.ui.theme.LocalLumaCustomization
import com.omnichat.app.ui.theme.OmniChatColors
import com.omnichat.app.ui.theme.springClickable

/**
 * Authentic iOS 18 Chat navigation bar:
 * - Left System Blue "< Chats" back button
 * - Centered compact circular avatar, bold contact name, and subtitle
 * - Right frosted circular action pill triggering an iOS 18 Action Sheet
 */
@Composable
fun ChatTopBar(
    conversation: ConversationItem,
    isChatScrolled: Boolean = false,
    presenceOrTypingLabel: String? = null,
    isGhostMode: Boolean = false,
    isChatMuted: Boolean = false,
    onBackClick: () -> Unit,
    onAvatarClick: (() -> Unit)? = null,
    onSearchInChatClick: (() -> Unit)? = null,
    onToggleFiltersClick: (() -> Unit)? = null,
    onToggleMuteClick: (() -> Unit)? = null,
    onTogglePin: () -> Unit,
    onScheduleReminderClick: () -> Unit,
    onAutoDeleteMenuClick: (() -> Unit)? = null,
    onToggleArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMoreSheet by remember { mutableStateOf(false) }
    val customization = LocalLumaCustomization.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val headerBg = if (isDark) Color(0xEB121214) else Color(0xF5F9F9FB)
    val baseSubtitle = buildString {
        append(
            when (conversation.category) {
                ConversationCategory.PERSONAL -> "Telegram"
                ConversationCategory.GROUPS -> "Group Chat"
                ConversationCategory.WORK -> "Channel"
            }
        )
        if (conversation.isPinned) append(" • Pinned")
        if (isGhostMode) append(" • Ghost")
    }
    val chatTypeSubtitle = presenceOrTypingLabel?.takeIf { it.isNotBlank() } ?: baseSubtitle
    val isLiveStatusGreen = presenceOrTypingLabel?.let {
        it.equals("Online", ignoreCase = true) ||
            it.contains("typing", ignoreCase = true) ||
            it.contains("recording", ignoreCase = true) ||
            it.contains("sending", ignoreCase = true)
    } == true

    val compactTarget = customization.animateDpOnChatScroll && isChatScrolled
    val morphProgress by animateFloatAsState(
        targetValue = if (compactTarget) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chatHeaderMorph"
    )
    val showBackText = customization.showChatBackLabel && morphProgress < 0.2f

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = headerBg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Fixed height prevents Scaffold innerPadding / LazyColumn viewport feedback loops at bottom of chat
            val barHeight = 74.dp
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(barHeight)
                    .padding(horizontal = 6.dp)
            ) {
                // Left back navigation button (arrow only by default; optional "Chats" label via Settings)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .springClickable(pressedScale = 0.92f, onClick = onBackClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back to chats",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    if (showBackText) {
                        Text(
                            text = "Chats",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Animated DP moving smoothly to the left when scrolling in chat
                val avatarSize = lerp(30.dp, 36.dp, morphProgress)
                val restAvatarX = (maxWidth - avatarSize) / 2f
                val scrolledAvatarX = 40.dp
                val avatarX = lerp(restAvatarX, scrolledAvatarX, morphProgress)
                val avatarY = lerp(4.dp, (barHeight - avatarSize) / 2f, morphProgress)

                val avatarClickableMod = if (onAvatarClick != null && customization.highQualityProfilePreview) {
                    Modifier.clickable(onClick = onAvatarClick)
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(avatarX.roundToPx(), avatarY.roundToPx()) }
                        .size(avatarSize)
                        .clip(CircleShape)
                        .then(avatarClickableMod)
                ) {
                    ContactAvatar(
                        initials = conversation.avatarInitials,
                        platform = conversation.platform,
                        avatarLocalPath = conversation.avatarLocalPath,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Contact/group/channel name + subtitle interpolating smoothly to straight-aligned beside DP
                val restTextX = if (customization.showChatBackLabel) 88.dp else 60.dp
                val scrolledTextX = scrolledAvatarX + 36.dp + 10.dp // 86.dp straight right of scrolled DP
                val textStartX = lerp(restTextX, scrolledTextX, morphProgress)
                val restTextWidth = (maxWidth - restTextX * 2f).coerceAtLeast(110.dp)
                val scrolledTextWidth = (maxWidth - scrolledTextX - 46.dp).coerceAtLeast(120.dp)
                val textBlockWidth = lerp(restTextWidth, scrolledTextWidth, morphProgress)
                val textY = lerp(36.dp, 18.dp, morphProgress)

                Column(
                    modifier = Modifier
                        .offset { IntOffset(textStartX.roundToPx(), textY.roundToPx()) }
                        .width(textBlockWidth),
                    horizontalAlignment = BiasAlignment.Horizontal(-morphProgress)
                ) {
                    Text(
                        text = conversation.contactName,
                        fontSize = if (morphProgress > 0.5f) 15.sp else 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chatTypeSubtitle,
                        fontSize = 10.5.sp,
                        fontWeight = if (isLiveStatusGreen) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isLiveStatusGreen) Color(0xFF34C759) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .size(32.dp)
                        .springClickable(pressedScale = 0.88f) { showMoreSheet = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Chat actions",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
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

    if (showMoreSheet) {
        Ios18ActionSheet(
            title = conversation.contactName,
            subtitle = chatTypeSubtitle,
            actions = buildList {
                if (onSearchInChatClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Search in Chat",
                            isPrimary = true,
                            onClick = onSearchInChatClick
                        )
                    )
                }
                if (onToggleFiltersClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Filter by Type",
                            subtitle = "View Media, Files, Links, or Polls",
                            onClick = onToggleFiltersClick
                        )
                    )
                }
                if (onToggleMuteClick != null) {
                    add(
                        Ios18SheetAction(
                            label = if (isChatMuted) "Unmute Notifications" else "Mute Notifications",
                            onClick = onToggleMuteClick
                        )
                    )
                }
                add(
                    Ios18SheetAction(
                        label = if (conversation.isPinned) "Unpin Conversation" else "Pin Conversation",
                        onClick = onTogglePin
                    )
                )
                if (onAutoDeleteMenuClick != null) {
                    val adLabel = when {
                        conversation.messageAutoDeleteTime >= 2592000 -> "30d"
                        conversation.messageAutoDeleteTime >= 604800 -> "7d"
                        conversation.messageAutoDeleteTime >= 86400 -> "24h"
                        else -> "Off"
                    }
                    add(
                        Ios18SheetAction(
                            label = "Auto-Delete Timer",
                            subtitle = "Current: $adLabel",
                            onClick = onAutoDeleteMenuClick
                        )
                    )
                }
                add(
                    Ios18SheetAction(
                        label = "Schedule Follow-Up Reminder",
                        onClick = onScheduleReminderClick
                    )
                )
                add(
                    Ios18SheetAction(
                        label = if (conversation.isArchived) "Restore to Chats" else "Archive Conversation",
                        isDestructive = !conversation.isArchived,
                        onClick = onToggleArchive
                    )
                )
            },
            onDismiss = { showMoreSheet = false }
        )
    }
}

/**
 * Centered iOS 18 date pill header marking calendar day changes in the message timeline.
 */
@Composable
fun ChatDateSeparator(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class IosBubbleShape(
    private val isOutgoing: Boolean,
    private val isGroupedWithPrev: Boolean,
    private val isGroupedWithNext: Boolean
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val tailPx = with(density) { if (!isGroupedWithNext) 6.dp.toPx() else 0f }
        val rLarge = with(density) { 19.dp.toPx() }
        val rTight = with(density) { 5.dp.toPx() }
        val w = size.width
        val h = size.height

        if (isGroupedWithNext) {
            val left = 0f
            val right = w
            val topLeft = CornerRadius(if (!isOutgoing && isGroupedWithPrev) rTight else rLarge)
            val topRight = CornerRadius(if (isOutgoing && isGroupedWithPrev) rTight else rLarge)
            val bottomLeft = CornerRadius(if (!isOutgoing) rTight else rLarge)
            val bottomRight = CornerRadius(if (isOutgoing) rTight else rLarge)
            return Outline.Rounded(
                RoundRect(
                    left = left,
                    top = 0f,
                    right = right,
                    bottom = h,
                    topLeftCornerRadius = topLeft,
                    topRightCornerRadius = topRight,
                    bottomRightCornerRadius = bottomRight,
                    bottomLeftCornerRadius = bottomLeft
                )
            )
        }

        val bodyLeft = if (isOutgoing) 0f else tailPx
        val bodyRight = if (isOutgoing) w - tailPx else w
        val radius = rLarge.coerceAtMost((bodyRight - bodyLeft) / 2f).coerceAtMost(h / 2f)
        val topInner = if (isGroupedWithPrev) rTight.coerceAtMost(h / 2f) else radius

        val path = if (isOutgoing) {
            Path().apply {
                moveTo(bodyLeft + radius, 0f)
                lineTo(bodyRight - topInner, 0f)
                quadraticTo(bodyRight, 0f, bodyRight, topInner)
                lineTo(bodyRight, h - radius * 0.85f)
                // iMessage-style right bottom tail curve
                cubicTo(bodyRight, h - tailPx * 0.2f, w, h, w, h)
                cubicTo(w - tailPx * 0.85f, h, bodyRight - tailPx * 1.1f, h - tailPx * 0.35f, bodyRight - radius * 0.55f, h)
                lineTo(bodyLeft + radius, h)
                quadraticTo(bodyLeft, h, bodyLeft, h - radius)
                lineTo(bodyLeft, radius)
                quadraticTo(bodyLeft, 0f, bodyLeft + radius, 0f)
                close()
            }
        } else {
            Path().apply {
                moveTo(bodyLeft + topInner, 0f)
                lineTo(bodyRight - radius, 0f)
                quadraticTo(bodyRight, 0f, bodyRight, radius)
                lineTo(bodyRight, h - radius)
                quadraticTo(bodyRight, h, bodyRight - radius, h)
                lineTo(bodyLeft + radius * 0.55f, h)
                // iMessage-style left bottom tail curve
                cubicTo(bodyLeft + tailPx * 1.1f, h - tailPx * 0.35f, tailPx * 0.85f, h, 0f, h)
                cubicTo(0f, h, bodyLeft, h - tailPx * 0.2f, bodyLeft, h - radius * 0.85f)
                lineTo(bodyLeft, topInner)
                quadraticTo(bodyLeft, 0f, bodyLeft + topInner, 0f)
                close()
            }
        }
        return Outline.Generic(path)
    }
}

private val GROUP_NAME_PALETTE_DARK = listOf(
    Color(0xFF5AC8FA),
    Color(0xFF30D158),
    Color(0xFFFF9F0A),
    Color(0xFFBF5AF2),
    Color(0xFFFF375F),
    Color(0xFF64D2FF)
)

private val GROUP_NAME_PALETTE_LIGHT = listOf(
    Color(0xFF007AFF),
    Color(0xFF248A3D),
    Color(0xFFC93400),
    Color(0xFF8944AB),
    Color(0xFFD70015),
    Color(0xFF0071A4)
)

/**
 * Pure iOS 18 Messages / Telegram bubble supporting configurable geometry/accents,
 * left-to-right swipe-to-reply gesture, group sender avatars, and long-press action menus.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MessageBubble(
    message: ChatMessage,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    isGroupChat: Boolean = false,
    isGroupedWithPrev: Boolean = false,
    isGroupedWithNext: Boolean = false,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    fullFileState: TelegramFileState? = null,
    previewFileState: TelegramFileState? = null,
    activeVoicePlaybackState: VoicePlaybackState? = null,
    isMediaSavedToDownloads: Boolean = false,
    precomputedSenderDisplay: String? = null,
    precomputedSenderInitials: String? = null,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    isHighlighted: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    onJumpToMessageClick: ((Long) -> Unit)? = null,
    onReactionClick: ((String) -> Unit)? = null,
    onPhotoClick: ((ChatMessage) -> Unit)? = null,
    onDocumentClick: ((ChatMessage) -> Unit)? = null,
    onDownloadMediaClick: ((ChatMessage) -> Unit)? = null,
    onCancelDownloadClick: ((Int) -> Unit)? = null,
    onVoiceToggle: ((ChatMessage) -> Unit)? = null,
    onSeekVoice: ((Float) -> Unit)? = null,
    onCycleVoiceSpeed: (() -> Unit)? = null,
    onRequestDownload: ((Int) -> Unit)? = null,
    albumMessages: List<ChatMessage> = emptyList(),
    fileStates: Map<Int, TelegramFileState> = emptyMap(),
    onAlbumMediaClick: ((ChatMessage) -> Unit)? = null,
    onVotePollClick: ((IntArray) -> Unit)? = null,
    onCommentsClick: (() -> Unit)? = null,
    translatedText: String? = null,
    onReplyClick: (() -> Unit)? = null,
    onRetryClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val customization = LocalLumaCustomization.current
    val isFailed = message.deliveryStatus == MessageDeliveryStatus.FAILED
    val alignment = if (message.isOutgoing) Alignment.CenterEnd else Alignment.CenterStart
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeScope = rememberCoroutineScope()
    val swipeThresholdPx = with(density) { 46.dp.toPx() }
    val maxSwipePx = with(density) { 64.dp.toPx() }

    val dragOffsetAnim = remember(message.id) { Animatable(0f) }
    val showReplyIndicator by remember(message.id, swipeThresholdPx) {
        derivedStateOf { (dragOffsetAnim.value / swipeThresholdPx) > 0.08f }
    }

    val accentStart = Color(if (isDarkTheme) customization.accent.darkColor else customization.accent.lightColor)
    val accentEnd = Color(if (isDarkTheme) customization.accent.bubbleEndDark else customization.accent.bubbleEndLight)
    val outgoingBrush = remember(accentStart, accentEnd) {
        Brush.linearGradient(listOf(accentStart, accentEnd))
    }
    val incomingColor = if (isDarkTheme) OmniChatColors.IncomingBubbleDark else OmniChatColors.IncomingBubbleLight

    val textColor = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer
        message.isOutgoing -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val metaColor = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
        message.isOutgoing -> Color.White.copy(alpha = 0.76f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val bubbleShape: Shape = remember(
        customization.bubbleStyle,
        message.isOutgoing,
        isGroupedWithPrev,
        isGroupedWithNext
    ) {
        when (customization.bubbleStyle) {
            LumaBubbleStyle.IOS_TAIL -> IosBubbleShape(
                isOutgoing = message.isOutgoing,
                isGroupedWithPrev = isGroupedWithPrev,
                isGroupedWithNext = isGroupedWithNext
            )
            LumaBubbleStyle.PILL_SOFT -> RoundedCornerShape(
                topStart = if (!message.isOutgoing && isGroupedWithPrev) 6.dp else 20.dp,
                topEnd = if (message.isOutgoing && isGroupedWithPrev) 6.dp else 20.dp,
                bottomStart = if (!message.isOutgoing && isGroupedWithNext) 6.dp else 20.dp,
                bottomEnd = if (message.isOutgoing && isGroupedWithNext) 6.dp else 20.dp
            )
            LumaBubbleStyle.COMPACT -> RoundedCornerShape(
                topStart = if (!message.isOutgoing && isGroupedWithPrev) 4.dp else 11.dp,
                topEnd = if (message.isOutgoing && isGroupedWithPrev) 4.dp else 11.dp,
                bottomStart = if (!message.isOutgoing && isGroupedWithNext) 4.dp else 11.dp,
                bottomEnd = if (message.isOutgoing && isGroupedWithNext) 4.dp else 11.dp
            )
        }
    }

    val hasTail = customization.bubbleStyle == LumaBubbleStyle.IOS_TAIL && !isGroupedWithNext
    val tailPadStart = if (!message.isOutgoing && hasTail) 6.dp else 0.dp
    val tailPadEnd = if (message.isOutgoing && hasTail) 6.dp else 0.dp
    val isStickerOnly = message.media?.type == MessageMediaType.STICKER && message.text.isBlank()
    val showSenderGutter = isGroupChat && !message.isOutgoing && customization.showGroupAvatars
    val enableSwipe = onReplyClick != null && customization.swipeToReply && !isMultiSelectMode

    val rowBgColor = if (isMultiSelectMode && isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBgColor)
            .let { base ->
                if (isMultiSelectMode) {
                    base.clickable { onToggleSelect?.invoke() }
                } else {
                    base
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isMultiSelectMode) {
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .let { circleMod ->
                        if (isSelected) {
                            circleMod
                        } else {
                            circleMod.clickable { onToggleSelect?.invoke() }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Surface(
                        modifier = Modifier.size(20.dp),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                    ) {}
                }
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = alignment
        ) {
        if (showReplyIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(30.dp)
                    .graphicsLayer {
                        val fraction = (dragOffsetAnim.value / swipeThresholdPx).coerceIn(0f, 1f)
                        alpha = fraction
                        val s = 0.75f + 0.25f * fraction
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                IosReplyIcon(
                    tint = MaterialTheme.colorScheme.primary,
                    size = 16.dp
                )
            }
        }

        val bubbleSwipeModifier = if (enableSwipe) {
            Modifier.pointerInput(message.id) {
                var triggeredSwipeHaptic = false
                detectHorizontalDragGestures(
                    onDragStart = { triggeredSwipeHaptic = false },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (dragOffsetAnim.value + dragAmount).coerceIn(0f, maxSwipePx)
                        swipeScope.launch { dragOffsetAnim.snapTo(next) }
                        if (!triggeredSwipeHaptic && next >= swipeThresholdPx) {
                            triggeredSwipeHaptic = true
                            if (customization.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    },
                    onDragEnd = {
                        if (dragOffsetAnim.value >= swipeThresholdPx) {
                            onReplyClick?.invoke()
                        }
                        swipeScope.launch {
                            dragOffsetAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                            )
                        }
                    },
                    onDragCancel = {
                        swipeScope.launch {
                            dragOffsetAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                            )
                        }
                    }
                )
            }
        } else {
            Modifier
        }

        val bubbleContent: @Composable () -> Unit = {
            val bubbleModifier = Modifier
                .widthIn(max = if (showSenderGutter) 278.dp else 304.dp)
                .clip(bubbleShape)
                .then(
                    when {
                        isStickerOnly -> Modifier
                        isFailed -> Modifier.background(MaterialTheme.colorScheme.errorContainer)
                        message.isOutgoing -> Modifier.background(outgoingBrush)
                        else -> Modifier.background(incomingColor)
                    }
                )
                .then(
                    if (isHighlighted) {
                        Modifier.background(Color(0x33FFD60A), bubbleShape)
                    } else {
                        Modifier
                    }
                )
                .then(bubbleSwipeModifier)
                .combinedClickable(
                    interactionSource = null,
                    indication = null,
                    onClick = {
                        if (isMultiSelectMode) {
                            onToggleSelect?.invoke()
                        }
                    },
                    onLongClick = {
                        if (customization.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        if (isMultiSelectMode) {
                            onToggleSelect?.invoke()
                        } else if (onLongPress != null) {
                            onLongPress()
                        } else {
                            onToggleSave()
                        }
                    }
                )

            Box(modifier = bubbleModifier) {
                Column(
                    modifier = Modifier.padding(
                        start = (if (isStickerOnly) 4.dp else 13.dp) + tailPadStart,
                        end = (if (isStickerOnly) 4.dp else 13.dp) + tailPadEnd,
                        top = if (isStickerOnly) 4.dp else 9.dp,
                        bottom = if (isStickerOnly) 4.dp else 8.dp
                    )
                ) {
                    if (isGroupChat && !message.isOutgoing && !isGroupedWithPrev && !message.senderName.isNullOrBlank()) {
                        Text(
                            text = message.senderName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = groupSenderNameColor(message.senderName, isDarkTheme),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    if (!message.forwardFromName.isNullOrBlank()) {
                        Text(
                            text = "↳ Forwarded from ${message.forwardFromName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    if (message.replyToMessageId > 0L && !message.replyPreviewText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable(enabled = !isMultiSelectMode && onJumpToMessageClick != null) {
                                    onJumpToMessageClick?.invoke(message.replyToMessageId)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(22.dp)
                                        .clip(CircleShape)
                                        .background(if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = message.replyPreviewText,
                                    fontSize = 11.5.sp,
                                    color = textColor.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (albumMessages.size > 1) {
                        AlbumMediaCollage(
                            albumMessages = albumMessages,
                            fileStates = fileStates,
                            onMediaClick = { clicked ->
                                onAlbumMediaClick?.invoke(clicked) ?: onPhotoClick?.invoke(clicked)
                            },
                            onRequestDownload = { fid -> onRequestDownload?.invoke(fid) }
                        )
                        if (message.text.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    } else {
                        message.media?.let { media ->
                            MessageMediaContent(
                                message = message,
                                media = media,
                                textColor = textColor,
                                metaColor = metaColor,
                                fullLive = fullFileState,
                                previewLive = previewFileState,
                                voicePlaybackState = activeVoicePlaybackState,
                                isMediaSavedToDownloads = isMediaSavedToDownloads,
                                onPhotoClick = { onPhotoClick?.invoke(message) },
                                onDocumentClick = { onDocumentClick?.invoke(message) },
                                onDownloadClick = {
                                    if (onDownloadMediaClick != null) {
                                        onDownloadMediaClick(message)
                                    } else {
                                        onDocumentClick?.invoke(message)
                                    }
                                },
                                onCancelDownload = { fileId -> onCancelDownloadClick?.invoke(fileId) },
                                onVoiceToggle = { onVoiceToggle?.invoke(message) },
                                onSeekVoice = onSeekVoice,
                                onCycleVoiceSpeed = onCycleVoiceSpeed,
                                onRequestDownload = { fileId -> onRequestDownload?.invoke(fileId) }
                            )
                            if (message.text.isNotBlank() || message.pollData != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                    message.pollData?.let { poll ->
                        MessagePollCard(
                            poll = poll,
                            isOutgoing = message.isOutgoing,
                            textColor = textColor,
                            metaColor = metaColor,
                            onVote = { optionIds -> onVotePollClick?.invoke(optionIds) }
                        )
                        if (message.text.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                    if (message.text.isNotBlank()) {
                        var revealSpoilers by remember(message.id) { mutableStateOf(false) }
                        val hasSpoiler = remember(message.textEntities) {
                            message.textEntities.any { it.kind == LumaTextEntityKind.SPOILER }
                        }
                        val linkColor = if (message.isOutgoing) Color(0xFFD6F0FF) else MaterialTheme.colorScheme.primary
                        val codeBg = if (message.isOutgoing) {
                            Color.Black.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        }
                        val annotated = remember(
                            message.text,
                            message.textEntities,
                            linkColor,
                            codeBg,
                            revealSpoilers,
                            customization.stripTrackingParams
                        ) {
                            buildRichMessageText(
                                text = message.text,
                                entities = message.textEntities,
                                linkColor = linkColor,
                                codeBg = codeBg,
                                revealSpoilers = revealSpoilers,
                                stripTracking = customization.stripTrackingParams
                            )
                        }
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                            color = textColor,
                            modifier = if (hasSpoiler && !revealSpoilers && !isMultiSelectMode) {
                                Modifier.clickable { revealSpoilers = true }
                            } else {
                                Modifier
                            }
                        )
                        if (!translatedText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (message.isOutgoing) {
                                    Color.White.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Translated",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = metaColor
                                    )
                                    Text(
                                        text = translatedText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                    if (customization.showTimeInBubbles || isSaved || message.deliveryStatus != MessageDeliveryStatus.NONE) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSaved) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Saved",
                                    tint = Color(0xFFFFD60A),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            if (customization.showTimeInBubbles) {
                                val timeText = if (message.isEdited) "edited • ${message.timestamp}" else message.timestamp
                                Text(
                                    text = timeText,
                                    fontSize = 10.5.sp,
                                    color = metaColor
                                )
                            }
                            if (message.deliveryStatus != MessageDeliveryStatus.NONE) {
                                DeliveryStatusBadge(
                                    status = message.deliveryStatus,
                                    tintColor = metaColor,
                                    isOutgoing = message.isOutgoing
                                )
                            }
                        }
                    }
                    if (message.reactions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            message.reactions.forEach { reaction ->
                                val pillBg = when {
                                    reaction.isChosen && message.isOutgoing -> Color.White.copy(alpha = 0.28f)
                                    reaction.isChosen -> accentStart.copy(alpha = 0.18f)
                                    message.isOutgoing -> Color.Black.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                }
                                val pillBorder = when {
                                    reaction.isChosen && message.isOutgoing -> Color.White.copy(alpha = 0.75f)
                                    reaction.isChosen -> accentStart.copy(alpha = 0.65f)
                                    else -> Color.Transparent
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = pillBg,
                                    border = if (pillBorder != Color.Transparent) BorderStroke(0.9.dp, pillBorder) else null,
                                    modifier = Modifier.springClickable(pressedScale = 0.90f) {
                                        if (isMultiSelectMode) {
                                            onToggleSelect?.invoke()
                                        } else {
                                            onReactionClick?.invoke(reaction.emoji)
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(text = reaction.emoji, fontSize = 14.sp)
                                        Text(
                                            text = reaction.count.toString(),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (reaction.isChosen) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (message.replyThreadCount > 0 && onCommentsClick != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCommentsClick() }
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (message.replyThreadCount == 1) "1 comment" else "${message.replyThreadCount} comments",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "›",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (message.isOutgoing) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (isFailed) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable(enabled = onRetryClick != null) {
                                    onRetryClick?.invoke()
                                },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry send",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(message.errorReason ?: "Send failed")
                                        if (onRetryClick != null) append(" • Tap to retry")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSenderGutter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = dragOffsetAnim.value },
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier.width(34.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    if (!isGroupedWithNext) {
                        val senderInitials = precomputedSenderInitials
                            ?: buildAvatarInitials(precomputedSenderDisplay ?: message.senderName ?: "Member")
                        ContactAvatar(
                            initials = senderInitials,
                            platform = MessagingPlatform.TELEGRAM,
                            avatarLocalPath = message.senderAvatarLocalPath,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                bubbleContent()
            }
        } else {
            Box(modifier = Modifier.graphicsLayer { translationX = dragOffsetAnim.value }) {
                bubbleContent()
            }
        }
        }
    }
}

private fun groupSenderNameColor(name: String, isDark: Boolean): Color {
    val idx = (name.hashCode() and 0x7FFFFFFF) % GROUP_NAME_PALETTE_DARK.size
    return if (isDark) GROUP_NAME_PALETTE_DARK[idx] else GROUP_NAME_PALETTE_LIGHT[idx]
}

@Composable
private fun DeliveryStatusBadge(
    status: MessageDeliveryStatus,
    tintColor: Color,
    isOutgoing: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        when (status) {
            MessageDeliveryStatus.SENDING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.4.dp,
                    color = tintColor
                )
            }
            MessageDeliveryStatus.SENT -> {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Sent",
                    tint = tintColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            MessageDeliveryStatus.READ -> {
                val readTint = if (isOutgoing) Color(0xFFA7F3D0) else MaterialTheme.colorScheme.tertiary
                Row(horizontalArrangement = Arrangement.spacedBy((-5).dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Read",
                        tint = readTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = readTint,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            MessageDeliveryStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Failed",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(13.dp)
                )
            }
            MessageDeliveryStatus.LOCAL_ONLY, MessageDeliveryStatus.NONE -> Unit
        }
    }
}

@Composable
fun ReplyQuoteBar(
    replyMessage: ChatMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    titleLabel: String = "Replying"
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = replyMessage.text.ifBlank {
                        replyMessage.media?.fileName
                            ?: replyMessage.media?.type?.name?.let { "[$it]" }
                            ?: "[Media]"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cancel reply",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun MessageMediaContent(
    message: ChatMessage,
    media: ChatMediaInfo,
    textColor: Color,
    metaColor: Color,
    fullLive: TelegramFileState?,
    previewLive: TelegramFileState?,
    voicePlaybackState: VoicePlaybackState?,
    isMediaSavedToDownloads: Boolean = false,
    onPhotoClick: () -> Unit,
    onDocumentClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: (Int) -> Unit,
    onVoiceToggle: () -> Unit,
    onSeekVoice: ((Float) -> Unit)? = null,
    onCycleVoiceSpeed: (() -> Unit)? = null,
    onRequestDownload: (Int) -> Unit
) {
    val fullPath = fullLive?.takeIf { it.isCompleted }?.localPath
        ?: media.localPath?.takeIf { it.isNotBlank() }
    val previewPath = previewLive?.takeIf { it.isCompleted }?.localPath
        ?: media.previewLocalPath?.takeIf { it.isNotBlank() }

    when (media.type) {
        MessageMediaType.PHOTO -> {
            val bestPath = fullPath ?: previewPath
            val bitmap = rememberTelegramBitmap(bestPath, maxDimPx = 640)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 250.dp)
                    .springClickable(pressedScale = 0.97f) {
                        if (bitmap != null) {
                            onPhotoClick()
                        } else {
                            onRequestDownload(if (media.previewFileId > 0) media.previewFileId else media.fileId)
                        }
                    }
                    .clip(RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Telegram photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 250.dp)
                        )
                        if (fullPath == null && media.sizeBytes > 0) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "HD • ${formatFileSize(media.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val active = previewLive ?: fullLive
                            if (active?.isDownloading == true && active.progress > 0f) {
                                CircularProgressIndicator(
                                    progress = { active.progress },
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp,
                                    color = textColor
                                )
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = textColor
                                )
                            }
                            Text(
                                text = "Loading photo...",
                                style = MaterialTheme.typography.labelSmall,
                                color = metaColor
                            )
                        }
                    }
                }
            }
        }

        MessageMediaType.ANIMATION -> {
            val thumbBitmap = rememberTelegramBitmap(previewPath, maxDimPx = 480)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (fullPath != null) {
                            onDocumentClick()
                        } else {
                            onRequestDownload(media.fileId)
                        }
                    },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (fullPath != null) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(Uri.fromFile(java.io.File(fullPath)))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        mp.setVolume(0f, 0f)
                                        start()
                                    }
                                    setOnErrorListener { _, _, _ -> true }
                                }
                            },
                            update = { vv ->
                                if (!vv.isPlaying) {
                                    runCatching { vv.start() }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )
                    } else if (thumbBitmap != null) {
                        Image(
                            bitmap = thumbBitmap,
                            contentDescription = "GIF animation",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = textColor
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.58f)
                    ) {
                        Text(
                            text = "GIF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        MessageMediaType.STICKER -> {
            val stickerPath = fullPath ?: previewPath
            val bitmap = rememberTelegramBitmap(stickerPath, maxDimPx = 320)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = media.fileName ?: "Sticker",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(136.dp)
                )
            } else {
                Text(text = media.fileName ?: "✨", fontSize = 38.sp)
            }
        }

        MessageMediaType.VOICE_NOTE, MessageMediaType.AUDIO -> {
            val isThisActive = voicePlaybackState?.activeMessageId == message.id
            val isPlaying = isThisActive && voicePlaybackState?.isPlaying == true
            val progress = if (isThisActive) voicePlaybackState?.progressFraction ?: 0f else 0f
            val totalSecs = if (isThisActive && (voicePlaybackState?.durationSecs ?: 0) > 0) {
                voicePlaybackState?.durationSecs ?: media.durationSecs
            } else {
                media.durationSecs
            }
            val posSecs = if (isThisActive) voicePlaybackState?.positionSecs ?: 0 else 0
            val isDownloading = fullLive?.isDownloading == true && fullPath == null

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onVoiceToggle)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isDownloading -> CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            isPlaying -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = 12.dp)
                                        .background(Color.White)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = 12.dp)
                                        .background(Color.White)
                                )
                            }
                            else -> Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = if (fullPath != null) "Play" else "Download and play",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (media.type == MessageMediaType.AUDIO && !media.fileName.isNullOrBlank()) {
                        Text(
                            text = media.fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val waveSeed = remember(message.id) { message.id.hashCode() }
                    val waveFraction = if (isDownloading) (fullLive?.progress ?: 0f) else progress
                    val activeBarColor = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary
                    val inactiveBarColor = metaColor.copy(alpha = 0.30f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .let { baseMod ->
                                if (isThisActive && onSeekVoice != null) {
                                    baseMod.pointerInput(message.id) {
                                        detectTapGestures { offset ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            onSeekVoice((offset.x / w).coerceIn(0f, 1f))
                                        }
                                    }
                                } else {
                                    baseMod
                                }
                            }
                    ) {
                        val barCount = 26
                        val gap = 3.dp.toPx()
                        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                        for (i in 0 until barCount) {
                            val hFactor = 0.28f + 0.68f * kotlin.math.abs(
                                kotlin.math.sin((waveSeed + i * 17).toDouble()).toFloat()
                            )
                            val barH = size.height * hFactor
                            val x = i * (barWidth + gap)
                            val y = (size.height - barH) / 2f
                            val isFilled = (i.toFloat() / barCount.toFloat()) <= waveFraction
                            drawRoundRect(
                                color = if (isFilled && (isThisActive || isDownloading)) activeBarColor else inactiveBarColor,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(barWidth / 2f)
                            )
                        }
                    }

                    val timeSummary = when {
                        isDownloading -> "Downloading ${(fullLive?.progress?.times(100)?.toInt() ?: 0)}%"
                        isThisActive -> "${formatMediaDuration(posSecs)} / ${formatMediaDuration(totalSecs)}"
                        fullPath != null -> formatMediaDuration(totalSecs)
                        else -> "${formatMediaDuration(totalSecs)} • Tap to download"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = timeSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = metaColor
                        )
                        if (isThisActive && onCycleVoiceSpeed != null) {
                            val speed = voicePlaybackState?.speedMultiplier ?: 1.0f
                            val speedLabel = when {
                                speed >= 1.9f -> "2x"
                                speed >= 1.4f -> "1.5x"
                                else -> "1x"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier.springClickable(pressedScale = 0.88f, onClick = onCycleVoiceSpeed)
                            ) {
                                Text(
                                    text = speedLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        MessageMediaType.DOCUMENT, MessageMediaType.VIDEO -> {
            val thumbBitmap = rememberTelegramBitmap(previewPath, maxDimPx = 480)
            val isDownloaded = fullPath != null || isMediaSavedToDownloads
            val isDownloading = fullLive?.isDownloading == true && !isDownloaded
            val icon = if (media.type == MessageMediaType.VIDEO) {
                Icons.Rounded.PlayArrow
            } else {
                Icons.AutoMirrored.Rounded.List
            }
            val fileExtBadge = media.fileName
                ?.substringAfterLast('.', "")
                ?.trim()
                ?.takeIf { it.length in 1..4 }
                ?.uppercase()
            val sizeLabel = formatFileSize(media.sizeBytes)
            val expectedBytes = fullLive?.expectedBytes?.takeIf { it > 0L } ?: media.sizeBytes
            val downloadedBytes = fullLive?.downloadedBytes ?: 0L
            val speedStr = formatTransferSpeed(fullLive?.speedBytesPerSec ?: 0L)
            val pct = (fullLive?.progress?.times(100)?.toInt() ?: 0).coerceIn(0, 100)
            val statusSubtext = when {
                isDownloading && expectedBytes > 0L -> {
                    val dlStr = formatFileSize(downloadedBytes).ifEmpty { "0 B" }
                    val totStr = formatFileSize(expectedBytes)
                    buildString {
                        append("$dlStr / $totStr • $pct%")
                        if (speedStr.isNotEmpty()) append(" • $speedStr")
                    }
                }
                isDownloading -> "Downloading${if (speedStr.isNotEmpty()) " • $speedStr" else "..."}"
                isMediaSavedToDownloads -> {
                    "${if (sizeLabel.isNotEmpty()) "$sizeLabel • " else ""}Downloads/Telegram"
                }
                isDownloaded -> "${if (sizeLabel.isNotEmpty()) "$sizeLabel • " else ""}Tap to open"
                else -> "${if (sizeLabel.isNotEmpty()) "$sizeLabel • " else ""}Ready to download"
            }

            val cardAction: () -> Unit = {
                when {
                    isDownloading -> onCancelDownload(media.fileId)
                    isDownloaded -> onDocumentClick()
                    else -> onDownloadClick()
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (thumbBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp, max = 180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = cardAction)
                    ) {
                        Image(
                            bitmap = thumbBitmap,
                            contentDescription = media.fileName ?: "Media preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Original Luma frosted capsule overlay badge on thumbnail
                        Surface(
                            modifier = Modifier.align(Alignment.Center),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.66f),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                when {
                                    isDownloading -> {
                                        Canvas(modifier = Modifier.size(9.dp)) {
                                            drawRoundRect(
                                                color = Color(0xFFFF453A),
                                                topLeft = Offset.Zero,
                                                size = Size(size.width, size.height),
                                                cornerRadius = CornerRadius(2.dp.toPx())
                                            )
                                        }
                                        Text(
                                            text = if (speedStr.isNotEmpty()) "$pct% • $speedStr" else "$pct% • Stop",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                    !isDownloaded -> {
                                        IosDownloadIcon(tint = Color.White, size = 15.dp, withTray = true)
                                        Text(
                                            text = if (sizeLabel.isNotEmpty()) "Get • $sizeLabel" else "Get",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                    media.type == MessageMediaType.VIDEO -> {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play video",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Play",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable(pressedScale = 0.97f, onClick = cardAction)
                        .clip(RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = if (message.isOutgoing) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val badgeBg = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer
                            val badgeFg = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(11.dp),
                                color = badgeBg
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        media.type != MessageMediaType.VIDEO && fileExtBadge != null -> {
                                            Text(
                                                text = fileExtBadge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeFg,
                                                maxLines = 1
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = badgeFg,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = media.fileName ?: if (media.type == MessageMediaType.VIDEO) "Video" else "Document",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statusSubtext,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = metaColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            when {
                                isDownloading -> {
                                    Surface(
                                        modifier = Modifier.springClickable(pressedScale = 0.90f) {
                                            onCancelDownload(media.fileId)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFFF453A).copy(alpha = 0.20f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Canvas(modifier = Modifier.size(8.dp)) {
                                                drawRoundRect(
                                                    color = if (message.isOutgoing) Color.White else Color(0xFFFF3B30),
                                                    topLeft = Offset.Zero,
                                                    size = Size(size.width, size.height),
                                                    cornerRadius = CornerRadius(1.5.dp.toPx())
                                                )
                                            }
                                            Text(
                                                text = "Stop",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (message.isOutgoing) Color.White else Color(0xFFFF3B30)
                                            )
                                        }
                                    }
                                }
                                isMediaSavedToDownloads -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (message.isOutgoing) Color.White.copy(alpha = 0.20f) else Color(0xFF34C759).copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Saved in Downloads/Telegram",
                                                tint = if (message.isOutgoing) Color(0xFFA7F3D0) else Color(0xFF34C759),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Saved",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (message.isOutgoing) Color(0xFFA7F3D0) else Color(0xFF34C759)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Surface(
                                        modifier = Modifier.springClickable(pressedScale = 0.90f, onClick = onDownloadClick),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (message.isOutgoing) {
                                            Color.White.copy(alpha = 0.22f)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IosDownloadIcon(
                                                tint = Color.White,
                                                size = 13.dp,
                                                withTray = true
                                            )
                                            Text(
                                                text = if (isDownloaded) "Save" else "Get",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (isDownloading) {
                            LinearProgressIndicator(
                                progress = { (fullLive?.progress ?: 0.04f).coerceIn(0.04f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary,
                                trackColor = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        MessageMediaType.NONE -> Unit
    }
}

/**
 * Immersive iOS-style photo viewer supporting pinch-to-zoom, pan, and double-tap spring zoom.
 */
@Composable
fun FullScreenPhotoDialog(
    message: ChatMessage,
    fileStates: Map<Int, TelegramFileState>,
    onDismiss: () -> Unit,
    isSavedToDownloads: Boolean = false,
    onSaveToDownloads: (() -> Unit)? = null,
    onCancelDownload: ((Int) -> Unit)? = null
) {
    val media = message.media ?: return
    val fullLive = fileStates[media.fileId]
    val previewLive = fileStates[media.previewFileId]
    val fullPath = fullLive?.takeIf { it.isCompleted }?.localPath
        ?: media.localPath?.takeIf { it.isNotBlank() }
    val previewPath = previewLive?.takeIf { it.isCompleted }?.localPath
        ?: media.previewLocalPath?.takeIf { it.isNotBlank() }
    val bitmap = rememberTelegramBitmap(fullPath ?: previewPath, maxDimPx = 1600)

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "photoZoom"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1.05f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Full photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isPhotoDownloading = fullLive?.isDownloading == true && fullPath == null
                    val badge = when {
                        isSavedToDownloads -> "Saved in Downloads/Telegram"
                        isPhotoDownloading -> "Saving HD ${(fullLive?.progress?.times(100)?.toInt() ?: 0)}%..."
                        fullPath != null -> "Full resolution • Double-tap to zoom"
                        else -> "Preview"
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onSaveToDownloads != null) {
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .springClickable(pressedScale = 0.9f) {
                                        if (isPhotoDownloading) {
                                            onCancelDownload?.invoke(media.fileId)
                                        } else {
                                            onSaveToDownloads()
                                        }
                                    }
                                    .clip(CircleShape),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        isPhotoDownloading -> {
                                            CircularProgressIndicator(
                                                progress = { (fullLive?.progress ?: 0.08f).coerceAtLeast(0.08f) },
                                                modifier = Modifier.size(32.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Cancel save",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        isSavedToDownloads -> Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Saved to Downloads/Telegram",
                                            tint = Color(0xFF34C759),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        else -> IosDownloadIcon(
                                            tint = Color.White,
                                            size = 19.dp,
                                            withTray = true
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .springClickable(pressedScale = 0.9f, onClick = onDismiss)
                                .clip(CircleShape),
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close photo",
                                    tint = Color.White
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
 * Translucent iOS 18 capsule composer bar with soft circular + button and bouncy Send arrow.
 */
@Composable
fun MessageComposer(
    draftText: String,
    placeholderText: String,
    onDraftChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onAttachmentClick: () -> Unit,
    isRecordingVoice: Boolean = false,
    recordingElapsedSecs: Int = 0,
    onStartVoiceRecord: (() -> Unit)? = null,
    onStopAndSendVoice: (() -> Unit)? = null,
    onCancelVoiceRecord: (() -> Unit)? = null,
    onSendQuietClick: (() -> Unit)? = null,
    onScheduleSendClick: ((Int) -> Unit)? = null,
    showQuickReplies: Boolean = false,
    onQuickReplyClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val canSend = draftText.trim().isNotEmpty() || isRecordingVoice
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barBg = if (isDark) Color(0xEB121214) else Color(0xF5F9F9FB)
    val haptic = LocalHapticFeedback.current
    var showSendOptions by remember { mutableStateOf(false) }
    var showFormattingBar by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBg
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
            if (showFormattingBar && !isRecordingVoice) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "Bold" to "**",
                        "Italic" to "__",
                        "Strike" to "~~",
                        "Code" to "`",
                        "Spoiler" to "||"
                    ).forEach { (label, marker) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            modifier = Modifier.springClickable(pressedScale = 0.92f) {
                                val nextDraft = applyMarkdownToken(draftText, marker)
                                onDraftChange(nextDraft)
                            }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            } else if (showQuickReplies && draftText.isEmpty() && !isRecordingVoice && onQuickReplyClick != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Got it 👍", "On my way", "Sounds good", "Call in a bit").forEach { reply ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.springClickable(pressedScale = 0.94f) {
                                onQuickReplyClick(reply)
                            }
                        ) {
                            Text(
                                text = reply,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .springClickable(pressedScale = 0.90f) {
                            if (isRecordingVoice) {
                                onCancelVoiceRecord?.invoke()
                            } else {
                                onAttachmentClick()
                            }
                        }
                        .clip(CircleShape),
                    shape = CircleShape,
                    color = if (isRecordingVoice) Color(0xFFFF3B30).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isRecordingVoice) Icons.Rounded.Close else Icons.Rounded.Add,
                            contentDescription = if (isRecordingVoice) "Cancel recording" else "Send photo or file",
                            tint = if (isRecordingVoice) Color(0xFFFF3B30) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = if (isDark) Color(0xFF1C1C1E) else Color.White,
                    border = BorderStroke(
                        0.6.dp,
                        if (isRecordingVoice) Color(0xFFFF3B30).copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (isRecordingVoice) {
                            val mins = recordingElapsedSecs / 60
                            val secs = recordingElapsedSecs % 60
                            val timerStr = String.format(java.util.Locale.US, "%d:%02d", mins, secs)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF3B30))
                                )
                                Text(
                                    text = "Recording voice  $timerStr",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFFF3B30)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 5.dp)
                            ) {
                                if (draftText.isEmpty()) {
                                    Text(
                                        text = placeholderText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = draftText,
                                    onValueChange = onDraftChange,
                                    maxLines = 5,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Send
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSend = { if (canSend) onSendClick() }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (showFormattingBar) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .padding(end = 4.dp, bottom = 2.dp)
                                    .springClickable(pressedScale = 0.90f) {
                                        showFormattingBar = !showFormattingBar
                                    }
                            ) {
                                Text(
                                    text = "Aa",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showFormattingBar) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (canSend) {
                            Surface(
                                modifier = Modifier
                                    .size(29.dp)
                                    .combinedClickable(
                                        onClick = {
                                            if (isRecordingVoice) {
                                                onStopAndSendVoice?.invoke()
                                            } else {
                                                onSendClick()
                                            }
                                        },
                                        onLongClick = {
                                            if (!isRecordingVoice && (onSendQuietClick != null || onScheduleSendClick != null)) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showSendOptions = true
                                            }
                                        }
                                    )
                                    .clip(CircleShape),
                                shape = CircleShape,
                                color = if (isRecordingVoice) Color(0xFF34C759) else MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = if (isRecordingVoice) "Send voice note" else "Send message",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        } else if (onStartVoiceRecord != null) {
                            Surface(
                                modifier = Modifier
                                    .size(29.dp)
                                    .springClickable(pressedScale = 0.88f, onClick = onStartVoiceRecord)
                                    .clip(CircleShape),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    LumaMicIcon(
                                        tint = MaterialTheme.colorScheme.primary,
                                        size = 16.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSendOptions) {
        val tomorrow9amSecs = remember {
            val cal = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
                set(java.util.Calendar.HOUR_OF_DAY, 9)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
            }
            ((cal.timeInMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(3600)
        }
        Ios18ActionSheet(
            title = "Send Options",
            subtitle = "Deliver quietly or schedule via Telegram",
            actions = buildList {
                if (onSendQuietClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Send Without Sound",
                            isPrimary = true,
                            onClick = onSendQuietClick
                        )
                    )
                }
                if (onScheduleSendClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Schedule: In 15 minutes",
                            onClick = { onScheduleSendClick(15 * 60) }
                        )
                    )
                    add(
                        Ios18SheetAction(
                            label = "Schedule: In 1 hour",
                            onClick = { onScheduleSendClick(60 * 60) }
                        )
                    )
                    add(
                        Ios18SheetAction(
                            label = "Schedule: Tomorrow 9:00 AM",
                            onClick = { onScheduleSendClick(tomorrow9amSecs) }
                        )
                    )
                }
            },
            onDismiss = { showSendOptions = false }
        )
    }
}

@Composable
fun AttachmentPlaceholderSheet(
    capabilities: ThreadCapabilities,
    onDismiss: () -> Unit,
    onOptionSelected: (AttachmentPlaceholderOption) -> Unit = {}
) {
    Ios18ActionSheet(
        title = "Share Media",
        subtitle = "Send directly over Telegram",
        actions = AttachmentPlaceholderOption.entries.map { option ->
            Ios18SheetAction(
                label = option.title,
                subtitle = option.subtitle,
                isPrimary = option == AttachmentPlaceholderOption.IMAGE,
                onClick = { onOptionSelected(option) }
            )
        },
        onDismiss = onDismiss
    )
}

@Composable
fun ScheduleReminderDialog(
    contactName: String,
    onDismiss: () -> Unit,
    onConfirm: (note: String, delayMinutes: Int) -> Unit
) {
    var note by remember { mutableStateOf("") }
    var selectedMinutes by remember { mutableIntStateOf(60) }
    val presets = listOf(15 to "15m", 60 to "1h", 240 to "4h", 1440 to "1d")

    Ios18AlertDialog(
        title = "Remind about $contactName",
        message = "Pick when Luma should notify you.",
        confirmLabel = "Schedule",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(note, selectedMinutes) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Note (optional)", fontSize = 13.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { (mins, label) ->
                    val active = selectedMinutes == mins
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .springClickable(pressedScale = 0.93f) { selectedMinutes = mins }
                            .clip(RoundedCornerShape(9.dp)),
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private val LUMA_LINK_PATTERN = Regex(
    "(https?://[^\\s<>()]+|www\\.[^\\s<>()]+|t\\.me/[A-Za-z0-9_/+]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}|(?<![A-Za-z0-9._])@[A-Za-z0-9_]{5,})"
)

/**
 * Converts URLs, `t.me/` handles, `@usernames`, and emails into interactive [LinkAnnotation.Url] spans
 * without intercepting long-press gestures on surrounding message text.
 */
fun buildLinkifiedMessageText(
    text: String,
    linkColor: Color,
    stripTracking: Boolean = true
): AnnotatedString {
    if (!text.contains("http", ignoreCase = true) &&
        !text.contains("www.", ignoreCase = true) &&
        !text.contains("t.me/", ignoreCase = true) &&
        !text.contains('@')
    ) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        LUMA_LINK_PATTERN.findAll(text).forEach { match ->
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')')) {
                raw = raw.dropLast(1)
                end--
            }
            if (raw.isEmpty()) return@forEach
            val resolvedUrl = when {
                raw.startsWith("http://", ignoreCase = true) ||
                    raw.startsWith("https://", ignoreCase = true) -> raw
                raw.startsWith("www.", ignoreCase = true) -> "https://$raw"
                raw.startsWith("t.me/", ignoreCase = true) -> "https://$raw"
                raw.startsWith("@") -> "https://t.me/${raw.removePrefix("@")}"
                raw.contains("@") -> "mailto:$raw"
                else -> "https://$raw"
            }
            val targetUrl = if (stripTracking) sanitizeTrackingUrl(resolvedUrl) else resolvedUrl
            addLink(
                url = LinkAnnotation.Url(
                    url = targetUrl,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    )
                ),
                start = match.range.first,
                end = end
            )
        }
    }
}

/**
 * Frosted iOS 18 emoji reaction pill bar displayed above the long-press message action sheet.
 */
@Composable
fun Ios18ReactionBar(
    chosenEmojis: Set<String>,
    onSelectEmoji: (String) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) Color(0xF5252529) else Color(0xF8FFFFFF)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = pillBg,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IOS_REACTION_EMOJIS.forEach { emoji ->
                val active = chosenEmojis.contains(emoji)
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.springClickable(pressedScale = 0.85f) { onSelectEmoji(emoji) }
                ) {
                    Text(
                        text = emoji,
                        fontSize = 23.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Top bar displayed during multi-select chat mode.
 */
@Composable
fun MultiSelectTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onCancel: () -> Unit,
    onSelectAllToggle: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassBg = if (isDark) Color(0xEC161618) else Color(0xF5FAFAFC)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = glassBg,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.springClickable { onCancel() }
            ) {
                Text(
                    text = "Cancel",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Text(
                text = "$selectedCount Selected",
                fontSize = 16.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.springClickable { onSelectAllToggle() }
            ) {
                Text(
                    text = if (allSelected) "Clear" else "Select All",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Bottom batch-action dock displayed when selecting multiple messages in a chat.
 */
@Composable
fun MultiSelectBottomBar(
    hasText: Boolean,
    hasMedia: Boolean,
    onCopy: () -> Unit,
    onForward: () -> Unit = {},
    onSaveBookmarks: () -> Unit,
    onDownloadMedia: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassBg = if (isDark) Color(0xF01C1C1F) else Color(0xF7FFFFFF)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = glassBg,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MultiSelectDockItem(
                label = "Copy",
                enabled = hasText,
                tint = MaterialTheme.colorScheme.primary,
                onClick = onCopy
            ) {
                Text("Copy", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (hasText) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            MultiSelectDockItem(
                label = "Forward",
                enabled = true,
                tint = Color(0xFF5E5CE6),
                onClick = onForward
            ) {
                Icon(Icons.Rounded.Share, contentDescription = "Forward", tint = Color(0xFF5E5CE6), modifier = Modifier.size(16.dp))
            }
            MultiSelectDockItem(
                label = "Save",
                enabled = true,
                tint = Color(0xFFFFCC00),
                onClick = onSaveBookmarks
            ) {
                Icon(Icons.Rounded.Star, contentDescription = "Save", tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
            }
            MultiSelectDockItem(
                label = "File",
                enabled = hasMedia,
                tint = Color(0xFF34C759),
                onClick = onDownloadMedia
            ) {
                IosDownloadIcon(
                    tint = if (hasMedia) Color(0xFF34C759) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    size = 16.dp,
                    withTray = true
                )
            }
            MultiSelectDockItem(
                label = "Delete",
                enabled = true,
                tint = Color(0xFFFF3B30),
                onClick = onDelete
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFFFF3B30), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MultiSelectDockItem(
    label: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = if (enabled) Modifier.springClickable(pressedScale = 0.92f, onClick = onClick) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            iconContent()
            if (label != "Copy") {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
fun LumaMicIcon(
    tint: Color,
    size: androidx.compose.ui.unit.Dp = 16.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.12f
        // Mic capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.12f),
            size = Size(w * 0.32f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.16f)
        )
        // Base cradle arc
        val arcPath = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            cubicTo(w * 0.22f, h * 0.72f, w * 0.78f, h * 0.72f, w * 0.78f, h * 0.44f)
            moveTo(w * 0.50f, h * 0.67f)
            lineTo(w * 0.50f, h * 0.87f)
            moveTo(w * 0.34f, h * 0.87f)
            lineTo(w * 0.66f, h * 0.87f)
        }
        drawPath(
            path = arcPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun PinnedMessageBanner(
    previewText: String,
    onJumpClick: () -> Unit,
    onUnpinClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bannerBg = if (isDark) Color(0xE81C1C1F) else Color(0xF5FFFFFF)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onJumpClick),
        color = bannerBg
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pinned Message",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = previewText,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onUnpinClick, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Unpin message",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun InChatSearchBar(
    query: String,
    matchCount: Int,
    currentMatchIndex: Int,
    onQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barBg = if (isDark) Color(0xEB18181B) else Color(0xF7FFFFFF)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = barBg
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = "Search in chat...",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                )
                if (query.isNotBlank()) {
                    Text(
                        text = if (matchCount > 0) "${currentMatchIndex + 1}/$matchCount" else "0/0",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onPrevMatch, enabled = matchCount > 0, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onNextMatch, enabled = matchCount > 0, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun ForwardTargetDialog(
    conversations: List<ConversationItem>,
    selectedCount: Int,
    onDismiss: () -> Unit,
    onSelectTarget: (ConversationItem) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filtered = remember(conversations, filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) conversations else conversations.filter { it.contactName.contains(q, ignoreCase = true) }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 32.dp)
                .heightIn(min = 240.dp, max = 520.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedCount == 1) "Forward Message" else "Forward $selectedCount Messages",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Search chat to forward to...", fontSize = 13.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.id }) { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTarget(target) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ContactAvatar(
                                initials = target.avatarInitials,
                                platform = target.platform,
                                avatarLocalPath = target.avatarLocalPath,
                                modifier = Modifier.size(38.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.contactName,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (target.category) {
                                        ConversationCategory.PERSONAL -> "Direct"
                                        ConversationCategory.GROUPS -> "Group"
                                        ConversationCategory.WORK -> "Channel"
                                    },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
 * Full-screen iOS 18 in-app Video Theater supporting native playback, scrubbing slider,
 * 1.0x/1.5x/2.0x speed switching, external player fallback, and Downloads/Telegram save.
 */
@Composable
fun InAppVideoPlayerDialog(
    message: ChatMessage,
    videoPath: String,
    onDismiss: () -> Unit,
    onOpenExternal: () -> Unit,
    onSaveToDownloads: (() -> Unit)? = null
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var durationMs by remember { mutableIntStateOf((message.media?.durationSecs ?: 0) * 1000) }
    var positionMs by remember { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (true) {
            val vv = videoViewRef
            if (vv != null) {
                val cur = runCatching { vv.currentPosition }.getOrDefault(positionMs)
                val dur = runCatching { vv.duration }.getOrDefault(durationMs)
                if (dur > 0) durationMs = dur
                if (cur >= 0) positionMs = cur
            }
            delay(250L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoPath(videoPath)
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            durationMs = mp.duration.coerceAtLeast(1)
                            mp.isLooping = false
                            start()
                            isPlaying = true
                        }
                        setOnCompletionListener {
                            isPlaying = false
                        }
                        videoViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        val vv = videoViewRef ?: return@clickable
                        if (vv.isPlaying) {
                            vv.pause()
                            isPlaying = false
                        } else {
                            vv.start()
                            isPlaying = true
                        }
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.springClickable { onOpenExternal() }
                ) {
                    Text(
                        text = "Open External",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSaveToDownloads != null) {
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .springClickable(pressedScale = 0.9f, onClick = onSaveToDownloads),
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                IosDownloadIcon(tint = Color.White, size = 18.dp, withTray = true)
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .springClickable(pressedScale = 0.9f, onClick = onDismiss),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close video", tint = Color.White)
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xCC141416),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    val safeDuration = durationMs.coerceAtLeast(1).toFloat()
                    Slider(
                        value = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val targetMs = (frac * safeDuration).toInt()
                            positionMs = targetMs
                            runCatching { videoViewRef?.seekTo(targetMs) }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF0A84FF),
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.springClickable {
                                    val vv = videoViewRef ?: return@springClickable
                                    if (vv.isPlaying) {
                                        vv.pause()
                                        isPlaying = false
                                    } else {
                                        vv.start()
                                        isPlaying = true
                                    }
                                }
                            ) {
                                Text(
                                    text = if (isPlaying) "Pause" else "Play",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = "${formatMediaDuration(positionMs / 1000)} / ${formatMediaDuration(durationMs / 1000)}",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0A84FF).copy(alpha = 0.24f),
                            modifier = Modifier.springClickable {
                                playbackSpeed = when {
                                    playbackSpeed < 1.25f -> 1.5f
                                    playbackSpeed < 1.75f -> 2.0f
                                    else -> 1.0f
                                }
                                mediaPlayerRef?.let { mp ->
                                    runCatching { mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed) }
                                }
                            }
                        ) {
                            Text(
                                text = when {
                                    playbackSpeed >= 1.9f -> "2.0x"
                                    playbackSpeed >= 1.4f -> "1.5x"
                                    else -> "1.0x"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64D2FF),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumMediaCollage(
    albumMessages: List<ChatMessage>,
    fileStates: Map<Int, TelegramFileState>,
    onMediaClick: (ChatMessage) -> Unit,
    onRequestDownload: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        albumMessages.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                rowItems.forEach { item ->
                    val media = item.media
                    val fullPath = media?.fileId?.let { fid ->
                        fileStates[fid]?.takeIf { it.isCompleted }?.localPath
                    } ?: media?.localPath?.takeIf { it.isNotBlank() }
                    val prevPath = media?.previewFileId?.let { pid ->
                        fileStates[pid]?.takeIf { it.isCompleted }?.localPath
                    } ?: media?.previewLocalPath?.takeIf { it.isNotBlank() }
                    val bmp = rememberTelegramBitmap(fullPath ?: prevPath, maxDimPx = 420)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (albumMessages.size <= 2) 150.dp else 112.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .clickable {
                                if (bmp != null || fullPath != null) {
                                    onMediaClick(item)
                                } else if ((media?.fileId ?: 0) > 0) {
                                    onRequestDownload(media!!.fileId)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = media?.fileName ?: "Album media",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                        if (media?.type == MessageMediaType.VIDEO) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = formatMediaDuration(media.durationSecs).ifBlank { "VID" },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagePollCard(
    poll: MessagePollData,
    isOutgoing: Boolean,
    textColor: Color,
    metaColor: Color,
    onVote: (IntArray) -> Unit
) {
    var multiSelection by remember(poll.pollId, poll.options) { mutableStateOf(emptySet<Int>()) }
    val hasVoted = poll.options.any { it.isChosen } || poll.isClosed
    val typeLabel = buildString {
        append(if (poll.isAnonymous) "Anonymous " else "Public ")
        append(if (poll.isQuiz) "Quiz" else "Poll")
        if (poll.isClosed) append(" • Closed")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = poll.question,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
        Text(
            text = typeLabel,
            fontSize = 11.sp,
            color = metaColor
        )
        poll.options.forEach { option ->
            val isCorrect = poll.isQuiz && hasVoted && option.isCorrect
            val isSelectedNow = if (hasVoted) option.isChosen else multiSelection.contains(option.id)
            val fillBg = when {
                isCorrect -> Color(0xFF34C759).copy(alpha = 0.25f)
                isSelectedNow && isOutgoing -> Color.White.copy(alpha = 0.24f)
                isSelectedNow -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                isOutgoing -> Color.Black.copy(alpha = 0.14f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            }
            val borderStroke = when {
                isCorrect -> BorderStroke(1.dp, Color(0xFF34C759))
                isSelectedNow -> BorderStroke(1.dp, if (isOutgoing) Color.White else MaterialTheme.colorScheme.primary)
                else -> BorderStroke(0.5.dp, Color.Transparent)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = fillBg,
                border = borderStroke,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !poll.isClosed) {
                        if (poll.allowsMultipleAnswers && !hasVoted) {
                            multiSelection = if (multiSelection.contains(option.id)) {
                                multiSelection - option.id
                            } else {
                                multiSelection + option.id
                            }
                        } else {
                            onVote(intArrayOf(option.id))
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = (if (option.isChosen) "✓ " else "") + option.text,
                            fontSize = 13.sp,
                            fontWeight = if (option.isChosen) FontWeight.SemiBold else FontWeight.Normal,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasVoted) {
                            Text(
                                text = "${option.votePercentage}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                    }
                    if (hasVoted) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (option.votePercentage / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (isCorrect) Color(0xFF34C759) else if (isOutgoing) Color.White else MaterialTheme.colorScheme.primary,
                            trackColor = if (isOutgoing) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                    }
                }
            }
        }
        if (poll.allowsMultipleAnswers && !hasVoted && multiSelection.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isOutgoing) Color.White.copy(alpha = 0.24f) else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onVote(multiSelection.toIntArray()) }
            ) {
                Text(
                    text = "Submit Vote (${multiSelection.size})",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${poll.totalVoterCount} votes",
                fontSize = 11.sp,
                color = metaColor
            )
            val explanationText = poll.explanation?.takeIf { it.isNotBlank() }
            if (poll.isQuiz && hasVoted && explanationText != null) {
                Text(
                    text = explanationText,
                    fontSize = 11.sp,
                    color = metaColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

/**
 * Formats TDLib text entities (bold, italic, underline, strikethrough, code/pre, blockquote,
 * tap-to-reveal spoilers, URLs, mentions) plus auto-detected fallback links.
 */
fun buildRichMessageText(
    text: String,
    entities: List<LumaTextEntity>,
    linkColor: Color,
    codeBg: Color,
    revealSpoilers: Boolean = false,
    stripTracking: Boolean = true
): AnnotatedString {
    if (entities.isEmpty()) return buildLinkifiedMessageText(text, linkColor, stripTracking)
    return buildAnnotatedString {
        append(text)
        val coveredUrlRanges = mutableListOf<IntRange>()
        entities.forEach { entity ->
            val start = entity.offset.coerceIn(0, text.length)
            val end = (entity.offset + entity.length).coerceIn(start, text.length)
            if (end <= start) return@forEach
            when (entity.kind) {
                LumaTextEntityKind.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                LumaTextEntityKind.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                LumaTextEntityKind.UNDERLINE -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                LumaTextEntityKind.STRIKE -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, end)
                LumaTextEntityKind.CODE, LumaTextEntityKind.PRE -> addStyle(
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg),
                    start,
                    end
                )
                LumaTextEntityKind.BLOCKQUOTE -> addStyle(
                    SpanStyle(fontStyle = FontStyle.Italic, background = codeBg.copy(alpha = 0.45f)),
                    start,
                    end
                )
                LumaTextEntityKind.SPOILER -> if (!revealSpoilers) {
                    addStyle(
                        SpanStyle(
                            color = Color.Transparent,
                            background = linkColor.copy(alpha = 0.55f)
                        ),
                        start,
                        end
                    )
                }
                LumaTextEntityKind.URL, LumaTextEntityKind.MENTION -> {
                    val raw = entity.extra?.takeIf { it.isNotBlank() } ?: text.substring(start, end)
                    val resolvedUrl = when {
                        raw.startsWith("http://", ignoreCase = true) ||
                            raw.startsWith("https://", ignoreCase = true) -> raw
                        raw.startsWith("@") -> "https://t.me/${raw.removePrefix("@")}"
                        raw.contains("@") && !raw.contains("/") -> "mailto:$raw"
                        else -> "https://$raw"
                    }
                    val targetUrl = if (stripTracking) sanitizeTrackingUrl(resolvedUrl) else resolvedUrl
                    coveredUrlRanges.add(start until end)
                    addLink(
                        url = LinkAnnotation.Url(
                            url = targetUrl,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        ),
                        start = start,
                        end = end
                    )
                }
            }
        }
        LUMA_LINK_PATTERN.findAll(text).forEach { match ->
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')')) {
                raw = raw.dropLast(1)
                end--
            }
            if (raw.isEmpty()) return@forEach
            val start = match.range.first
            val overlaps = coveredUrlRanges.any { r -> start < r.last + 1 && end > r.first }
            if (overlaps) return@forEach
            val resolvedFallback = when {
                raw.startsWith("http://", ignoreCase = true) ||
                    raw.startsWith("https://", ignoreCase = true) -> raw
                raw.startsWith("www.", ignoreCase = true) -> "https://$raw"
                raw.startsWith("t.me/", ignoreCase = true) -> "https://$raw"
                raw.startsWith("@") -> "https://t.me/${raw.removePrefix("@")}"
                raw.contains("@") -> "mailto:$raw"
                else -> "https://$raw"
            }
            val targetUrl = if (stripTracking) sanitizeTrackingUrl(resolvedFallback) else resolvedFallback
            addLink(
                url = LinkAnnotation.Url(
                    url = targetUrl,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    )
                ),
                start = start,
                end = end
            )
        }
    }
}

@Composable
fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>, isAnonymous: Boolean, allowsMultiple: Boolean) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var option1 by remember { mutableStateOf("") }
    var option2 by remember { mutableStateOf("") }
    var option3 by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(true) }
    var allowsMultiple by remember { mutableStateOf(false) }

    val cleanedOptions = listOf(option1, option2, option3).map { it.trim() }.filter { it.isNotEmpty() }
    val canSubmit = question.isNotBlank() && cleanedOptions.size >= 2

    Ios18AlertDialog(
        title = "Create Poll",
        message = "Ask the chat a question with 2 or 3 options.",
        confirmLabel = "Send Poll",
        onDismiss = onDismiss,
        onConfirm = {
            if (canSubmit) {
                onCreatePoll(question.trim(), cleanedOptions, isAnonymous, allowsMultiple)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                placeholder = { Text("Poll question", fontSize = 13.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = option1,
                onValueChange = { option1 = it },
                placeholder = { Text("Option 1", fontSize = 13.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = option2,
                onValueChange = { option2 = it },
                placeholder = { Text("Option 2", fontSize = 13.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = option3,
                onValueChange = { option3 = it },
                placeholder = { Text("Option 3 (optional)", fontSize = 13.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Anonymous Voting", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Switch(checked = isAnonymous, onCheckedChange = { isAnonymous = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Multiple Answers", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Switch(checked = allowsMultiple, onCheckedChange = { allowsMultiple = it })
            }
        }
    }
}

@Composable
fun AutoDeleteTimerDialog(
    currentSeconds: Int,
    onDismiss: () -> Unit,
    onSelectSeconds: (Int) -> Unit
) {
    val options = listOf(
        0 to "Off",
        86400 to "24 Hours",
        604800 to "7 Days",
        2592000 to "30 Days"
    )
    Ios18ActionSheet(
        title = "Auto-Delete Messages",
        subtitle = "Automatically clear new messages for everyone",
        actions = options.map { (secs, label) ->
            Ios18SheetAction(
                label = if (currentSeconds == secs) "✓ $label" else label,
                isPrimary = currentSeconds == secs,
                onClick = { onSelectSeconds(secs) }
            )
        },
        onDismiss = onDismiss
    )
}

@Composable
fun MessageThreadCommentsDialog(
    comments: List<ChatMessage>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Post Comments",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Close",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onDismiss)
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                if (comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Loading thread or no comments yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(comments, key = { it.id }) { comment ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = comment.senderName ?: "Member",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = comment.timestamp,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = comment.text.ifBlank { comment.media?.fileName ?: "[Media]" },
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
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

@Composable
fun MessageViewersDialog(
    viewers: List<MessageViewerItem>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 380.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Read By (${viewers.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Close",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onDismiss)
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                if (viewers.isEmpty()) {
                    Text(
                        text = "No read receipts available yet.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewers, key = { it.userId }) { viewer ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ContactAvatar(
                                    initials = viewer.avatarInitials,
                                    platform = MessagingPlatform.TELEGRAM,
                                    avatarLocalPath = viewer.avatarLocalPath,
                                    modifier = Modifier.size(32.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = viewer.displayName,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (viewer.viewedAtLabel.isNotBlank()) {
                                        Text(
                                            text = viewer.viewedAtLabel,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}

/**
 * Wraps the current draft (or inserts an empty pair) with markdown formatting markers.
 */
fun applyMarkdownToken(draft: String, marker: String): String {
    if (draft.isBlank()) return "$marker$marker"
    val trimmedEnd = draft.trimEnd()
    return if (trimmedEnd.endsWith(" ")) "$draft$marker$marker" else "$draft $marker$marker"
}

@Composable
fun GhostModeBanner(
    unreadCount: Int,
    onMarkReadClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF5E5CE6).copy(alpha = 0.14f)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ghost Mode • Read receipts & typing hidden",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8E8CFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF5E5CE6),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .springClickable(pressedScale = 0.92f, onClick = onMarkReadClick)
                    ) {
                        Text(
                            text = "Mark Read",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun ChatFilterChipBar(
    activeFilter: ChatFilterKind,
    onSelectFilter: (ChatFilterKind) -> Unit,
    onClose: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isDark) Color(0xEB18181B) else Color(0xF7FFFFFF)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChatFilterKind.entries.forEach { kind ->
                    val selected = activeFilter == kind
                    Surface(
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier.springClickable(pressedScale = 0.93f) { onSelectFilter(kind) }
                    ) {
                        Text(
                            text = kind.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close filters",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun SneakPeekDialog(
    conversation: ConversationItem,
    messages: List<ChatMessage>,
    onDismiss: () -> Unit,
    onOpenChat: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 500.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ContactAvatar(
                        initials = conversation.avatarInitials,
                        platform = conversation.platform,
                        avatarLocalPath = conversation.avatarLocalPath,
                        modifier = Modifier.size(34.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.contactName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Sneak Peek • Read receipt not sent",
                            fontSize = 11.sp,
                            color = Color(0xFF8E8CFF)
                        )
                    }
                    Text(
                        text = "Close",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onDismiss)
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (msg.isOutgoing) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (msg.isOutgoing) "You" else (msg.senderName ?: conversation.contactName),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = msg.timestamp,
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = msg.text.ifBlank { msg.media?.fileName ?: "[${msg.media?.type?.name ?: "Media"}]" },
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable(pressedScale = 0.96f, onClick = onOpenChat)
                ) {
                    Text(
                        text = "Open Full Chat",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}
