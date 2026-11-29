package com.omnichat.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.omnichat.app.integration.telegram.TelegramAuthStep
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.ui.OmniChatViewModel
import com.omnichat.app.ui.chat.ChatScreen
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.InboxScreen
import com.omnichat.app.ui.screens.ArchivedChatsScreen
import com.omnichat.app.ui.screens.CustomizeScreen
import com.omnichat.app.ui.screens.RemindersScreen
import com.omnichat.app.ui.screens.SavedMessagesScreen
import com.omnichat.app.ui.screens.SettingsScreen
import com.omnichat.app.ui.screens.TelegramConnectScreen
import com.omnichat.app.ui.screens.UnifiedSearchScreen
import com.omnichat.app.ui.theme.Ios18FloatingTabBar
import com.omnichat.app.ui.theme.IosTabDestination
import com.omnichat.app.ui.theme.OmniChatTheme

/**
 * Single entry Activity for Luma (Pure iOS 18-inspired Telegram TDLib Client).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LumaTimeFormatter.syncWithSystem(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            OmniChatApp()
        }
    }

    override fun onResume() {
        super.onResume()
        LumaTimeFormatter.syncWithSystem(this)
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
    const val TELEGRAM_CONNECT = "telegram_connect"
    const val CUSTOMIZE = "customize"

    fun chat(conversationId: String) = "chat/$conversationId"
}

private val PUSH_ROUTES = setOf(
    Routes.CHAT,
    Routes.UNIFIED_SEARCH,
    Routes.ARCHIVED,
    Routes.TELEGRAM_CONNECT,
    Routes.CUSTOMIZE
)

@Composable
fun OmniChatApp(
    viewModel: OmniChatViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val telegramState by viewModel.telegramState.collectAsState()
    val unifiedResults by viewModel.unifiedSearchResults.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val context = LocalContext.current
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
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    val startDestination = remember {
        if (viewModel.telegramState.value.hasCredentials) Routes.INBOX else Routes.TELEGRAM_CONNECT
    }
    var pendingSignInRedirect by remember {
        mutableStateOf(viewModel.telegramState.value.authStep !is TelegramAuthStep.Ready)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val needsSignIn = telegramState.authStep is TelegramAuthStep.CredentialsMissing ||
        telegramState.authStep is TelegramAuthStep.WaitPhoneNumber ||
        telegramState.authStep is TelegramAuthStep.WaitCode ||
        telegramState.authStep is TelegramAuthStep.WaitPassword

    LaunchedEffect(telegramState.authStep, currentRoute) {
        if (needsSignIn) {
            pendingSignInRedirect = true
            if (currentRoute != Routes.TELEGRAM_CONNECT) {
                navController.navigate(Routes.TELEGRAM_CONNECT) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } else if (telegramState.authStep is TelegramAuthStep.Ready) {
            if (currentRoute == Routes.TELEGRAM_CONNECT && pendingSignInRedirect) {
                pendingSignInRedirect = false
                navController.navigate(Routes.INBOX) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            } else if (currentRoute != Routes.TELEGRAM_CONNECT) {
                pendingSignInRedirect = false
            }
        }
    }

    val showBottomBar = currentRoute in setOf(Routes.INBOX, Routes.SAVED, Routes.REMINDERS, Routes.SETTINGS)
    val tabs = listOf(
        IosTabDestination(
            route = Routes.INBOX,
            label = "Chats",
            icon = Icons.Rounded.Home,
            badgeCount = uiState.totalUnread
        ),
        IosTabDestination(
            route = Routes.SAVED,
            label = "Saved",
            icon = Icons.Rounded.Star,
            badgeCount = 0
        ),
        IosTabDestination(
            route = Routes.REMINDERS,
            label = "Reminders",
            icon = Icons.Rounded.DateRange,
            badgeCount = uiState.reminders.count { !it.isCompleted }
        ),
        IosTabDestination(
            route = Routes.SETTINGS,
            label = "Settings",
            icon = Icons.Rounded.Settings,
            badgeCount = 0
        )
    )

    OmniChatTheme(
        darkTheme = uiState.customization.isDarkTheme,
        customization = uiState.customization
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (showBottomBar) 82.dp else 0.dp)
                )
            }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                val pushSlideSpec = spring<IntOffset>(
                    dampingRatio = 0.92f,
                    stiffness = Spring.StiffnessMediumLow
                )

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = {
                        if (targetState.destination.route in PUSH_ROUTES) {
                            slideInHorizontally(animationSpec = pushSlideSpec) { it } +
                                fadeIn(animationSpec = tween(160))
                        } else {
                            fadeIn(animationSpec = tween(180)) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(180))
                        }
                    },
                    exitTransition = {
                        if (targetState.destination.route in PUSH_ROUTES) {
                            slideOutHorizontally(animationSpec = pushSlideSpec) { -(it * 0.28f).toInt() } +
                                fadeOut(animationSpec = tween(210))
                        } else {
                            fadeOut(animationSpec = tween(140))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route in PUSH_ROUTES) {
                            slideInHorizontally(animationSpec = pushSlideSpec) { -(it * 0.28f).toInt() } +
                                fadeIn(animationSpec = tween(190))
                        } else {
                            fadeIn(animationSpec = tween(180))
                        }
                    },
                    popExitTransition = {
                        if (initialState.destination.route in PUSH_ROUTES) {
                            slideOutHorizontally(animationSpec = pushSlideSpec) { it } +
                                fadeOut(animationSpec = tween(190))
                        } else {
                            fadeOut(animationSpec = tween(140))
                        }
                    }
                ) {
                    composable(Routes.INBOX) {
                        InboxScreen(
                            conversations = uiState.conversations,
                            visibleConversations = uiState.visibleConversations,
                            filterCounts = uiState.filterCounts,
                            totalUnread = uiState.totalUnread,
                            searchQuery = uiState.searchQuery,
                            selectedFilter = uiState.selectedFilter,
                            connectionLabel = telegramState.connectionLabel,
                            isSyncing = telegramState.isBusy,
                            hasLoadedInitialData = uiState.hasLoadedInitialData,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onFilterSelected = viewModel::onFilterSelected,
                            onConversationClick = { conv ->
                                navController.navigate(Routes.chat(conv.id))
                            },
                            onTogglePin = viewModel::togglePin,
                            onUnifiedSearchClick = { navController.navigate(Routes.UNIFIED_SEARCH) },
                            onSyncClick = viewModel::syncTelegramChats,
                            onSettingsClick = { navController.navigate(Routes.SETTINGS) }
                        )
                    }

                    composable(Routes.SAVED) {
                        SavedMessagesScreen(
                            savedMessages = uiState.savedMessages,
                            onOpenConversation = { convId ->
                                navController.navigate(Routes.chat(convId))
                            },
                            onUnsave = viewModel::unsaveMessage
                        )
                    }

                    composable(Routes.REMINDERS) {
                        RemindersScreen(
                            reminders = uiState.reminders,
                            onToggleComplete = viewModel::toggleReminderCompleted,
                            onDeleteReminder = viewModel::deleteReminder,
                            onOpenConversation = { convId ->
                                navController.navigate(Routes.chat(convId))
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            isDarkTheme = uiState.isDarkTheme,
                            isKeystoreReady = uiState.isKeystoreReady,
                            telegramStatusLabel = telegramState.connectionLabel,
                            telegramAccountLabel = (telegramState.authStep as? TelegramAuthStep.Ready)?.accountLabel ?: "Not signed in",
                            archivedCount = uiState.archivedConversations.size,
                            customization = uiState.customization,
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onOpenCustomize = { navController.navigate(Routes.CUSTOMIZE) },
                            onOpenTelegramConnect = { navController.navigate(Routes.TELEGRAM_CONNECT) },
                            onSyncTelegramNow = viewModel::syncTelegramChats,
                            onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                            onEraseAllData = viewModel::clearAllLocalData
                        )
                    }

                    composable(Routes.CUSTOMIZE) {
                        CustomizeScreen(
                            customization = uiState.customization,
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onSelectAccent = viewModel::setAccent,
                            onSelectWallpaper = viewModel::setWallpaper,
                            onSelectBubbleStyle = viewModel::setBubbleStyle,
                            onSelectTextSize = viewModel::setTextSize,
                            onToggleCompactRows = viewModel::setCompactRows,
                            onToggleSwipeToReply = viewModel::setSwipeToReply,
                            onToggleGroupAvatars = viewModel::setShowGroupAvatars,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onToggleShowTimeInBubbles = viewModel::setShowTimeInBubbles,
                            onResetDefaults = viewModel::resetCustomization,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.TELEGRAM_CONNECT) {
                        TelegramConnectScreen(
                            telegramState = telegramState,
                            isOnboarding = telegramState.authStep !is TelegramAuthStep.Ready,
                            onSaveCredentials = viewModel::saveTelegramCredentialsAndConnect,
                            onSubmitPhone = viewModel::submitTelegramPhone,
                            onSubmitCode = viewModel::submitTelegramCode,
                            onSubmitPassword = viewModel::submitTelegramPassword,
                            onSyncChats = viewModel::syncTelegramChats,
                            onLogout = viewModel::logoutTelegram,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.UNIFIED_SEARCH) {
                        UnifiedSearchScreen(
                            results = unifiedResults,
                            onQueryChange = viewModel::runUnifiedSearch,
                            onResultClick = { convId ->
                                navController.navigate(Routes.chat(convId))
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ARCHIVED) {
                        ArchivedChatsScreen(
                            archivedConversations = uiState.archivedConversations,
                            onRestore = { convId -> viewModel.setArchived(convId, archived = false) },
                            onOpenConversation = { convId ->
                                navController.navigate(Routes.chat(convId))
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
                        val conversation = remember(
                            conversationId,
                            uiState.conversations,
                            uiState.archivedConversations
                        ) {
                            uiState.conversations.firstOrNull { it.id == conversationId }
                                ?: uiState.archivedConversations.firstOrNull { it.id == conversationId }
                        }
                        ChatRouteContent(
                            conversationId = conversationId,
                            conversation = conversation,
                            savedMessageIds = uiState.savedMessageIds,
                            isDarkTheme = uiState.isDarkTheme,
                            viewModel = viewModel,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Ios18FloatingTabBar(
                        tabs = tabs,
                        currentRoute = currentRoute,
                        onSelectTab = { route ->
                            if (route == Routes.INBOX) {
                                navController.navigate(Routes.INBOX) {
                                    popUpTo(Routes.INBOX) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(route) {
                                    popUpTo(Routes.INBOX)
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Isolated chat route scope so file download progress and 200ms voice playback ticks
 * recompose only the active thread without invalidating Inbox or Bottom Navigation.
 */
