package com.omnichat.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.integration.telegram.TelegramAuthStep
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.notifications.LumaNotificationCenter
import com.omnichat.app.notifications.ReminderScheduler
import com.omnichat.app.ui.OmniChatViewModel
import com.omnichat.app.ui.chat.ChatScreen
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.ProfileAvatarPreviewDialog
import com.omnichat.app.ui.chat.SneakPeekDialog
import com.omnichat.app.ui.inbox.CatchUpBriefingDialog
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.InboxScreen
import com.omnichat.app.ui.inbox.NewChatSearchDialog
import com.omnichat.app.ui.inbox.StealthVaultDialog
import com.omnichat.app.ui.screens.ArchivedChatsScreen
import com.omnichat.app.ui.screens.CallsScreen
import com.omnichat.app.ui.screens.ContactsScreen
import com.omnichat.app.ui.screens.CustomizeScreen
import com.omnichat.app.ui.screens.DownloadsScreen
import com.omnichat.app.ui.screens.GroupsChannelsScreen
import com.omnichat.app.ui.screens.LumaAppLockOverlay
import com.omnichat.app.ui.screens.NotificationsSettingsScreen
import com.omnichat.app.ui.screens.PrivacySettingsScreen
import com.omnichat.app.ui.screens.StoryViewerDialog
import com.omnichat.app.ui.screens.PasscodeSetupDialog
import com.omnichat.app.ui.screens.ProfileScreen
import com.omnichat.app.ui.screens.RemindersScreen
import com.omnichat.app.ui.screens.SavedMessagesScreen
import com.omnichat.app.ui.screens.SettingsScreen
import com.omnichat.app.ui.screens.StorageSettingsScreen
import com.omnichat.app.ui.screens.TelegramConnectScreen
import com.omnichat.app.ui.screens.UnifiedSearchScreen
import com.omnichat.app.ui.theme.Ios18FloatingTabBar
import com.omnichat.app.ui.theme.IosTabDestination
import com.omnichat.app.ui.theme.LocalReducedMotion
import com.omnichat.app.ui.theme.LumaTabVectorGlyph
import com.omnichat.app.ui.theme.OmniChatTheme

/**
 * Single entry Activity for Luma (Pure iOS 18-inspired Telegram TDLib Client).
 */
class MainActivity : ComponentActivity() {
    private var deepLinkConversationId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LumaTimeFormatter.syncWithSystem(this)
        deepLinkConversationId = intent?.getStringExtra(LumaNotificationCenter.EXTRA_OPEN_CONVERSATION_ID)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            OmniChatApp(
                deepLinkConversationId = deepLinkConversationId,
                onDeepLinkHandled = { deepLinkConversationId = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(LumaNotificationCenter.EXTRA_OPEN_CONVERSATION_ID)?.let { convId ->
            deepLinkConversationId = convId
        }
    }

    override fun onResume() {
        super.onResume()
        LumaTimeFormatter.syncWithSystem(this)
    }
}

private object Routes {
    const val HOME = "home"
    const val INBOX = "inbox"
    const val GROUPS_CHANNELS = "groups_channels"
    const val DOWNLOADS = "downloads"
    const val PROFILE = "profile"
    const val SAVED = "saved"
    const val REMINDERS = "reminders"
    const val SETTINGS = "settings"
    const val CHAT = "chat/{conversationId}"
    const val UNIFIED_SEARCH = "unified_search"
    const val ARCHIVED = "archived"
    const val TELEGRAM_CONNECT = "telegram_connect"
    const val CUSTOMIZE = "customize"
    const val CONTACTS = "contacts"
    const val CALLS = "calls"
    const val SETTINGS_NOTIFICATIONS = "settings_notifications"
    const val SETTINGS_PRIVACY = "settings_privacy"
    const val SETTINGS_STORAGE = "settings_storage"

    fun chat(conversationId: String) = "chat/$conversationId"
}

private val PUSH_ROUTES = setOf(
    Routes.CHAT,
    Routes.UNIFIED_SEARCH,
    Routes.ARCHIVED,
    Routes.TELEGRAM_CONNECT,
    Routes.CUSTOMIZE,
    Routes.SAVED,
    Routes.REMINDERS,
    Routes.DOWNLOADS,
    Routes.PROFILE,
    Routes.CONTACTS,
    Routes.CALLS,
    Routes.SETTINGS_NOTIFICATIONS,
    Routes.SETTINGS_PRIVACY,
    Routes.SETTINGS_STORAGE
)

@Composable
fun OmniChatApp(
    viewModel: OmniChatViewModel = viewModel(),
    deepLinkConversationId: String? = null,
    onDeepLinkHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val telegramState by viewModel.telegramState.collectAsState()
    val unifiedResults by viewModel.unifiedSearchResults.collectAsState()
    val recentSearchQueries by viewModel.recentSearchQueries.collectAsState()
    val vipConversationIds by viewModel.vipConversationIds.collectAsState()
    val perChatWallpapers by viewModel.perChatWallpapers.collectAsState()
    val macros by viewModel.macros.collectAsState()
    val activeStoryChats by viewModel.activeStoryChats.collectAsState()
    val contactsList by viewModel.contactsList.collectAsState()
    val callHistory by viewModel.callHistory.collectAsState()
    val activeStorySlide by viewModel.activeStorySlide.collectAsState()
    val mutedByChatIdInbox by viewModel.mutedByChatId.collectAsState()
    var splitSelectedConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    val isTabletSplit = LocalConfiguration.current.screenWidthDp >= 600
    val statusBanner by viewModel.statusBanner.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val deviceDownloads by viewModel.deviceDownloads.collectAsState()
    val downloadableMedia by viewModel.downloadableMedia.collectAsState()
    val savedDownloadFileIds by viewModel.savedDownloadFileIds.collectAsState()
    val myTelegramProfile by viewModel.myTelegramProfile.collectAsState()
    val profileBusy by viewModel.profileBusy.collectAsState()
    val profileFeedback by viewModel.profileFeedback.collectAsState()
    val chatActionLabels by viewModel.chatActionLabels.collectAsState()
    val newChatResults by viewModel.newChatResults.collectAsState()
    val isSearchingNewChat by viewModel.isSearchingNewChat.collectAsState()
    var showNewChatDialog by remember { mutableStateOf(false) }
    val activeProfilePreview by viewModel.activeProfilePreview.collectAsState()
    val activeProfileDetails by viewModel.activeProfileDetails.collectAsState()
    val profileFileStates by viewModel.fileStates.collectAsState()
    val chatFolders by viewModel.chatFolders.collectAsState()
    val groupMembers by viewModel.groupMembers.collectAsState()
    val forumTopics by viewModel.forumTopics.collectAsState()
    val storageSummary by viewModel.storageSummary.collectAsState()
    val sneakPeekTarget by viewModel.sneakPeekConversation.collectAsState()
    val sneakPeekMessages by viewModel.sneakPeekMessages.collectAsState()
    val appLockEnabled by viewModel.appLockEnabled.collectAsState()
    val decoyPasscodeEnabled by viewModel.decoyPasscodeEnabled.collectAsState()
    val biometricUnlockEnabled by viewModel.biometricUnlockEnabled.collectAsState()
    val isDecoySession by viewModel.isDecoySession.collectAsState()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsState()
    val vaultConversations by viewModel.vaultConversations.collectAsState()
    val catchUpBriefing by viewModel.catchUpBriefing.collectAsState()
    var showPasscodeSetupDialog by remember { mutableStateOf(false) }
    var showVaultPinOverlay by remember { mutableStateOf(false) }
    var isAppUnlocked by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(appLockEnabled) {
        if (!appLockEnabled) {
            isAppUnlocked = false
        }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(ReminderScheduler.hasPostNotificationsPermission(context))
    }
    var promptedNotifPerm by remember { mutableStateOf(false) }
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || ReminderScheduler.hasPostNotificationsPermission(context)
    }

