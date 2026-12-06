package com.omnichat.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations WHERE isArchived = 0 AND isHiddenVault = 0 ORDER BY isPinned DESC, (unreadCount > 0) DESC, sortTimestampMillis DESC")
    fun observeActiveConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isArchived = 1 AND isHiddenVault = 0 ORDER BY sortTimestampMillis DESC")
    fun observeArchivedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isHiddenVault = 1 ORDER BY isPinned DESC, (unreadCount > 0) DESC, sortTimestampMillis DESC")
    fun observeVaultConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE notificationKey = :notificationKey LIMIT 1")
    suspend fun findByNotificationKey(notificationKey: String): ConversationEntity?

    @Query("SELECT COUNT(*) FROM conversations")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(conversation: ConversationEntity)

    @Upsert
    suspend fun upsertAll(conversations: List<ConversationEntity>)

    @Query("UPDATE conversations SET isPinned = :isPinned WHERE id = :id")
    suspend fun updatePin(id: String, isPinned: Boolean)

    @Query("UPDATE conversations SET isArchived = :isArchived WHERE id = :id")
    suspend fun updateArchived(id: String, isArchived: Boolean)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE conversations SET unreadCount = CASE WHEN unreadCount > 0 THEN unreadCount ELSE 1 END WHERE id = :id")
    suspend fun markUnread(id: String)

    @Query("UPDATE conversations SET draftText = :draftText WHERE id = :id")
    suspend fun updateDraftText(id: String, draftText: String?)

    @Query("UPDATE conversations SET messageAutoDeleteTime = :seconds WHERE id = :id")
    suspend fun updateAutoDeleteTime(id: String, seconds: Int)

    @Query("UPDATE conversations SET isHiddenVault = :hidden WHERE id = :id")
    suspend fun updateHiddenVault(id: String, hidden: Boolean)

    @Query("UPDATE conversations SET avatarLocalPath = :localPath WHERE avatarFileId = :fileId AND :fileId > 0")
    suspend fun updateAvatarLocalPath(fileId: Int, localPath: String)

    @Query("DELETE FROM conversations WHERE originName = :originName")
    suspend fun deleteByOrigin(originName: String)

    @Query("DELETE FROM conversations WHERE originName = :originName AND platformName = :platformName")
    suspend fun deleteByOriginAndPlatform(originName: String, platformName: String)

    @Query("DELETE FROM conversations WHERE originName != 'INTEGRATION' OR platformName != 'TELEGRAM'")
    suspend fun purgeLegacyNonTelegram()

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

data class DownloadableMediaHit(
    val messageId: String,
    val conversationId: String,
    val contactName: String,
    val mediaTypeName: String,
    val mediaFileId: Int,
    val mediaLocalPath: String?,
    val mediaFileName: String?,
    val mediaMimeType: String?,
    val mediaSizeBytes: Long,
    val sortTimestampMillis: Long
)

data class MessageSearchHit(
    val messageId: String,
    val conversationId: String,
    val contactName: String,
    val platformName: String,
    val text: String,
    val timestampLabel: String,
    val originName: String,
    val mediaTypeName: String = "NONE"
)

enum class SearchResultFilter(val label: String) {
    ALL("All"),
    TEXT("Text"),
    MEDIA("Media"),
    FILES("Files"),
    LINKS("Links")
}

fun filterSearchHits(
    hits: List<MessageSearchHit>,
    filter: SearchResultFilter
): List<MessageSearchHit> = when (filter) {
    SearchResultFilter.ALL -> hits
    SearchResultFilter.TEXT -> hits.filter { it.mediaTypeName == "NONE" && it.text.isNotBlank() }
    SearchResultFilter.MEDIA -> hits.filter {
        it.mediaTypeName == "PHOTO" ||
            it.mediaTypeName == "VIDEO" ||
            it.mediaTypeName == "STICKER" ||
            it.mediaTypeName == "ANIMATION" ||
            it.mediaTypeName == "VIDEO_NOTE"
    }
    SearchResultFilter.FILES -> hits.filter {
        it.mediaTypeName == "DOCUMENT" || it.mediaTypeName == "VOICE_NOTE" || it.mediaTypeName == "AUDIO"
    }
    SearchResultFilter.LINKS -> hits.filter {
        val lower = it.text.lowercase()
        lower.contains("http://") || lower.contains("https://") || lower.contains("t.me/") || lower.contains("www.")
    }
}

@Dao
interface MessageDao {
    @Query(
        "SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY sortTimestampMillis ASC, LENGTH(id) ASC, id ASC"
    )
    fun observeMessagesForConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<MessageEntity>

