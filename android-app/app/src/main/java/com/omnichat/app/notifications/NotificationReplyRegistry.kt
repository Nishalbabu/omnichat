package com.omnichat.app.notifications

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class ActiveReplyAction(
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
    val allRemoteInputs: Array<RemoteInput>
)

sealed interface NotificationReplyResult {
    data object Sent : NotificationReplyResult
    data object Unsupported : NotificationReplyResult
    data class Failed(val reason: String) : NotificationReplyResult
}

/**
 * Stores active Android [RemoteInput] quick-reply handles strictly in memory
 * while the originating notification remains active (Task 6.8).
 *
 * Not all messaging apps expose RemoteInput on notifications, and handles expire
 * when the user dismisses the notification.
 */
object NotificationReplyRegistry {
    private val activeActions = ConcurrentHashMap<String, ActiveReplyAction>()
    private val _quickReplyAvailableKeys = MutableStateFlow<Set<String>>(emptySet())
    val quickReplyAvailableKeys: StateFlow<Set<String>> = _quickReplyAvailableKeys.asStateFlow()

    fun register(groupingKey: String, action: ActiveReplyAction?) {
        if (action == null) {
            activeActions.remove(groupingKey)
        } else {
            activeActions[groupingKey] = action
        }
        _quickReplyAvailableKeys.value = activeActions.keys.toSet()
    }

    fun unregister(groupingKey: String) {
        activeActions.remove(groupingKey)
        _quickReplyAvailableKeys.value = activeActions.keys.toSet()
    }

    fun clearAll() {
        activeActions.clear()
        _quickReplyAvailableKeys.value = emptySet()
    }

    fun canQuickReply(groupingKey: String?): Boolean =
        !groupingKey.isNullOrBlank() && activeActions.containsKey(groupingKey)

    fun sendQuickReply(
        context: Context,
        groupingKey: String,
        replyText: String
    ): NotificationReplyResult {
        val action = activeActions[groupingKey] ?: return NotificationReplyResult.Unsupported
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return NotificationReplyResult.Failed("Reply cannot be blank")

        return try {
            val replyIntent = Intent()
            val resultsBundle = Bundle().apply {
                putCharSequence(action.remoteInput.resultKey, trimmed)
            }
            RemoteInput.addResultsToIntent(action.allRemoteInputs, replyIntent, resultsBundle)
            action.pendingIntent.send(context.applicationContext, 0, replyIntent)
            NotificationReplyResult.Sent
        } catch (e: PendingIntent.CanceledException) {
            unregister(groupingKey)
            NotificationReplyResult.Failed("The notification expired or was dismissed.")
        } catch (e: Exception) {
            NotificationReplyResult.Failed(e.message ?: "Unable to dispatch quick reply")
        }
    }
}
