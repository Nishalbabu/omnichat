package com.omnichat.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.omnichat.app.data.local.dao.ContactDao
import com.omnichat.app.data.local.dao.ConversationDao
import com.omnichat.app.data.local.dao.FollowUpReminderDao
import com.omnichat.app.data.local.dao.MessageDao
import com.omnichat.app.data.local.dao.PlatformAccountDao
import com.omnichat.app.data.local.dao.SavedMessageDao
import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.FollowUpReminderEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity

/**
 * Local SQLite database managed by Room for OMNICHAT.
 */
@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ContactEntity::class,
        PlatformAccountEntity::class,
        SavedMessageEntity::class,
        FollowUpReminderEntity::class
    ],
    version = 10,
    exportSchema = true
)
abstract class OmniChatDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun contactDao(): ContactDao
    abstract fun platformAccountDao(): PlatformAccountDao
    abstract fun savedMessageDao(): SavedMessageDao
    abstract fun followUpReminderDao(): FollowUpReminderDao

    companion object {
        /**
         * Preserves existing Milestone 05-07 local conversations and captured notifications
         * when upgrading to Milestone 08 delivery status tracking (Tasks 8.2 & 8.4).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN deliveryStatusName TEXT NOT NULL DEFAULT 'NONE'"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN errorReason TEXT"
                )
            }
        }

        /**
         * Adds Telegram media attachment metadata and avatar local file cache columns
         * while preserving all synced chats, messages, saved bookmarks, and reminders.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE conversations ADD COLUMN avatarFileId INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE conversations ADD COLUMN avatarLocalPath TEXT"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaTypeName TEXT NOT NULL DEFAULT 'NONE'"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaFileId INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaLocalPath TEXT"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaPreviewFileId INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaPreviewLocalPath TEXT"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaFileName TEXT"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaMimeType TEXT"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaSizeBytes INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN mediaDurationSecs INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * Adds sender name and profile avatar metadata for group chat message rendering.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN senderName TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN senderAvatarFileId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN senderAvatarLocalPath TEXT")
            }
        }

        /**
         * Adds query & file-lookup indexes for instant chat opens and batched avatar/media updates.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_conversations_isArchived_isPinned_sortTimestampMillis` ON `conversations` (`isArchived`, `isPinned`, `sortTimestampMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_conversations_avatarFileId` ON `conversations` (`avatarFileId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_messages_conversationId_sortTimestampMillis` ON `messages` (`conversationId`, `sortTimestampMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_messages_mediaFileId` ON `messages` (`mediaFileId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_messages_mediaPreviewFileId` ON `messages` (`mediaPreviewFileId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_messages_senderAvatarFileId` ON `messages` (`senderAvatarFileId`)"
                )
            }
        }

        /**
         * Adds persisted message reaction metadata for Telegram emoji reactions.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN reactionsJson TEXT")
            }
        }

        /**
         * Adds edited/pinned status, quoted reply previews, and forwarded source attribution.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN isEdited INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN replyToMessageId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN replyPreviewText TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN forwardFromName TEXT")
            }
        }

        /**
         * Adds synced Telegram drafts, folder memberships, unread mentions, inbox read cursor,
         * auto-delete timer, grouped media album IDs, rich text entities, polls, and comment counts.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN draftText TEXT")
                db.execSQL("ALTER TABLE conversations ADD COLUMN folderIdsCsv TEXT")
                db.execSQL("ALTER TABLE conversations ADD COLUMN unreadMentionCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE conversations ADD COLUMN lastReadInboxMessageId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE conversations ADD COLUMN messageAutoDeleteTime INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN mediaAlbumId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN textEntitiesJson TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN pollJson TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN replyThreadCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Adds local Stealth Vault flag so hidden/locked chats never appear in inbox, search, or alerts.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN isHiddenVault INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Upgrades SavedMessageEntity into Message Memory 2.0 with collections, tags, notes, and pinning.
         */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_messages ADD COLUMN collectionName TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE saved_messages ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_messages ADD COLUMN note TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_messages ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN botButtonsJson TEXT")
            }
        }

        @Volatile
        private var instance: OmniChatDatabase? = null

        fun getInstance(context: Context): OmniChatDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OmniChatDatabase::class.java,
                    "omnichat.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
