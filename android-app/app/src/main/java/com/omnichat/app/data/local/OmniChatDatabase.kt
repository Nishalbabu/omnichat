package com.omnichat.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 1,
    exportSchema = false
)
abstract class OmniChatDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun contactDao(): ContactDao
    abstract fun platformAccountDao(): PlatformAccountDao
    abstract fun savedMessageDao(): SavedMessageDao
    abstract fun followUpReminderDao(): FollowUpReminderDao

    companion object {
        @Volatile
        private var instance: OmniChatDatabase? = null

        fun getInstance(context: Context): OmniChatDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OmniChatDatabase::class.java,
                    "omnichat.db"
                ).build().also { instance = it }
            }
        }
    }
}
