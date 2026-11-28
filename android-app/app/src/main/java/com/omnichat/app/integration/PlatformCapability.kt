package com.omnichat.app.integration

import com.omnichat.app.ui.inbox.MessagingPlatform

/**
 * Honest categorization of official integration capabilities (Tasks 8.5 & 9.6).
 * OMNICHAT never displays unavailable actions as functional.
 */
enum class CapabilityTier(val label: String) {
    FULL_API_PLANNED("Fully Supported (TDLib Setup Pending)"),
    WORKSPACE_OAUTH_PLANNED("Partially Supported (Workspace OAuth Pending)"),
    NOTIFICATION_AND_REMOTE_REPLY("Notification-Only (Personal Accounts)")
}

data class PlatformCapabilityInfo(
    val platform: MessagingPlatform,
    val tier: CapabilityTier,
    val supportsNotificationCapture: Boolean,
    val supportsDirectApiSync: Boolean,
    val supportsApiSend: Boolean,
    val policyAndTechnicalSummary: String,
    val officialDocsHint: String
)

/**
 * Verified capability catalog grounded in official platform policies
 * (see `integrations/01-telegram-tdlib-research.md` & `02-platform-feasibility-matrix.md`).
 */
object PlatformCapabilityCatalog {
    val all: List<PlatformCapabilityInfo> = listOf(
        PlatformCapabilityInfo(
            platform = MessagingPlatform.TELEGRAM,
            tier = CapabilityTier.FULL_API_PLANNED,
            supportsNotificationCapture = true,
            supportsDirectApiSync = false,
            supportsApiSend = false,
            policyAndTechnicalSummary = "Official TDLib (Boost 1.0) supports full personal messaging once native libtdjson binaries and developer api_id/api_hash from my.telegram.org are configured.",
            officialDocsHint = "core.telegram.org/tdlib/docs"
        ),
        PlatformCapabilityInfo(
            platform = MessagingPlatform.SLACK,
            tier = CapabilityTier.WORKSPACE_OAUTH_PLANNED,
            supportsNotificationCapture = true,
            supportsDirectApiSync = false,
            supportsApiSend = false,
            policyAndTechnicalSummary = "Official Slack Web API & OAuth 2.0 support authorized workspace channels and DMs after workspace admin approval.",
            officialDocsHint = "api.slack.com/web"
        ),
        PlatformCapabilityInfo(
            platform = MessagingPlatform.WHATSAPP,
            tier = CapabilityTier.NOTIFICATION_AND_REMOTE_REPLY,
            supportsNotificationCapture = true,
            supportsDirectApiSync = false,
            supportsApiSend = false,
            policyAndTechnicalSummary = "WhatsApp Business Cloud API excludes personal consumer accounts. On personal Android devices, only Notification Access + RemoteInput quick replies (when provided) are permitted.",
            officialDocsHint = "developers.facebook.com/docs/whatsapp"
        ),
        PlatformCapabilityInfo(
            platform = MessagingPlatform.INSTAGRAM,
            tier = CapabilityTier.NOTIFICATION_AND_REMOTE_REPLY,
            supportsNotificationCapture = true,
            supportsDirectApiSync = false,
            supportsApiSend = false,
            policyAndTechnicalSummary = "Instagram Messaging API restricts access to Business/Creator accounts within a 24h user-initiated window after Meta App Review. Personal DMs use notifications only.",
            officialDocsHint = "developers.facebook.com/docs/instagram-platform"
        ),
        PlatformCapabilityInfo(
            platform = MessagingPlatform.MESSENGER,
            tier = CapabilityTier.NOTIFICATION_AND_REMOTE_REPLY,
            supportsNotificationCapture = true,
            supportsDirectApiSync = false,
            supportsApiSend = false,
            policyAndTechnicalSummary = "Messenger Platform API supports Facebook Pages (pages_messaging) with App Review, not personal accounts. Personal threads use notifications only.",
            officialDocsHint = "developers.facebook.com/docs/messenger-platform"
        ),
        PlatformCapabilityInfo(
            platform = MessagingPlatform.DISCORD,
            tier = CapabilityTier.NOTIFICATION_AND_REMOTE_REPLY,
            supportsNotificationCapture = true,
            supportsDirectApiSync = false,
            supportsApiSend = false,
            policyAndTechnicalSummary = "Discord strictly prohibits user self-bots. Official Bot API works only in authorized servers; personal messages use Notification Access only.",
            officialDocsHint = "discord.com/developers/docs"
        )
    )

    fun forPlatform(platform: MessagingPlatform): PlatformCapabilityInfo =
        all.first { it.platform == platform }
}
