package com.omnichat.app

import com.omnichat.app.data.local.SampleDatabaseSeed
import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.integration.CapabilityTier
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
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
}
