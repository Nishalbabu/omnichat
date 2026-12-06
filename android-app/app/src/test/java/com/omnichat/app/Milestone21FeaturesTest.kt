package com.omnichat.app

import com.omnichat.app.data.local.toEntity
import com.omnichat.app.data.local.toUiModel
import com.omnichat.app.data.preferences.PasscodeVerifyOutcome
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.inbox.CatchUpEngine
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Milestone 21 features:
 * On-device CatchUpEngine briefing (OTPs, mentions, clean deal links, channel digest),
 * Stealth Vault exclusion from briefings & Room mapper preservation, and Dual-PIN outcomes.
 */
class Milestone21FeaturesTest {

    @Test
    fun catchUpEngineExtractsOtpsCleanDealsPriorityAndExcludesVaultChats() {
        val visiblePersonal = ConversationItem(
            id = "tg_1",
            contactName = "Telegram",
            avatarInitials = "TG",
            lastMessage = "Login code",
            timestamp = "10:00",
            sortTimestampMillis = 3000L,
            unreadCount = 1,
            category = ConversationCategory.PERSONAL
        )
        val dealChannel = ConversationItem(
            id = "tg_2",
            contactName = "Deals Channel",
            avatarInitials = "DC",
            lastMessage = "Offer",
            timestamp = "09:55",
            sortTimestampMillis = 2000L,
            unreadCount = 12,
            category = ConversationCategory.WORK
        )
        val hiddenVaultChat = ConversationItem(
            id = "tg_3",
            contactName = "Secret Vault Contact",
            avatarInitials = "SV",
            lastMessage = "OTP 999999",
            timestamp = "10:05",
            sortTimestampMillis = 5000L,
            unreadCount = 4,
            category = ConversationCategory.PERSONAL,
            isHiddenVault = true
        )

        val messages = listOf(
            ChatMessage("m1", "tg_1", "Your verification code is 482910. Do not share.", "10:00", 3000L, false),
            ChatMessage("m2", "tg_2", "Headphones ₹999 https://amzn.to/deal1?utm_source=tg&tag=ref", "09:55", 2000L, false),
            ChatMessage("m3", "tg_3", "Login code 999999 https://secret.example.com?fbclid=1", "10:05", 5000L, false)
        )

        val briefing = CatchUpEngine.buildBriefing(
            conversations = listOf(visiblePersonal, dealChannel, hiddenVaultChat),
            recentMessages = messages
        )

        assertEquals(2, briefing.totalUnreadChats)
        assertEquals(13, briefing.totalUnreadMessages)
        assertEquals(listOf("482910"), briefing.otpHits.map { it.code })
        assertEquals(listOf("tg_1"), briefing.priorityChats.map { it.conversation.id })
        assertEquals(1, briefing.linkOrDealHits.size)
        assertEquals("https://amzn.to/deal1?tag=ref", briefing.linkOrDealHits[0].cleanUrl)
        assertEquals("₹999", briefing.linkOrDealHits[0].highlightTag)
        assertEquals(1, briefing.channelDigestCount)
        assertEquals(12, briefing.channelDigestUnread)
        assertTrue(briefing.otpHits.none { it.conversationId == "tg_3" })
    }

    @Test
    fun hiddenVaultFlagRoundTripsThroughConversationMappers() {
        val hidden = ConversationItem(
            id = "tg_99",
            contactName = "Vault Friend",
            avatarInitials = "VF",
            lastMessage = "Private",
            timestamp = "11:00",
            sortTimestampMillis = 4000L,
            unreadCount = 2,
            category = ConversationCategory.PERSONAL,
            isHiddenVault = true
        )
        val entity = hidden.toEntity()
        assertTrue(entity.isHiddenVault)
        val back = entity.toUiModel()
        assertTrue(back.isHiddenVault)

        val normal = hidden.copy(isHiddenVault = false).toEntity().toUiModel()
        assertFalse(normal.isHiddenVault)
    }

    @Test
    fun passcodeVerifyOutcomeCoversAllDualPinStates() {
        val values = PasscodeVerifyOutcome.entries.toSet()
        assertTrue(values.contains(PasscodeVerifyOutcome.NONE_REQUIRED))
        assertTrue(values.contains(PasscodeVerifyOutcome.REAL_UNLOCK))
        assertTrue(values.contains(PasscodeVerifyOutcome.DECOY_UNLOCK))
        assertTrue(values.contains(PasscodeVerifyOutcome.INVALID))
    }
}
