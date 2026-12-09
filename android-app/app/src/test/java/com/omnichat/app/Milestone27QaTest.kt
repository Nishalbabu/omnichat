package com.omnichat.app

import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.dao.SearchResultFilter
import com.omnichat.app.data.local.dao.filterSearchHits
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.preferences.AppPreferences
import com.omnichat.app.data.preferences.ChatMacro
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaFocusSpace
import com.omnichat.app.notifications.NotificationScheduleEvaluator
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.inbox.CatchUpEngine
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.filterConversationsBySpace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Milestone27QaTest {

    private fun sampleSpacesConversations(): List<ConversationItem> = listOf(
        ConversationItem(
            id = "dm_1",
            contactName = "Nina",
            avatarInitials = "NI",
            lastMessage = "Lunch?",
            timestamp = "11:00",
            sortTimestampMillis = 4_000L,
            unreadCount = 0,
            category = ConversationCategory.PERSONAL
        ),
        ConversationItem(
            id = "grp_1",
            contactName = "Release Squad",
            avatarInitials = "RS",
            lastMessage = "PR merged",
            timestamp = "10:50",
            sortTimestampMillis = 3_000L,
            unreadCount = 1,
            category = ConversationCategory.GROUPS
        ),
        ConversationItem(
            id = "ch_mention",
            contactName = "Announcements",
            avatarInitials = "AN",
            lastMessage = "@you check release notes",
            timestamp = "10:40",
            sortTimestampMillis = 2_000L,
            unreadCount = 1,
            category = ConversationCategory.WORK,
            unreadMentionCount = 1
        ),
        ConversationItem(
            id = "ch_quiet",
            contactName = "Tech Digest",
            avatarInitials = "TD",
            lastMessage = "Weekly post",
            timestamp = "10:30",
            sortTimestampMillis = 1_000L,
            unreadCount = 0,
            category = ConversationCategory.WORK
        )
    )

    @Test
    fun `focus spaces filter categories while retaining mentions and VIPs`() {
        val convs = sampleSpacesConversations()
        val vips = setOf("ch_quiet")

        assertEquals(4, filterConversationsBySpace(convs, LumaFocusSpace.ALL, vips).size)
        assertEquals(
            listOf("dm_1", "grp_1", "ch_mention", "ch_quiet"),
            filterConversationsBySpace(convs, LumaFocusSpace.WORK, vips).map { it.id }
        )
        assertEquals(
            listOf("dm_1", "grp_1", "ch_mention"),
            filterConversationsBySpace(convs, LumaFocusSpace.WORK, emptySet()).map { it.id }
        )
        assertEquals(
            listOf("grp_1", "ch_mention", "ch_quiet"),
            filterConversationsBySpace(convs, LumaFocusSpace.STUDY, emptySet()).map { it.id }
        )
        assertEquals(
            listOf("dm_1", "ch_quiet"),
            filterConversationsBySpace(convs, LumaFocusSpace.PERSONAL, vips).map { it.id }
        )
        assertEquals(
            listOf("grp_1", "ch_mention", "ch_quiet"),
            filterConversationsBySpace(convs, LumaFocusSpace.GAMING, emptySet()).map { it.id }
        )
    }

    @Test
    fun `search filter handles extended media types blank text and telegram links`() {
        val hits = listOf(
            MessageSearchHit("1", "c1", "A", "TELEGRAM", "   ", "10:00", "INTEGRATION", "NONE"),
            MessageSearchHit("2", "c1", "A", "TELEGRAM", "", "10:01", "INTEGRATION", "STICKER"),
            MessageSearchHit("3", "c1", "A", "TELEGRAM", "", "10:02", "INTEGRATION", "ANIMATION"),
            MessageSearchHit("4", "c1", "A", "TELEGRAM", "", "10:03", "INTEGRATION", "VIDEO_NOTE"),
            MessageSearchHit("5", "c1", "A", "TELEGRAM", "clip.mp3", "10:04", "INTEGRATION", "AUDIO"),
            MessageSearchHit("6", "c1", "A", "TELEGRAM", "memo.ogg", "10:05", "INTEGRATION", "VOICE_NOTE"),
            MessageSearchHit("7", "c1", "A", "TELEGRAM", "Join t.me/luma_updates or www.example.org", "10:06", "INTEGRATION", "NONE")
        )

        assertEquals(listOf("7"), filterSearchHits(hits, SearchResultFilter.TEXT).map { it.messageId })
        assertEquals(listOf("2", "3", "4"), filterSearchHits(hits, SearchResultFilter.MEDIA).map { it.messageId })
        assertEquals(listOf("5", "6"), filterSearchHits(hits, SearchResultFilter.FILES).map { it.messageId })
        assertEquals(listOf("7"), filterSearchHits(hits, SearchResultFilter.LINKS).map { it.messageId })
    }

    @Test
    fun `saved message entity exposes Message Memory 2 defaults`() {
        val memory = SavedMessageEntity(
            messageId = "m_default",
            conversationId = "tg_1",
            contactName = "Chris",
            platformName = "TELEGRAM",
            messageText = "Bookmark text",
            savedAtMillis = 1234L
        )
        assertEquals("General", memory.collectionName)
        assertEquals("", memory.tagsCsv)
        assertEquals("", memory.note)
        assertFalse(memory.isPinned)
    }

    @Test
    fun `catch up summarizeThread handles empty taskless and action-heavy threads`() {
        assertEquals(
            "No messages synced yet in Design Room.",
            CatchUpEngine.summarizeThread("Design Room", emptyList())
        )

        val casual = listOf(
            ChatMessage("1", "tg_1", "Looks super clean overall and spacing matches!", "10:00", 1_000L, false, senderName = "Maya"),
            ChatMessage("2", "tg_1", "Thanks appreciate the quick check on dark theme", "10:02", 2_000L, true)
        )
        val casualSummary = CatchUpEngine.summarizeThread("Design Room", casual)
        assertTrue(casualSummary.contains("Last 2 messages (1 received, 1 sent)"))
        assertTrue(casualSummary.contains("Key highlights:"))
        assertFalse(casualSummary.contains("Detected action items:"))

        val actionable = listOf(
            ChatMessage("3", "tg_1", "Please deploy hotfix in 15 min after https://ci.example.org/run/9 passes", "11:00", 3_000L, false, senderName = "OnCall")
        )
        val actionSummary = CatchUpEngine.summarizeThread("Ops", actionable)
        assertTrue(actionSummary.contains("1 links"))
        assertTrue(actionSummary.contains("Detected action items:"))
    }

    @Test
    fun `catch up extractTasks clamps durations and caps list length`() {
        val msgs = (1..12).map { i ->
            ChatMessage("m$i", "tg_1", "Ok", "10:0$i", i * 1000L, false)
        } + listOf(
            ChatMessage("fast", "tg_1", "ping me in 1 min", "11:00", 20_000L, false),
            ChatMessage("huge", "tg_1", "follow up in 9999 hours", "11:01", 21_000L, false)
        ) + (1..8).map { i ->
            ChatMessage("t$i", "tg_1", "Submit quarterly packet #$i deadline", "12:0$i", (30 + i) * 1000L, false)
        }

        val tasks = CatchUpEngine.extractTasks(msgs)
        assertEquals(8, tasks.size)
        assertEquals(5, tasks[0].suggestedDelayMinutes)
        assertEquals(10080, tasks[1].suggestedDelayMinutes)
    }

    @Test
    fun `macro trigger normalization and prefix lookup handle edge whitespace and case`() {
        assertNull(AppPreferences.normalizeMacroTrigger(" / "))
        assertNull(AppPreferences.normalizeMacroTrigger("a"))
        assertEquals("/brb", AppPreferences.normalizeMacroTrigger(" BR B "))
        assertEquals("/standup", AppPreferences.normalizeMacroTrigger("/StandUp"))

        val macros = listOf(
            ChatMacro("/omw", "On my way"),
            ChatMacro("/office", "At the desk")
        )
        assertEquals(listOf("/omw"), AppPreferences.matchingMacros("/OMW soon", macros).map { it.trigger })
        assertEquals(0, AppPreferences.matchingMacros(" /unknown", macros).size)
    }

    @Test
    fun `muted chat still delivers background mention alerts`() {
        val decision = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.GROUPS,
            customization = LumaCustomization(notifyGroups = true),
            isChatMuted = true,
            isAppInForeground = false,
            isActiveOpenChat = false,
            containsMention = true,
            currentHour24 = 12,
            isVipConversation = false
        )
        assertTrue(decision.shouldNotify)
        assertEquals("mention_alert", decision.reason)
    }
}
