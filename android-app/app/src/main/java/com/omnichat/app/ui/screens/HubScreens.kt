package com.omnichat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.PlatformTag
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun SubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(modifier = Modifier.padding(start = if (onBackClick == null) 8.dp else 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(2.dp))
                action()
            }
        }
    }
}

/**
 * Task 10.1: Searches locally stored Room messages and conversations.
 */
@Composable
fun UnifiedSearchScreen(
    results: List<MessageSearchHit>,
    onQueryChange: (String) -> Unit,
    onResultClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Unified Search",
                subtitle = "Searches only locally stored conversations & messages",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onQueryChange(it)
                },
                label = { Text("Search message text or contact") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (query.trim().isEmpty()) {
                InfoCard(
                    title = "Local Message Search",
                    body = "Type any keyword to search messages stored in OMNICHAT's local Room database (sample, local test, and permitted notification entries)."
                )
            } else if (results.isEmpty()) {
                InfoCard(
                    title = "No matching messages",
                    body = "No locally stored messages matched \"${query.trim()}\"."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(results, key = { it.messageId }) { hit ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onResultClick(hit.conversationId) },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${hit.contactName} (${hit.platformName})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = hit.timestampLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = hit.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Source: ${hit.originName}",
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
 * Task 10.2: Displays bookmarked/saved messages stored in Room.
 */
@Composable
fun SavedMessagesScreen(
    savedMessages: List<SavedMessageEntity>,
    onOpenConversation: (String) -> Unit,
    onUnsave: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Saved Messages",
            subtitle = "${savedMessages.size} bookmarked locally"
        )

        if (savedMessages.isEmpty()) {
            InfoCard(
                title = "No saved messages yet",
                body = "Open any conversation and tap the star icon inside a message bubble to save it here for quick reference.",
                modifier = Modifier.padding(20.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(savedMessages, key = { it.messageId }) { saved ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onOpenConversation(saved.conversationId) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${saved.contactName} • ${saved.platformName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = saved.messageText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onUnsave(saved.messageId) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Remove saved message",
                                    tint = MaterialTheme.colorScheme.secondary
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
 * Task 10.3: Displays follow-up reminders with completion toggle and deletion.
 */
@Composable
fun RemindersScreen(
    reminders: List<FollowUpReminderEntity>,
    onToggleComplete: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenConversation: (String) -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Follow-Up Reminders",
            subtitle = "${reminders.count { !it.isCompleted }} active"
        )

        if (reminders.isEmpty()) {
            InfoCard(
                title = "No reminders scheduled",
                body = "Open any conversation and tap the calendar icon in the top bar to schedule a local follow-up reminder.",
                modifier = Modifier.padding(20.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reminders, key = { it.id }) { reminder ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onOpenConversation(reminder.conversationId) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = reminder.isCompleted,
                                onCheckedChange = { onToggleComplete(reminder.id, it) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reminder.contactName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = reminder.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DateRange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = formatter.format(Date(reminder.dueAtMillis)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteReminder(reminder.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete reminder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
 * Task 10.4: Archived conversations screen with one-tap Restore.
 */
@Composable
fun ArchivedChatsScreen(
    archivedConversations: List<ConversationItem>,
    onRestore: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Archived Conversations",
                subtitle = "${archivedConversations.size} archived",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        if (archivedConversations.isEmpty()) {
            InfoCard(
                title = "No archived conversations",
                body = "Archive any conversation from its chat header to keep your main inbox focused.",
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(20.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(archivedConversations, key = { it.id }) { conv ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onOpenConversation(conv.id) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.contactName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onRestore(conv.id) }) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tasks 6.1–6.2: Explains Android Notification Access clearly and opens OS Settings on consent.
 */
@Composable
fun NotificationAccessScreen(
    isAccessEnabled: Boolean,
    onOpenSystemSettings: () -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Notification Access",
                subtitle = if (isAccessEnabled) "Enabled by user" else "Disabled (consent required)",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InfoCard(
                    title = if (isAccessEnabled) "Notification Access is Active" else "Enable Notification Access",
                    body = "With your explicit permission in Android Settings, OMNICHAT reads incoming notifications from supported messaging apps (Telegram, WhatsApp, Instagram, Messenger, Discord, Slack) and displays them locally."
                ) {
                    Button(onClick = onOpenSystemSettings) {
                        Icon(
                            imageVector = if (isAccessEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(if (isAccessEnabled) "Manage in Android Settings" else "Open Android Notification Settings")
                    }
                }
            }
            item {
                InfoCard(
                    title = "Important Technical & Privacy Limits",
                    body = "• OMNICHAT only sees live notifications posted after you enable access.\n• Notification Access never reads old chat history or other apps' private databases.\n• Quick replies (RemoteInput) work only when the source app attaches a reply action to its notification.\n• All captured notification snippets stay in your local Room database."
                )
            }
        }
    }
}

/**
 * Tasks 8.5, 9.6, 10.6: Honest platform capability and configured account overview.
 */
@Composable
fun PlatformCapabilitiesScreen(
    accounts: List<PlatformAccountEntity>,
    onBackClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Connected Accounts & Capabilities",
                subtitle = "Official policy & API status per platform",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(PlatformCapabilityCatalog.all, key = { it.platform.name }) { info ->
                val account = accounts.firstOrNull { it.platformName == info.platform.name }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformTag(platform = info.platform)
                            Text(
                                text = account?.status ?: "Not configured",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = info.tier.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = info.policyAndTechnicalSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Docs: ${info.officialDocsHint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tasks 10.7, 11.2, 11.4: Appearance, Security (Android Keystore), and Privacy Controls.
 */
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    isKeystoreReady: Boolean,
    isNotificationAccessEnabled: Boolean,
    archivedCount: Int,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenCapabilities: () -> Unit,
    onOpenArchived: () -> Unit,
    onClearNotifications: () -> Unit,
    onRestoreSamples: () -> Unit,
    onEraseAllData: () -> Unit
) {
    var confirmEraseDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Settings & Privacy",
            subtitle = "Local-first storage & appearance"
        )

        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dark Charcoal Theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Switch between OMNICHAT dark and light surfaces",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = onToggleDarkTheme
                        )
                    }
                }
            }

            item {
                InfoCard(
                    title = "Integrations & Inbox Tools",
                    body = "Manage Notification Access (${if (isNotificationAccessEnabled) "Enabled" else "Off"}), review official platform API capabilities, or open your $archivedCount archived conversation(s)."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenNotificationAccess,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Notification Access Settings")
                        }
                        OutlinedButton(
                            onClick = onOpenCapabilities,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Connected Accounts & Platform Capabilities")
                        }
                        OutlinedButton(
                            onClick = onOpenArchived,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Archived Conversations ($archivedCount)")
                        }
                    }
                }
            }

            item {
                InfoCard(
                    title = "Security & Privacy Controls",
                    body = "Android Keystore AES-256-GCM: ${if (isKeystoreReady) "Available" else "Unavailable on host/JVM"}.\nAll data stays in local Room SQLite with cloud auto-backup disabled (allowBackup=false)."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "No analytics, no AI processing, no hardcoded secrets.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onClearNotifications,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear Captured Notification Logs")
                        }
                        OutlinedButton(
                            onClick = onRestoreSamples,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Restore Sample Conversations")
                        }
                        OutlinedButton(
                            onClick = { confirmEraseDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Erase All Local OMNICHAT Data", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (confirmEraseDialog) {
        AlertDialog(
            onDismissRequest = { confirmEraseDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Erase all local data?") },
            text = {
                Text("This permanently deletes all local conversations, messages, saved bookmarks, reminders, and captured notification logs from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmEraseDialog = false
                        onEraseAllData()
                    }
                ) {
                    Text("Erase", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEraseDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
