package com.omnichat.app.data.repository

import android.content.Context
import androidx.room.withTransaction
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
import com.omnichat.app.data.preferences.InboxSwipeAction
import com.omnichat.app.data.preferences.LumaAccent
import com.omnichat.app.data.preferences.LumaAvatarShape
import com.omnichat.app.data.preferences.LumaBubbleFill
import com.omnichat.app.data.preferences.LumaBubbleStyle
import com.omnichat.app.data.preferences.LumaChatHeaderStyle
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.data.preferences.LumaCornerStyle
import com.omnichat.app.data.preferences.LumaFocusSpace
import com.omnichat.app.data.preferences.LumaFontFamily
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.data.preferences.LumaTabBarStyle
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.data.preferences.LumaThemePreset
import com.omnichat.app.data.preferences.LumaTimestampStyle
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.integration.telegram.TelegramMediaDecoder
import com.omnichat.app.integration.telegram.TelegramSenderProfile
import com.omnichat.app.ui.chat.ChatDisplayRow
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.buildChatDisplayRows
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.drinkless.tdlib.TdApi

data class TelegramChatUpsertEntry(
    val chat: TdApi.Chat,
    val latestMessage: TdApi.Message?,
    val latestSenderProfile: TelegramSenderProfile? = null
)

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

    val isDarkTheme = prefs.isDarkTheme
    val customization = prefs.customization

    fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)
    fun setThemeMode(mode: LumaThemeMode) = prefs.setThemeMode(mode)
    fun setAccent(accent: LumaAccent) = prefs.setAccent(accent)
    fun setWallpaper(wallpaper: LumaChatWallpaper) = prefs.setWallpaper(wallpaper)
    fun setBubbleStyle(style: LumaBubbleStyle) = prefs.setBubbleStyle(style)
    fun setTextSize(size: LumaMessageTextSize) = prefs.setTextSize(size)
    fun setUiDensity(density: LumaUiDensity) = prefs.setUiDensity(density)
    fun setCornerStyle(style: LumaCornerStyle) = prefs.setCornerStyle(style)
    fun setReducedMotion(enabled: Boolean) = prefs.setReducedMotion(enabled)
    fun setCompactRows(enabled: Boolean) = prefs.setCompactRows(enabled)
    fun setSwipeToReply(enabled: Boolean) = prefs.setSwipeToReply(enabled)
    fun setShowGroupAvatars(enabled: Boolean) = prefs.setShowGroupAvatars(enabled)
    fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
    fun setShowTimeInBubbles(enabled: Boolean) = prefs.setShowTimeInBubbles(enabled)
    fun setThemePreset(preset: LumaThemePreset) = prefs.setThemePreset(preset)
    fun setFontFamily(family: LumaFontFamily) = prefs.setFontFamily(family)
    fun setAvatarShape(shape: LumaAvatarShape) = prefs.setAvatarShape(shape)
    fun setBubbleFill(fill: LumaBubbleFill) = prefs.setBubbleFill(fill)
    fun setTimestampStyle(style: LumaTimestampStyle) = prefs.setTimestampStyle(style)
    fun setChatHeaderStyle(style: LumaChatHeaderStyle) = prefs.setChatHeaderStyle(style)
    fun setTabBarStyle(style: LumaTabBarStyle) = prefs.setTabBarStyle(style)
    fun setSeparateGroupsChannelsTab(enabled: Boolean) = prefs.setSeparateGroupsChannelsTab(enabled)
    fun setShowProfileTab(enabled: Boolean) = prefs.setShowProfileTab(enabled)
    fun setShowDownloadsTab(enabled: Boolean) = prefs.setShowDownloadsTab(enabled)
    fun setSaveDownloadsDirectToStorage(enabled: Boolean) = prefs.setSaveDownloadsDirectToStorage(enabled)
    fun setHideUnstartedChats(enabled: Boolean) = prefs.setHideUnstartedChats(enabled)
    fun setAnimateDpOnChatScroll(enabled: Boolean) = prefs.setAnimateDpOnChatScroll(enabled)
    fun setShowChatBackLabel(enabled: Boolean) = prefs.setShowChatBackLabel(enabled)
    fun setHighQualityProfilePreview(enabled: Boolean) = prefs.setHighQualityProfilePreview(enabled)
    fun setNotifyPersonal(enabled: Boolean) = prefs.setNotifyPersonal(enabled)
    fun setNotifyGroups(enabled: Boolean) = prefs.setNotifyGroups(enabled)
    fun setNotifyChannels(enabled: Boolean) = prefs.setNotifyChannels(enabled)
    fun setNotifyShowPreview(enabled: Boolean) = prefs.setNotifyShowPreview(enabled)
    fun setNotifyMentionsOnlyForGroups(enabled: Boolean) = prefs.setNotifyMentionsOnlyForGroups(enabled)
    fun setQuietHoursEnabled(enabled: Boolean) = prefs.setQuietHoursEnabled(enabled)
    fun setQuietHoursRange(startHour: Int, endHour: Int) = prefs.setQuietHoursRange(startHour, endHour)
    fun setBackgroundLiveSyncEnabled(enabled: Boolean) = prefs.setBackgroundLiveSyncEnabled(enabled)
    fun setActiveSpace(space: LumaFocusSpace) = prefs.setActiveSpace(space)
    fun setSwipeActions(left: InboxSwipeAction, right: InboxSwipeAction) = prefs.setSwipeActions(left, right)
    fun setDailyDigest(enabled: Boolean, hour24: Int = 20) = prefs.setDailyDigest(enabled, hour24)
    val vipConversationIds = prefs.vipConversationIds
    fun toggleVipConversation(conversationId: String): Boolean = prefs.toggleVipConversation(conversationId)
    fun isVipConversation(conversationId: String): Boolean = prefs.isVipConversation(conversationId)
    val perChatWallpapers = prefs.perChatWallpapers
    fun setPerChatWallpaper(conversationId: String, wallpaper: LumaChatWallpaper?) =
        prefs.setPerChatWallpaper(conversationId, wallpaper)
    val macros = prefs.macros
    fun upsertMacro(trigger: String, expansion: String) = prefs.upsertMacro(trigger, expansion)
    fun deleteMacro(trigger: String) = prefs.deleteMacro(trigger)
    val recentSearchQueries = prefs.recentSearchQueries
    fun recordSearchQuery(query: String) = prefs.addRecentSearchQuery(query)
    fun clearRecentSearchQueries() = prefs.clearRecentSearchQueries()
    fun setInAppNotificationSound(enabled: Boolean) = prefs.setInAppNotificationSound(enabled)
    fun setInAppTone(tone: LumaInAppTone) = prefs.setInAppTone(tone)
    fun setAutoLockTimeoutSecs(secs: Int) = prefs.setAutoLockTimeoutSecs(secs)
    fun setFlagSecureEnabled(enabled: Boolean) = prefs.setFlagSecureEnabled(enabled)
    fun resetCustomization() = prefs.resetCustomization()
    fun setGhostReadMode(enabled: Boolean) = prefs.setGhostReadMode(enabled)
    fun setDataSaverMode(enabled: Boolean) = prefs.setDataSaverMode(enabled)
    fun setStripTrackingParams(enabled: Boolean) = prefs.setStripTrackingParams(enabled)
    fun setQuickReplyBarEnabled(enabled: Boolean) = prefs.setQuickReplyBarEnabled(enabled)

    val appLockEnabled = prefs.appLockEnabled
    val decoyPasscodeEnabled = prefs.decoyPasscodeEnabled
    val biometricUnlockEnabled = prefs.biometricUnlockEnabled
    fun setPasscode(pin: String) = prefs.setPasscode(pin)
    fun verifyPasscode(pin: String): Boolean = prefs.verifyPasscode(pin)
    fun verifyPasscodeWithMode(pin: String) = prefs.verifyPasscodeWithMode(pin)
    fun setDecoyPasscode(pin: String) = prefs.setDecoyPasscode(pin)
    fun clearDecoyPasscode() = prefs.clearDecoyPasscode()
    fun disablePasscode() = prefs.disablePasscode()
    fun setBiometricUnlockEnabled(enabled: Boolean) = prefs.setBiometricUnlockEnabled(enabled)

    fun observeActiveConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeActiveConversations()

    fun observeArchivedConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeArchivedConversations()

    fun observeVaultConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeVaultConversations()

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        combine(
            messageDao.observeMessagesForConversation(conversationId),
            LumaTimeFormatter.versionFlow
        ) { list, _ -> list.map { it.toUiModel() } }
            .flowOn(Dispatchers.Default)

    fun observeChatDisplayRows(
        conversationId: String,
        isGroupChat: Boolean,
        lastReadInboxMessageId: Long = 0L
    ): Flow<List<ChatDisplayRow>> =
        combine(
            messageDao.observeMessagesForConversation(conversationId),
            LumaTimeFormatter.versionFlow
        ) { list, _ ->
            buildChatDisplayRows(
                messages = list.map { it.toUiModel() },
                isGroupChat = isGroupChat,
                lastReadInboxMessageId = lastReadInboxMessageId
            )
        }
            .flowOn(Dispatchers.Default)

    suspend fun getMessageCount(conversationId: String): Int =
        messageDao.countForConversation(conversationId)

    fun observeContacts(): Flow<List<ContactEntity>> = contactDao.observeAll()

    suspend fun upsertContacts(contacts: List<ContactEntity>) {
        if (contacts.isNotEmpty()) {
            contactDao.upsertAll(contacts)
        }
    }

    fun observePlatformAccounts(): Flow<List<PlatformAccountEntity>> = platformAccountDao.observeAll()

    fun observeSavedMessages(): Flow<List<SavedMessageEntity>> = savedMessageDao.observeAll()

    fun observeSavedMessageIds(): Flow<Set<String>> =
        savedMessageDao.observeSavedIds().map { it.toSet() }

    fun observeReminders(): Flow<List<FollowUpReminderEntity>> = reminderDao.observeAll()

    fun observeDownloadableMedia(): Flow<List<com.omnichat.app.data.local.dao.DownloadableMediaHit>> =
        messageDao.observeDownloadableMedia()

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

    suspend fun setHiddenVault(conversationId: String, hidden: Boolean) {
        conversationDao.updateHiddenVault(conversationId, hidden)
    }

    suspend fun isConversationHidden(conversationId: String): Boolean =
        conversationDao.getById(conversationId)?.isHiddenVault == true

    suspend fun getRecentUnreadMessages(): List<MessageEntity> =
        messageDao.getRecentUnreadMessages()

    suspend fun markConversationRead(conversationId: String) {
        conversationDao.markRead(conversationId)
    }

    suspend fun markConversationUnread(conversationId: String) {
        conversationDao.markUnread(conversationId)
    }

    suspend fun setPinned(conversationId: String, pinned: Boolean) {
        conversationDao.updatePin(conversationId, pinned)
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
        val formattedTime = LumaTimeFormatter.formatTimestamp(nowMillis)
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
        upsertTelegramChatsBatch(
            listOf(TelegramChatUpsertEntry(chat, latestMessage, latestSenderProfile))
        )
    }

    suspend fun upsertTelegramChatsBatch(entries: List<TelegramChatUpsertEntry>) {
        if (entries.isEmpty()) return
        db.withTransaction {
            val convIds = entries.map { TelegramMapper.conversationIdFor(it.chat.id) }
            val existingConvs = HashMap<String, ConversationEntity>(convIds.size)
            convIds.chunked(450).forEach { chunk ->
                conversationDao.getByIds(chunk).forEach { existingConvs[it.id] = it }
            }

            val convEntities = ArrayList<ConversationEntity>(entries.size)
            val rawLatestMessages = ArrayList<MessageEntity>(entries.size)

            for (entry in entries) {
                val rawMapped = TelegramMapper.mapChatToEntity(entry.chat)
                val existing = existingConvs[rawMapped.id]
                val hasServerPositions = !entry.chat.positions.isNullOrEmpty()
                val preservedAvatarPath = rawMapped.avatarLocalPath ?: existing
                    ?.takeIf { it.avatarFileId == rawMapped.avatarFileId && !it.avatarLocalPath.isNullOrBlank() }
                    ?.avatarLocalPath
                convEntities.add(
                    rawMapped.copy(
                        isPinned = if (hasServerPositions) rawMapped.isPinned else (existing?.isPinned ?: false),
                        isArchived = if (hasServerPositions) rawMapped.isArchived else (existing?.isArchived ?: false),
                        isHiddenVault = existing?.isHiddenVault ?: false,
                        avatarLocalPath = preservedAvatarPath
                    )
                )
                entry.latestMessage?.let { latest ->
                    rawLatestMessages.add(
                        TelegramMapper.mapMessageToEntity(
                            message = latest,
                            lastReadOutboxMessageId = entry.chat.lastReadOutboxMessageId,
                            senderProfile = entry.latestSenderProfile
                        )
                    )
                }
            }

            conversationDao.upsertAll(convEntities)

            if (rawLatestMessages.isNotEmpty()) {
                val existingMsgs = loadExistingMessagesMap(rawLatestMessages.map { it.id })
                val mergedMsgs = rawLatestMessages.map { mergePreservedPaths(it, existingMsgs[it.id]) }
                for (msg in mergedMsgs) {
                    if (msg.isOutgoing) {
                        messageDao.deleteMatchingOptimisticOutgoing(
                            conversationId = msg.conversationId,
                            text = msg.text,
                            mediaTypeName = msg.mediaTypeName,
                            timestampMillis = msg.sortTimestampMillis
                        )
                    }
                }
                messageDao.insertAll(mergedMsgs)
            }
        }
    }

    suspend fun upsertTelegramMessages(
        messages: List<TdApi.Message>,
        lastReadOutboxMessageId: Long = 0L,
        senderProfiles: Map<String, TelegramSenderProfile> = emptyMap()
    ): List<MessageEntity> {
        if (messages.isEmpty()) return emptyList()
        val rawEntities = messages.map { msg ->
            val senderKey = TelegramMapper.senderKeyOf(msg.senderId)
            TelegramMapper.mapMessageToEntity(
                message = msg,
                lastReadOutboxMessageId = lastReadOutboxMessageId,
                senderProfile = senderKey?.let { senderProfiles[it] }
            )
        }
        return db.withTransaction {
            val convIds = rawEntities.map { it.conversationId }.distinct()
            val validConvIds = HashSet<String>(convIds.size)
            convIds.chunked(450).forEach { chunk ->
                conversationDao.getByIds(chunk).forEach { validConvIds.add(it.id) }
            }
            val scopedEntities = if (validConvIds.size == convIds.size) {
                rawEntities
            } else {
                rawEntities.filter { validConvIds.contains(it.conversationId) }
            }
            if (scopedEntities.isEmpty()) return@withTransaction emptyList()

            val existingById = loadExistingMessagesMap(scopedEntities.map { it.id })
            val mapped = scopedEntities.map { mergePreservedPaths(it, existingById[it.id]) }
            for (msg in mapped) {
                if (msg.isOutgoing) {
                    messageDao.deleteMatchingOptimisticOutgoing(
                        conversationId = msg.conversationId,
                        text = msg.text,
                        mediaTypeName = msg.mediaTypeName,
                        timestampMillis = msg.sortTimestampMillis
                    )
                }
            }
            messageDao.insertAll(mapped)
            mapped
        }
    }

    private suspend fun loadExistingMessagesMap(ids: List<String>): Map<String, MessageEntity> {
        if (ids.isEmpty()) return emptyMap()
        val result = HashMap<String, MessageEntity>(ids.size)
        ids.chunked(450).forEach { chunk ->
            messageDao.getByIds(chunk).forEach { result[it.id] = it }
        }
        return result
    }

    private fun mergePreservedPaths(entity: MessageEntity, existing: MessageEntity?): MessageEntity {
        if (existing == null) return entity
        val resolvedSenderAvatarId = if (entity.senderAvatarFileId > 0) entity.senderAvatarFileId else existing.senderAvatarFileId
        return entity.copy(
            mediaLocalPath = entity.mediaLocalPath
                ?: existing.mediaLocalPath?.takeIf { existing.mediaFileId == entity.mediaFileId },
            mediaPreviewLocalPath = entity.mediaPreviewLocalPath
                ?: existing.mediaPreviewLocalPath?.takeIf { existing.mediaPreviewFileId == entity.mediaPreviewFileId },
            senderName = entity.senderName ?: existing.senderName,
            senderAvatarFileId = resolvedSenderAvatarId,
            senderAvatarLocalPath = entity.senderAvatarLocalPath
                ?: existing.senderAvatarLocalPath?.takeIf { existing.senderAvatarFileId == resolvedSenderAvatarId }
        )
    }

    suspend fun onTelegramFileDownloaded(fileId: Int, localPath: String) {
        if (fileId <= 0 || localPath.isBlank()) return
        onTelegramFilesDownloaded(mapOf(fileId to localPath))
    }

    suspend fun onTelegramFilesDownloaded(updates: Map<Int, String>) {
        if (updates.isEmpty()) return
        db.withTransaction {
            updates.forEach { (fileId, localPath) ->
                if (fileId > 0 && localPath.isNotBlank()) {
                    conversationDao.updateAvatarLocalPath(fileId, localPath)
                    messageDao.updateMediaLocalPath(fileId, localPath)
                    messageDao.updateMediaPreviewLocalPath(fileId, localPath)
                    messageDao.updateSenderAvatarLocalPath(fileId, localPath)
                }
            }
        }
    }

    suspend fun clearTelegramMediaCachePath(fileId: Int) {
        if (fileId <= 0) return
        messageDao.clearMediaLocalPath(fileId)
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

    suspend fun updateTelegramMessageReactions(
        tdChatId: Long,
        tdMessageId: Long,
        reactionsJson: String?
    ) {
        val msgId = TelegramMapper.messageIdFor(tdChatId, tdMessageId)
        messageDao.updateReactions(msgId, reactionsJson)
    }

    suspend fun updateTelegramMessageEdited(
        tdChatId: Long,
        tdMessageId: Long,
        newText: String
    ) {
        val msgId = TelegramMapper.messageIdFor(tdChatId, tdMessageId)
        messageDao.updateMessageTextEdited(msgId, newText)
    }

    suspend fun updateTelegramMessagePinned(
        tdChatId: Long,
        tdMessageId: Long,
        isPinned: Boolean
    ) {
        val msgId = TelegramMapper.messageIdFor(tdChatId, tdMessageId)
        messageDao.updateMessagePinned(msgId, isPinned)
    }

    suspend fun updateTelegramChatDraft(tdChatId: Long, draftText: String?) {
        conversationDao.updateDraftText(
            id = TelegramMapper.conversationIdFor(tdChatId),
            draftText = draftText?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun updateTelegramAutoDeleteTime(tdChatId: Long, seconds: Int) {
        conversationDao.updateAutoDeleteTime(
            id = TelegramMapper.conversationIdFor(tdChatId),
            seconds = seconds.coerceAtLeast(0)
        )
    }

    suspend fun searchIdsInConversation(conversationId: String, query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return messageDao.searchIdsInConversation(conversationId, trimmed)
    }

    suspend fun deleteMessagesByIds(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        messageIds.chunked(450).forEach { chunk ->
            messageDao.deleteByIds(chunk)
        }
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

    suspend fun updateSavedMemoryMetadata(
        messageId: String,
        collectionName: String,
        tagsCsv: String,
        note: String
    ) {
        savedMessageDao.updateMemoryMetadata(
            messageId = messageId,
            collectionName = collectionName.trim().ifBlank { "General" },
            tagsCsv = tagsCsv.trim(),
            note = note.trim()
        )
    }

    suspend fun toggleSavedPin(messageId: String, currentlyPinned: Boolean) {
        savedMessageDao.updatePinned(messageId, !currentlyPinned)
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

    suspend fun getPendingReminders(nowMillis: Long = System.currentTimeMillis()): List<FollowUpReminderEntity> {
        return reminderDao.getPendingAfter(nowMillis)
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
