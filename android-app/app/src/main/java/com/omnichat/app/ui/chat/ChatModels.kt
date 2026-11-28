package com.omnichat.app.ui.chat

import com.omnichat.app.ui.inbox.DataOriginLabel

/**
 * Immutable UI model representing a single message inside an OMNICHAT conversation.
 * Clearly tracks [origin] so sample messages, local test messages, notification
 * snippets, and connected integration messages are never confused.
 */
data class ChatMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val timestamp: String,
    val sortTimestampMillis: Long,
    val isOutgoing: Boolean,
    val origin: DataOriginLabel
)

/**
 * UI-only attachment placeholder categories for Task 4.5.
 * Actual file picking and uploads require a real connected integration.
 */
enum class AttachmentPlaceholderOption(
    val title: String,
    val subtitle: String
) {
    IMAGE("Image", "UI placeholder — requires a connected platform to upload"),
    DOCUMENT("Document", "UI placeholder — document sending is not yet connected"),
    AUDIO_FILE("Audio / Other file", "UI placeholder — media attachments are disabled in local mode")
}

/**
 * Local sample chat threads matching [com.omnichat.app.ui.inbox.SampleInboxData].
 */
object SampleChatMessages {
    val initialMessages: List<ChatMessage> = listOf(
        // conv_1: Aarav Mehta (Telegram)
        ChatMessage(
            id = "msg_1_1",
            conversationId = "conv_1",
            text = "Hey! Did you finalize the dark surface contrast values for OMNICHAT?",
            timestamp = "14:16",
            sortTimestampMillis = 1764319560000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),
        ChatMessage(
            id = "msg_1_2",
            conversationId = "conv_1",
            text = "Yes, settled on #0C0E12 charcoal background with #282F3D subtle borders and muted blue/violet accents.",
            timestamp = "14:19",
            sortTimestampMillis = 1764319740000L,
            isOutgoing = true,
            origin = DataOriginLabel.SAMPLE
        ),
        ChatMessage(
            id = "msg_1_3",
            conversationId = "conv_1",
            text = "Sent the updated architectural sketch for review.",
            timestamp = "14:22",
            sortTimestampMillis = 1764319920000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_2: Android Study Group (Discord)
        ChatMessage(
            id = "msg_2_1",
            conversationId = "conv_2",
            text = "Reminder: keep Compose lists smooth by always providing stable keys in LazyColumn items().",
            timestamp = "13:40",
            sortTimestampMillis = 1764317400000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),
        ChatMessage(
            id = "msg_2_2",
            conversationId = "conv_2",
            text = "Maya: Let's cover LazyColumn keys in tonight's session.",
            timestamp = "13:45",
            sortTimestampMillis = 1764317700000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_3: Design Ops (Slack)
        ChatMessage(
            id = "msg_3_1",
            conversationId = "conv_3",
            text = "Dark palette contrast check passed across all screens.",
            timestamp = "12:10",
            sortTimestampMillis = 1764312000000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_4: Priya Nair (WhatsApp)
        ChatMessage(
            id = "msg_4_1",
            conversationId = "conv_4",
            text = "Are we still on for coffee around 6 PM?",
            timestamp = "11:08",
            sortTimestampMillis = 1764308280000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_5: Karan Kapoor (Instagram)
        ChatMessage(
            id = "msg_5_1",
            conversationId = "conv_5",
            text = "Shared a reel from the photography walk.",
            timestamp = "Yesterday",
            sortTimestampMillis = 1764244800000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_6: Weekend Trek Crew (Messenger)
        ChatMessage(
            id = "msg_6_1",
            conversationId = "conv_6",
            text = "Rohan: Meeting point is the north trailhead at 6:30.",
            timestamp = "Yesterday",
            sortTimestampMillis = 1764230400000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_7: Neha Verma (Slack)
        ChatMessage(
            id = "msg_7_1",
            conversationId = "conv_7",
            text = "Please confirm the Q4 milestone checklist before Friday.",
            timestamp = "Nov 26",
            sortTimestampMillis = 1764144000000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        ),

        // conv_8: Vikram Joshi (WhatsApp)
        ChatMessage(
            id = "msg_8_1",
            conversationId = "conv_8",
            text = "Thanks! Got the build notes and Gradle links.",
            timestamp = "Nov 25",
            sortTimestampMillis = 1764057600000L,
            isOutgoing = false,
            origin = DataOriginLabel.SAMPLE
        )
    )
}
