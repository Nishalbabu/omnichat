package com.omnichat.app.notifications

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.omnichat.app.MainActivity
import com.omnichat.app.R
import com.omnichat.app.data.repository.OmniChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Native Android home-screen unread summary widget displaying active non-vault counts.
 */
class LumaInboxWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = OmniChatRepository.getInstance(appCtx)
                val convs = repo.observeActiveConversations().first()
                val visible = convs.filter { !it.isHiddenVault }
                val unreadTotal = visible.sumOf { it.unreadCount }
                val topLines = visible
                    .filter { it.unreadCount > 0 }
                    .sortedByDescending { it.sortTimestampMillis }
                    .take(2)
                    .joinToString("\n") { "${it.contactName}: ${it.lastMessage.take(36)}" }
                    .ifBlank { "All caught up on Telegram" }

                val openIntent = PendingIntent.getActivity(
                    appCtx,
                    96001,
                    Intent(appCtx, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(appCtx.packageName, R.layout.luma_inbox_widget).apply {
                        setTextViewText(R.id.widget_title, "Luma · $unreadTotal unread")
                        setTextViewText(R.id.widget_body, topLines)
                        setOnClickPendingIntent(R.id.widget_root, openIntent)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
