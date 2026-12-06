package com.omnichat.app.integration.telegram

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.omnichat.app.LumaApplication
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.data.repository.TelegramChatUpsertEntry
import com.omnichat.app.notifications.LumaNotificationCenter
import com.omnichat.app.notifications.NotificationScheduleEvaluator
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.parseFormattedOutgoingText
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.buildAvatarInitials
import io.github.tdlibandroid.ktx.TdClient
import io.github.tdlibandroid.ktx.TdException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class PreparedUploadFile(
    val localPath: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long
)

/**
 * Isolated integration manager handling official TDLib lifecycle, authentication,
 * prioritized deduplicated media downloads, read receipts, and text/attachment sends.
 */
class TelegramIntegrationManager(
    private val context: Context,
    private val repository: OmniChatRepository,
    private val credentialsStore: TelegramCredentialsStore = TelegramCredentialsStore(context)
) {
    private val scopeExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught Telegram coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + scopeExceptionHandler)
    private val lastReadOutboxByChat = ConcurrentHashMap<Long, Long>()
    private val fileCache = ConcurrentHashMap<Int, TelegramFileState>()
    private val lastFileEmitMs = ConcurrentHashMap<Int, Long>()
    private val loadingOlderChats = ConcurrentHashMap.newKeySet<Long>()
    private val syncingInitialChats = ConcurrentHashMap.newKeySet<Long>()
    private val syncedSessionChats = ConcurrentHashMap.newKeySet<Long>()
    private val exhaustedChats = ConcurrentHashMap.newKeySet<Long>()
    private val groupChatIds = ConcurrentHashMap.newKeySet<Long>()
    private val senderProfileCache = ConcurrentHashMap<String, TelegramSenderProfile>()
    private val interactiveFileIds = ConcurrentHashMap.newKeySet<Int>()
    private val activePriorityDownloads = ConcurrentHashMap.newKeySet<Int>()
    private val lastSpeedSampleMs = ConcurrentHashMap<Int, Long>()
    private val lastSpeedBytes = ConcurrentHashMap<Int, Long>()
    private val pendingDbFileUpdates = ConcurrentHashMap<Int, String>()
    private val pendingChatLastUpdates = ConcurrentHashMap<Long, TdApi.Message?>()
    private val seenAlertMessageIds = ConcurrentHashMap.newKeySet<Long>()

    @Volatile
    private var activeOpenChatId: Long? = null

    @Volatile
    private var isBulkSyncingChats: Boolean = false

    private val _state = MutableStateFlow(TelegramUiState())
    val state: StateFlow<TelegramUiState> = _state.asStateFlow()

    private val _myProfile = MutableStateFlow<MyTelegramProfile?>(null)
    val myProfile: StateFlow<MyTelegramProfile?> = _myProfile.asStateFlow()

    private val _fileStates = MutableStateFlow<Map<Int, TelegramFileState>>(emptyMap())
    val fileStates: StateFlow<Map<Int, TelegramFileState>> = _fileStates.asStateFlow()

    private val _loadingHistoryChatIds = MutableStateFlow<Set<Long>>(emptySet())
    val loadingHistoryChatIds: StateFlow<Set<Long>> = _loadingHistoryChatIds.asStateFlow()

    private val _chatActionLabels = MutableStateFlow<Map<Long, String>>(emptyMap())
    val chatActionLabels: StateFlow<Map<Long, String>> = _chatActionLabels.asStateFlow()

    private val _chatPresenceLabels = MutableStateFlow<Map<Long, String>>(emptyMap())
    val chatPresenceLabels: StateFlow<Map<Long, String>> = _chatPresenceLabels.asStateFlow()

    private val _pinnedMessagesByChat = MutableStateFlow<Map<Long, Pair<Long, String>>>(emptyMap())
    val pinnedMessagesByChat: StateFlow<Map<Long, Pair<Long, String>>> = _pinnedMessagesByChat.asStateFlow()

    private val _fileDownloadFailures = MutableSharedFlow<Pair<Int, String?>>(extraBufferCapacity = 32)
    val fileDownloadFailures: SharedFlow<Pair<Int, String?>> = _fileDownloadFailures.asSharedFlow()

    private val _chatFolders = MutableStateFlow<List<TelegramChatFolder>>(emptyList())
    val chatFolders: StateFlow<List<TelegramChatFolder>> = _chatFolders.asStateFlow()

    private val _activeStoryChats = MutableStateFlow<List<ActiveStoryChatItem>>(emptyList())
    val activeStoryChats: StateFlow<List<ActiveStoryChatItem>> = _activeStoryChats.asStateFlow()

    private val userIdToChatIds = ConcurrentHashMap<Long, MutableSet<Long>>()
    private val chatActionExpiryJobs = ConcurrentHashMap<Long, Job>()
    private val lastDraftActionSentMs = ConcurrentHashMap<Long, Long>()
    @Volatile
    private var currentUserId: Long = 0L

    @Volatile
    private var client: TdClient? = null
    private var updatesJob: Job? = null
    private var errorsJob: Job? = null
    private var fileDbFlushJob: Job? = null
    private var fileStateFlushJob: Job? = null
    private var chatUpdateFlushJob: Job? = null

    init {
        val hasHint = credentialsStore.hasStoredCredentialsHint()
        if (hasHint) {
            _state.update { it.copy(hasCredentials = true, authStep = TelegramAuthStep.Initializing) }
        }
        scope.launch {
            refreshCredentialStatus()
        }
    }

    fun refreshCredentialStatus() {
        val creds = credentialsStore.loadCredentials()
        _state.update { current ->
            current.copy(
                hasCredentials = creds.isValid,
                credentialsFromSecretsFile = creds.fromBuildSecrets,
                savedApiId = creds.apiId,
                errorMessage = creds.loadError ?: current.errorMessage,
                authStep = if (!creds.isValid && client == null) {
                    TelegramAuthStep.CredentialsMissing
                } else {
                    current.authStep
                }
            )
        }
        if (creds.isValid && client == null) {
            startClient(creds)
        }
    }

    suspend fun awaitReady(timeoutMs: Long = 10_000L): Boolean {
        if (_state.value.authStep is TelegramAuthStep.Ready) return true
        refreshCredentialStatus()
        if (_state.value.authStep is TelegramAuthStep.Ready) return true
        return withTimeoutOrNull(timeoutMs) {
            state.first { it.authStep is TelegramAuthStep.Ready }
            true
        } ?: false
    }

    fun saveCredentialsAndConnect(apiIdText: String, apiHash: String) {
        val parsedId = apiIdText.trim().toIntOrNull()
        val cleanHash = apiHash.trim()
        if (parsedId == null || parsedId <= 0 || cleanHash.isEmpty()) {
            _state.update {
                it.copy(errorMessage = "Enter a valid numeric api_id and non-empty api_hash from my.telegram.org.")
            }
            return
        }

        _state.update { it.copy(isBusy = true, errorMessage = null) }
        scope.launch {
            runCatching {
                credentialsStore.saveRuntimeCredentials(parsedId, cleanHash)
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false, errorMessage = err.message ?: "Failed to encrypt credentials.") }
                return@launch
            }

            shutdownClient()
            refreshCredentialStatus()
            _state.update { it.copy(isBusy = false) }
        }
    }

    private fun startClient(creds: TelegramApiCredentials) {
        if (!creds.isValid || client != null) return

        _state.update {
            it.copy(
                authStep = TelegramAuthStep.Initializing,
                connectionLabel = "Connecting...",
                isBusy = true,
                errorMessage = null
            )
        }

        val tdlibDir = "${context.applicationContext.filesDir.absolutePath}/tdlib"
        val newClient = TdClient(
            filesDir = tdlibDir,
            verbosityLevel = 1,
            apiId = creds.apiId,
            apiHash = creds.apiHash
        )
        client = newClient

        updatesJob = scope.launch {
            newClient.updates.collect { update ->
                try {
                    handleUpdate(newClient, update)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed handling TDLib update ${update.javaClass.simpleName}", t)
                }
            }
        }
        errorsJob = scope.launch {
            newClient.errors.collect { throwable ->
                Log.e(TAG, "TDLib init error", throwable)
                _state.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = TelegramMapper.formatTelegramError(throwable)
                    )
                }
            }
        }

        newClient.init()
    }

    private suspend fun handleUpdate(tdClient: TdClient, update: TdApi.Update) {
        when (update) {
            is TdApi.UpdateAuthorizationState -> handleAuthState(tdClient, update.authorizationState)
            is TdApi.UpdateConnectionState -> handleConnectionState(update.state)
            is TdApi.UpdateFile -> handleFileUpdate(update.file)
            is TdApi.UpdateChatReadOutbox -> {
                lastReadOutboxByChat[update.chatId] = update.lastReadOutboxMessageId
                repository.markTelegramOutboxRead(update.chatId, update.lastReadOutboxMessageId)
            }
            is TdApi.UpdateMessageInteractionInfo -> {
                val json = TelegramMapper.extractReactions(update.interactionInfo)
                scope.launch {
                    runCatching {
                        repository.updateTelegramMessageReactions(update.chatId, update.messageId, json)
                    }
                }
            }
            is TdApi.UpdateDeleteMessages -> {
                if (!update.fromCache && update.isPermanent && update.messageIds != null) {
                    val storedIds = update.messageIds.map { TelegramMapper.messageIdFor(update.chatId, it) }
                    scope.launch {
                        runCatching { repository.deleteMessagesByIds(storedIds) }
                    }
                }
            }
            is TdApi.UpdateMessageContent -> {
                val editedText = when (val c = update.newContent) {
                    is TdApi.MessagePhoto -> c.caption?.text?.trim().orEmpty()
                    is TdApi.MessageVideo -> c.caption?.text?.trim().orEmpty()
                    is TdApi.MessageDocument -> c.caption?.text?.trim().orEmpty()
                    is TdApi.MessageAudio -> c.caption?.text?.trim().orEmpty()
                    is TdApi.MessageVoiceNote -> c.caption?.text?.trim().orEmpty()
                    else -> TelegramMapper.extractMessagePreview(c)
                }
                scope.launch {
                    val refreshed = runCatching {
                        tdClient.send(TdApi.GetMessage(update.chatId, update.messageId))
                    }.getOrNull()
                    if (refreshed != null) {
                        val lastRead = lastReadOutboxByChat[update.chatId] ?: 0L
                        val profiles = resolveGroupSenderProfiles(tdClient, update.chatId, listOf(refreshed))
                        repository.upsertTelegramMessages(listOf(refreshed), lastRead, profiles)
                    } else {
                        runCatching {
                            repository.updateTelegramMessageEdited(update.chatId, update.messageId, editedText)
                        }
                    }
                }
            }
            is TdApi.UpdateMessageEdited -> {
                scope.launch {
                    runCatching {
                        val refreshed = runCatching { tdClient.send(TdApi.GetMessage(update.chatId, update.messageId)) }.getOrNull()
                        if (refreshed != null) {
                            val lastRead = lastReadOutboxByChat[update.chatId] ?: 0L
                            val profiles = resolveGroupSenderProfiles(tdClient, update.chatId, listOf(refreshed))
                            repository.upsertTelegramMessages(listOf(refreshed), lastRead, profiles)
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "UpdateMessageEdited sync failed", err)
                    }
                }
            }
            is TdApi.UpdateChatDraftMessage -> {
                val draft = (update.draftMessage?.content as? TdApi.DraftMessageContentText)?.text?.text
                scope.launch {
                    runCatching { repository.updateTelegramChatDraft(update.chatId, draft) }
                }
            }
            is TdApi.UpdateChatFolders -> {
                val folders = update.chatFolders.orEmpty().mapNotNull { info ->
                    val title = info.name?.text?.text?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    TelegramChatFolder(id = info.id, title = title)
                }
                _chatFolders.value = folders
                if (folders.isNotEmpty()) {
                    scope.launch { preloadFolderChats(tdClient, folders) }
                }
            }
            is TdApi.UpdateChatActiveStories -> {
                val active = update.activeStories
                val storyIds = active.stories?.map { it.storyId }.orEmpty()
                scope.launch {
                    if (storyIds.isEmpty()) {
                        _activeStoryChats.update { list -> list.filterNot { it.chatId == active.chatId } }
                    } else {
                        val chat = runCatching { tdClient.send(TdApi.GetChat(active.chatId)) }.getOrNull()
                        val title = chat?.title?.takeIf { it.isNotBlank() } ?: "Story"
                        val smallPhoto = chat?.photo?.small
                        val avatarPath = TelegramMapper.completedPathOf(smallPhoto)
                        if (smallPhoto != null && avatarPath == null && smallPhoto.id > 0) {
                            requestFileDownload(smallPhoto.id, priority = 14)
                        }
                        val unreadStories = active.stories?.count { it.storyId > active.maxReadStoryId } ?: storyIds.size
                        val item = ActiveStoryChatItem(
                            chatId = active.chatId,
                            chatTitle = title,
                            avatarInitials = buildAvatarInitials(title),
                            avatarLocalPath = avatarPath,
                            unreadCount = unreadStories,
                            storyIds = storyIds
                        )
                        _activeStoryChats.update { list ->
                            (list.filterNot { it.chatId == active.chatId } + item)
                                .sortedByDescending { it.unreadCount }
                                .take(20)
                        }
                    }
                }
            }
            is TdApi.UpdateMessageIsPinned -> {
                scope.launch {
                    runCatching {
                        repository.updateTelegramMessagePinned(update.chatId, update.messageId, update.isPinned)
                        refreshPinnedMessageForChat(tdClient, update.chatId)
                    }
                }
            }
            is TdApi.UpdateChatAction -> {
                val senderUserId = (update.senderId as? TdApi.MessageSenderUser)?.userId
                if (senderUserId == null || senderUserId != currentUserId) {
                    val actionLabel = TelegramMapper.formatChatActionLabel(update.action)
                    if (actionLabel != null) {
                        _chatActionLabels.update { it + (update.chatId to actionLabel) }
                        chatActionExpiryJobs.remove(update.chatId)?.cancel()
                        chatActionExpiryJobs[update.chatId] = scope.launch {
                            delay(5500L)
                            _chatActionLabels.update { it - update.chatId }
                        }
                    } else {
                        chatActionExpiryJobs.remove(update.chatId)?.cancel()
                        _chatActionLabels.update { it - update.chatId }
                    }
                }
            }
            is TdApi.UpdateUserStatus -> {
                val label = TelegramMapper.formatUserStatusLabel(update.status)
                val linkedChats = userIdToChatIds[update.userId]?.toList().orEmpty()
                if (linkedChats.isNotEmpty()) {
                    _chatPresenceLabels.update { current ->
                        val next = current.toMutableMap()
                        linkedChats.forEach { cid ->
                            if (label != null) next[cid] = label else next.remove(cid)
                        }
                        next
                    }
                }
            }
            is TdApi.UpdateNewMessage -> {
                if (_state.value.authStep is TelegramAuthStep.Ready) {
                    val msg = update.message
                    if (!msg.isOutgoing && !isBulkSyncingChats) {
                        val msgMillis = msg.date.toLong() * 1000L
                        if (msgMillis >= System.currentTimeMillis() - 90_000L && seenAlertMessageIds.add(msg.id)) {
                            scope.launch {
                                runCatching { dispatchIncomingMessageAlert(tdClient, msg) }
                                    .onFailure { Log.w(TAG, "Incoming alert failed", it) }
                            }
                        }
                    }
                    if (msg.chatId == activeOpenChatId) {
                        scope.launch {
                            runCatching {
                                val chat = runCatching { tdClient.send(TdApi.GetChat(msg.chatId)) }.getOrNull()
                                if (chat != null) {
                                    recordChatType(chat)
                                    lastReadOutboxByChat[chat.id] = chat.lastReadOutboxMessageId
                                    val profiles = resolveGroupSenderProfiles(tdClient, chat.id, listOf(msg))
                                    val senderKey = TelegramMapper.senderKeyOf(msg.senderId)
                                    val senderProfile = senderKey?.let { profiles[it] }
                                    repository.upsertTelegramChat(chat, msg, senderProfile)
                                    enqueueChatAvatarPrefetch(chat)
                                    enqueueMessageMediaPrefetch(
                                        TelegramMapper.mapMessageToEntity(msg, chat.lastReadOutboxMessageId, senderProfile)
                                    )
                                } else {
                                    val lastRead = lastReadOutboxByChat[msg.chatId] ?: 0L
                                    val profiles = resolveGroupSenderProfiles(tdClient, msg.chatId, listOf(msg))
                                    val inserted = repository.upsertTelegramMessages(listOf(msg), lastRead, profiles)
                                    inserted.forEach { enqueueMessageMediaPrefetch(it) }
                                }
                            }.onFailure { err ->
                                Log.w(TAG, "Active chat message update failed", err)
                            }
                        }
                    } else if (!isBulkSyncingChats) {
                        enqueueCoalescedChatUpdate(tdClient, msg.chatId, msg)
                    }
                }
            }
            is TdApi.UpdateChatLastMessage -> {
                if (_state.value.authStep is TelegramAuthStep.Ready && !isBulkSyncingChats) {
                    enqueueCoalescedChatUpdate(tdClient, update.chatId, update.lastMessage)
                }
            }
        }
    }

    private fun enqueueCoalescedChatUpdate(tdClient: TdClient, chatId: Long, lastMessage: TdApi.Message?) {
        pendingChatLastUpdates[chatId] = lastMessage
        if (chatUpdateFlushJob?.isActive == true) return
        chatUpdateFlushJob = scope.launch {
            delay(CHAT_UPDATE_COALESCE_MS)
            val snapshot = HashMap<Long, TdApi.Message?>(pendingChatLastUpdates.size)
            for (k in pendingChatLastUpdates.keys.toList()) {
                if (pendingChatLastUpdates.containsKey(k)) {
                    snapshot[k] = pendingChatLastUpdates.remove(k)
                }
            }
            if (snapshot.isEmpty()) return@launch
            val entries = ArrayList<TelegramChatUpsertEntry>(snapshot.size)
            val prefetched = ArrayList<TdApi.Chat>(snapshot.size)
            snapshot.entries.chunked(8).forEach { chunk ->
                val hideUnstarted = repository.customization.value.hideUnstartedChats
                val resolved = coroutineScope {
                    chunk.map { (cId, msg) ->
                        async {
                            val chat = runCatching { tdClient.send(TdApi.GetChat(cId)) }.getOrNull() ?: return@async null
                            val effectiveLast = msg ?: chat.lastMessage
                            if (hideUnstarted && !hasStartedConversation(effectiveLast)) {
                                return@async null
                            }
                            recordChatType(chat)
                            lastReadOutboxByChat[chat.id] = chat.lastReadOutboxMessageId
                            val latestMsg = effectiveLast
                            val senderProfile = if (latestMsg != null && groupChatIds.contains(chat.id)) {
                                val profiles = resolveGroupSenderProfiles(tdClient, chat.id, listOf(latestMsg))
                                TelegramMapper.senderKeyOf(latestMsg.senderId)?.let { profiles[it] }
                            } else {
                                null
                            }
                            chat to TelegramChatUpsertEntry(chat, latestMsg, senderProfile)
                        }
                    }.awaitAll().filterNotNull()
                }
                resolved.forEach { (chat, entry) ->
                    prefetched.add(chat)
                    entries.add(entry)
                }
            }
            if (entries.isNotEmpty()) {
                runCatching {
                    repository.upsertTelegramChatsBatch(entries)
                    prefetched.forEach { enqueueChatAvatarPrefetch(it) }
                }.onFailure { err ->
                    Log.w(TAG, "Coalesced chat upsert failed", err)
                }
            }
        }
    }

    private suspend fun handleFileUpdate(file: TdApi.File?) {
        if (file == null || file.id <= 0) return
        val local = file.local
        val isCompleted = local?.isDownloadingCompleted == true && !local.path.isNullOrBlank()
        val isDownloading = local?.isDownloadingActive == true
        val expected = file.expectedSize.takeIf { it > 0L } ?: file.size
        val downloaded = local?.downloadedPrefixSize?.takeIf { it > 0L } ?: (local?.downloadedSize ?: 0L)

        val now = System.currentTimeMillis()
        val prev = fileCache[file.id]
        val computedSpeed: Long = if (isDownloading && !isCompleted) {
            val prevSampleMs = lastSpeedSampleMs[file.id]
            val prevSampleBytes = lastSpeedBytes[file.id] ?: downloaded
            if (prevSampleMs == null) {
                lastSpeedSampleMs[file.id] = now
                lastSpeedBytes[file.id] = downloaded
                prev?.speedBytesPerSec ?: 0L
            } else {
                val deltaMs = now - prevSampleMs
                val deltaBytes = downloaded - prevSampleBytes
                if (deltaMs >= 320L && deltaBytes >= 0L) {
                    lastSpeedSampleMs[file.id] = now
                    lastSpeedBytes[file.id] = downloaded
                    val instantSpeed = (deltaBytes * 1000L) / deltaMs.coerceAtLeast(1L)
                    val prevSpeed = prev?.speedBytesPerSec ?: 0L
                    if (prevSpeed > 0L) (prevSpeed * 3L + instantSpeed * 7L) / 10L else instantSpeed
                } else {
                    prev?.speedBytesPerSec ?: 0L
                }
            }
        } else {
            lastSpeedSampleMs.remove(file.id)
            lastSpeedBytes.remove(file.id)
            0L
        }

        val next = TelegramFileState(
            fileId = file.id,
            localPath = if (isCompleted) local?.path else prev?.localPath,
            isDownloading = isDownloading,
            isCompleted = isCompleted,
            downloadedBytes = downloaded,
            expectedBytes = expected,
            speedBytesPerSec = computedSpeed
        )
        fileCache[file.id] = next

        val lastEmit = lastFileEmitMs[file.id] ?: 0L
        val isInteractive = interactiveFileIds.contains(file.id) || activePriorityDownloads.contains(file.id)
        val throttleMs = if (isInteractive) INTERACTIVE_FILE_UI_THROTTLE_MS else FILE_UI_THROTTLE_MS
        val minDelta = if (isInteractive) 0.01f else 0.04f
        val completionJustFinished = isCompleted && prev?.isCompleted != true
        val shouldEmitUi = completionJustFinished ||
            prev == null ||
            prev.isDownloading != isDownloading ||
            (now - lastEmit >= throttleMs && (abs(next.progress - prev.progress) >= minDelta || (isInteractive && now - lastEmit >= 300L)))

        if (shouldEmitUi) {
            lastFileEmitMs[file.id] = now
            scheduleFileStateEmit(immediate = isInteractive && (completionJustFinished || prev?.isDownloading != isDownloading))
        }

        if (isCompleted || !isDownloading) {
            activePriorityDownloads.remove(file.id)
        }

        if (completionJustFinished && !next.localPath.isNullOrBlank()) {
            val completedPath = next.localPath
            interactiveFileIds.remove(file.id)
            activePriorityDownloads.remove(file.id)
            senderProfileCache.entries.forEach { entry ->
                if (entry.value.avatarFileId == file.id) {
                    entry.setValue(entry.value.copy(avatarLocalPath = completedPath))
                }
            }
            _myProfile.update { current ->
                when {
                    current == null -> null
                    current.smallPhotoFileId == file.id && current.bigPhotoFileId == file.id ->
                        current.copy(smallPhotoLocalPath = completedPath, bigPhotoLocalPath = completedPath)
                    current.smallPhotoFileId == file.id -> current.copy(smallPhotoLocalPath = completedPath)
                    current.bigPhotoFileId == file.id -> current.copy(bigPhotoLocalPath = completedPath)
                    else -> current
                }
            }
            pendingDbFileUpdates[file.id] = completedPath
            scheduleDbFileFlush(immediate = isInteractive)
        }
    }

    private fun scheduleFileStateEmit(immediate: Boolean = false) {
        if (immediate) {
            fileStateFlushJob?.cancel()
            _fileStates.value = HashMap(fileCache)
            return
        }
        if (fileStateFlushJob?.isActive == true) return
        fileStateFlushJob = scope.launch {
            delay(FILE_STATE_COALESCE_MS)
            _fileStates.value = HashMap(fileCache)
        }
    }

    private fun scheduleDbFileFlush(immediate: Boolean = false) {
        if (immediate) {
            fileDbFlushJob?.cancel()
            scope.launch { flushPendingDbFiles() }
            return
        }
        if (fileDbFlushJob?.isActive == true) return
        fileDbFlushJob = scope.launch {
            delay(FILE_DB_COALESCE_MS)
            flushPendingDbFiles()
        }
    }

    private suspend fun flushPendingDbFiles() {
        if (pendingDbFileUpdates.isEmpty()) return
        val snapshot = HashMap<Int, String>(pendingDbFileUpdates.size)
        val keys = pendingDbFileUpdates.keys.toList()
        for (k in keys) {
            pendingDbFileUpdates.remove(k)?.let { snapshot[k] = it }
        }
        if (snapshot.isNotEmpty()) {
            runCatching { repository.onTelegramFilesDownloaded(snapshot) }
                .onFailure { Log.w(TAG, "flushPendingDbFiles failed", it) }
        }
    }

    private suspend fun handleAuthState(tdClient: TdClient, authState: TdApi.AuthorizationState) {
        when (authState) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                _state.update { it.copy(authStep = TelegramAuthStep.Initializing, isBusy = true) }
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                repository.updateTelegramAccountStatus("Awaiting login", "Login required")
                _state.update {
                    it.copy(
                        authStep = TelegramAuthStep.WaitPhoneNumber,
                        isBusy = false,
                        errorMessage = null
                    )
                }
            }
            is TdApi.AuthorizationStateWaitCode -> {
                _state.update {
                    it.copy(
                        authStep = TelegramAuthStep.WaitCode,
                        isBusy = false,
                        errorMessage = null
                    )
                }
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _state.update {
                    it.copy(
                        authStep = TelegramAuthStep.WaitPassword(authState.passwordHint.orEmpty()),
                        isBusy = false,
                        errorMessage = null
                    )
                }
            }
            is TdApi.AuthorizationStateReady -> {
                val me = runCatching { tdClient.send(TdApi.GetMe()) }.getOrNull()
                val label = listOfNotNull(
                    me?.firstName?.takeIf { it.isNotBlank() },
                    me?.lastName?.takeIf { it.isNotBlank() }
                ).joinToString(" ").ifEmpty { "Telegram Account" }
                val phone = me?.phoneNumber?.takeIf { it.isNotBlank() } ?: ""

                repository.updateTelegramAccountStatus(label, "Connected (TDLib)")
                _state.update {
                    it.copy(
                        authStep = TelegramAuthStep.Ready(label, phone),
                        isBusy = false,
                        errorMessage = null
                    )
                }
                scope.launch { refreshMyProfile() }
                syncMainChats()
            }
            is TdApi.AuthorizationStateLoggingOut -> {
                _state.update { it.copy(isBusy = true, connectionLabel = "Logging out...") }
            }
            is TdApi.AuthorizationStateClosed -> {
                shutdownClient()
                repository.updateTelegramAccountStatus("Not connected", "Disconnected")
                val creds = credentialsStore.loadCredentials()
                _state.update {
                    it.copy(
                        authStep = if (creds.isValid) TelegramAuthStep.WaitPhoneNumber else TelegramAuthStep.CredentialsMissing,
                        connectionLabel = "Disconnected",
                        isBusy = false
                    )
                }
            }
        }
    }

    private fun handleConnectionState(connectionState: TdApi.ConnectionState) {
        val label = when (connectionState) {
            is TdApi.ConnectionStateReady -> "Connected"
            is TdApi.ConnectionStateUpdating -> "Syncing..."
            is TdApi.ConnectionStateConnecting -> "Connecting..."
            is TdApi.ConnectionStateConnectingToProxy -> "Connecting via proxy..."
            is TdApi.ConnectionStateWaitingForNetwork -> "Waiting for network"
            else -> "Connecting..."
        }
        _state.update { it.copy(connectionLabel = label) }
        if (connectionState is TdApi.ConnectionStateReady) {
            exhaustedChats.clear()
            syncedSessionChats.clear()
            activeOpenChatId?.let { syncChatHistory(it) }
        }
    }

    fun submitPhoneNumber(phoneNumber: String) {
        val activeClient = client ?: return
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter your Telegram phone number with country code (e.g. +91...).") }
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                activeClient.awaitInit()
                activeClient.send(TdApi.SetAuthenticationPhoneNumber(cleaned, null))
            } catch (e: Exception) {
                _state.update { it.copy(isBusy = false, errorMessage = TelegramMapper.formatTelegramError(e)) }
            }
        }
    }

    fun submitAuthCode(code: String) {
        val activeClient = client ?: return
        val cleaned = code.trim()
        if (cleaned.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter the OTP code sent by Telegram.") }
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                activeClient.send(TdApi.CheckAuthenticationCode(cleaned))
            } catch (e: Exception) {
                _state.update { it.copy(isBusy = false, errorMessage = TelegramMapper.formatTelegramError(e)) }
            }
        }
    }

    fun submitPassword(password: String) {
        val activeClient = client ?: return
        if (password.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter your 2-step verification password.") }
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                activeClient.send(TdApi.CheckAuthenticationPassword(password))
            } catch (e: Exception) {
                _state.update { it.copy(isBusy = false, errorMessage = TelegramMapper.formatTelegramError(e)) }
            }
        }
    }

    fun syncMainChats() {
        val activeClient = client ?: return
        if (_state.value.authStep !is TelegramAuthStep.Ready) return
        scope.launch {
            isBulkSyncingChats = true
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                for (round in 0 until 3) {
                    try {
                        activeClient.send(TdApi.LoadChats(TdApi.ChatListMain(), 50))
                    } catch (e: TdException) {
                        if (e.code == 404) break else throw e
                    }
                }

                val chats = activeClient.send(TdApi.GetChats(TdApi.ChatListMain(), 100))
                val ids = chats.chatIds?.toList().orEmpty()
                val fetchedChats = ArrayList<TdApi.Chat>(ids.size)
                ids.chunked(24).forEach { batchIds ->
                    val batchEntries = ArrayList<TelegramChatUpsertEntry>(batchIds.size)
                    batchIds.chunked(8).forEach { rpcChunk ->
                        val chunkChats = coroutineScope {
                            rpcChunk.map { chatId ->
                                async { runCatching { activeClient.send(TdApi.GetChat(chatId)) }.getOrNull() }
                            }.awaitAll().filterNotNull()
                        }
                        val hideUnstarted = repository.customization.value.hideUnstartedChats
                        chunkChats.forEach { chat ->
                            val lastMsg = chat.lastMessage
                            if (hideUnstarted && !hasStartedConversation(lastMsg)) {
                                return@forEach
                            }
                            recordChatType(chat)
                            lastReadOutboxByChat[chat.id] = chat.lastReadOutboxMessageId
                            val cachedProfile = if (lastMsg != null && groupChatIds.contains(chat.id)) {
                                TelegramMapper.senderKeyOf(lastMsg.senderId)?.let { senderProfileCache[it] }
                            } else {
                                null
                            }
                            batchEntries.add(TelegramChatUpsertEntry(chat, lastMsg, cachedProfile))
                            fetchedChats.add(chat)
                        }
                    }
                    if (batchEntries.isNotEmpty()) {
                        repository.upsertTelegramChatsBatch(batchEntries)
                    }
                }
                fetchedChats.take(60).forEach { enqueueChatAvatarPrefetch(it) }
                scope.launch {
                    runCatching { activeClient.send(TdApi.LoadActiveStories(TdApi.StoryListMain())) }
                    syncTelegramContacts()
                }
                _state.update { it.copy(isBusy = false) }
            } catch (e: Exception) {
                Log.w(TAG, "syncMainChats failed", e)
                _state.update {
                    it.copy(isBusy = false, errorMessage = TelegramMapper.formatTelegramError(e))
                }
            } finally {
                isBulkSyncingChats = false
            }
        }
    }

    fun syncChatHistory(tdChatId: Long, force: Boolean = false, ghostMode: Boolean = false) {
        val activeClient = client ?: return
        if (_state.value.authStep !is TelegramAuthStep.Ready) return
        activeOpenChatId = tdChatId
        exhaustedChats.remove(tdChatId)
        if (!syncingInitialChats.add(tdChatId)) return

        scope.launch {
            var markedLoading = false
            try {
                if (!ghostMode) {
                    runCatching { activeClient.send(TdApi.OpenChat(tdChatId)) }
                }
                refreshChatPresenceAndPinned(activeClient, tdChatId)
                val convId = TelegramMapper.conversationIdFor(tdChatId)
                val cachedCount = repository.getMessageCount(convId)
                if (!force && syncedSessionChats.contains(tdChatId) && cachedCount >= 25) {
                    return@launch
                }
                if (cachedCount < 20) {
                    markedLoading = true
                    _loadingHistoryChatIds.update { it + tdChatId }
                }

                val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
                val lastReadOutbox = chat?.lastReadOutboxMessageId ?: lastReadOutboxByChat[tdChatId] ?: 0L
                if (chat != null) {
                    recordChatType(chat)
                    lastReadOutboxByChat[tdChatId] = lastReadOutbox
                }

                // TDLib returns locally cached items first when onlyLocal=false; loop backwards
                // from the oldest returned messageId so full server history streams cleanly.
                var fromMessageId = 0L
                var totalSynced = 0
                var emptyRetryCount = 0
                val seenIds = HashSet<Long>()

                for (page in 0 until MAX_INITIAL_HISTORY_PAGES) {
                    val history = activeClient.send(
                        TdApi.GetChatHistory(tdChatId, fromMessageId, 0, HISTORY_PAGE_SIZE, false)
                    )
                    val rawList = history.messages?.toList().orEmpty()
                    if (rawList.isEmpty()) {
                        if (emptyRetryCount < 3) {
                            emptyRetryCount++
                            delay(250L)
                            continue
                        }
                        if (_state.value.connectionLabel == "Connected") {
                            exhaustedChats.add(tdChatId)
                        }
                        break
                    }
                    emptyRetryCount = 0

                    val fresh = rawList.filter { seenIds.add(it.id) }
                    if (fresh.isNotEmpty()) {
                        val senderProfiles = resolveGroupSenderProfiles(activeClient, tdChatId, fresh)
                        val persisted = repository.upsertTelegramMessages(fresh, lastReadOutbox, senderProfiles)
                        persisted.forEach { enqueueMessageMediaPrefetch(it) }
                        totalSynced += fresh.size

                        val msgIds = fresh.map { it.id }.toLongArray()
                        if (!ghostMode) {
                            runCatching {
                                activeClient.send(TdApi.ViewMessages(tdChatId, msgIds, null, true))
                            }
                        }
                    }

                    val oldestId = rawList.lastOrNull()?.id ?: fresh.minOfOrNull { it.id } ?: 0L
                    Log.i(
                        TAG,
                        "syncChatHistory chat=$tdChatId page=$page from=$fromMessageId got=${rawList.size} fresh=${fresh.size} oldest=$oldestId total=$totalSynced"
                    )
                    if (oldestId <= 0L || oldestId == fromMessageId) break
                    fromMessageId = oldestId
                    if (totalSynced >= INITIAL_HISTORY_TARGET) break
                }
                if (totalSynced > 0 || repository.getMessageCount(convId) >= 25) {
                    syncedSessionChats.add(tdChatId)
                }
            } catch (e: Exception) {
                Log.w(TAG, "syncChatHistory failed for chat=$tdChatId", e)
            } finally {
                if (markedLoading) {
                    _loadingHistoryChatIds.update { it - tdChatId }
                }
                syncingInitialChats.remove(tdChatId)
            }
        }
    }

    fun onChatClosed(tdChatId: Long) {
        if (activeOpenChatId == tdChatId) {
            activeOpenChatId = null
        }
        val activeClient = client ?: return
        scope.launch {
            runCatching { activeClient.send(TdApi.CloseChat(tdChatId)) }
        }
    }

    fun loadOlderChatHistory(tdChatId: Long, oldestMessageId: Long, forceRetry: Boolean = false) {
        val activeClient = client ?: return
        if (_state.value.authStep !is TelegramAuthStep.Ready) return
        if (oldestMessageId <= 0L) return
        if (forceRetry) {
            exhaustedChats.remove(tdChatId)
        } else if (exhaustedChats.contains(tdChatId)) {
            return
        }
        if (!loadingOlderChats.add(tdChatId)) return

        _loadingHistoryChatIds.update { it + tdChatId }
        scope.launch {
            try {
                val lastReadOutbox = lastReadOutboxByChat[tdChatId] ?: 0L
                var cursorId = oldestMessageId
                var loadedCount = 0
                var retries = 0

                for (page in 0 until 4) {
                    val history = activeClient.send(
                        TdApi.GetChatHistory(tdChatId, cursorId, 0, HISTORY_PAGE_SIZE, false)
                    )
                    val rawList = history.messages?.toList().orEmpty()
                    val batch = rawList.filter { it.id < cursorId }
                    if (batch.isEmpty()) {
                        if (rawList.isEmpty() && retries < 2) {
                            retries++
                            delay(250L)
                            continue
                        }
                        if (_state.value.connectionLabel == "Connected") {
                            exhaustedChats.add(tdChatId)
                        }
                        break
                    }
                    retries = 0
                    val senderProfiles = resolveGroupSenderProfiles(activeClient, tdChatId, batch)
                    val persisted = repository.upsertTelegramMessages(batch, lastReadOutbox, senderProfiles)
                    persisted.forEach { enqueueMessageMediaPrefetch(it) }
                    loadedCount += batch.size
                    cursorId = batch.lastOrNull()?.id ?: batch.minOf { it.id }
                    Log.i(TAG, "loadOlderChatHistory chat=$tdChatId page=$page got=${rawList.size} batch=${batch.size} nextCursor=$cursorId")
                }
                if (loadedCount == 0 && retries >= 2 && _state.value.connectionLabel == "Connected") {
                    exhaustedChats.add(tdChatId)
                }
            } catch (e: Exception) {
                Log.w(TAG, "loadOlderChatHistory failed for chat=$tdChatId", e)
            } finally {
                loadingOlderChats.remove(tdChatId)
                _loadingHistoryChatIds.update { it - tdChatId }
            }
        }
    }

    /**
     * Deduplicated, prioritized asynchronous file download via TDLib (`DownloadFile`).
     */
    fun requestFileDownload(fileId: Int, priority: Int = 24, forceEvenIfCached: Boolean = false) {
        if (fileId <= 0) return
        val activeClient = client ?: return
        if (priority >= 24 || forceEvenIfCached) {
            interactiveFileIds.add(fileId)
        }
        val clampedPriority = priority.coerceIn(1, 32)
        if (clampedPriority >= 30 || forceEvenIfCached) {
            activePriorityDownloads.add(fileId)
        } else if (activePriorityDownloads.isNotEmpty() && clampedPriority < 24) {
            // Defer low-priority prefetches while a user-initiated max-speed download is active
            return
        }
        val existing = fileCache[fileId]
        if (!forceEvenIfCached && existing != null) {
            val cachedPath = existing.localPath
            if (existing.isCompleted && !cachedPath.isNullOrBlank() && File(cachedPath).exists()) {
                activePriorityDownloads.remove(fileId)
                return
            }
            if (existing.isDownloading && clampedPriority < 30) {
                return
            }
        }

        val pending = (existing ?: TelegramFileState(fileId)).copy(isDownloading = true, isCompleted = false)
        fileCache[fileId] = pending
        if (lastSpeedSampleMs[fileId] == null) {
            lastSpeedSampleMs[fileId] = System.currentTimeMillis()
            lastSpeedBytes[fileId] = pending.downloadedBytes
        }
        if (clampedPriority >= 20 || forceEvenIfCached) {
            scheduleFileStateEmit(immediate = forceEvenIfCached || clampedPriority >= 30)
        }

        scope.launch {
            runCatching {
                val result = activeClient.send(TdApi.DownloadFile(fileId, clampedPriority, 0L, 0L, false))
                handleFileUpdate(result)
            }.onFailure { err ->
                Log.w(TAG, "DownloadFile failed for id=$fileId", err)
                interactiveFileIds.remove(fileId)
                activePriorityDownloads.remove(fileId)
                lastSpeedSampleMs.remove(fileId)
                lastSpeedBytes.remove(fileId)
                fileCache[fileId]?.let { stale ->
                    fileCache[fileId] = stale.copy(isDownloading = false, speedBytesPerSec = 0L)
                    scheduleFileStateEmit()
                }
                _fileDownloadFailures.tryEmit(fileId to TelegramMapper.formatTelegramError(err))
            }
        }
    }

    /**
     * Cancels an active TDLib file download immediately (`CancelDownloadFile`) and clears loading state.
     */
    fun cancelFileDownload(fileId: Int) {
        if (fileId <= 0) return
        interactiveFileIds.remove(fileId)
        activePriorityDownloads.remove(fileId)
        lastSpeedSampleMs.remove(fileId)
        lastSpeedBytes.remove(fileId)
        fileCache[fileId]?.let { existing ->
            fileCache[fileId] = existing.copy(isDownloading = false, speedBytesPerSec = 0L)
            scheduleFileStateEmit(immediate = true)
        }
        val activeClient = client ?: return
        scope.launch {
            runCatching {
                activeClient.send(TdApi.CancelDownloadFile(fileId, false))
            }.onFailure { err ->
                Log.w(TAG, "CancelDownloadFile failed for id=$fileId", err)
            }
        }
    }

    private fun recordChatType(chat: TdApi.Chat) {
        if (TelegramMapper.mapChatCategory(chat.type) == ConversationCategory.GROUPS) {
            groupChatIds.add(chat.id)
        } else {
            groupChatIds.remove(chat.id)
        }
    }

    private suspend fun resolveGroupSenderProfiles(
        tdClient: TdClient,
        tdChatId: Long,
        messages: List<TdApi.Message>
    ): Map<String, TelegramSenderProfile> {
        if (!groupChatIds.contains(tdChatId)) {
            val chat = runCatching { tdClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
            if (chat != null) recordChatType(chat)
            if (!groupChatIds.contains(tdChatId)) return emptyMap()
        }

        val result = HashMap<String, TelegramSenderProfile>()
        val uncached = LinkedHashMap<String, TdApi.MessageSender>()
        for (msg in messages) {
            if (msg.isOutgoing) continue
            val sender = msg.senderId ?: continue
            val key = TelegramMapper.senderKeyOf(sender) ?: continue
            if (result.containsKey(key) || uncached.containsKey(key)) continue

            val cached = senderProfileCache[key]
            if (cached != null) {
                if (cached.avatarFileId > 0 && cached.avatarLocalPath.isNullOrBlank()) {
                    val livePath = fileCache[cached.avatarFileId]?.takeIf { it.isCompleted }?.localPath
                    if (!livePath.isNullOrBlank()) {
                        val updated = cached.copy(avatarLocalPath = livePath)
                        senderProfileCache[key] = updated
                        result[key] = updated
                        continue
                    }
                }
                result[key] = cached
            } else {
                uncached[key] = sender
            }
        }

        if (uncached.isNotEmpty()) {
            uncached.entries.chunked(6).forEach { chunk ->
                val resolvedChunk = coroutineScope {
                    chunk.map { (key, sender) ->
                        async {
                            val profile = when (sender) {
                                is TdApi.MessageSenderUser -> {
                                    val user = runCatching { tdClient.send(TdApi.GetUser(sender.userId)) }.getOrNull()
                                    if (user != null) {
                                        val name = listOfNotNull(
                                            user.firstName?.takeIf { it.isNotBlank() },
                                            user.lastName?.takeIf { it.isNotBlank() }
                                        ).joinToString(" ").ifBlank { "Member" }
                                        val small = user.profilePhoto?.small
                                        val fileId = small?.id ?: 0
                                        val localPath = TelegramMapper.completedPathOf(small)
                                            ?: fileCache[fileId]?.takeIf { it.isCompleted }?.localPath
                                        if (localPath == null && fileId > 0) {
                                            requestFileDownload(fileId, priority = 10)
                                        }
                                        TelegramSenderProfile(name, fileId, localPath)
                                    } else {
                                        null
                                    }
                                }
                                is TdApi.MessageSenderChat -> {
                                    val senderChat = runCatching { tdClient.send(TdApi.GetChat(sender.chatId)) }.getOrNull()
                                    if (senderChat != null) {
                                        val title = senderChat.title?.takeIf { it.isNotBlank() } ?: "Group"
                                        val small = senderChat.photo?.small
                                        val fileId = small?.id ?: 0
                                        val localPath = TelegramMapper.completedPathOf(small)
                                            ?: fileCache[fileId]?.takeIf { it.isCompleted }?.localPath
                                        if (localPath == null && fileId > 0) {
                                            requestFileDownload(fileId, priority = 10)
                                        }
                                        TelegramSenderProfile(title, fileId, localPath)
                                    } else {
                                        null
                                    }
                                }
                                else -> null
                            }
                            key to profile
                        }
                    }.awaitAll()
                }
                for ((key, profile) in resolvedChunk) {
                    if (profile != null) {
                        senderProfileCache[key] = profile
                        result[key] = profile
                    }
                }
            }
        }
        return result
    }

    private fun enqueueChatAvatarPrefetch(chat: TdApi.Chat) {
        if (activePriorityDownloads.isNotEmpty()) return
        val small = chat.photo?.small ?: return
        val path = TelegramMapper.completedPathOf(small)
        if (path == null && small.id > 0) {
            requestFileDownload(small.id, priority = 12)
        }
    }

    private fun enqueueMessageMediaPrefetch(entity: MessageEntity) {
        if (activePriorityDownloads.isNotEmpty()) return
        val dataSaver = repository.customization.value.dataSaverMode
        if (entity.senderAvatarFileId > 0 && entity.senderAvatarLocalPath.isNullOrBlank()) {
            requestFileDownload(entity.senderAvatarFileId, priority = 10)
        }
        if (dataSaver) return
        if (entity.mediaPreviewFileId > 0 && entity.mediaPreviewLocalPath.isNullOrBlank()) {
            requestFileDownload(entity.mediaPreviewFileId, priority = 20)
        }
        when (entity.mediaTypeName) {
            MessageMediaType.STICKER.name -> {
                if (entity.mediaFileId > 0 && entity.mediaLocalPath.isNullOrBlank()) {
                    requestFileDownload(entity.mediaFileId, priority = 18)
                }
            }
            MessageMediaType.VOICE_NOTE.name -> {
                if (entity.mediaFileId > 0 && entity.mediaLocalPath.isNullOrBlank() &&
                    entity.mediaSizeBytes in 1..AUTO_VOICE_PREFETCH_BYTES
                ) {
                    requestFileDownload(entity.mediaFileId, priority = 16)
                }
            }
            MessageMediaType.ANIMATION.name -> {
                if (entity.mediaFileId > 0 && entity.mediaLocalPath.isNullOrBlank() &&
                    entity.mediaSizeBytes in 1..AUTO_ANIMATION_PREFETCH_BYTES
                ) {
                    requestFileDownload(entity.mediaFileId, priority = 18)
                }
            }
        }
    }

    suspend fun sendTelegramMessage(
        tdChatId: Long,
        text: String,
        replyToMessageId: Long? = null,
        disableNotification: Boolean = false,
        scheduleAtEpochSecs: Int? = null
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        if (_state.value.authStep !is TelegramAuthStep.Ready) {
            return Result.failure(IllegalStateException("Complete Telegram sign-in before sending."))
        }

        return try {
            val (plainText, parsedEntities) = parseFormattedOutgoingText(text)
            val tdEntities = TelegramMapper.toTdTextEntities(parsedEntities)
            val content = TdApi.InputMessageText(
                TdApi.FormattedText(plainText, tdEntities),
                null,
                false
            )
            val replyTo = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, "") }
            val schedulingState = scheduleAtEpochSecs?.let { TdApi.MessageSchedulingStateSendAtDate(it, 0) }
            val sendOptions = if (disableNotification || schedulingState != null) {
                TdApi.MessageSendOptions(
                    null,
                    disableNotification,
                    false,
                    false,
                    false,
                    0L,
                    false,
                    schedulingState,
                    0L,
                    0,
                    false
                )
            } else {
                null
            }
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, replyTo, sendOptions, null, content))
            if (schedulingState == null) {
                val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
                if (chat != null) {
                    lastReadOutboxByChat[tdChatId] = chat.lastReadOutboxMessageId
                    repository.upsertTelegramChat(chat, sent)
                } else {
                    repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(TelegramMapper.formatTelegramError(e), e))
        }
    }

    suspend fun copyUriToUploadCache(uri: Uri, isPhoto: Boolean): Result<PreparedUploadFile> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.applicationContext.contentResolver
            val mimeType = resolver.getType(uri)
            val resolvedName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }?.takeIf { it.isNotBlank() } ?: if (isPhoto) "photo_${System.currentTimeMillis()}.jpg" else "document_${System.currentTimeMillis()}"

            val sanitized = resolvedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val uploadDir = File(context.applicationContext.filesDir, "td_uploads").apply { mkdirs() }
            val outFile = File(uploadDir, "${System.currentTimeMillis()}_$sanitized")
            resolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("Unable to read selected file.")

            PreparedUploadFile(
                localPath = outFile.absolutePath,
                displayName = resolvedName,
                mimeType = mimeType,
                sizeBytes = outFile.length()
            )
        }
    }

    suspend fun sendTelegramAttachment(
        tdChatId: Long,
        localFilePath: String,
        isPhoto: Boolean,
        caption: String = "",
        selfDestructSecs: Int = 0
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        if (_state.value.authStep !is TelegramAuthStep.Ready) {
            return Result.failure(IllegalStateException("Complete Telegram sign-in before uploading."))
        }
        val file = File(localFilePath)
        if (!file.exists()) {
            return Result.failure(IllegalStateException("Selected file is no longer available. Pick it again."))
        }

        return try {
            val formattedCaption = TdApi.FormattedText(caption.trim(), emptyArray())
            val inputFile = TdApi.InputFileLocal(file.absolutePath)
            val destruct = if (isPhoto && selfDestructSecs > 0) {
                TdApi.MessageSelfDestructTypeTimer(selfDestructSecs)
            } else {
                null
            }
            val content: TdApi.InputMessageContent = if (isPhoto) {
                TdApi.InputMessagePhoto(
                    TdApi.InputPhoto(inputFile, null, null, null, 0, 0),
                    formattedCaption,
                    false,
                    destruct,
                    false
                )
            } else {
                TdApi.InputMessageDocument(
                    TdApi.InputDocument(inputFile, null, false),
                    formattedCaption
                )
            }
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
            if (chat != null) {
                lastReadOutboxByChat[tdChatId] = chat.lastReadOutboxMessageId
                repository.upsertTelegramChat(chat, sent)
            } else {
                repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(TelegramMapper.formatTelegramError(e), e))
        }
    }

    fun logoutAndClear(clearRuntimeCredentials: Boolean = false) {
        val activeClient = client
        scope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching { activeClient?.send(TdApi.LogOut()) }
            fileCache.clear()
            lastFileEmitMs.clear()
            lastReadOutboxByChat.clear()
            loadingOlderChats.clear()
            syncingInitialChats.clear()
            syncedSessionChats.clear()
            exhaustedChats.clear()
            groupChatIds.clear()
            senderProfileCache.clear()
            interactiveFileIds.clear()
            activePriorityDownloads.clear()
            lastSpeedSampleMs.clear()
            lastSpeedBytes.clear()
            pendingDbFileUpdates.clear()
            pendingChatLastUpdates.clear()
            seenAlertMessageIds.clear()
            userIdToChatIds.clear()
            chatActionExpiryJobs.values.forEach { it.cancel() }
            chatActionExpiryJobs.clear()
            lastDraftActionSentMs.clear()
            currentUserId = 0L
            isBulkSyncingChats = false
            fileDbFlushJob?.cancel()
            fileStateFlushJob?.cancel()
            chatUpdateFlushJob?.cancel()
            activeOpenChatId = null
            _myProfile.value = null
            _loadingHistoryChatIds.value = emptySet()
            _chatActionLabels.value = emptyMap()
            _chatPresenceLabels.value = emptyMap()
            _pinnedMessagesByChat.value = emptyMap()
            _chatFolders.value = emptyList()
            _fileStates.value = emptyMap()
            repository.clearTelegramIntegrationData()
            repository.updateTelegramAccountStatus("Not connected", "Disconnected")
            runCatching { File(context.applicationContext.filesDir, "td_uploads").deleteRecursively() }
            if (clearRuntimeCredentials) {
                credentialsStore.clearRuntimeCredentials(deleteKeystoreKey = true)
            }
            shutdownClient()
            refreshCredentialStatus()
            _state.update { it.copy(isBusy = false) }
        }
    }

    /**
     * Removes a completed download from TDLib's internal app cache (`DeleteFile`) once saved directly
     * to device storage (`Downloads/Telegram`) so downloaded files do not sit twice on disk.
     */
    suspend fun purgeCachedFile(fileId: Int) {
        if (fileId <= 0) return
        pendingDbFileUpdates.remove(fileId)
        fileCache[fileId]?.let { prev ->
            fileCache[fileId] = prev.copy(
                localPath = null,
                isDownloading = false,
                isCompleted = false
            )
            scheduleFileStateEmit(immediate = true)
        }
        repository.clearTelegramMediaCachePath(fileId)
        runCatching { client?.send(TdApi.DeleteFile(fileId)) }
    }

    /**
     * Loads full HD profile photo metadata + bio/username/member count for [tdChatId] from TDLib.
     */
    suspend fun fetchChatProfileDetails(tdChatId: Long): ChatProfileDetails? {
        val activeClient = client ?: return null
        val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull() ?: return null
        val category = TelegramMapper.mapChatCategory(chat.type)
        val smallFile = chat.photo?.small
        val bigFile = chat.photo?.big
        val smallPath = TelegramMapper.completedPathOf(smallFile)
            ?: smallFile?.id?.let { fileCache[it]?.takeIf { st -> st.isCompleted }?.localPath }
        val bigId = bigFile?.id ?: 0
        val bigPath = TelegramMapper.completedPathOf(bigFile)
            ?: if (bigId > 0) fileCache[bigId]?.takeIf { it.isCompleted }?.localPath else null
        if (bigId > 0 && bigPath == null) {
            requestFileDownload(bigId, priority = 32, forceEvenIfCached = true)
        }

        var username: String? = null
        var phone: String? = null
        var bioOrDesc: String? = null
        var memberCount: Int? = null
        var tdUserId: Long? = null
        var canBeCalled = false
        var supportsVideo = false
        var isJoinedMember = true
        var viewAsTopics = chat.viewAsTopics
        var supergroupId: Long? = null
        var isChannel = false
        var subtitle = when (category) {
            ConversationCategory.PERSONAL -> "Personal Chat"
            ConversationCategory.GROUPS -> "Group Chat"
            ConversationCategory.WORK -> "Channel"
        }

        when (val type = chat.type) {
            is TdApi.ChatTypePrivate -> {
                tdUserId = type.userId
                val user = runCatching { activeClient.send(TdApi.GetUser(type.userId)) }.getOrNull()
                val full = runCatching { activeClient.send(TdApi.GetUserFullInfo(type.userId)) }.getOrNull()
                username = user?.usernames?.activeUsernames?.firstOrNull()
                phone = user?.phoneNumber?.takeIf { it.isNotBlank() }
                bioOrDesc = full?.bio?.text?.takeIf { it.isNotBlank() }
                canBeCalled = full?.canBeCalled == true
                supportsVideo = full?.supportsVideoCalls == true
                subtitle = when (user?.status) {
                    is TdApi.UserStatusOnline -> "Online"
                    is TdApi.UserStatusRecently -> "Last seen recently"
                    else -> username?.let { "@$it" } ?: "Telegram"
                }
            }
            is TdApi.ChatTypeSecret -> {
                tdUserId = type.userId
                val user = runCatching { activeClient.send(TdApi.GetUser(type.userId)) }.getOrNull()
                val full = runCatching { activeClient.send(TdApi.GetUserFullInfo(type.userId)) }.getOrNull()
                username = user?.usernames?.activeUsernames?.firstOrNull()
                phone = user?.phoneNumber?.takeIf { it.isNotBlank() }
                bioOrDesc = full?.bio?.text?.takeIf { it.isNotBlank() }
                canBeCalled = full?.canBeCalled == true
                supportsVideo = full?.supportsVideoCalls == true
                subtitle = "Secret Chat"
            }
            is TdApi.ChatTypeSupergroup -> {
                supergroupId = type.supergroupId
                isChannel = type.isChannel
                val sg = runCatching { activeClient.send(TdApi.GetSupergroup(type.supergroupId)) }.getOrNull()
                val full = runCatching { activeClient.send(TdApi.GetSupergroupFullInfo(type.supergroupId)) }.getOrNull()
                username = sg?.usernames?.activeUsernames?.firstOrNull()
                memberCount = (full?.memberCount ?: sg?.memberCount ?: 0).takeIf { it > 0 }
                bioOrDesc = full?.description?.takeIf { it.isNotBlank() }
                if (sg != null) {
                    isJoinedMember = sg.status !is TdApi.ChatMemberStatusLeft && sg.status !is TdApi.ChatMemberStatusBanned
                    viewAsTopics = viewAsTopics || sg.isForum
                }
                val labelKind = if (type.isChannel) "subscribers" else "members"
                subtitle = memberCount?.let { "$it $labelKind" } ?: if (type.isChannel) "Channel" else "Group"
            }
            is TdApi.ChatTypeBasicGroup -> {
                val bg = runCatching { activeClient.send(TdApi.GetBasicGroup(type.basicGroupId)) }.getOrNull()
                val full = runCatching { activeClient.send(TdApi.GetBasicGroupFullInfo(type.basicGroupId)) }.getOrNull()
                memberCount = (bg?.memberCount ?: 0).takeIf { it > 0 }
                bioOrDesc = full?.description?.takeIf { it.isNotBlank() }
                if (bg != null) {
                    isJoinedMember = bg.status !is TdApi.ChatMemberStatusLeft && bg.status !is TdApi.ChatMemberStatusBanned
                }
                subtitle = memberCount?.let { "$it members" } ?: "Group Chat"
            }
        }

        val isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0
        return ChatProfileDetails(
            conversationId = TelegramMapper.conversationIdFor(chat.id),
            tdChatId = chat.id,
            title = chat.title?.takeIf { it.isNotBlank() } ?: "Telegram Chat",
            subtitle = subtitle,
            category = category,
            username = username,
            phoneNumber = phone,
            bioOrDescription = bioOrDesc,
            memberCount = memberCount,
            smallPhotoPath = smallPath,
            bigPhotoFileId = bigId,
            bigPhotoLocalPath = bigPath,
            tdUserId = tdUserId,
            canBeCalled = canBeCalled,
            supportsVideoCalls = supportsVideo,
            isMuted = isMuted,
            isJoinedMember = isJoinedMember,
            viewAsTopics = viewAsTopics,
            messageAutoDeleteTime = chat.messageAutoDeleteTime.coerceAtLeast(0),
            supergroupId = supergroupId,
            isChannel = isChannel
        )
    }

    suspend fun setChatMuted(tdChatId: Long, muted: Boolean): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val chat = activeClient.send(TdApi.GetChat(tdChatId))
            val existing = chat.notificationSettings ?: TdApi.ChatNotificationSettings()
            val updatedSettings = TdApi.ChatNotificationSettings(
                false,
                if (muted) Int.MAX_VALUE else 0,
                existing.useDefaultSound,
                existing.soundId,
                existing.useDefaultShowPreview,
                existing.showPreview,
                existing.useDefaultMuteStories,
                existing.muteStories,
                existing.useDefaultStorySound,
                existing.storySoundId,
                existing.useDefaultShowStoryPoster,
                existing.showStoryPoster,
                existing.useDefaultDisablePinnedMessageNotifications,
                existing.disablePinnedMessageNotifications,
                existing.useDefaultDisableMentionNotifications,
                existing.disableMentionNotifications
            )
            activeClient.send(TdApi.SetChatNotificationSettings(tdChatId, updatedSettings))
            Unit
        }
    }

    suspend fun setChatMarkedAsUnread(tdChatId: Long, markedUnread: Boolean): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.ToggleChatIsMarkedAsUnread(tdChatId, markedUnread))
            Unit
        }
    }

    suspend fun refreshMyProfile(): MyTelegramProfile? {
        val activeClient = client ?: return null
        val me = runCatching { activeClient.send(TdApi.GetMe()) }.getOrNull() ?: return null
        currentUserId = me.id
        val full = runCatching { activeClient.send(TdApi.GetUserFullInfo(me.id)) }.getOrNull()
        val smallFile = me.profilePhoto?.small
        val bigFile = me.profilePhoto?.big
        val smallId = smallFile?.id ?: 0
        val bigId = bigFile?.id ?: 0
        val smallPath = TelegramMapper.completedPathOf(smallFile)
            ?: if (smallId > 0) fileCache[smallId]?.takeIf { it.isCompleted }?.localPath else null
        val bigPath = TelegramMapper.completedPathOf(bigFile)
            ?: if (bigId > 0) fileCache[bigId]?.takeIf { it.isCompleted }?.localPath else null
        if (smallId > 0 && smallPath == null) {
            requestFileDownload(smallId, priority = 26)
        }
        if (bigId > 0 && bigPath == null) {
            requestFileDownload(bigId, priority = 28)
        }

        val profile = MyTelegramProfile(
            userId = me.id,
            firstName = me.firstName.orEmpty(),
            lastName = me.lastName.orEmpty(),
            username = me.usernames?.activeUsernames?.firstOrNull(),
            phoneNumber = me.phoneNumber.orEmpty(),
            bio = full?.bio?.text.orEmpty(),
            birthDay = full?.birthdate?.day,
            birthMonth = full?.birthdate?.month,
            birthYear = full?.birthdate?.year?.takeIf { it > 0 },
            smallPhotoFileId = smallId,
            smallPhotoLocalPath = smallPath,
            bigPhotoFileId = bigId,
            bigPhotoLocalPath = bigPath,
            isPremium = me.isPremium
        )
        _myProfile.value = profile
        repository.updateTelegramAccountStatus(profile.fullName, "Connected (TDLib)")
        val phone = me.phoneNumber?.takeIf { it.isNotBlank() } ?: ""
        if (_state.value.authStep is TelegramAuthStep.Ready) {
            _state.update { it.copy(authStep = TelegramAuthStep.Ready(profile.fullName, phone)) }
        }
        return profile
    }

    suspend fun updateMyName(firstName: String, lastName: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val first = firstName.trim()
        val last = lastName.trim()
        if (first.isEmpty()) return Result.failure(IllegalArgumentException("First name cannot be empty."))
        return runCatching {
            activeClient.send(TdApi.SetName(first, last))
            refreshMyProfile()
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun updateMyBio(bio: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.SetBio(bio.trim().take(70)))
            refreshMyProfile()
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun updateMyBirthdate(day: Int?, month: Int?, year: Int?): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val bd = if (day != null && month != null) {
                TdApi.Birthdate(day, month, year ?: 0)
            } else {
                null
            }
            activeClient.send(TdApi.SetBirthdate(bd))
            refreshMyProfile()
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun updateMyUsername(username: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.SetUsername(username.trim().removePrefix("@")))
            refreshMyProfile()
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun updateMyProfilePhoto(uri: Uri): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val prepared = copyUriToUploadCache(uri, isPhoto = true).getOrElse { return Result.failure(it) }
        return runCatching {
            activeClient.send(
                TdApi.SetProfilePhoto(
                    TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(prepared.localPath)),
                    true
                )
            )
            delay(400L)
            refreshMyProfile()
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun toggleMessageReaction(
        tdChatId: Long,
        tdMessageId: Long,
        emoji: String,
        currentlyChosen: Boolean
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val type = TdApi.ReactionTypeEmoji(emoji)
            if (currentlyChosen) {
                activeClient.send(TdApi.RemoveMessageReaction(tdChatId, tdMessageId, type))
            } else {
                activeClient.send(TdApi.AddMessageReaction(tdChatId, tdMessageId, type, false, true))
            }
            val refreshed = runCatching { activeClient.send(TdApi.GetMessage(tdChatId, tdMessageId)) }.getOrNull()
            if (refreshed != null) {
                repository.updateTelegramMessageReactions(
                    tdChatId,
                    tdMessageId,
                    TelegramMapper.extractReactions(refreshed.interactionInfo)
                )
            }
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun deleteTelegramMessages(
        tdChatId: Long,
        storedMessageIds: List<String>,
        revokeForAll: Boolean = true
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val tdIds = storedMessageIds.mapNotNull { TelegramMapper.extractMessageId(it) }.filter { it > 0L }.toLongArray()
        return runCatching {
            if (tdIds.isNotEmpty()) {
                activeClient.send(TdApi.DeleteMessages(tdChatId, tdIds, revokeForAll))
            }
            repository.deleteMessagesByIds(storedMessageIds)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun markChatRead(tdChatId: Long, messageId: Long) {
        val activeClient = client
        if (activeClient != null) {
            val targetMsgId = if (messageId > 0L) {
                messageId
            } else {
                runCatching { activeClient.send(TdApi.GetChat(tdChatId)).lastMessage?.id ?: 0L }.getOrDefault(0L)
            }
            if (targetMsgId > 0L) {
                runCatching {
                    activeClient.send(TdApi.OpenChat(tdChatId))
                    activeClient.send(TdApi.ViewMessages(tdChatId, longArrayOf(targetMsgId), null, true))
                }
            }
        }
        repository.markConversationRead(TelegramMapper.conversationIdFor(tdChatId))
    }

    private suspend fun refreshPinnedMessageForChat(tdClient: TdClient, tdChatId: Long) {
        val pinned = runCatching { tdClient.send(TdApi.GetChatPinnedMessage(tdChatId)) }.getOrNull()
        if (pinned != null && pinned.id > 0L) {
            val preview = when (val c = pinned.content) {
                is TdApi.MessageText -> c.text?.text?.trim().orEmpty()
                else -> TelegramMapper.extractMessagePreview(c)
            }.ifBlank { "Pinned message" }.take(80)
            _pinnedMessagesByChat.update { it + (tdChatId to (pinned.id to preview)) }
        } else {
            _pinnedMessagesByChat.update { it - tdChatId }
        }
    }

    private fun refreshChatPresenceAndPinned(tdClient: TdClient, tdChatId: Long) {
        scope.launch {
            refreshPinnedMessageForChat(tdClient, tdChatId)
            val chat = runCatching { tdClient.send(TdApi.GetChat(tdChatId)) }.getOrNull() ?: return@launch
            when (val type = chat.type) {
                is TdApi.ChatTypePrivate -> {
                    userIdToChatIds.computeIfAbsent(type.userId) { ConcurrentHashMap.newKeySet() }.add(tdChatId)
                    val user = runCatching { tdClient.send(TdApi.GetUser(type.userId)) }.getOrNull()
                    val statusLabel = TelegramMapper.formatUserStatusLabel(user?.status)
                    if (statusLabel != null) {
                        _chatPresenceLabels.update { it + (tdChatId to statusLabel) }
                    }
                }
                is TdApi.ChatTypeSecret -> {
                    userIdToChatIds.computeIfAbsent(type.userId) { ConcurrentHashMap.newKeySet() }.add(tdChatId)
                    val user = runCatching { tdClient.send(TdApi.GetUser(type.userId)) }.getOrNull()
                    val statusLabel = TelegramMapper.formatUserStatusLabel(user?.status)
                    if (statusLabel != null) {
                        _chatPresenceLabels.update { it + (tdChatId to statusLabel) }
                    }
                }
                is TdApi.ChatTypeSupergroup -> {
                    val sg = runCatching { tdClient.send(TdApi.GetSupergroup(type.supergroupId)) }.getOrNull()
                    val count = sg?.memberCount ?: 0
                    if (count > 0) {
                        val noun = if (type.isChannel) "subscribers" else "members"
                        _chatPresenceLabels.update { it + (tdChatId to "$count $noun") }
                    }
                }
                is TdApi.ChatTypeBasicGroup -> {
                    val bg = runCatching { tdClient.send(TdApi.GetBasicGroup(type.basicGroupId)) }.getOrNull()
                    val count = bg?.memberCount ?: 0
                    if (count > 0) {
                        _chatPresenceLabels.update { it + (tdChatId to "$count members") }
                    }
                }
            }
        }
    }

    fun sendChatAction(tdChatId: Long, isRecordingVoice: Boolean = false, cancel: Boolean = false) {
        val activeClient = client ?: return
        if (!cancel && !isRecordingVoice) {
            val now = System.currentTimeMillis()
            val prev = lastDraftActionSentMs[tdChatId] ?: 0L
            if (now - prev < 4000L) return
            lastDraftActionSentMs[tdChatId] = now
        }
        val action: TdApi.ChatAction = when {
            cancel -> TdApi.ChatActionCancel()
            isRecordingVoice -> TdApi.ChatActionRecordingVoiceNote()
            else -> TdApi.ChatActionTyping()
        }
        scope.launch {
            runCatching {
                activeClient.send(TdApi.SendChatAction(tdChatId, null, "", action))
            }
        }
    }

    suspend fun editTelegramMessage(
        tdChatId: Long,
        tdMessageId: Long,
        newText: String
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Edited text cannot be empty."))
        return runCatching {
            val content = TdApi.InputMessageText(TdApi.FormattedText(trimmed, emptyArray()), null, false)
            val updated = activeClient.send(TdApi.EditMessageText(tdChatId, tdMessageId, null, content))
            val lastRead = lastReadOutboxByChat[tdChatId] ?: 0L
            repository.upsertTelegramMessages(listOf(updated), lastRead)
            repository.updateTelegramMessageEdited(tdChatId, tdMessageId, trimmed)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun forwardTelegramMessages(
        fromTdChatId: Long,
        toTdChatId: Long,
        storedMessageIds: List<String>
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val tdIds = storedMessageIds.mapNotNull { TelegramMapper.extractMessageId(it) }.filter { it > 0L }.sorted().toLongArray()
        if (tdIds.isEmpty()) return Result.failure(IllegalArgumentException("No synced messages selected to forward."))
        return runCatching {
            val forwarded = activeClient.send(
                TdApi.ForwardMessages(toTdChatId, null, fromTdChatId, tdIds, null, false, false)
            )
            val targetChat = runCatching { activeClient.send(TdApi.GetChat(toTdChatId)) }.getOrNull()
            val latest = forwarded.messages?.lastOrNull()
            if (targetChat != null && latest != null) {
                repository.upsertTelegramChat(targetChat, latest)
            }
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun pinTelegramMessage(tdChatId: Long, tdMessageId: Long): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.PinChatMessage(tdChatId, tdMessageId, true, false))
            repository.updateTelegramMessagePinned(tdChatId, tdMessageId, true)
            refreshPinnedMessageForChat(activeClient, tdChatId)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun unpinTelegramMessage(tdChatId: Long, tdMessageId: Long): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.UnpinChatMessage(tdChatId, tdMessageId))
            repository.updateTelegramMessagePinned(tdChatId, tdMessageId, false)
            refreshPinnedMessageForChat(activeClient, tdChatId)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun sendVoiceNote(
        tdChatId: Long,
        localFilePath: String,
        durationSecs: Int
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val file = File(localFilePath)
        if (!file.exists() || file.length() <= 0L) {
            return Result.failure(IllegalStateException("Recorded audio file missing."))
        }
        return runCatching {
            val content = TdApi.InputMessageVoiceNote(
                TdApi.InputVoiceNote(TdApi.InputFileLocal(file.absolutePath), durationSecs.coerceAtLeast(1), null),
                null,
                null
            )
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
            if (chat != null) {
                lastReadOutboxByChat[tdChatId] = chat.lastReadOutboxMessageId
                repository.upsertTelegramChat(chat, sent)
            } else {
                repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
            }
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun searchMessagesInChatRemote(tdChatId: Long, query: String): List<String> {
        val activeClient = client ?: return emptyList()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val found = activeClient.send(
                TdApi.SearchChatMessages(tdChatId, null, trimmed, null, 0L, 0, 50, null)
            )
            val msgs = found.messages?.toList().orEmpty()
            if (msgs.isNotEmpty()) {
                val lastRead = lastReadOutboxByChat[tdChatId] ?: 0L
                val profiles = resolveGroupSenderProfiles(activeClient, tdChatId, msgs)
                repository.upsertTelegramMessages(msgs, lastRead, profiles)
            }
            msgs.map { TelegramMapper.messageIdFor(tdChatId, it.id) }
        }.getOrDefault(emptyList())
    }

    suspend fun jumpToChatDate(tdChatId: Long, unixSeconds: Int): Result<Long> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val anchor = activeClient.send(TdApi.GetChatMessageByDate(tdChatId, unixSeconds))
            val nearby = activeClient.send(TdApi.GetChatHistory(tdChatId, anchor.id, -12, 30, false))
            val msgs = (nearby.messages?.toList().orEmpty() + anchor).distinctBy { it.id }
            val lastRead = lastReadOutboxByChat[tdChatId] ?: 0L
            val profiles = resolveGroupSenderProfiles(activeClient, tdChatId, msgs)
            repository.upsertTelegramMessages(msgs, lastRead, profiles)
            anchor.id
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun searchRemoteGlobalMessages(query: String, limit: Int = 25): List<com.omnichat.app.data.local.dao.MessageSearchHit> {
        val activeClient = client ?: return emptyList()
        val trimmed = query.trim()
        if (trimmed.length < 3) return emptyList()
        return runCatching {
            val found = activeClient.send(
                TdApi.SearchMessages(null, trimmed, "", limit, null, null, 0, 0)
            )
            val msgs = found.messages?.toList().orEmpty()
            msgs.mapNotNull { msg ->
                val convId = TelegramMapper.conversationIdFor(msg.chatId)
                if (repository.isConversationHidden(convId)) return@mapNotNull null
                val chatTitle = runCatching { activeClient.send(TdApi.GetChat(msg.chatId)).title }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "Telegram"
                com.omnichat.app.data.local.dao.MessageSearchHit(
                    messageId = TelegramMapper.messageIdFor(msg.chatId, msg.id),
                    conversationId = convId,
                    contactName = chatTitle,
                    platformName = "TELEGRAM",
                    text = TelegramMapper.extractMessagePreview(msg.content),
                    timestampLabel = LumaTimeFormatter.formatTimestamp(msg.date.toLong() * 1000L),
                    originName = "REMOTE_CLOUD",
                    mediaTypeName = TelegramMapper.extractMediaInfo(msg.content)?.type?.name ?: "NONE"
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchContactsAndPublicChats(query: String): List<NewChatSearchResult> {
        val activeClient = client ?: return emptyList()
        val trimmed = query.trim().removePrefix("@")
        val results = ArrayList<NewChatSearchResult>()
        val seenKeys = HashSet<String>()

        runCatching {
            val contacts = activeClient.send(TdApi.SearchContacts(trimmed, 25))
            contacts.userIds?.forEach { uid ->
                val user = runCatching { activeClient.send(TdApi.GetUser(uid)) }.getOrNull() ?: return@forEach
                val name = listOfNotNull(
                    user.firstName?.takeIf { it.isNotBlank() },
                    user.lastName?.takeIf { it.isNotBlank() }
                ).joinToString(" ").ifEmpty { "User $uid" }
                val uname = user.usernames?.activeUsernames?.firstOrNull()
                val avatarPath = TelegramMapper.completedPathOf(user.profilePhoto?.small)
                val key = "u_$uid"
                if (seenKeys.add(key)) {
                    results.add(
                        NewChatSearchResult(
                            key = key,
                            title = name,
                            subtitle = uname?.let { "@$it" }
                                ?: TelegramMapper.formatUserStatusLabel(user.status)
                                ?: "Contact",
                            avatarInitials = buildAvatarInitials(name),
                            avatarLocalPath = avatarPath,
                            tdUserId = uid
                        )
                    )
                }
            }
        }

        if (trimmed.length >= 3) {
            runCatching {
                val publicChats = activeClient.send(TdApi.SearchPublicChats(trimmed, null))
                publicChats.chatIds?.take(15)?.forEach { cid ->
                    val chat = runCatching { activeClient.send(TdApi.GetChat(cid)) }.getOrNull() ?: return@forEach
                    val title = chat.title?.takeIf { it.isNotBlank() } ?: return@forEach
                    val avatarPath = TelegramMapper.completedPathOf(chat.photo?.small)
                    val kind = when (val t = chat.type) {
                        is TdApi.ChatTypeSupergroup -> if (t.isChannel) "Public Channel" else "Public Group"
                        is TdApi.ChatTypePrivate -> "Telegram User"
                        else -> "Chat"
                    }
                    val key = "c_$cid"
                    if (seenKeys.add(key)) {
                        results.add(
                            NewChatSearchResult(
                                key = key,
                                title = title,
                                subtitle = kind,
                                avatarInitials = buildAvatarInitials(title),
                                avatarLocalPath = avatarPath,
                                tdChatId = cid
                            )
                        )
                    }
                }
            }
        }
        return results
    }

    suspend fun openOrCreatePrivateChat(tdUserId: Long): Result<String> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val chat = activeClient.send(TdApi.CreatePrivateChat(tdUserId, false))
            repository.upsertTelegramChat(chat, chat.lastMessage)
            TelegramMapper.conversationIdFor(chat.id)
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun openExistingChatById(tdChatId: Long): Result<String> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val chat = activeClient.send(TdApi.GetChat(tdChatId))
            repository.upsertTelegramChat(chat, chat.lastMessage)
            TelegramMapper.conversationIdFor(chat.id)
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    private fun hasStartedConversation(lastMessage: TdApi.Message?): Boolean {
        if (lastMessage == null) return false
        if (lastMessage.content is TdApi.MessageContactRegistered) return false
        return true
    }

    private suspend fun dispatchIncomingMessageAlert(tdClient: TdClient, msg: TdApi.Message) {
        if (!hasStartedConversation(msg)) return
        val convId = TelegramMapper.conversationIdFor(msg.chatId)
        if (repository.isConversationHidden(convId)) return
        val chat = runCatching { tdClient.send(TdApi.GetChat(msg.chatId)) }.getOrNull() ?: return
        val category = TelegramMapper.mapChatCategory(chat.type)
        val customization = repository.customization.value
        val isChatMuted = (chat.notificationSettings?.muteFor ?: 0) > 0
        val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val decision = NotificationScheduleEvaluator.evaluateAlert(
            category = category,
            customization = customization,
            isChatMuted = isChatMuted,
            isAppInForeground = LumaApplication.isAppInForeground,
            isActiveOpenChat = activeOpenChatId == msg.chatId,
            containsMention = msg.containsUnreadMention,
            currentHour24 = currentHour,
            isVipConversation = repository.isVipConversation(convId)
        )

        if (!decision.shouldNotify) {
            if (decision.shouldPlayInAppTone) {
                LumaNotificationCenter.playInAppTone(customization.inAppTone)
            }
            return
        }

        val senderProfiles = if (category == ConversationCategory.GROUPS) {
            resolveGroupSenderProfiles(tdClient, chat.id, listOf(msg))
        } else {
            emptyMap()
        }
        val senderName = TelegramMapper.senderKeyOf(msg.senderId)?.let { senderProfiles[it]?.displayName }
        val preview = TelegramMapper.extractMessagePreview(msg.content)
        val title = chat.title?.takeIf { it.isNotBlank() } ?: "Telegram"
        val avatarPath = TelegramMapper.completedPathOf(chat.photo?.small)
            ?: chat.photo?.small?.id?.let { fileCache[it]?.takeIf { st -> st.isCompleted }?.localPath }
        LumaNotificationCenter.postIncomingMessageNotification(
            context = context,
            conversationId = TelegramMapper.conversationIdFor(chat.id),
            tdChatId = chat.id,
            tdMessageId = msg.id,
            title = title,
            senderName = senderName,
            body = preview,
            avatarPath = avatarPath,
            category = category,
            customization = customization,
            silent = decision.silent,
            hidePreviewOnLockscreen = decision.hidePreviewOnLockscreen
        )
    }

    private suspend fun preloadFolderChats(tdClient: TdClient, folders: List<TelegramChatFolder>) {
        folders.take(8).forEach { folder ->
            runCatching {
                val list = TdApi.ChatListFolder(folder.id)
                runCatching { tdClient.send(TdApi.LoadChats(list, 30)) }
                val chats = tdClient.send(TdApi.GetChats(list, 50))
                val ids = chats.chatIds?.toList().orEmpty()
                val entries = ArrayList<TelegramChatUpsertEntry>(ids.size)
                ids.chunked(8).forEach { chunk ->
                    val fetched = coroutineScope {
                        chunk.map { cid -> async { runCatching { tdClient.send(TdApi.GetChat(cid)) }.getOrNull() } }
                            .awaitAll().filterNotNull()
                    }
                    fetched.forEach { ch ->
                        if (hasStartedConversation(ch.lastMessage)) {
                            recordChatType(ch)
                            entries.add(TelegramChatUpsertEntry(ch, ch.lastMessage))
                        }
                    }
                }
                if (entries.isNotEmpty()) {
                    repository.upsertTelegramChatsBatch(entries)
                }
            }
        }
    }

    suspend fun syncChatDraft(tdChatId: Long, draftText: String, replyToMessageId: Long? = null) {
        val activeClient = client ?: return
        if (_state.value.authStep !is TelegramAuthStep.Ready) return
        val cleaned = draftText.trim()
        runCatching {
            val draftObj = if (cleaned.isEmpty()) {
                null
            } else {
                val reply = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, "") }
                val content = TdApi.DraftMessageContentText(TdApi.FormattedText(cleaned, emptyArray()), null)
                TdApi.DraftMessage(reply, (System.currentTimeMillis() / 1000L).toInt(), content, 0L, null)
            }
            activeClient.send(TdApi.SetChatDraftMessage(tdChatId, null, draftObj))
            repository.updateTelegramChatDraft(tdChatId, cleaned.ifEmpty { null })
        }
    }

    suspend fun sendMediaAlbum(
        tdChatId: Long,
        uris: List<Uri>,
        caption: String = ""
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        if (_state.value.authStep !is TelegramAuthStep.Ready) {
            return Result.failure(IllegalStateException("Complete Telegram sign-in before uploading."))
        }
        val picks = uris.take(10)
        if (picks.isEmpty()) return Result.failure(IllegalArgumentException("No media selected."))
        return runCatching {
            val resolver = context.applicationContext.contentResolver
            val contents = ArrayList<TdApi.InputMessageContent>(picks.size)
            picks.forEachIndexed { index, uri ->
                val mime = resolver.getType(uri).orEmpty().lowercase()
                val mediaKind = TelegramMapper.classifyAlbumMediaKind(mime)
                val prepared = copyUriToUploadCache(uri, isPhoto = mediaKind == AlbumMediaKind.PHOTO).getOrThrow()
                val itemCaption = if (index == 0 && caption.isNotBlank()) {
                    TdApi.FormattedText(caption.trim(), emptyArray())
                } else {
                    TdApi.FormattedText("", emptyArray())
                }
                val inputFile = TdApi.InputFileLocal(prepared.localPath)
                when (mediaKind) {
                    AlbumMediaKind.VIDEO -> contents.add(
                        TdApi.InputMessageVideo(
                            TdApi.InputVideo(inputFile, null, null, 0, IntArray(0), 0, 0, 0, true),
                            itemCaption,
                            false,
                            null,
                            false
                        )
                    )
                    AlbumMediaKind.PHOTO -> contents.add(
                        TdApi.InputMessagePhoto(
                            TdApi.InputPhoto(inputFile, null, null, null, 0, 0),
                            itemCaption,
                            false,
                            null,
                            false
                        )
                    )
                    AlbumMediaKind.DOCUMENT -> contents.add(
                        TdApi.InputMessageDocument(
                            TdApi.InputDocument(inputFile, null, false),
                            itemCaption
                        )
                    )
                }
            }
            val result = activeClient.send(
                TdApi.SendMessageAlbum(tdChatId, null, null, null, contents.toTypedArray())
            )
            val msgs = result.messages?.toList().orEmpty()
            val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
            if (chat != null && msgs.isNotEmpty()) {
                lastReadOutboxByChat[tdChatId] = chat.lastReadOutboxMessageId
                repository.upsertTelegramChat(chat, msgs.last())
                repository.upsertTelegramMessages(msgs, chat.lastReadOutboxMessageId)
            }
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun votePoll(tdChatId: Long, tdMessageId: Long, optionIds: IntArray): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.SetPollAnswer(tdChatId, tdMessageId, optionIds))
            val refreshed = runCatching { activeClient.send(TdApi.GetMessage(tdChatId, tdMessageId)) }.getOrNull()
            if (refreshed != null) {
                val lastRead = lastReadOutboxByChat[tdChatId] ?: 0L
                val profiles = resolveGroupSenderProfiles(activeClient, tdChatId, listOf(refreshed))
                repository.upsertTelegramMessages(listOf(refreshed), lastRead, profiles)
            }
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun sendPoll(
        tdChatId: Long,
        question: String,
        options: List<String>,
        isAnonymous: Boolean = true,
        allowsMultipleAnswers: Boolean = false
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val q = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
        if (q.isEmpty() || cleanOpts.size < 2) {
            return Result.failure(IllegalArgumentException("Enter a question and at least 2 options."))
        }
        return runCatching {
            val tdOpts = cleanOpts.map { opt ->
                TdApi.InputPollOption(TdApi.FormattedText(opt, emptyArray()), null)
            }.toTypedArray()
            val content = TdApi.InputMessagePoll(
                TdApi.FormattedText(q, emptyArray()),
                tdOpts,
                null,
                null,
                isAnonymous,
                allowsMultipleAnswers,
                true,
                false,
                emptyArray(),
                false,
                false,
                TdApi.InputPollTypeRegular(false),
                0,
                0,
                false
            )
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
            if (chat != null) {
                repository.upsertTelegramChat(chat, sent)
            }
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun findUnreadMentionMessageIds(tdChatId: Long): List<Long> {
        val activeClient = client ?: return emptyList()
        return runCatching {
            val res = activeClient.send(
                TdApi.SearchChatMessages(
                    tdChatId,
                    null,
                    "",
                    null,
                    0L,
                    0,
                    25,
                    TdApi.SearchMessagesFilterUnreadMention()
                )
            )
            val msgs = res.messages?.toList().orEmpty()
            if (msgs.isNotEmpty()) {
                val lastRead = lastReadOutboxByChat[tdChatId] ?: 0L
                val profiles = resolveGroupSenderProfiles(activeClient, tdChatId, msgs)
                repository.upsertTelegramMessages(msgs, lastRead, profiles)
            }
            msgs.map { it.id }
        }.getOrDefault(emptyList())
    }

    suspend fun setChatPinned(tdChatId: Long, pinned: Boolean): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.ToggleChatIsPinned(TdApi.ChatListMain(), tdChatId, pinned))
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun setChatArchived(tdChatId: Long, archived: Boolean): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val targetList: TdApi.ChatList = if (archived) TdApi.ChatListArchive() else TdApi.ChatListMain()
        return runCatching {
            activeClient.send(TdApi.AddChatToList(tdChatId, targetList))
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun setChatAutoDeleteTime(tdChatId: Long, seconds: Int): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.SetChatMessageAutoDeleteTime(tdChatId, seconds.coerceAtLeast(0)))
            repository.updateTelegramAutoDeleteTime(tdChatId, seconds.coerceAtLeast(0))
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun joinChat(tdChatId: Long): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.JoinChat(tdChatId))
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun leaveChat(tdChatId: Long): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.LeaveChat(tdChatId))
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun fetchGroupMembers(supergroupId: Long, limit: Int = 30): List<ChatMemberItem> {
        val activeClient = client ?: return emptyList()
        return runCatching {
            val res = activeClient.send(TdApi.GetSupergroupMembers(supergroupId, null, 0, limit))
            res.members?.mapNotNull { m ->
                val uid = (m.memberId as? TdApi.MessageSenderUser)?.userId ?: return@mapNotNull null
                val user = runCatching { activeClient.send(TdApi.GetUser(uid)) }.getOrNull()
                val name = listOfNotNull(
                    user?.firstName?.takeIf { it.isNotBlank() },
                    user?.lastName?.takeIf { it.isNotBlank() }
                ).joinToString(" ").ifBlank { "Member $uid" }
                val role = when (m.status) {
                    is TdApi.ChatMemberStatusCreator -> "Owner"
                    is TdApi.ChatMemberStatusAdministrator -> "Admin"
                    else -> "Member"
                }
                val avatarPath = TelegramMapper.completedPathOf(user?.profilePhoto?.small)
                ChatMemberItem(
                    userId = uid,
                    displayName = name,
                    roleLabel = role,
                    avatarInitials = buildAvatarInitials(name),
                    avatarLocalPath = avatarPath
                )
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchForumTopics(tdChatId: Long): List<ForumTopicItem> {
        val activeClient = client ?: return emptyList()
        return runCatching {
            val res = activeClient.send(TdApi.GetForumTopics(tdChatId, "", 0L, false, false, 0, 0L, 0, 30))
            res.topics?.mapNotNull { t ->
                val info = t.info ?: return@mapNotNull null
                ForumTopicItem(
                    topicId = info.forumTopicId,
                    name = info.name?.takeIf { it.isNotBlank() } ?: "Topic #${info.forumTopicId}",
                    unreadCount = t.unreadCount.coerceAtLeast(0),
                    isPinned = t.isPinned,
                    isClosed = info.isClosed,
                    lastMessagePreview = t.lastMessage?.let { TelegramMapper.extractMessagePreview(it.content) }.orEmpty()
                )
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchMessageThreadComments(tdChatId: Long, tdMessageId: Long): List<ChatMessage> {
        val activeClient = client ?: return emptyList()
        return runCatching {
            val thread = activeClient.send(TdApi.GetMessageThread(tdChatId, tdMessageId))
            val history = activeClient.send(
                TdApi.GetMessageThreadHistory(tdChatId, tdMessageId, 0L, 0, 40)
            )
            val msgs = history.messages?.toList().orEmpty().asReversed()
            val profiles = resolveGroupSenderProfiles(activeClient, thread.chatId, msgs)
            msgs.map { m ->
                val key = TelegramMapper.senderKeyOf(m.senderId)
                TelegramMapper.mapMessageToEntity(m, 0L, key?.let { profiles[it] }).toUiModel()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchMessageViewers(tdChatId: Long, tdMessageId: Long): List<MessageViewerItem> {
        val activeClient = client ?: return emptyList()
        return runCatching {
            val res = activeClient.send(TdApi.GetMessageViewers(tdChatId, tdMessageId))
            res.viewers?.map { v ->
                val user = runCatching { activeClient.send(TdApi.GetUser(v.userId)) }.getOrNull()
                val name = listOfNotNull(
                    user?.firstName?.takeIf { it.isNotBlank() },
                    user?.lastName?.takeIf { it.isNotBlank() }
                ).joinToString(" ").ifBlank { "User ${v.userId}" }
                val viewedAt = if (v.viewDate > 0) LumaTimeFormatter.formatTimestamp(v.viewDate.toLong() * 1000L) else "Read"
                MessageViewerItem(
                    userId = v.userId,
                    displayName = name,
                    viewedAtLabel = viewedAt,
                    avatarInitials = buildAvatarInitials(name),
                    avatarLocalPath = TelegramMapper.completedPathOf(user?.profilePhoto?.small)
                )
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchStorageSummary(): TelegramStorageSummary? {
        val activeClient = client ?: return null
        return runCatching {
            val stats = activeClient.send(TdApi.GetStorageStatisticsFast())
            TelegramStorageSummary(
                filesSizeBytes = stats.filesSize.coerceAtLeast(0L),
                fileCount = stats.fileCount.coerceAtLeast(0),
                databaseSizeBytes = stats.databaseSize.coerceAtLeast(0L),
                logSizeBytes = stats.logSize.coerceAtLeast(0L)
            )
        }.getOrNull()
    }

    suspend fun optimizeTdlibCache(): TelegramStorageSummary? {
        val activeClient = client ?: return null
        return runCatching {
            activeClient.send(
                TdApi.OptimizeStorage(0L, 0, 0, 0, emptyArray(), longArrayOf(), longArrayOf(), true, 100)
            )
            fetchStorageSummary()
        }.getOrNull()
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    suspend fun translateMessage(
        tdChatId: Long,
        tdMessageId: Long,
        rawText: String,
        targetLanguageCode: String = java.util.Locale.getDefault().language.ifBlank { "en" }
    ): Result<String> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        val byMessage = if (tdMessageId > 0L) {
            runCatching {
                activeClient.send(TdApi.TranslateMessageText(tdChatId, tdMessageId, targetLanguageCode, ""))
            }.getOrNull()?.text?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        if (byMessage != null) return Result.success(byMessage)
        return runCatching {
            val formatted = activeClient.send(
                TdApi.TranslateText(TdApi.FormattedText(rawText, null), targetLanguageCode, "")
            )
            formatted.text.trim().ifEmpty { rawText }
        }.recoverCatching { err ->
            throw Exception(TelegramMapper.formatTelegramError(err), err)
        }
    }

    /**
     * Loads the latest messages for a chat strictly read-only without calling OpenChat or ViewMessages,
     * keeping unread indicators and sender read receipts untouched.
     */
    suspend fun fetchSneakPeekMessages(tdChatId: Long, limit: Int = 12): List<ChatMessage> {
        val activeClient = client ?: return emptyList()
        val history = runCatching {
            activeClient.send(TdApi.GetChatHistory(tdChatId, 0L, 0, limit, false))
        }.getOrNull() ?: return emptyList()
        val rawList = history.messages?.toList().orEmpty()
        if (rawList.isEmpty()) return emptyList()
        val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
        val lastReadOutbox = chat?.lastReadOutboxMessageId ?: 0L
        val profiles = resolveGroupSenderProfiles(activeClient, tdChatId, rawList)
        return rawList.sortedBy { it.date }.map { msg ->
            val key = TelegramMapper.senderKeyOf(msg.senderId)
            TelegramMapper.mapMessageToEntity(msg, lastReadOutbox, key?.let { profiles[it] }).toUiModel()
        }
    }

    fun shutdownClient() {
        updatesJob?.cancel()
        errorsJob?.cancel()
        fileDbFlushJob?.cancel()
        fileStateFlushJob?.cancel()
        chatUpdateFlushJob?.cancel()
        updatesJob = null
        errorsJob = null
        client?.close()
        client = null
    }

    suspend fun fetchStickersAndGifs(): Pair<List<StickerPackItem>, List<GifChoiceItem>> {
        val activeClient = client ?: return emptyList<StickerPackItem>() to emptyList()
        val packs = runCatching {
            val sets = activeClient.send(TdApi.GetInstalledStickerSets(TdApi.StickerTypeRegular()))
            sets.sets?.take(4)?.mapNotNull { info ->
                val full = runCatching { activeClient.send(TdApi.GetStickerSet(info.id)) }.getOrNull()
                    ?: return@mapNotNull null
                val choices = full.stickers.orEmpty().take(24).mapNotNull { st ->
                    val targetFile = st.thumbnail?.file ?: st.sticker ?: return@mapNotNull null
                    val sendFile = st.sticker ?: targetFile
                    val localPath = TelegramMapper.completedPathOf(targetFile)
                    if (localPath == null && targetFile.id > 0) {
                        requestFileDownload(targetFile.id, priority = 16)
                    }
                    StickerChoiceItem(
                        fileId = sendFile.id,
                        emoji = st.emoji.orEmpty(),
                        localPath = localPath
                    )
                }
                if (choices.isEmpty()) null
                else StickerPackItem(setId = full.id, title = full.title ?: info.title ?: "Stickers", stickers = choices)
            }.orEmpty()
        }.getOrDefault(emptyList())

        val gifs = runCatching {
            val anims = activeClient.send(TdApi.GetSavedAnimations())
            anims.animations?.take(24)?.mapNotNull { anim ->
                val file = anim.animation ?: return@mapNotNull null
                val thumb = anim.thumbnail?.file
                val prevPath = TelegramMapper.completedPathOf(thumb) ?: TelegramMapper.completedPathOf(file)
                if (prevPath == null && (thumb?.id ?: 0) > 0) {
                    requestFileDownload(thumb!!.id, priority = 14)
                }
                GifChoiceItem(
                    fileId = file.id,
                    localPath = TelegramMapper.completedPathOf(file),
                    previewPath = prevPath
                )
            }.orEmpty()
        }.getOrDefault(emptyList())

        return packs to gifs
    }

    suspend fun sendSticker(tdChatId: Long, fileId: Int, emoji: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val content = TdApi.InputMessageSticker(
                TdApi.InputSticker(TdApi.InputFileId(fileId), null, 512, 512),
                emoji
            )
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun sendGifAnimation(tdChatId: Long, fileId: Int): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val content = TdApi.InputMessageAnimation(
                TdApi.InputAnimation(TdApi.InputFileId(fileId), null, null, 0, 0, 0),
                null,
                false,
                false
            )
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun sendLocation(tdChatId: Long, latitude: Double, longitude: Double): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val content = TdApi.InputMessageLocation(TdApi.Location(latitude, longitude, 25.0))
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun sendContact(tdChatId: Long, fullName: String, phoneNumber: String): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val clean = fullName.trim().ifBlank { phoneNumber }
            val content = TdApi.InputMessageContact(TdApi.Contact(phoneNumber.trim(), clean, "", "", 0L))
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, null, null, null, content))
            repository.upsertTelegramMessages(listOf(sent), lastReadOutboxByChat[tdChatId] ?: 0L)
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun triggerBotCallback(tdChatId: Long, tdMessageId: Long, callbackData: String): Result<String?> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            val ans = activeClient.send(
                TdApi.GetCallbackQueryAnswer(
                    tdChatId,
                    tdMessageId,
                    TdApi.CallbackQueryPayloadData(callbackData.toByteArray(Charsets.UTF_8))
                )
            )
            ans.text?.takeIf { it.isNotBlank() } ?: ans.url?.takeIf { it.isNotBlank() }
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun recognizeVoiceSpeech(tdChatId: Long, tdMessageId: Long): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        return runCatching {
            activeClient.send(TdApi.RecognizeSpeech(tdChatId, tdMessageId))
            Unit
        }.recoverCatching { throw Exception(TelegramMapper.formatTelegramError(it), it) }
    }

    suspend fun syncTelegramContacts() {
        val activeClient = client ?: return
        if (_state.value.authStep !is TelegramAuthStep.Ready) return
        runCatching {
            val usersRes = activeClient.send(TdApi.GetContacts())
            val ids = usersRes.userIds?.toList().orEmpty().take(120)
            if (ids.isEmpty()) return@runCatching
            val contacts = ArrayList<ContactEntity>(ids.size)
            ids.chunked(15).forEach { chunk ->
                val fetched = coroutineScope {
                    chunk.map { uid -> async { runCatching { activeClient.send(TdApi.GetUser(uid)) }.getOrNull() } }
                        .awaitAll()
                        .filterNotNull()
                }
                fetched.forEach { u ->
                    val name = listOfNotNull(u.firstName?.takeIf { it.isNotBlank() }, u.lastName?.takeIf { it.isNotBlank() })
                        .joinToString(" ")
                        .ifBlank { u.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" } ?: "User ${u.id}" }
                    val handle = u.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }
                        ?: u.phoneNumber?.takeIf { it.isNotBlank() }
                        ?: u.id.toString()
                    val notes = TelegramMapper.formatUserStatusLabel(u.status) ?: ""
                    contacts.add(
                        ContactEntity(
                            id = "tg_user_${u.id}",
                            displayName = name,
                            platformName = "TELEGRAM",
                            handleOrIdentifier = handle,
                            notes = notes
                        )
                    )
                }
            }
            if (contacts.isNotEmpty()) {
                repository.upsertContacts(contacts)
            }
        }
    }

    suspend fun fetchCallHistory(): List<CallLogItem> {
        val activeClient = client ?: return emptyList()
        return runCatching {
            val found = activeClient.send(TdApi.SearchCallMessages("", 40, false))
            found.messages?.toList().orEmpty().mapNotNull { msg ->
                val call = msg.content as? TdApi.MessageCall ?: return@mapNotNull null
                val title = runCatching { activeClient.send(TdApi.GetChat(msg.chatId)).title }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "Telegram Call"
                val missed = call.discardReason is TdApi.CallDiscardReasonMissed ||
                    call.discardReason is TdApi.CallDiscardReasonDeclined
                CallLogItem(
                    messageId = TelegramMapper.messageIdFor(msg.chatId, msg.id),
                    conversationId = TelegramMapper.conversationIdFor(msg.chatId),
                    contactName = title,
                    timestampLabel = LumaTimeFormatter.formatTimestamp(msg.date.toLong() * 1000L),
                    isOutgoing = msg.isOutgoing,
                    isVideo = call.isVideo,
                    isMissed = missed,
                    durationSecs = call.duration.coerceAtLeast(0)
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun loadStorySlide(chatId: Long, storyId: Int, posterTitle: String): StorySlideData? {
        val activeClient = client ?: return null
        return runCatching {
            val story = activeClient.send(TdApi.GetStory(chatId, storyId, false))
            runCatching { activeClient.send(TdApi.OpenStory(chatId, storyId)) }
            var isVideo = false
            var fileId = 0
            var path: String? = null
            when (val c = story.content) {
                is TdApi.StoryContentPhoto -> {
                    val best = c.photo?.sizes?.lastOrNull()?.photo
                    fileId = best?.id ?: 0
                    path = TelegramMapper.completedPathOf(best)
                }
                is TdApi.StoryContentVideo -> {
                    isVideo = true
                    val vid = c.video?.video
                    fileId = vid?.id ?: 0
                    path = TelegramMapper.completedPathOf(vid)
                }
            }
            if (path == null && fileId > 0) {
                requestFileDownload(fileId, priority = 28, forceEvenIfCached = true)
            }
            StorySlideData(
                chatId = chatId,
                storyId = storyId,
                posterTitle = posterTitle,
                caption = story.caption?.text.orEmpty(),
                timestampLabel = LumaTimeFormatter.formatTimestamp(story.date.toLong() * 1000L),
                isVideo = isVideo,
                mediaFileId = fileId,
                mediaLocalPath = path
            )
        }.getOrNull()
    }

    companion object {
        private const val TAG = "OmniChatTelegram"
        private const val FILE_UI_THROTTLE_MS = 180L
        private const val INTERACTIVE_FILE_UI_THROTTLE_MS = 75L
        private const val FILE_STATE_COALESCE_MS = 90L
        private const val FILE_DB_COALESCE_MS = 130L
        private const val CHAT_UPDATE_COALESCE_MS = 160L
        private const val AUTO_VOICE_PREFETCH_BYTES = 2 * 1024 * 1024L
        private const val AUTO_ANIMATION_PREFETCH_BYTES = 4 * 1024 * 1024L
        private const val HISTORY_PAGE_SIZE = 60
        private const val MAX_INITIAL_HISTORY_PAGES = 6
        private const val INITIAL_HISTORY_TARGET = 180

        @Volatile
        private var instance: TelegramIntegrationManager? = null

        fun getInstance(context: Context, repository: OmniChatRepository): TelegramIntegrationManager {
            return instance ?: synchronized(this) {
                instance ?: TelegramIntegrationManager(context.applicationContext, repository).also {
                    instance = it
                }
            }
        }
    }
}
