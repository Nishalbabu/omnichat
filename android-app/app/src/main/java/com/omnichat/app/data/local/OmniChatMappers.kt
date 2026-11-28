package com.omnichat.app.data.local

import com.omnichat.app.data.local.entity.ContactEntity
import com.omnichat.app.data.local.entity.ConversationEntity
import com.omnichat.app.data.local.entity.MessageEntity
import com.omnichat.app.data.local.entity.PlatformAccountEntity
import com.omnichat.app.integration.PlatformCapabilityCatalog
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.SampleChatMessages
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform
import com.omnichat.app.ui.inbox.SampleInboxData

/**
 * Pure mappers between Room entities and UI/domain models.
 */
fun ConversationEntity.toUiModel(): ConversationItem {
    val platform = MessagingPlatform.entries.firstOrNull { it.name == platformName }
        ?: MessagingPlatform.TELEGRAM
    val category = ConversationCategory.entries.firstOrNull { it.name == categoryName }
        ?: ConversationCategory.PERSONAL
    val origin = DataOriginLabel.entries.firstOrNull { it.name == originName }
        ?: DataOriginLabel.SAMPLE

    return ConversationItem(
        id = id,
        contactName = contactName,
        avatarInitials = avatarInitials,
        lastMessage = lastMessage,
        timestamp = timestampLabel,
        sortTimestampMillis = sortTimestampMillis,
        unreadCount = unreadCount,
        platform = platform,
        category = category,
        isPinned = isPinned,
        origin = origin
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
    notificationKey = notificationKey
)

fun MessageEntity.toUiModel(): ChatMessage {
    val origin = DataOriginLabel.entries.firstOrNull { it.name == originName }
        ?: DataOriginLabel.SAMPLE
    return ChatMessage(
        id = id,
        conversationId = conversationId,
        text = text,
        timestamp = timestampLabel,
        sortTimestampMillis = sortTimestampMillis,
        isOutgoing = isOutgoing,
        origin = origin
    )
}

fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
    id = id,
    conversationId = conversationId,
    text = text,
    timestampLabel = timestamp,
    sortTimestampMillis = sortTimestampMillis,
    isOutgoing = isOutgoing,
    originName = origin.name
)

/**
 * Builds deterministic initial sample entities for first-time database creation.
 */
object SampleDatabaseSeed {
    fun conversationEntities(): List<ConversationEntity> =
        SampleInboxData.conversations.map { it.toEntity() }

    fun messageEntities(): List<MessageEntity> =
        SampleChatMessages.initialMessages.map { it.toEntity() }

    fun contactEntities(): List<ContactEntity> =
        SampleInboxData.conversations.map { conv ->
            ContactEntity(
                id = "contact_${conv.id}",
                displayName = conv.contactName,
                platformName = conv.platform.name,
                handleOrIdentifier = "${conv.platform.shortTag.lowercase()}_sample_${conv.id}",
                notes = "Sample contact (${conv.category.name.lowercase()})"
            )
        }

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
