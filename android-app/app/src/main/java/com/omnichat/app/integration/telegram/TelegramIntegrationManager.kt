package com.omnichat.app.integration.telegram

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.omnichat.app.data.repository.OmniChatRepository
import io.github.tdlibandroid.ktx.TdClient
import io.github.tdlibandroid.ktx.TdException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Isolated integration manager handling official TDLib lifecycle, authentication,
 * chat/message syncing, read status updates, text/media sending, and error recovery.
 */
class TelegramIntegrationManager(
    private val context: Context,
    private val repository: OmniChatRepository,
    private val credentialsStore: TelegramCredentialsStore = TelegramCredentialsStore(context)
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastReadOutboxByChat = ConcurrentHashMap<Long, Long>()

    private val _state = MutableStateFlow(TelegramUiState())
    val state: StateFlow<TelegramUiState> = _state.asStateFlow()

    @Volatile
    private var client: TdClient? = null
    private var updatesJob: Job? = null
    private var errorsJob: Job? = null

    init {
        refreshCredentialStatus()
    }

    fun refreshCredentialStatus() {
        val creds = credentialsStore.loadCredentials()
        _state.update { current ->
            current.copy(
                hasCredentials = creds.isValid,
                credentialsFromSecretsFile = creds.fromBuildSecrets,
                savedApiId = creds.apiId,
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

    fun saveCredentialsAndConnect(apiIdText: String, apiHash: String) {
        val parsedId = apiIdText.trim().toIntOrNull()
        if (parsedId == null || parsedId <= 0 || apiHash.trim().isEmpty()) {
            _state.update {
                it.copy(errorMessage = "Enter a valid numeric api_id and non-empty api_hash from my.telegram.org.")
            }
            return
        }

        runCatching {
            credentialsStore.saveRuntimeCredentials(parsedId, apiHash)
        }.onFailure { err ->
            _state.update { it.copy(errorMessage = err.message ?: "Failed to encrypt credentials.") }
            return
        }

        shutdownClient()
        refreshCredentialStatus()
    }

    private fun startClient(creds: TelegramApiCredentials) {
        if (!creds.isValid || client != null) return

        _state.update {
            it.copy(
                authStep = TelegramAuthStep.Initializing,
                connectionLabel = "Initializing TDLib...",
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
                handleUpdate(newClient, update)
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
            is TdApi.UpdateChatReadOutbox -> {
                lastReadOutboxByChat[update.chatId] = update.lastReadOutboxMessageId
                repository.markTelegramOutboxRead(update.chatId, update.lastReadOutboxMessageId)
            }
            is TdApi.UpdateNewMessage -> {
                if (_state.value.authStep is TelegramAuthStep.Ready) {
                    val chat = runCatching { tdClient.send(TdApi.GetChat(update.message.chatId)) }.getOrNull()
                    if (chat != null) {
                        lastReadOutboxByChat[chat.id] = chat.lastReadOutboxMessageId
                        repository.upsertTelegramChat(chat, update.message)
                    } else {
                        val lastRead = lastReadOutboxByChat[update.message.chatId] ?: 0L
                        repository.upsertTelegramMessages(listOf(update.message), lastRead)
                    }
                }
            }
            is TdApi.UpdateChatLastMessage -> {
                if (_state.value.authStep is TelegramAuthStep.Ready) {
                    val chat = runCatching { tdClient.send(TdApi.GetChat(update.chatId)) }.getOrNull()
                    if (chat != null) {
                        lastReadOutboxByChat[chat.id] = chat.lastReadOutboxMessageId
                        repository.upsertTelegramChat(chat, update.lastMessage)
                    }
                }
            }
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
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                try {
                    activeClient.send(TdApi.LoadChats(TdApi.ChatListMain(), 50))
                } catch (e: TdException) {
                    if (e.code != 404) throw e
                }

                val chats = activeClient.send(TdApi.GetChats(TdApi.ChatListMain(), 50))
                val ids = chats.chatIds ?: LongArray(0)
                for (chatId in ids) {
                    val chat = runCatching { activeClient.send(TdApi.GetChat(chatId)) }.getOrNull()
                    if (chat != null) {
                        lastReadOutboxByChat[chat.id] = chat.lastReadOutboxMessageId
                        repository.upsertTelegramChat(chat, chat.lastMessage)
                    }
                }
                _state.update { it.copy(isBusy = false) }
            } catch (e: Exception) {
                Log.w(TAG, "syncMainChats failed", e)
                _state.update {
                    it.copy(isBusy = false, errorMessage = TelegramMapper.formatTelegramError(e))
                }
            }
        }
    }

    fun syncChatHistory(tdChatId: Long) {
        val activeClient = client ?: return
        if (_state.value.authStep !is TelegramAuthStep.Ready) return
        scope.launch {
            try {
                runCatching { activeClient.send(TdApi.OpenChat(tdChatId)) }
                val chat = runCatching { activeClient.send(TdApi.GetChat(tdChatId)) }.getOrNull()
                val lastReadOutbox = chat?.lastReadOutboxMessageId ?: lastReadOutboxByChat[tdChatId] ?: 0L
                if (chat != null) {
                    lastReadOutboxByChat[tdChatId] = lastReadOutbox
                }

                val history = activeClient.send(TdApi.GetChatHistory(tdChatId, 0L, 0, 50, false))
                val msgs = history.messages?.toList().orEmpty()
                if (msgs.isNotEmpty()) {
                    repository.upsertTelegramMessages(msgs, lastReadOutbox)
                    val msgIds = msgs.map { it.id }.toLongArray()
                    runCatching {
                        activeClient.send(TdApi.ViewMessages(tdChatId, msgIds, null, true))
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "syncChatHistory failed for chat=$tdChatId", e)
            }
        }
    }

    suspend fun sendTelegramMessage(
        tdChatId: Long,
        text: String,
        replyToMessageId: Long? = null
    ): Result<Unit> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram is not connected."))
        if (_state.value.authStep !is TelegramAuthStep.Ready) {
            return Result.failure(IllegalStateException("Complete Telegram sign-in before sending."))
        }

        return try {
            val content = TdApi.InputMessageText(
                TdApi.FormattedText(text, emptyArray()),
                null,
                false
            )
            val replyTo = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, "") }
            val sent = activeClient.send(TdApi.SendMessage(tdChatId, null, replyTo, null, null, content))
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

    suspend fun copyUriToUploadCache(uri: Uri, isPhoto: Boolean): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.applicationContext.contentResolver
            val resolvedName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }?.takeIf { it.isNotBlank() } ?: if (isPhoto) "photo_${System.currentTimeMillis()}.jpg" else "document_${System.currentTimeMillis()}"

            val sanitized = resolvedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val uploadDir = File(context.applicationContext.filesDir, "td_uploads").apply { mkdirs() }
            val outFile = File(uploadDir, "${System.currentTimeMillis()}_$sanitized")
            resolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("Unable to read selected file.")

            outFile.absolutePath to resolvedName
        }
    }

    suspend fun sendTelegramAttachment(
        tdChatId: Long,
        localFilePath: String,
        isPhoto: Boolean,
        caption: String = ""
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
            val content: TdApi.InputMessageContent = if (isPhoto) {
                TdApi.InputMessagePhoto(
                    TdApi.InputPhoto(inputFile, null, null, null, 0, 0),
                    formattedCaption,
                    false,
                    null,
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
            repository.clearTelegramIntegrationData()
            repository.updateTelegramAccountStatus("Not connected", "Disconnected")
            runCatching { File(context.applicationContext.filesDir, "td_uploads").deleteRecursively() }
            if (clearRuntimeCredentials) {
                credentialsStore.clearRuntimeCredentials()
            }
            shutdownClient()
            refreshCredentialStatus()
            _state.update { it.copy(isBusy = false) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun shutdownClient() {
        updatesJob?.cancel()
        errorsJob?.cancel()
        updatesJob = null
        errorsJob = null
        client?.close()
        client = null
    }

    companion object {
        private const val TAG = "OmniChatTelegram"
    }
}
