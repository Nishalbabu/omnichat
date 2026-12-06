package com.omnichat.app.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.integration.telegram.ChatMemberItem
import com.omnichat.app.integration.telegram.ChatProfileDetails
import com.omnichat.app.integration.telegram.ForumTopicItem
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.inbox.ContactAvatar
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.buildAvatarInitials
import com.omnichat.app.ui.theme.springClickable

/**
 * Enlarged high-quality profile photo modal supporting Personal (Call, Video Call, Info)
 * and Group/Channel (Info, Mute, Open) actions in iOS 18 style.
 */
@Composable
fun ProfileAvatarPreviewDialog(
    conversation: ConversationItem,
    profileDetails: ChatProfileDetails?,
    fileStates: Map<Int, TelegramFileState>,
    sharedMessages: List<ChatMessage> = emptyList(),
    groupMembers: List<ChatMemberItem> = emptyList(),
    forumTopics: List<ForumTopicItem> = emptyList(),
    onJoinOrLeave: (() -> Unit)? = null,
    onOpenSharedItem: ((ChatMessage) -> Unit)? = null,
    onDismiss: () -> Unit,
    onCallClick: (isVideo: Boolean) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onOpenChat: (() -> Unit)? = null
) {
    var showInfoExpanded by remember { mutableStateOf(false) }
    var activeVaultTab by remember { mutableStateOf(0) } // 0=Media, 1=Files, 2=Links
    val uriHandler = LocalUriHandler.current

    val bigFileId = profileDetails?.bigPhotoFileId ?: 0
    val liveBigPath = if (bigFileId > 0) {
        fileStates[bigFileId]?.takeIf { it.isCompleted }?.localPath
    } else null
    val isLoadingHd = bigFileId > 0 && fileStates[bigFileId]?.isDownloading == true && liveBigPath == null
    val bestPath = liveBigPath
        ?: profileDetails?.bigPhotoLocalPath?.takeIf { it.isNotBlank() }
        ?: profileDetails?.smallPhotoPath?.takeIf { it.isNotBlank() }
        ?: conversation.avatarLocalPath

    val hdBitmap = rememberTelegramBitmap(bestPath, maxDimPx = 1280)
    val isPersonal = (profileDetails?.category ?: conversation.category) == ConversationCategory.PERSONAL
    val categoryLabel = when (profileDetails?.category ?: conversation.category) {
        ConversationCategory.PERSONAL -> "Personal Chat"
        ConversationCategory.GROUPS -> "Group"
        ConversationCategory.WORK -> "Channel"
    }
    val subtitleText = profileDetails?.subtitle?.takeIf { it.isNotBlank() }
        ?: if (profileDetails?.memberCount != null && profileDetails.memberCount > 0) {
            "${profileDetails.memberCount} members • $categoryLabel"
        } else {
            categoryLabel
        }
    val isMuted = profileDetails?.isMuted == true

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Enlarged HD Profile Photo Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hdBitmap != null) {
                            Image(
                                bitmap = hdBitmap,
                                contentDescription = conversation.contactName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = conversation.avatarInitials,
                                fontSize = 68.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        // Subtle bottom scrim for readable name overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                    )
                                )
                        )

                        // Close button top-right
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .size(34.dp)
                                .springClickable(pressedScale = 0.9f, onClick = onDismiss)
                                .clip(CircleShape),
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (isLoadingHd) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "HD",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = profileDetails?.title ?: conversation.contactName,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Action Pills Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isPersonal) {
                            ProfileActionPill(
                                label = "Call",
                                modifier = Modifier.weight(1f),
                                iconContent = { tint ->
                                    Icon(
                                        imageVector = Icons.Rounded.Phone,
                                        contentDescription = "Audio Call",
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = { onCallClick(false) }
                            )
                            ProfileActionPill(
                                label = "Video",
                                modifier = Modifier.weight(1f),
                                iconContent = { tint ->
                                    IosVideoCameraIcon(tint = tint, size = 20.dp)
                                },
                                onClick = { onCallClick(true) }
                            )
                        } else {
                            ProfileActionPill(
                                label = if (isMuted) "Unmute" else "Mute",
                                modifier = Modifier.weight(1f),
                                isActive = isMuted,
                                iconContent = { tint ->
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Toggle mute",
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = { onToggleMute(!isMuted) }
                            )
                            if (onJoinOrLeave != null && profileDetails != null) {
                                val joined = profileDetails.isJoinedMember
                                ProfileActionPill(
                                    label = if (joined) "Leave" else "Join",
                                    modifier = Modifier.weight(1f),
                                    isActive = !joined,
                                    iconContent = { tint ->
                                        Icon(
                                            imageVector = if (joined) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = if (joined) "Joined" else "Join",
                                            tint = tint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = onJoinOrLeave
                                )
                            }
                            if (onOpenChat != null) {
                                ProfileActionPill(
                                    label = "Open",
                                    modifier = Modifier.weight(1f),
                                    iconContent = { tint ->
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = "Open chat",
                                            tint = tint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        onDismiss()
                                        onOpenChat()
                                    }
                                )
                            }
                        }

                        ProfileActionPill(
                            label = "Info",
                            modifier = Modifier.weight(1f),
                            isActive = showInfoExpanded,
                            iconContent = { tint ->
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Info",
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { showInfoExpanded = !showInfoExpanded }
                        )
                    }

                    // Expandable Chat / Group / Channel Info section
                    AnimatedVisibility(
                        visible = showInfoExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                            ProfileInfoField("Type", categoryLabel)
                            profileDetails?.username?.takeIf { it.isNotBlank() }?.let { uname ->
                                ProfileInfoField("Username", "@$uname")
                            }
                            profileDetails?.phoneNumber?.takeIf { it.isNotBlank() }?.let { phone ->
                                ProfileInfoField("Phone", "+$phone")
                            }
                            profileDetails?.memberCount?.takeIf { it > 0 }?.let { members ->
                                ProfileInfoField("Members", members.toString())
                            }
                            ProfileInfoField(
                                label = "Notifications",
                                value = if (isMuted) "Muted" else "Enabled"
                            )
                            profileDetails?.bioOrDescription?.takeIf { it.isNotBlank() }?.let { bio ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isPersonal) "Bio" else "Description",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            profileDetails?.messageAutoDeleteTime?.takeIf { it > 0 }?.let { secs ->
                                val label = when {
                                    secs >= 2592000 -> "${secs / 2592000} mo"
                                    secs >= 86400 -> "${secs / 86400} d"
                                    secs >= 3600 -> "${secs / 3600} h"
                                    else -> "${secs}s"
                                }
                                ProfileInfoField("Auto-Delete", "Every $label")
                            }
                            if (profileDetails == null) {
                                Text(
                                    text = "Loading details from Telegram...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (sharedMessages.isNotEmpty() || groupMembers.isNotEmpty() || forumTopics.isNotEmpty()) {
                                val sharedMedia = remember(sharedMessages) {
                                    sharedMessages.filter {
                                        it.media?.type == MessageMediaType.PHOTO || it.media?.type == MessageMediaType.VIDEO
                                    }.asReversed().take(12)
                                }
                                val sharedFiles = remember(sharedMessages) {
                                    sharedMessages.filter {
                                        it.media?.type == MessageMediaType.DOCUMENT || it.media?.type == MessageMediaType.AUDIO
                                    }.asReversed().take(10)
                                }
                                val sharedLinks = remember(sharedMessages) {
                                    val linkRegex = Regex("(https?://[^\\s<>()]+|www\\.[^\\s<>()]+|t\\.me/[A-Za-z0-9_/+]+)")
                                    sharedMessages.asReversed().flatMap { msg ->
                                        linkRegex.findAll(msg.text).map { m ->
                                            val raw = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')')
                                            val url = if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
                                            raw to url
                                        }.toList()
                                    }.distinctBy { it.second }.take(12)
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = "SHARED VAULT",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.6.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    buildList {
                                        add(0 to "Media (${sharedMedia.size})")
                                        add(1 to "Files (${sharedFiles.size})")
                                        add(2 to "Links (${sharedLinks.size})")
                                        if (groupMembers.isNotEmpty()) {
                                            add(3 to "Members (${groupMembers.size})")
                                        }
                                        if (forumTopics.isNotEmpty()) {
                                            add(4 to "Topics (${forumTopics.size})")
                                        }
                                    }.forEach { (idx, label) ->
                                        val selected = activeVaultTab == idx
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.clickable { activeVaultTab = idx }
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 10.dp)
                                            )
                                        }
                                    }
                                }

                                when (activeVaultTab) {
                                    0 -> {
                                        if (sharedMedia.isEmpty()) {
                                            Text("No cached photos/videos yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                sharedMedia.forEach { m ->
                                                    val path = m.media?.previewLocalPath ?: m.media?.localPath
                                                    val bmp = rememberTelegramBitmap(path, maxDimPx = 220)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                                            .clickable { onOpenSharedItem?.invoke(m) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (bmp != null) {
                                                            Image(
                                                                bitmap = bmp,
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        } else {
                                                            Text(
                                                                text = if (m.media?.type == MessageMediaType.VIDEO) "VID" else "IMG",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    1 -> {
                                        if (sharedFiles.isEmpty()) {
                                            Text("No cached files yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            sharedFiles.forEach { f ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onOpenSharedItem?.invoke(f) }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = f.media?.fileName ?: "File",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = formatFileSize(f.media?.sizeBytes ?: 0L),
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        if (sharedLinks.isEmpty()) {
                                            Text("No shared links found.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            sharedLinks.forEach { (display, url) ->
                                                Text(
                                                    text = display,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { runCatching { uriHandler.openUri(url) } }
                                                        .padding(vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    3 -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            groupMembers.forEach { member ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    ContactAvatar(
                                                        initials = member.avatarInitials,
                                                        platform = MessagingPlatform.TELEGRAM,
                                                        avatarLocalPath = member.avatarLocalPath,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = member.displayName,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (member.roleLabel.isNotBlank()) {
                                                            Text(
                                                                text = member.roleLabel,
                                                                fontSize = 10.5.sp,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    else -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            forumTopics.forEach { topic ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = (if (topic.isPinned) "📌 " else "# ") + topic.name,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (topic.lastMessagePreview.isNotBlank()) {
                                                                Text(
                                                                    text = topic.lastMessagePreview,
                                                                    fontSize = 11.sp,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        if (topic.unreadCount > 0) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = MaterialTheme.colorScheme.primary
                                                            ) {
                                                                Text(
                                                                    text = topic.unreadCount.toString(),
                                                                    fontSize = 10.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.White,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActionPill(
    label: String,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
    iconContent: @Composable (Color) -> Unit,
    onClick: () -> Unit
) {
    val bg = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f)
    }
    val fg = if (isActive) Color.White else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .springClickable(pressedScale = 0.94f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            iconContent(fg)
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileInfoField(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IosVideoCameraIcon(
    tint: Color,
    size: Dp = 20.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Camera body rounded rectangle
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.24f),
            size = Size(w * 0.56f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        // Camera lens trapezoid/triangle on the right
        val lens = Path().apply {
            moveTo(w * 0.67f, h * 0.40f)
            lineTo(w * 0.92f, h * 0.26f)
            lineTo(w * 0.92f, h * 0.74f)
            lineTo(w * 0.67f, h * 0.60f)
            close()
        }
        drawPath(path = lens, color = tint)
    }
}
