package com.omnichat.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.notifications.NotificationReplyRegistry
import com.omnichat.app.notifications.NotificationReplyResult
import com.omnichat.app.notifications.ReminderScheduler
import com.omnichat.app.security.KeystoreCryptoManager
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.InboxFilter
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.computeFilterCounts
import com.omnichat.app.ui.inbox.filterAndSortConversations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OmniChatUiState(
    val conversations: List<ConversationItem> = emptyList(),
    val archivedConversations: List<ConversationItem> = emptyList(),
    val contacts: List<ContactEntity> = emptyList(),
    val platformAccounts: List<PlatformAccountEntity> = emptyList(),
    val savedMessages: List<SavedMessageEntity> = emptyList(),
    val savedMessageIds: Set<String> = emptySet(),
    val reminders: List<FollowUpReminderEntity> = emptyList(),
    val quickReplyKeys: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedFilter: InboxFilter = InboxFilter.ALL,
    val selectedPlatform: MessagingPlatform? = null,
    val isDarkTheme: Boolean = true,
    val isKeystoreReady: Boolean = false
) {
    val filterCounts: Map<InboxFilter, Int>
        get() = computeFilterCounts(conversations)

    val visibleConversations: List<ConversationItem>
        get() = filterAndSortConversations(
            conversations = conversations,
            selectedFilter = selectedFilter,
            searchQuery = searchQuery,
            platformFilter = selectedPlatform
        )

    val totalUnread: Int
        get() = conversations.sumOf { it.unreadCount }
}

private data class QueryControls(
    val searchQuery: String = "",
    val selectedFilter: InboxFilter = InboxFilter.ALL,
    val selectedPlatform: MessagingPlatform? = null
)

private data class DataBundle(
    val active: List<com.omnichat.app.data.local.entity.ConversationEntity>,
    val archived: List<com.omnichat.app.data.local.entity.ConversationEntity>,
    val savedList: List<SavedMessageEntity>,
    val savedIds: Set<String>,
    val reminders: List<FollowUpReminderEntity>
)

private data class MetaBundle(
    val contacts: List<ContactEntity>,
    val accounts: List<PlatformAccountEntity>,
    val darkTheme: Boolean,
    val replyKeys: Set<String>,
    val controls: QueryControls
)

/**
 * Room-backed ViewModel coordinating Inbox, Chat, Unified Search, Saved Messages,
 * Follow-up Reminders, Notification Quick Replies, and Settings (Milestones 05–11).
 */
class OmniChatViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = OmniChatRepository.getInstance(appContext)
    private val keystoreCrypto = KeystoreCryptoManager()

    private val queryControls = MutableStateFlow(QueryControls())
    private val keystoreReadyFlow = MutableStateFlow(false)

    private val _unifiedSearchResults = MutableStateFlow<List<MessageSearchHit>>(emptyList())
    val unifiedSearchResults: StateFlow<List<MessageSearchHit>> = _unifiedSearchResults

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner

    private val dataBundle = combine(
        repository.observeActiveConversations(),
        repository.observeArchivedConversations(),
        repository.observeSavedMessages(),
        repository.observeSavedMessageIds(),
        repository.observeReminders()
    ) { active, archived, savedList, savedIds, reminders ->
        DataBundle(active, archived, savedList, savedIds, reminders)
    }

    private val metaBundle = combine(
        repository.observeContacts(),
        repository.observePlatformAccounts(),
        repository.isDarkTheme,
        NotificationReplyRegistry.quickReplyAvailableKeys,
        queryControls
    ) { contacts, accounts, darkTheme, replyKeys, controls ->
        MetaBundle(contacts, accounts, darkTheme, replyKeys, controls)
    }

    val uiState: StateFlow<OmniChatUiState> = combine(
        dataBundle,
        metaBundle,
        keystoreReadyFlow
    ) { data, meta, keystoreReady ->
        OmniChatUiState(
            conversations = data.active.map { it.toUiModel().copy(isArchived = false) },
            archivedConversations = data.archived.map { it.toUiModel().copy(isArchived = true) },
            contacts = meta.contacts,
            platformAccounts = meta.accounts,
            savedMessages = data.savedList,
            savedMessageIds = data.savedIds,
            reminders = data.reminders,
            quickReplyKeys = meta.replyKeys,
            searchQuery = meta.controls.searchQuery,
            selectedFilter = meta.controls.selectedFilter,
            selectedPlatform = meta.controls.selectedPlatform,
            isDarkTheme = meta.darkTheme,
            isKeystoreReady = keystoreReady
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OmniChatUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureInitialSeed()
            keystoreReadyFlow.value = keystoreCrypto.isKeystoreReady()
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(conversationId)

    fun onSearchQueryChange(query: String) {
        queryControls.value = queryControls.value.copy(searchQuery = query)
    }

    fun onFilterSelected(filter: InboxFilter) {
        queryControls.value = queryControls.value.copy(selectedFilter = filter)
    }

    fun onPlatformFilterSelected(platform: MessagingPlatform?) {
        queryControls.value = queryControls.value.copy(selectedPlatform = platform)
    }

    fun togglePin(conversationId: String) {
        viewModelScope.launch {
            repository.togglePin(conversationId)
        }
    }

    fun setArchived(conversationId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(conversationId, archived)
            _statusBanner.value = if (archived) "Conversation archived" else "Conversation restored to inbox"
        }
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch {
            repository.markConversationRead(conversationId)
        }
    }

    fun sendMessage(conversation: ConversationItem, rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            val notifKey = conversation.notificationKey
            if (conversation.origin == DataOriginLabel.NOTIFICATION &&
                NotificationReplyRegistry.canQuickReply(notifKey) &&
                notifKey != null
            ) {
                when (val result = NotificationReplyRegistry.sendQuickReply(appContext, notifKey, trimmed)) {
                    NotificationReplyResult.Sent -> {
                        repository.sendLocalMessage(
                            conversationId = conversation.id,
                            rawText = trimmed,
                            origin = DataOriginLabel.NOTIFICATION
                        )
                        _statusBanner.value = "Quick reply sent via Android notification action"
                    }
                    NotificationReplyResult.Unsupported -> {
                        repository.sendLocalMessage(conversation.id, trimmed, DataOriginLabel.LOCAL_TEST)
                        _statusBanner.value = "Saved locally — notification reply action unavailable"
                    }
                    is NotificationReplyResult.Failed -> {
                        _statusBanner.value = result.reason
                    }
                }
            } else {
                repository.sendLocalMessage(
                    conversationId = conversation.id,
                    rawText = trimmed,
                    origin = DataOriginLabel.LOCAL_TEST
                )
            }
        }
    }

    fun toggleSavedMessage(message: ChatMessage, conversation: ConversationItem) {
        viewModelScope.launch {
            val currentlySaved = uiState.value.savedMessageIds.contains(message.id)
            repository.toggleSavedMessage(message, conversation, currentlySaved)
            _statusBanner.value = if (currentlySaved) "Removed from Saved Messages" else "Saved message locally"
        }
    }

    fun unsaveMessage(messageId: String) {
        viewModelScope.launch {
            val dummyConv = ConversationItem(
                id = "", contactName = "", avatarInitials = "", lastMessage = "",
                timestamp = "", sortTimestampMillis = 0L, unreadCount = 0,
                platform = MessagingPlatform.TELEGRAM, category = com.omnichat.app.ui.inbox.ConversationCategory.PERSONAL
            )
            val dummyMsg = ChatMessage(
                id = messageId, conversationId = "", text = "", timestamp = "",
                sortTimestampMillis = 0L, isOutgoing = false, origin = DataOriginLabel.SAMPLE
            )
            repository.toggleSavedMessage(dummyMsg, dummyConv, isCurrentlySaved = true)
        }
    }

    fun scheduleReminder(conversationId: String, contactName: String, note: String, delayMinutes: Int) {
        viewModelScope.launch {
            val dueAt = System.currentTimeMillis() + delayMinutes * 60_000L
            val reminder = repository.addReminder(conversationId, contactName, note, dueAt)
            ReminderScheduler.scheduleReminder(appContext, reminder)
            _statusBanner.value = "Reminder scheduled in $delayMinutes min"
        }
    }

    fun toggleReminderCompleted(id: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleReminderCompleted(id, completed)
            if (completed) ReminderScheduler.cancelReminder(appContext, id)
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(appContext, id)
            repository.deleteReminder(id)
        }
    }

    fun runUnifiedSearch(query: String) {
        viewModelScope.launch {
            _unifiedSearchResults.value = repository.searchMessages(query)
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        repository.setDarkTheme(enabled)
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            repository.clearNotificationHistory()
            NotificationReplyRegistry.clearAll()
            _statusBanner.value = "Captured notification history cleared"
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            NotificationReplyRegistry.clearAll()
            _statusBanner.value = "All local OMNICHAT data deleted"
        }
    }

    fun restoreSampleData() {
        viewModelScope.launch {
            repository.restoreSampleData()
            _statusBanner.value = "Sample conversations restored"
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }
}
