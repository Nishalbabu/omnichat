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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.integration.telegram.ChatProfileDetails
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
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
    onDismiss: () -> Unit,
    onCallClick: (isVideo: Boolean) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onOpenChat: (() -> Unit)? = null
) {
    var showInfoExpanded by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.fillMaxWidth()) {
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
                            if (profileDetails == null) {
                                Text(
                                    text = "Loading details from Telegram...",
                                    style = MaterialTheme.typography.labelSmall,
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
