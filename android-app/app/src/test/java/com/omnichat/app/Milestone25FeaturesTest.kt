package com.omnichat.app

import com.omnichat.app.data.preferences.AppPreferences
import com.omnichat.app.data.preferences.ChatMacro
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.notifications.NotificationScheduleEvaluator
import com.omnichat.app.ui.chat.ChatExportHelper
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.inbox.CatchUpEngine
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Milestone25FeaturesTest {

    @Test
    fun `vip conversation bypasses quiet hours and chat mute`() {
        val prefs = LumaCustomization(
            notifyGroups = false,
            quietHoursEnabled = true,
            quietHoursStartHour = 23,
            quietHoursEndHour = 7
        )
        val decision = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.GROUPS,
            customization = prefs,
            isChatMuted = true,
            isAppInForeground = false,
            isActiveOpenChat = false,
            containsMention = false,
            currentHour24 = 1,
            isVipConversation = true
        )
        assertTrue(decision.shouldNotify)
        assertFalse(decision.silent)
        assertEquals("vip_priority", decision.reason)
    }

    @Test
    fun `task extractor detects deadlines and computes suggested delay`() {
        val msgs = listOf(
            ChatMessage("1", "tg_1", "Hey how are you?", "10:00", 1000L, false),
            ChatMessage("2", "tg_1", "Please submit the report in 2 hours", "10:01", 2000L, false),
            ChatMessage("3", "tg_1", "Meeting tomorrow at 9am", "10:02", 3000L, false)
        )
        val tasks = CatchUpEngine.extractTasks(msgs)
        assertEquals(2, tasks.size)
        assertEquals(120, tasks[0].suggestedDelayMinutes)
        assertEquals(24 * 60, tasks[1].suggestedDelayMinutes)
    }

    @Test
    fun `macro matching filters slash triggers accurately`() {
        val macros = listOf(
            ChatMacro("/omw", "On my way!"),
            ChatMacro("/office", "At office"),
            ChatMacro("/thanks", "Thank you!")
        )
        assertEquals(2, AppPreferences.matchingMacros("/o", macros).size)
        assertEquals("/office", AppPreferences.matchingMacros("/off", macros).first().trigger)
        assertEquals(0, AppPreferences.matchingMacros("hello", macros).size)
    }

    @Test
    fun `markdown transcript exporter preserves sender and timestamps`() {
        val conv = ConversationItem(
            id = "tg_1",
            contactName = "Sarah",
            avatarInitials = "SA",
            lastMessage = "Done",
            timestamp = "12:00",
            sortTimestampMillis = 1000L,
            unreadCount = 0,
            category = ConversationCategory.PERSONAL
        )
        val msgs = listOf(
            ChatMessage("1", "tg_1", "Shipped!", "11:59", 900L, true),
            ChatMessage("2", "tg_1", "Done", "12:00", 1000L, false)
        )
        val md = ChatExportHelper.buildMarkdownTranscript(conv, msgs)
        assertTrue(md.contains("# Sarah"))
        assertTrue(md.contains("**You** (`11:59`): Shipped!"))
        assertTrue(md.contains("**Sarah** (`12:00`): Done"))
    }
}
