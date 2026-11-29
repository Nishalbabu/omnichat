package com.omnichat.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.omnichat.app.ui.inbox.InboxScreen
import com.omnichat.app.ui.screens.ArchivedChatsScreen
import com.omnichat.app.ui.screens.RemindersScreen
import com.omnichat.app.ui.screens.SavedMessagesScreen
import com.omnichat.app.ui.screens.SettingsScreen
import com.omnichat.app.ui.screens.TelegramConnectScreen
import com.omnichat.app.ui.screens.UnifiedSearchScreen
import com.omnichat.app.ui.theme.OmniChatTheme
import com.omnichat.app.ui.theme.springClickable

/**
 * Single entry Activity for OMNICHAT (Telegram TDLib Client).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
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
    const val TELEGRAM_CONNECT = "telegram_connect"

    fun chat(conversationId: String) = "chat/$conversationId"
}

private val PUSH_ROUTES = setOf(
    Routes.CHAT,
    Routes.UNIFIED_SEARCH,
    Routes.ARCHIVED,
    Routes.TELEGRAM_CONNECT
)

@Composable
fun OmniChatApp(
    viewModel: OmniChatViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val telegramState by viewModel.telegramState.collectAsState()
    val fileStates by viewModel.fileStates.collectAsState()
    val voicePlaybackState by viewModel.voicePlaybackState.collectAsState()
    val loadingHistoryChatIds by viewModel.loadingHistoryChatIds.collectAsState()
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

    OmniChatTheme(darkTheme = uiState.isDarkTheme) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    OmniBottomTabBar(
                        currentRoute = currentRoute,
                        totalUnread = uiState.totalUnread,
                        pendingReminders = uiState.reminders.count { !it.isCompleted },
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
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (showBottomBar) innerPadding else PaddingValues())
            ) {
                val pushSlideSpec = spring<IntOffset>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = {
                        if (targetState.destination.route in PUSH_ROUTES) {
                            slideInHorizontally(animationSpec = pushSlideSpec) { it } +
                                fadeIn(animationSpec = tween(180))
                        } else {
                            fadeIn(animationSpec = tween(190)) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(190))
                        }
                    },
                    exitTransition = {
                        if (targetState.destination.route in PUSH_ROUTES) {
                            slideOutHorizontally(animationSpec = pushSlideSpec) { -(it * 0.28f).toInt() } +
                                fadeOut(animationSpec = tween(220))
                        } else {
                            fadeOut(animationSpec = tween(150))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route in PUSH_ROUTES) {
                            slideInHorizontally(animationSpec = pushSlideSpec) { -(it * 0.28f).toInt() } +
                                fadeIn(animationSpec = tween(200))
                        } else {
                            fadeIn(animationSpec = tween(180))
                        }
                    },
                    popExitTransition = {
                        if (initialState.destination.route in PUSH_ROUTES) {
                            slideOutHorizontally(animationSpec = pushSlideSpec) { it } +
                                fadeOut(animationSpec = tween(200))
                        } else {
                            fadeOut(animationSpec = tween(150))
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
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onFilterSelected = viewModel::onFilterSelected,
                            onConversationClick = { conv ->
                                viewModel.onConversationOpened(conv.id)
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
                                viewModel.onConversationOpened(convId)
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
                                viewModel.onConversationOpened(convId)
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
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onOpenTelegramConnect = { navController.navigate(Routes.TELEGRAM_CONNECT) },
                            onSyncTelegramNow = viewModel::syncTelegramChats,
                            onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                            onEraseAllData = viewModel::clearAllLocalData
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
                                viewModel.onConversationOpened(convId)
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
                                viewModel.onConversationOpened(convId)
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
                        LaunchedEffect(conversationId) {
                            viewModel.onConversationOpened(conversationId)
                        }
                        DisposableEffect(conversationId) {
                            onDispose {
                                viewModel.onConversationClosed(conversationId)
                            }
                        }
                        val conversation = (uiState.conversations + uiState.archivedConversations)
                            .find { it.id == conversationId }
                        val messages by viewModel.observeMessages(conversationId)
                            .collectAsState(initial = emptyList())
                        val tdChatId = remember(conversationId) {
                            TelegramMapper.extractChatId(conversationId)
                        }
                        val isLoadingOlderHistory = tdChatId != null && loadingHistoryChatIds.contains(tdChatId)

                        ChatScreen(
                            conversation = conversation,
                            messages = messages,
                            savedMessageIds = uiState.savedMessageIds,
                            isDarkTheme = uiState.isDarkTheme,
                            isLoadingOlderHistory = isLoadingOlderHistory,
                            fileStates = fileStates,
                            voicePlaybackState = voicePlaybackState,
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
                }
            }
        }
    }
}

@Composable
private fun OmniBottomTabBar(
    currentRoute: String?,
    totalUnread: Int,
    pendingReminders: Int,
    onSelectTab: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(58.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OmniBottomTabItem(
                    label = "Chats",
                    icon = Icons.Rounded.Home,
                    selected = currentRoute == Routes.INBOX,
                    badgeCount = totalUnread,
                    onClick = { onSelectTab(Routes.INBOX) },
                    modifier = Modifier.weight(1f)
                )
                OmniBottomTabItem(
                    label = "Saved",
                    icon = Icons.Rounded.Star,
                    selected = currentRoute == Routes.SAVED,
                    badgeCount = 0,
                    onClick = { onSelectTab(Routes.SAVED) },
                    modifier = Modifier.weight(1f)
                )
                OmniBottomTabItem(
                    label = "Reminders",
                    icon = Icons.Rounded.DateRange,
                    selected = currentRoute == Routes.REMINDERS,
                    badgeCount = pendingReminders,
                    onClick = { onSelectTab(Routes.REMINDERS) },
                    modifier = Modifier.weight(1f)
                )
                OmniBottomTabItem(
                    label = "Settings",
                    icon = Icons.Rounded.Settings,
                    selected = currentRoute == Routes.SETTINGS,
                    badgeCount = 0,
                    onClick = { onSelectTab(Routes.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OmniBottomTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tabScale"
    )
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .springClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(23.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 9.dp, y = (-3).dp)
                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 11.sp
                    )
                }
            }
        }
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
