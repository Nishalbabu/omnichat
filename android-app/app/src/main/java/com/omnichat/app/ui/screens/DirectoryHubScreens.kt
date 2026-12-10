package com.omnichat.app.ui.screens

import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.integration.telegram.CallLogItem
import com.omnichat.app.integration.telegram.StorySlideData
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.inbox.ContactAvatar
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.buildAvatarInitials
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.springClickable

/**
 * Synced Telegram Contacts directory screen with instant filtering and 1-tap DM opening.
 */
@Composable
fun ContactsScreen(
    contacts: List<ContactEntity>,
    onRefresh: () -> Unit,
    onContactClick: (ContactEntity) -> Unit,
    onBackClick: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { onRefresh() }
    val filtered = remember(contacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) contacts else contacts.filter {
            it.displayName.lowercase().contains(q) || it.handleOrIdentifier.lowercase().contains(q)
        }
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            IosPushTopBar(
                title = "Contacts",
                subtitle = "${contacts.size} synced",
                backLabel = "Chats",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 6.dp)
        ) {
            Ios18SearchField(
                query = query,
                placeholder = "Search contacts by name or @username",
                onQueryChange = { query = it }
            )
            if (filtered.isEmpty()) {
                InfoCard(
                    title = if (contacts.isEmpty()) "No Contacts Synced Yet" else "No Matches",
                    body = "Telegram contacts sync automatically when signed in.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + navBottom)
                ) {
                    item(key = "contacts_group") {
                        IosGroupedCard {
                            filtered.forEachIndexed { idx, contact ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springClickable(pressedScale = 0.985f) { onContactClick(contact) }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ContactAvatar(
                                        initials = buildAvatarInitials(contact.displayName),
                                        platform = MessagingPlatform.TELEGRAM,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = listOfNotNull(
                                            contact.handleOrIdentifier.takeIf { it.isNotBlank() },
                                            contact.notes.takeIf { it.isNotBlank() }
                                        ).joinToString(" · ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (idx < filtered.lastIndex) {
                                    SettingsDivider(startPaddingDp = 70)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class CallHistoryFilter(val label: String) {
    ALL("All"),
    MISSED("Missed")
}

/**
 * Telegram Call History log screen backed by SearchCallMessages.
 */
@Composable
fun CallsScreen(
    calls: List<CallLogItem>,
    onRefresh: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onBackClick: () -> Unit
) {
    var filter by remember { mutableStateOf(CallHistoryFilter.ALL) }
    LaunchedEffect(Unit) { onRefresh() }
    val filtered = remember(calls, filter) {
        if (filter == CallHistoryFilter.ALL) calls else calls.filter { it.isMissed }
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            IosPushTopBar(
                title = "Call History",
                subtitle = "${calls.size} calls",
                backLabel = "Chats",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Ios18SegmentedControl(
                items = CallHistoryFilter.entries,
                selectedItem = filter,
                labelOf = { it.label },
                onItemSelected = { filter = it }
            )
            if (filtered.isEmpty()) {
                InfoCard(
                    title = "No Calls Found",
                    body = "Telegram voice and video call history will appear here.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + navBottom),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.messageId }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .springClickable { onOpenConversation(item.conversationId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val tokens = LumaTheme.tokens
                                IosIconBadge(
                                    icon = Icons.Rounded.Phone,
                                    tint = if (item.isMissed) tokens.statusDestructive else tokens.statusSuccess
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.contactName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (item.isMissed) tokens.statusDestructive else MaterialTheme.colorScheme.onSurface
                                    )
                                    val dir = if (item.isOutgoing) "Outgoing" else if (item.isMissed) "Missed" else "Incoming"
                                    val kind = if (item.isVideo) "Video" else "Voice"
                                    val dur = if (item.durationSecs > 0) " · ${item.durationSecs}s" else ""
                                    Text(
                                        text = "$dir $kind$dur",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.timestampLabel,
                                    style = MaterialTheme.typography.labelMedium,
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
 * Full-screen Telegram Story viewer modal.
 */
@Composable
fun StoryViewerDialog(
    slide: StorySlideData,
    fileStates: Map<Int, TelegramFileState>,
    onOpenChat: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val livePath = slide.mediaFileId.takeIf { it > 0 }?.let { fileStates[it]?.takeIf { st -> st.isCompleted }?.localPath }
    val resolvedPath = livePath ?: slide.mediaLocalPath
    val photoBmp = if (!slide.isVideo) rememberTelegramBitmap(resolvedPath, maxDimPx = 1280) else null
    var videoError by remember(resolvedPath) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (slide.isVideo && resolvedPath != null && !videoError) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoPath(resolvedPath)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                            setOnErrorListener { _, _, _ ->
                                videoError = true
                                true
                            }
                        }
                    },
                    onRelease = { view ->
                        runCatching { view.stopPlayback() }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (slide.isVideo && videoError) {
                Text(
                    text = "Unable to play story video",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (photoBmp != null) {
                Image(
                    bitmap = photoBmp,
                    contentDescription = slide.posterTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(CircleShape),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .springClickable { onOpenChat(slide.chatId) }
                    ) {
                        Text(
                            text = slide.posterTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = slide.timestampLabel,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .springClickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close story", tint = Color.White)
                        }
                    }
                }
            }

            if (slide.caption.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Text(
                        text = slide.caption,
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)
                    )
                }
            }
        }
    }
}
