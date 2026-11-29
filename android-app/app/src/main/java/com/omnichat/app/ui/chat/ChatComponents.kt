package com.omnichat.app.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.integration.ThreadCapabilities
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.VoicePlaybackState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.inbox.ContactAvatar
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.theme.OmniChatColors
import com.omnichat.app.ui.theme.springClickable
import java.io.File

/**
 * Compact iOS-inspired Telegram chat navigation bar maximizing vertical message space.
 */
@Composable
fun ChatTopBar(
    conversation: ConversationItem,
    onBackClick: () -> Unit,
    onTogglePin: () -> Unit,
    onScheduleReminderClick: () -> Unit,
    onToggleArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chatTypeSubtitle = when (conversation.category) {
        ConversationCategory.PERSONAL -> "Telegram"
        ConversationCategory.GROUPS -> "Group Chat"
        ConversationCategory.WORK -> "Channel"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to chats",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                ContactAvatar(
                    initials = conversation.avatarInitials,
                    platform = conversation.platform,
                    avatarLocalPath = conversation.avatarLocalPath,
                    modifier = Modifier.size(38.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conversation.contactName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = chatTypeSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (conversation.isPinned) {
                            Text(
                                text = "• Pinned",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .springClickable(pressedScale = 0.92f, onClick = onTogglePin)
                        .clip(MaterialTheme.shapes.small)
                ) {
                    Text(
                        text = if (conversation.isPinned) "Unpin" else "Pin",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (conversation.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .springClickable(pressedScale = 0.92f, onClick = onToggleArchive)
                        .clip(MaterialTheme.shapes.small)
                ) {
                    Text(
                        text = if (conversation.isArchived) "Restore" else "Archive",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                IconButton(onClick = onScheduleReminderClick) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = "Schedule follow-up reminder",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Centered iOS-style pill header marking calendar day changes cleanly in the timeline.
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
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Grouped iOS-inspired Telegram bubble supporting smart corner chaining, media, voice playback,
 * quote replies, Sent/Read ticks, and failure retry.
 */
@Composable
fun MessageBubble(
    message: ChatMessage,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    isGroupedWithPrev: Boolean = false,
    isGroupedWithNext: Boolean = false,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    fileStates: Map<Int, TelegramFileState> = emptyMap(),
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    onPhotoClick: ((ChatMessage) -> Unit)? = null,
    onDocumentClick: ((ChatMessage) -> Unit)? = null,
    onVoiceToggle: ((ChatMessage) -> Unit)? = null,
    onRequestDownload: ((Int) -> Unit)? = null,
    onReplyClick: (() -> Unit)? = null,
    onRetryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isFailed = message.deliveryStatus == MessageDeliveryStatus.FAILED
    val alignment = if (message.isOutgoing) Alignment.CenterEnd else Alignment.CenterStart

    val containerColor = when {
        isFailed -> MaterialTheme.colorScheme.errorContainer
        message.isOutgoing -> if (isDarkTheme) OmniChatColors.OutgoingBubbleDark else OmniChatColors.OutgoingBubbleLight
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer
        message.isOutgoing -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val metaColor = when {
        isFailed -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
        message.isOutgoing -> Color.White.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val bubbleShape = if (message.isOutgoing) {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = if (isGroupedWithPrev) 7.dp else 20.dp,
            bottomStart = 20.dp,
            bottomEnd = if (isGroupedWithNext) 7.dp else 5.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (isGroupedWithPrev) 7.dp else 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isGroupedWithNext) 7.dp else 5.dp,
            bottomEnd = 20.dp
        )
    }

    val isStickerOnly = message.media?.type == MessageMediaType.STICKER && message.text.isBlank()

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 304.dp),
            shape = bubbleShape,
            color = if (isStickerOnly) Color.Transparent else containerColor,
            border = if (isFailed) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) else null
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (isStickerOnly) 4.dp else 13.dp,
                    vertical = if (isStickerOnly) 4.dp else 9.dp
                )
            ) {
                message.media?.let { media ->
                    MessageMediaContent(
                        message = message,
                        media = media,
                        textColor = textColor,
                        metaColor = metaColor,
                        fileStates = fileStates,
                        voicePlaybackState = voicePlaybackState,
                        onPhotoClick = { onPhotoClick?.invoke(message) },
                        onDocumentClick = { onDocumentClick?.invoke(message) },
                        onVoiceToggle = { onVoiceToggle?.invoke(message) },
                        onRequestDownload = { fileId -> onRequestDownload?.invoke(fileId) }
                    )
                    if (message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onReplyClick != null) {
                        Text(
                            text = "Reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.extraSmall)
                                .clickable(onClick = onReplyClick)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = if (isSaved) "Unsave message" else "Save message",
                        tint = if (isSaved) {
                            Color(0xFFFFD60A)
                        } else {
                            metaColor.copy(alpha = 0.65f)
                        },
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleSave)
                    )
                    Text(
                        text = message.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                    if (message.deliveryStatus != MessageDeliveryStatus.NONE) {
                        DeliveryStatusBadge(
                            status = message.deliveryStatus,
                            tintColor = metaColor,
                            isOutgoing = message.isOutgoing
                        )
                    }
                }
                if (isFailed) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springClickable(enabled = onRetryClick != null, pressedScale = 0.96f) {
                                onRetryClick?.invoke()
                            }
                            .clip(MaterialTheme.shapes.small),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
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
    modifier: Modifier = Modifier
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
                    text = "Replying",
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
    fileStates: Map<Int, TelegramFileState>,
    voicePlaybackState: VoicePlaybackState,
    onPhotoClick: () -> Unit,
    onDocumentClick: () -> Unit,
    onVoiceToggle: () -> Unit,
    onRequestDownload: (Int) -> Unit
) {
    val fullLive = fileStates[media.fileId]
    val previewLive = fileStates[media.previewFileId]
    val fullPath = fullLive?.takeIf { it.isCompleted }?.localPath
        ?: media.localPath?.takeIf { it.isNotBlank() && File(it).exists() }
    val previewPath = previewLive?.takeIf { it.isCompleted }?.localPath
        ?: media.previewLocalPath?.takeIf { it.isNotBlank() && File(it).exists() }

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
            val isThisActive = voicePlaybackState.activeMessageId == message.id
            val isPlaying = isThisActive && voicePlaybackState.isPlaying
            val progress = if (isThisActive) voicePlaybackState.progressFraction else 0f
            val totalSecs = if (isThisActive && voicePlaybackState.durationSecs > 0) {
                voicePlaybackState.durationSecs
            } else {
                media.durationSecs
            }
            val posSecs = if (isThisActive) voicePlaybackState.positionSecs else 0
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
                    LinearProgressIndicator(
                        progress = { if (isDownloading) (fullLive?.progress ?: 0f) else progress },
                        color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary,
                        trackColor = metaColor.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                    val timeSummary = when {
                        isDownloading -> "Downloading ${(fullLive?.progress?.times(100)?.toInt() ?: 0)}%"
                        isThisActive -> "${formatMediaDuration(posSecs)} / ${formatMediaDuration(totalSecs)}"
                        fullPath != null -> formatMediaDuration(totalSecs)
                        else -> "${formatMediaDuration(totalSecs)} • Tap to download"
                    }
                    Text(
                        text = timeSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                }
            }
        }

        MessageMediaType.DOCUMENT, MessageMediaType.VIDEO -> {
            val thumbBitmap = rememberTelegramBitmap(previewPath, maxDimPx = 480)
            val isDownloading = fullLive?.isDownloading == true && fullPath == null
            val icon = if (media.type == MessageMediaType.VIDEO) {
                Icons.Rounded.PlayArrow
            } else {
                Icons.AutoMirrored.Rounded.List
            }
            val sizeLabel = formatFileSize(media.sizeBytes)
            val statusSubtext = when {
                isDownloading -> "Downloading ${(fullLive?.progress?.times(100)?.toInt() ?: 0)}% ${if (sizeLabel.isNotEmpty()) "• $sizeLabel" else ""}"
                fullPath != null -> "${if (sizeLabel.isNotEmpty()) "$sizeLabel • " else ""}Tap to open"
                else -> "${if (sizeLabel.isNotEmpty()) "$sizeLabel • " else ""}Tap to download"
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = media.fileName ?: "Media preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp, max = 180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDocumentClick)
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable(pressedScale = 0.97f, onClick = onDocumentClick)
                        .clip(RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = if (message.isOutgoing) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        progress = { (fullLive?.progress ?: 0.1f).coerceAtLeast(0.1f) },
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (message.isOutgoing) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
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
    onDismiss: () -> Unit
) {
    val media = message.media ?: return
    val fullLive = fileStates[media.fileId]
    val previewLive = fileStates[media.previewFileId]
    val fullPath = fullLive?.takeIf { it.isCompleted }?.localPath
        ?: media.localPath?.takeIf { it.isNotBlank() && File(it).exists() }
    val previewPath = previewLive?.takeIf { it.isCompleted }?.localPath
        ?: media.previewLocalPath?.takeIf { it.isNotBlank() && File(it).exists() }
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
                    val badge = when {
                        fullPath != null -> "Full resolution • Double-tap to zoom"
                        fullLive?.isDownloading == true -> "Loading HD ${(fullLive.progress * 100).toInt()}%..."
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

/**
 * Sleek iOS-inspired capsule message bar with animated Send arrow popup.
 */
@Composable
fun MessageComposer(
    draftText: String,
    placeholderText: String,
    onDraftChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onAttachmentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canSend = draftText.trim().isNotEmpty()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .springClickable(pressedScale = 0.90f, onClick = onAttachmentClick)
                        .clip(CircleShape),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Send photo or file",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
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

                        AnimatedVisibility(
                            visible = canSend,
                            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(30.dp)
                                    .springClickable(pressedScale = 0.88f, onClick = onSendClick)
                                    .clip(CircleShape),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Send message",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentPlaceholderSheet(
    capabilities: ThreadCapabilities,
    onDismiss: () -> Unit,
    onOptionSelected: (AttachmentPlaceholderOption) -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Share Media",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column {
                    AttachmentPlaceholderOption.entries.forEachIndexed { index, option ->
                        val icon = when (option) {
                            AttachmentPlaceholderOption.IMAGE -> Icons.Rounded.Email
                            AttachmentPlaceholderOption.DOCUMENT -> Icons.AutoMirrored.Rounded.List
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOptionSelected(option) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (index < AttachmentPlaceholderOption.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 68.dp),
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Remind about $contactName",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reminder note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (mins, label) ->
                        val active = selectedMinutes == mins
                        Surface(
                            modifier = Modifier
                                .springClickable(pressedScale = 0.93f) { selectedMinutes = mins }
                                .clip(CircleShape),
                            shape = CircleShape,
                            color = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note, selectedMinutes) }) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
