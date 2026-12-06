package com.omnichat.app

import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.dao.SearchResultFilter
import com.omnichat.app.data.local.dao.filterSearchHits
import com.omnichat.app.data.preferences.AppPreferences
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.notifications.NotificationScheduleEvaluator
import com.omnichat.app.ui.inbox.ConversationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Milestone24FeaturesTest {

    @Test
    fun `quiet hours handles midnight wrap and boundary hours`() {
        assertTrue(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 23, startHour = 23, endHour = 7))
        assertTrue(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 0, startHour = 23, endHour = 7))
        assertTrue(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 6, startHour = 23, endHour = 7))
        assertFalse(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 7, startHour = 23, endHour = 7))
        assertFalse(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 14, startHour = 23, endHour = 7))
        assertFalse(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 22, startHour = 23, endHour = 7))

        assertTrue(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 12, startHour = 10, endHour = 14))
        assertFalse(NotificationScheduleEvaluator.isWithinQuietHours(hour24 = 10, startHour = 10, endHour = 10))
    }

    @Test
    fun `active open chat suppresses both system notification and in-app tone`() {
        val decision = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.PERSONAL,
            customization = LumaCustomization(notifyPersonal = true, inAppNotificationSound = true),
            isChatMuted = false,
            isAppInForeground = true,
            isActiveOpenChat = true,
            containsMention = false,
            currentHour24 = 14
        )
        assertFalse(decision.shouldNotify)
        assertFalse(decision.shouldPlayInAppTone)
        assertEquals("active_chat_open", decision.reason)
    }

    @Test
    fun `group mentions-only mode blocks routine group chatter but permits mentions`() {
        val prefs = LumaCustomization(
            notifyGroups = true,
            notifyMentionsOnlyForGroups = true,
            notifyShowPreview = false
        )
        val routine = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.GROUPS,
            customization = prefs,
            isChatMuted = false,
            isAppInForeground = false,
            isActiveOpenChat = false,
            containsMention = false,
            currentHour24 = 15
        )
        assertFalse(routine.shouldNotify)
        assertEquals("group_mentions_only", routine.reason)

        val mention = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.GROUPS,
            customization = prefs,
            isChatMuted = false,
            isAppInForeground = false,
            isActiveOpenChat = false,
            containsMention = true,
            currentHour24 = 15
        )
        assertTrue(mention.shouldNotify)
        assertTrue(mention.hidePreviewOnLockscreen)
        assertEquals("mention_alert", mention.reason)
    }

    @Test
    fun `quiet hours delivers system notifications silently without in-app chime`() {
        val prefs = LumaCustomization(
            notifyPersonal = true,
            quietHoursEnabled = true,
            quietHoursStartHour = 23,
            quietHoursEndHour = 7
        )
        val nightBg = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.PERSONAL,
            customization = prefs,
            isChatMuted = false,
            isAppInForeground = false,
            isActiveOpenChat = false,
            containsMention = false,
            currentHour24 = 2
        )
        assertTrue(nightBg.shouldNotify)
        assertTrue(nightBg.silent)

        val nightFg = NotificationScheduleEvaluator.evaluateAlert(
            category = ConversationCategory.PERSONAL,
            customization = prefs,
            isChatMuted = false,
            isAppInForeground = true,
            isActiveOpenChat = false,
            containsMention = false,
            currentHour24 = 2
        )
        assertFalse(nightFg.shouldNotify)
        assertFalse(nightFg.shouldPlayInAppTone)
    }

    @Test
    fun `search filter classifies text, media, files, and links accurately`() {
        val sample = listOf(
            MessageSearchHit("1", "tg_1", "Alex", "Telegram", "Meet at noon", "10:00", "INTEGRATION", "NONE"),
            MessageSearchHit("2", "tg_1", "Alex", "Telegram", "", "10:01", "INTEGRATION", "PHOTO"),
            MessageSearchHit("3", "tg_2", "Sam", "Telegram", "notes.pdf", "10:02", "INTEGRATION", "DOCUMENT"),
            MessageSearchHit("4", "tg_3", "Dev", "Telegram", "See https://example.com/docs", "10:03", "INTEGRATION", "NONE")
        )

        assertEquals(4, filterSearchHits(sample, SearchResultFilter.ALL).size)
        assertEquals(listOf("1", "4"), filterSearchHits(sample, SearchResultFilter.TEXT).map { it.messageId })
        assertEquals(listOf("2"), filterSearchHits(sample, SearchResultFilter.MEDIA).map { it.messageId })
        assertEquals(listOf("3"), filterSearchHits(sample, SearchResultFilter.FILES).map { it.messageId })
        assertEquals(listOf("4"), filterSearchHits(sample, SearchResultFilter.LINKS).map { it.messageId })
    }

    @Test
    fun `recent search queries deduplicate case-insensitively and cap size`() {
        var list = emptyList<String>()
        listOf("alpha", "beta", "gamma", "delta", "epsilon", "zeta", "eta", "Beta").forEach { q ->
            list = AppPreferences.mergeRecentSearchQueries(list, q, maxCount = 6)
        }
        assertEquals(6, list.size)
        assertEquals("Beta", list.first())
        assertFalse(list.contains("alpha"))
    }
}
