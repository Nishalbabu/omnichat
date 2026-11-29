package com.omnichat.app.ui.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.omnichat.app.integration.ThreadCapabilityResolver
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.theme.OmniChatTheme
import kotlinx.coroutines.launch

/**
 * Conversation detail screen for live Telegram chats supporting history, reply quotes,
 * real photo/document attachments, Sent/Read states, reminders, and retry recovery.
 */
@Composable
fun ChatScreen(
    conversation: ConversationItem?,
    messages: List<ChatMessage>,
    savedMessageIds: Set<String>,
    onBackClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleSaveMessage: (ChatMessage) -> Unit,
    onScheduleReminder: (note: String, delayMinutes: Int) -> Unit,
    onSendMessage: (text: String, replyToMessageId: Long?) -> Unit,
    onSendAttachment: (uri: Uri, isPhoto: Boolean) -> Unit = { _, _ -> },
    onRetryFailedMessage: (ChatMessage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (conversation == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Conversation not found.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        return
    }

    var draftText by rememberSaveable { mutableStateOf("") }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var replyingToMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onSendAttachment(uri, true)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSendAttachment(uri, false)
        }
    }

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val threadCapabilities = remember(conversation.platform, conversation.origin) {
        ThreadCapabilityResolver.resolve(
            platform = conversation.platform,
            origin = conversation.origin
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ChatTopBar(
                conversation = conversation,
                onBackClick = onBackClick,
                onTogglePin = onTogglePin,
                onScheduleReminderClick = { showReminderDialog = true },
                onToggleArchive = onToggleArchive
            )
        },
        bottomBar = {
            Column {
                replyingToMessage?.let { target ->
                    ReplyQuoteBar(
                        replyMessage = target,
                        onDismiss = { replyingToMessage = null }
                    )
                }
                MessageComposer(
                    draftText = draftText,
                    placeholderText = "Message via Telegram...",
                    onDraftChange = { draftText = it },
                    onSendClick = {
                        val textToSend = draftText.trim()
                        if (textToSend.isNotEmpty()) {
                            val replyId = replyingToMessage?.let { TelegramMapper.extractMessageId(it.id) }
                            onSendMessage(textToSend, replyId)
                            draftText = ""
                            replyingToMessage = null
                        }
                    },
                    onAttachmentClick = { showAttachmentSheet = true }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LocalModeNoticeBanner(
                platform = conversation.platform,
                origin = conversation.origin
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = messages,
                    key = { it.id }
                ) { message ->
                    val canReply = TelegramMapper.extractMessageId(message.id) != null
                    MessageBubble(
                        message = message,
                        isSaved = savedMessageIds.contains(message.id),
                        onToggleSave = { onToggleSaveMessage(message) },
                        onReplyClick = if (canReply) {
                            { replyingToMessage = message }
                        } else {
                            null
                        },
                        onRetryClick = if (message.deliveryStatus == MessageDeliveryStatus.FAILED) {
                            { onRetryFailedMessage(message) }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    if (showAttachmentSheet) {
        AttachmentPlaceholderSheet(
            capabilities = threadCapabilities,
            onDismiss = { showAttachmentSheet = false },
            onOptionSelected = { option ->
                showAttachmentSheet = false
                when (option) {
                    AttachmentPlaceholderOption.IMAGE -> photoPickerLauncher.launch("image/*")
                    AttachmentPlaceholderOption.DOCUMENT -> documentPickerLauncher.launch(arrayOf("*/*"))
                }
            }
        )
    }

    if (showReminderDialog) {
        ScheduleReminderDialog(
            contactName = conversation.contactName,
            onDismiss = { showReminderDialog = false },
            onConfirm = { note, delayMinutes ->
                showReminderDialog = false
                onScheduleReminder(note, delayMinutes)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Follow-up reminder scheduled")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatScreenPhonePreview() {
    OmniChatTheme {
        val conv = ConversationItem(
            id = "tg_1",
            contactName = "Aarav Mehta",
            avatarInitials = "AM",
            lastMessage = "Build is green!",
            timestamp = "14:22",
            sortTimestampMillis = 1764319920000L,
            unreadCount = 0,
            category = ConversationCategory.PERSONAL,
            origin = DataOriginLabel.INTEGRATION
        )
        val previewMsgs = listOf(
            ChatMessage(
                id = "tg_msg_1_10",
                conversationId = "tg_1",
                text = "Hey, check the updated Telegram client!",
                timestamp = "14:20",
                sortTimestampMillis = 1L,
                isOutgoing = false
            ),
            ChatMessage(
                id = "tg_msg_1_11",
                conversationId = "tg_1",
                text = "Build is green!",
                timestamp = "14:22",
                sortTimestampMillis = 2L,
                isOutgoing = true,
                deliveryStatus = MessageDeliveryStatus.READ
            )
        )
        ChatScreen(
            conversation = conv,
            messages = previewMsgs,
            savedMessageIds = setOf("tg_msg_1_10"),
            onBackClick = {},
            onTogglePin = {},
            onToggleArchive = {},
            onToggleSaveMessage = {},
            onScheduleReminder = { _, _ -> },
            onSendMessage = { _, _ -> }
        )
    }
}
