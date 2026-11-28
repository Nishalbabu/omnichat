package com.omnichat.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.omnichat.app.notifications.NotificationAccessHelper
import com.omnichat.app.ui.OmniChatViewModel
import com.omnichat.app.ui.chat.ChatScreen
import com.omnichat.app.ui.inbox.InboxScreen
import com.omnichat.app.ui.screens.ArchivedChatsScreen
import com.omnichat.app.ui.screens.NotificationAccessScreen
import com.omnichat.app.ui.screens.PlatformCapabilitiesScreen
import com.omnichat.app.ui.screens.RemindersScreen
import com.omnichat.app.ui.screens.SavedMessagesScreen
import com.omnichat.app.ui.screens.SettingsScreen
import com.omnichat.app.ui.screens.UnifiedSearchScreen
import com.omnichat.app.ui.theme.OmniChatTheme

/**
 * Single entry Activity for OMNICHAT.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            OmniChatApp()
        }
    }
}

private object Routes {
    const val INBOX = "inbox"
    const val SAVED = "saved"
    const val REMINDERS = "reminders"
    const val SETTINGS = "settings"
    const val CHAT = "chat/{conversationId}"
    const val UNIFIED_SEARCH = "unified_search"
    const val ARCHIVED = "archived"
    const val NOTIFICATION_ACCESS = "notification_access"
    const val CAPABILITIES = "capabilities"

    fun chat(conversationId: String) = "chat/$conversationId"
}

@Composable
fun OmniChatApp(
    viewModel: OmniChatViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val unifiedResults by viewModel.unifiedSearchResults.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationAccessEnabled by remember {
        mutableStateOf(NotificationAccessHelper.isNotificationAccessEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationAccessEnabled = NotificationAccessHelper.isNotificationAccessEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(uiState.isDarkTheme) {
        val activity = context as? ComponentActivity ?: return@LaunchedEffect
        val style = if (uiState.isDarkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(Routes.INBOX, Routes.SAVED, Routes.REMINDERS, Routes.SETTINGS)

    OmniChatTheme(darkTheme = uiState.isDarkTheme) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = currentRoute == Routes.INBOX,
                            onClick = {
                                navController.navigate(Routes.INBOX) {
                                    popUpTo(Routes.INBOX) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                            label = { Text("Inbox") }
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.SAVED,
                            onClick = {
                                navController.navigate(Routes.SAVED) {
                                    popUpTo(Routes.INBOX)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.Rounded.Star, contentDescription = null) },
                            label = { Text("Saved") }
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.REMINDERS,
                            onClick = {
                                navController.navigate(Routes.REMINDERS) {
                                    popUpTo(Routes.INBOX)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.Rounded.DateRange, contentDescription = null) },
                            label = { Text("Reminders") }
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.SETTINGS,
                            onClick = {
                                navController.navigate(Routes.SETTINGS) {
                                    popUpTo(Routes.INBOX)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            label = { Text("Settings") }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (showBottomBar) innerPadding else PaddingValues())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.INBOX
                ) {
                    composable(Routes.INBOX) {
                        InboxScreen(
                            conversations = uiState.conversations,
                            visibleConversations = uiState.visibleConversations,
                            filterCounts = uiState.filterCounts,
                            totalUnread = uiState.totalUnread,
                            searchQuery = uiState.searchQuery,
                            selectedFilter = uiState.selectedFilter,
                            selectedPlatform = uiState.selectedPlatform,
                            notificationAccessEnabled = notificationAccessEnabled,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onFilterSelected = viewModel::onFilterSelected,
                            onPlatformSelected = viewModel::onPlatformFilterSelected,
                            onConversationClick = { conv ->
                                viewModel.markConversationRead(conv.id)
                                navController.navigate(Routes.chat(conv.id))
                            },
                            onTogglePin = viewModel::togglePin,
                            onUnifiedSearchClick = { navController.navigate(Routes.UNIFIED_SEARCH) },
                            onNotificationsClick = { navController.navigate(Routes.NOTIFICATION_ACCESS) },
                            onSettingsClick = { navController.navigate(Routes.SETTINGS) }
                        )
                    }

                    composable(Routes.SAVED) {
                        SavedMessagesScreen(
                            savedMessages = uiState.savedMessages,
                            onOpenConversation = { convId -> navController.navigate(Routes.chat(convId)) },
                            onUnsave = viewModel::unsaveMessage
                        )
                    }

                    composable(Routes.REMINDERS) {
                        RemindersScreen(
                            reminders = uiState.reminders,
                            onToggleComplete = viewModel::toggleReminderCompleted,
                            onDeleteReminder = viewModel::deleteReminder,
                            onOpenConversation = { convId -> navController.navigate(Routes.chat(convId)) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            isDarkTheme = uiState.isDarkTheme,
                            isKeystoreReady = uiState.isKeystoreReady,
                            isNotificationAccessEnabled = notificationAccessEnabled,
                            archivedCount = uiState.archivedConversations.size,
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onOpenNotificationAccess = { navController.navigate(Routes.NOTIFICATION_ACCESS) },
                            onOpenCapabilities = { navController.navigate(Routes.CAPABILITIES) },
                            onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                            onClearNotifications = viewModel::clearNotificationHistory,
                            onRestoreSamples = viewModel::restoreSampleData,
                            onEraseAllData = viewModel::clearAllLocalData
                        )
                    }

                    composable(Routes.UNIFIED_SEARCH) {
                        UnifiedSearchScreen(
                            results = unifiedResults,
                            onQueryChange = viewModel::runUnifiedSearch,
                            onResultClick = { convId -> navController.navigate(Routes.chat(convId)) },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ARCHIVED) {
                        ArchivedChatsScreen(
                            archivedConversations = uiState.archivedConversations,
                            onRestore = { convId -> viewModel.setArchived(convId, archived = false) },
                            onOpenConversation = { convId -> navController.navigate(Routes.chat(convId)) },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.NOTIFICATION_ACCESS) {
                        NotificationAccessScreen(
                            isAccessEnabled = notificationAccessEnabled,
                            onOpenSystemSettings = {
                                NotificationAccessHelper.openNotificationListenerSettings(context)
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CAPABILITIES) {
                        PlatformCapabilitiesScreen(
                            accounts = uiState.platformAccounts,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
                        val conversation = (uiState.conversations + uiState.archivedConversations)
                            .find { it.id == conversationId }
                        val messages by viewModel.observeMessages(conversationId)
                            .collectAsState(initial = emptyList())
                        val canQuickReply = conversation?.notificationKey?.let {
                            uiState.quickReplyKeys.contains(it)
                        } ?: false

                        ChatScreen(
                            conversation = conversation,
                            messages = messages,
                            savedMessageIds = uiState.savedMessageIds,
                            canQuickReply = canQuickReply,
                            onBackClick = { navController.popBackStack() },
                            onTogglePin = { viewModel.togglePin(conversationId) },
                            onToggleArchive = {
                                conversation?.let {
                                    viewModel.setArchived(it.id, !it.isArchived)
                                    navController.popBackStack()
                                }
                            },
                            onToggleSaveMessage = { message ->
                                conversation?.let { viewModel.toggleSavedMessage(message, it) }
                            },
                            onScheduleReminder = { note, delayMinutes ->
                                conversation?.let {
                                    viewModel.scheduleReminder(it.id, it.contactName, note, delayMinutes)
                                }
                            },
                            onSendMessage = { text ->
                                conversation?.let { viewModel.sendMessage(it, text) }
                            }
                        )
                    }
                }
            }
        }
    }
}
