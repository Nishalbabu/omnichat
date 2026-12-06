package com.omnichat.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.omnichat.app.data.repository.OmniChatRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Re-schedules active local follow-up reminder alarms after device reboot or app update.
 */
class BootCompletedReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val handler = CoroutineExceptionHandler { _, err ->
            Log.w("BootReminderReceiver", "Failed rescheduling reminders", err)
        }
        CoroutineScope(Dispatchers.IO + handler).launch {
            try {
                val repo = OmniChatRepository.getInstance(appContext)
                val pending = repo.getPendingReminders()
                pending.forEach { reminder ->
                    ReminderScheduler.scheduleReminder(appContext, reminder)
                }
                val prefs = repo.customization.value
                if (prefs.dailyDigestEnabled) {
                    ReminderScheduler.syncDailyDigestAlarm(appContext, enabled = true, hour24 = prefs.dailyDigestHour)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
