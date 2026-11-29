package com.omnichat.app.integration

import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.inbox.MessagingPlatform

/**
 * Categorization of OMNICHAT's Telegram TDLib capabilities.
 */
enum class CapabilityTier(val label: String) {
    FULL_API_PLANNED("Telegram TDLib Connected (Full Official API)")
}

data class PlatformCapabilityInfo(
    val platform: MessagingPlatform,
    val tier: CapabilityTier,
    val supportsDirectApiSync: Boolean,
    val supportsApiSend: Boolean,
    val supportsAttachmentsApi: Boolean,
    val supportsDeliveryStatus: Boolean,
    val supportsReadReceipts: Boolean,
    val attachmentPolicyNote: String,
    val policyAndTechnicalSummary: String,
    val officialDocsHint: String
)

/**
 * Per-thread capability summary surfaced cleanly in Telegram conversations.
 */
data class ThreadCapabilities(
    val readLabel: String,
    val replyLabel: String,
    val statusLabel: String,
    val attachmentLabel: String,
    val canSendExternally: Boolean,
    val canUploadAttachments: Boolean,
    val attachmentDisabledReason: String
)

object ThreadCapabilityResolver {
    fun resolve(
        platform: MessagingPlatform,
        origin: DataOriginLabel,
        canQuickReply: Boolean = false
    ): ThreadCapabilities {
        return when (origin) {
            DataOriginLabel.INTEGRATION -> ThreadCapabilities(
                readLabel = "TDLib Sync",
                replyLabel = "TDLib Send",
                statusLabel = "Sent / Read",
                attachmentLabel = "Photo & File",
                canSendExternally = true,
                canUploadAttachments = true,
                attachmentDisabledReason = ""
            )
            DataOriginLabel.LOCAL_TEST, DataOriginLabel.SAMPLE -> ThreadCapabilities(
                readLabel = "Local Draft",
                replyLabel = "Local Only",
                statusLabel = "Local Draft",
                attachmentLabel = "Unavailable",
                canSendExternally = false,
                canUploadAttachments = false,
                attachmentDisabledReason = "Connect to Telegram to upload photos or documents."
            )
        }
    }
}

object PlatformCapabilityCatalog {
    val all: List<PlatformCapabilityInfo> = listOf(
        PlatformCapabilityInfo(
            platform = MessagingPlatform.TELEGRAM,
            tier = CapabilityTier.FULL_API_PLANNED,
            supportsDirectApiSync = true,
            supportsApiSend = true,
            supportsAttachmentsApi = true,
            supportsDeliveryStatus = true,
            supportsReadReceipts = true,
            attachmentPolicyNote = "TDLib InputMessagePhoto & InputMessageDocument enabled",
            policyAndTechnicalSummary = "Official TDLib (Boost 1.0) via tdlib-android. Sign in with api_id, api_hash, phone, OTP, and optional 2FA to sync Direct chats, Groups, and Channels, send text/photos/files, and view real Sent/Read states.",
            officialDocsHint = "core.telegram.org/tdlib/docs"
        )
    )

    fun forPlatform(platform: MessagingPlatform): PlatformCapabilityInfo =
        all.first { it.platform == platform }
}
