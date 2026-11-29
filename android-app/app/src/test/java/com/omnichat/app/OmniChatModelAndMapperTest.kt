package com.omnichat.app

import com.omnichat.app.data.local.SampleDatabaseSeed
import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.integration.CapabilityTier
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.buildChatDisplayRows
import com.omnichat.app.ui.chat.formatChatDateSection
import com.omnichat.app.ui.chat.isSameCalendarDay
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Room entity/UI mappers, empty-seed Telegram-first startup,
 * and Telegram TDLib capability metadata.
 */
class OmniChatModelAndMapperTest {

    @Test
    fun conversationAndMessageEntitiesRoundTripPreservingTelegramFields() {
        val original = ConversationItem(
            id = "tg_42",
            contactName = "Aarav Mehta",
            avatarInitials = "AM",
            lastMessage = "Ready",
            timestamp = "10:15",
            sortTimestampMillis = 1764319920000L,
            unreadCount = 3,
            platform = MessagingPlatform.TELEGRAM,
            category = ConversationCategory.PERSONAL,
            isPinned = true,
            origin = DataOriginLabel.INTEGRATION,
            avatarFileId = 77,
            avatarLocalPath = "/data/avatar_77.jpg"
        )
        val entity = original.toEntity(isArchived = true)
        val roundTripped = entity.toUiModel()

        assertEquals(original.id, roundTripped.id)
        assertEquals(original.contactName, roundTripped.contactName)
        assertEquals(MessagingPlatform.TELEGRAM, roundTripped.platform)
        assertEquals(ConversationCategory.PERSONAL, roundTripped.category)
        assertEquals(DataOriginLabel.INTEGRATION, roundTripped.origin)
        assertEquals(77, roundTripped.avatarFileId)
        assertEquals("/data/avatar_77.jpg", roundTripped.avatarLocalPath)
        assertTrue(entity.isArchived)

        val msg = ChatMessage(
            id = "tg_msg_42_100",
            conversationId = "tg_42",
            text = "Hello",
            timestamp = "10:15",
            sortTimestampMillis = 1764319920000L,
            isOutgoing = true,
            origin = DataOriginLabel.INTEGRATION,
            deliveryStatus = MessageDeliveryStatus.READ,
            media = ChatMediaInfo(
                type = MessageMediaType.PHOTO,
                fileId = 88,
                localPath = "/data/full.jpg",
                previewFileId = 87,
                previewLocalPath = "/data/thumb.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 42000L
            ),
            senderName = "Aarav Mehta",
            senderAvatarFileId = 77,
            senderAvatarLocalPath = "/data/avatar_77.jpg"
        )
        val roundTrippedMsg = msg.toEntity().toUiModel()
        assertEquals(MessageDeliveryStatus.READ, roundTrippedMsg.deliveryStatus)
        assertEquals(MessageMediaType.PHOTO, roundTrippedMsg.media?.type)
        assertEquals(88, roundTrippedMsg.media?.fileId)
        assertEquals("/data/thumb.jpg", roundTrippedMsg.media?.previewLocalPath)
        assertEquals(42000L, roundTrippedMsg.media?.sizeBytes)
        assertEquals("Aarav Mehta", roundTrippedMsg.senderName)
        assertEquals(77, roundTrippedMsg.senderAvatarFileId)
        assertEquals("/data/avatar_77.jpg", roundTrippedMsg.senderAvatarLocalPath)
    }

    @Test
    fun databaseSeedContainsNoFakeConversationsAndRegistersTelegramOnly() {
        assertTrue(SampleDatabaseSeed.conversationEntities().isEmpty())
        assertTrue(SampleDatabaseSeed.messageEntities().isEmpty())
        assertTrue(SampleDatabaseSeed.contactEntities().isEmpty())

        val accounts = SampleDatabaseSeed.platformAccountEntities()
        assertEquals(1, accounts.size)
        assertEquals(MessagingPlatform.TELEGRAM.name, accounts.single().platformName)
    }

