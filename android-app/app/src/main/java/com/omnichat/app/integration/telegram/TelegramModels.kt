package com.omnichat.app.integration.telegram

import androidx.compose.runtime.Immutable
import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.ui.chat.BotInlineButton
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.encodeBotButtonRows
import com.omnichat.app.ui.chat.LumaTextEntity
import com.omnichat.app.ui.chat.LumaTextEntityKind
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.MessagePollData
import com.omnichat.app.ui.chat.MessageReactionItem
import com.omnichat.app.ui.chat.PollOptionItem
import com.omnichat.app.ui.chat.encodePollData
import com.omnichat.app.ui.chat.encodeReactions
import com.omnichat.app.ui.chat.encodeTextEntities
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.buildAvatarInitials
import io.github.tdlibandroid.ktx.TdException
import org.drinkless.tdlib.TdApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
sealed interface TelegramAuthStep {
    data object CredentialsMissing : TelegramAuthStep
    data object Initializing : TelegramAuthStep
    data object WaitPhoneNumber : TelegramAuthStep
    data object WaitCode : TelegramAuthStep
    data class WaitPassword(val hint: String) : TelegramAuthStep
    data class Ready(val accountLabel: String, val phoneNumber: String) : TelegramAuthStep
}

@Immutable
data class TelegramUiState(
    val authStep: TelegramAuthStep = TelegramAuthStep.CredentialsMissing,
    val connectionLabel: String = "Disconnected",
    val hasCredentials: Boolean = false,
    val credentialsFromSecretsFile: Boolean = false,
    val savedApiId: Int = 0,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class TelegramSenderProfile(
    val displayName: String,
    val avatarFileId: Int = 0,
    val avatarLocalPath: String? = null
)

@Immutable
data class NewChatSearchResult(
    val key: String,
    val title: String,
    val subtitle: String,
    val avatarInitials: String,
    val avatarLocalPath: String? = null,
    val tdChatId: Long? = null,
    val tdUserId: Long? = null
)

@Immutable
data class TelegramChatFolder(
    val id: Int,
    val title: String
)

@Immutable
data class ChatMemberItem(
    val userId: Long,
    val displayName: String,
    val roleLabel: String,
    val avatarInitials: String,
    val avatarLocalPath: String? = null
)

@Immutable
data class ForumTopicItem(
    val topicId: Int,
    val name: String,
    val unreadCount: Int,
    val isPinned: Boolean,
    val isClosed: Boolean,
    val lastMessagePreview: String = ""
)

@Immutable
data class MessageViewerItem(
    val userId: Long,
    val displayName: String,
    val viewedAtLabel: String,
    val avatarInitials: String,
    val avatarLocalPath: String? = null
)

@Immutable
data class StickerPackItem(
    val setId: Long,
    val title: String,
    val stickers: List<StickerChoiceItem>
)

@Immutable
data class StickerChoiceItem(
    val fileId: Int,
    val emoji: String,
    val localPath: String?
)

@Immutable
data class GifChoiceItem(
    val fileId: Int,
    val localPath: String?,
    val previewPath: String?
)

@Immutable
data class CallLogItem(
    val messageId: String,
    val conversationId: String,
    val contactName: String,
    val timestampLabel: String,
    val isOutgoing: Boolean,
    val isVideo: Boolean,
    val isMissed: Boolean,
    val durationSecs: Int
)

@Immutable
data class ActiveStoryChatItem(
    val chatId: Long,
    val chatTitle: String,
    val avatarInitials: String,
    val avatarLocalPath: String?,
    val unreadCount: Int,
    val storyIds: List<Int>
)

@Immutable
data class StorySlideData(
    val chatId: Long,
    val storyId: Int,
    val posterTitle: String,
    val caption: String,
    val timestampLabel: String,
    val isVideo: Boolean,
    val mediaFileId: Int,
    val mediaLocalPath: String?
)

@Immutable
data class TelegramStorageSummary(
    val filesSizeBytes: Long = 0L,
    val fileCount: Int = 0,
    val databaseSizeBytes: Long = 0L,
    val logSizeBytes: Long = 0L
)

@Immutable
data class ChatProfileDetails(
    val conversationId: String,
    val tdChatId: Long,
    val title: String,
    val subtitle: String,
    val category: ConversationCategory,
    val username: String? = null,
    val phoneNumber: String? = null,
    val bioOrDescription: String? = null,
    val memberCount: Int? = null,
    val smallPhotoPath: String? = null,
    val bigPhotoFileId: Int = 0,
    val bigPhotoLocalPath: String? = null,
    val tdUserId: Long? = null,
    val canBeCalled: Boolean = false,
    val supportsVideoCalls: Boolean = false,
    val isMuted: Boolean = false,
    val isJoinedMember: Boolean = true,
    val viewAsTopics: Boolean = false,
    val messageAutoDeleteTime: Int = 0,
    val supergroupId: Long? = null,
    val isChannel: Boolean = false
)

@Immutable
data class MyTelegramProfile(
    val userId: Long,
    val firstName: String,
    val lastName: String,
    val username: String? = null,
    val phoneNumber: String = "",
    val bio: String = "",
    val birthDay: Int? = null,
    val birthMonth: Int? = null,
    val birthYear: Int? = null,
    val smallPhotoFileId: Int = 0,
    val smallPhotoLocalPath: String? = null,
    val bigPhotoFileId: Int = 0,
    val bigPhotoLocalPath: String? = null,
    val isPremium: Boolean = false
) {
    val fullName: String
        get() = listOfNotNull(
            firstName.takeIf { it.isNotBlank() },
            lastName.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifEmpty { "Telegram Account" }
}

enum class AlbumMediaKind {
    PHOTO,
    VIDEO,
    DOCUMENT
}

@Immutable
data class TelegramFileState(
    val fileId: Int,
    val localPath: String? = null,
    val isDownloading: Boolean = false,
    val isCompleted: Boolean = false,
    val downloadedBytes: Long = 0L,
    val expectedBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L
) {
    val progress: Float
        get() = if (expectedBytes > 0L) {
            (downloadedBytes.toFloat() / expectedBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Pure mapper converting TDLib Chat, Message, Media, and Error objects into Room entities.
 */
object TelegramMapper {

    private const val TG_PREFIX = "tg_"
    private const val TG_MSG_PREFIX = "tg_msg_"

    fun conversationIdFor(tdChatId: Long): String = "$TG_PREFIX$tdChatId"

    fun messageIdFor(tdChatId: Long, tdMessageId: Long): String = "$TG_MSG_PREFIX${tdChatId}_${tdMessageId}"

    fun extractChatId(conversationId: String): Long? {
        if (!conversationId.startsWith(TG_PREFIX)) return null
        return conversationId.removePrefix(TG_PREFIX).toLongOrNull()
    }

    fun classifyAlbumMediaKind(mimeType: String?): AlbumMediaKind {
        val normalized = mimeType?.trim()?.lowercase().orEmpty()
        return when {
            normalized.startsWith("image/") -> AlbumMediaKind.PHOTO
            normalized.startsWith("video/") -> AlbumMediaKind.VIDEO
            else -> AlbumMediaKind.DOCUMENT
        }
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

    fun selectPhotoPreviewSize(sizes: Array<TdApi.PhotoSize>?): TdApi.PhotoSize? {
        if (sizes.isNullOrEmpty()) return null
        return sizes.firstOrNull { it.type == "m" || it.type == "x" }
            ?: sizes.sortedBy { it.width * it.height }.firstOrNull { it.width >= 200 || it.height >= 200 }
            ?: sizes.lastOrNull()
    }

    fun selectPhotoFullSize(sizes: Array<TdApi.PhotoSize>?): TdApi.PhotoSize? {
        if (sizes.isNullOrEmpty()) return null
        return sizes.maxByOrNull { it.width.toLong() * it.height.toLong() } ?: sizes.lastOrNull()
    }

    fun completedPathOf(file: TdApi.File?): String? {
        val local = file?.local ?: return null
        return if (local.isDownloadingCompleted && !local.path.isNullOrBlank()) {
            local.path
        } else {
            null
        }
    }

    fun extractMediaInfo(content: TdApi.MessageContent?): ChatMediaInfo? {
        return when (content) {
            is TdApi.MessagePhoto -> {
                val preview = selectPhotoPreviewSize(content.photo?.sizes)
                val full = selectPhotoFullSize(content.photo?.sizes)
                val fullFile = full?.photo ?: preview?.photo
                val previewFile = preview?.photo ?: fullFile
                if (fullFile == null && previewFile == null) return null
                ChatMediaInfo(
                    type = MessageMediaType.PHOTO,
                    fileId = fullFile?.id ?: 0,
                    localPath = completedPathOf(fullFile),
                    previewFileId = previewFile?.id ?: 0,
                    previewLocalPath = completedPathOf(previewFile),
                    mimeType = "image/jpeg",
                    sizeBytes = (fullFile?.expectedSize ?: 0L).coerceAtLeast(fullFile?.size ?: 0L)
                )
            }
            is TdApi.MessageDocument -> {
                val doc = content.document ?: return null
                val file = doc.document
                val thumb = doc.thumbnail?.file
                ChatMediaInfo(
                    type = MessageMediaType.DOCUMENT,
                    fileId = file?.id ?: 0,
                    localPath = completedPathOf(file),
                    previewFileId = thumb?.id ?: 0,
                    previewLocalPath = completedPathOf(thumb),
                    fileName = doc.fileName?.takeIf { it.isNotBlank() } ?: "Document",
                    mimeType = doc.mimeType,
                    sizeBytes = (file?.expectedSize ?: 0L).coerceAtLeast(file?.size ?: 0L)
                )
            }
            is TdApi.MessageVoiceNote -> {
                val voice = content.voiceNote ?: return null
                val file = voice.voice
                ChatMediaInfo(
                    type = MessageMediaType.VOICE_NOTE,
                    fileId = file?.id ?: 0,
                    localPath = completedPathOf(file),
                    fileName = "Voice message",
                    mimeType = voice.mimeType?.takeIf { it.isNotBlank() } ?: "audio/ogg",
                    sizeBytes = (file?.expectedSize ?: 0L).coerceAtLeast(file?.size ?: 0L),
                    durationSecs = voice.duration.coerceAtLeast(0)
                )
            }
            is TdApi.MessageAudio -> {
                val audio = content.audio ?: return null
                val file = audio.audio
                val title = listOfNotNull(
                    audio.performer?.takeIf { it.isNotBlank() },
                    audio.title?.takeIf { it.isNotBlank() }
                ).joinToString(" - ").ifBlank { audio.fileName ?: "Audio" }
                val thumb = audio.albumCoverThumbnail?.file
                ChatMediaInfo(
                    type = MessageMediaType.AUDIO,
                    fileId = file?.id ?: 0,
                    localPath = completedPathOf(file),
                    previewFileId = thumb?.id ?: 0,
                    previewLocalPath = completedPathOf(thumb),
                    fileName = title,
                    mimeType = audio.mimeType,
                    sizeBytes = (file?.expectedSize ?: 0L).coerceAtLeast(file?.size ?: 0L),
                    durationSecs = audio.duration.coerceAtLeast(0)
                )
            }
            is TdApi.MessageVideo -> {
                val video = content.video ?: return null
                val file = video.video
                val thumb = video.thumbnail?.file
                ChatMediaInfo(
                    type = MessageMediaType.VIDEO,
                    fileId = file?.id ?: 0,
                    localPath = completedPathOf(file),
                    previewFileId = thumb?.id ?: 0,
                    previewLocalPath = completedPathOf(thumb),
                    fileName = video.fileName?.takeIf { it.isNotBlank() } ?: "Video.mp4",
                    mimeType = video.mimeType?.takeIf { it.isNotBlank() } ?: "video/mp4",
                    sizeBytes = (file?.expectedSize ?: 0L).coerceAtLeast(file?.size ?: 0L),
                    durationSecs = video.duration.coerceAtLeast(0)
                )
            }
            is TdApi.MessageAnimation -> {
                val anim = content.animation ?: return null
                val file = anim.animation
                val thumb = anim.thumbnail?.file
                ChatMediaInfo(
                    type = MessageMediaType.ANIMATION,
                    fileId = file?.id ?: 0,
                    localPath = completedPathOf(file),
                    previewFileId = thumb?.id ?: 0,
                    previewLocalPath = completedPathOf(thumb),
                    fileName = anim.fileName?.takeIf { it.isNotBlank() } ?: "Animation.mp4",
                    mimeType = anim.mimeType?.takeIf { it.isNotBlank() } ?: "video/mp4",
                    sizeBytes = (file?.expectedSize ?: 0L).coerceAtLeast(file?.size ?: 0L),
                    durationSecs = anim.duration.coerceAtLeast(0)
                )
            }
            is TdApi.MessageSticker -> {
                val sticker = content.sticker ?: return null
                val isWebp = sticker.format is TdApi.StickerFormatWebp
                val file = sticker.sticker
                val thumb = sticker.thumbnail?.file
                val displayFile = if (isWebp) file else (thumb ?: file)
                ChatMediaInfo(
                    type = MessageMediaType.STICKER,
                    fileId = if (isWebp) (displayFile?.id ?: 0) else 0,
                    localPath = if (isWebp) completedPathOf(displayFile) else null,
                    previewFileId = thumb?.id ?: if (isWebp) (file?.id ?: 0) else 0,
                    previewLocalPath = completedPathOf(thumb) ?: if (isWebp) completedPathOf(file) else null,
                    fileName = sticker.emoji?.takeIf { it.isNotBlank() } ?: "Sticker",
                    mimeType = if (isWebp) "image/webp" else null
                )
            }
            is TdApi.MessageVideoNote -> {
                val vn = content.videoNote ?: return null
                val file = vn.video
                val thumb = vn.thumbnail?.file
                ChatMediaInfo(
                    type = MessageMediaType.VIDEO_NOTE,
                    fileId = file?.id ?: 0,
                    localPath = completedPathOf(file),
                    previewFileId = thumb?.id ?: 0,
                    previewLocalPath = completedPathOf(thumb),
                    fileName = "Video message",
                    mimeType = "video/mp4",
                    sizeBytes = (file?.expectedSize ?: 0L).coerceAtLeast(file?.size ?: 0L),
                    durationSecs = vn.duration.coerceAtLeast(0)
                )
            }
            is TdApi.MessageLocation -> {
                val loc = content.location ?: return null
                ChatMediaInfo(
                    type = MessageMediaType.LOCATION,
                    fileName = String.format(Locale.US, "%.5f, %.5f", loc.latitude, loc.longitude),
                    mimeType = "geo:${loc.latitude},${loc.longitude}"
                )
            }
            is TdApi.MessageContact -> {
                val c = content.contact ?: return null
                val fullName = listOfNotNull(c.firstName?.takeIf { it.isNotBlank() }, c.lastName?.takeIf { it.isNotBlank() })
                    .joinToString(" ")
                    .ifBlank { c.phoneNumber.ifBlank { "Contact" } }
                ChatMediaInfo(
                    type = MessageMediaType.CONTACT,
                    fileName = fullName,
                    mimeType = c.phoneNumber
                )
            }
            is TdApi.MessageCall -> {
                val missed = content.discardReason is TdApi.CallDiscardReasonMissed ||
                    content.discardReason is TdApi.CallDiscardReasonDeclined
                ChatMediaInfo(
                    type = MessageMediaType.CALL,
                    fileName = when {
                        missed && content.isVideo -> "Missed Video Call"
                        missed -> "Missed Voice Call"
                        content.isVideo -> "Video Call"
                        else -> "Voice Call"
                    },
                    mimeType = if (content.isVideo) "video" else "voice",
                    durationSecs = content.duration.coerceAtLeast(0)
                )
            }
            else -> null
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
                val fileName = content.document?.fileName?.takeIf { it.isNotBlank() }
                val detail = caption ?: fileName
                if (detail != null) "[Document] $detail" else "[Document]"
            }
            is TdApi.MessageAudio -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                val title = content.audio?.title?.takeIf { it.isNotBlank() } ?: content.audio?.fileName
                val detail = caption ?: title
                if (detail != null) "[Audio] $detail" else "[Audio]"
            }
            is TdApi.MessageVoiceNote -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[Voice note] $caption" else "[Voice note]"
            }
            is TdApi.MessageAnimation -> {
                val caption = content.caption?.text?.takeIf { it.isNotBlank() }
                if (caption != null) "[GIF] $caption" else "[GIF]"
            }
            is TdApi.MessagePoll -> {
                val q = content.poll?.question?.text?.takeIf { it.isNotBlank() }
                if (q != null) "Poll: $q" else "[Poll]"
            }
            is TdApi.MessageSticker -> {
                val emoji = content.sticker?.emoji?.takeIf { it.isNotBlank() }
                if (emoji != null) "$emoji [Sticker]" else "[Sticker]"
            }
            is TdApi.MessageLocation -> "[Location]"
            is TdApi.MessageContact -> "[Contact]"
            is TdApi.MessageVideoNote -> "[Video message]"
            is TdApi.MessageContactRegistered -> "[Contact joined Telegram]"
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
            0L
        }
        val title = chat.title?.takeIf { it.isNotBlank() } ?: "Telegram Chat"
        val preview = if (lastMsg != null) {
            extractMessagePreview(lastMsg.content)
        } else {
            "No messages yet"
        }
        val avatarSmall = chat.photo?.small
        val draftText = (chat.draftMessage?.content as? TdApi.DraftMessageContentText)
            ?.text?.text?.trim()?.takeIf { it.isNotBlank() }
        val folderIdsCsv = chat.positions
            ?.mapNotNull { (it.list as? TdApi.ChatListFolder)?.chatFolderId }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString(",")
        val isServerPinned = chat.positions?.any { it.list is TdApi.ChatListMain && it.isPinned } == true
        val hasMainList = chat.positions?.any { it.list is TdApi.ChatListMain } == true
        val hasArchiveList = chat.positions?.any { it.list is TdApi.ChatListArchive } == true
        val isServerArchived = hasArchiveList && !hasMainList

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
            isPinned = isServerPinned,
            isArchived = isServerArchived,
            originName = DataOriginLabel.INTEGRATION.name,
            notificationKey = null,
            avatarFileId = avatarSmall?.id ?: 0,
            avatarLocalPath = completedPathOf(avatarSmall),
            draftText = draftText,
            folderIdsCsv = folderIdsCsv,
            unreadMentionCount = chat.unreadMentionCount.coerceAtLeast(0),
            lastReadInboxMessageId = chat.lastReadInboxMessageId,
            messageAutoDeleteTime = chat.messageAutoDeleteTime.coerceAtLeast(0)
        )
    }

    fun mapMessageToEntity(
        message: TdApi.Message,
        lastReadOutboxMessageId: Long = 0L,
        senderProfile: TelegramSenderProfile? = null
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
        val media = extractMediaInfo(message.content)
        val formattedSource: TdApi.FormattedText? = when (val c = message.content) {
            is TdApi.MessageText -> c.text
            is TdApi.MessagePhoto -> c.caption
            is TdApi.MessageVideo -> c.caption
            is TdApi.MessageDocument -> c.caption
            is TdApi.MessageAudio -> c.caption
            is TdApi.MessageVoiceNote -> c.caption
            is TdApi.MessageAnimation -> c.caption
            else -> null
        }
        val rawBody = formattedSource?.text
        val bodyText = if (message.content is TdApi.MessageText) {
            rawBody?.takeIf { it.isNotBlank() }?.trimEnd() ?: extractMessagePreview(message.content)
        } else if (message.content is TdApi.MessageVoiceNote) {
            val speech = (message.content as TdApi.MessageVoiceNote).voiceNote?.speechRecognitionResult
            val transcript = (speech as? TdApi.SpeechRecognitionResultText)?.text?.takeIf { it.isNotBlank() }
            val cap = rawBody?.trim().orEmpty()
            when {
                cap.isNotBlank() && transcript != null -> "$cap\nTranscript: $transcript"
                transcript != null -> "Transcript: $transcript"
                else -> cap
            }
        } else if (formattedSource != null) {
            rawBody?.trim().orEmpty()
        } else if (
            message.content is TdApi.MessagePoll ||
            message.content is TdApi.MessageLocation ||
            message.content is TdApi.MessageContact ||
            message.content is TdApi.MessageCall ||
            message.content is TdApi.MessageVideoNote
        ) {
            ""
        } else {
            extractMessagePreview(message.content)
        }
        val leadingShift = if (rawBody != null && message.content !is TdApi.MessageText) {
            val firstNonSpace = rawBody.indexOfFirst { !it.isWhitespace() }
            if (firstNonSpace > 0) firstNonSpace else 0
        } else 0
        val mappedEntities = extractTextEntities(formattedSource, bodyText.length, leadingShift)
        val pollData = extractPollData(message.content)
        val replyThreadCount = message.interactionInfo?.replyInfo?.replyCount?.coerceAtLeast(0) ?: 0
        val botButtonsJson = extractBotButtonsJson(message.replyMarkup)

        return MessageEntity(
            id = "$TG_MSG_PREFIX${message.chatId}_${message.id}",
            conversationId = conversationIdFor(message.chatId),
            text = bodyText,
            timestampLabel = formatTime(millis),
            sortTimestampMillis = millis,
            isOutgoing = message.isOutgoing,
            originName = DataOriginLabel.INTEGRATION.name,
            deliveryStatusName = deliveryStatus.name,
            errorReason = errorReason,
            mediaTypeName = (media?.type ?: MessageMediaType.NONE).name,
            mediaFileId = media?.fileId ?: 0,
            mediaLocalPath = media?.localPath,
            mediaPreviewFileId = media?.previewFileId ?: 0,
            mediaPreviewLocalPath = media?.previewLocalPath,
            mediaFileName = media?.fileName,
            mediaMimeType = media?.mimeType,
            mediaSizeBytes = media?.sizeBytes ?: 0L,
            mediaDurationSecs = media?.durationSecs ?: 0,
            senderName = senderProfile?.displayName,
            senderAvatarFileId = senderProfile?.avatarFileId ?: 0,
            senderAvatarLocalPath = senderProfile?.avatarLocalPath,
            reactionsJson = extractReactions(message.interactionInfo),
            isEdited = message.editDate > 0,
            isPinned = message.isPinned,
            replyToMessageId = (message.replyTo as? TdApi.MessageReplyToMessage)?.messageId ?: 0L,
            replyPreviewText = extractReplyPreview(message.replyTo),
            forwardFromName = extractForwardOriginLabel(message.forwardInfo),
            mediaAlbumId = message.mediaAlbumId,
            textEntitiesJson = encodeTextEntities(mappedEntities),
            pollJson = encodePollData(pollData),
            replyThreadCount = replyThreadCount,
            botButtonsJson = botButtonsJson
        )
    }

    fun extractBotButtonsJson(replyMarkup: TdApi.ReplyMarkup?): String? {
        val inline = replyMarkup as? TdApi.ReplyMarkupInlineKeyboard ?: return null
        val rows = inline.rows?.mapNotNull { row ->
            val btns = row?.mapNotNull { btn ->
                val label = btn.text?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                when (val t = btn.type) {
                    is TdApi.InlineKeyboardButtonTypeCallback ->
                        BotInlineButton(
                            text = label,
                            callbackData = t.data?.let { String(it, Charsets.UTF_8) }
                        )
                    is TdApi.InlineKeyboardButtonTypeUrl ->
                        BotInlineButton(text = label, url = t.url)
                    else -> null
                }
            }.orEmpty()
            btns.takeIf { it.isNotEmpty() }
        }.orEmpty()
        return encodeBotButtonRows(rows)
    }

    fun extractTextEntities(
        formatted: TdApi.FormattedText?,
        maxLength: Int = Int.MAX_VALUE,
        leadingShift: Int = 0
    ): List<LumaTextEntity> {
        val raw = formatted?.entities ?: return emptyList()
        return raw.mapNotNull { entity ->
            val start = (entity.offset - leadingShift).coerceAtLeast(0)
            val end = (entity.offset + entity.length - leadingShift).coerceAtMost(maxLength)
            val len = end - start
            if (len <= 0) return@mapNotNull null
            var extra: String? = null
            val kind = when (val t = entity.type) {
                is TdApi.TextEntityTypeBold -> LumaTextEntityKind.BOLD
                is TdApi.TextEntityTypeItalic -> LumaTextEntityKind.ITALIC
                is TdApi.TextEntityTypeUnderline -> LumaTextEntityKind.UNDERLINE
                is TdApi.TextEntityTypeStrikethrough -> LumaTextEntityKind.STRIKE
                is TdApi.TextEntityTypeCode -> LumaTextEntityKind.CODE
                is TdApi.TextEntityTypePre -> LumaTextEntityKind.PRE
                is TdApi.TextEntityTypePreCode -> {
                    extra = t.language?.takeIf { it.isNotBlank() }
                    LumaTextEntityKind.PRE
                }
                is TdApi.TextEntityTypeSpoiler -> LumaTextEntityKind.SPOILER
                is TdApi.TextEntityTypeBlockQuote,
                is TdApi.TextEntityTypeExpandableBlockQuote -> LumaTextEntityKind.BLOCKQUOTE
                is TdApi.TextEntityTypeTextUrl -> {
                    extra = t.url?.takeIf { it.isNotBlank() }
                    LumaTextEntityKind.URL
                }
                is TdApi.TextEntityTypeUrl -> LumaTextEntityKind.URL
                is TdApi.TextEntityTypeMention -> LumaTextEntityKind.MENTION
                else -> return@mapNotNull null
            }
            LumaTextEntity(offset = start, length = len, kind = kind, extra = extra)
        }
    }

    fun toTdTextEntities(entities: List<LumaTextEntity>): Array<TdApi.TextEntity> {
        return entities.mapNotNull { e ->
            val type: TdApi.TextEntityType = when (e.kind) {
                LumaTextEntityKind.BOLD -> TdApi.TextEntityTypeBold()
                LumaTextEntityKind.ITALIC -> TdApi.TextEntityTypeItalic()
                LumaTextEntityKind.UNDERLINE -> TdApi.TextEntityTypeUnderline()
                LumaTextEntityKind.STRIKE -> TdApi.TextEntityTypeStrikethrough()
                LumaTextEntityKind.CODE -> TdApi.TextEntityTypeCode()
                LumaTextEntityKind.PRE -> TdApi.TextEntityTypePre()
                LumaTextEntityKind.SPOILER -> TdApi.TextEntityTypeSpoiler()
                LumaTextEntityKind.BLOCKQUOTE -> TdApi.TextEntityTypeBlockQuote()
                LumaTextEntityKind.URL -> TdApi.TextEntityTypeUrl()
                LumaTextEntityKind.MENTION -> TdApi.TextEntityTypeMention()
            }
            TdApi.TextEntity(e.offset, e.length, type)
        }.toTypedArray()
    }

    fun extractPollData(content: TdApi.MessageContent?): MessagePollData? {
        val mp = content as? TdApi.MessagePoll ?: return null
        val poll = mp.poll ?: return null
        val quiz = poll.type as? TdApi.PollTypeQuiz
        val correctSet = quiz?.correctOptionIds?.toSet().orEmpty()
        val mappedOptions = poll.options?.mapIndexed { idx, opt ->
            PollOptionItem(
                id = idx,
                text = opt.text?.text.orEmpty(),
                voterCount = opt.voterCount.coerceAtLeast(0),
                votePercentage = opt.votePercentage.coerceIn(0, 100),
                isChosen = opt.isChosen,
                isCorrect = correctSet.contains(idx)
            )
        }.orEmpty()
        return MessagePollData(
            pollId = poll.id,
            question = poll.question?.text.orEmpty(),
            options = mappedOptions,
            totalVoterCount = poll.totalVoterCount.coerceAtLeast(0),
            isAnonymous = poll.isAnonymous,
            allowsMultipleAnswers = poll.allowsMultipleAnswers,
            isQuiz = quiz != null,
            isClosed = poll.isClosed,
            explanation = quiz?.explanation?.text?.takeIf { it.isNotBlank() }
        )
    }

    fun extractReplyPreview(replyTo: TdApi.MessageReplyTo?): String? {
        val msgReply = replyTo as? TdApi.MessageReplyToMessage ?: return null
        val quote = msgReply.quote?.text?.text?.trim()?.takeIf { it.isNotBlank() }
        if (quote != null) return quote.take(90)
        val preview = msgReply.content?.let { extractMessagePreview(it) }?.trim()?.takeIf { it.isNotBlank() }
        return preview?.take(90) ?: "Replied message"
    }

    fun extractForwardOriginLabel(forwardInfo: TdApi.MessageForwardInfo?): String? {
        val origin = forwardInfo?.origin ?: return null
        return when (origin) {
            is TdApi.MessageOriginHiddenUser -> origin.senderName.takeIf { it.isNotBlank() } ?: "Forwarded"
            is TdApi.MessageOriginChannel -> origin.authorSignature?.takeIf { it.isNotBlank() } ?: "Channel"
            is TdApi.MessageOriginChat -> origin.authorSignature?.takeIf { it.isNotBlank() } ?: "Group"
            is TdApi.MessageOriginUser -> "Forwarded"
            else -> "Forwarded"
        }
    }

    fun formatChatActionLabel(action: TdApi.ChatAction?): String? = when (action) {
        is TdApi.ChatActionTyping -> "typing..."
        is TdApi.ChatActionRecordingVoiceNote -> "recording voice..."
        is TdApi.ChatActionUploadingVoiceNote -> "sending voice..."
        is TdApi.ChatActionUploadingPhoto -> "sending photo..."
        is TdApi.ChatActionUploadingVideo -> "sending video..."
        is TdApi.ChatActionUploadingDocument -> "sending file..."
        is TdApi.ChatActionCancel, null -> null
        else -> "typing..."
    }

    fun formatUserStatusLabel(status: TdApi.UserStatus?, nowSecs: Long = System.currentTimeMillis() / 1000L): String? =
        when (status) {
            is TdApi.UserStatusOnline -> "Online"
            is TdApi.UserStatusRecently -> "last seen recently"
            is TdApi.UserStatusLastWeek -> "last seen within a week"
            is TdApi.UserStatusLastMonth -> "last seen within a month"
            is TdApi.UserStatusOffline -> {
                val diff = (nowSecs - status.wasOnline.toLong()).coerceAtLeast(0L)
                when {
                    diff < 60L -> "last seen just now"
                    diff < 3600L -> "last seen ${diff / 60L}m ago"
                    diff < 86_400L -> "last seen ${diff / 3600L}h ago"
                    else -> "last seen ${diff / 86_400L}d ago"
                }
            }
            else -> null
        }

    fun extractReactions(interactionInfo: TdApi.MessageInteractionInfo?): String? {
        val raw = interactionInfo?.reactions?.reactions ?: return null
        val mapped = raw.mapNotNull { reaction ->
            val emoji = (reaction.type as? TdApi.ReactionTypeEmoji)?.emoji?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            if (reaction.totalCount <= 0) return@mapNotNull null
            MessageReactionItem(
                emoji = emoji,
                count = reaction.totalCount,
                isChosen = reaction.isChosen
            )
        }
        return encodeReactions(mapped)
    }

    fun senderKeyOf(sender: TdApi.MessageSender?): String? = when (sender) {
        is TdApi.MessageSenderUser -> "u_${sender.userId}"
        is TdApi.MessageSenderChat -> "c_${sender.chatId}"
        else -> null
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
        LumaTimeFormatter.formatTimestamp(millis)
}
