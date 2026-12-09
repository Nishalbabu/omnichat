package com.omnichat.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.omnichat.app.data.local.OmniChatDatabase
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.entity.SavedMessageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomMigrationInstrumentedTest {

    private val testDbName = "omnichat-migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        OmniChatDatabase::class.java
    )

    @After
    fun tearDown() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(testDbName)
    }

    @Test
    fun migrate9To10_preservesSavedMessagesAndAddsMemory2AndBotButtons() {
        helper.createDatabase(testDbName, 9).use { db9 ->
            db9.insert(
                "conversations",
                SQLiteDatabase.CONFLICT_REPLACE,
                ContentValues().apply {
                    put("id", "tg_901")
                    put("contactName", "Jordan")
                    put("avatarInitials", "JO")
                    put("lastMessage", "Contract draft attached")
                    put("timestampLabel", "10:12")
                    put("sortTimestampMillis", 1_700_000_000_000L)
                    put("unreadCount", 1)
                    put("platformName", "TELEGRAM")
                    put("categoryName", "PERSONAL")
                    put("isPinned", 0)
                    put("isArchived", 0)
                    put("originName", "INTEGRATION")
                    put("avatarFileId", 0)
                    put("unreadMentionCount", 0)
                    put("lastReadInboxMessageId", 0L)
                    put("messageAutoDeleteTime", 0)
                    put("isHiddenVault", 0)
                }
            )
            db9.insert(
                "messages",
                SQLiteDatabase.CONFLICT_REPLACE,
                ContentValues().apply {
                    put("id", "m_901")
                    put("conversationId", "tg_901")
                    put("text", "Remember to review Q4 budget before Friday")
                    put("timestampLabel", "10:12")
                    put("sortTimestampMillis", 1_700_000_000_000L)
                    put("isOutgoing", 0)
                    put("originName", "INTEGRATION")
                    put("deliveryStatusName", "SENT")
                    put("mediaTypeName", "NONE")
                    put("mediaFileId", 0)
                    put("mediaPreviewFileId", 0)
                    put("mediaSizeBytes", 0L)
                    put("mediaDurationSecs", 0)
                    put("senderAvatarFileId", 0)
                    put("isEdited", 0)
                    put("isPinned", 0)
                    put("replyToMessageId", 0L)
                    put("mediaAlbumId", 0L)
                    put("replyThreadCount", 0)
                }
            )
            db9.insert(
                "saved_messages",
                SQLiteDatabase.CONFLICT_REPLACE,
                ContentValues().apply {
                    put("messageId", "m_901")
                    put("conversationId", "tg_901")
                    put("contactName", "Jordan")
                    put("platformName", "TELEGRAM")
                    put("messageText", "Remember to review Q4 budget before Friday")
                    put("savedAtMillis", 1_700_000_005_000L)
                }
            )
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            10,
            true,
            OmniChatDatabase.MIGRATION_9_10
        )

        migrated.query(
            "SELECT messageText, collectionName, tagsCsv, note, isPinned FROM saved_messages WHERE messageId = 'm_901'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Remember to review Q4 budget before Friday", cursor.getString(0))
            assertEquals("General", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
            assertEquals(0, cursor.getInt(4))
        }

        migrated.query(
            "SELECT botButtonsJson FROM messages WHERE id = 'm_901'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertNull(cursor.getString(0))
        }
        migrated.close()

        val roomDb = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            OmniChatDatabase::class.java,
            testDbName
        )
            .addMigrations(OmniChatDatabase.MIGRATION_9_10)
            .allowMainThreadQueries()
            .build()

        try {
            runBlocking {
                val buttonsJson = """[[{"text":"Approve","callbackData":"ok"}]]"""
                roomDb.messageDao().insert(
                    MessageEntity(
                        id = "m_902",
                        conversationId = "tg_901",
                        text = "Deployment approval request",
                        timestampLabel = "10:15",
                        sortTimestampMillis = 1_700_000_010_000L,
                        isOutgoing = false,
                        originName = "INTEGRATION",
                        botButtonsJson = buttonsJson
                    )
                )
                assertEquals(buttonsJson, roomDb.messageDao().getById("m_902")?.botButtonsJson)

                roomDb.savedMessageDao().updateMemoryMetadata(
                    messageId = "m_901",
                    collectionName = "Finance",
                    tagsCsv = "budget,q4",
                    note = "Sign off on slide 4"
                )
                roomDb.savedMessageDao().save(
                    SavedMessageEntity(
                        messageId = "m_902",
                        conversationId = "tg_901",
                        contactName = "Jordan",
                        platformName = "TELEGRAM",
                        messageText = "Deployment approval request",
                        savedAtMillis = 1_700_000_001_000L,
                        collectionName = "Ops",
                        tagsCsv = "deploy",
                        note = "Production",
                        isPinned = true
                    )
                )

                val allSaved = roomDb.savedMessageDao().observeAll().first()
                assertEquals(2, allSaved.size)
                assertEquals("m_902", allSaved[0].messageId)
                assertTrue(allSaved[0].isPinned)
                assertEquals("m_901", allSaved[1].messageId)
                assertEquals("Finance", allSaved[1].collectionName)
                assertEquals("budget,q4", allSaved[1].tagsCsv)
                assertEquals("Sign off on slide 4", allSaved[1].note)
            }
        } finally {
            roomDb.close()
        }
    }
}
