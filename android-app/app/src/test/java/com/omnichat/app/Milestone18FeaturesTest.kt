package com.omnichat.app

import androidx.compose.ui.graphics.Color
import com.omnichat.app.ui.chat.ChatMediaInfo
import com.omnichat.app.ui.chat.ChatMessage
import com.omnichat.app.ui.chat.LumaTextEntity
import com.omnichat.app.ui.chat.LumaTextEntityKind
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.chat.MessagePollData
import com.omnichat.app.ui.chat.PollOptionItem
import com.omnichat.app.ui.chat.buildChatDisplayRows
import com.omnichat.app.ui.chat.buildRichMessageText
import com.omnichat.app.ui.chat.decodePollData
import com.omnichat.app.ui.chat.decodeTextEntities
import com.omnichat.app.ui.chat.encodePollData
import com.omnichat.app.ui.chat.encodeTextEntities
import com.omnichat.app.ui.chat.parseFormattedOutgoingText
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.InboxFilter
import com.omnichat.app.ui.inbox.filterAndSortConversations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Milestone 18 upgrades:
 * outgoing markdown parsing, text-entity serialization & rich rendering, poll serialization,
 * media album clustering + unread divider detection, and Telegram folder inbox filtering.
 */
class Milestone18FeaturesTest {

    @Test
    fun outgoingMarkdownParsesBoldItalicStrikeSpoilerAndCode() {
        val (plain, entities) = parseFormattedOutgoingText("Hi **bold** __em__ ~~no~~ ||hid|| `x`")
        assertEquals("Hi bold em no hid x", plain)
        assertEquals(5, entities.size)
        assertEquals(LumaTextEntityKind.BOLD, entities[0].kind)
        assertEquals("bold", plain.substring(entities[0].offset, entities[0].offset + entities[0].length))
        assertEquals(LumaTextEntityKind.ITALIC, entities[1].kind)
        assertEquals(LumaTextEntityKind.STRIKE, entities[2].kind)
        assertEquals(LumaTextEntityKind.SPOILER, entities[3].kind)
        assertEquals(LumaTextEntityKind.CODE, entities[4].kind)
    }

    @Test
    fun textEntitiesRoundTripThroughSerializer() {
        val original = listOf(
            LumaTextEntity(offset = 0, length = 5, kind = LumaTextEntityKind.BOLD),
            LumaTextEntity(offset = 6, length = 4, kind = LumaTextEntityKind.URL, extra = "https://telegram.org")
        )
        val encoded = encodeTextEntities(original)
        val decoded = decodeTextEntities(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun richMessageTextAppliesSpansAndLinks() {
        val annotated = buildRichMessageText(
            text = "Visit site now",
            entities = listOf(
                LumaTextEntity(offset = 6, length = 4, kind = LumaTextEntityKind.URL, extra = "https://example.com"),
                LumaTextEntity(offset = 11, length = 3, kind = LumaTextEntityKind.BOLD)
            ),
            linkColor = Color.Blue,
            codeBg = Color.LightGray,
            revealSpoilers = false
        )
        assertEquals("Visit site now", annotated.text)
        assertTrue(annotated.getLinkAnnotations(0, annotated.length).isNotEmpty())
        assertTrue(annotated.spanStyles.isNotEmpty())
    }

    @Test
    fun pollDataRoundTripsOptionsAndQuizExplanation() {
        val poll = MessagePollData(
            pollId = 998877L,
            question = "Best mobile toolkit?",
            options = listOf(
                PollOptionItem(id = 0, text = "Compose", voterCount = 12, votePercentage = 80, isChosen = true, isCorrect = true),
                PollOptionItem(id = 1, text = "XML", voterCount = 3, votePercentage = 20, isChosen = false, isCorrect = false)
            ),
            totalVoterCount = 15,
            isAnonymous = true,
            allowsMultipleAnswers = false,
            isQuiz = true,
            isClosed = false,
            explanation = "Declarative UI wins!"
        )
        val decoded = decodePollData(encodePollData(poll))
        assertNotNull(decoded)
        assertEquals(poll.pollId, decoded?.pollId)
        assertEquals(poll.question, decoded?.question)
        assertEquals(2, decoded?.options?.size)
        assertTrue(decoded?.options?.get(0)?.isCorrect == true)
        assertEquals("Declarative UI wins!", decoded?.explanation)
    }

    @Test
    fun displayRowsGroupMediaAlbumsAndMarkFirstUnread() {
        val baseMs = 1_764_320_000_000L
        val messages = listOf(
            ChatMessage(
                id = "tg_msg_1_10",
                conversationId = "tg_1",
                text = "Already read",
                timestamp = "10:00",
                sortTimestampMillis = baseMs,
                isOutgoing = false
            ),
            ChatMessage(
                id = "tg_msg_1_11",
                conversationId = "tg_1",
                text = "",
                timestamp = "10:01",
                sortTimestampMillis = baseMs + 5_000L,
                isOutgoing = false,
                mediaAlbumId = 555L,
                media = ChatMediaInfo(type = MessageMediaType.PHOTO, fileId = 101)
            ),
            ChatMessage(
                id = "tg_msg_1_12",
                conversationId = "tg_1",
                text = "Vacation album",
                timestamp = "10:01",
                sortTimestampMillis = baseMs + 6_000L,
                isOutgoing = false,
                mediaAlbumId = 555L,
                media = ChatMediaInfo(type = MessageMediaType.PHOTO, fileId = 102)
            )
        )
        val rows = buildChatDisplayRows(
            messages = messages,
            isGroupChat = false,
            nowMillis = baseMs + 10_000L,
            lastReadInboxMessageId = 10L
        )
        assertEquals(2, rows.size)
        assertFalse(rows[0].isFirstUnread)
        assertTrue(rows[1].isFirstUnread)
        assertEquals(2, rows[1].albumMessages.size)
        assertEquals("Vacation album", rows[1].message.text)
    }

    @Test
    fun inboxFilterHonorsActiveTelegramFolder() {
        val c1 = ConversationItem(
            id = "tg_1",
            contactName = "Work Chat",
            avatarInitials = "WC",
            lastMessage = "Report",
            timestamp = "10:00",
            sortTimestampMillis = 1000L,
            unreadCount = 0,
            category = ConversationCategory.GROUPS,
            folderIds = listOf(2, 5)
        )
        val c2 = ConversationItem(
            id = "tg_2",
            contactName = "Friend",
            avatarInitials = "FR",
            lastMessage = "Hi",
            timestamp = "09:00",
            sortTimestampMillis = 900L,
            unreadCount = 1,
            category = ConversationCategory.PERSONAL,
            folderIds = listOf(3)
        )
        val filtered = filterAndSortConversations(
            conversations = listOf(c1, c2),
            selectedFilter = InboxFilter.ALL,
            searchQuery = "",
            activeFolderId = 5
        )
        assertEquals(listOf("tg_1"), filtered.map { it.id })
    }
}