@Composable
private fun ChatRouteContent(
    conversationId: String,
    conversation: ConversationItem?,
    savedMessageIds: Set<String>,
    isDarkTheme: Boolean,
    viewModel: OmniChatViewModel,
    onBackClick: () -> Unit
) {
    LaunchedEffect(conversationId) {
        viewModel.onConversationOpened(conversationId)
    }
    DisposableEffect(conversationId) {
        onDispose {
            viewModel.onConversationClosed(conversationId)
        }
    }

    val isGroupChat = conversation?.category == ConversationCategory.GROUPS
    val displayRowsFlow = remember(conversationId, isGroupChat) {
        viewModel.observeChatDisplayRows(conversationId, isGroupChat)
    }
    val displayRows by displayRowsFlow.collectAsState(initial = emptyList())
    val fileStates by viewModel.fileStates.collectAsState()
    val voicePlaybackState by viewModel.voicePlaybackState.collectAsState()
    val loadingHistoryChatIds by viewModel.loadingHistoryChatIds.collectAsState()
    val tdChatId = remember(conversationId) {
        TelegramMapper.extractChatId(conversationId)
    }
    val isLoadingOlderHistory = tdChatId != null && loadingHistoryChatIds.contains(tdChatId)

    ChatScreen(
        conversation = conversation,
        messages = emptyList(),
        displayRows = displayRows,
        savedMessageIds = savedMessageIds,
        isDarkTheme = isDarkTheme,
        isLoadingOlderHistory = isLoadingOlderHistory,
        fileStates = fileStates,
        voicePlaybackState = voicePlaybackState,
        onBackClick = onBackClick,
        onTogglePin = { viewModel.togglePin(conversationId) },
        onToggleArchive = {
            conversation?.let {
                viewModel.setArchived(it.id, !it.isArchived)
                onBackClick()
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
        onSendMessage = { text, replyToId ->
            conversation?.let { viewModel.sendMessage(it, text, replyToId) }
        },
        onSendAttachment = { uri, isPhoto ->
            conversation?.let { viewModel.sendAttachment(it, uri, isPhoto) }
        },
        onRequestDownload = viewModel::requestHighPriorityDownload,
        onOpenDocumentOrVideo = viewModel::openDocumentOrVideo,
        onToggleVoiceOrAudio = viewModel::toggleVoiceOrAudio,
        onLoadOlderMessages = { oldest, forceRetry ->
            viewModel.loadOlderMessages(conversationId, oldest, forceRetry = forceRetry)
        },
        onRetryFailedMessage = { message ->
            viewModel.retryFailedMessage(message)
        }
    )
}