    val requestNotificationPerm: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(telegramState.authStep) {
        if (
            telegramState.authStep is TelegramAuthStep.Ready &&
            !hasNotificationPermission &&
            !promptedNotifPerm &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            promptedNotifPerm = true
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusBanner()
        }
    }

    val systemDark = isSystemInDarkTheme()
    val effectiveDarkTheme = when (uiState.customization.themeMode) {
        LumaThemeMode.SYSTEM -> systemDark
        LumaThemeMode.DARK -> true
        LumaThemeMode.LIGHT -> false
    }

    LaunchedEffect(effectiveDarkTheme) {
        val activity = context as? ComponentActivity ?: return@LaunchedEffect
        val style = if (effectiveDarkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    val startDestination = remember {
        if (viewModel.telegramState.value.hasCredentials) Routes.HOME else Routes.TELEGRAM_CONNECT
    }
    var pendingSignInRedirect by remember {
        mutableStateOf(viewModel.telegramState.value.authStep !is TelegramAuthStep.Ready)
    }
    var suppressNextPopTransition by remember { mutableStateOf(false) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(currentRoute) {
        if (suppressNextPopTransition && currentRoute != Routes.CHAT) {
            delay(80L)
            suppressNextPopTransition = false
        }
    }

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
                navController.navigate(Routes.HOME) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            } else if (currentRoute != Routes.TELEGRAM_CONNECT) {
                pendingSignInRedirect = false
            }
        }
    }

    val customization = uiState.customization
    val activeChatArgId = navBackStackEntry?.arguments?.getString("conversationId")
    val inVaultChat = currentRoute == Routes.CHAT && vaultConversations.any { it.id == activeChatArgId }
    val enforceSecure = customization.flagSecureEnabled || isVaultUnlocked || showVaultPinOverlay || inVaultChat

    DisposableEffect(enforceSecure) {
        val window = (context as? Activity)?.window
        if (enforceSecure) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {}
    }

    var lastBackgroundedAtMs by remember { mutableLongStateOf(0L) }
    val lifecycleOwner = context as? ComponentActivity
    DisposableEffect(lifecycleOwner, appLockEnabled, customization.autoLockTimeoutSecs) {
        val lifecycle = lifecycleOwner?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundedAtMs = System.currentTimeMillis()
                    viewModel.lockVault()
                    showVaultPinOverlay = false
                }
                Lifecycle.Event.ON_START -> {
                    val timeoutSecs = customization.autoLockTimeoutSecs
                    if (appLockEnabled && timeoutSecs > 0 && lastBackgroundedAtMs > 0L) {
                        val thresholdMs = if (timeoutSecs <= 1) 0L else timeoutSecs * 1000L
                        if (System.currentTimeMillis() - lastBackgroundedAtMs >= thresholdMs) {
                            isAppUnlocked = false
                            viewModel.setDecoySession(false)
                        }
                    }
                    lastBackgroundedAtMs = 0L
                }
                else -> Unit
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val tabs = remember(
        uiState.totalUnread,
        uiState.groupsAndChannelsUnread,
        customization.separateGroupsChannelsTab,
        customization.showDownloadsTab,
        customization.showProfileTab
    ) {
        buildList {
            add(
                IosTabDestination(
                    route = Routes.INBOX,
                    label = "Chats",
                    icon = Icons.Rounded.Home,
                    badgeCount = uiState.totalUnread,
                    customGlyph = LumaTabVectorGlyph.CHATS
                )
            )
            if (customization.separateGroupsChannelsTab) {
                add(
                    IosTabDestination(
                        route = Routes.GROUPS_CHANNELS,
                        label = "Groups",
                        icon = Icons.Rounded.Person,
                        badgeCount = uiState.groupsAndChannelsUnread,
                        customGlyph = LumaTabVectorGlyph.GROUPS_CHANNELS
                    )
                )
            }
            if (customization.showDownloadsTab) {
                add(
                    IosTabDestination(
                        route = Routes.DOWNLOADS,
                        label = "Downloads",
                        icon = Icons.Rounded.Info,
                        badgeCount = 0,
                        customGlyph = LumaTabVectorGlyph.DOWNLOADS
                    )
                )
            }
            if (customization.showProfileTab) {
                add(
                    IosTabDestination(
                        route = Routes.PROFILE,
                        label = "Profile",
                        icon = Icons.Rounded.Person,
                        badgeCount = 0,
                        customGlyph = LumaTabVectorGlyph.PROFILE
                    )
                )
            }
            add(
                IosTabDestination(
                    route = Routes.SETTINGS,
                    label = "Settings",
                    icon = Icons.Rounded.Settings,
                    badgeCount = 0
                )
            )
        }
    }
    var selectedTabRoute by rememberSaveable { mutableStateOf(Routes.INBOX) }
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
    val coroutineScope = rememberCoroutineScope()
    val showBottomBar = currentRoute == Routes.HOME

    LaunchedEffect(pagerState.currentPage, tabs) {
        tabs.getOrNull(pagerState.currentPage)?.route?.let { route ->
            selectedTabRoute = route
        }
    }

