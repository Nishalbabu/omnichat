package com.omnichat.app

import com.omnichat.app.data.local.SampleDatabaseSeed
import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.integration.CapabilityTier
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.SampleInboxData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Room entity/UI mappers, seed integrity,
 * and honest platform capability metadata.
 */
class OmniChatModelAndMapperTest {

    @Test
    fun conversationEntityAndUiModelRoundTripPreservesFields() {
        val original = SampleInboxData.conversations.first()
        val entity = original.toEntity(isArchived = true, notificationKey = "org.telegram.messenger::aarav")
        val roundTripped = entity.toUiModel()

        assertEquals(original.id, roundTripped.id)
        assertEquals(original.contactName, roundTripped.contactName)
        assertEquals(original.platform, roundTripped.platform)
        assertEquals(original.category, roundTripped.category)
        assertEquals(original.isPinned, roundTripped.isPinned)
        assertEquals(original.origin, roundTripped.origin)
        assertTrue(entity.isArchived)
    }

    @Test
    fun seedContainsMatchingConversationsContactsMessagesAndAccounts() {
        val convs = SampleDatabaseSeed.conversationEntities()
        val msgs = SampleDatabaseSeed.messageEntities()
        val contacts = SampleDatabaseSeed.contactEntities()
        val accounts = SampleDatabaseSeed.platformAccountEntities()

        assertEquals(SampleInboxData.conversations.size, convs.size)
        assertEquals(SampleInboxData.conversations.size, contacts.size)
        assertEquals(MessagingPlatform.entries.size, accounts.size)
        val convIds = convs.map { it.id }.toSet()
        assertTrue(msgs.all { it.conversationId in convIds })
    }

    @Test
    fun platformCapabilityCatalogMarksPersonalMetaAndDiscordAsNotificationOnly() {
        val telegram = PlatformCapabilityCatalog.forPlatform(MessagingPlatform.TELEGRAM)
        val whatsapp = PlatformCapabilityCatalog.forPlatform(MessagingPlatform.WHATSAPP)
        val discord = PlatformCapabilityCatalog.forPlatform(MessagingPlatform.DISCORD)

        assertEquals(CapabilityTier.FULL_API_PLANNED, telegram.tier)
        assertEquals(CapabilityTier.NOTIFICATION_AND_REMOTE_REPLY, whatsapp.tier)
        assertEquals(CapabilityTier.NOTIFICATION_AND_REMOTE_REPLY, discord.tier)
        assertFalse(whatsapp.supportsDirectApiSync)
        assertFalse(discord.supportsApiSend)
    }
}
