package com.omnichat.app.data.local

import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageDeliveryStatus
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.decodeBotButtonRows
import com.omnichat.app.ui.chat.decodePollData
import com.omnichat.app.ui.chat.decodeReactions
import com.omnichat.app.ui.chat.decodeTextEntities
import com.omnichat.app.ui.chat.encodePollData
import com.omnichat.app.ui.chat.encodeReactions
import com.omnichat.app.ui.chat.encodeTextEntities
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform

/**
 * Pure mappers between Room entities and UI/domain models.
 */
fun ConversationEntity.toUiModel(): ConversationItem {
    val platform = MessagingPlatform.entries.firstOrNull { it.name == platformName }
        ?: MessagingPlatform.TELEGRAM
    val category = ConversationCategory.entries.firstOrNull { it.name == categoryName }
        ?: ConversationCategory.PERSONAL
    val origin = DataOriginLabel.entries.firstOrNull { it.name == originName }
        ?: DataOriginLabel.INTEGRATION

    val resolvedTimestamp = if (sortTimestampMillis > 0L) {
        LumaTimeFormatter.formatTimestamp(sortTimestampMillis)
    } else {
        timestampLabel
    }

    return ConversationItem(
        id = id,
        contactName = contactName,
        avatarInitials = avatarInitials,
        lastMessage = lastMessage,
        timestamp = resolvedTimestamp,
        sortTimestampMillis = sortTimestampMillis,
        unreadCount = unreadCount,
        platform = platform,
        category = category,
        isPinned = isPinned,
        origin = origin,
        notificationKey = notificationKey,
        avatarFileId = avatarFileId,
        avatarLocalPath = avatarLocalPath,
        draftText = draftText,
        folderIds = folderIdsCsv?.split(',')?.mapNotNull { it.trim().toIntOrNull() }.orEmpty(),
        unreadMentionCount = unreadMentionCount,
        lastReadInboxMessageId = lastReadInboxMessageId,
        messageAutoDeleteTime = messageAutoDeleteTime,
        isHiddenVault = isHiddenVault
    )
}

fun ConversationItem.toEntity(
    isArchived: Boolean = false,
    notificationKey: String? = null
): ConversationEntity = ConversationEntity(
    id = id,
    contactName = contactName,
    avatarInitials = avatarInitials,
    lastMessage = lastMessage,
    timestampLabel = timestamp,
    sortTimestampMillis = sortTimestampMillis,
    unreadCount = unreadCount,
    platformName = platform.name,
    categoryName = category.name,
    isPinned = isPinned,
    isArchived = isArchived,
    originName = origin.name,
    notificationKey = notificationKey,
    avatarFileId = avatarFileId,
    avatarLocalPath = avatarLocalPath,
    draftText = draftText,
    folderIdsCsv = folderIds.takeIf { it.isNotEmpty() }?.joinToString(","),
    unreadMentionCount = unreadMentionCount,
    lastReadInboxMessageId = lastReadInboxMessageId,
    messageAutoDeleteTime = messageAutoDeleteTime,
    isHiddenVault = isHiddenVault
)

fun MessageEntity.toUiModel(): ChatMessage {
    val origin = DataOriginLabel.entries.firstOrNull { it.name == originName }
        ?: DataOriginLabel.INTEGRATION
    val deliveryStatus = MessageDeliveryStatus.entries.firstOrNull { it.name == deliveryStatusName }
        ?: MessageDeliveryStatus.NONE
    val mediaType = MessageMediaType.entries.firstOrNull { it.name == mediaTypeName }
        ?: MessageMediaType.NONE
    val media = if (mediaType != MessageMediaType.NONE) {
        ChatMediaInfo(
            type = mediaType,
            fileId = mediaFileId,
            localPath = mediaLocalPath,
            previewFileId = mediaPreviewFileId,
            previewLocalPath = mediaPreviewLocalPath,
            fileName = mediaFileName,
            mimeType = mediaMimeType,
            sizeBytes = mediaSizeBytes,
            durationSecs = mediaDurationSecs
        )
    } else {
        null
    }
    val resolvedTimestamp = if (sortTimestampMillis > 0L) {
        LumaTimeFormatter.formatTimestamp(sortTimestampMillis)
    } else {
        timestampLabel
    }

    return ChatMessage(
        id = id,
        conversationId = conversationId,
        text = text,
        timestamp = resolvedTimestamp,
        sortTimestampMillis = sortTimestampMillis,
        isOutgoing = isOutgoing,
        origin = origin,
        deliveryStatus = deliveryStatus,
        errorReason = errorReason,
        media = media,
        senderName = senderName,
        senderAvatarFileId = senderAvatarFileId,
        senderAvatarLocalPath = senderAvatarLocalPath,
        reactions = decodeReactions(reactionsJson),
        isEdited = isEdited,
        isPinned = isPinned,
        replyToMessageId = replyToMessageId,
        replyPreviewText = replyPreviewText,
        forwardFromName = forwardFromName,
        mediaAlbumId = mediaAlbumId,
        textEntities = decodeTextEntities(textEntitiesJson),
        pollData = decodePollData(pollJson),
        replyThreadCount = replyThreadCount,
        botButtonRows = decodeBotButtonRows(botButtonsJson)
    )
}

fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
    id = id,
    conversationId = conversationId,
    text = text,
    timestampLabel = timestamp,
    sortTimestampMillis = sortTimestampMillis,
    isOutgoing = isOutgoing,
    originName = origin.name,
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
    senderName = senderName,
    senderAvatarFileId = senderAvatarFileId,
    senderAvatarLocalPath = senderAvatarLocalPath,
    reactionsJson = encodeReactions(reactions),
    isEdited = isEdited,
    isPinned = isPinned,
    replyToMessageId = replyToMessageId,
    replyPreviewText = replyPreviewText,
    forwardFromName = forwardFromName,
    mediaAlbumId = mediaAlbumId,
    textEntitiesJson = encodeTextEntities(textEntities),
    pollJson = encodePollData(pollData),
    replyThreadCount = replyThreadCount,
    botButtonsJson = com.omnichat.app.ui.chat.encodeBotButtonRows(botButtonRows)
)

/**
 * Provides default Telegram account metadata without seeding fake conversations.
 */
object SampleDatabaseSeed {
    fun conversationEntities(): List<ConversationEntity> = emptyList()

    fun messageEntities(): List<MessageEntity> = emptyList()

    fun contactEntities(): List<ContactEntity> = emptyList()

    fun platformAccountEntities(): List<PlatformAccountEntity> =
        PlatformCapabilityCatalog.all.map { info ->
            PlatformAccountEntity(
                id = "acct_${info.platform.name.lowercase()}",
                platformName = info.platform.name,
                accountLabel = "Not connected",
                status = "Not configured",
                capabilityTier = info.tier.label
            )
        }
}
