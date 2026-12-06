package com.omnichat.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.omnichat.app.MainActivity
import com.omnichat.app.R
import com.omnichat.app.data.preferences.AppPreferences
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.integration.telegram.TelegramIntegrationManager

/**
 * Optional user-enabled foreground sync service keeping TDLib's background socket awake
 * for instant message notifications even when Luma is minimized.
 */
class LumaLiveSyncService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_LIVE_SYNC) {
            AppPreferences(applicationContext).setBackgroundLiveSyncEnabled(false)
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        ensureStatusChannel()
        val openPendingIntent = PendingIntent.getActivity(
            this,
            9101,
            Intent(this, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPendingIntent = PendingIntent.getService(
            this,
            9102,
            Intent(this, LumaLiveSyncService::class.java).apply {
                action = ACTION_STOP_LIVE_SYNC
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_LIVE_SYNC)
            .setSmallIcon(R.drawable.ic_omnichat_notification)
            .setContentTitle("Luma live sync active")
            .setContentText("Instant background message delivery enabled")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Turn off",
                    stopPendingIntent
                ).build()
            )
            .build()

        val startedForeground = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.onFailure { err ->
            Log.w(TAG, "Unable to enter foreground live sync", err)
        }.getOrDefault(false)

        if (!startedForeground) {
            stopSelf()
            return START_NOT_STICKY
        }

        runCatching {
            val repo = OmniChatRepository.getInstance(applicationContext)
            TelegramIntegrationManager.getInstance(applicationContext, repo).syncMainChats()
        }.onFailure { err ->
            Log.w(TAG, "Live sync failed to poke Telegram client", err)
        }

        return START_STICKY
    }

    private fun stopSelfCleanly() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    private fun ensureStatusChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_LIVE_SYNC)
            if (existing == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_LIVE_SYNC,
                        "Live Sync Status",
                        NotificationManager.IMPORTANCE_MIN
                    ).apply {
                        description = "Optional always-on delivery status notification"
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    companion object {
        private const val TAG = "LumaLiveSyncService"
        private const val CHANNEL_LIVE_SYNC = "luma_live_sync_status"
        private const val NOTIFICATION_ID = 94021
        const val ACTION_STOP_LIVE_SYNC = "com.omnichat.app.ACTION_STOP_LIVE_SYNC"

        fun syncWithPreference(context: Context, enabled: Boolean) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LumaLiveSyncService::class.java)
            if (enabled) {
                runCatching {
                    ContextCompat.startForegroundService(appCtx, intent)
                }.onFailure { err ->
                    Log.w(TAG, "Deferred starting live sync service", err)
                }
            } else {
                runCatching {
                    appCtx.stopService(intent)
                }
            }
        }
    }
}
