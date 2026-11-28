package com.omnichat.app.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.omnichat.app.R

/**
 * Displays a local notification when a user-scheduled follow-up reminder fires.
 */
class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!NotificationAccessHelper.hasPostNotificationsPermission(context)) return

        ReminderScheduler.ensureChannel(context)
        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val contactName = intent.getStringExtra(ReminderScheduler.EXTRA_CONTACT_NAME).orEmpty()
        val note = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE).orEmpty()

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_omnichat_notification)
            .setContentTitle("Follow up: $contactName")
            .setContentText(note.ifBlank { "Scheduled OMNICHAT reminder" })
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(reminderId.hashCode(), notification)
    }
}
