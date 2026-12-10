package com.omnichat.app.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Phone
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.omnichat.app.data.preferences.LumaChatHeaderStyle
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
import com.omnichat.app.ui.theme.LumaTheme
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
    isVip: Boolean = false,
    onBackClick: () -> Unit,
    onAvatarClick: (() -> Unit)? = null,
    onSearchInChatClick: (() -> Unit)? = null,
    onToggleFiltersClick: (() -> Unit)? = null,
    onToggleMuteClick: (() -> Unit)? = null,
    onToggleVipClick: (() -> Unit)? = null,
    onSummarizeChatClick: (() -> Unit)? = null,
    onExportChatClick: (() -> Unit)? = null,
    onWallpaperMenuClick: (() -> Unit)? = null,
    onTogglePin: () -> Unit,
    onScheduleReminderClick: () -> Unit,
    onAutoDeleteMenuClick: (() -> Unit)? = null,
    onToggleArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMoreSheet by remember { mutableStateOf(false) }
    val customization = LocalLumaCustomization.current
    val tokens = LumaTheme.tokens
    val headerBg = tokens.glassHeaderBg
    val headerStyle = tokens.chatHeaderStyle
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

    val compactTarget = when (headerStyle) {
        LumaChatHeaderStyle.DYNAMIC -> customization.animateDpOnChatScroll && isChatScrolled
        LumaChatHeaderStyle.COMPACT, LumaChatHeaderStyle.MINIMAL -> true
    }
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
            val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.25f)
            val baseHeight = if (headerStyle == LumaChatHeaderStyle.MINIMAL) 58f else 72f
            val barHeight = (baseHeight * scale).dp
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(barHeight)
                    .padding(horizontal = 6.dp)
            ) {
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

                val scrolledAvatarX = 40.dp
                if (headerStyle != LumaChatHeaderStyle.MINIMAL) {
                    val avatarSize = lerp(30.dp, 36.dp, morphProgress)
                    val restAvatarX = (maxWidth - avatarSize) / 2f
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
                            .then(avatarClickableMod)
                    ) {
                        ContactAvatar(
                            initials = conversation.avatarInitials,
                            platform = conversation.platform,
                            avatarLocalPath = conversation.avatarLocalPath,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(tokens.avatarShape)
                        )
                        if (presenceOrTypingLabel.equals("Online", ignoreCase = true)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(headerBg)
                                    .padding(1.5.dp)
                                    .clip(CircleShape)
                                    .background(tokens.statusSuccess)
                            )
                        }
                    }
                }

                val rightActionsSpace = if (onSearchInChatClick != null) 82.dp else 46.dp
                val restTextX = if (customization.showChatBackLabel) 88.dp else 60.dp
                val scrolledTextX = if (headerStyle == LumaChatHeaderStyle.MINIMAL) {
                    44.dp
                } else {
                    scrolledAvatarX + 36.dp + 10.dp
                }
                val textStartX = lerp(restTextX, scrolledTextX, morphProgress)
                val restTextWidth = (maxWidth - restTextX - maxOf(restTextX, rightActionsSpace)).coerceAtLeast(110.dp)
                val scrolledTextWidth = (maxWidth - scrolledTextX - rightActionsSpace).coerceAtLeast(110.dp)
                val textBlockWidth = lerp(restTextWidth, scrolledTextWidth, morphProgress)
                val textY = lerp((barHeight - 36.dp).coerceAtLeast(32.dp), ((barHeight - 36.dp) / 2f).coerceAtLeast(14.dp), morphProgress)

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
                        color = if (isLiveStatusGreen) tokens.statusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSearchInChatClick != null) {
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .springClickable(pressedScale = 0.88f, onClick = onSearchInChatClick),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search in chat",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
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
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = tokens.cardBorder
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
                if (onSummarizeChatClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Summarize & Extract Tasks",
                            subtitle = "On-device thread highlights & deadlines",
                            onClick = onSummarizeChatClick
                        )
                    )
                }
                if (onExportChatClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Export Chat (Markdown)",
                            onClick = onExportChatClick
                        )
                    )
                }
                if (onWallpaperMenuClick != null) {
                    add(
                        Ios18SheetAction(
                            label = "Chat Wallpaper",
                            subtitle = "Set custom wallpaper for this thread",
                            onClick = onWallpaperMenuClick
                        )
                    )
                }
                if (onToggleVipClick != null) {
                    add(
                        Ios18SheetAction(
                            label = if (isVip) "Remove VIP Priority" else "Mark VIP Priority",
                            subtitle = "Bypass Quiet Hours & mutes",
                            onClick = onToggleVipClick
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
    val tokens = LumaTheme.tokens
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = tokens.glassBarBg.copy(alpha = 0.80f),
            border = BorderStroke(0.5.dp, tokens.cardBorder)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

private data class IosBubbleShape(
    private val isOutgoing: Boolean,
    private val isGroupedWithPrev: Boolean,
    private val isGroupedWithNext: Boolean,
    private val cornerScale: Float = 1.0f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val tailPx = with(density) { if (!isGroupedWithNext) 6.dp.toPx() else 0f }
        val rLarge = with(density) { (19f * cornerScale).dp.toPx() }
        val rTight = with(density) { (5f * cornerScale).dp.toPx() }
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
    onBotButtonClick: ((BotInlineButton) -> Unit)? = null,
    onTranscribeVoice: (() -> Unit)? = null,
    onReplyClick: (() -> Unit)? = null,
    onRetryClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val customization = LocalLumaCustomization.current
    val tokens = LumaTheme.tokens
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

    val outgoingBrush = remember(tokens.outgoingBubbleStart, tokens.outgoingBubbleEnd, tokens.bubbleFill, tokens.isDark) {
        when (tokens.bubbleFill) {
            com.omnichat.app.data.preferences.LumaBubbleFill.GRADIENT -> Brush.linearGradient(
                listOf(tokens.outgoingBubbleStart, tokens.outgoingBubbleEnd)
            )
            com.omnichat.app.data.preferences.LumaBubbleFill.SOLID -> Brush.linearGradient(
                listOf(tokens.outgoingBubbleStart, tokens.outgoingBubbleStart)
            )
            com.omnichat.app.data.preferences.LumaBubbleFill.GLASS_TINT -> {
                val tintBg = tokens.outgoingBubbleStart.copy(alpha = if (tokens.isDark) 0.24f else 0.16f)
                Brush.linearGradient(listOf(tintBg, tintBg))
            }
        }
    }
    val incomingColor = tokens.incomingBubble
    val isGlassOutgoing = message.isOutgoing && tokens.bubbleFill == com.omnichat.app.data.preferences.LumaBubbleFill.GLASS_TINT

    val textColor = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer
        isGlassOutgoing -> MaterialTheme.colorScheme.onSurface
        message.isOutgoing -> tokens.onAccentContent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val metaColor = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
        isGlassOutgoing -> MaterialTheme.colorScheme.onSurfaceVariant
        message.isOutgoing -> tokens.onAccentContent.copy(alpha = 0.76f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cornerScale = tokens.cornerScale
    val bubbleShape: Shape = remember(
        customization.bubbleStyle,
        cornerScale,
        message.isOutgoing,
        isGroupedWithPrev,
        isGroupedWithNext
    ) {
        when (customization.bubbleStyle) {
            LumaBubbleStyle.IOS_TAIL -> IosBubbleShape(
                isOutgoing = message.isOutgoing,
                isGroupedWithPrev = isGroupedWithPrev,
                isGroupedWithNext = isGroupedWithNext,
                cornerScale = cornerScale
            )
            LumaBubbleStyle.PILL_SOFT -> RoundedCornerShape(
                topStart = ((if (!message.isOutgoing && isGroupedWithPrev) 6f else 20f) * cornerScale).dp,
                topEnd = ((if (message.isOutgoing && isGroupedWithPrev) 6f else 20f) * cornerScale).dp,
                bottomStart = ((if (!message.isOutgoing && isGroupedWithNext) 6f else 20f) * cornerScale).dp,
                bottomEnd = ((if (message.isOutgoing && isGroupedWithNext) 6f else 20f) * cornerScale).dp
            )
            LumaBubbleStyle.COMPACT -> RoundedCornerShape(
                topStart = ((if (!message.isOutgoing && isGroupedWithPrev) 4f else 11f) * cornerScale).dp,
                topEnd = ((if (message.isOutgoing && isGroupedWithPrev) 4f else 11f) * cornerScale).dp,
                bottomStart = ((if (!message.isOutgoing && isGroupedWithNext) 4f else 11f) * cornerScale).dp,
                bottomEnd = ((if (message.isOutgoing && isGroupedWithNext) 4f else 11f) * cornerScale).dp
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
                    when {
                        isStickerOnly || isFailed -> Modifier
                        isGlassOutgoing -> Modifier.border(
                            0.7.dp,
                            tokens.outgoingBubbleStart.copy(alpha = 0.45f),
                            bubbleShape
                        )
                        !message.isOutgoing -> Modifier.border(
                            0.6.dp,
                            tokens.incomingBubbleBorder,
                            bubbleShape
                        )
                        else -> Modifier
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
                            color = if (message.isOutgoing && !isGlassOutgoing) {
                                tokens.onAccentContent.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    if (message.replyToMessageId > 0L && !message.replyPreviewText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (message.isOutgoing && !isGlassOutgoing) {
                                tokens.onAccentContent.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable(enabled = !isMultiSelectMode && onJumpToMessageClick != null) {
                                    onJumpToMessageClick?.invoke(message.replyToMessageId)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(IntrinsicSize.Min)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            if (message.isOutgoing && !isGlassOutgoing) {
                                                tokens.onAccentContent
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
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
                                onTranscribeVoice = onTranscribeVoice,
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
                    if (message.botButtonRows.isNotEmpty() && onBotButtonClick != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            message.botButtonRows.forEach { btnRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    btnRow.forEach { btn ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (message.isOutgoing && !isGlassOutgoing) {
                                                tokens.onAccentContent.copy(alpha = 0.18f)
                                            } else {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .springClickable { onBotButtonClick(btn) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (!btn.url.isNullOrBlank()) "${btn.text} ↗" else btn.text,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (message.isOutgoing && !isGlassOutgoing) {
                                                        tokens.onAccentContent
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val showTime = tokens.timestampStyle != com.omnichat.app.data.preferences.LumaTimestampStyle.HIDDEN &&
                        customization.showTimeInBubbles
                    if (showTime || isSaved || message.deliveryStatus != MessageDeliveryStatus.NONE) {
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
                            if (showTime) {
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
                                    isOutgoing = message.isOutgoing && !isGlassOutgoing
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
                                    reaction.isChosen -> tokens.outgoingBubbleStart.copy(alpha = 0.18f)
                                    message.isOutgoing -> Color.Black.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                }
                                val pillBorder = when {
                                    reaction.isChosen && message.isOutgoing -> Color.White.copy(alpha = 0.75f)
                                    reaction.isChosen -> tokens.outgoingBubbleStart.copy(alpha = 0.65f)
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
                val tokens = LumaTheme.tokens
                val readTint = when {
                    isOutgoing && tokens.onAccentContent == Color.White -> Color(0xFFA7F3D0)
                    isOutgoing -> tokens.onAccentContent
                    else -> tokens.statusSuccess
                }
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
    onTranscribeVoice: (() -> Unit)? = null,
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
                        if (media.type == MessageMediaType.VOICE_NOTE &&
                            onTranscribeVoice != null &&
                            !message.text.contains("Transcript:")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (message.isOutgoing) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.springClickable(pressedScale = 0.90f, onClick = onTranscribeVoice)
                            ) {
                                Text(
                                    text = "Aa",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

        MessageMediaType.VIDEO_NOTE -> {
            val thumbBitmap = rememberTelegramBitmap(previewPath, maxDimPx = 360)
            Surface(
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (fullPath != null) onDocumentClick() else onRequestDownload(media.fileId)
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (thumbBitmap != null) {
                        Image(
                            bitmap = thumbBitmap,
                            contentDescription = "Circular video message",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play video message",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        MessageMediaType.LOCATION -> {
            val context = androidx.compose.ui.platform.LocalContext.current
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (message.isOutgoing) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .springClickable {
                        val geoUri = media.mimeType?.takeIf { it.startsWith("geo:") }
                            ?: "geo:0,0?q=${media.fileName.orEmpty()}"
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(geoUri))
                            )
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Shared Location",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                    Text(
                        text = "${media.fileName.orEmpty()} · Tap to open in Maps",
                        fontSize = 12.sp,
                        color = metaColor
                    )
                }
            }
        }

        MessageMediaType.CONTACT -> {
            val context = androidx.compose.ui.platform.LocalContext.current
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (message.isOutgoing) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .springClickable {
                        val phone = media.mimeType?.takeIf { it.isNotBlank() } ?: return@springClickable
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                            )
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = media.fileName ?: "Shared Contact",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                    if (!media.mimeType.isNullOrBlank()) {
                        Text(
                            text = "${media.mimeType} · Tap to call",
                            fontSize = 12.sp,
                            color = metaColor
                        )
                    }
                }
            }
        }

        MessageMediaType.CALL -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (message.isOutgoing) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = media.fileName ?: "Call",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                        if (media.durationSecs > 0) {
                            Text(
                                text = formatMediaDuration(media.durationSecs),
                                fontSize = 11.5.sp,
                                color = metaColor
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
    lastIncomingText: String? = null,
    onQuickReplyClick: ((String) -> Unit)? = null,
    onStickerGifClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val canSend = draftText.trim().isNotEmpty() || isRecordingVoice
    val tokens = LumaTheme.tokens
    val barBg = tokens.glassBarBg
    val haptic = LocalHapticFeedback.current
    var showSendOptions by remember { mutableStateOf(false) }
    var showFormattingBar by remember { mutableStateOf(false) }
    val contextualReplies = remember(lastIncomingText) {
        buildContextualQuickReplies(lastIncomingText)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBg
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = tokens.cardBorder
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
                    contextualReplies.forEach { reply ->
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
                    color = if (tokens.isDark) Color(0xFF1C1C1E) else Color.White,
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
                            val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.35f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(550),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "voiceDotAlpha"
                            )
                            val wavePhase by pulseTransition.animateFloat(
                                initialValue = 0.25f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(420),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "voiceWave"
                            )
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
                                        .graphicsLayer { alpha = pulseAlpha }
                                        .clip(CircleShape)
                                        .background(tokens.statusDestructive)
                                )
                                Text(
                                    text = timerStr,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.statusDestructive
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(0.5f, 0.9f, 0.4f, 1f, 0.7f, 0.45f, 0.85f).forEachIndexed { idx, baseAmp ->
                                        val frac = if (idx % 2 == 0) baseAmp * wavePhase else baseAmp * (1.25f - wavePhase)
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .height((6f + 12f * frac.coerceIn(0.2f, 1f)).dp)
                                                .clip(CircleShape)
                                                .background(tokens.statusDestructive.copy(alpha = 0.78f))
                                        )
                                    }
                                }
                                Text(
                                    text = "Tap ↑ to send",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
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
                            if (onStickerGifClick != null) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .springClickable(pressedScale = 0.90f, onClick = onStickerGifClick),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Face,
                                        contentDescription = "Emoji, Stickers and GIFs",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
                                color = if (isRecordingVoice) tokens.statusSuccess else MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = if (isRecordingVoice) "Send voice note" else "Send message",
                                        tint = if (isRecordingVoice) Color.White else tokens.onAccentContent,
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
    val glassBg = LumaTheme.tokens.glassHeaderBg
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
    size: androidx.compose.ui.unit.Dp = 16.dp,
    contentDescription: String? = "Voice message"
) {
    Canvas(
        modifier = Modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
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
    onDateJumpClick: (() -> Unit)? = null,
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
                if (onDateJumpClick != null) {
                    IconButton(onClick = onDateJumpClick, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DateRange, contentDescription = "Jump to date", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
    val tokens = LumaTheme.tokens
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tokens.glassBarBg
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
                            color = if (selected) tokens.onAccentContent else MaterialTheme.colorScheme.onSurface,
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
            HorizontalDivider(thickness = 0.5.dp, color = tokens.cardBorder)
        }
    }
}

/**
 * Generates contextual quick-reply chips based on the latest incoming message text.
 */
internal fun buildContextualQuickReplies(lastIncomingText: String?): List<String> {
    val normalized = lastIncomingText?.trim()?.lowercase().orEmpty()
    if (normalized.isEmpty()) {
        return listOf("Got it 👍", "On my way", "Sounds good", "Call in a bit")
    }
    return when {
        normalized.endsWith("?") || normalized.contains("when ") || normalized.contains("where ") ||
            normalized.contains("are you") || normalized.contains("can you") ->
            listOf("Yes, works!", "Let me check", "Give me 5 mins", "Call in a bit")
        normalized.contains("thank") || normalized.contains("thx") || normalized.contains("awesome") ->
            listOf("You're welcome!", "Anytime 👍", "Glad to help!", "🎉")
        normalized.contains("http://") || normalized.contains("https://") ||
            normalized.contains("review") || normalized.contains("check") ->
            listOf("Got it, checking!", "Looks great 👍", "On it", "Thanks for sharing")
        normalized.startsWith("hey") || normalized.startsWith("hi") ||
            normalized.startsWith("hello") || normalized.contains("good morning") ->
            listOf("Hey there!", "Doing great, you?", "What's up?", "On my way")
        else -> listOf("Got it 👍", "Sounds good", "On my way", "I'll reply soon")
    }
}
