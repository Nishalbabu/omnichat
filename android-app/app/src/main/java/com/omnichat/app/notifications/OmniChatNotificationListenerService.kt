package com.omnichat.app.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.omnichat.app.data.repository.OmniChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android [NotificationListenerService] that captures permitted messaging
 * notifications after explicit user consent in system settings (Tasks 6.3–6.8).
 *
 * Limitations:
 * - Only sees live posted notifications (never historical chat databases).
 * - Processes only packages listed in [SupportedMessagingApps].
 * - Stores RemoteInput quick-reply handles strictly in memory while active.
 */
class OmniChatNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0

        val replyAction = extractReplyAction(notification)

        val rawInput = RawNotificationInput(
            packageName = sbn.packageName.orEmpty(),
            selfPackageName = packageName,
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            postTimeMillis = sbn.postTime,
            isOngoing = isOngoing,
            isGroupSummary = isGroupSummary,
            hasRemoteInputReply = replyAction != null
        )

        val payload = NotificationParser.parse(rawInput) ?: return
        NotificationReplyRegistry.register(payload.groupingKey, replyAction)

        val repository = OmniChatRepository.getInstance(applicationContext)
        serviceScope.launch {
            repository.ingestNotification(payload)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        if (title.isEmpty()) return

        val normalizedSender = title.lowercase().replace(Regex("\\s+"), " ")
        val groupingKey = "${sbn.packageName}::$normalizedSender"
        NotificationReplyRegistry.unregister(groupingKey)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        NotificationReplyRegistry.clearAll()
        super.onDestroy()
    }

    private fun extractReplyAction(notification: Notification): ActiveReplyAction? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            val primaryInput = remoteInputs.firstOrNull() ?: continue
            val pendingIntent = action.actionIntent ?: continue
            return ActiveReplyAction(
                pendingIntent = pendingIntent,
                remoteInput = primaryInput,
                allRemoteInputs = remoteInputs
            )
        }
        return null
    }
}
