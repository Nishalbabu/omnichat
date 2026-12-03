package com.omnichat.app.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import com.omnichat.app.integration.ThreadCapabilityResolver
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.integration.telegram.VoicePlaybackState
import com.omnichat.app.ui.inbox.ConversationCategory
import com.omnichat.app.ui.inbox.ConversationItem
import com.omnichat.app.ui.inbox.DataOriginLabel
import com.omnichat.app.ui.theme.Ios18ActionSheet
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18SheetAction
import com.omnichat.app.ui.theme.LocalLumaCustomization
import com.omnichat.app.ui.theme.OmniChatTheme
import com.omnichat.app.ui.theme.springClickable
import com.omnichat.app.ui.screens.LumaChatWallpaperLayer
import kotlinx.coroutines.launch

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
    var replyingToMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var zoomedPhotoMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var actionTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteMessages by remember { mutableStateOf<List<ChatMessage>?>(null) }
    val isMultiSelectMode = selectedMessageIds.isNotEmpty()
    val context = LocalContext.current

    BackHandler(enabled = isMultiSelectMode) {
        selectedMessageIds = emptySet()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onSendAttachment(uri, true)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSendAttachment(uri, false)
        }
    }

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val customization = LocalLumaCustomization.current
    val isGroupChat = conversation.category == ConversationCategory.GROUPS
    val resolvedRows = displayRows ?: remember(messages, isGroupChat) {
        buildChatDisplayRows(messages, isGroupChat)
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
                    onBackClick = onBackClick,
                    onAvatarClick = onAvatarClick?.let { cb -> { cb(conversation) } },
                    onTogglePin = onTogglePin,
                    onScheduleReminderClick = { showReminderDialog = true },
                    onToggleArchive = onToggleArchive
                )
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
                    replyingToMessage?.let { target ->
                        ReplyQuoteBar(
                            replyMessage = target,
                            onDismiss = { replyingToMessage = null }
                        )
                    }
                    MessageComposer(
                        draftText = draftText,
                        placeholderText = "Message",
                        onDraftChange = { draftText = it },
                        onSendClick = {
                            val textToSend = draftText.trim()
                            if (textToSend.isNotEmpty()) {
                                val replyId = replyingToMessage?.let { TelegramMapper.extractMessageId(it.id) }
                                onSendMessage(textToSend, replyId)
                                draftText = ""
                                replyingToMessage = null
                            }
                        },
                        onAttachmentClick = { showAttachmentSheet = true }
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
                wallpaper = customization.wallpaper,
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
                    items = resolvedRows,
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
                            Spacer(modifier = Modifier.height(if (row.isGroupedWithPrev) 3.dp else 10.dp))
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
                            isMultiSelectMode = isMultiSelectMode,
                            isSelected = selectedMessageIds.contains(message.id),
                            onToggleSelect = {
                                selectedMessageIds = if (selectedMessageIds.contains(message.id)) {
                                    selectedMessageIds - message.id
                                } else {
                                    selectedMessageIds + message.id
                                }
                            },
                            onReactionClick = { emoji -> onToggleReaction(message, emoji) },
                            onPhotoClick = { clicked ->
                                clicked.media?.fileId?.takeIf { it > 0 }?.let { onRequestDownload(it) }
                                zoomedPhotoMessage = clicked
                            },
                            onDocumentClick = { onOpenDocumentOrVideo(it) },
                            onDownloadMediaClick = { onDownloadMedia(it) },
                            onCancelDownloadClick = onCancelDownload,
                            onVoiceToggle = { onToggleVoiceOrAudio(it) },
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

            AnimatedVisibility(
                visible = showJumpToBottom,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .springClickable(pressedScale = 0.88f) {
                            if (resolvedRows.isNotEmpty()) {
                                coroutineScope.launch {
                                    listState.scrollToItem(resolvedRows.size + 1)
                                }
                            }
                        }
                        .clip(CircleShape),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Jump to latest",
                            tint = MaterialTheme.colorScheme.primary
                        )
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
                        onClick = { replyingToMessage = target }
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

    if (showAttachmentSheet) {
        AttachmentPlaceholderSheet(
            capabilities = threadCapabilities,
            onDismiss = { showAttachmentSheet = false },
            onOptionSelected = { option ->
                showAttachmentSheet = false
                when (option) {
                    AttachmentPlaceholderOption.IMAGE -> photoPickerLauncher.launch("image/*")
                    AttachmentPlaceholderOption.DOCUMENT -> documentPickerLauncher.launch(arrayOf("*/*"))
                }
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
