package com.omnichat.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.omnichat.app.data.local.entity.FollowUpReminderEntity

/**
 * Schedules local follow-up reminder alarms without requiring exact-alarm special access.
 */
object ReminderScheduler {
    fun hasPostNotificationsPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }
    const val CHANNEL_ID = "omnichat_followup_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_CONTACT_NAME = "extra_contact_name"
    const val EXTRA_NOTE = "extra_note"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Follow-up Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Local reminders scheduled by you for Luma conversations."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(context: Context, reminder: FollowUpReminderEntity) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context, reminder.id, reminder.contactName, reminder.note)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.dueAtMillis,
            pendingIntent
        )
    }

    fun cancelReminder(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context, reminderId, "", "")
        alarmManager.cancel(pendingIntent)
    }

    fun syncDailyDigestAlarm(context: Context, enabled: Boolean, hour24: Int = 20) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            appCtx,
            94097,
            Intent(appCtx, DailyDigestReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
        if (!enabled) return

        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    private fun buildPendingIntent(
        context: Context,
        reminderId: String,
        contactName: String,
        note: String
    ): PendingIntent {
        val intent = Intent(context.applicationContext, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_CONTACT_NAME, contactName)
            putExtra(EXTRA_NOTE, note)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
