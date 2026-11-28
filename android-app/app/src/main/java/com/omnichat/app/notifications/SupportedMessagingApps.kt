package com.omnichat.app.notifications

import com.omnichat.app.ui.inbox.MessagingPlatform

/**
 * Maps official Android messaging app package names to OMNICHAT platforms.
 * Unknown or non-messaging packages return null so they are safely ignored.
 */
object SupportedMessagingApps {
    private val packageToPlatform: Map<String, MessagingPlatform> = mapOf(
        "org.telegram.messenger" to MessagingPlatform.TELEGRAM,
        "org.telegram.messenger.web" to MessagingPlatform.TELEGRAM,
        "org.thunderdog.challegram" to MessagingPlatform.TELEGRAM,
        "com.whatsapp" to MessagingPlatform.WHATSAPP,
        "com.whatsapp.w4b" to MessagingPlatform.WHATSAPP,
        "com.instagram.android" to MessagingPlatform.INSTAGRAM,
        "com.facebook.orca" to MessagingPlatform.MESSENGER,
        "com.facebook.mlite" to MessagingPlatform.MESSENGER,
        "com.discord" to MessagingPlatform.DISCORD,
        "com.Slack" to MessagingPlatform.SLACK
    )

    fun identifyPlatform(packageName: String?): MessagingPlatform? {
        if (packageName.isNullOrBlank()) return null
        return packageToPlatform[packageName]
    }

    fun isSupportedPackage(packageName: String?): Boolean =
        identifyPlatform(packageName) != null

    val supportedPackages: Set<String> get() = packageToPlatform.keys
}
