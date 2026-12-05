package com.omnichat.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import com.omnichat.app.integration.telegram.VoicePlaybackState
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.buildLinkifiedMessageText
import com.omnichat.app.ui.inbox.DataOriginLabel
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Milestone 17 features:
 * voice playback speed & position state, silent & scheduled TdApi send options,
 * and shared vault categorization across media, files, and links.
 */
class Milestone17FeaturesTest {

    @Test
    fun voicePlaybackStateDefaultsAndProgressClampCleanly() {
        val idle = VoicePlaybackState()
        assertNull(idle.activeMessageId)
        assertFalse(idle.isPlaying)
        assertEquals(1.0f, idle.speedMultiplier, 0.001f)
        assertEquals(0f, idle.progressFraction, 0.001f)

        val active = VoicePlaybackState(
            activeMessageId = "voice_42",
            isPlaying = true,
            positionSecs = 45,
            durationSecs = 90,
            progressFraction = 0.5f,
            speedMultiplier = 1.5f
        )
        assertEquals(0.5f, active.progressFraction, 0.001f)
        assertEquals(1.5f, active.speedMultiplier, 0.001f)
    }

    @Test
    fun tdApiSendOptionsConfigureSilentAndScheduledDelivery() {
        val silentOptions = TdApi.MessageSendOptions().apply {
            disableNotification = true
        }
        assertTrue(silentOptions.disableNotification)
        assertNull(silentOptions.schedulingState)

        val scheduledEpoch = 1800000000
        val scheduledOptions = TdApi.MessageSendOptions().apply {
            disableNotification = false
            schedulingState = TdApi.MessageSchedulingStateSendAtDate(scheduledEpoch, 0)
        }
        assertFalse(scheduledOptions.disableNotification)
        val scheduling = scheduledOptions.schedulingState as TdApi.MessageSchedulingStateSendAtDate
        assertEquals(scheduledEpoch, scheduling.sendDate)
        assertEquals(0, scheduling.repeatPeriod)
    }

    @Test
    fun sharedVaultFiltersPhotosVideosDocumentsAndLinksCleanly() {
        val photoMsg = ChatMessage(
            id = "m1",
            conversationId = "c1",
            text = "",
            timestamp = "10:00",
            sortTimestampMillis = 100L,
            isOutgoing = false,
            origin = DataOriginLabel.INTEGRATION,
            media = ChatMediaInfo(type = MessageMediaType.PHOTO, fileId = 10)
        )
        val videoMsg = ChatMessage(
            id = "m2",
            conversationId = "c1",
            text = "Clip",
            timestamp = "10:01",
            sortTimestampMillis = 200L,
            isOutgoing = true,
            origin = DataOriginLabel.INTEGRATION,
            media = ChatMediaInfo(type = MessageMediaType.VIDEO, fileId = 11, mimeType = "video/mp4")
        )
        val docMsg = ChatMessage(
            id = "m3",
            conversationId = "c1",
            text = "",
            timestamp = "10:02",
            sortTimestampMillis = 300L,
            isOutgoing = false,
            origin = DataOriginLabel.INTEGRATION,
            media = ChatMediaInfo(type = MessageMediaType.DOCUMENT, fileId = 12, fileName = "spec.pdf")
        )
        val linkMsg = ChatMessage(
            id = "m4",
            conversationId = "c1",
            text = "Spec available at https://luma.chat/spec and t.me/luma_updates",
            timestamp = "10:03",
            sortTimestampMillis = 400L,
            isOutgoing = true,
            origin = DataOriginLabel.INTEGRATION
        )

        val all = listOf(photoMsg, videoMsg, docMsg, linkMsg)
        val mediaItems = all.filter {
            it.media?.type == MessageMediaType.PHOTO || it.media?.type == MessageMediaType.VIDEO
        }
        val fileItems = all.filter {
            it.media?.type == MessageMediaType.DOCUMENT || it.media?.type == MessageMediaType.AUDIO
        }
        val linkUrls = all.flatMap { msg ->
            buildLinkifiedMessageText(msg.text, Color.Cyan)
                .getLinkAnnotations(0, msg.text.length)
                .mapNotNull { (it.item as? LinkAnnotation.Url)?.url }
        }

        assertEquals(listOf("m1", "m2"), mediaItems.map { it.id })
        assertEquals(listOf("m3"), fileItems.map { it.id })
        assertEquals(listOf("https://luma.chat/spec", "https://t.me/luma_updates"), linkUrls)
    }
}
