package com.omnichat.app.notifications

import com.omnichat.app.ui.inbox.MessagingPlatform

/**
 * Raw fields extracted from an Android notification before filtering and grouping.
 */
data class RawNotificationInput(
    val packageName: String,
    val selfPackageName: String,
    val title: String?,
    val text: String?,
    val bigText: String?,
    val postTimeMillis: Long,
    val isOngoing: Boolean,
    val isGroupSummary: Boolean,
    val hasRemoteInputReply: Boolean
)

/**
 * Minimized, validated notification payload safe for local storage.
 */
data class ParsedNotificationPayload(
    val groupingKey: String,
    val platform: MessagingPlatform,
    val senderTitle: String,
    val messageBody: String,
    val timestampMillis: Long,
    val hasRemoteInputReply: Boolean
)

/**
 * Pure Kotlin notification filter, normalizer, and grouping-key builder (Tasks 6.4–6.6).
 * Easily unit-tested without Android framework dependencies.
 */
object NotificationParser {

    fun parse(input: RawNotificationInput): ParsedNotificationPayload? {
        if (input.packageName == input.selfPackageName) return null
        if (input.isOngoing || input.isGroupSummary) return null

        val platform = SupportedMessagingApps.identifyPlatform(input.packageName) ?: return null
        val sender = input.title?.trim().orEmpty()
        val body = (input.bigText?.takeIf { it.isNotBlank() } ?: input.text)?.trim().orEmpty()

        if (sender.isEmpty() || body.isEmpty()) return null

        val normalizedSender = sender.lowercase().replace(Regex("\\s+"), " ")
        val groupingKey = "${input.packageName}::$normalizedSender"

        return ParsedNotificationPayload(
            groupingKey = groupingKey,
            platform = platform,
            senderTitle = sender,
            messageBody = body,
            timestampMillis = input.postTimeMillis,
            hasRemoteInputReply = input.hasRemoteInputReply
        )
    }

    fun buildInitials(displayName: String): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
}
