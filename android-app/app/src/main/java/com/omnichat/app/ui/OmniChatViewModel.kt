package com.omnichat.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnichat.app.LumaApplication
import com.omnichat.app.notifications.LumaLiveSyncService
import com.omnichat.app.data.local.dao.DownloadableMediaHit
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.data.preferences.InboxSwipeAction
import com.omnichat.app.data.preferences.LumaAccent
import com.omnichat.app.data.preferences.LumaAvatarShape
import com.omnichat.app.data.preferences.LumaBubbleFill
import com.omnichat.app.data.preferences.LumaBubbleStyle
import com.omnichat.app.data.preferences.LumaChatHeaderStyle
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.data.preferences.LumaCornerStyle
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaFocusSpace
import com.omnichat.app.data.preferences.LumaFontFamily
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.data.preferences.LumaTabBarStyle
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.data.preferences.LumaThemePreset
import com.omnichat.app.data.preferences.LumaTimestampStyle
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.data.preferences.PasscodeVerifyOutcome
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.integration.telegram.ActiveStoryChatItem
import com.omnichat.app.integration.telegram.CallLogItem
import com.omnichat.app.integration.telegram.ChatMemberItem
import com.omnichat.app.integration.telegram.ChatProfileDetails
import com.omnichat.app.integration.telegram.DownloadedDeviceFile
import com.omnichat.app.integration.telegram.ForumTopicItem
import com.omnichat.app.integration.telegram.GifChoiceItem
import com.omnichat.app.integration.telegram.MessageViewerItem
import com.omnichat.app.integration.telegram.MyTelegramProfile
import com.omnichat.app.integration.telegram.NewChatSearchResult
import com.omnichat.app.integration.telegram.StickerPackItem
import com.omnichat.app.integration.telegram.StorySlideData
import com.omnichat.app.integration.telegram.TelegramChatFolder
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.TelegramIntegrationManager
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.integration.telegram.TelegramMediaDecoder
import com.omnichat.app.integration.telegram.TelegramStorageSummary
import com.omnichat.app.integration.telegram.TelegramUiState
import com.omnichat.app.integration.telegram.TelegramVoicePlayer
import com.omnichat.app.integration.telegram.VoicePlaybackState
import com.omnichat.app.integration.telegram.deleteDeviceDownload
import com.omnichat.app.integration.telegram.doesDeviceDownloadExist
import com.omnichat.app.integration.telegram.loadDeviceTelegramDownloads
import com.omnichat.app.integration.telegram.openDeviceDownloadWithSystemApp
import com.omnichat.app.integration.telegram.openTelegramFileWithSystemApp
import com.omnichat.app.integration.telegram.saveFileToPublicTelegramDownloads
import com.omnichat.app.messaging.LocalPreviewTransport
import com.omnichat.app.messaging.OutgoingMessageRouter
import com.omnichat.app.messaging.RoomOutgoingMessageStore
import com.omnichat.app.messaging.TelegramMessageTransport
import com.omnichat.app.notifications.LumaNotificationCenter
import com.omnichat.app.notifications.ReminderScheduler
import com.omnichat.app.security.KeystoreCryptoManager
import com.omnichat.app.ui.chat.ChatDisplayRow
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.inbox.CatchUpBriefing
import com.omnichat.app.ui.inbox.CatchUpEngine
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.InboxFilter
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.computeFilterCounts
import com.omnichat.app.ui.inbox.filterAndSortConversations
import com.omnichat.app.ui.inbox.filterConversationsBySpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class OmniChatUiState(
    val hasLoadedInitialData: Boolean = false,
    val conversations: List<ConversationItem> = emptyList(),
    val archivedConversations: List<ConversationItem> = emptyList(),
    val visibleConversations: List<ConversationItem> = emptyList(),
    val groupsAndChannelsConversations: List<ConversationItem> = emptyList(),
    val filterCounts: Map<InboxFilter, Int> = emptyMap(),
    val totalUnread: Int = 0,
    val groupsAndChannelsUnread: Int = 0,
    val contacts: List<ContactEntity> = emptyList(),
    val platformAccounts: List<PlatformAccountEntity> = emptyList(),
    val savedMessages: List<SavedMessageEntity> = emptyList(),
    val savedMessageIds: Set<String> = emptySet(),
    val reminders: List<FollowUpReminderEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: InboxFilter = InboxFilter.ALL,
    val activeFolderId: Int? = null,
    val customization: LumaCustomization = LumaCustomization(),
    val isDarkTheme: Boolean = true,
    val isKeystoreReady: Boolean = false
)

private data class QueryControls(
    val searchQuery: String = "",
    val selectedFilter: InboxFilter = InboxFilter.ALL,
    val activeFolderId: Int? = null
)

private data class DataBundle(
    val active: List<com.omnichat.app.data.local.entity.ConversationEntity>,
    val archived: List<com.omnichat.app.data.local.entity.ConversationEntity>,
    val savedList: List<SavedMessageEntity>,
    val savedIds: Set<String>,
    val reminders: List<FollowUpReminderEntity>
)

private data class MetaBundle(
    val accounts: List<PlatformAccountEntity>,
    val customization: LumaCustomization,
    val controls: QueryControls,
    val timeFormatVersion: Int
)

private sealed interface PendingFileAction {
    data class OpenDocument(val fileName: String?, val mimeType: String?) : PendingFileAction
    data class PlayVoice(val messageId: String, val durationSecs: Int) : PendingFileAction
    data class SaveToTelegramFolder(
        val fileName: String?,
        val mimeType: String?,
        val notifyUser: Boolean = true
    ) : PendingFileAction
}

/**
 * Central state coordinator for the Telegram TDLib client, Room local cache,
 * prioritized file downloads, inline voice playback, reminders, and Settings.
 */
class OmniChatViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = OmniChatRepository.getInstance(appContext)
    private val keystoreCrypto = KeystoreCryptoManager()
    private val telegramManager = TelegramIntegrationManager.getInstance(appContext, repository)
    private val voicePlayer = TelegramVoicePlayer()

    private val pendingFileActions = ConcurrentHashMap<Int, PendingFileAction>()
    private val savedDownloadsPrefs by lazy(LazyThreadSafetyMode.NONE) {
        appContext.getSharedPreferences("luma_saved_downloads", Context.MODE_PRIVATE)
    }

    private val outgoingMessageRouter = OutgoingMessageRouter(
        store = RoomOutgoingMessageStore(appContext, repository),
        transports = listOf(
            TelegramMessageTransport(
                sendTextViaTdLib = { tdChatId, text, replyToId ->
                    telegramManager.sendTelegramMessage(tdChatId, text, replyToId)
                },
                sendAttachmentViaTdLib = { tdChatId, localPath, isPhoto, caption ->
                    telegramManager.sendTelegramAttachment(tdChatId, localPath, isPhoto, caption)
                }
            ),
            LocalPreviewTransport()
        )
    )

    val telegramState: StateFlow<TelegramUiState> = telegramManager.state
    val fileStates: StateFlow<Map<Int, TelegramFileState>> = telegramManager.fileStates
    val voicePlaybackState: StateFlow<VoicePlaybackState> = voicePlayer.state
    val loadingHistoryChatIds: StateFlow<Set<Long>> = telegramManager.loadingHistoryChatIds

    private val queryControls = MutableStateFlow(QueryControls())
    private val keystoreReadyFlow = MutableStateFlow(false)

    private val _unifiedSearchResults = MutableStateFlow<List<MessageSearchHit>>(emptyList())
    val unifiedSearchResults: StateFlow<List<MessageSearchHit>> = _unifiedSearchResults

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner

    private val _savedDownloadFileIds = MutableStateFlow<Set<Int>>(emptySet())
    val savedDownloadFileIds: StateFlow<Set<Int>> = _savedDownloadFileIds

    private val _deviceDownloads = MutableStateFlow<List<DownloadedDeviceFile>>(emptyList())
    val deviceDownloads: StateFlow<List<DownloadedDeviceFile>> = _deviceDownloads

    private val _activeProfilePreview = MutableStateFlow<ConversationItem?>(null)
    val activeProfilePreview: StateFlow<ConversationItem?> = _activeProfilePreview

    private val _activeProfileDetails = MutableStateFlow<ChatProfileDetails?>(null)
    val activeProfileDetails: StateFlow<ChatProfileDetails?> = _activeProfileDetails

    private val _profileBusy = MutableStateFlow(false)
    val profileBusy: StateFlow<Boolean> = _profileBusy

    private val _profileFeedback = MutableStateFlow<String?>(null)
    val profileFeedback: StateFlow<String?> = _profileFeedback

    val myTelegramProfile: StateFlow<MyTelegramProfile?> = telegramManager.myProfile

    val chatActionLabels: StateFlow<Map<Long, String>> = telegramManager.chatActionLabels
    val chatPresenceLabels: StateFlow<Map<Long, String>> = telegramManager.chatPresenceLabels
    val pinnedMessagesByChat: StateFlow<Map<Long, Pair<Long, String>>> = telegramManager.pinnedMessagesByChat
    val appLockEnabled: StateFlow<Boolean> = repository.appLockEnabled
    val decoyPasscodeEnabled: StateFlow<Boolean> = repository.decoyPasscodeEnabled
    val biometricUnlockEnabled: StateFlow<Boolean> = repository.biometricUnlockEnabled
    val chatFolders: StateFlow<List<TelegramChatFolder>> = telegramManager.chatFolders

    private val _isDecoySession = MutableStateFlow(false)
    val isDecoySession: StateFlow<Boolean> = _isDecoySession

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked

    val vaultConversations: StateFlow<List<ConversationItem>> = combine(
        repository.observeVaultConversations(),
        _isDecoySession,
        LumaTimeFormatter.versionFlow
    ) { list, isDecoy, _ ->
        if (isDecoy) emptyList() else list.map { it.toUiModel() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _catchUpBriefing = MutableStateFlow<CatchUpBriefing?>(null)
    val catchUpBriefing: StateFlow<CatchUpBriefing?> = _catchUpBriefing

    private val _groupMembers = MutableStateFlow<List<ChatMemberItem>>(emptyList())
    val groupMembers: StateFlow<List<ChatMemberItem>> = _groupMembers

    private val _forumTopics = MutableStateFlow<List<ForumTopicItem>>(emptyList())
    val forumTopics: StateFlow<List<ForumTopicItem>> = _forumTopics

    private val _storageSummary = MutableStateFlow<TelegramStorageSummary?>(null)
    val storageSummary: StateFlow<TelegramStorageSummary?> = _storageSummary

    private val _messageViewers = MutableStateFlow<List<MessageViewerItem>>(emptyList())
    val messageViewers: StateFlow<List<MessageViewerItem>> = _messageViewers

    private val _threadComments = MutableStateFlow<List<ChatMessage>>(emptyList())
    val threadComments: StateFlow<List<ChatMessage>> = _threadComments

    private val _translatedMessages = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedMessages: StateFlow<Map<String, String>> = _translatedMessages

    private val _sneakPeekConversation = MutableStateFlow<ConversationItem?>(null)
    val sneakPeekConversation: StateFlow<ConversationItem?> = _sneakPeekConversation

    private val _sneakPeekMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val sneakPeekMessages: StateFlow<List<ChatMessage>> = _sneakPeekMessages

    private val _mutedByChatId = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    val mutedByChatId: StateFlow<Map<Long, Boolean>> = _mutedByChatId

    private val _inChatSearchMatchIds = MutableStateFlow<List<String>>(emptyList())
    val inChatSearchMatchIds: StateFlow<List<String>> = _inChatSearchMatchIds

    private val _newChatResults = MutableStateFlow<List<NewChatSearchResult>>(emptyList())
    val newChatResults: StateFlow<List<NewChatSearchResult>> = _newChatResults

    private val _isSearchingNewChat = MutableStateFlow(false)
    val isSearchingNewChat: StateFlow<Boolean> = _isSearchingNewChat

    private var inChatSearchJob: Job? = null
    private var newChatSearchJob: Job? = null

    val downloadableMedia: StateFlow<List<DownloadableMediaHit>> = repository
        .observeDownloadableMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentSearchQueries: StateFlow<List<String>> = repository.recentSearchQueries
    val vipConversationIds: StateFlow<Set<String>> = repository.vipConversationIds
    val perChatWallpapers: StateFlow<Map<String, LumaChatWallpaper>> = repository.perChatWallpapers
    val macros = repository.macros
    val activeStoryChats: StateFlow<List<ActiveStoryChatItem>> = telegramManager.activeStoryChats
    val contactsList: StateFlow<List<ContactEntity>> = repository
        .observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _stickerPacks = MutableStateFlow<List<StickerPackItem>>(emptyList())
    val stickerPacks: StateFlow<List<StickerPackItem>> = _stickerPacks

    private val _savedGifs = MutableStateFlow<List<GifChoiceItem>>(emptyList())
    val savedGifs: StateFlow<List<GifChoiceItem>> = _savedGifs

    private val _callHistory = MutableStateFlow<List<CallLogItem>>(emptyList())
    val callHistory: StateFlow<List<CallLogItem>> = _callHistory

    private val _activeStorySlide = MutableStateFlow<StorySlideData?>(null)
    val activeStorySlide: StateFlow<StorySlideData?> = _activeStorySlide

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
        repository.observePlatformAccounts(),
        repository.customization,
        queryControls,
        LumaTimeFormatter.versionFlow
    ) { accounts, customization, controls, timeVersion ->
        MetaBundle(accounts, customization, controls, timeVersion)
    }

    val uiState: StateFlow<OmniChatUiState> = combine(
        dataBundle,
        metaBundle,
        keystoreReadyFlow
    ) { data, meta, keystoreReady ->
        val rawActive = data.active.map { it.toUiModel().copy(isArchived = false) }
        val activeItems = if (meta.customization.hideUnstartedChats) {
            rawActive.filter { item ->
                item.sortTimestampMillis > 0L &&
                    item.lastMessage != "No messages yet" &&
                    item.lastMessage != "[Contact joined Telegram]"
            }
        } else {
            rawActive
        }
        val archivedItems = data.archived.map { it.toUiModel().copy(isArchived = true) }

        val mainPool: List<ConversationItem>
        val groupsChannelsPool: List<ConversationItem>
        val effectiveFilter: InboxFilter
        if (meta.customization.separateGroupsChannelsTab) {
            mainPool = activeItems.filter { it.category == ConversationCategory.PERSONAL }
            groupsChannelsPool = filterAndSortConversations(
                conversations = activeItems.filter { it.category != ConversationCategory.PERSONAL },
                selectedFilter = InboxFilter.ALL,
                searchQuery = ""
            )
            effectiveFilter = if (
                meta.controls.selectedFilter == InboxFilter.ALL ||
                meta.controls.selectedFilter == InboxFilter.UNREAD
            ) {
                meta.controls.selectedFilter
            } else {
                InboxFilter.ALL
            }
        } else {
            mainPool = activeItems
            groupsChannelsPool = emptyList()
            effectiveFilter = meta.controls.selectedFilter
        }

        val visible = filterConversationsBySpace(
            conversations = filterAndSortConversations(
                conversations = mainPool,
                selectedFilter = effectiveFilter,
                searchQuery = meta.controls.searchQuery,
                activeFolderId = meta.controls.activeFolderId
            ),
            space = meta.customization.activeSpace,
            vipConversationIds = vipConversationIds.value
        )
        val counts = computeFilterCounts(mainPool)
        val unread = mainPool.sumOf { it.unreadCount }
        val groupsUnread = groupsChannelsPool.sumOf { it.unreadCount }
        OmniChatUiState(
            hasLoadedInitialData = true,
            conversations = mainPool,
            archivedConversations = archivedItems,
            visibleConversations = visible,
            groupsAndChannelsConversations = groupsChannelsPool,
            filterCounts = counts,
            totalUnread = unread,
            groupsAndChannelsUnread = groupsUnread,
            platformAccounts = meta.accounts,
            savedMessages = data.savedList,
            savedMessageIds = data.savedIds,
            reminders = data.reminders,
            searchQuery = meta.controls.searchQuery,
            selectedFilter = effectiveFilter,
            activeFolderId = meta.controls.activeFolderId,
            customization = meta.customization,
            isDarkTheme = meta.customization.isDarkTheme,
            isKeystoreReady = keystoreReady
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OmniChatUiState(
                customization = repository.customization.value,
                isDarkTheme = repository.customization.value.isDarkTheme
            )
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val lumaApp = appContext as? LumaApplication
            keystoreReadyFlow.value = if (lumaApp != null) {
                lumaApp.awaitPrewarmedKeystoreReady()
            } else {
                repository.ensureInitialSeed()
                keystoreCrypto.isKeystoreReady()
            }
            val persistedSaved = savedDownloadsPrefs.getStringSet("file_ids", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                .orEmpty()
            if (persistedSaved.isNotEmpty()) {
                _savedDownloadFileIds.value = persistedSaved
            }
        }
        viewModelScope.launch {
            telegramManager.fileDownloadFailures.collect { (fileId, reason) ->
                val removed = pendingFileActions.remove(fileId)
                if (removed != null) {
                    _statusBanner.value = reason ?: "Download failed."
                }
            }
        }
        viewModelScope.launch {
            fileStates.collect { states ->
                if (pendingFileActions.isEmpty()) return@collect
                val completedIds = mutableListOf<Int>()
                pendingFileActions.forEach { (fileId, action) ->
                    val state = states[fileId]
                    val path = state?.localPath
                    if (state?.isCompleted == true && !path.isNullOrBlank()) {
                        completedIds += fileId
                        when (action) {
                            is PendingFileAction.OpenDocument -> {
                                exportCompletedFileToTelegramFolder(
                                    fileId = fileId,
                                    localPath = path,
                                    fileName = action.fileName,
                                    mimeType = action.mimeType,
                                    notifyUser = false
                                )
                                val err = openTelegramFileWithSystemApp(appContext, path, action.mimeType)
                                if (err != null) _statusBanner.value = err
                            }
                            is PendingFileAction.PlayVoice -> {
                                voicePlayer.togglePlayPause(action.messageId, path, action.durationSecs)
                            }
                            is PendingFileAction.SaveToTelegramFolder -> {
                                exportCompletedFileToTelegramFolder(
                                    fileId = fileId,
                                    localPath = path,
                                    fileName = action.fileName,
                                    mimeType = action.mimeType,
                                    notifyUser = action.notifyUser
                                )
                            }
                        }
                    }
                }
                completedIds.forEach { pendingFileActions.remove(it) }
            }
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(conversationId)

    fun observeChatDisplayRows(
        conversationId: String,
        isGroupChat: Boolean,
        lastReadInboxMessageId: Long = 0L
    ): Flow<List<ChatDisplayRow>> =
        repository.observeChatDisplayRows(conversationId, isGroupChat, lastReadInboxMessageId)

    fun onSearchQueryChange(query: String) {
        queryControls.value = queryControls.value.copy(searchQuery = query)
    }

    fun onFilterSelected(filter: InboxFilter) {
        queryControls.value = queryControls.value.copy(selectedFilter = filter, activeFolderId = null)
    }

    fun onFolderSelected(folderId: Int?) {
        queryControls.value = queryControls.value.copy(activeFolderId = folderId)
    }

    fun togglePin(conversationId: String) {
        val currentPinned = uiState.value.conversations.firstOrNull { it.id == conversationId }?.isPinned
            ?: uiState.value.archivedConversations.firstOrNull { it.id == conversationId }?.isPinned
            ?: false
        val targetPinned = !currentPinned
        viewModelScope.launch {
            repository.togglePin(conversationId)
            val tdChatId = TelegramMapper.extractChatId(conversationId)
            if (tdChatId != null) {
                telegramManager.setChatPinned(tdChatId, targetPinned).onFailure { err ->
                    _statusBanner.value = err.message ?: "Saved locally; Telegram pin sync failed."
                }
            }
        }
    }

    fun setArchived(conversationId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(conversationId, archived)
            val tdChatId = TelegramMapper.extractChatId(conversationId)
            val syncErr = if (tdChatId != null) {
                telegramManager.setChatArchived(tdChatId, archived).exceptionOrNull()
            } else {
                null
            }
            _statusBanner.value = when {
                syncErr != null -> syncErr.message ?: "Saved locally; Telegram archive sync failed."
                archived -> "Conversation archived"
                else -> "Conversation restored to inbox"
            }
        }
    }

    fun onConversationOpened(conversationId: String) {
        viewModelScope.launch {
            LumaNotificationCenter.clearConversationNotification(appContext, conversationId)
            val hiddenInVault = repository.isConversationHidden(conversationId)
            val ghost = uiState.value.customization.ghostReadMode || hiddenInVault
            if (!ghost) {
                repository.markConversationRead(conversationId)
            }
            val tdChatId = TelegramMapper.extractChatId(conversationId)
            if (tdChatId != null) {
                telegramManager.syncChatHistory(tdChatId, ghostMode = ghost)
            }
        }
    }

    fun onConversationClosed(conversationId: String) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        telegramManager.onChatClosed(tdChatId)
    }

    fun loadOlderMessages(
        conversationId: String,
        oldestMessage: ChatMessage?,
        forceRetry: Boolean = false
    ) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        val oldestTdId = oldestMessage?.let { TelegramMapper.extractMessageId(it.id) } ?: return
        telegramManager.loadOlderChatHistory(tdChatId, oldestTdId, forceRetry = forceRetry)
    }

    fun sendMessage(
        conversation: ConversationItem,
        rawText: String,
        replyToMessageId: Long? = null
    ) {
        if (rawText.isBlank()) return
        val cleanedText = if (uiState.value.customization.stripTrackingParams) {
            com.omnichat.app.ui.chat.sanitizeTrackingUrls(rawText)
        } else {
            rawText
        }
        viewModelScope.launch {
            val feedback = outgoingMessageRouter.sendTextMessage(
                conversationId = conversation.id,
                rawText = cleanedText,
                replyToMessageId = replyToMessageId
            )
            if (feedback != null && !feedback.startsWith("Sent")) {
                _statusBanner.value = feedback
            }
        }
    }

    fun sendSilentOrScheduledMessage(
        conversation: ConversationItem,
        rawText: String,
        replyToMessageId: Long? = null,
        disableNotification: Boolean = false,
        delaySecs: Int? = null
    ) {
        val rawTrimmed = rawText.trim()
        val text = if (uiState.value.customization.stripTrackingParams) {
            com.omnichat.app.ui.chat.sanitizeTrackingUrls(rawTrimmed)
        } else {
            rawTrimmed
        }
        if (text.isEmpty()) return
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        val scheduleEpochSecs = delaySecs?.let { ((System.currentTimeMillis() / 1000L) + it.toLong()).toInt() }
        viewModelScope.launch {
            telegramManager.sendTelegramMessage(
                tdChatId = tdChatId,
                text = text,
                replyToMessageId = replyToMessageId,
                disableNotification = disableNotification,
                scheduleAtEpochSecs = scheduleEpochSecs
            ).onSuccess {
                _statusBanner.value = when {
                    scheduleEpochSecs != null -> "Message scheduled on Telegram"
                    disableNotification -> "Sent quietly without sound"
                    else -> null
                }
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Failed to send message"
            }
        }
    }

    fun seekVoicePlayback(fraction: Float) = voicePlayer.seekToFraction(fraction)
    fun cycleVoicePlaybackSpeed() = voicePlayer.cyclePlaybackSpeed()

    fun setPasscode(pin: String) {
        repository.setPasscode(pin)
        _statusBanner.value = "App passcode lock enabled"
    }

    fun verifyPasscode(pin: String): Boolean = repository.verifyPasscode(pin)

    fun verifyPasscodeWithMode(pin: String): PasscodeVerifyOutcome = repository.verifyPasscodeWithMode(pin)

    fun setDecoyPasscode(pin: String) {
        repository.setDecoyPasscode(pin)
        _statusBanner.value = "Decoy passcode saved"
    }

    fun clearDecoyPasscode() {
        repository.clearDecoyPasscode()
        _statusBanner.value = "Decoy passcode removed"
    }

    fun disablePasscode() {
        repository.disablePasscode()
        _isDecoySession.value = false
        _statusBanner.value = "App passcode lock disabled"
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) = repository.setBiometricUnlockEnabled(enabled)

    fun setDecoySession(decoy: Boolean) {
        _isDecoySession.value = decoy
        if (decoy) {
            _isVaultUnlocked.value = false
        }
    }

    fun unlockVault() {
        if (!_isDecoySession.value) {
            _isVaultUnlocked.value = true
        }
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun setHiddenVault(conversationId: String, hidden: Boolean) {
        viewModelScope.launch {
            repository.setHiddenVault(conversationId, hidden)
            _statusBanner.value = if (hidden) {
                "Moved to Stealth Vault (long-press Chats title to open)"
            } else {
                "Restored from Stealth Vault"
            }
        }
    }

    fun openCatchUpBriefing() {
        viewModelScope.launch {
            val convs = uiState.value.conversations
            val recentMsgs = repository.getRecentUnreadMessages().map { it.toUiModel() }
            _catchUpBriefing.value = CatchUpEngine.buildBriefing(convs, recentMsgs)
        }
    }

    fun closeCatchUpBriefing() {
        _catchUpBriefing.value = null
    }

    fun markCatchUpAllRead() {
        viewModelScope.launch {
            val unread = uiState.value.conversations.filter { !it.isHiddenVault && it.unreadCount > 0 }
            unread.forEach { conv ->
                repository.markConversationRead(conv.id)
                TelegramMapper.extractChatId(conv.id)?.let { tdChatId ->
                    telegramManager.markChatRead(tdChatId, 0L)
                }
            }
            _catchUpBriefing.value = null
            _statusBanner.value = "Caught up ${unread.size} chats"
        }
    }

    fun observeConversationMessages(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(conversationId)

    fun sendAttachment(
        conversation: ConversationItem,
        uri: Uri,
        isPhoto: Boolean
    ) {
        viewModelScope.launch {
            val copyResult = telegramManager.copyUriToUploadCache(uri, isPhoto)
            copyResult.onSuccess { prepared ->
                val feedback = outgoingMessageRouter.sendAttachmentMessage(
                    conversationId = conversation.id,
                    localFilePath = prepared.localPath,
                    displayName = prepared.displayName,
                    isPhoto = isPhoto,
                    sizeBytes = prepared.sizeBytes,
                    mimeType = prepared.mimeType
                )
                if (feedback != null && !feedback.contains("uploaded", ignoreCase = true)) {
                    _statusBanner.value = feedback
                }
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Failed to prepare selected file."
            }
        }
    }

    fun retryFailedMessage(message: ChatMessage) {
        viewModelScope.launch {
            val feedback = outgoingMessageRouter.retryFailedMessage(message.id)
            if (feedback != null) {
                _statusBanner.value = feedback
            }
        }
    }

    fun requestHighPriorityDownload(fileId: Int) {
        if (fileId > 0) {
            telegramManager.requestFileDownload(fileId, priority = 32)
        }
    }

    /**
     * Telegram-style download flow: downloads via TDLib at interactive priority if missing,
     * and saves the completed file directly into public `Downloads/Telegram`.
     */
    fun downloadMediaToTelegramFolder(message: ChatMessage) {
        val media = message.media ?: return
        val fileId = media.fileId
        val resolvedName = media.fileName?.takeIf { it.isNotBlank() } ?: defaultFileNameForMedia(media)
        viewModelScope.launch {
            val localPath = resolveAvailablePath(media.localPath, fileId)
            if (localPath != null) {
                exportCompletedFileToTelegramFolder(
                    fileId = fileId,
                    localPath = localPath,
                    fileName = resolvedName,
                    mimeType = media.mimeType,
                    notifyUser = true
                )
            } else if (fileId > 0) {
                LumaNotificationCenter.updateTransferProgressNotification(
                    context = appContext,
                    fileId = fileId,
                    fileName = resolvedName,
                    progressPercent = 0,
                    completed = false
                )
                pendingFileActions[fileId] = PendingFileAction.SaveToTelegramFolder(
                    fileName = resolvedName,
                    mimeType = media.mimeType,
                    notifyUser = true
                )
                telegramManager.requestFileDownload(fileId, priority = 32, forceEvenIfCached = true)
            } else {
                _statusBanner.value = "Download unavailable for this item."
            }
        }
    }

    fun cancelMediaDownload(fileId: Int) {
        if (fileId <= 0) return
        pendingFileActions.remove(fileId)
        telegramManager.cancelFileDownload(fileId)
    }

    fun openDocumentOrVideo(message: ChatMessage) {
        val media = message.media ?: return
        val resolvedName = media.fileName?.takeIf { it.isNotBlank() } ?: defaultFileNameForMedia(media)
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                savedDownloadsPrefs.getString("uri_${media.fileId}", null)
            }
            if (!savedUri.isNullOrBlank()) {
                if (doesDeviceDownloadExist(appContext, savedUri)) {
                    val err = openDeviceDownloadWithSystemApp(appContext, savedUri, media.mimeType)
                    if (err != null) _statusBanner.value = err
                } else {
                    removeTrackedSavedDownload(media.fileId)
                    downloadMediaToTelegramFolder(message)
                }
                return@launch
            }
            val localPath = resolveAvailablePath(media.localPath, media.fileId)
            if (localPath != null) {
                val err = openTelegramFileWithSystemApp(appContext, localPath, media.mimeType)
                if (err != null) _statusBanner.value = err
            } else if (media.fileId > 0) {
                pendingFileActions[media.fileId] = PendingFileAction.OpenDocument(
                    fileName = resolvedName,
                    mimeType = media.mimeType
                )
                telegramManager.requestFileDownload(media.fileId, priority = 32, forceEvenIfCached = true)
            } else {
                _statusBanner.value = "File download unavailable for this item."
            }
        }
    }

    private fun removeTrackedSavedDownload(fileId: Int) {
        val updated = _savedDownloadFileIds.value - fileId
        _savedDownloadFileIds.value = updated
        savedDownloadsPrefs.edit()
            .putStringSet("file_ids", updated.map { it.toString() }.toSet())
            .remove("uri_$fileId")
            .apply()
    }

    fun refreshDeviceDownloads() {
        viewModelScope.launch {
            _deviceDownloads.value = loadDeviceTelegramDownloads(appContext)
        }
    }

    fun openDeviceDownload(file: DownloadedDeviceFile) {
        val err = openDeviceDownloadWithSystemApp(appContext, file.uriString, file.mimeType)
        if (err != null) _statusBanner.value = err
    }

    fun deleteDeviceDownloadFile(file: DownloadedDeviceFile) {
        viewModelScope.launch {
            val deleted = deleteDeviceDownload(appContext, file.uriString)
            if (deleted) {
                val matchingIds = savedDownloadsPrefs.all
                    .filter { (k, v) -> k.startsWith("uri_") && v == file.uriString }
                    .keys
                    .mapNotNull { it.removePrefix("uri_").toIntOrNull() }
                matchingIds.forEach { removeTrackedSavedDownload(it) }
                _deviceDownloads.value = loadDeviceTelegramDownloads(appContext)
                _statusBanner.value = "Deleted ${file.displayName} from Downloads/Telegram"
            } else {
                _statusBanner.value = "Unable to remove ${file.displayName}"
            }
        }
    }

    fun openProfilePreview(conversation: ConversationItem) {
        _activeProfilePreview.value = conversation
        _activeProfileDetails.value = null
        _groupMembers.value = emptyList()
        _forumTopics.value = emptyList()
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            val details = telegramManager.fetchChatProfileDetails(tdChatId)
            _activeProfileDetails.value = details
            if (details?.supergroupId != null && !details.isChannel) {
                _groupMembers.value = telegramManager.fetchGroupMembers(details.supergroupId)
            }
            if (details?.viewAsTopics == true) {
                _forumTopics.value = telegramManager.fetchForumTopics(tdChatId)
            }
        }
    }

    fun closeProfilePreview() {
        _activeProfilePreview.value = null
        _activeProfileDetails.value = null
        _groupMembers.value = emptyList()
        _forumTopics.value = emptyList()
    }

    fun joinOrLeaveChat(details: ChatProfileDetails?) {
        val target = details ?: return
        viewModelScope.launch {
            val res = if (target.isJoinedMember) {
                telegramManager.leaveChat(target.tdChatId)
            } else {
                telegramManager.joinChat(target.tdChatId)
            }
            res.onSuccess {
                _activeProfileDetails.value = target.copy(isJoinedMember = !target.isJoinedMember)
                _statusBanner.value = if (target.isJoinedMember) "Left ${target.title}" else "Joined ${target.title}"
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Unable to update membership"
            }
        }
    }

    fun startTelegramCall(details: ChatProfileDetails?, isVideo: Boolean) {
        val uriCandidates = buildList {
            details?.username?.takeIf { it.isNotBlank() }?.let { uname ->
                add(Uri.parse("tg://resolve?domain=$uname"))
            }
            details?.tdUserId?.takeIf { it > 0L }?.let { uid ->
                add(Uri.parse("tg://user?id=$uid"))
                add(Uri.parse("tg://openmessage?user_id=$uid"))
            }
        }
        for (uri in uriCandidates) {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                appContext.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) {
                return
            }
        }
        val phone = details?.phoneNumber?.takeIf { it.isNotBlank() }
        if (!isVideo && phone != null) {
            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+$phone")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { appContext.startActivity(dial); true }.getOrDefault(false)) {
                return
            }
        }
        _statusBanner.value = if (isVideo) {
            "Install official Telegram app to place end-to-end WebRTC video calls."
        } else {
            "Phone number is hidden and Telegram app handler was not found on device."
        }
    }

    fun toggleProfileChatMuted(muted: Boolean) {
        val current = _activeProfileDetails.value ?: return
        viewModelScope.launch {
            val res = telegramManager.setChatMuted(current.tdChatId, muted)
            if (res.isSuccess) {
                _activeProfileDetails.value = current.copy(isMuted = muted)
                _mutedByChatId.value = _mutedByChatId.value + (current.tdChatId to muted)
                _statusBanner.value = if (muted) "Muted ${current.title}" else "Unmuted ${current.title}"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "Unable to update mute setting"
            }
        }
    }

    fun toggleChatMuted(conversationId: String) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        val currentlyMuted = _mutedByChatId.value[tdChatId] ?: false
        val targetMuted = !currentlyMuted
        viewModelScope.launch {
            val res = telegramManager.setChatMuted(tdChatId, targetMuted)
            if (res.isSuccess) {
                _mutedByChatId.value = _mutedByChatId.value + (tdChatId to targetMuted)
                _statusBanner.value = if (targetMuted) "Notifications muted" else "Notifications unmuted"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "Unable to update mute setting"
            }
        }
    }

    private fun exportCompletedFileToTelegramFolder(
        fileId: Int,
        localPath: String,
        fileName: String?,
        mimeType: String?,
        notifyUser: Boolean
    ) {
        viewModelScope.launch {
            val result = saveFileToPublicTelegramDownloads(
                context = appContext,
                sourcePath = localPath,
                desiredFileName = fileName,
                mimeType = mimeType
            )
            result.onSuccess { saved ->
                if (fileId > 0) {
                    val updated = _savedDownloadFileIds.value + fileId
                    _savedDownloadFileIds.value = updated
                    launch(Dispatchers.IO) {
                        savedDownloadsPrefs.edit()
                            .putStringSet("file_ids", updated.map { it.toString() }.toSet())
                            .putString("uri_$fileId", saved.uriString)
                            .apply()
                    }
                    if (repository.customization.value.saveDownloadsDirectToStorage) {
                        telegramManager.purgeCachedFile(fileId)
                    }
                    if (notifyUser) {
                        LumaNotificationCenter.updateTransferProgressNotification(
                            context = appContext,
                            fileId = fileId,
                            fileName = fileName ?: "Telegram Media",
                            progressPercent = 100,
                            completed = true
                        )
                    }
                }
                _deviceDownloads.value = loadDeviceTelegramDownloads(appContext)
                if (notifyUser) {
                    _statusBanner.value = if (saved.alreadyExisted) {
                        "Already saved in ${saved.displayPath}"
                    } else {
                        "Saved directly to ${saved.displayPath}"
                    }
                }
            }.onFailure { err ->
                if (notifyUser) {
                    _statusBanner.value = err.message ?: "Failed to save file to Downloads/Telegram."
                }
            }
        }
    }

    private fun defaultFileNameForMedia(media: ChatMediaInfo): String = when (media.type) {
        MessageMediaType.PHOTO -> "IMG_${media.fileId}.jpg"
        MessageMediaType.VIDEO -> "VID_${media.fileId}.mp4"
        MessageMediaType.ANIMATION -> "GIF_${media.fileId}.mp4"
        MessageMediaType.VOICE_NOTE -> "VOICE_${media.fileId}.ogg"
        MessageMediaType.AUDIO -> "AUDIO_${media.fileId}.mp3"
        MessageMediaType.STICKER -> "STICKER_${media.fileId}.webp"
        MessageMediaType.VIDEO_NOTE -> "VIDNOTE_${media.fileId}.mp4"
        else -> "FILE_${media.fileId}"
    }

    fun toggleVoiceOrAudio(message: ChatMessage) {
        val media = message.media ?: return
        viewModelScope.launch {
            val localPath = resolveAvailablePath(media.localPath, media.fileId)
            if (localPath != null) {
                voicePlayer.togglePlayPause(message.id, localPath, media.durationSecs)
            } else if (media.fileId > 0) {
                pendingFileActions[media.fileId] = PendingFileAction.PlayVoice(message.id, media.durationSecs)
                telegramManager.requestFileDownload(media.fileId, priority = 32, forceEvenIfCached = true)
            } else {
                _statusBanner.value = "Audio file is unavailable."
            }
        }
    }

    private suspend fun resolveAvailablePath(dbPath: String?, fileId: Int): String? = withContext(Dispatchers.IO) {
        val livePath = fileStates.value[fileId]?.takeIf { it.isCompleted }?.localPath
        val candidate = livePath ?: dbPath
        candidate?.takeIf { it.isNotBlank() && File(it).exists() }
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
                id = "",
                contactName = "",
                avatarInitials = "",
                lastMessage = "",
                timestamp = "",
                sortTimestampMillis = 0L,
                unreadCount = 0,
                platform = MessagingPlatform.TELEGRAM,
                category = ConversationCategory.PERSONAL
            )
            val dummyMsg = ChatMessage(
                id = messageId,
                conversationId = "",
                text = "",
                timestamp = "",
                sortTimestampMillis = 0L,
                isOutgoing = false,
                origin = DataOriginLabel.INTEGRATION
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
            val local = repository.searchMessages(query)
            _unifiedSearchResults.value = local
            val trimmed = query.trim()
            if (trimmed.length >= 3) {
                val remote = telegramManager.searchRemoteGlobalMessages(trimmed)
                if (remote.isNotEmpty()) {
                    _unifiedSearchResults.value = (local + remote).distinctBy { it.messageId }
                }
            }
        }
    }

    fun jumpToChatDate(
        conversationId: String,
        unixSeconds: Int,
        onFoundTdMessageId: (Long) -> Unit
    ) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            telegramManager.jumpToChatDate(tdChatId, unixSeconds)
                .onSuccess { msgId -> onFoundTdMessageId(msgId) }
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "No messages near selected date"
                }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        repository.setDarkTheme(enabled)
    }

    fun setThemeMode(mode: LumaThemeMode) = repository.setThemeMode(mode)
    fun setAccent(accent: LumaAccent) = repository.setAccent(accent)
    fun setWallpaper(wallpaper: LumaChatWallpaper) = repository.setWallpaper(wallpaper)
    fun setBubbleStyle(style: LumaBubbleStyle) = repository.setBubbleStyle(style)
    fun setTextSize(size: LumaMessageTextSize) = repository.setTextSize(size)
    fun setUiDensity(density: LumaUiDensity) = repository.setUiDensity(density)
    fun setCornerStyle(style: LumaCornerStyle) = repository.setCornerStyle(style)
    fun setReducedMotion(enabled: Boolean) = repository.setReducedMotion(enabled)
    fun setCompactRows(enabled: Boolean) = repository.setCompactRows(enabled)
    fun setSwipeToReply(enabled: Boolean) = repository.setSwipeToReply(enabled)
    fun setShowGroupAvatars(enabled: Boolean) = repository.setShowGroupAvatars(enabled)
    fun setHapticsEnabled(enabled: Boolean) = repository.setHapticsEnabled(enabled)
    fun setShowTimeInBubbles(enabled: Boolean) = repository.setShowTimeInBubbles(enabled)
    fun setThemePreset(preset: LumaThemePreset) {
        repository.setThemePreset(preset)
        _statusBanner.value = "Applied ${preset.label} preset"
    }
    fun setFontFamily(family: LumaFontFamily) = repository.setFontFamily(family)
    fun setAvatarShape(shape: LumaAvatarShape) = repository.setAvatarShape(shape)
    fun setBubbleFill(fill: LumaBubbleFill) = repository.setBubbleFill(fill)
    fun setTimestampStyle(style: LumaTimestampStyle) = repository.setTimestampStyle(style)
    fun setChatHeaderStyle(style: LumaChatHeaderStyle) = repository.setChatHeaderStyle(style)
    fun setTabBarStyle(style: LumaTabBarStyle) = repository.setTabBarStyle(style)
    fun setSeparateGroupsChannelsTab(enabled: Boolean) = repository.setSeparateGroupsChannelsTab(enabled)
    fun setShowProfileTab(enabled: Boolean) = repository.setShowProfileTab(enabled)
    fun setShowDownloadsTab(enabled: Boolean) = repository.setShowDownloadsTab(enabled)
    fun setSaveDownloadsDirectToStorage(enabled: Boolean) = repository.setSaveDownloadsDirectToStorage(enabled)
    fun setHideUnstartedChats(enabled: Boolean) = repository.setHideUnstartedChats(enabled)
    fun setAnimateDpOnChatScroll(enabled: Boolean) = repository.setAnimateDpOnChatScroll(enabled)
    fun setShowChatBackLabel(enabled: Boolean) = repository.setShowChatBackLabel(enabled)
    fun setHighQualityProfilePreview(enabled: Boolean) = repository.setHighQualityProfilePreview(enabled)
    fun setNotifyPersonal(enabled: Boolean) = repository.setNotifyPersonal(enabled)
    fun setNotifyGroups(enabled: Boolean) = repository.setNotifyGroups(enabled)
    fun setNotifyChannels(enabled: Boolean) = repository.setNotifyChannels(enabled)
    fun setNotifyShowPreview(enabled: Boolean) = repository.setNotifyShowPreview(enabled)
    fun setNotifyMentionsOnlyForGroups(enabled: Boolean) = repository.setNotifyMentionsOnlyForGroups(enabled)
    fun setQuietHoursEnabled(enabled: Boolean) {
        repository.setQuietHoursEnabled(enabled)
        _statusBanner.value = if (enabled) {
            "Quiet Hours enabled (23:00 - 07:00 muted alerts)"
        } else {
            "Quiet Hours disabled"
        }
    }
    fun setQuietHoursRange(startHour: Int, endHour: Int) {
        repository.setQuietHoursRange(startHour, endHour)
        if (uiState.value.customization.quietHoursEnabled) {
            val s = startHour.coerceIn(0, 23).toString().padStart(2, '0')
            val e = endHour.coerceIn(0, 23).toString().padStart(2, '0')
            _statusBanner.value = "Quiet Hours set to $s:00–$e:00"
        }
    }
    fun setBackgroundLiveSyncEnabled(enabled: Boolean) {
        repository.setBackgroundLiveSyncEnabled(enabled)
        LumaLiveSyncService.syncWithPreference(appContext, enabled)
        _statusBanner.value = if (enabled) {
            "Always-on live notifications enabled"
        } else {
            "Always-on live notifications turned off"
        }
    }
    fun recordSearchQuery(query: String) = repository.recordSearchQuery(query)
    fun clearRecentSearchQueries() = repository.clearRecentSearchQueries()
    fun setActiveSpace(space: LumaFocusSpace) {
        repository.setActiveSpace(space)
        _statusBanner.value = "Space switched to ${space.label}"
    }
    fun setSwipeActions(left: InboxSwipeAction, right: InboxSwipeAction) =
        repository.setSwipeActions(left, right)
    fun setDailyDigestEnabled(enabled: Boolean) {
        val hour = uiState.value.customization.dailyDigestHour
        repository.setDailyDigest(enabled, hour)
        com.omnichat.app.notifications.ReminderScheduler.syncDailyDigestAlarm(appContext, enabled, hour)
        _statusBanner.value = if (enabled) {
            "Daily Digest scheduled at ${hour.toString().padStart(2, '0')}:00"
        } else {
            "Daily Digest disabled"
        }
    }
    fun setDailyDigestHour(hour24: Int) {
        val clean = hour24.coerceIn(0, 23)
        val enabled = uiState.value.customization.dailyDigestEnabled
        repository.setDailyDigest(enabled, clean)
        if (enabled) {
            com.omnichat.app.notifications.ReminderScheduler.syncDailyDigestAlarm(appContext, true, clean)
        }
        _statusBanner.value = "Daily Digest time set to ${clean.toString().padStart(2, '0')}:00"
    }
    fun toggleVipConversation(conversationId: String) {
        val added = repository.toggleVipConversation(conversationId)
        _statusBanner.value = if (added) {
            "Marked as VIP Priority (bypasses Quiet Hours)"
        } else {
            "Removed from VIP Priority"
        }
    }
    fun setPerChatWallpaper(conversationId: String, wallpaper: LumaChatWallpaper?) {
        repository.setPerChatWallpaper(conversationId, wallpaper)
        _statusBanner.value = if (wallpaper != null) {
            "Chat wallpaper set to ${wallpaper.label}"
        } else {
            "Using global chat wallpaper"
        }
    }
    fun upsertMacro(trigger: String, expansion: String) {
        repository.upsertMacro(trigger, expansion)
        _statusBanner.value = "Text macro saved"
    }
    fun deleteMacro(trigger: String) = repository.deleteMacro(trigger)
    fun updateSavedMemoryMetadata(
        messageId: String,
        collectionName: String,
        tagsCsv: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.updateSavedMemoryMetadata(messageId, collectionName, tagsCsv, note)
            _statusBanner.value = "Saved memory updated"
        }
    }
    fun toggleSavedPin(messageId: String, currentlyPinned: Boolean) {
        viewModelScope.launch {
            repository.toggleSavedPin(messageId, currentlyPinned)
        }
    }

    fun loadStickersAndGifs() {
        viewModelScope.launch {
            val (packs, gifs) = telegramManager.fetchStickersAndGifs()
            _stickerPacks.value = packs
            _savedGifs.value = gifs
        }
    }

    fun sendSticker(conversation: ConversationItem, fileId: Int, emoji: String) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendSticker(tdChatId, fileId, emoji)
                .onFailure { _statusBanner.value = it.message ?: "Unable to send sticker" }
        }
    }

    fun sendGif(conversation: ConversationItem, fileId: Int) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendGifAnimation(tdChatId, fileId)
                .onFailure { _statusBanner.value = it.message ?: "Unable to send GIF" }
        }
    }

    fun sendLocation(conversation: ConversationItem, latitude: Double, longitude: Double) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendLocation(tdChatId, latitude, longitude)
                .onSuccess { _statusBanner.value = "Location shared" }
                .onFailure { _statusBanner.value = it.message ?: "Unable to share location" }
        }
    }

    fun sendContact(conversation: ConversationItem, fullName: String, phone: String) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendContact(tdChatId, fullName, phone)
                .onSuccess { _statusBanner.value = "Contact shared" }
                .onFailure { _statusBanner.value = it.message ?: "Unable to share contact" }
        }
    }

    fun sendEditedPhoto(conversation: ConversationItem, localFilePath: String, caption: String, selfDestructSecs: Int) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendTelegramAttachment(
                tdChatId = tdChatId,
                localFilePath = localFilePath,
                isPhoto = true,
                caption = caption,
                selfDestructSecs = selfDestructSecs
            ).onFailure { _statusBanner.value = it.message ?: "Photo upload failed" }
        }
    }

    fun triggerBotCallback(conversation: ConversationItem, message: ChatMessage, callbackData: String) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: return
        viewModelScope.launch {
            telegramManager.triggerBotCallback(tdChatId, tdMsgId, callbackData)
                .onSuccess { feedback ->
                    if (!feedback.isNullOrBlank()) _statusBanner.value = feedback
                }
                .onFailure { _statusBanner.value = it.message ?: "Bot action failed" }
        }
    }

    fun transcribeVoiceMessage(conversationId: String, message: ChatMessage) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: return
        viewModelScope.launch {
            telegramManager.recognizeVoiceSpeech(tdChatId, tdMsgId)
                .onSuccess { _statusBanner.value = "Voice transcription requested" }
                .onFailure { _statusBanner.value = it.message ?: "Voice transcription unavailable for this message" }
        }
    }

    fun refreshContactsAndCalls() {
        viewModelScope.launch {
            telegramManager.syncTelegramContacts()
            _callHistory.value = telegramManager.fetchCallHistory()
        }
    }

    fun openContactChat(contact: ContactEntity, onOpened: (String) -> Unit) {
        val tdUserId = contact.id.removePrefix("tg_user_").toLongOrNull() ?: return
        viewModelScope.launch {
            telegramManager.openOrCreatePrivateChat(tdUserId)
                .onSuccess { onOpened(it) }
                .onFailure { _statusBanner.value = it.message ?: "Unable to open contact chat" }
        }
    }

    fun openStory(storyChat: ActiveStoryChatItem, index: Int = 0) {
        val sid = storyChat.storyIds.getOrNull(index) ?: return
        viewModelScope.launch {
            _activeStorySlide.value = telegramManager.loadStorySlide(storyChat.chatId, sid, storyChat.chatTitle)
        }
    }

    fun closeStoryViewer() {
        _activeStorySlide.value = null
    }
    fun setInAppNotificationSound(enabled: Boolean) = repository.setInAppNotificationSound(enabled)
    fun setInAppTone(tone: LumaInAppTone) {
        repository.setInAppTone(tone)
        LumaNotificationCenter.playInAppTone(tone, ignoreRateLimit = true)
    }
    fun setAutoLockTimeoutSecs(secs: Int) = repository.setAutoLockTimeoutSecs(secs)
    fun setFlagSecureEnabled(enabled: Boolean) = repository.setFlagSecureEnabled(enabled)
    fun setGhostReadMode(enabled: Boolean) {
        repository.setGhostReadMode(enabled)
        _statusBanner.value = if (enabled) {
            "Ghost Mode ON: Read receipts & typing hidden"
        } else {
            "Ghost Mode OFF"
        }
    }
    fun setDataSaverMode(enabled: Boolean) {
        repository.setDataSaverMode(enabled)
        _statusBanner.value = if (enabled) {
            "Data Saver ON: Auto-media prefetch paused"
        } else {
            "Data Saver OFF"
        }
    }
    fun setStripTrackingParams(enabled: Boolean) = repository.setStripTrackingParams(enabled)
    fun setQuickReplyBarEnabled(enabled: Boolean) = repository.setQuickReplyBarEnabled(enabled)
    fun previewCurrentInAppTone() {
        LumaNotificationCenter.playInAppTone(uiState.value.customization.inAppTone, ignoreRateLimit = true)
    }
    fun resetCustomization() = repository.resetCustomization()

    fun clearAllLocalData() {
        viewModelScope.launch {
            voicePlayer.release()
            _savedDownloadFileIds.value = emptySet()
            savedDownloadsPrefs.edit().clear().apply()
            repository.clearAllLocalData()
            _statusBanner.value = "All local Luma cache deleted"
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun saveTelegramCredentialsAndConnect(apiId: String, apiHash: String) =
        telegramManager.saveCredentialsAndConnect(apiId, apiHash)

    fun submitTelegramPhone(phone: String) = telegramManager.submitPhoneNumber(phone)

    fun submitTelegramCode(code: String) = telegramManager.submitAuthCode(code)

    fun submitTelegramPassword(password: String) = telegramManager.submitPassword(password)

    fun syncTelegramChats() = telegramManager.syncMainChats()

    fun logoutTelegram(clearRuntimeCredentials: Boolean = false) =
        telegramManager.logoutAndClear(clearRuntimeCredentials)

    fun clearTelegramError() = telegramManager.clearError()

    fun downloadMediaHit(hit: DownloadableMediaHit) {
        val fileId = hit.mediaFileId
        if (fileId <= 0) return
        val resolvedName = hit.mediaFileName?.takeIf { it.isNotBlank() } ?: run {
            val type = runCatching { MessageMediaType.valueOf(hit.mediaTypeName) }.getOrDefault(MessageMediaType.DOCUMENT)
            defaultFileNameForMedia(
                ChatMediaInfo(type = type, fileId = fileId)
            )
        }
        viewModelScope.launch {
            val localPath = resolveAvailablePath(hit.mediaLocalPath, fileId)
            if (localPath != null) {
                exportCompletedFileToTelegramFolder(
                    fileId = fileId,
                    localPath = localPath,
                    fileName = resolvedName,
                    mimeType = hit.mediaMimeType,
                    notifyUser = true
                )
            } else {
                pendingFileActions[fileId] = PendingFileAction.SaveToTelegramFolder(
                    fileName = resolvedName,
                    mimeType = hit.mediaMimeType,
                    notifyUser = true
                )
                telegramManager.requestFileDownload(fileId, priority = 32, forceEvenIfCached = true)
            }
        }
    }

    fun downloadSelectedMedia(messages: List<ChatMessage>) {
        viewModelScope.launch {
            var startedCount = 0
            messages.forEach { msg ->
                val media = msg.media ?: return@forEach
                if (media.fileId > 0) {
                    startedCount++
                    val resolvedName = media.fileName?.takeIf { it.isNotBlank() } ?: defaultFileNameForMedia(media)
                    val localPath = resolveAvailablePath(media.localPath, media.fileId)
                    if (localPath != null) {
                        exportCompletedFileToTelegramFolder(
                            fileId = media.fileId,
                            localPath = localPath,
                            fileName = resolvedName,
                            mimeType = media.mimeType,
                            notifyUser = false
                        )
                    } else {
                        pendingFileActions[media.fileId] = PendingFileAction.SaveToTelegramFolder(
                            fileName = resolvedName,
                            mimeType = media.mimeType,
                            notifyUser = false
                        )
                        telegramManager.requestFileDownload(media.fileId, priority = 32, forceEvenIfCached = true)
                    }
                }
            }
            _statusBanner.value = if (startedCount > 0) {
                "Saving $startedCount item(s) directly to Downloads/Telegram"
            } else {
                "Selected messages have no downloadable media"
            }
        }
    }

    fun toggleMessageReaction(conversation: ConversationItem, message: ChatMessage, emoji: String) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: return
        val currentlyChosen = message.reactions.any { it.emoji == emoji && it.isChosen }
        viewModelScope.launch {
            telegramManager.toggleMessageReaction(tdChatId, tdMsgId, emoji, currentlyChosen)
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "Unable to update reaction"
                }
        }
    }

    fun deleteSelectedMessages(
        conversation: ConversationItem,
        messages: List<ChatMessage>,
        revokeForAll: Boolean = true
    ) {
        if (messages.isEmpty()) return
        val ids = messages.map { it.id }
        val tdChatId = TelegramMapper.extractChatId(conversation.id)
        viewModelScope.launch {
            if (tdChatId != null) {
                telegramManager.deleteTelegramMessages(tdChatId, ids, revokeForAll)
                    .onSuccess {
                        _statusBanner.value = "Deleted ${ids.size} message(s)"
                    }
                    .onFailure { err ->
                        _statusBanner.value = err.message ?: "Failed to delete messages"
                    }
            } else {
                repository.deleteMessagesByIds(ids)
                _statusBanner.value = "Deleted ${ids.size} message(s)"
            }
        }
    }

    fun refreshMyProfile() {
        viewModelScope.launch {
            _profileBusy.value = true
            telegramManager.refreshMyProfile()
            _profileBusy.value = false
        }
    }

    fun updateMyProfileName(firstName: String, lastName: String) {
        viewModelScope.launch {
            _profileBusy.value = true
            telegramManager.updateMyName(firstName, lastName)
                .onSuccess { _profileFeedback.value = "Profile name updated" }
                .onFailure { _profileFeedback.value = it.message ?: "Failed to update name" }
            _profileBusy.value = false
        }
    }

    fun updateMyProfileBio(bio: String) {
        viewModelScope.launch {
            _profileBusy.value = true
            telegramManager.updateMyBio(bio)
                .onSuccess { _profileFeedback.value = "Bio updated" }
                .onFailure { _profileFeedback.value = it.message ?: "Failed to update bio" }
            _profileBusy.value = false
        }
    }

    fun updateMyProfileUsername(username: String) {
        viewModelScope.launch {
            _profileBusy.value = true
            telegramManager.updateMyUsername(username)
                .onSuccess { _profileFeedback.value = "Username updated" }
                .onFailure { _profileFeedback.value = it.message ?: "Failed to update username" }
            _profileBusy.value = false
        }
    }

    fun updateMyProfileBirthdate(day: Int?, month: Int?, year: Int?) {
        viewModelScope.launch {
            _profileBusy.value = true
            telegramManager.updateMyBirthdate(day, month, year)
                .onSuccess {
                    _profileFeedback.value = if (day != null) "Date of birth updated" else "Date of birth cleared"
                }
                .onFailure { _profileFeedback.value = it.message ?: "Failed to update date of birth" }
            _profileBusy.value = false
        }
    }

    fun updateMyProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            _profileBusy.value = true
            telegramManager.updateMyProfilePhoto(uri)
                .onSuccess { _profileFeedback.value = "Profile photo updated" }
                .onFailure { _profileFeedback.value = it.message ?: "Failed to update profile photo" }
            _profileBusy.value = false
        }
    }

    fun clearProfileFeedback() {
        _profileFeedback.value = null
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch {
            LumaNotificationCenter.clearConversationNotification(appContext, conversationId)
            repository.markConversationRead(conversationId)
            val tdChatId = TelegramMapper.extractChatId(conversationId)
            if (tdChatId != null) {
                telegramManager.markChatRead(tdChatId, 0L)
                telegramManager.setChatMarkedAsUnread(tdChatId, false)
            }
        }
    }

    fun markConversationUnread(conversationId: String) {
        viewModelScope.launch {
            repository.markConversationUnread(conversationId)
            val tdChatId = TelegramMapper.extractChatId(conversationId)
            if (tdChatId != null) {
                telegramManager.setChatMarkedAsUnread(tdChatId, true)
            }
            _statusBanner.value = "Marked as unread"
        }
    }

    fun batchSetPinned(conversationIds: Set<String>, pinned: Boolean) {
        if (conversationIds.isEmpty()) return
        viewModelScope.launch {
            conversationIds.forEach { cid ->
                repository.setPinned(cid, pinned)
                TelegramMapper.extractChatId(cid)?.let { telegramManager.setChatPinned(it, pinned) }
            }
            _statusBanner.value = if (pinned) {
                "Pinned ${conversationIds.size} chats"
            } else {
                "Unpinned ${conversationIds.size} chats"
            }
        }
    }

    fun batchSetArchived(conversationIds: Set<String>, archived: Boolean) {
        if (conversationIds.isEmpty()) return
        viewModelScope.launch {
            conversationIds.forEach { cid ->
                repository.setArchived(cid, archived)
                TelegramMapper.extractChatId(cid)?.let { telegramManager.setChatArchived(it, archived) }
            }
            _statusBanner.value = if (archived) {
                "Archived ${conversationIds.size} chats"
            } else {
                "Restored ${conversationIds.size} chats"
            }
        }
    }

    fun batchSetReadState(conversationIds: Set<String>, markAsRead: Boolean) {
        if (conversationIds.isEmpty()) return
        viewModelScope.launch {
            conversationIds.forEach { cid ->
                if (markAsRead) {
                    LumaNotificationCenter.clearConversationNotification(appContext, cid)
                    repository.markConversationRead(cid)
                    TelegramMapper.extractChatId(cid)?.let {
                        telegramManager.markChatRead(it, 0L)
                        telegramManager.setChatMarkedAsUnread(it, false)
                    }
                } else {
                    repository.markConversationUnread(cid)
                    TelegramMapper.extractChatId(cid)?.let {
                        telegramManager.setChatMarkedAsUnread(it, true)
                    }
                }
            }
            _statusBanner.value = if (markAsRead) {
                "Marked ${conversationIds.size} chats read"
            } else {
                "Marked ${conversationIds.size} chats unread"
            }
        }
    }

    fun batchHideToVault(conversationIds: Set<String>, hidden: Boolean) {
        if (conversationIds.isEmpty()) return
        viewModelScope.launch {
            conversationIds.forEach { cid ->
                repository.setHiddenVault(cid, hidden)
            }
            _statusBanner.value = if (hidden) {
                "Moved ${conversationIds.size} chats to Stealth Vault"
            } else {
                "Removed ${conversationIds.size} chats from Stealth Vault"
            }
        }
    }

    fun sendChatTypingOrVoiceAction(
        conversationId: String,
        isRecordingVoice: Boolean = false,
        cancel: Boolean = false
    ) {
        if (uiState.value.customization.ghostReadMode && !cancel) return
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        telegramManager.sendChatAction(tdChatId, isRecordingVoice = isRecordingVoice, cancel = cancel)
    }

    fun sendVoiceNote(conversation: ConversationItem, localFilePath: String, durationSecs: Int) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendVoiceNote(tdChatId, localFilePath, durationSecs)
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "Failed to send voice note"
                }
        }
    }

    fun editMessage(conversation: ConversationItem, message: ChatMessage, newText: String) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: return
        viewModelScope.launch {
            telegramManager.editTelegramMessage(tdChatId, tdMsgId, newText)
                .onSuccess { _statusBanner.value = "Message edited" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to edit message" }
        }
    }

    fun forwardMessages(
        fromConversation: ConversationItem,
        messages: List<ChatMessage>,
        toConversation: ConversationItem
    ) {
        val fromTd = TelegramMapper.extractChatId(fromConversation.id) ?: return
        val toTd = TelegramMapper.extractChatId(toConversation.id) ?: return
        viewModelScope.launch {
            telegramManager.forwardTelegramMessages(fromTd, toTd, messages.map { it.id })
                .onSuccess { _statusBanner.value = "Forwarded to ${toConversation.contactName}" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to forward messages" }
        }
    }

    fun pinMessage(conversation: ConversationItem, message: ChatMessage) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: return
        viewModelScope.launch {
            telegramManager.pinTelegramMessage(tdChatId, tdMsgId)
                .onSuccess { _statusBanner.value = "Message pinned" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to pin message" }
        }
    }

    fun unpinMessage(conversationId: String, tdMessageId: Long) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            telegramManager.unpinTelegramMessage(tdChatId, tdMessageId)
                .onSuccess { _statusBanner.value = "Message unpinned" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to unpin message" }
        }
    }

    fun searchInChat(conversationId: String, query: String) {
        inChatSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _inChatSearchMatchIds.value = emptyList()
            return
        }
        inChatSearchJob = viewModelScope.launch {
            val localIds = repository.searchIdsInConversation(conversationId, trimmed)
            _inChatSearchMatchIds.value = localIds
            delay(250L)
            val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return@launch
            val remoteIds = telegramManager.searchMessagesInChatRemote(tdChatId, trimmed)
            _inChatSearchMatchIds.value = (localIds + remoteIds).distinct()
        }
    }

    fun clearInChatSearch() {
        inChatSearchJob?.cancel()
        _inChatSearchMatchIds.value = emptyList()
    }

    fun searchContactsAndPublicChats(query: String) {
        newChatSearchJob?.cancel()
        newChatSearchJob = viewModelScope.launch {
            _isSearchingNewChat.value = true
            delay(180L)
            _newChatResults.value = telegramManager.searchContactsAndPublicChats(query)
            _isSearchingNewChat.value = false
        }
    }

    fun openNewChatResult(item: NewChatSearchResult, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val res = when {
                item.tdChatId != null -> telegramManager.openExistingChatById(item.tdChatId)
                item.tdUserId != null -> telegramManager.openOrCreatePrivateChat(item.tdUserId)
                else -> Result.failure(IllegalStateException("Invalid selection"))
            }
            res.onSuccess { convId -> onOpened(convId) }
                .onFailure { err -> _statusBanner.value = err.message ?: "Unable to open chat" }
        }
    }

    fun syncChatDraft(conversationId: String, draftText: String, replyToMessageId: Long? = null) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            telegramManager.syncChatDraft(tdChatId, draftText, replyToMessageId)
        }
    }

    fun sendMediaAlbum(conversation: ConversationItem, uris: List<Uri>, caption: String = "") {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendMediaAlbum(tdChatId, uris, caption)
                .onSuccess { _statusBanner.value = "Sent ${uris.size} items" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Failed to send album" }
        }
    }

    fun votePoll(conversation: ConversationItem, message: ChatMessage, optionIds: IntArray) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: return
        viewModelScope.launch {
            telegramManager.votePoll(tdChatId, tdMsgId, optionIds)
                .onFailure { err -> _statusBanner.value = err.message ?: "Unable to vote on poll" }
        }
    }

    fun sendPoll(
        conversation: ConversationItem,
        question: String,
        options: List<String>,
        isAnonymous: Boolean,
        allowsMultipleAnswers: Boolean
    ) {
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            telegramManager.sendPoll(tdChatId, question, options, isAnonymous, allowsMultipleAnswers)
                .onSuccess { _statusBanner.value = "Poll created" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Unable to create poll" }
        }
    }

    fun findUnreadMentions(conversationId: String, onResult: (List<Long>) -> Unit) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            val ids = telegramManager.findUnreadMentionMessageIds(tdChatId)
            onResult(ids)
        }
    }

    fun setChatAutoDeleteTime(conversationId: String, seconds: Int) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            telegramManager.setChatAutoDeleteTime(tdChatId, seconds)
                .onSuccess {
                    _statusBanner.value = when (seconds) {
                        0 -> "Auto-delete disabled"
                        86_400 -> "Auto-delete set to 24 hours"
                        604_800 -> "Auto-delete set to 7 days"
                        2_592_000 -> "Auto-delete set to 30 days"
                        else -> "Auto-delete timer updated"
                    }
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Unable to change auto-delete timer" }
        }
    }

    fun loadMessageThreadComments(conversationId: String, tdMessageId: Long) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            _threadComments.value = telegramManager.fetchMessageThreadComments(tdChatId, tdMessageId)
        }
    }

    fun clearThreadComments() {
        _threadComments.value = emptyList()
    }

    fun loadMessageViewers(conversationId: String, tdMessageId: Long) {
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        viewModelScope.launch {
            _messageViewers.value = telegramManager.fetchMessageViewers(tdChatId, tdMessageId)
        }
    }

    fun clearMessageViewers() {
        _messageViewers.value = emptyList()
    }

    fun refreshStorageSummary() {
        viewModelScope.launch {
            _storageSummary.value = telegramManager.fetchStorageSummary()
        }
    }

    fun optimizeTdlibStorage() {
        viewModelScope.launch {
            val updated = telegramManager.optimizeTdlibCache()
            if (updated != null) {
                _storageSummary.value = updated
            }
            _statusBanner.value = "Telegram cache optimized"
        }
    }

    fun translateMessage(conversationId: String, message: ChatMessage) {
        if (message.text.isBlank()) return
        val tdChatId = TelegramMapper.extractChatId(conversationId) ?: return
        val tdMsgId = TelegramMapper.extractMessageId(message.id) ?: 0L
        viewModelScope.launch {
            telegramManager.translateMessage(tdChatId, tdMsgId, message.text)
                .onSuccess { translated ->
                    _translatedMessages.value = _translatedMessages.value + (message.id to translated)
                }
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "Translation unavailable for this message"
                }
        }
    }

    fun openSneakPeek(conversation: ConversationItem) {
        _sneakPeekConversation.value = conversation
        _sneakPeekMessages.value = emptyList()
        val tdChatId = TelegramMapper.extractChatId(conversation.id) ?: return
        viewModelScope.launch {
            _sneakPeekMessages.value = telegramManager.fetchSneakPeekMessages(tdChatId, limit = 12)
        }
    }

    fun closeSneakPeek() {
        _sneakPeekConversation.value = null
        _sneakPeekMessages.value = emptyList()
    }

    fun prefetchThumbnails(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            TelegramMediaDecoder.prefetchBitmaps(paths, maxDimPx = 640)
        }
    }

    override fun onCleared() {
        voicePlayer.release()
        super.onCleared()
    }
}