    @Query(
        "UPDATE messages SET deliveryStatusName = :deliveryStatusName, errorReason = :errorReason WHERE id = :id"
    )
    suspend fun updateDeliveryStatus(id: String, deliveryStatusName: String, errorReason: String?)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        """
        DELETE FROM messages
        WHERE id LIKE 'out_%'
        AND conversationId = :conversationId
        AND isOutgoing = 1
        AND (text = :text OR (mediaTypeName != 'NONE' AND mediaTypeName = :mediaTypeName))
        AND ABS(sortTimestampMillis - :timestampMillis) < 120000
        """
    )
    suspend fun deleteMatchingOptimisticOutgoing(
        conversationId: String,
        text: String,
        mediaTypeName: String,
        timestampMillis: Long
    )

    @Query(
        """
        SELECT m.id AS messageId,
               m.conversationId AS conversationId,
               c.contactName AS contactName,
               c.platformName AS platformName,
               m.text AS text,
               m.timestampLabel AS timestampLabel,
               m.originName AS originName,
               m.mediaTypeName AS mediaTypeName
        FROM messages m
        INNER JOIN conversations c ON c.id = m.conversationId
        WHERE c.isHiddenVault = 0
          AND (m.text LIKE '%' || :query || '%' OR c.contactName LIKE '%' || :query || '%')
        ORDER BY m.sortTimestampMillis DESC
        LIMIT 50
        """
    )
    suspend fun searchMessages(query: String): List<MessageSearchHit>

    @Upsert
    suspend fun insert(message: MessageEntity)

    @Upsert
    suspend fun insertAll(messages: List<MessageEntity>)

    @Query("SELECT COUNT(*) FROM messages WHERE conversationId = :conversationId")
    suspend fun countForConversation(conversationId: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE conversationId = :conversationId AND text = :text AND sortTimestampMillis = :timestampMillis)")
    suspend fun existsDuplicate(conversationId: String, text: String, timestampMillis: Long): Boolean

    @Query("UPDATE messages SET mediaLocalPath = :localPath WHERE mediaFileId = :fileId AND :fileId > 0")
    suspend fun updateMediaLocalPath(fileId: Int, localPath: String)

    @Query("UPDATE messages SET mediaLocalPath = NULL WHERE mediaFileId = :fileId AND :fileId > 0")
    suspend fun clearMediaLocalPath(fileId: Int)

    @Query("UPDATE messages SET mediaPreviewLocalPath = :localPath WHERE mediaPreviewFileId = :fileId AND :fileId > 0")
    suspend fun updateMediaPreviewLocalPath(fileId: Int, localPath: String)

    @Query("UPDATE messages SET senderAvatarLocalPath = :localPath WHERE senderAvatarFileId = :fileId AND :fileId > 0")
    suspend fun updateSenderAvatarLocalPath(fileId: Int, localPath: String)

    @Query("UPDATE messages SET reactionsJson = :reactionsJson WHERE id = :messageId")
    suspend fun updateReactions(messageId: String, reactionsJson: String?)

    @Query("UPDATE messages SET text = :text, isEdited = 1 WHERE id = :messageId")
    suspend fun updateMessageTextEdited(messageId: String, text: String)

    @Query("UPDATE messages SET isPinned = :isPinned WHERE id = :messageId")
    suspend fun updateMessagePinned(messageId: String, isPinned: Boolean)

    @Query(
        """
        SELECT id FROM messages
        WHERE conversationId = :conversationId
          AND text LIKE '%' || :query || '%'
        ORDER BY sortTimestampMillis DESC
        LIMIT 120
        """
    )
    suspend fun searchIdsInConversation(conversationId: String, query: String): List<String>

    @Query("DELETE FROM messages WHERE id IN (:messageIds)")
    suspend fun deleteByIds(messageIds: List<String>)

    @Query(
        """
        SELECT m.id AS messageId,
               m.conversationId AS conversationId,
               c.contactName AS contactName,
               m.mediaTypeName AS mediaTypeName,
               m.mediaFileId AS mediaFileId,
               m.mediaLocalPath AS mediaLocalPath,
               m.mediaFileName AS mediaFileName,
               m.mediaMimeType AS mediaMimeType,
               m.mediaSizeBytes AS mediaSizeBytes,
               m.sortTimestampMillis AS sortTimestampMillis
        FROM messages m
        INNER JOIN conversations c ON c.id = m.conversationId
        WHERE c.isHiddenVault = 0
          AND m.mediaFileId > 0
          AND m.mediaTypeName IN ('DOCUMENT', 'VIDEO', 'AUDIO', 'PHOTO')
        ORDER BY m.sortTimestampMillis DESC
        LIMIT 150
        """
    )
    fun observeDownloadableMedia(): Flow<List<DownloadableMediaHit>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN conversations c ON c.id = m.conversationId
        WHERE c.isHiddenVault = 0
          AND c.unreadCount > 0
          AND m.isOutgoing = 0
        ORDER BY m.sortTimestampMillis DESC
        LIMIT 240
        """
    )
    suspend fun getRecentUnreadMessages(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND isOutgoing = 1 AND deliveryStatusName = 'SENT'")
    suspend fun getSentOutgoingMessages(conversationId: String): List<MessageEntity>

    @Query("DELETE FROM messages WHERE originName != 'INTEGRATION' OR conversationId NOT IN (SELECT id FROM conversations WHERE platformName = 'TELEGRAM')")
    suspend fun purgeLegacyNonTelegram()

    @Query("DELETE FROM messages WHERE originName = :originName")
    suspend fun deleteByOrigin(originName: String)

    @Query(
        """
        DELETE FROM messages
        WHERE originName = :originName
        AND conversationId IN (SELECT id FROM conversations WHERE platformName = :platformName)
        """
    )
    suspend fun deleteByOriginAndPlatform(originName: String, platformName: String)

    @Query("DELETE FROM messages")
    suspend fun deleteAll()
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY displayName ASC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Upsert
    suspend fun upsert(contact: ContactEntity)

    @Upsert
    suspend fun upsertAll(contacts: List<ContactEntity>)

    @Query("DELETE FROM contacts WHERE platformName != 'TELEGRAM'")
    suspend fun purgeLegacyNonTelegram()

    @Query("DELETE FROM contacts")
    suspend fun deleteAll()
}

@Dao
interface PlatformAccountDao {
    @Query("SELECT * FROM platform_accounts ORDER BY platformName ASC")
    fun observeAll(): Flow<List<PlatformAccountEntity>>

    @Upsert
    suspend fun upsertAll(accounts: List<PlatformAccountEntity>)

    @Query("UPDATE platform_accounts SET status = :status, encryptedTokenBlob = :encryptedTokenBlob WHERE id = :id")
    suspend fun updateAccountConnection(id: String, status: String, encryptedTokenBlob: String?)

    @Query("DELETE FROM platform_accounts WHERE platformName != 'TELEGRAM'")
    suspend fun purgeLegacyNonTelegram()

    @Query("DELETE FROM platform_accounts")
    suspend fun deleteAll()
}

@Dao
interface SavedMessageDao {
    @Query("SELECT * FROM saved_messages ORDER BY isPinned DESC, savedAtMillis DESC")
    fun observeAll(): Flow<List<SavedMessageEntity>>

    @Query("SELECT messageId FROM saved_messages")
    fun observeSavedIds(): Flow<List<String>>

    @Query(
        "UPDATE saved_messages SET collectionName = :collectionName, tagsCsv = :tagsCsv, note = :note WHERE messageId = :messageId"
    )
    suspend fun updateMemoryMetadata(
        messageId: String,
        collectionName: String,
        tagsCsv: String,
        note: String
    )

    @Query("UPDATE saved_messages SET isPinned = :pinned WHERE messageId = :messageId")
    suspend fun updatePinned(messageId: String, pinned: Boolean)

    @Upsert
    suspend fun save(savedMessage: SavedMessageEntity)

    @Query("DELETE FROM saved_messages WHERE messageId = :messageId")
    suspend fun unsave(messageId: String)

    @Query("DELETE FROM saved_messages")
    suspend fun deleteAll()
}

@Dao
interface FollowUpReminderDao {
    @Query("SELECT * FROM follow_up_reminders ORDER BY isCompleted ASC, dueAtMillis ASC")
    fun observeAll(): Flow<List<FollowUpReminderEntity>>

    @Query("SELECT * FROM follow_up_reminders WHERE isCompleted = 0 AND dueAtMillis > :nowMillis ORDER BY dueAtMillis ASC")
    suspend fun getPendingAfter(nowMillis: Long): List<FollowUpReminderEntity>

    @Upsert
    suspend fun upsert(reminder: FollowUpReminderEntity)

    @Query("UPDATE follow_up_reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun markCompleted(id: String, completed: Boolean)

    @Query("DELETE FROM follow_up_reminders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM follow_up_reminders")
    suspend fun deleteAll()
}
