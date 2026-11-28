package com.omnichat.app

import com.omnichat.app.notifications.NotificationParser
import com.omnichat.app.notifications.RawNotificationInput
import com.omnichat.app.notifications.SupportedMessagingApps
import com.omnichat.app.ui.inbox.MessagingPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Android notification filtering, platform mapping,
 * grouping keys, and RemoteInput capability flags (Milestone 06).
 */
class NotificationParserTest {

    @Test
    fun supportedPackagesMapCorrectlyAndUnknownPackagesAreIgnored() {
        assertEquals(MessagingPlatform.TELEGRAM, SupportedMessagingApps.identifyPlatform("org.telegram.messenger"))
        assertEquals(MessagingPlatform.WHATSAPP, SupportedMessagingApps.identifyPlatform("com.whatsapp"))
        assertEquals(MessagingPlatform.INSTAGRAM, SupportedMessagingApps.identifyPlatform("com.instagram.android"))
        assertEquals(MessagingPlatform.MESSENGER, SupportedMessagingApps.identifyPlatform("com.facebook.orca"))
        assertEquals(MessagingPlatform.DISCORD, SupportedMessagingApps.identifyPlatform("com.discord"))
        assertEquals(MessagingPlatform.SLACK, SupportedMessagingApps.identifyPlatform("com.Slack"))
        assertNull(SupportedMessagingApps.identifyPlatform("com.android.systemui"))
        assertNull(SupportedMessagingApps.identifyPlatform(null))
    }

    @Test
    fun ongoingGroupSummaryBlankAndSelfNotificationsAreDiscarded() {
        val base = RawNotificationInput(
            packageName = "com.whatsapp",
            selfPackageName = "com.omnichat.app",
            title = "Priya",
            text = "Hello",
            bigText = null,
            postTimeMillis = 1000L,
            isOngoing = false,
            isGroupSummary = false,
            hasRemoteInputReply = true
        )

        assertNull(NotificationParser.parse(base.copy(isOngoing = true)))
        assertNull(NotificationParser.parse(base.copy(isGroupSummary = true)))
        assertNull(NotificationParser.parse(base.copy(packageName = "com.omnichat.app")))
        assertNull(NotificationParser.parse(base.copy(text = "   ", bigText = null)))
        assertNull(NotificationParser.parse(base.copy(title = "")))
    }

    @Test
    fun bigTextPreferredAndGroupingKeyNormalized() {
        val parsed = NotificationParser.parse(
            RawNotificationInput(
                packageName = "org.telegram.messenger",
                selfPackageName = "com.omnichat.app",
                title = "  Aarav   Mehta ",
                text = "Short snippet",
                bigText = "Full expanded message text from notification.",
                postTimeMillis = 5000L,
                isOngoing = false,
                isGroupSummary = false,
                hasRemoteInputReply = true
            )
        )

        assertNotNull(parsed)
        parsed!!
        assertEquals("org.telegram.messenger::aarav mehta", parsed.groupingKey)
        assertEquals(MessagingPlatform.TELEGRAM, parsed.platform)
        assertEquals("Aarav   Mehta", parsed.senderTitle)
        assertEquals("Full expanded message text from notification.", parsed.messageBody)
        assertTrue(parsed.hasRemoteInputReply)
        assertEquals("AM", NotificationParser.buildInitials(parsed.senderTitle))
    }
}
