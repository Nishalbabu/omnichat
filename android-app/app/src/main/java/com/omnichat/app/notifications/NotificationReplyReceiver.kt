package com.omnichat.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.RemoteInput
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.integration.telegram.TelegramIntegrationManager
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.inbox.ConversationCategory
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles inline Direct Reply and Mark-as-Read quick actions directly from Luma notifications.
 */
class NotificationReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val conversationId = intent.getStringExtra(LumaNotificationCenter.EXTRA_OPEN_CONVERSATION_ID) ?: return
        val tdChatId = intent.getLongExtra(LumaNotificationCenter.EXTRA_TD_CHAT_ID, 0L)
            .takeIf { it != 0L }
            ?: TelegramMapper.extractChatId(conversationId)
            ?: return
        val tdMessageId = intent.getLongExtra(LumaNotificationCenter.EXTRA_TD_MESSAGE_ID, 0L)

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val handler = CoroutineExceptionHandler { _, err ->
            Log.w("NotificationReplyReceiver", "Notification action failed", err)
        }
        CoroutineScope(Dispatchers.IO + handler).launch {
            try {
                val repository = OmniChatRepository.getInstance(appContext)
                if (action == LumaNotificationCenter.ACTION_SNOOZE_1H) {
                    val title = intent.getStringExtra(LumaNotificationCenter.EXTRA_TITLE) ?: "Chat"
                    val dueAt = System.currentTimeMillis() + 60L * 60L * 1000L
                    val reminder = repository.addReminder(
                        conversationId = conversationId,
                        contactName = title,
                        note = "Snoozed reply to $title",
                        dueAtMillis = dueAt
                    )
                    ReminderScheduler.scheduleReminder(appContext, reminder)
                    LumaNotificationCenter.clearConversationNotification(appContext, conversationId)
                    return@launch
                }
                val telegram = TelegramIntegrationManager.getInstance(appContext, repository)
                if (!telegram.awaitReady(timeoutMs = 8_500L)) {
                    Log.w("NotificationReplyReceiver", "TDLib did not reach Ready state before action=$action")
                    return@launch
                }
                when (action) {
                    LumaNotificationCenter.ACTION_INLINE_REPLY -> {
                        val replyText = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(LumaNotificationCenter.KEY_TEXT_REPLY)
                            ?.toString()
                            ?.trim()
                            .orEmpty()
                        if (replyText.isNotEmpty()) {
                            val sendResult = telegram.sendTelegramMessage(tdChatId, replyText)
                            if (sendResult.isSuccess) {
                                telegram.markChatRead(tdChatId, tdMessageId)
                                val title = intent.getStringExtra(LumaNotificationCenter.EXTRA_TITLE) ?: "Chat"
                                val catName = intent.getStringExtra(LumaNotificationCenter.EXTRA_CATEGORY)
                                val category = ConversationCategory.entries.firstOrNull { it.name == catName }
                                    ?: ConversationCategory.PERSONAL
                                LumaNotificationCenter.appendOutgoingReplyNotification(
                                    context = appContext,
                                    conversationId = conversationId,
                                    tdChatId = tdChatId,
                                    tdMessageId = tdMessageId,
                                    title = title,
                                    replyText = replyText,
                                    category = category,
                                    customization = repository.customization.value
                                )
                            } else {
                                Log.w(
                                    "NotificationReplyReceiver",
                                    "Inline reply send failed",
                                    sendResult.exceptionOrNull()
                                )
                            }
                        }
                    }
                    LumaNotificationCenter.ACTION_MARK_READ -> {
                        telegram.markChatRead(tdChatId, tdMessageId)
                        LumaNotificationCenter.clearConversationNotification(appContext, conversationId)
                    }
                    LumaNotificationCenter.ACTION_MUTE_CHAT -> {
                        telegram.setChatMuted(tdChatId, muted = true)
                        LumaNotificationCenter.clearConversationNotification(appContext, conversationId)
                    }
                }
            } catch (err: Throwable) {
                Log.w("NotificationReplyReceiver", "Notification action threw exception", err)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
