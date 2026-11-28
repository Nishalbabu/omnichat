package com.omnichat.app.ui.chat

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
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.SampleInboxData
import com.omnichat.app.ui.theme.OmniChatTheme
import kotlinx.coroutines.launch

/**
 * Conversation detail screen displaying message history, local/notification mode notice,
 * message saving, follow-up reminder scheduling, composer, and attachment UI placeholders.
 */
@Composable
fun ChatScreen(
    conversation: ConversationItem?,
    messages: List<ChatMessage>,
    savedMessageIds: Set<String>,
    canQuickReply: Boolean,
    onBackClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleSaveMessage: (ChatMessage) -> Unit,
    onScheduleReminder: (note: String, delayMinutes: Int) -> Unit,
    onSendMessage: (String) -> Unit,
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

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val composerPlaceholder = if (conversation.origin == DataOriginLabel.NOTIFICATION && canQuickReply) {
        "Send quick reply via notification..."
    } else {
        "Write a local test message..."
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
            MessageComposer(
                draftText = draftText,
                placeholderText = composerPlaceholder,
                onDraftChange = { draftText = it },
                onSendClick = {
                    val textToSend = draftText.trim()
                    if (textToSend.isNotEmpty()) {
                        onSendMessage(textToSend)
                        draftText = ""
                    }
                },
                onAttachmentClick = { showAttachmentSheet = true }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LocalModeNoticeBanner(
                origin = conversation.origin,
                canQuickReply = canQuickReply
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
                    MessageBubble(
                        message = message,
                        isSaved = savedMessageIds.contains(message.id),
                        onToggleSave = { onToggleSaveMessage(message) }
                    )
                }
            }
        }
    }

    if (showAttachmentSheet) {
        AttachmentPlaceholderSheet(
            onDismiss = { showAttachmentSheet = false },
            onOptionSelected = { option ->
                showAttachmentSheet = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        "${option.title}: UI placeholder only — uploads require a connected integration."
                    )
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
        val conv = SampleInboxData.conversations.first()
        ChatScreen(
            conversation = conv,
            messages = SampleChatMessages.initialMessages.filter { it.conversationId == conv.id },
            savedMessageIds = setOf("msg_1_2"),
            canQuickReply = false,
            onBackClick = {},
            onTogglePin = {},
            onToggleArchive = {},
            onToggleSaveMessage = {},
            onScheduleReminder = { _, _ -> },
            onSendMessage = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 1000)
@Composable
private fun ChatScreenTabletPreview() {
    OmniChatTheme {
        val conv = SampleInboxData.conversations.first()
        ChatScreen(
            conversation = conv,
            messages = SampleChatMessages.initialMessages.filter { it.conversationId == conv.id },
            savedMessageIds = emptySet(),
            canQuickReply = false,
            onBackClick = {},
            onTogglePin = {},
            onToggleArchive = {},
            onToggleSaveMessage = {},
            onScheduleReminder = { _, _ -> },
            onSendMessage = {}
        )
    }
}
