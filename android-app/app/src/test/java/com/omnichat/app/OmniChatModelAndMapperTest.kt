package com.omnichat.app

import com.omnichat.app.data.local.SampleDatabaseSeed
import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.integration.CapabilityTier
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import org.junit.Assert.assertEquals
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
            origin = DataOriginLabel.INTEGRATION
        )
        val entity = original.toEntity(isArchived = true)
        val roundTripped = entity.toUiModel()

        assertEquals(original.id, roundTripped.id)
        assertEquals(original.contactName, roundTripped.contactName)
        assertEquals(MessagingPlatform.TELEGRAM, roundTripped.platform)
        assertEquals(ConversationCategory.PERSONAL, roundTripped.category)
        assertEquals(DataOriginLabel.INTEGRATION, roundTripped.origin)
        assertTrue(entity.isArchived)

        val msg = ChatMessage(
            id = "tg_msg_42_100",
            conversationId = "tg_42",
            text = "Hello",
            timestamp = "10:15",
            sortTimestampMillis = 1764319920000L,
            isOutgoing = true,
            origin = DataOriginLabel.INTEGRATION,
            deliveryStatus = MessageDeliveryStatus.READ
        )
        val roundTrippedMsg = msg.toEntity().toUiModel()
        assertEquals(MessageDeliveryStatus.READ, roundTrippedMsg.deliveryStatus)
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
}
