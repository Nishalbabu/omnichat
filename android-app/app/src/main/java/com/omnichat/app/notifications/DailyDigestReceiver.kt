package com.omnichat.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.omnichat.app.MainActivity
import com.omnichat.app.R
import com.omnichat.app.data.repository.OmniChatRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fires once per day (when enabled by the user) summarizing unread non-vault conversations
 * privately on-device without waking cloud servers.
 */
class DailyDigestReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!ReminderScheduler.hasPostNotificationsPermission(context)) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        val handler = CoroutineExceptionHandler { _, err ->
            Log.w("DailyDigestReceiver", "Daily digest failed", err)
        }
        CoroutineScope(Dispatchers.IO + handler).launch {
            try {
                val repo = OmniChatRepository.getInstance(appContext)
                if (!repo.customization.value.dailyDigestEnabled) return@launch
                val active = repo.observeActiveConversations().first()
                val unreadChats = active.filter { !it.isHiddenVault && it.unreadCount > 0 }
                val unreadTotal = unreadChats.sumOf { it.unreadCount }
                if (unreadTotal <= 0) return@launch

                ReminderScheduler.ensureChannel(appContext)
                val openIntent = PendingIntent.getActivity(
                    appContext,
                    94099,
                    Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val topContacts = unreadChats.sortedByDescending { it.unreadCount }
                    .take(3)
                    .joinToString(", ") { it.contactName }
                val notification = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_omnichat_notification)
                    .setContentTitle("Luma Digest · $unreadTotal unread")
                    .setContentText("Across ${unreadChats.size} chats: $topContacts")
                    .setAutoCancel(true)
                    .setContentIntent(openIntent)
                    .build()

                val manager = appContext.getSystemService(NotificationManager::class.java) ?: return@launch
                manager.notify(94098, notification)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
