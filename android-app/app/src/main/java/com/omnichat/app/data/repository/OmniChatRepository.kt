package com.omnichat.app.data.repository

import android.content.Context
import com.omnichat.app.data.local.OmniChatDatabase
import com.omnichat.app.data.local.SampleDatabaseSeed
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.data.preferences.AppPreferences
import com.omnichat.app.data.preferences.LumaAccent
import com.omnichat.app.data.preferences.LumaBubbleStyle
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.integration.telegram.TelegramMediaDecoder
import com.omnichat.app.integration.telegram.TelegramSenderProfile
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.drinkless.tdlib.TdApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single source of truth coordinating Room local storage for Telegram TDLib chats,
 * saved messages, reminders, and privacy deletion controls.
 */
class OmniChatRepository(
    private val db: OmniChatDatabase,
    private val prefs: AppPreferences
) {
    private val conversationDao = db.conversationDao()
    private val messageDao = db.messageDao()
    private val contactDao = db.contactDao()
    private val platformAccountDao = db.platformAccountDao()
    private val savedMessageDao = db.savedMessageDao()
    private val reminderDao = db.followUpReminderDao()

    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

    val isDarkTheme = prefs.isDarkTheme
    val customization = prefs.customization

    fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)
    fun setAccent(accent: LumaAccent) = prefs.setAccent(accent)
    fun setWallpaper(wallpaper: LumaChatWallpaper) = prefs.setWallpaper(wallpaper)
    fun setBubbleStyle(style: LumaBubbleStyle) = prefs.setBubbleStyle(style)
    fun setTextSize(size: LumaMessageTextSize) = prefs.setTextSize(size)
    fun setCompactRows(enabled: Boolean) = prefs.setCompactRows(enabled)
    fun setSwipeToReply(enabled: Boolean) = prefs.setSwipeToReply(enabled)
    fun setShowGroupAvatars(enabled: Boolean) = prefs.setShowGroupAvatars(enabled)
    fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
    fun setShowTimeInBubbles(enabled: Boolean) = prefs.setShowTimeInBubbles(enabled)
    fun resetCustomization() = prefs.resetCustomization()

    fun observeActiveConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeActiveConversations()

    fun observeArchivedConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeArchivedConversations()

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeMessagesForConversation(conversationId)
            .map { list -> list.map { it.toUiModel() } }

    fun observeContacts(): Flow<List<ContactEntity>> = contactDao.observeAll()

    fun observePlatformAccounts(): Flow<List<PlatformAccountEntity>> = platformAccountDao.observeAll()

    fun observeSavedMessages(): Flow<List<SavedMessageEntity>> = savedMessageDao.observeAll()

    fun observeSavedMessageIds(): Flow<Set<String>> =
        savedMessageDao.observeSavedIds().map { it.toSet() }

    fun observeReminders(): Flow<List<FollowUpReminderEntity>> = reminderDao.observeAll()

    suspend fun ensureInitialSeed() {
        if (!prefs.hasCleanedLegacyMultiPlatform) {
            messageDao.purgeLegacyNonTelegram()
            contactDao.purgeLegacyNonTelegram()
            platformAccountDao.purgeLegacyNonTelegram()
            conversationDao.purgeLegacyNonTelegram()
            prefs.hasCleanedLegacyMultiPlatform = true
        }
        platformAccountDao.upsertAll(SampleDatabaseSeed.platformAccountEntities())
    }

    suspend fun restoreSampleData() {
        ensureInitialSeed()
    }

    suspend fun togglePin(conversationId: String) {
        val current = conversationDao.getById(conversationId) ?: return
        conversationDao.updatePin(conversationId, !current.isPinned)
    }

    suspend fun setArchived(conversationId: String, archived: Boolean) {
        conversationDao.updateArchived(conversationId, archived)
    }

    suspend fun markConversationRead(conversationId: String) {
        conversationDao.markRead(conversationId)
    }

    suspend fun getConversationById(conversationId: String): ConversationEntity? =
        conversationDao.getById(conversationId)

    suspend fun getMessageById(messageId: String): MessageEntity? =
        messageDao.getById(messageId)

    suspend fun recordOutgoingMessage(
        conversationId: String,
        rawText: String,
        messageOrigin: DataOriginLabel,
        deliveryStatus: MessageDeliveryStatus,
        errorReason: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
        messageId: String = "out_${conversationId}_$nowMillis",
        preserveConversationOrigin: Boolean = true,
        media: ChatMediaInfo? = null
    ): MessageEntity? {
        val text = rawText.trim()
        if (text.isEmpty() && media == null) return null

        val existing = conversationDao.getById(conversationId) ?: return null
        val formattedTime = timeFormatter.format(Date(nowMillis))
        val message = MessageEntity(
            id = messageId,
            conversationId = conversationId,
            text = text,
            timestampLabel = formattedTime,
            sortTimestampMillis = nowMillis,
            isOutgoing = true,
            originName = messageOrigin.name,
            deliveryStatusName = deliveryStatus.name,
            errorReason = errorReason,
            mediaTypeName = (media?.type ?: MessageMediaType.NONE).name,
            mediaFileId = media?.fileId ?: 0,
            mediaLocalPath = media?.localPath,
            mediaPreviewFileId = media?.previewFileId ?: 0,
            mediaPreviewLocalPath = media?.previewLocalPath,
            mediaFileName = media?.fileName,
            mediaMimeType = media?.mimeType,
            mediaSizeBytes = media?.sizeBytes ?: 0L,
            mediaDurationSecs = media?.durationSecs ?: 0
        )
        messageDao.insert(message)

        val previewLine = when {
            text.isNotEmpty() -> text
            media?.type == MessageMediaType.PHOTO -> "[Photo]"
            media?.type == MessageMediaType.DOCUMENT -> media.fileName?.let { "[Document] $it" } ?: "[Document]"
            else -> "[Media]"
        }
        val nextConversationOrigin = if (preserveConversationOrigin) {
            existing.originName
        } else {
            messageOrigin.name
        }
        conversationDao.upsert(
            existing.copy(
                lastMessage = previewLine,
                timestampLabel = formattedTime,
                sortTimestampMillis = nowMillis,
                unreadCount = 0,
                originName = nextConversationOrigin
            )
        )
        return message
    }

    suspend fun updateMessageDeliveryStatus(
        messageId: String,
        deliveryStatus: MessageDeliveryStatus,
        errorReason: String? = null
    ) {
        messageDao.updateDeliveryStatus(
            id = messageId,
            deliveryStatusName = deliveryStatus.name,
            errorReason = errorReason
        )
    }

    suspend fun replaceOptimisticMessage(
        tempMessageId: String,
        canonicalMessage: MessageEntity
    ) {
        messageDao.deleteById(tempMessageId)
        messageDao.insert(canonicalMessage)
    }

    suspend fun sendLocalMessage(
        conversationId: String,
        rawText: String,
        origin: DataOriginLabel = DataOriginLabel.LOCAL_TEST,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val deliveryStatus = if (origin == DataOriginLabel.SAMPLE || origin == DataOriginLabel.LOCAL_TEST) {
            MessageDeliveryStatus.LOCAL_ONLY
        } else {
            MessageDeliveryStatus.SENT
        }
        recordOutgoingMessage(
            conversationId = conversationId,
            rawText = rawText,
            messageOrigin = origin,
            deliveryStatus = deliveryStatus,
            nowMillis = nowMillis,
            messageId = "msg_${conversationId}_$nowMillis",
            preserveConversationOrigin = origin != DataOriginLabel.LOCAL_TEST
        )
    }

    suspend fun upsertTelegramChat(
        chat: TdApi.Chat,
        latestMessage: TdApi.Message?,
        latestSenderProfile: TelegramSenderProfile? = null
    ) {
        val convId = TelegramMapper.conversationIdFor(chat.id)
        val existing = conversationDao.getById(convId)
        val rawMapped = TelegramMapper.mapChatToEntity(chat)
        val preservedAvatarPath = rawMapped.avatarLocalPath ?: existing
            ?.takeIf { it.avatarFileId == rawMapped.avatarFileId && !it.avatarLocalPath.isNullOrBlank() }
            ?.avatarLocalPath
        val mapped = rawMapped.copy(
            isPinned = existing?.isPinned ?: false,
            isArchived = existing?.isArchived ?: false,
            avatarLocalPath = preservedAvatarPath
        )
        conversationDao.upsert(mapped)

        if (latestMessage != null) {
            val mappedMsg = TelegramMapper.mapMessageToEntity(
                message = latestMessage,
                lastReadOutboxMessageId = chat.lastReadOutboxMessageId,
                senderProfile = latestSenderProfile
            )
            if (mappedMsg.isOutgoing) {
                messageDao.deleteMatchingOptimisticOutgoing(
                    conversationId = mappedMsg.conversationId,
                    text = mappedMsg.text,
                    mediaTypeName = mappedMsg.mediaTypeName,
                    timestampMillis = mappedMsg.sortTimestampMillis
                )
            }
            messageDao.insert(preserveExistingLocalPaths(mappedMsg))
        }

        contactDao.upsert(
            ContactEntity(
                id = "contact_$convId",
                displayName = mapped.contactName,
                platformName = MessagingPlatform.TELEGRAM.name,
                handleOrIdentifier = "Telegram ID ${chat.id}",
                notes = "Synced via Telegram TDLib"
            )
        )
    }

    suspend fun upsertTelegramMessages(
        messages: List<TdApi.Message>,
        lastReadOutboxMessageId: Long = 0L,
        senderProfiles: Map<String, TelegramSenderProfile> = emptyMap()
    ): List<MessageEntity> {
        if (messages.isEmpty()) return emptyList()
        val mapped = messages.map { msg ->
            val senderKey = TelegramMapper.senderKeyOf(msg.senderId)
            val entity = TelegramMapper.mapMessageToEntity(
                message = msg,
                lastReadOutboxMessageId = lastReadOutboxMessageId,
                senderProfile = senderKey?.let { senderProfiles[it] }
            )
            preserveExistingLocalPaths(entity)
        }
        mapped.filter { it.isOutgoing }.forEach { msg ->
            messageDao.deleteMatchingOptimisticOutgoing(
                conversationId = msg.conversationId,
                text = msg.text,
                mediaTypeName = msg.mediaTypeName,
                timestampMillis = msg.sortTimestampMillis
            )
        }
        messageDao.insertAll(mapped)
        return mapped
    }

    private suspend fun preserveExistingLocalPaths(entity: MessageEntity): MessageEntity {
        val needsMedia = entity.mediaTypeName != MessageMediaType.NONE.name &&
            (entity.mediaLocalPath == null || entity.mediaPreviewLocalPath == null)
        val needsSender = !entity.isOutgoing &&
            (entity.senderName.isNullOrBlank() || (entity.senderAvatarFileId > 0 && entity.senderAvatarLocalPath.isNullOrBlank()))
        if (!needsMedia && !needsSender) return entity
        val existing = messageDao.getById(entity.id) ?: return entity
        return entity.copy(
            mediaLocalPath = entity.mediaLocalPath
                ?: existing.mediaLocalPath?.takeIf { existing.mediaFileId == entity.mediaFileId },
            mediaPreviewLocalPath = entity.mediaPreviewLocalPath
                ?: existing.mediaPreviewLocalPath?.takeIf { existing.mediaPreviewFileId == entity.mediaPreviewFileId },
            senderName = entity.senderName ?: existing.senderName,
            senderAvatarFileId = if (entity.senderAvatarFileId > 0) entity.senderAvatarFileId else existing.senderAvatarFileId,
            senderAvatarLocalPath = entity.senderAvatarLocalPath
                ?: existing.senderAvatarLocalPath?.takeIf {
                    existing.senderAvatarFileId == (if (entity.senderAvatarFileId > 0) entity.senderAvatarFileId else existing.senderAvatarFileId)
                }
        )
    }

    suspend fun onTelegramFileDownloaded(fileId: Int, localPath: String) {
        if (fileId <= 0 || localPath.isBlank()) return
        conversationDao.updateAvatarLocalPath(fileId, localPath)
        messageDao.updateMediaLocalPath(fileId, localPath)
        messageDao.updateMediaPreviewLocalPath(fileId, localPath)
        messageDao.updateSenderAvatarLocalPath(fileId, localPath)
    }

    suspend fun markTelegramOutboxRead(chatId: Long, lastReadOutboxMessageId: Long) {
        if (lastReadOutboxMessageId <= 0L) return
        val convId = TelegramMapper.conversationIdFor(chatId)
        val candidates = messageDao.getSentOutgoingMessages(convId)
        candidates.forEach { entity ->
            val tdMsgId = TelegramMapper.extractMessageId(entity.id)
            if (tdMsgId != null && tdMsgId <= lastReadOutboxMessageId) {
                messageDao.updateDeliveryStatus(
                    id = entity.id,
                    deliveryStatusName = MessageDeliveryStatus.READ.name,
                    errorReason = null
                )
            }
        }
    }

    suspend fun updateTelegramAccountStatus(accountLabel: String, status: String) {
        platformAccountDao.updateAccountConnection(
            id = "acct_telegram",
            status = status,
            encryptedTokenBlob = null
        )
        platformAccountDao.upsertAll(
            listOf(
                PlatformAccountEntity(
                    id = "acct_telegram",
                    platformName = MessagingPlatform.TELEGRAM.name,
                    accountLabel = accountLabel,
                    status = status,
                    capabilityTier = "Telegram TDLib Connected (Full Official API)"
                )
            )
        )
    }

    suspend fun clearTelegramIntegrationData() {
        messageDao.deleteByOriginAndPlatform(
            originName = DataOriginLabel.INTEGRATION.name,
            platformName = MessagingPlatform.TELEGRAM.name
        )
        conversationDao.deleteByOriginAndPlatform(
            originName = DataOriginLabel.INTEGRATION.name,
            platformName = MessagingPlatform.TELEGRAM.name
        )
        TelegramMediaDecoder.clearCache()
    }

    suspend fun searchMessages(query: String): List<MessageSearchHit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return messageDao.searchMessages(trimmed)
    }

    suspend fun toggleSavedMessage(
        message: ChatMessage,
        conversation: ConversationItem,
        isCurrentlySaved: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (isCurrentlySaved) {
            savedMessageDao.unsave(message.id)
        } else {
            savedMessageDao.save(
                SavedMessageEntity(
                    messageId = message.id,
                    conversationId = conversation.id,
                    contactName = conversation.contactName,
                    platformName = conversation.platform.displayName,
                    messageText = message.text.ifBlank {
                        message.media?.fileName
                            ?: message.media?.type?.name?.let { "[$it]" }
                            ?: "[Media]"
                    },
                    savedAtMillis = nowMillis
                )
            )
        }
    }

    suspend fun addReminder(
        conversationId: String,
        contactName: String,
        note: String,
        dueAtMillis: Long
    ): FollowUpReminderEntity {
        val entity = FollowUpReminderEntity(
            id = "rem_${conversationId}_$dueAtMillis",
            conversationId = conversationId,
            contactName = contactName,
            note = note.trim().ifEmpty { "Follow up with $contactName" },
            dueAtMillis = dueAtMillis,
            isCompleted = false
        )
        reminderDao.upsert(entity)
        return entity
    }

    suspend fun toggleReminderCompleted(id: String, completed: Boolean) {
        reminderDao.markCompleted(id, completed)
    }

    suspend fun deleteReminder(id: String) {
        reminderDao.deleteById(id)
    }

    suspend fun clearAllLocalData() {
        reminderDao.deleteAll()
        savedMessageDao.deleteAll()
        messageDao.deleteAll()
        conversationDao.deleteAll()
        contactDao.deleteAll()
        platformAccountDao.deleteAll()
        prefs.hasCleanedLegacyMultiPlatform = true
        TelegramMediaDecoder.clearCache()
    }

    companion object {
        @Volatile
        private var instance: OmniChatRepository? = null

        fun getInstance(context: Context): OmniChatRepository {
            return instance ?: synchronized(this) {
                instance ?: OmniChatRepository(
                    db = OmniChatDatabase.getInstance(context),
                    prefs = AppPreferences(context)
                ).also { instance = it }
            }
        }
    }
}
