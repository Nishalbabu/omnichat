package com.omnichat.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.omnichat.app.data.local.dao.MessageSearchHit
import com.omnichat.app.data.local.entity.SavedMessageEntity
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaFocusSpace
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.ui.chat.ReadingModeDialog
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.InboxFilter
import com.omnichat.app.ui.inbox.InboxScreen
import com.omnichat.app.ui.inbox.computeFilterCounts
import com.omnichat.app.ui.screens.NotificationsSettingsScreen
import com.omnichat.app.ui.screens.PrivacySettingsScreen
import com.omnichat.app.ui.screens.SavedMessagesScreen
import com.omnichat.app.ui.screens.SettingsScreen
import com.omnichat.app.ui.screens.UnifiedSearchScreen
import com.omnichat.app.ui.theme.OmniChatTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LumaUiSmokeInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun inboxScreen_rendersConversations_switchesFocusSpace_andOpensChat() {
        val sampleConversations = listOf(
            ConversationItem(
                id = "tg_1",
                contactName = "Alice Chen",
                avatarInitials = "AC",
                lastMessage = "Sent the design spec",
                timestamp = "10:30",
                sortTimestampMillis = 2_000L,
                unreadCount = 2,
                category = ConversationCategory.PERSONAL,
                isPinned = true
            ),
            ConversationItem(
                id = "tg_2",
                contactName = "Core Engineering",
                avatarInitials = "CE",
                lastMessage = "Build passed on CI",
                timestamp = "10:15",
                sortTimestampMillis = 1_000L,
                unreadCount = 0,
                category = ConversationCategory.GROUPS
            )
        )
        var selectedSpace = LumaFocusSpace.ALL
        var openedConversationId: String? = null

        composeRule.setContent {
            OmniChatTheme(darkTheme = true) {
                InboxScreen(
                    conversations = sampleConversations,
                    visibleConversations = sampleConversations,
                    filterCounts = computeFilterCounts(sampleConversations),
                    totalUnread = 2,
                    searchQuery = "",
                    selectedFilter = InboxFilter.ALL,
                    connectionLabel = "Telegram connected",
                    isSyncing = false,
                    onSearchQueryChange = {},
                    onFilterSelected = {},
                    onConversationClick = { openedConversationId = it.id },
                    onTogglePin = {},
                    activeSpace = selectedSpace,
                    onSelectSpace = { selectedSpace = it },
                    onUnifiedSearchClick = {},
                    onSyncClick = {},
                    onSettingsClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Chats").assertIsDisplayed()
        composeRule.onNodeWithText("Alice Chen").assertIsDisplayed()
        composeRule.onNodeWithText("Core Engineering").assertIsDisplayed()

        composeRule.onNodeWithText("Work").performClick()
        assertEquals(LumaFocusSpace.WORK, selectedSpace)

        composeRule.onNodeWithText("Alice Chen").performClick()
        assertEquals("tg_1", openedConversationId)
    }

    @Test
    fun savedMessagesScreen_filtersCollections_searchesNotes_andUpdatesMemory() {
        val savedItems = listOf(
            SavedMessageEntity(
                messageId = "m1",
                conversationId = "tg_1",
                contactName = "Maya",
                platformName = "TELEGRAM",
                messageText = "Architecture checklist due Friday",
                savedAtMillis = 2_000L,
                collectionName = "Work",
                tagsCsv = "release",
                note = "Final QA pass",
                isPinned = true
            ),
            SavedMessageEntity(
                messageId = "m2",
                conversationId = "tg_2",
                contactName = "Billing Bot",
                platformName = "TELEGRAM",
                messageText = "Annual cloud invoice paid",
                savedAtMillis = 1_000L,
                collectionName = "Finance",
                tagsCsv = "tax",
                note = "",
                isPinned = false
            )
        )
        var updatedMemoryId: String? = null

        composeRule.setContent {
            OmniChatTheme(darkTheme = false) {
                SavedMessagesScreen(
                    savedMessages = savedItems,
                    onOpenConversation = {},
                    onUnsave = {},
                    onUpdateMetadata = { id, _, _, _ -> updatedMemoryId = id },
                    onTogglePin = { _, _ -> },
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Message Memory").assertIsDisplayed()
        composeRule.onNodeWithText("Architecture checklist due Friday").assertIsDisplayed()
        composeRule.onNodeWithText("Annual cloud invoice paid").assertIsDisplayed()

        // Tap the Finance filter pill cleanly (m2 card has its own badge too, so target the chip at first node)
        composeRule.onAllNodesWithText("Finance").onFirst().performClick()
        composeRule.onNodeWithText("Annual cloud invoice paid").assertIsDisplayed()
        composeRule.onNodeWithText("Architecture checklist due Friday").assertDoesNotExist()

        // Return to All and filter by personal note keyword
        composeRule.onAllNodesWithText("All").onFirst().performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("QA pass")
        composeRule.onNodeWithText("Architecture checklist due Friday").assertIsDisplayed()
        composeRule.onNodeWithText("Annual cloud invoice paid").assertDoesNotExist()

        // Open Memory organizer dialog and save
        composeRule.onAllNodesWithText("Edit Note & Tags").onFirst().performClick()
        composeRule.onNodeWithText("Organize Memory").assertIsDisplayed()
        composeRule.onNodeWithText("Save").performClick()
        assertEquals("m1", updatedMemoryId)
    }

    @Test
    fun unifiedSearchScreen_appliesRecentQuery_andFiltersByMediaType() {
        val hits = listOf(
            MessageSearchHit("h1", "tg_1", "Alex", "TELEGRAM", "Plain invoice summary", "10:00", "INTEGRATION", "NONE"),
            MessageSearchHit("h2", "tg_1", "Alex", "TELEGRAM", "Photo invoice receipt", "10:01", "INTEGRATION", "PHOTO"),
            MessageSearchHit("h3", "tg_2", "Sam", "TELEGRAM", "Attached invoice PDF", "10:02", "INTEGRATION", "DOCUMENT"),
            MessageSearchHit("h4", "tg_3", "Lee", "TELEGRAM", "Check https://example.com/invoice", "10:03", "INTEGRATION", "NONE")
        )
        var latestQuery = ""

        composeRule.setContent {
            OmniChatTheme(darkTheme = true) {
                UnifiedSearchScreen(
                    results = hits,
                    recentQueries = listOf("invoice", "deploy"),
                    onQueryChange = { latestQuery = it },
                    onResultClick = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Recent Searches").assertIsDisplayed()
        composeRule.onNodeWithText("invoice").performClick()
        assertEquals("invoice", latestQuery)

        composeRule.onNodeWithText("Media (1)").performClick()
        composeRule.onNodeWithText("Photo invoice receipt").assertIsDisplayed()
        composeRule.onNodeWithText("Plain invoice summary").assertDoesNotExist()

        composeRule.onNodeWithText("Files (1)").performClick()
        composeRule.onNodeWithText("Attached invoice PDF").assertIsDisplayed()
        composeRule.onNodeWithText("Photo invoice receipt").assertDoesNotExist()

        composeRule.onNodeWithText("Links (1)").performClick()
        composeRule.onNodeWithText("Check https://example.com/invoice").assertIsDisplayed()
        composeRule.onNodeWithText("Attached invoice PDF").assertDoesNotExist()
    }

    @Test
    fun readingModeDialog_scalesFontSize_displaysWordStats_andCopiesText() {
        composeRule.setContent {
            OmniChatTheme(darkTheme = false) {
                ReadingModeDialog(
                    senderTitle = "Elena",
                    timestampLabel = "09:45",
                    text = "Luma reading mode keeps typography crisp",
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Elena").assertIsDisplayed()
        composeRule.onNodeWithText("09:45 · 6 words", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("18pt").assertIsDisplayed()

        composeRule.onNodeWithText("A+").performClick()
        composeRule.onNodeWithText("20pt").assertIsDisplayed()

        composeRule.onNodeWithText("A-").performClick()
        composeRule.onNodeWithText("18pt").assertIsDisplayed()

        composeRule.onNodeWithText("Copy").performClick()
        composeRule.onNodeWithText("Copied").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_displaysOrganizedSections_switchesThemeMode_andOpensPreferences() {
        var chosenMode: LumaThemeMode? = null
        var openedNotif = false

        composeRule.setContent {
            OmniChatTheme(darkTheme = true) {
                SettingsScreen(
                    isDarkTheme = true,
                    isKeystoreReady = true,
                    telegramStatusLabel = "Connected",
                    telegramAccountLabel = "@luma_user",
                    archivedCount = 3,
                    savedCount = 5,
                    activeRemindersCount = 2,
                    downloadsCount = 4,
                    customization = LumaCustomization(isDarkTheme = true),
                    onToggleDarkTheme = {},
                    onSelectThemeMode = { chosenMode = it },
                    onOpenNotifications = { openedNotif = true },
                    onOpenTelegramConnect = {},
                    onSyncTelegramNow = {},
                    onOpenArchived = {},
                    onEraseAllData = {}
                )
            }
        }

        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Saved Memories").assertIsDisplayed()
        composeRule.onNodeWithText("Customize Studio").assertIsDisplayed()

        composeRule.onNodeWithText("Light").performClick()
        assertEquals(LumaThemeMode.LIGHT, chosenMode)

        composeRule.onAllNodes(hasScrollAction())
            .onFirst()
            .performScrollToNode(hasText("Notifications & Sounds"))
        composeRule.onNodeWithText("Notifications & Sounds").performClick()
        assertTrue(openedNotif)
    }

    @Test
    fun notificationsAndPrivacySubScreens_renderCleanScheduleAndStealthControls() {
        composeRule.setContent {
            OmniChatTheme(darkTheme = true) {
                NotificationsSettingsScreen(
                    hasNotificationPermission = true,
                    customization = LumaCustomization(
                        inAppNotificationSound = true,
                        quietHoursEnabled = true
                    ),
                    onRequestNotificationPermission = {},
                    onToggleNotifyPersonal = {},
                    onToggleNotifyGroups = {},
                    onToggleNotifyChannels = {},
                    onToggleNotifyShowPreview = {},
                    onToggleNotifyMentionsOnly = {},
                    onToggleQuietHours = {},
                    onSelectQuietHoursRange = { _, _ -> },
                    onToggleDailyDigest = {},
                    onSelectDailyDigestHour = {},
                    onToggleBackgroundLiveSync = {},
                    onToggleInAppSound = {},
                    onSelectInAppTone = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Notifications & Sounds").assertIsDisplayed()
        composeRule.onNodeWithText("Luma Pop").assertIsDisplayed()
        composeRule.onNodeWithText("Silent").assertDoesNotExist()
        composeRule.onAllNodes(hasScrollAction())
            .onFirst()
            .performScrollToNode(hasText("Starts"))
        composeRule.onNodeWithText("Starts").assertIsDisplayed()
    }

    @Test
    fun privacySettingsScreen_avoidsDeveloperJargonLabels() {
        composeRule.setContent {
            OmniChatTheme(darkTheme = false) {
                PrivacySettingsScreen(
                    customization = LumaCustomization(isDarkTheme = false),
                    appLockEnabled = false,
                    onConfigureAppLock = {},
                    onSelectAutoLockTimeout = {},
                    onToggleFlagSecure = {},
                    onToggleGhostReadMode = {},
                    onToggleStripTrackingParams = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Privacy & Stealth").assertIsDisplayed()
        composeRule.onNodeWithText("Screen Capture Protection").assertIsDisplayed()
        composeRule.onNodeWithText("Clean Shared Links").assertIsDisplayed()
    }
}
