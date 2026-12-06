package com.omnichat.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room table storing unified conversations locally on-device.
 */
@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["isArchived", "isPinned", "sortTimestampMillis"]),
        Index(value = ["avatarFileId"])
    ]
)
data class ConversationEntity(
    @PrimaryKey val id: String,
    val contactName: String,
    val avatarInitials: String,
    val lastMessage: String,
    val timestampLabel: String,
    val sortTimestampMillis: Long,
    val unreadCount: Int,
    val platformName: String,
    val categoryName: String,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val originName: String,
    val notificationKey: String? = null,
    val avatarFileId: Int = 0,
    val avatarLocalPath: String? = null,
    val draftText: String? = null,
    val folderIdsCsv: String? = null,
    val unreadMentionCount: Int = 0,
    val lastReadInboxMessageId: Long = 0L,
    val messageAutoDeleteTime: Int = 0,
    val isHiddenVault: Boolean = false
)

/**
 * Room table storing individual messages linked to [ConversationEntity] via foreign key.
 */
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("conversationId"),
        Index(value = ["conversationId", "sortTimestampMillis"]),
        Index("mediaFileId"),
        Index("mediaPreviewFileId"),
        Index("senderAvatarFileId")
    ]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val text: String,
    val timestampLabel: String,
    val sortTimestampMillis: Long,
    val isOutgoing: Boolean,
    val originName: String,
    val deliveryStatusName: String = "NONE",
    val errorReason: String? = null,
    val mediaTypeName: String = "NONE",
    val mediaFileId: Int = 0,
    val mediaLocalPath: String? = null,
    val mediaPreviewFileId: Int = 0,
    val mediaPreviewLocalPath: String? = null,
    val mediaFileName: String? = null,
    val mediaMimeType: String? = null,
    val mediaSizeBytes: Long = 0L,
    val mediaDurationSecs: Int = 0,
    val senderName: String? = null,
    val senderAvatarFileId: Int = 0,
    val senderAvatarLocalPath: String? = null,
    val reactionsJson: String? = null,
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val replyToMessageId: Long = 0L,
    val replyPreviewText: String? = null,
    val forwardFromName: String? = null,
    val mediaAlbumId: Long = 0L,
    val textEntitiesJson: String? = null,
    val pollJson: String? = null,
    val replyThreadCount: Int = 0,
    val botButtonsJson: String? = null
)

/**
 * Room table storing unified contacts across supported platforms.
 */
@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val platformName: String,
    val handleOrIdentifier: String,
    val notes: String
)

/**
 * Room table storing connected/configured platform account metadata (never plaintext passwords).
 */
@Entity(tableName = "platform_accounts")
data class PlatformAccountEntity(
    @PrimaryKey val id: String,
    val platformName: String,
    val accountLabel: String,
    val status: String,
    val capabilityTier: String,
    val encryptedTokenBlob: String? = null
)

/**
 * Room table storing user-bookmarked messages (Task 10.2).
 */
@Entity(
    tableName = "saved_messages",
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("messageId"), Index("conversationId")]
)
data class SavedMessageEntity(
    @PrimaryKey val messageId: String,
    val conversationId: String,
    val contactName: String,
    val platformName: String,
    val messageText: String,
    val savedAtMillis: Long,
    val collectionName: String = "General",
    val tagsCsv: String = "",
    val note: String = "",
    val isPinned: Boolean = false
)

/**
 * Room table storing follow-up conversation reminders (Task 10.3).
 */
@Entity(
    tableName = "follow_up_reminders",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class FollowUpReminderEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val contactName: String,
    val note: String,
    val dueAtMillis: Long,
    val isCompleted: Boolean
)
