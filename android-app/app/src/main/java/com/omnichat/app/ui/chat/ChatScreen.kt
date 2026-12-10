package com.omnichat.app.ui.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import com.omnichat.app.data.preferences.AppPreferences
import com.omnichat.app.data.preferences.ChatMacro
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.integration.telegram.GifChoiceItem
import com.omnichat.app.integration.telegram.StickerPackItem
import com.omnichat.app.ui.inbox.CatchUpEngine
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.abs
import com.omnichat.app.integration.ThreadCapabilityResolver
import com.omnichat.app.integration.telegram.MessageViewerItem
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.integration.telegram.TelegramVoiceRecorder
import com.omnichat.app.integration.telegram.VoicePlaybackState
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18SheetAction
import com.omnichat.app.ui.theme.LocalLumaCustomization
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.OmniChatTheme
import com.omnichat.app.ui.theme.springClickable
import com.omnichat.app.ui.screens.LumaChatWallpaperLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Conversation detail screen with iOS-inspired grouped bubbles, calendar day separators,
 * seamless older-history pagination on scroll-up, floating Scroll-to-Bottom button, and pinch-zoom photos.
 */
@Composable
fun ChatScreen(
    conversation: ConversationItem?,
    messages: List<ChatMessage>,
    savedMessageIds: Set<String>,
    isDarkTheme: Boolean = true,
    isLoadingOlderHistory: Boolean = false,
    fileStates: Map<Int, TelegramFileState> = emptyMap(),
    savedDownloadFileIds: Set<Int> = emptySet(),
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    displayRows: List<ChatDisplayRow>? = null,
    onBackClick: () -> Unit,
    onInteractiveBackClick: () -> Unit = onBackClick,
    onAvatarClick: ((ConversationItem) -> Unit)? = null,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleSaveMessage: (ChatMessage) -> Unit,
    onScheduleReminder: (note: String, delayMinutes: Int) -> Unit,
    onSendMessage: (text: String, replyToMessageId: Long?) -> Unit,
    onSendAttachment: (uri: Uri, isPhoto: Boolean) -> Unit = { _, _ -> },
    onRequestDownload: (Int) -> Unit = {},
    onDownloadMedia: (ChatMessage) -> Unit = {},
    onCancelDownload: (Int) -> Unit = {},
    onOpenDocumentOrVideo: (ChatMessage) -> Unit = {},
    onToggleVoiceOrAudio: (ChatMessage) -> Unit = {},
    onLoadOlderMessages: (ChatMessage?, Boolean) -> Unit = { _, _ -> },
    onRetryFailedMessage: (ChatMessage) -> Unit = {},
    onToggleReaction: (ChatMessage, String) -> Unit = { _, _ -> },
    onDownloadSelectedMedia: (List<ChatMessage>) -> Unit = {},
    onDeleteMessages: (List<ChatMessage>, Boolean) -> Unit = { _, _ -> },
    availableForwardTargets: List<ConversationItem> = emptyList(),
    presenceOrTypingLabel: String? = null,
    pinnedMessage: Pair<Long, String>? = null,
    remoteSearchMatchIds: List<String> = emptyList(),
    onDraftActivity: (Boolean) -> Unit = {},
    onVoiceRecordStateChanged: (Boolean) -> Unit = {},
    onSendVoiceNote: (String, Int) -> Unit = { _, _ -> },
    onEditMessage: (ChatMessage, String) -> Unit = { _, _ -> },
    onForwardMessages: (List<ChatMessage>, ConversationItem) -> Unit = { _, _ -> },
    onPinMessage: (ChatMessage) -> Unit = {},
    onUnpinMessage: (Long) -> Unit = {},
    onSearchInChatQuery: (String) -> Unit = {},
    onSeekVoice: (Float) -> Unit = {},
    onCycleVoiceSpeed: () -> Unit = {},
    onSendQuietMessage: (String, Long?) -> Unit = { _, _ -> },
    onScheduleMessage: (String, Long?, Int) -> Unit = { _, _, _ -> },
    threadComments: List<ChatMessage> = emptyList(),
    messageViewers: List<MessageViewerItem> = emptyList(),
    onFindUnreadMentions: (((List<Long>) -> Unit)) -> Unit = { it(emptyList()) },
    onSyncDraft: (String, Long?) -> Unit = { _, _ -> },
    onSendAlbum: (List<Uri>, String) -> Unit = { _, _ -> },
    onVotePoll: (ChatMessage, IntArray) -> Unit = { _, _ -> },
    onSendPoll: (String, List<String>, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onSetAutoDeleteTime: (Int) -> Unit = {},
    onLoadComments: (Long) -> Unit = {},
    onClearComments: () -> Unit = {},
    onLoadViewers: (Long) -> Unit = {},
    onClearViewers: () -> Unit = {},
    translatedMessages: Map<String, String> = emptyMap(),
    onTranslateMessage: (ChatMessage) -> Unit = {},
    onMarkReadNow: () -> Unit = {},
    onPrefetchThumbnails: (List<String>) -> Unit = {},
    isChatMuted: Boolean = false,
    onToggleChatMute: (() -> Unit)? = null,
    wallpaperOverride: LumaChatWallpaper? = null,
    isVipConversation: Boolean = false,
    macros: List<ChatMacro> = emptyList(),
    onToggleVip: (() -> Unit)? = null,
    onSelectWallpaperOverride: ((LumaChatWallpaper?) -> Unit)? = null,
    onJumpToDate: ((Int, (Long) -> Unit) -> Unit)? = null,
    stickerPacks: List<StickerPackItem> = emptyList(),
    savedGifs: List<GifChoiceItem> = emptyList(),
    onLoadStickersAndGifs: () -> Unit = {},
    onSendSticker: (Int, String) -> Unit = { _, _ -> },
    onSendGif: (Int) -> Unit = {},
    onSendLocation: (Double, Double) -> Unit = { _, _ -> },
    onSendContact: (String, String) -> Unit = { _, _ -> },
    onSendEditedPhoto: (String, String, Int) -> Unit = { _, _, _ -> },
    onBotButtonClick: (ChatMessage, BotInlineButton) -> Unit = { _, _ -> },
    onTranscribeVoice: (ChatMessage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (conversation == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Conversation not found.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        return
    }

    var draftText by rememberSaveable { mutableStateOf("") }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showPollCreatorDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showThreadSummaryDialog by remember { mutableStateOf(false) }
    var showWallpaperPickerDialog by remember { mutableStateOf(false) }
    var showDateJumpSheet by remember { mutableStateOf(false) }
    var showStickerGifDialog by remember { mutableStateOf(false) }
    var editingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var activeCommentsMsgId by remember(conversation.id) { mutableStateOf<Long?>(null) }
    var activeViewersMsgId by remember(conversation.id) { mutableStateOf<Long?>(null) }
    var pendingUnreadMentions by remember(conversation.id) { mutableStateOf<List<Long>>(emptyList()) }
    var replyingToMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var zoomedPhotoMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var playingVideoTarget by remember { mutableStateOf<Pair<ChatMessage, String>?>(null) }
    var actionTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteMessages by remember { mutableStateOf<List<ChatMessage>?>(null) }
    var forwardTargetsMessages by remember { mutableStateOf<List<ChatMessage>?>(null) }
    var isSearchInChatOpen by remember { mutableStateOf(false) }
    var showTypeFilters by remember { mutableStateOf(false) }
    var activeTypeFilter by remember(conversation.id) { mutableStateOf(ChatFilterKind.ALL) }
    var inChatSearchQuery by remember { mutableStateOf("") }
    var activeSearchMatchIdx by remember { mutableIntStateOf(0) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var readingTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingElapsedSecs by remember { mutableIntStateOf(0) }
    val isMultiSelectMode = selectedMessageIds.isNotEmpty()
    val context = LocalContext.current
    val voiceRecorder = remember(context) { TelegramVoiceRecorder(context) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDiscard()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingElapsedSecs = 0
            onVoiceRecordStateChanged(true)
            while (isRecordingVoice) {
                delay(1000L)
                recordingElapsedSecs += 1
            }
        } else {
            onVoiceRecordStateChanged(false)
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(2200L)
            highlightedMessageId = null
        }
    }

    LaunchedEffect(conversation.id) {
        val remoteDraft = conversation.draftText.orEmpty()
        if (draftText.isEmpty() && remoteDraft.isNotEmpty()) {
            draftText = remoteDraft
        }
        if (conversation.unreadMentionCount > 0) {
            onFindUnreadMentions { ids -> pendingUnreadMentions = ids }
        }
    }

    LaunchedEffect(draftText, replyingToMessage?.id, editingMessage?.id, conversation.id) {
        if (editingMessage != null) return@LaunchedEffect
        delay(900L)
        onSyncDraft(draftText, TelegramMapper.extractMessageId(replyingToMessage?.id ?: ""))
    }

    BackHandler(enabled = isMultiSelectMode || isSearchInChatOpen) {
        if (isMultiSelectMode) {
            selectedMessageIds = emptySet()
        } else {
            isSearchInChatOpen = false
            inChatSearchQuery = ""
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.start().onSuccess {
                isRecordingVoice = true
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            editingPhotoUri = uri
        }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val dataUri = result.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            val cols = arrayOf(
                android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(dataUri, cols, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val name = c.getString(0).orEmpty()
                    val num = c.getString(1).orEmpty()
                    if (num.isNotBlank()) onSendContact(name, num)
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val shareDeviceLocation: () -> Unit = {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            val loc = lm?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                ?: lm?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            if (loc != null) {
                onSendLocation(loc.latitude, loc.longitude)
            } else {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Location unavailable — open Maps or GPS first")
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            shareDeviceLocation()
        } else {
            coroutineScope.launch { snackbarHostState.showSnackbar("Location permission required") }
        }
    }

    val albumPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onSendAlbum(uris, draftText.trim())
            draftText = ""
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSendAttachment(uri, false)
        }
    }

    val customization = LocalLumaCustomization.current
    val isGroupChat = conversation.category == ConversationCategory.GROUPS
    val resolvedRows = displayRows ?: remember(messages, isGroupChat, conversation.lastReadInboxMessageId) {
        buildChatDisplayRows(
            messages = messages,
            isGroupChat = isGroupChat,
            lastReadInboxMessageId = conversation.lastReadInboxMessageId
        )
    }
    val jumpToStoredId: (String) -> Unit = { targetId ->
        val rowIdx = resolvedRows.indexOfFirst { it.message.id == targetId }
        if (rowIdx >= 0) {
            val lazyIdx = rowIdx + if (isLoadingOlderHistory) 1 else 0
            highlightedMessageId = targetId
            coroutineScope.launch {
                listState.animateScrollToItem(lazyIdx)
            }
        }
    }
    val jumpToTdMessageId: (Long) -> Unit = { tdId ->
        val targetId = TelegramMapper.messageIdFor(
            TelegramMapper.extractChatId(conversation.id) ?: 0L,
            tdId
        )
        jumpToStoredId(targetId)
    }
    val visibleRows = remember(resolvedRows, activeTypeFilter) {
        filterChatDisplayRows(resolvedRows, activeTypeFilter)
    }

    LaunchedEffect(listState.firstVisibleItemIndex, visibleRows.size) {
        if (visibleRows.isEmpty()) return@LaunchedEffect
        val first = listState.firstVisibleItemIndex.coerceAtLeast(0)
        val end = (first + 12).coerceAtMost(visibleRows.lastIndex)
        val start = (first - 2).coerceAtLeast(0)
        if (start <= end) {
            val paths = (start..end).mapNotNull { idx ->
                val m = visibleRows[idx].message.media ?: return@mapNotNull null
                m.previewLocalPath?.takeIf { it.isNotBlank() } ?: m.localPath?.takeIf { it.isNotBlank() }
            }
            if (paths.isNotEmpty()) {
                onPrefetchThumbnails(paths)
            }
        }
    }

    var hasPerformedInitialScroll by remember(conversation.id) { mutableStateOf(false) }
    var previousLastId by remember(conversation.id) { mutableStateOf<String?>(null) }
    var previousFirstId by remember(conversation.id) { mutableStateOf<String?>(null) }
    var previousSize by remember(conversation.id) { mutableStateOf(0) }

    // Scroll cleanly to the newest message on open (including when sync expands a 1-message cache
    // stub into full history), anchor the reader's item when older history prepends above, and
    // auto-follow only new tail arrivals near the bottom.
    LaunchedEffect(resolvedRows.size, resolvedRows.firstOrNull()?.message?.id, resolvedRows.lastOrNull()?.message?.id) {
        if (resolvedRows.isEmpty()) return@LaunchedEffect
        val first = resolvedRows.first().message
        val latest = resolvedRows.last().message
        val total = resolvedRows.size
        when {
            !hasPerformedInitialScroll -> {
                hasPerformedInitialScroll = true
                previousLastId = latest.id
                previousFirstId = first.id
                previousSize = total
                listState.scrollToItem(total + 1)
            }
            latest.id == previousLastId &&
                total > previousSize &&
                previousFirstId != null &&
                first.id != previousFirstId -> {
                val anchorId = previousFirstId
                val wasTinyInitialStub = previousSize <= 10 && listState.firstVisibleItemIndex <= 2
                previousLastId = latest.id
                previousFirstId = first.id
                previousSize = total
                if (wasTinyInitialStub) {
                    listState.scrollToItem(total + 1)
                } else {
                    val anchorIndex = resolvedRows.indexOfFirst { it.message.id == anchorId }
                    if (anchorIndex > 0 && listState.firstVisibleItemIndex <= 4) {
                        listState.scrollToItem(anchorIndex + 1)
                    }
                }
            }
            latest.id != previousLastId -> {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                val isNearBottom = lastVisible >= (previousSize - 4).coerceAtLeast(0)
                previousLastId = latest.id
                previousFirstId = first.id
                previousSize = total
                if (isNearBottom || latest.isOutgoing) {
                    listState.scrollToItem(total + 1)
                }
            }
            else -> {
                previousLastId = latest.id
                previousFirstId = first.id
                previousSize = total
            }
        }
    }

    // Auto-load earlier messages immediately when entering a chat that currently has little history.
    var hasAutoLoadedOlderOnEnter by remember(conversation.id) { mutableStateOf(false) }
    LaunchedEffect(conversation.id, hasPerformedInitialScroll, resolvedRows.size, isLoadingOlderHistory) {
        if (!hasAutoLoadedOlderOnEnter &&
            hasPerformedInitialScroll &&
            resolvedRows.isNotEmpty() &&
            resolvedRows.size < 25 &&
            !isLoadingOlderHistory
        ) {
            hasAutoLoadedOlderOnEnter = true
            onLoadOlderMessages(resolvedRows.first().message, false)
        }
    }

    val hasMessagesState = rememberUpdatedState(resolvedRows.isNotEmpty())
    val loadingOlderState = rememberUpdatedState(isLoadingOlderHistory)

    // Trigger pagination cleanly on manual upward scroll.
    val nearTop by remember {
        derivedStateOf {
            hasMessagesState.value && !loadingOlderState.value && listState.firstVisibleItemIndex <= 3
        }
    }
    LaunchedEffect(nearTop, resolvedRows.firstOrNull()?.message?.id) {
        if (nearTop && hasPerformedInitialScroll) {
            onLoadOlderMessages(resolvedRows.firstOrNull()?.message, false)
        }
    }

    val isAwayFromBottom by remember {
        derivedStateOf {
            if (!hasMessagesState.value) {
                false
            } else {
                val info = listState.layoutInfo
                val totalCount = info.totalItemsCount
                val lastVisible = info.visibleItemsInfo.lastOrNull()
                if (totalCount == 0 || lastVisible == null) {
                    false
                } else if (lastVisible.index < totalCount - 1) {
                    true
                } else {
                    val bottomEdge = lastVisible.offset + lastVisible.size
                    val remainingPx = bottomEdge - (info.viewportEndOffset - info.afterContentPadding)
                    remainingPx > 28
                }
            }
        }
    }

    val showJumpToBottom = isAwayFromBottom
    val isChatScrolled = isAwayFromBottom

    val threadCapabilities = remember(conversation.platform, conversation.origin) {
        ThreadCapabilityResolver.resolve(
            platform = conversation.platform,
            origin = conversation.origin
        )
    }

    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val edgeSwipeZonePx = remember(density) { with(density) { 24.dp.toPx() } }
    val shadowWidthPx = remember(density) { with(density) { 16.dp.toPx() } }
    var containerWidthPx by remember { mutableIntStateOf(0) }
    val backSwipeOffset = remember(conversation.id) { Animatable(0f) }
    val latestInteractiveBack by rememberUpdatedState(onInteractiveBackClick)

    val swipeBackModifier = Modifier
        .onSizeChanged { containerWidthPx = it.width }
        .pointerInput(conversation.id, edgeSwipeZonePx) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val fromLeftEdge = down.position.x <= edgeSwipeZonePx
                val pass = if (fromLeftEdge) PointerEventPass.Initial else PointerEventPass.Main
                var lastPos = down.position
                var totalDx = 0f
                var totalDy = 0f
                var dragX = 0f
                var isDragging = false
                val velocityTracker = VelocityTracker()
                val pointerId = down.id

                while (true) {
                    val event = awaitPointerEvent(pass = pass)
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (!change.pressed) {
                        if (isDragging) {
                            change.consume()
                        }
                        break
                    }
                    val dx = change.position.x - lastPos.x
                    val dy = change.position.y - lastPos.y
                    lastPos = change.position

                    if (!isDragging) {
                        if (!fromLeftEdge && change.isConsumed) {
                            break
                        }
                        totalDx += dx
                        totalDy += dy
                        if (abs(totalDy) > slop && abs(totalDy) > abs(totalDx)) {
                            break
                        }
                        if (totalDx < -slop) {
                            break
                        }
                        if (totalDx > slop && totalDx > abs(totalDy) * 1.2f) {
                            isDragging = true
                            focusManager.clearFocus(force = false)
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            dragX = (backSwipeOffset.value + totalDx).coerceAtLeast(0f)
                            coroutineScope.launch { backSwipeOffset.snapTo(dragX) }
                        }
                    } else {
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        dragX = (dragX + dx).coerceAtLeast(0f)
                        coroutineScope.launch { backSwipeOffset.snapTo(dragX) }
                    }
                }

                if (isDragging) {
                    val widthPx = containerWidthPx.takeIf { it > 0 }?.toFloat() ?: size.width.toFloat()
                    val vx = velocityTracker.calculateVelocity().x
                    val shouldExit = dragX > widthPx * 0.28f ||
                        (dragX > widthPx * 0.08f && vx > 650f)
                    if (shouldExit) {
                        coroutineScope.launch {
                            backSwipeOffset.animateTo(
                                targetValue = widthPx,
                                animationSpec = tween(durationMillis = 165)
                            )
                            latestInteractiveBack()
                        }
                    } else {
                        coroutineScope.launch {
                            backSwipeOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                }
            }
        }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(swipeBackModifier)
    ) {
        val swipeX = backSwipeOffset.value
        if (swipeX > 0f) {
            val widthPx = containerWidthPx.takeIf { it > 0 }?.toFloat() ?: 1080f
            val progress = (swipeX / widthPx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (0.34f * (1f - progress)).coerceIn(0f, 0.34f)))
            )
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = swipeX - shadowWidthPx }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f))
                        )
                    )
            )
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = backSwipeOffset.value },
            containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val localMatches = remember(resolvedRows, inChatSearchQuery) {
                val q = inChatSearchQuery.trim()
                if (q.isEmpty()) emptyList()
                else resolvedRows.asReversed()
                    .filter { it.message.text.contains(q, ignoreCase = true) || it.message.media?.fileName?.contains(q, ignoreCase = true) == true }
                    .map { it.message.id }
            }
            val combinedMatches = remember(localMatches, remoteSearchMatchIds) {
                (localMatches + remoteSearchMatchIds).distinct()
            }

            Column {
                if (isMultiSelectMode) {
                    MultiSelectTopBar(
                        selectedCount = selectedMessageIds.size,
                        allSelected = resolvedRows.isNotEmpty() && selectedMessageIds.size >= resolvedRows.size,
                        onCancel = { selectedMessageIds = emptySet() },
                        onSelectAllToggle = {
                            selectedMessageIds = if (selectedMessageIds.size >= resolvedRows.size) {
                                emptySet()
                            } else {
                                resolvedRows.map { it.message.id }.toSet()
                            }
                        }
                    )
                } else {
                    ChatTopBar(
                        conversation = conversation,
                        isChatScrolled = isChatScrolled,
                        presenceOrTypingLabel = presenceOrTypingLabel,
                        isGhostMode = customization.ghostReadMode,
                        onBackClick = onBackClick,
                        onAvatarClick = onAvatarClick?.let { cb -> { cb(conversation) } },
                        onSearchInChatClick = {
                            isSearchInChatOpen = true
                        },
                        onToggleFiltersClick = {
                            showTypeFilters = !showTypeFilters
                            if (!showTypeFilters) {
                                activeTypeFilter = ChatFilterKind.ALL
                            }
                        },
                        isChatMuted = isChatMuted,
                        isVip = isVipConversation,
                        onToggleMuteClick = onToggleChatMute,
                        onToggleVipClick = onToggleVip,
                        onSummarizeChatClick = { showThreadSummaryDialog = true },
                        onExportChatClick = {
                            val shareIntent = ChatExportHelper.exportTranscriptShareIntent(
                                context = context,
                                conversation = conversation,
                                messages = resolvedRows.map { it.message }
                            )
                            if (shareIntent != null) {
                                context.startActivity(
                                    android.content.Intent.createChooser(shareIntent, "Export chat transcript")
                                )
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Unable to export transcript")
                                }
                            }
                        },
                        onWallpaperMenuClick = if (onSelectWallpaperOverride != null) {
                            { showWallpaperPickerDialog = true }
                        } else null,
                        onTogglePin = onTogglePin,
                        onScheduleReminderClick = { showReminderDialog = true },
                        onAutoDeleteMenuClick = { showAutoDeleteDialog = true },
                        onToggleArchive = onToggleArchive
                    )
                }
                if (isSearchInChatOpen && !isMultiSelectMode) {
                    InChatSearchBar(
                        query = inChatSearchQuery,
                        matchCount = combinedMatches.size,
                        currentMatchIndex = activeSearchMatchIdx.coerceIn(0, (combinedMatches.size - 1).coerceAtLeast(0)),
                        onQueryChange = { q ->
                            inChatSearchQuery = q
                            activeSearchMatchIdx = 0
                            onSearchInChatQuery(q)
                        },
                        onPrevMatch = {
                            if (combinedMatches.isNotEmpty()) {
                                val next = (activeSearchMatchIdx + 1) % combinedMatches.size
                                activeSearchMatchIdx = next
                                jumpToStoredId(combinedMatches[next])
                            }
                        },
                        onNextMatch = {
                            if (combinedMatches.isNotEmpty()) {
                                val next = if (activeSearchMatchIdx <= 0) combinedMatches.lastIndex else activeSearchMatchIdx - 1
                                activeSearchMatchIdx = next
                                jumpToStoredId(combinedMatches[next])
                            }
                        },
                        onDateJumpClick = if (onJumpToDate != null) {
                            { showDateJumpSheet = true }
                        } else null,
                        onClose = {
                            isSearchInChatOpen = false
                            inChatSearchQuery = ""
                        }
                    )
                } else if (pinnedMessage != null && !isMultiSelectMode) {
                    PinnedMessageBanner(
                        previewText = pinnedMessage.second,
                        onJumpClick = { jumpToTdMessageId(pinnedMessage.first) },
                        onUnpinClick = { onUnpinMessage(pinnedMessage.first) }
                    )
                }
                if (customization.ghostReadMode && !isMultiSelectMode) {
                    GhostModeBanner(
                        unreadCount = conversation.unreadCount,
                        onMarkReadClick = {
                            onMarkReadNow()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Marked as read on Telegram")
                            }
                        }
                    )
                }
                if (showTypeFilters && !isMultiSelectMode) {
                    ChatFilterChipBar(
                        activeFilter = activeTypeFilter,
                        onSelectFilter = { activeTypeFilter = it },
                        onClose = {
                            showTypeFilters = false
                            activeTypeFilter = ChatFilterKind.ALL
                        }
                    )
                }
            }
        },
        bottomBar = {
            if (isMultiSelectMode) {
                val selectedMessages = remember(resolvedRows, selectedMessageIds) {
                    resolvedRows.map { it.message }.filter { selectedMessageIds.contains(it.id) }
                }
                val hasText = selectedMessages.any { it.text.isNotBlank() }
                val hasMedia = selectedMessages.any { (it.media?.fileId ?: 0) > 0 }
                MultiSelectBottomBar(
                    hasText = hasText,
                    hasMedia = hasMedia,
                    onCopy = {
                        val combinedText = selectedMessages
                            .mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }
                            .joinToString("\n\n")
                        if (combinedText.isNotBlank()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Luma messages", combinedText))
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Copied ${selectedMessages.size} message(s)")
                            }
                        }
                        selectedMessageIds = emptySet()
                    },
                    onForward = {
                        if (selectedMessages.isNotEmpty()) {
                            forwardTargetsMessages = selectedMessages
                        }
                    },
                    onSaveBookmarks = {
                        selectedMessages.forEach { msg ->
                            if (!savedMessageIds.contains(msg.id)) {
                                onToggleSaveMessage(msg)
                            }
                        }
                        selectedMessageIds = emptySet()
                    },
                    onDownloadMedia = {
                        onDownloadSelectedMedia(selectedMessages)
                        selectedMessageIds = emptySet()
                    },
                    onDelete = {
                        if (selectedMessages.isNotEmpty()) {
                            pendingDeleteMessages = selectedMessages
                        }
                    }
                )
            } else {
                Column {
                    val editingTarget = editingMessage
                    if (editingTarget != null) {
                        ReplyQuoteBar(
                            replyMessage = editingTarget,
                            titleLabel = "Editing message",
                            onDismiss = {
                                editingMessage = null
                                draftText = ""
                            }
                        )
                    } else {
                        replyingToMessage?.let { target ->
                            ReplyQuoteBar(
                                replyMessage = target,
                                onDismiss = { replyingToMessage = null }
                            )
                        }
                    }
                    val matchingMacros = remember(draftText, macros) {
                        AppPreferences.matchingMacros(draftText, macros)
                    }
                    if (matchingMacros.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = LumaTheme.tokens.sheetBg,
                            border = BorderStroke(0.6.dp, LumaTheme.tokens.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                matchingMacros.forEachIndexed { idx, macro ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .springClickable {
                                                draftText = macro.expansion
                                                onDraftActivity(true)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = macro.trigger,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = macro.expansion,
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < matchingMacros.lastIndex) {
                                        androidx.compose.material3.HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = LumaTheme.tokens.cardBorder
                                        )
                                    }
                                }
                            }
                        }
                    }
                    MessageComposer(
                        draftText = draftText,
                        placeholderText = if (editingTarget != null) "Edit message" else "Message",
                        onDraftChange = { next ->
                            draftText = next
                            onDraftActivity(next.isNotBlank())
                        },
                        onSendClick = {
                            val textToSend = draftText.trim()
                            if (textToSend.isNotEmpty()) {
                                val currentEdit = editingMessage
                                if (currentEdit != null) {
                                    onEditMessage(currentEdit, textToSend)
                                    editingMessage = null
                                    draftText = ""
                                } else {
                                    val replyId = replyingToMessage?.let { TelegramMapper.extractMessageId(it.id) }
                                    onSendMessage(textToSend, replyId)
                                    draftText = ""
                                    replyingToMessage = null
                                }
                                onDraftActivity(false)
                            }
                        },
                        onAttachmentClick = { showAttachmentSheet = true },
                        isRecordingVoice = isRecordingVoice,
                        recordingElapsedSecs = recordingElapsedSecs,
                        onStartVoiceRecord = if (editingTarget == null) {
                            {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceRecorder.start().onSuccess {
                                        isRecordingVoice = true
                                    }.onFailure {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Unable to start microphone")
                                        }
                                    }
                                } else {
                                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        } else {
                            null
                        },
                        onStopAndSendVoice = {
                            val recorded = voiceRecorder.stopAndFinish()
                            isRecordingVoice = false
                            if (recorded != null) {
                                onSendVoiceNote(recorded.first.absolutePath, recorded.second)
                            }
                        },
                        onCancelVoiceRecord = {
                            voiceRecorder.stopAndDiscard()
                            isRecordingVoice = false
                        },
                        onSendQuietClick = if (editingTarget == null) {
                            {
                                val textToSend = draftText.trim()
                                if (textToSend.isNotEmpty()) {
                                    val replyId = replyingToMessage?.let { TelegramMapper.extractMessageId(it.id) }
                                    onSendQuietMessage(textToSend, replyId)
                                    draftText = ""
                                    replyingToMessage = null
                                    onDraftActivity(false)
                                }
                            }
                        } else {
                            null
                        },
                        onScheduleSendClick = if (editingTarget == null) {
                            { delaySecs ->
                                val textToSend = draftText.trim()
                                if (textToSend.isNotEmpty()) {
                                    val replyId = replyingToMessage?.let { TelegramMapper.extractMessageId(it.id) }
                                    onScheduleMessage(textToSend, replyId, delaySecs)
                                    draftText = ""
                                    replyingToMessage = null
                                    onDraftActivity(false)
                                }
                            }
                        } else {
                            null
                        },
                        showQuickReplies = customization.quickReplyBarEnabled &&
                            editingTarget == null &&
                            conversation.category != ConversationCategory.WORK,
                        lastIncomingText = remember(resolvedRows) {
                            resolvedRows.lastOrNull { !it.message.isOutgoing }?.message?.text
                        },
                        onQuickReplyClick = { quickReply ->
                            val replyId = replyingToMessage?.let { TelegramMapper.extractMessageId(it.id) }
                            onSendMessage(quickReply, replyId)
                            replyingToMessage = null
                        },
                        onStickerGifClick = { showStickerGifDialog = true }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            LumaChatWallpaperLayer(
                wallpaper = wallpaperOverride ?: customization.wallpaper,
                accentColor = MaterialTheme.colorScheme.primary,
                isDark = isDarkTheme
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (isLoadingOlderHistory) {
                    item(key = "history_loader") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "  Loading earlier messages...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (resolvedRows.isNotEmpty()) {
                    item(key = "load_older_pill", contentType = "loader_pill") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                modifier = Modifier
                                    .springClickable(pressedScale = 0.94f) {
                                        onLoadOlderMessages(resolvedRows.firstOrNull()?.message, true)
                                    },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
                            ) {
                                Text(
                                    text = "Load earlier messages",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = visibleRows,
                    key = { _, row -> row.message.id },
                    contentType = { _, row -> row.message.media?.type ?: MessageMediaType.NONE }
                ) { _, row ->
                    val message = row.message
                    val media = message.media
                    val fullFileState = if (media != null && media.fileId > 0) fileStates[media.fileId] else null
                    val previewFileState = if (media != null && media.previewFileId > 0) fileStates[media.previewFileId] else null
                    val activeVoiceState = if (
                        media != null &&
                        (media.type == MessageMediaType.VOICE_NOTE || media.type == MessageMediaType.AUDIO) &&
                        voicePlaybackState.activeMessageId == message.id
                    ) {
                        voicePlaybackState
                    } else {
                        null
                    }

                    Column {
                        if (row.dateHeaderLabel != null) {
                            ChatDateSeparator(label = row.dateHeaderLabel)
                        } else {
                            val scale = LumaTheme.tokens.spacingScale
                            Spacer(modifier = Modifier.height(((if (row.isGroupedWithPrev) 3f else 10f) * scale).dp))
                        }
                        if (row.isFirstUnread) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "Unread Messages",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        MessageBubble(
                            message = message,
                            isSaved = savedMessageIds.contains(message.id),
                            onToggleSave = { onToggleSaveMessage(message) },
                            isGroupChat = isGroupChat,
                            isGroupedWithPrev = row.isGroupedWithPrev,
                            isGroupedWithNext = row.isGroupedWithNext,
                            isDarkTheme = isDarkTheme,
                            fullFileState = fullFileState,
                            previewFileState = previewFileState,
                            activeVoicePlaybackState = activeVoiceState,
                            isMediaSavedToDownloads = media != null && media.fileId > 0 && savedDownloadFileIds.contains(media.fileId),
                            precomputedSenderDisplay = row.senderDisplay,
                            precomputedSenderInitials = row.senderInitials,
                            albumMessages = row.albumMessages,
                            fileStates = fileStates,
                            onAlbumMediaClick = { clicked ->
                                val clickedMedia = clicked.media
                                val livePath = clickedMedia?.fileId?.let { fileStates[it]?.takeIf { st -> st.isCompleted }?.localPath }
                                val diskPath = (livePath ?: clickedMedia?.localPath)?.takeIf { File(it).exists() }
                                if (clickedMedia?.type == MessageMediaType.VIDEO && diskPath != null) {
                                    playingVideoTarget = clicked to diskPath
                                } else {
                                    clickedMedia?.fileId?.takeIf { it > 0 }?.let { onRequestDownload(it) }
                                    zoomedPhotoMessage = clicked
                                }
                            },
                            onVotePollClick = { optionIds -> onVotePoll(message, optionIds) },
                            translatedText = translatedMessages[message.id],
                            onBotButtonClick = { btn ->
                                if (!btn.url.isNullOrBlank()) {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(btn.url))
                                        )
                                    }
                                } else {
                                    onBotButtonClick(message, btn)
                                }
                            },
                            onTranscribeVoice = { onTranscribeVoice(message) },
                            onCommentsClick = if (message.replyThreadCount > 0) {
                                {
                                    TelegramMapper.extractMessageId(message.id)?.let { tdId ->
                                        activeCommentsMsgId = tdId
                                        onLoadComments(tdId)
                                    }
                                }
                            } else {
                                null
                            },
                            isMultiSelectMode = isMultiSelectMode,
                            isSelected = selectedMessageIds.contains(message.id),
                            isHighlighted = message.id == highlightedMessageId,
                            onToggleSelect = {
                                selectedMessageIds = if (selectedMessageIds.contains(message.id)) {
                                    selectedMessageIds - message.id
                                } else {
                                    selectedMessageIds + message.id
                                }
                            },
                            onJumpToMessageClick = { targetTdId ->
                                val targetStoredId = TelegramMapper.messageIdFor(
                                    TelegramMapper.extractChatId(conversation.id) ?: 0L,
                                    targetTdId
                                )
                                val rowIdx = resolvedRows.indexOfFirst { it.message.id == targetStoredId }
                                if (rowIdx >= 0) {
                                    val lazyIdx = rowIdx + if (isLoadingOlderHistory) 1 else 0
                                    highlightedMessageId = targetStoredId
                                    coroutineScope.launch { listState.animateScrollToItem(lazyIdx) }
                                }
                            },
                            onReactionClick = { emoji -> onToggleReaction(message, emoji) },
                            onPhotoClick = { clicked ->
                                clicked.media?.fileId?.takeIf { it > 0 }?.let { onRequestDownload(it) }
                                zoomedPhotoMessage = clicked
                            },
                            onDocumentClick = { clicked ->
                                val clickedMedia = clicked.media
                                val livePath = clickedMedia?.fileId?.let { fileStates[it]?.takeIf { st -> st.isCompleted }?.localPath }
                                val diskPath = (livePath ?: clickedMedia?.localPath)?.takeIf { File(it).exists() }
                                if ((clickedMedia?.type == MessageMediaType.VIDEO || clickedMedia?.type == MessageMediaType.VIDEO_NOTE) && diskPath != null) {
                                    playingVideoTarget = clicked to diskPath
                                } else {
                                    onOpenDocumentOrVideo(clicked)
                                }
                            },
                            onDownloadMediaClick = { onDownloadMedia(it) },
                            onCancelDownloadClick = onCancelDownload,
                            onVoiceToggle = { onToggleVoiceOrAudio(it) },
                            onSeekVoice = onSeekVoice,
                            onCycleVoiceSpeed = onCycleVoiceSpeed,
                            onRequestDownload = onRequestDownload,
                            onReplyClick = if (row.canReply) {
                                { replyingToMessage = message }
                            } else {
                                null
                            },
                            onRetryClick = if (message.deliveryStatus == MessageDeliveryStatus.FAILED) {
                                { onRetryFailedMessage(message) }
                            } else {
                                null
                            },
                            onLongPress = { actionTargetMessage = message }
                        )
                    }
                }

                if (resolvedRows.isNotEmpty()) {
                    item(key = "chat_bottom_anchor", contentType = "bottom_anchor") {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = pendingUnreadMentions.isNotEmpty() || conversation.unreadMentionCount > 0,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    val mentionCount = maxOf(pendingUnreadMentions.size, conversation.unreadMentionCount)
                    Surface(
                        modifier = Modifier
                            .height(40.dp)
                            .springClickable(pressedScale = 0.88f) {
                                val nextMention = pendingUnreadMentions.firstOrNull()
                                if (nextMention != null) {
                                    pendingUnreadMentions = pendingUnreadMentions.drop(1)
                                    jumpToTdMessageId(nextMention)
                                } else {
                                    onFindUnreadMentions { ids ->
                                        if (ids.isNotEmpty()) {
                                            pendingUnreadMentions = ids.drop(1)
                                            jumpToTdMessageId(ids.first())
                                        }
                                    }
                                }
                            }
                            .clip(CircleShape),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = if (mentionCount > 1) 12.dp else 14.dp)
                        ) {
                            Text(
                                text = if (mentionCount > 1) "@ $mentionCount" else "@",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = LumaTheme.tokens.onAccentContent
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = showJumpToBottom,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .springClickable(pressedScale = 0.88f) {
                                if (resolvedRows.isNotEmpty()) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(resolvedRows.size + 1)
                                    }
                                }
                            }
                            .clip(CircleShape),
                        shape = CircleShape,
                        color = LumaTheme.tokens.sheetBg,
                        border = BorderStroke(0.6.dp, LumaTheme.tokens.cardBorder),
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Jump to latest",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            if (conversation.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(LumaTheme.tokens.statusDestructive)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    zoomedPhotoMessage?.let { target ->
        val latest = resolvedRows.firstOrNull { it.message.id == target.id }?.message ?: target
        val isPhotoSaved = latest.media?.fileId?.let { it > 0 && savedDownloadFileIds.contains(it) } == true
        FullScreenPhotoDialog(
            message = latest,
            fileStates = fileStates,
            onDismiss = { zoomedPhotoMessage = null },
            isSavedToDownloads = isPhotoSaved,
            onSaveToDownloads = { onDownloadMedia(latest) },
            onCancelDownload = onCancelDownload
        )
    }

    playingVideoTarget?.let { (videoMsg, localVideoPath) ->
        InAppVideoPlayerDialog(
            message = videoMsg,
            videoPath = localVideoPath,
            onDismiss = { playingVideoTarget = null },
            onOpenExternal = {
                playingVideoTarget = null
                onOpenDocumentOrVideo(videoMsg)
            },
            onSaveToDownloads = { onDownloadMedia(videoMsg) }
        )
    }

    actionTargetMessage?.let { target ->
        val isSaved = savedMessageIds.contains(target.id)
        val canReply = TelegramMapper.extractMessageId(target.id) != null
        val targetMedia = target.media?.takeIf { it.type != MessageMediaType.NONE }
        val isMediaSaved = targetMedia?.fileId?.let { it > 0 && savedDownloadFileIds.contains(it) } == true
        val previewTitle = target.text.ifBlank {
            target.media?.fileName ?: target.media?.type?.name ?: "Message"
        }
        val actions = buildList {
            if (canReply) {
                add(
                    Ios18SheetAction(
                        label = "Reply",
                        isPrimary = true,
                        onClick = {
                            editingMessage = null
                            replyingToMessage = target
                        }
                    )
                )
            }
            if (canReply && target.isOutgoing && target.text.isNotBlank() && (targetMedia == null || targetMedia.type == MessageMediaType.NONE)) {
                add(
                    Ios18SheetAction(
                        label = "Edit Message",
                        onClick = {
                            replyingToMessage = null
                            editingMessage = target
                            draftText = target.text
                        }
                    )
                )
            }
            if (canReply) {
                add(
                    Ios18SheetAction(
                        label = "Forward",
                        onClick = { forwardTargetsMessages = listOf(target) }
                    )
                )
                add(
                    Ios18SheetAction(
                        label = if (target.isPinned) "Unpin Message" else "Pin Message",
                        onClick = {
                            val tdMsgId = TelegramMapper.extractMessageId(target.id)
                            if (target.isPinned && tdMsgId != null) {
                                onUnpinMessage(tdMsgId)
                            } else {
                                onPinMessage(target)
                            }
                        }
                    )
                )
            }
            if (target.text.isNotBlank()) {
                val cleanUrl = remember(target.text, target.textEntities) {
                    extractFirstCleanUrl(target.text, target.textEntities)
                }
                if (cleanUrl != null) {
                    add(
                        Ios18SheetAction(
                            label = "Copy Clean Link",
                            subtitle = cleanUrl,
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Clean link", cleanUrl))
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Clean link copied")
                                }
                            }
                        )
                    )
                }
                add(
                    Ios18SheetAction(
                        label = "Translate Message",
                        subtitle = "Translate via Telegram into your device language",
                        onClick = { onTranslateMessage(target) }
                    )
                )
                add(
                    Ios18SheetAction(
                        label = "Reading Mode & Listen",
                        subtitle = "Distraction-free view & voice narration",
                        onClick = { readingTargetMessage = target }
                    )
                )
                add(
                    Ios18SheetAction(
                        label = "Create Follow-Up Task",
                        subtitle = "Convert message into timed reminder",
                        onClick = {
                            val extracted = CatchUpEngine.extractTasks(listOf(target)).firstOrNull()
                            onScheduleReminder(
                                extracted?.title ?: target.text.take(96),
                                extracted?.suggestedDelayMinutes ?: 60
                            )
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Follow-up task scheduled")
                            }
                        }
                    )
                )
            }
            if (isGroupChat && canReply) {
                add(
                    Ios18SheetAction(
                        label = "Read By",
                        subtitle = "See group members who viewed this",
                        onClick = {
                            TelegramMapper.extractMessageId(target.id)?.let { tdId ->
                                activeViewersMsgId = tdId
                                onLoadViewers(tdId)
                            }
                        }
                    )
                )
            }
            add(
                Ios18SheetAction(
                    label = "Select Multiple",
                    onClick = { selectedMessageIds = setOf(target.id) }
                )
            )
            if (targetMedia != null && targetMedia.fileId > 0) {
                add(
                    Ios18SheetAction(
                        label = if (isMediaSaved) "Saved in Downloads/Telegram" else "Save to Downloads/Telegram",
                        subtitle = targetMedia.fileName ?: "Save file to Downloads/Telegram folder",
                        onClick = { onDownloadMedia(target) }
                    )
                )
            }
            add(
                Ios18SheetAction(
                    label = if (isSaved) "Remove from Saved" else "Save Message",
                    onClick = { onToggleSaveMessage(target) }
                )
            )
            if (target.text.isNotBlank()) {
                add(
                    Ios18SheetAction(
                        label = "Copy Text",
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Luma message", target.text))
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        }
                    )
                )
            }
            if (target.deliveryStatus == MessageDeliveryStatus.FAILED) {
                add(
                    Ios18SheetAction(
                        label = "Retry Send",
                        isDestructive = true,
                        onClick = { onRetryFailedMessage(target) }
                    )
                )
            }
            add(
                Ios18SheetAction(
                    label = "Delete Message",
                    isDestructive = true,
                    onClick = { pendingDeleteMessages = listOf(target) }
                )
            )
        }
        val chosenReactions = remember(target.reactions) {
            target.reactions.filter { it.isChosen }.map { it.emoji }.toSet()
        }
        Ios18ActionSheet(
            title = target.timestamp,
            subtitle = previewTitle,
            actions = actions,
            headerContent = if (canReply) {
                {
                    Ios18ReactionBar(
                        chosenEmojis = chosenReactions,
                        onSelectEmoji = { emoji ->
                            onToggleReaction(target, emoji)
                            actionTargetMessage = null
                        }
                    )
                }
            } else {
                null
            },
            onDismiss = { actionTargetMessage = null }
        )
    }

    pendingDeleteMessages?.let { targets ->
        Ios18AlertDialog(
            title = if (targets.size == 1) "Delete Message?" else "Delete ${targets.size} Messages?",
            message = "Delete selected message(s) from this chat on Telegram?",
            confirmLabel = "Delete for Everyone",
            isDestructive = true,
            onDismiss = { pendingDeleteMessages = null },
            onConfirm = {
                onDeleteMessages(targets, true)
                selectedMessageIds = selectedMessageIds - targets.map { it.id }.toSet()
                pendingDeleteMessages = null
            }
        )
    }

    forwardTargetsMessages?.let { msgsToForward ->
        ForwardTargetDialog(
            conversations = availableForwardTargets,
            selectedCount = msgsToForward.size,
            onDismiss = { forwardTargetsMessages = null },
            onSelectTarget = { targetConv ->
                onForwardMessages(msgsToForward, targetConv)
                selectedMessageIds = emptySet()
                forwardTargetsMessages = null
            }
        )
    }

    if (showAttachmentSheet) {
        AttachmentPlaceholderSheet(
            capabilities = threadCapabilities,
            onDismiss = { showAttachmentSheet = false },
            onOptionSelected = { option ->
                showAttachmentSheet = false
                when (option) {
                    AttachmentPlaceholderOption.IMAGE -> photoPickerLauncher.launch("image/*")
                    AttachmentPlaceholderOption.ALBUM -> albumPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                    AttachmentPlaceholderOption.DOCUMENT -> documentPickerLauncher.launch(arrayOf("*/*"))
                    AttachmentPlaceholderOption.STICKER_GIF -> showStickerGifDialog = true
                    AttachmentPlaceholderOption.LOCATION -> {
                        val hasLoc = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasLoc) {
                            shareDeviceLocation()
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    }
                    AttachmentPlaceholderOption.CONTACT -> {
                        val pickIntent = android.content.Intent(
                            android.content.Intent.ACTION_PICK,
                            android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                        )
                        contactPickerLauncher.launch(pickIntent)
                    }
                    AttachmentPlaceholderOption.POLL -> showPollCreatorDialog = true
                }
            }
        )
    }

    if (showPollCreatorDialog) {
        CreatePollDialog(
            onDismiss = { showPollCreatorDialog = false },
            onCreatePoll = { q, opts, anon, multi ->
                showPollCreatorDialog = false
                onSendPoll(q, opts, anon, multi)
            }
        )
    }

    if (showAutoDeleteDialog) {
        AutoDeleteTimerDialog(
            currentSeconds = conversation.messageAutoDeleteTime,
            onDismiss = { showAutoDeleteDialog = false },
            onSelectSeconds = { secs ->
                showAutoDeleteDialog = false
                onSetAutoDeleteTime(secs)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Auto-delete timer updated")
                }
            }
        )
    }

    if (activeCommentsMsgId != null) {
        MessageThreadCommentsDialog(
            comments = threadComments,
            onDismiss = {
                activeCommentsMsgId = null
                onClearComments()
            }
        )
    }

    if (activeViewersMsgId != null) {
        MessageViewersDialog(
            viewers = messageViewers,
            onDismiss = {
                activeViewersMsgId = null
                onClearViewers()
            }
        )
    }

    if (showReminderDialog) {
        ScheduleReminderDialog(
            contactName = conversation.contactName,
            onDismiss = { showReminderDialog = false },
            onConfirm = { note, delayMinutes ->
                showReminderDialog = false
                onScheduleReminder(note, delayMinutes)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Follow-up reminder scheduled")
                }
            }
        )
    }

    readingTargetMessage?.let { readerMsg ->
        ReadingModeDialog(
            senderTitle = if (readerMsg.isOutgoing) "You" else conversation.contactName,
            timestampLabel = readerMsg.timestamp,
            text = readerMsg.text,
            onDismiss = { readingTargetMessage = null }
        )
    }

    if (showThreadSummaryDialog) {
        val threadMessages = remember(resolvedRows) { resolvedRows.map { it.message } }
        val summaryText = remember(conversation.contactName, threadMessages) {
            CatchUpEngine.summarizeThread(conversation.contactName, threadMessages)
        }
        val tasks = remember(threadMessages) { CatchUpEngine.extractTasks(threadMessages) }
        val tokens = LumaTheme.tokens
        Dialog(onDismissRequest = { showThreadSummaryDialog = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tokens.dialogBg,
                border = BorderStroke(0.6.dp, tokens.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "On-Device Summary & Tasks",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (tasks.isNotEmpty()) {
                        tasks.take(3).forEach { task ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springClickable {
                                        onScheduleReminder(task.title, task.suggestedDelayMinutes)
                                        showThreadSummaryDialog = false
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Reminder created: ${task.title.take(32)}")
                                        }
                                    }
                            ) {
                                Text(
                                    text = "+ Remind: ${task.title}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        androidx.compose.material3.TextButton(onClick = { showThreadSummaryDialog = false }) {
                            Text("Close", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showWallpaperPickerDialog && onSelectWallpaperOverride != null) {
        com.omnichat.app.ui.theme.Ios18ActionSheet(
            title = "Chat Wallpaper",
            subtitle = "Applies only to ${conversation.contactName}",
            actions = buildList {
                add(
                    com.omnichat.app.ui.theme.Ios18SheetAction(
                        label = "Use Global Wallpaper (${customization.wallpaper.label})",
                        isPrimary = wallpaperOverride == null,
                        onClick = { onSelectWallpaperOverride(null) }
                    )
                )
                LumaChatWallpaper.entries.forEach { wp ->
                    add(
                        com.omnichat.app.ui.theme.Ios18SheetAction(
                            label = wp.label,
                            isPrimary = wallpaperOverride == wp,
                            onClick = { onSelectWallpaperOverride(wp) }
                        )
                    )
                }
            },
            onDismiss = { showWallpaperPickerDialog = false }
        )
    }

    if (showDateJumpSheet && onJumpToDate != null) {
        val nowSecs = (System.currentTimeMillis() / 1000L).toInt()
        com.omnichat.app.ui.theme.Ios18ActionSheet(
            title = "Jump to Date",
            subtitle = "Load history near a date in ${conversation.contactName}",
            actions = listOf(
                com.omnichat.app.ui.theme.Ios18SheetAction(
                    label = "Yesterday",
                    onClick = {
                        onJumpToDate(nowSecs - 86400) { tdMsgId ->
                            isSearchInChatOpen = false
                            jumpToTdMessageId(tdMsgId)
                        }
                    }
                ),
                com.omnichat.app.ui.theme.Ios18SheetAction(
                    label = "7 Days Ago",
                    onClick = {
                        onJumpToDate(nowSecs - 7 * 86400) { tdMsgId ->
                            isSearchInChatOpen = false
                            jumpToTdMessageId(tdMsgId)
                        }
                    }
                ),
                com.omnichat.app.ui.theme.Ios18SheetAction(
                    label = "30 Days Ago",
                    onClick = {
                        onJumpToDate(nowSecs - 30 * 86400) { tdMsgId ->
                            isSearchInChatOpen = false
                            jumpToTdMessageId(tdMsgId)
                        }
                    }
                ),
                com.omnichat.app.ui.theme.Ios18SheetAction(
                    label = "90 Days Ago",
                    onClick = {
                        onJumpToDate(nowSecs - 90 * 86400) { tdMsgId ->
                            isSearchInChatOpen = false
                            jumpToTdMessageId(tdMsgId)
                        }
                    }
                ),
                com.omnichat.app.ui.theme.Ios18SheetAction(
                    label = "Pick Exact Date...",
                    isPrimary = true,
                    onClick = {
                        val cal = java.util.Calendar.getInstance()
                        android.app.DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = java.util.Calendar.getInstance().apply {
                                    set(y, m, d, 12, 0, 0)
                                }
                                val targetSecs = (picked.timeInMillis / 1000L).toInt()
                                onJumpToDate(targetSecs) { tdMsgId ->
                                    isSearchInChatOpen = false
                                    jumpToTdMessageId(tdMsgId)
                                }
                            },
                            cal.get(java.util.Calendar.YEAR),
                            cal.get(java.util.Calendar.MONTH),
                            cal.get(java.util.Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                )
            ),
            onDismiss = { showDateJumpSheet = false }
        )
    }

    editingPhotoUri?.let { uri ->
        PhotoEditorDialog(
            imageUri = uri,
            onDismiss = { editingPhotoUri = null },
            onSendEdited = { path, caption, destructSecs ->
                editingPhotoUri = null
                onSendEditedPhoto(path, caption, destructSecs)
            }
        )
    }

    if (showStickerGifDialog) {
        EmojiStickerGifDialog(
            stickerPacks = stickerPacks,
            savedGifs = savedGifs,
            onLoadMedia = onLoadStickersAndGifs,
            onInsertEmoji = { emoji ->
                draftText = if (draftText.isEmpty()) emoji else "$draftText$emoji"
                onDraftActivity(true)
            },
            onSendSticker = onSendSticker,
            onSendGif = onSendGif,
            onDismiss = { showStickerGifDialog = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatScreenPhonePreview() {
    OmniChatTheme {
        val conv = ConversationItem(
            id = "tg_1",
            contactName = "Aarav Mehta",
            avatarInitials = "AM",
            lastMessage = "Build is green!",
            timestamp = "14:22",
            sortTimestampMillis = 1764319920000L,
            unreadCount = 0,
            category = ConversationCategory.PERSONAL,
            origin = DataOriginLabel.INTEGRATION
        )
        val previewMsgs = listOf(
            ChatMessage(
                id = "tg_msg_1_10",
                conversationId = "tg_1",
                text = "Hey, check the updated iOS-inspired Telegram client!",
                timestamp = "14:20",
                sortTimestampMillis = 1L,
                isOutgoing = false
            ),
            ChatMessage(
                id = "tg_msg_1_11",
                conversationId = "tg_1",
                text = "Animations feel super smooth!",
                timestamp = "14:22",
                sortTimestampMillis = 2L,
                isOutgoing = true,
                deliveryStatus = MessageDeliveryStatus.READ
            )
        )
        ChatScreen(
            conversation = conv,
            messages = previewMsgs,
            savedMessageIds = setOf("tg_msg_1_10"),
            onBackClick = {},
            onTogglePin = {},
            onToggleArchive = {},
            onToggleSaveMessage = {},
            onScheduleReminder = { _, _ -> },
            onSendMessage = { _, _ -> }
        )
    }
}