    @Test
    fun platformCapabilityCatalogMarksTelegramTdLibFullApiWithAttachments() {
        val telegram = PlatformCapabilityCatalog.forPlatform(MessagingPlatform.TELEGRAM)

        assertEquals(CapabilityTier.FULL_API_PLANNED, telegram.tier)
        assertTrue(telegram.supportsDirectApiSync)
        assertTrue(telegram.supportsApiSend)
        assertTrue(telegram.supportsAttachmentsApi)
        assertTrue(telegram.supportsDeliveryStatus)
        assertTrue(telegram.supportsReadReceipts)
    }

    @Test
    fun chatDateSectionAndSameDayFormattingHandlesDayAndYearBoundaries() {
        val jan1Morning = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val jan1Evening = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 21, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dec31PrevYear = Calendar.getInstance().apply {
            set(2025, Calendar.DECEMBER, 31, 22, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val earlierSameYear = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 10, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val jan20SameYear = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 20, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertTrue(isSameCalendarDay(jan1Morning, jan1Evening))
        assertFalse(isSameCalendarDay(jan1Morning, dec31PrevYear))

        assertEquals("Today", formatChatDateSection(jan1Morning, nowMillis = jan1Evening))
        assertEquals("Yesterday", formatChatDateSection(dec31PrevYear, nowMillis = jan1Morning))
        assertEquals("Recent", formatChatDateSection(0L, nowMillis = jan1Morning))
        assertTrue(formatChatDateSection(earlierSameYear, nowMillis = jan20SameYear).contains("Jan"))
        assertTrue(formatChatDateSection(dec31PrevYear, nowMillis = jan20SameYear).contains("2025"))
    }

    @Test
    fun buildChatDisplayRowsPrecomputesGroupingDateHeadersAndGroupAvatarsOnlyOnLastInCluster() {
        val base = 1764319920000L
        val msgs = listOf(
            ChatMessage(
                id = "tg_msg_10_1",
                conversationId = "tg_10",
                text = "First from Aarav",
                timestamp = "10:00",
                sortTimestampMillis = base,
                isOutgoing = false,
                senderName = "Aarav Mehta"
            ),
            ChatMessage(
                id = "tg_msg_10_2",
                conversationId = "tg_10",
                text = "Second from Aarav",
                timestamp = "10:01",
                sortTimestampMillis = base + 60_000L,
                isOutgoing = false,
                senderName = "Aarav Mehta"
            ),
            ChatMessage(
                id = "tg_msg_10_3",
                conversationId = "tg_10",
                text = "Reply from Riya",
                timestamp = "10:02",
                sortTimestampMillis = base + 120_000L,
                isOutgoing = false,
                senderName = "Riya Sharma"
            ),
            ChatMessage(
                id = "local_1",
                conversationId = "tg_10",
                text = "Local draft",
                timestamp = "10:03",
                sortTimestampMillis = base + 130_000L,
                isOutgoing = true
            )
        )

        val rows = buildChatDisplayRows(msgs, isGroupChat = true, nowMillis = base + 180_000L)
        assertEquals(4, rows.size)
        assertFalse(rows[0].isGroupedWithPrev)
        assertTrue(rows[0].isGroupedWithNext)
        assertEquals("", rows[0].senderInitials) // First message in cluster suppresses duplicate avatar
        assertTrue(rows[1].isGroupedWithPrev)
        assertFalse(rows[1].isGroupedWithNext) // Riya interrupts Aarav's cluster
        assertEquals("AM", rows[1].senderInitials)
        assertTrue(rows[2].canReply)
        assertEquals("RS", rows[2].senderInitials)
        assertFalse(rows[3].canReply) // Outgoing local draft cannot be replied via TDLib message ID
        assertEquals("", rows[3].senderInitials)
    }

    @Test
    fun lumaTimeFormatterFollows12HourAnd24HourModes() {
        val prevMode = LumaTimeFormatter.use24HourFormat
        try {
            val afternoon = Calendar.getInstance().apply {
                set(2026, Calendar.NOVEMBER, 29, 15, 45, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            LumaTimeFormatter.use24HourFormat = true
            val formatted24 = LumaTimeFormatter.formatTimestamp(afternoon)
            assertTrue(formatted24.contains("15:45"))

            LumaTimeFormatter.use24HourFormat = false
            val formatted12 = LumaTimeFormatter.formatTimestamp(afternoon)
            assertTrue(formatted12.contains("3:45"))
        } finally {
            LumaTimeFormatter.use24HourFormat = prevMode
        }
    }
}
