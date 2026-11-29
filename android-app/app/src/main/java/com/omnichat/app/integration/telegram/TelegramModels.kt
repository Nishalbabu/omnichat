package com.omnichat.app.integration.telegram

import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.buildAvatarInitials
import io.github.tdlibandroid.ktx.TdException
import org.drinkless.tdlib.TdApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface TelegramAuthStep {
    data object CredentialsMissing : TelegramAuthStep
    data object Initializing : TelegramAuthStep
    data object WaitPhoneNumber : TelegramAuthStep
    data object WaitCode : TelegramAuthStep
    data class WaitPassword(val hint: String) : TelegramAuthStep
    data class Ready(val accountLabel: String, val phoneNumber: String) : TelegramAuthStep
}

data class TelegramUiState(
    val authStep: TelegramAuthStep = TelegramAuthStep.CredentialsMissing,
    val connectionLabel: String = "Disconnected",
    val hasCredentials: Boolean = false,
    val credentialsFromSecretsFile: Boolean = false,
    val savedApiId: Int = 0,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Pure mapper converting TDLib Chat, Message, and Error objects into Room entities.
 */
object TelegramMapper {

    private const val TG_PREFIX = "tg_"
    private const val TG_MSG_PREFIX = "tg_msg_"

    fun conversationIdFor(tdChatId: Long): String = "$TG_PREFIX$tdChatId"

    fun extractChatId(conversationId: String): Long? {
        if (!conversationId.startsWith(TG_PREFIX)) return null
        return conversationId.removePrefix(TG_PREFIX).toLongOrNull()
    }

    fun extractMessageId(storedMessageId: String): Long? {
        if (!storedMessageId.startsWith(TG_MSG_PREFIX)) return null
        return storedMessageId.substringAfterLast('_').toLongOrNull()
    }

    fun isTelegramIntegrationConversation(conversationId: String): Boolean =
        extractChatId(conversationId) != null

    fun mapChatCategory(chatType: TdApi.ChatType?): ConversationCategory {
        return when (chatType) {
            is TdApi.ChatTypeBasicGroup -> ConversationCategory.GROUPS
            is TdApi.ChatTypeSupergroup -> if (chatType.isChannel) {
                ConversationCategory.WORK
            } else {
                ConversationCategory.GROUPS
            }
            is TdApi.ChatTypePrivate,
            is TdApi.ChatTypeSecret,
            null -> ConversationCategory.PERSONAL
            else -> ConversationCategory.PERSONAL
        }
    }

    fun extractMessagePreview(content: TdApi.MessageContent?): String {
        return when (content) {
            is TdApi.MessageText -> content.text?.text?.takeIf { it.isNotBlank() } ?: "[Empty text]"
            is TdApi.MessagePhoto -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[Photo] $caption" else "[Photo]"
            }
            is TdApi.MessageVideo -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[Video] $caption" else "[Video]"
            }
            is TdApi.MessageDocument -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[Document] $caption" else "[Document]"
            }
            is TdApi.MessageAudio -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[Audio] $caption" else "[Audio]"
            }
            is TdApi.MessageVoiceNote -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[Voice note] $caption" else "[Voice note]"
            }
            is TdApi.MessageAnimation -> "[GIF]"
            is TdApi.MessageSticker -> "[Sticker]"
            is TdApi.MessageLocation -> "[Location]"
            is TdApi.MessageContact -> "[Contact]"
            is TdApi.MessageCall -> "[Call]"
            null -> "[Message unavailable]"
            else -> "[Telegram message]"
        }
    }

    fun mapChatToEntity(chat: TdApi.Chat): ConversationEntity {
        val lastMsg = chat.lastMessage
        val sortMillis = if (lastMsg != null && lastMsg.date > 0) {
            lastMsg.date.toLong() * 1000L
        } else {
            System.currentTimeMillis()
        }
        val title = chat.title?.takeIf { it.isNotBlank() } ?: "Telegram Chat"
        val preview = if (lastMsg != null) {
            extractMessagePreview(lastMsg.content)
        } else {
            "No messages yet"
        }

        return ConversationEntity(
            id = conversationIdFor(chat.id),
            contactName = title,
            avatarInitials = buildAvatarInitials(title),
            lastMessage = preview,
            timestampLabel = formatTime(sortMillis),
            sortTimestampMillis = sortMillis,
            unreadCount = chat.unreadCount.coerceAtLeast(0),
            platformName = MessagingPlatform.TELEGRAM.name,
            categoryName = mapChatCategory(chat.type).name,
            isPinned = false,
            isArchived = false,
            originName = DataOriginLabel.INTEGRATION.name,
            notificationKey = null
        )
    }

    fun mapMessageToEntity(
        message: TdApi.Message,
        lastReadOutboxMessageId: Long = 0L
    ): MessageEntity {
        val millis = if (message.date > 0) message.date.toLong() * 1000L else System.currentTimeMillis()
        val deliveryStatus = if (!message.isOutgoing) {
            MessageDeliveryStatus.NONE
        } else {
            when (message.sendingState) {
                is TdApi.MessageSendingStatePending -> MessageDeliveryStatus.SENDING
                is TdApi.MessageSendingStateFailed -> MessageDeliveryStatus.FAILED
                null -> if (lastReadOutboxMessageId > 0L && message.id in 1..lastReadOutboxMessageId) {
                    MessageDeliveryStatus.READ
                } else {
                    MessageDeliveryStatus.SENT
                }
                else -> MessageDeliveryStatus.SENT
            }
        }
        val errorReason = (message.sendingState as? TdApi.MessageSendingStateFailed)?.error?.message
        return MessageEntity(
            id = "$TG_MSG_PREFIX${message.chatId}_${message.id}",
            conversationId = conversationIdFor(message.chatId),
            text = extractMessagePreview(message.content),
            timestampLabel = formatTime(millis),
            sortTimestampMillis = millis,
            isOutgoing = message.isOutgoing,
            originName = DataOriginLabel.INTEGRATION.name,
            deliveryStatusName = deliveryStatus.name,
            errorReason = errorReason
        )
    }

    fun formatTelegramError(error: Throwable): String {
        if (error is TdException) {
            if (error.isFloodWait) {
                return "Telegram rate limit reached. Please wait ${error.floodWaitSeconds} seconds and retry."
            }
            return when {
                error.message.contains("PHONE_NUMBER_INVALID", ignoreCase = true) ->
                    "Invalid phone number. Include country code (for example, +91...)."
                error.message.contains("PHONE_CODE_INVALID", ignoreCase = true) ->
                    "Incorrect verification code. Please check Telegram and try again."
                error.message.contains("PHONE_CODE_EXPIRED", ignoreCase = true) ->
                    "Verification code expired. Request a new code."
                error.message.contains("PASSWORD_HASH_INVALID", ignoreCase = true) ->
                    "Incorrect 2-step verification password."
                error.message.contains("API_ID_INVALID", ignoreCase = true) ->
                    "Invalid Telegram api_id or api_hash. Verify credentials on my.telegram.org."
                error.isUnauthorized ->
                    "Telegram session expired or unauthorized. Please sign in again."
                else -> "Telegram error (${error.code}): ${error.message}"
            }
        }
        return error.message ?: "Unexpected Telegram connection error."
    }

    private fun formatTime(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
}
