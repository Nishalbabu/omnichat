package com.omnichat.app.notifications

import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.ui.inbox.ConversationCategory

data class NotificationAlertDecision(
    val shouldNotify: Boolean,
    val shouldPlayInAppTone: Boolean,
    val silent: Boolean,
    val hidePreviewOnLockscreen: Boolean,
    val reason: String
)

/**
 * Pure notification policy evaluator handling quiet hours, group @mention-only filtering,
 * active-open-chat suppression, mute bypass for @mentions, and lockscreen redaction.
 */
object NotificationScheduleEvaluator {

    fun isWithinQuietHours(
        hour24: Int,
        startHour: Int = 23,
        endHour: Int = 7
    ): Boolean {
        val h = hour24.coerceIn(0, 23)
        val s = startHour.coerceIn(0, 23)
        val e = endHour.coerceIn(0, 23)
        if (s == e) return false
        return if (s < e) {
            h in s until e
        } else {
            h >= s || h < e
        }
    }

    fun evaluateAlert(
        category: ConversationCategory,
        customization: LumaCustomization,
        isChatMuted: Boolean,
        isAppInForeground: Boolean,
        isActiveOpenChat: Boolean,
        containsMention: Boolean,
        currentHour24: Int,
        isVipConversation: Boolean = false
    ): NotificationAlertDecision {
        val inQuietHours = !isVipConversation &&
            customization.quietHoursEnabled &&
            isWithinQuietHours(currentHour24, customization.quietHoursStartHour, customization.quietHoursEndHour)
        val hidePreview = !customization.notifyShowPreview

        if (!isVipConversation && !isCategoryEnabled(category, customization)) {
            return NotificationAlertDecision(
                shouldNotify = false,
                shouldPlayInAppTone = false,
                silent = true,
                hidePreviewOnLockscreen = hidePreview,
                reason = "category_disabled"
            )
        }

        if (isAppInForeground) {
            val playTone = !isActiveOpenChat &&
                customization.inAppNotificationSound &&
                !inQuietHours &&
                (isVipConversation || !isChatMuted || containsMention) &&
                (isVipConversation || category != ConversationCategory.GROUPS || !customization.notifyMentionsOnlyForGroups || containsMention)
            return NotificationAlertDecision(
                shouldNotify = false,
                shouldPlayInAppTone = playTone,
                silent = inQuietHours,
                hidePreviewOnLockscreen = hidePreview,
                reason = if (isActiveOpenChat) "active_chat_open" else "foreground_in_app"
            )
        }

        if (!isVipConversation && isChatMuted && !containsMention) {
            return NotificationAlertDecision(
                shouldNotify = false,
                shouldPlayInAppTone = false,
                silent = true,
                hidePreviewOnLockscreen = hidePreview,
                reason = "chat_muted"
            )
        }

        if (!isVipConversation &&
            category == ConversationCategory.GROUPS &&
            customization.notifyMentionsOnlyForGroups &&
            !containsMention
        ) {
            return NotificationAlertDecision(
                shouldNotify = false,
                shouldPlayInAppTone = false,
                silent = true,
                hidePreviewOnLockscreen = hidePreview,
                reason = "group_mentions_only"
            )
        }

        return NotificationAlertDecision(
            shouldNotify = true,
            shouldPlayInAppTone = false,
            silent = inQuietHours,
            hidePreviewOnLockscreen = hidePreview,
            reason = when {
                isVipConversation -> "vip_priority"
                containsMention -> "mention_alert"
                else -> "standard_alert"
            }
        )
    }

    private fun isCategoryEnabled(
        category: ConversationCategory,
        customization: LumaCustomization
    ): Boolean = when (category) {
        ConversationCategory.PERSONAL -> customization.notifyPersonal
        ConversationCategory.GROUPS -> customization.notifyGroups
        ConversationCategory.WORK -> customization.notifyChannels
    }
}
