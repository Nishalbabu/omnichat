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
import com.omnichat.app.notifications.ParsedNotificationPayload
import com.omnichat.app.notifications.NotificationParser
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single source of truth coordinating Room local storage, notification ingestion,
 * saved messages, reminders, and privacy deletion controls (Task 5.6).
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

    fun setDarkTheme(enabled: Boolean) {
        prefs.setDarkTheme(enabled)
    }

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
        if (!prefs.hasSeededInitialSample && conversationDao.count() == 0) {
            seedSampleData()
            prefs.hasSeededInitialSample = true
        }
    }

    suspend fun restoreSampleData() {
        seedSampleData()
        prefs.hasSeededInitialSample = true
    }

    private suspend fun seedSampleData() {
        conversationDao.upsertAll(SampleDatabaseSeed.conversationEntities())
        messageDao.insertAll(SampleDatabaseSeed.messageEntities())
        contactDao.upsertAll(SampleDatabaseSeed.contactEntities())
        platformAccountDao.upsertAll(SampleDatabaseSeed.platformAccountEntities())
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

    suspend fun sendLocalMessage(
        conversationId: String,
        rawText: String,
        origin: DataOriginLabel = DataOriginLabel.LOCAL_TEST,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        val existing = conversationDao.getById(conversationId) ?: return
        val formattedTime = timeFormatter.format(Date(nowMillis))

        val message = MessageEntity(
            id = "msg_${conversationId}_$nowMillis",
            conversationId = conversationId,
            text = text,
            timestampLabel = formattedTime,
            sortTimestampMillis = nowMillis,
            isOutgoing = true,
            originName = origin.name
        )
        messageDao.insert(message)

        conversationDao.upsert(
            existing.copy(
                lastMessage = text,
                timestampLabel = formattedTime,
                sortTimestampMillis = nowMillis,
                unreadCount = 0,
                originName = origin.name
            )
        )
    }

    /**
     * Stores a permitted Android notification grouped by [ParsedNotificationPayload.groupingKey],
     * avoiding duplicate entries when Android re-posts updated notifications (Tasks 6.6–6.7).
     */
    suspend fun ingestNotification(payload: ParsedNotificationPayload) {
        val existing = conversationDao.findByNotificationKey(payload.groupingKey)
        val conversationId = existing?.id ?: "notif_${payload.groupingKey.hashCode()}"
        val formattedTime = timeFormatter.format(Date(payload.timestampMillis))

        val isDuplicate = messageDao.existsDuplicate(
            conversationId = conversationId,
            text = payload.messageBody,
            timestampMillis = payload.timestampMillis
        )
        if (isDuplicate) return

        val updatedConversation = if (existing != null) {
            existing.copy(
                lastMessage = payload.messageBody,
                timestampLabel = formattedTime,
                sortTimestampMillis = payload.timestampMillis,
                unreadCount = existing.unreadCount + 1,
                isArchived = false,
                originName = DataOriginLabel.NOTIFICATION.name
            )
        } else {
            ConversationEntity(
                id = conversationId,
                contactName = payload.senderTitle,
                avatarInitials = NotificationParser.buildInitials(payload.senderTitle),
                lastMessage = payload.messageBody,
                timestampLabel = formattedTime,
                sortTimestampMillis = payload.timestampMillis,
                unreadCount = 1,
                platformName = payload.platform.name,
                categoryName = ConversationCategory.PERSONAL.name,
                isPinned = false,
                isArchived = false,
                originName = DataOriginLabel.NOTIFICATION.name,
                notificationKey = payload.groupingKey
            )
        }

        conversationDao.upsert(updatedConversation)
        messageDao.insert(
            MessageEntity(
                id = "notif_msg_${conversationId}_${payload.timestampMillis}",
                conversationId = conversationId,
                text = payload.messageBody,
                timestampLabel = formattedTime,
                sortTimestampMillis = payload.timestampMillis,
                isOutgoing = false,
                originName = DataOriginLabel.NOTIFICATION.name
            )
        )

        contactDao.upsert(
            ContactEntity(
                id = "contact_$conversationId",
                displayName = payload.senderTitle,
                platformName = payload.platform.name,
                handleOrIdentifier = "Notification contact",
                notes = "Captured via Android Notification Access"
            )
        )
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
                    messageText = message.text,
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

    suspend fun clearNotificationHistory() {
        messageDao.deleteByOrigin(DataOriginLabel.NOTIFICATION.name)
        conversationDao.deleteByOrigin(DataOriginLabel.NOTIFICATION.name)
    }

    suspend fun clearAllLocalData() {
        reminderDao.deleteAll()
        savedMessageDao.deleteAll()
        messageDao.deleteAll()
        conversationDao.deleteAll()
        contactDao.deleteAll()
        platformAccountDao.deleteAll()
        prefs.hasSeededInitialSample = true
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