    LaunchedEffect(tabs.map { it.route }) {
        val desiredIdx = tabs.indexOfFirst { it.route == selectedTabRoute }.coerceAtLeast(0)
        if (desiredIdx != pagerState.currentPage && desiredIdx < tabs.size) {
            pagerState.scrollToPage(desiredIdx)
        }
    }

    LaunchedEffect(deepLinkConversationId, telegramState.authStep) {
        val targetId = deepLinkConversationId
        if (!targetId.isNullOrBlank() && telegramState.authStep is TelegramAuthStep.Ready) {
            suppressNextPopTransition = false
            navController.navigate(Routes.chat(targetId)) {
                launchSingleTop = true
            }
            onDeepLinkHandled()
        }
    }

    OmniChatTheme(
        darkTheme = effectiveDarkTheme,
        customization = uiState.customization
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(
                            bottom = when {
                                showBottomBar -> 84.dp
                                currentRoute == Routes.CHAT -> 72.dp
                                else -> 12.dp
                            }
                        )
                )
            }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                val reducedMotion = LocalReducedMotion.current
                val pushSlideSpec = spring<IntOffset>(
                    dampingRatio = 0.92f,
                    stiffness = Spring.StiffnessMediumLow
                )

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = {
                        when {
                            reducedMotion -> EnterTransition.None
                            targetState.destination.route in PUSH_ROUTES ->
                                slideInHorizontally(animationSpec = pushSlideSpec) { it } +
                                    fadeIn(animationSpec = tween(160))
                            else ->
                                fadeIn(animationSpec = tween(180)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(180))
                        }
                    },
                    exitTransition = {
                        when {
                            reducedMotion -> ExitTransition.None
                            targetState.destination.route in PUSH_ROUTES ->
                                slideOutHorizontally(animationSpec = pushSlideSpec) { -(it * 0.28f).toInt() } +
                                    fadeOut(animationSpec = tween(210))
                            else -> fadeOut(animationSpec = tween(140))
                        }
                    },
                    popEnterTransition = {
                        when {
                            reducedMotion || suppressNextPopTransition -> EnterTransition.None
                            initialState.destination.route in PUSH_ROUTES ->
                                slideInHorizontally(animationSpec = pushSlideSpec) { -(it * 0.28f).toInt() } +
                                    fadeIn(animationSpec = tween(190))
                            else -> fadeIn(animationSpec = tween(180))
                        }
                    },
                    popExitTransition = {
                        when {
                            reducedMotion || suppressNextPopTransition -> ExitTransition.None
                            initialState.destination.route in PUSH_ROUTES ->
                                slideOutHorizontally(animationSpec = pushSlideSpec) { it } +
                                    fadeOut(animationSpec = tween(190))
                            else -> fadeOut(animationSpec = tween(140))
                        }
                    }
                ) {
                    composable(Routes.HOME) {
                        BackHandler(enabled = pagerState.currentPage != 0) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    page = 0,
                                    animationSpec = spring(
                                        dampingRatio = 0.88f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }

                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (tabs.getOrNull(page)?.route) {
                                Routes.INBOX -> {
                                    val inboxPane: @Composable ((ConversationItem) -> Unit) -> Unit = { onOpen ->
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
                                            showCategoryFilters = !customization.separateGroupsChannelsTab,
                                            chatActionLabels = chatActionLabels,
                                            chatFolders = chatFolders,
                                            activeFolderId = uiState.activeFolderId,
                                            onFolderSelected = viewModel::onFolderSelected,
                                            isGhostMode = customization.ghostReadMode,
                                            onToggleGhostMode = { viewModel.setGhostReadMode(!customization.ghostReadMode) },
                                            onChatsTitleLongPress = if (!isDecoySession) {
                                                {
                                                    if (appLockEnabled) {
                                                        showVaultPinOverlay = true
                                                    } else {
                                                        viewModel.unlockVault()
                                                    }
                                                }
                                            } else null,
                                            onOpenCatchUpClick = viewModel::openCatchUpBriefing,
                                            onHideToVault = if (!isDecoySession) {
                                                { conv -> viewModel.setHiddenVault(conv.id, true) }
                                            } else null,
                                            onSearchQueryChange = viewModel::onSearchQueryChange,
                                            onFilterSelected = viewModel::onFilterSelected,
                                            onConversationClick = onOpen,
                                            onAvatarClick = if (customization.highQualityProfilePreview) {
                                                { conv -> viewModel.openProfilePreview(conv) }
                                            } else null,
                                            onTogglePin = viewModel::togglePin,
                                            onMarkRead = viewModel::markConversationRead,
                                            onMarkUnread = viewModel::markConversationUnread,
                                            mutedByChatId = mutedByChatIdInbox,
                                            vipConversationIds = vipConversationIds,
                                            activeSpace = customization.activeSpace,
                                            activeStoryChats = activeStoryChats,
                                            onStoryClick = { story -> viewModel.openStory(story) },
                                            onOpenContactsClick = {
                                                suppressNextPopTransition = false
                                                navController.navigate(Routes.CONTACTS)
                                            },
                                            onOpenCallsClick = {
                                                suppressNextPopTransition = false
                                                navController.navigate(Routes.CALLS)
                                            },
                                            leftSwipeAction = customization.leftSwipeAction,
                                            rightSwipeAction = customization.rightSwipeAction,
                                            onSelectSpace = viewModel::setActiveSpace,
                                            onToggleVip = viewModel::toggleVipConversation,
                                            onToggleChatMuted = viewModel::toggleChatMuted,
                                            onBatchPin = viewModel::batchSetPinned,
                                            onBatchArchive = viewModel::batchSetArchived,
                                            onBatchMarkRead = viewModel::batchSetReadState,
                                            onBatchHideToVault = if (!isDecoySession) {
                                                { ids -> viewModel.batchHideToVault(ids, true) }
                                            } else null,
                                            onSneakPeekClick = viewModel::openSneakPeek,
                                            onArchiveConversation = viewModel::setArchived,
                                            onNewChatClick = if (telegramState.authStep is TelegramAuthStep.Ready) {
                                                { showNewChatDialog = true }
                                            } else null,
                                            onUnifiedSearchClick = {
                                                suppressNextPopTransition = false
                                                navController.navigate(Routes.UNIFIED_SEARCH)
                                            },
                                            onSyncClick = viewModel::syncTelegramChats,
                                            onSettingsClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        page = tabs.lastIndex,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.88f,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    )
                                                }
                                            }
                                        )
                                    }
                                    if (isTabletSplit) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.weight(0.42f)) {
                                                inboxPane { conv -> splitSelectedConversationId = conv.id }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(0.6.dp)
                                                    .fillMaxHeight()
                                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                            )
                                            Box(
                                                modifier = Modifier.weight(0.58f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val splitCid = splitSelectedConversationId
                                                val splitConv = remember(
                                                    splitCid,
                                                    uiState.conversations,
                                                    uiState.groupsAndChannelsConversations
                                                ) {
                                                    if (splitCid == null) null
                                                    else uiState.conversations.firstOrNull { it.id == splitCid }
                                                        ?: uiState.groupsAndChannelsConversations.firstOrNull { it.id == splitCid }
                                                }
                                                if (splitCid != null && splitConv != null) {
                                                    ChatRouteContent(
                                                        conversationId = splitCid,
                                                        conversation = splitConv,
                                                        allForwardTargets = remember(uiState.conversations, uiState.groupsAndChannelsConversations) {
                                                            (uiState.conversations + uiState.groupsAndChannelsConversations)
                                                                .distinctBy { it.id }
                                                                .filter { it.id != splitCid }
                                                        },
                                                        savedMessageIds = uiState.savedMessageIds,
                                                        isDarkTheme = effectiveDarkTheme,
                                                        highQualityProfilePreview = customization.highQualityProfilePreview,
                                                        viewModel = viewModel,
                                                        onBackClick = { splitSelectedConversationId = null },
                                                        onInteractiveBackClick = { splitSelectedConversationId = null }
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Select a chat to start messaging",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        inboxPane { conv ->
                                            suppressNextPopTransition = false
                                            navController.navigate(Routes.chat(conv.id))
                                        }
                                    }
                                }
                                Routes.GROUPS_CHANNELS -> GroupsChannelsScreen(
                                    conversations = uiState.groupsAndChannelsConversations,
                                    onConversationClick = { conv ->
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.chat(conv.id))
                                    },
                                    onAvatarClick = { conv ->
                                        if (customization.highQualityProfilePreview) {
                                            viewModel.openProfilePreview(conv)
                                        } else {
                                            suppressNextPopTransition = false
                                            navController.navigate(Routes.chat(conv.id))
                                        }
                                    },
                                    onTogglePin = viewModel::togglePin
                                )
                                Routes.DOWNLOADS -> DownloadsScreen(
                                    files = deviceDownloads,
                                    availableMedia = downloadableMedia,
                                    fileStates = profileFileStates,
                                    savedDownloadFileIds = savedDownloadFileIds,
                                    onRefresh = viewModel::refreshDeviceDownloads,
                                    onOpenFile = viewModel::openDeviceDownload,
                                    onDeleteFile = viewModel::deleteDeviceDownloadFile,
                                    onDownloadAvailableHit = viewModel::downloadMediaHit,
                                    onCancelDownload = viewModel::cancelMediaDownload
                                )
                                Routes.PROFILE -> ProfileScreen(
                                    telegramState = telegramState,
                                    myProfile = myTelegramProfile,
                                    syncedChatCount = uiState.conversations.size,
                                    savedDownloadsCount = deviceDownloads.size,
                                    savedMessagesCount = uiState.savedMessages.size,
                                    profileBusy = profileBusy,
                                    profileFeedback = profileFeedback,
                                    onRefreshProfile = viewModel::refreshMyProfile,
                                    onUpdatePhoto = viewModel::updateMyProfilePhoto,
                                    onUpdateName = viewModel::updateMyProfileName,
                                    onUpdateBio = viewModel::updateMyProfileBio,
                                    onUpdateUsername = viewModel::updateMyProfileUsername,
                                    onUpdateBirthdate = viewModel::updateMyProfileBirthdate,
                                    onOpenSavedMessages = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.SAVED)
                                    },
                                    onOpenDownloads = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.DOWNLOADS)
                                    },
                                    onOpenTelegramAuth = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.TELEGRAM_CONNECT)
                                    },
                                    onDismissFeedback = viewModel::clearProfileFeedback,
                                    onOpenChats = {
                                        val inboxIdx = tabs.indexOfFirst { it.route == Routes.INBOX }
                                        if (inboxIdx >= 0) {
                                            coroutineScope.launch { pagerState.animateScrollToPage(inboxIdx) }
                                        }
                                    }
                                )
                                Routes.SAVED -> SavedMessagesScreen(
                                    savedMessages = uiState.savedMessages,
                                    onOpenConversation = { convId ->
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.chat(convId))
                                    },
                                    onUnsave = viewModel::unsaveMessage,
                                    onUpdateMetadata = viewModel::updateSavedMemoryMetadata,
                                    onTogglePin = viewModel::toggleSavedPin
                                )
                                Routes.REMINDERS -> RemindersScreen(
                                    reminders = uiState.reminders,
                                    onToggleComplete = viewModel::toggleReminderCompleted,
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onOpenConversation = { convId ->
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.chat(convId))
                                    }
                                )
                                else -> SettingsScreen(
                                    isDarkTheme = effectiveDarkTheme,
                                    isKeystoreReady = uiState.isKeystoreReady,
                                    telegramStatusLabel = telegramState.connectionLabel,
                                    telegramAccountLabel = (telegramState.authStep as? TelegramAuthStep.Ready)?.accountLabel ?: "Not signed in",
                                    archivedCount = uiState.archivedConversations.size,
                                    savedCount = uiState.savedMessages.size,
                                    activeRemindersCount = uiState.reminders.count { !it.isCompleted },
                                    downloadsCount = deviceDownloads.size,
                                    hasNotificationPermission = hasNotificationPermission,
                                    customization = uiState.customization,
                                    accountDisplayName = myTelegramProfile?.fullName,
                                    accountAvatarPath = myTelegramProfile?.let { prof ->
                                        prof.smallPhotoFileId.takeIf { it > 0 }?.let { fid ->
                                            profileFileStates[fid]?.takeIf { it.isCompleted }?.localPath
                                        } ?: prof.smallPhotoLocalPath
                                    },
                                    onToggleDarkTheme = viewModel::setDarkTheme,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onOpenCustomize = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.CUSTOMIZE)
                                    },
                                    onOpenNotifications = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.SETTINGS_NOTIFICATIONS)
                                    },
                                    onOpenPrivacy = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.SETTINGS_PRIVACY)
                                    },
                                    onOpenStorage = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.SETTINGS_STORAGE)
                                    },
                                    onOpenSavedMessages = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.SAVED)
                                    },
                                    onOpenReminders = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.REMINDERS)
                                    },
                                    onOpenDownloads = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.DOWNLOADS)
                                    },
                                    onRequestNotificationPermission = requestNotificationPerm,
                                    onOpenTelegramConnect = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.TELEGRAM_CONNECT)
                                    },
                                    onOpenProfile = {
                                        val profileTabIdx = tabs.indexOfFirst { it.route == Routes.PROFILE }
                                        if (profileTabIdx >= 0) {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(profileTabIdx)
                                            }
                                        } else {
                                            suppressNextPopTransition = false
                                            navController.navigate(Routes.PROFILE)
                                        }
                                    },
                                    onSyncTelegramNow = viewModel::syncTelegramChats,
                                    onOpenArchived = {
                                        suppressNextPopTransition = false
                                        navController.navigate(Routes.ARCHIVED)
                                    },
                                    appLockEnabled = appLockEnabled,
                                    storageSummary = storageSummary,
                                    onRefreshStorage = viewModel::refreshStorageSummary,
                                    onEraseAllData = viewModel::clearAllLocalData
                                )
                            }
                        }
                    }

                    composable(Routes.SAVED) {
                        SavedMessagesScreen(
                            savedMessages = uiState.savedMessages,
                            onOpenConversation = { convId ->
                                suppressNextPopTransition = false
                                navController.navigate(Routes.chat(convId))
                            },
                            onUnsave = viewModel::unsaveMessage,
                            onUpdateMetadata = viewModel::updateSavedMemoryMetadata,
                            onTogglePin = viewModel::toggleSavedPin,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.REMINDERS) {
                        RemindersScreen(
                            reminders = uiState.reminders,
                            onToggleComplete = viewModel::toggleReminderCompleted,
                            onDeleteReminder = viewModel::deleteReminder,
                            onOpenConversation = { convId ->
                                suppressNextPopTransition = false
                                navController.navigate(Routes.chat(convId))
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.DOWNLOADS) {
                        DownloadsScreen(
                            files = deviceDownloads,
                            availableMedia = downloadableMedia,
                            fileStates = profileFileStates,
                            savedDownloadFileIds = savedDownloadFileIds,
                            onRefresh = viewModel::refreshDeviceDownloads,
                            onOpenFile = viewModel::openDeviceDownload,
                            onDeleteFile = viewModel::deleteDeviceDownloadFile,
                            onDownloadAvailableHit = viewModel::downloadMediaHit,
                            onCancelDownload = viewModel::cancelMediaDownload,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            telegramState = telegramState,
                            myProfile = myTelegramProfile,
                            syncedChatCount = uiState.conversations.size,
                            savedDownloadsCount = deviceDownloads.size,
                            savedMessagesCount = uiState.savedMessages.size,
                            profileBusy = profileBusy,
                            profileFeedback = profileFeedback,
                            onRefreshProfile = viewModel::refreshMyProfile,
                            onUpdatePhoto = viewModel::updateMyProfilePhoto,
                            onUpdateName = viewModel::updateMyProfileName,
                            onUpdateBio = viewModel::updateMyProfileBio,
                            onUpdateUsername = viewModel::updateMyProfileUsername,
                            onUpdateBirthdate = viewModel::updateMyProfileBirthdate,
                            onOpenSavedMessages = {
                                suppressNextPopTransition = false
                                navController.navigate(Routes.SAVED)
                            },
                            onOpenDownloads = {
                                suppressNextPopTransition = false
                                navController.navigate(Routes.DOWNLOADS)
                            },
                            onOpenTelegramAuth = {
                                suppressNextPopTransition = false
                                navController.navigate(Routes.TELEGRAM_CONNECT)
                            },
                            onDismissFeedback = viewModel::clearProfileFeedback,
                            onOpenChats = {
                                navController.popBackStack(Routes.HOME, inclusive = false)
                                val inboxIdx = tabs.indexOfFirst { it.route == Routes.INBOX }
                                if (inboxIdx >= 0) {
                                    coroutineScope.launch { pagerState.scrollToPage(inboxIdx) }
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS_NOTIFICATIONS) {
                        NotificationsSettingsScreen(
                            hasNotificationPermission = hasNotificationPermission,
                            customization = uiState.customization,
                            onRequestNotificationPermission = requestNotificationPerm,
                            onToggleNotifyPersonal = viewModel::setNotifyPersonal,
                            onToggleNotifyGroups = viewModel::setNotifyGroups,
                            onToggleNotifyChannels = viewModel::setNotifyChannels,
                            onToggleNotifyShowPreview = viewModel::setNotifyShowPreview,
                            onToggleNotifyMentionsOnly = viewModel::setNotifyMentionsOnlyForGroups,
                            onToggleQuietHours = viewModel::setQuietHoursEnabled,
                            onSelectQuietHoursRange = viewModel::setQuietHoursRange,
                            onToggleDailyDigest = viewModel::setDailyDigestEnabled,
                            onSelectDailyDigestHour = viewModel::setDailyDigestHour,
                            onToggleBackgroundLiveSync = viewModel::setBackgroundLiveSyncEnabled,
                            onToggleInAppSound = viewModel::setInAppNotificationSound,
                            onSelectInAppTone = viewModel::setInAppTone,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS_PRIVACY) {
                        PrivacySettingsScreen(
                            customization = uiState.customization,
                            appLockEnabled = appLockEnabled,
                            onConfigureAppLock = { showPasscodeSetupDialog = true },
                            onSelectAutoLockTimeout = viewModel::setAutoLockTimeoutSecs,
                            onToggleFlagSecure = viewModel::setFlagSecureEnabled,
                            onToggleGhostReadMode = viewModel::setGhostReadMode,
                            onToggleStripTrackingParams = viewModel::setStripTrackingParams,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS_STORAGE) {
                        StorageSettingsScreen(
                            customization = uiState.customization,
                            storageSummary = storageSummary,
                            downloadsCount = deviceDownloads.size,
                            onToggleDataSaverMode = viewModel::setDataSaverMode,
                            onToggleDirectDownloadStorage = viewModel::setSaveDownloadsDirectToStorage,
                            onOpenDownloads = {
                                suppressNextPopTransition = false
                                navController.navigate(Routes.DOWNLOADS)
                            },
                            onRefreshStorage = viewModel::refreshStorageSummary,
                            onOptimizeStorage = viewModel::optimizeTdlibStorage,
                            onEraseAllData = viewModel::clearAllLocalData,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CUSTOMIZE) {
                        CustomizeScreen(
                            customization = uiState.customization,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSelectThemePreset = viewModel::setThemePreset,
                            onSelectAccent = viewModel::setAccent,
                            onSelectWallpaper = viewModel::setWallpaper,
                            onSelectFontFamily = viewModel::setFontFamily,
                            onSelectAvatarShape = viewModel::setAvatarShape,
                            onSelectBubbleStyle = viewModel::setBubbleStyle,
                            onSelectBubbleFill = viewModel::setBubbleFill,
                            onSelectTimestampStyle = viewModel::setTimestampStyle,
                            onSelectChatHeaderStyle = viewModel::setChatHeaderStyle,
                            onSelectTabBarStyle = viewModel::setTabBarStyle,
                            onSelectTextSize = viewModel::setTextSize,
                            onSelectUiDensity = viewModel::setUiDensity,
                            onSelectCornerStyle = viewModel::setCornerStyle,
                            onToggleReducedMotion = viewModel::setReducedMotion,
                            onToggleSwipeToReply = viewModel::setSwipeToReply,
                            onToggleGroupAvatars = viewModel::setShowGroupAvatars,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onToggleSeparateGroupsTab = viewModel::setSeparateGroupsChannelsTab,
                            onToggleShowDownloadsTab = viewModel::setShowDownloadsTab,
                            onToggleShowProfileTab = viewModel::setShowProfileTab,
                            onToggleHideUnstartedChats = viewModel::setHideUnstartedChats,
                            onToggleHighQualityProfilePreview = viewModel::setHighQualityProfilePreview,
                            onToggleQuickReplyBar = viewModel::setQuickReplyBarEnabled,
                            macros = macros,
                            onSelectSwipeActions = viewModel::setSwipeActions,
                            onUpsertMacro = viewModel::upsertMacro,
                            onDeleteMacro = viewModel::deleteMacro,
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
                            recentQueries = recentSearchQueries,
                            onQueryChange = viewModel::runUnifiedSearch,
                            onSubmitQuery = viewModel::recordSearchQuery,
                            onClearRecentQueries = viewModel::clearRecentSearchQueries,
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

                    composable(Routes.CONTACTS) {
                        ContactsScreen(
                            contacts = contactsList,
                            onRefresh = viewModel::refreshContactsAndCalls,
                            onContactClick = { contact ->
                                viewModel.openContactChat(contact) { convId ->
                                    suppressNextPopTransition = false
                                    navController.navigate(Routes.chat(convId))
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CALLS) {
                        CallsScreen(
                            calls = callHistory,
                            onRefresh = viewModel::refreshContactsAndCalls,
                            onOpenConversation = { convId ->
                                suppressNextPopTransition = false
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
                            uiState.groupsAndChannelsConversations,
                            uiState.archivedConversations,
                            vaultConversations,
                            isDecoySession
                        ) {
                            uiState.conversations.firstOrNull { it.id == conversationId }
                                ?: uiState.groupsAndChannelsConversations.firstOrNull { it.id == conversationId }
                                ?: uiState.archivedConversations.firstOrNull { it.id == conversationId }
                                ?: if (!isDecoySession) vaultConversations.firstOrNull { it.id == conversationId } else null
                        }
                        ChatRouteContent(
                            conversationId = conversationId,
                            conversation = conversation,
                            allForwardTargets = remember(uiState.conversations, uiState.groupsAndChannelsConversations) {
                                (uiState.conversations + uiState.groupsAndChannelsConversations)
                                    .distinctBy { it.id }
                                    .filter { it.id != conversationId }
                            },
                            savedMessageIds = uiState.savedMessageIds,
                            isDarkTheme = effectiveDarkTheme,
                            highQualityProfilePreview = uiState.customization.highQualityProfilePreview,
                            viewModel = viewModel,
                            onBackClick = {
                                suppressNextPopTransition = false
                                navController.popBackStack()
                            },
                            onInteractiveBackClick = {
                                suppressNextPopTransition = true
                                navController.popBackStack()
                            }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    val activeTabRoute = tabs.getOrNull(pagerState.currentPage)?.route ?: Routes.INBOX
                    val pageFraction = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (tabs.size - 1).toFloat())
                    Ios18FloatingTabBar(
                        tabs = tabs,
                        currentRoute = activeTabRoute,
                        selectedFraction = pageFraction,
                        onSelectTab = { route ->
                            val targetPage = tabs.indexOfFirst { it.route == route }
                            if (targetPage >= 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = targetPage,
                                        animationSpec = spring(
                                            dampingRatio = 0.86f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        }
                    )
                }
            }

            activeProfilePreview?.let { previewTarget ->
                val sharedMessages by remember(previewTarget.id) {
                    viewModel.observeConversationMessages(previewTarget.id)
                }.collectAsState(initial = emptyList())
                ProfileAvatarPreviewDialog(
                    conversation = previewTarget,
                    profileDetails = activeProfileDetails,
                    fileStates = profileFileStates,
                    sharedMessages = sharedMessages,
                    groupMembers = groupMembers,
                    forumTopics = forumTopics,
                    onJoinOrLeave = { viewModel.joinOrLeaveChat(activeProfileDetails) },
                    onDismiss = viewModel::closeProfilePreview,
                    onCallClick = { isVideo ->
                        viewModel.startTelegramCall(activeProfileDetails, isVideo)
                    },
                    onToggleMute = viewModel::toggleProfileChatMuted,
                    onOpenSharedItem = { sharedMsg ->
                        viewModel.closeProfilePreview()
                        viewModel.openDocumentOrVideo(sharedMsg)
                    },
                    onOpenChat = if (currentRoute != Routes.CHAT) {
                        {
                            suppressNextPopTransition = false
                            navController.navigate(Routes.chat(previewTarget.id))
                        }
                    } else null
                )
            }

            sneakPeekTarget?.let { peekConv ->
                SneakPeekDialog(
                    conversation = peekConv,
                    messages = sneakPeekMessages,
                    onDismiss = viewModel::closeSneakPeek,
                    onOpenChat = {
                        viewModel.closeSneakPeek()
                        suppressNextPopTransition = false
                        navController.navigate(Routes.chat(peekConv.id))
                    }
                )
            }

            if (showNewChatDialog) {
                NewChatSearchDialog(
                    results = newChatResults,
                    isSearching = isSearchingNewChat,
                    onQueryChange = viewModel::searchContactsAndPublicChats,
                    onSelectResult = { selected ->
                        showNewChatDialog = false
                        viewModel.openNewChatResult(selected) { convId ->
                            suppressNextPopTransition = false
                            navController.navigate(Routes.chat(convId))
                        }
                    },
                    onDismiss = { showNewChatDialog = false }
                )
            }

            catchUpBriefing?.let { briefing ->
                CatchUpBriefingDialog(
                    briefing = briefing,
                    onDismiss = viewModel::closeCatchUpBriefing,
                    onOpenConversation = { conv ->
                        viewModel.closeCatchUpBriefing()
                        suppressNextPopTransition = false
                        navController.navigate(Routes.chat(conv.id))
                    },
                    onMarkAllCaughtUp = viewModel::markCatchUpAllRead
                )
            }

            activeStorySlide?.let { slide ->
                StoryViewerDialog(
                    slide = slide,
                    fileStates = profileFileStates,
                    onOpenChat = { chatId ->
                        viewModel.closeStoryViewer()
                        suppressNextPopTransition = false
                        navController.navigate(Routes.chat(TelegramMapper.conversationIdFor(chatId)))
                    },
                    onDismiss = viewModel::closeStoryViewer
                )
            }

            if (isVaultUnlocked && !isDecoySession) {
                StealthVaultDialog(
                    vaultConversations = vaultConversations,
                    onOpenConversation = { conv ->
                        viewModel.lockVault()
                        suppressNextPopTransition = false
                        navController.navigate(Routes.chat(conv.id))
                    },
                    onRestoreFromVault = { conv ->
                        viewModel.setHiddenVault(conv.id, false)
                    },
                    onLockAndClose = viewModel::lockVault
                )
            }

            if (showVaultPinOverlay && !isDecoySession) {
                BackHandler { showVaultPinOverlay = false }
                LumaAppLockOverlay(
                    title = "Unlock Stealth Vault",
                    allowDecoyPin = false,
                    biometricEnabled = biometricUnlockEnabled,
                    onVerifyPin = viewModel::verifyPasscode,
                    onVerifyOutcome = viewModel::verifyPasscodeWithMode,
                    onUnlocked = {
                        showVaultPinOverlay = false
                        viewModel.unlockVault()
                    },
                    onUnlockedWithMode = { isDecoy ->
                        if (!isDecoy) {
                            showVaultPinOverlay = false
                            viewModel.unlockVault()
                        }
                    }
                )
            }

            if (showPasscodeSetupDialog) {
                PasscodeSetupDialog(
                    hasPasscode = appLockEnabled,
                    hasDecoyPasscode = decoyPasscodeEnabled,
                    biometricEnabled = biometricUnlockEnabled,
                    onSavePin = { pin ->
                        viewModel.setPasscode(pin)
                        isAppUnlocked = true
                    },
                    onSaveDecoyPin = viewModel::setDecoyPasscode,
                    onClearDecoyPin = viewModel::clearDecoyPasscode,
                    onToggleBiometric = viewModel::setBiometricUnlockEnabled,
                    onDisableLock = {
                        viewModel.disablePasscode()
                        isAppUnlocked = false
                        showPasscodeSetupDialog = false
                    },
                    onDismiss = { showPasscodeSetupDialog = false }
                )
            }

            if (appLockEnabled && !isAppUnlocked) {
                LumaAppLockOverlay(
                    biometricEnabled = biometricUnlockEnabled,
                    onVerifyPin = viewModel::verifyPasscode,
                    onVerifyOutcome = viewModel::verifyPasscodeWithMode,
                    onUnlocked = {
                        viewModel.setDecoySession(false)
                        isAppUnlocked = true
                    },
                    onUnlockedWithMode = { isDecoy ->
                        viewModel.setDecoySession(isDecoy)
                        isAppUnlocked = true
                    }
                )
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
    allForwardTargets: List<ConversationItem> = emptyList(),
    savedMessageIds: Set<String>,
    isDarkTheme: Boolean,
    highQualityProfilePreview: Boolean,
    viewModel: OmniChatViewModel,
    onBackClick: () -> Unit,
    onInteractiveBackClick: () -> Unit
) {
    LaunchedEffect(conversationId) {
        viewModel.onConversationOpened(conversationId)
        viewModel.clearInChatSearch()
    }
    DisposableEffect(conversationId) {
        onDispose {
            viewModel.onConversationClosed(conversationId)
            viewModel.clearInChatSearch()
        }
    }

    val isGroupChat = conversation?.category == ConversationCategory.GROUPS
    val lastReadInboxMessageId = conversation?.lastReadInboxMessageId ?: 0L
    val displayRowsFlow = remember(conversationId, isGroupChat, lastReadInboxMessageId) {
        viewModel.observeChatDisplayRows(conversationId, isGroupChat, lastReadInboxMessageId)
    }
    val displayRows by displayRowsFlow.collectAsState(initial = emptyList())
    val fileStates by viewModel.fileStates.collectAsState()
    val savedDownloadFileIds by viewModel.savedDownloadFileIds.collectAsState()
    val voicePlaybackState by viewModel.voicePlaybackState.collectAsState()
    val loadingHistoryChatIds by viewModel.loadingHistoryChatIds.collectAsState()
    val chatActionLabels by viewModel.chatActionLabels.collectAsState()
    val chatPresenceLabels by viewModel.chatPresenceLabels.collectAsState()
    val pinnedMessagesByChat by viewModel.pinnedMessagesByChat.collectAsState()
    val inChatSearchMatchIds by viewModel.inChatSearchMatchIds.collectAsState()
    val threadComments by viewModel.threadComments.collectAsState()
    val messageViewers by viewModel.messageViewers.collectAsState()
    val translatedMessages by viewModel.translatedMessages.collectAsState()
    val mutedByChatId by viewModel.mutedByChatId.collectAsState()
    val tdChatId = remember(conversationId) {
        TelegramMapper.extractChatId(conversationId)
    }
    val isLoadingOlderHistory = tdChatId != null && loadingHistoryChatIds.contains(tdChatId)
    val presenceOrTypingLabel = tdChatId?.let { chatActionLabels[it] ?: chatPresenceLabels[it] }
    val pinnedMessage = tdChatId?.let { pinnedMessagesByChat[it] }
    val isChatMuted = tdChatId?.let { mutedByChatId[it] } ?: false

    ChatScreen(
        conversation = conversation,
        messages = emptyList(),
        displayRows = displayRows,
        savedMessageIds = savedMessageIds,
        isDarkTheme = isDarkTheme,
        isLoadingOlderHistory = isLoadingOlderHistory,
        fileStates = fileStates,
        savedDownloadFileIds = savedDownloadFileIds,
        voicePlaybackState = voicePlaybackState,
        availableForwardTargets = allForwardTargets,
        presenceOrTypingLabel = presenceOrTypingLabel,
        pinnedMessage = pinnedMessage,
        remoteSearchMatchIds = inChatSearchMatchIds,
        onBackClick = onBackClick,
        onInteractiveBackClick = onInteractiveBackClick,
        onAvatarClick = if (highQualityProfilePreview) {
            { conv -> viewModel.openProfilePreview(conv) }
        } else null,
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
        onDownloadMedia = viewModel::downloadMediaToTelegramFolder,
        onCancelDownload = viewModel::cancelMediaDownload,
        onOpenDocumentOrVideo = viewModel::openDocumentOrVideo,
        onToggleVoiceOrAudio = viewModel::toggleVoiceOrAudio,
        onSeekVoice = viewModel::seekVoicePlayback,
        onCycleVoiceSpeed = viewModel::cycleVoicePlaybackSpeed,
        onSendQuietMessage = { text, replyToId ->
            conversation?.let {
                viewModel.sendSilentOrScheduledMessage(
                    conversation = it,
                    rawText = text,
                    replyToMessageId = replyToId,
                    disableNotification = true
                )
            }
        },
        onScheduleMessage = { text, replyToId, delaySecs ->
            conversation?.let {
                viewModel.sendSilentOrScheduledMessage(
                    conversation = it,
                    rawText = text,
                    replyToMessageId = replyToId,
                    disableNotification = false,
                    delaySecs = delaySecs
                )
            }
        },
        onLoadOlderMessages = { oldest, forceRetry ->
            viewModel.loadOlderMessages(conversationId, oldest, forceRetry = forceRetry)
        },
        onRetryFailedMessage = { message ->
            viewModel.retryFailedMessage(message)
        },
        onToggleReaction = { message, emoji ->
            conversation?.let { viewModel.toggleMessageReaction(it, message, emoji) }
        },
        onDownloadSelectedMedia = { messages ->
            viewModel.downloadSelectedMedia(messages)
        },
        onDeleteMessages = { messages, revoke ->
            conversation?.let { viewModel.deleteSelectedMessages(it, messages, revoke) }
        },
        onDraftActivity = { hasText ->
            viewModel.sendChatTypingOrVoiceAction(conversationId, isRecordingVoice = false, cancel = !hasText)
        },
        onVoiceRecordStateChanged = { recording ->
            viewModel.sendChatTypingOrVoiceAction(conversationId, isRecordingVoice = recording, cancel = !recording)
        },
        onSendVoiceNote = { path, secs ->
            conversation?.let { viewModel.sendVoiceNote(it, path, secs) }
        },
        onEditMessage = { message, newText ->
            conversation?.let { viewModel.editMessage(it, message, newText) }
        },
        onForwardMessages = { msgs, target ->
            conversation?.let { viewModel.forwardMessages(it, msgs, target) }
        },
        onPinMessage = { message ->
            conversation?.let { viewModel.pinMessage(it, message) }
        },
        onUnpinMessage = { tdMsgId ->
            viewModel.unpinMessage(conversationId, tdMsgId)
        },
        onSearchInChatQuery = { query ->
            viewModel.searchInChat(conversationId, query)
        },
        threadComments = threadComments,
        messageViewers = messageViewers,
        onFindUnreadMentions = { cb ->
            viewModel.findUnreadMentions(conversationId, cb)
        },
        onSyncDraft = { dText, replyTdId ->
            viewModel.syncChatDraft(conversationId, dText, replyTdId)
        },
        onSendAlbum = { uris, caption ->
            conversation?.let { viewModel.sendMediaAlbum(it, uris, caption) }
        },
        onVotePoll = { msg, optionIds ->
            conversation?.let { viewModel.votePoll(it, msg, optionIds) }
        },
        onSendPoll = { q, opts, anon, multi ->
            conversation?.let { viewModel.sendPoll(it, q, opts, anon, multi) }
        },
        onSetAutoDeleteTime = { secs ->
            viewModel.setChatAutoDeleteTime(conversationId, secs)
        },
        onLoadComments = { tdMsgId ->
            viewModel.loadMessageThreadComments(conversationId, tdMsgId)
        },
        onClearComments = viewModel::clearThreadComments,
        onLoadViewers = { tdMsgId ->
            viewModel.loadMessageViewers(conversationId, tdMsgId)
        },
        onClearViewers = viewModel::clearMessageViewers,
        translatedMessages = translatedMessages,
        onTranslateMessage = { msg -> viewModel.translateMessage(conversationId, msg) },
        onMarkReadNow = { viewModel.markConversationRead(conversationId) },
        onPrefetchThumbnails = viewModel::prefetchThumbnails,
        isChatMuted = isChatMuted,
        onToggleChatMute = { viewModel.toggleChatMuted(conversationId) },
        wallpaperOverride = viewModel.perChatWallpapers.collectAsState().value[conversationId],
        isVipConversation = viewModel.vipConversationIds.collectAsState().value.contains(conversationId),
        macros = viewModel.macros.collectAsState().value,
        onToggleVip = { viewModel.toggleVipConversation(conversationId) },
        onSelectWallpaperOverride = { wp -> viewModel.setPerChatWallpaper(conversationId, wp) },
        onJumpToDate = { secs, cb -> viewModel.jumpToChatDate(conversationId, secs, cb) },
        stickerPacks = viewModel.stickerPacks.collectAsState().value,
        savedGifs = viewModel.savedGifs.collectAsState().value,
        onLoadStickersAndGifs = viewModel::loadStickersAndGifs,
        onSendSticker = { fid, emoji -> conversation?.let { viewModel.sendSticker(it, fid, emoji) } },
        onSendGif = { fid -> conversation?.let { viewModel.sendGif(it, fid) } },
        onSendLocation = { lat, lon -> conversation?.let { viewModel.sendLocation(it, lat, lon) } },
        onSendContact = { name, phone -> conversation?.let { viewModel.sendContact(it, name, phone) } },
        onSendEditedPhoto = { path, cap, secs -> conversation?.let { viewModel.sendEditedPhoto(it, path, cap, secs) } },
        onBotButtonClick = { msg, btn ->
            if (!btn.callbackData.isNullOrBlank()) {
                conversation?.let { viewModel.triggerBotCallback(it, msg, btn.callbackData) }
            }
        },
        onTranscribeVoice = { msg -> viewModel.transcribeVoiceMessage(conversationId, msg) }
    )
}
