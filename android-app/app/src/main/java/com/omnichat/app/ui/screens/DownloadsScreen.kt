package com.omnichat.app.ui.screens

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.local.dao.DownloadableMediaHit
import com.omnichat.app.integration.telegram.DownloadedDeviceFile
import com.omnichat.app.integration.telegram.TelegramFileState
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.chat.MessageMediaType
import com.omnichat.app.ui.theme.IosDownloadIcon
import com.omnichat.app.ui.theme.springClickable
import java.io.File

enum class DownloadCategoryFilter(val label: String) {
    ALL("All"),
    LARGE("Big (5MB+)"),
    VIDEOS("Videos"),
    DOCS("Docs"),
    MEDIA("Media")
}

private enum class DownloadsHubTab(val label: String) {
    AVAILABLE("Available"),
    SAVED("On Device")
}

private const val LARGE_FILE_THRESHOLD_BYTES = 5L * 1024L * 1024L

/**
 * Formats instantaneous download rate as human-readable `KB/s` or `MB/s`.
 */
fun formatTransferSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return ""
    val kb = bytesPerSec / 1024.0
    return if (kb >= 1024.0) {
        String.format(java.util.Locale.US, "%.1f MB/s", kb / 1024.0)
    } else {
        String.format(java.util.Locale.US, "%.0f KB/s", kb.coerceAtLeast(1.0))
    }
}

/**
 * Unified Downloads hub showing:
 * 1) Live active transfers with real-time progress bar, percentage, MB/s speed & Stop
 * 2) Available-to-download media & files synced across chats (Telegram-style list with Luma squircle controls)
 * 3) Files saved straight to `Downloads/Telegram` on device storage
 */
@Composable
fun DownloadsScreen(
    files: List<DownloadedDeviceFile>,
    availableMedia: List<DownloadableMediaHit> = emptyList(),
    fileStates: Map<Int, TelegramFileState> = emptyMap(),
    savedDownloadFileIds: Set<Int> = emptySet(),
    onRefresh: () -> Unit,
    onOpenFile: (DownloadedDeviceFile) -> Unit,
    onDeleteFile: (DownloadedDeviceFile) -> Unit,
    onDownloadAvailableHit: (DownloadableMediaHit) -> Unit = {},
    onCancelDownload: (Int) -> Unit = {}
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(DownloadCategoryFilter.ALL) }
    var sortLargestFirst by rememberSaveable { mutableStateOf(false) }
    var hubTab by rememberSaveable { mutableStateOf(DownloadsHubTab.SAVED) }
    var pendingDelete by remember { mutableStateOf<DownloadedDeviceFile?>(null) }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(Unit) {
        onRefresh()
    }

    val activeTransfers = remember(fileStates, availableMedia) {
        val hitByFileId = availableMedia.associateBy { it.mediaFileId }
        fileStates.values
            .filter { it.isDownloading && !it.isCompleted && (it.expectedBytes > 48_000L || hitByFileId.containsKey(it.fileId)) }
            .sortedByDescending { it.progress }
            .map { st ->
                val hit = hitByFileId[st.fileId]
                Triple(
                    st,
                    hit?.mediaFileName?.takeIf { it.isNotBlank() } ?: "Downloading #${st.fileId}",
                    hit?.contactName ?: "Telegram"
                )
            }
    }

    val totalSavedBytes = remember(files) { files.sumOf { it.sizeBytes } }
    val bigFilesCount = remember(files) { files.count { it.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES } }

    val filteredSavedFiles = remember(files, searchQuery, filter, sortLargestFirst) {
        val q = searchQuery.trim()
        val matched = files.filter { item ->
            val matchesQuery = q.isEmpty() || item.displayName.contains(q, ignoreCase = true)
            val mime = item.mimeType.lowercase()
            val matchesCat = when (filter) {
                DownloadCategoryFilter.ALL -> true
                DownloadCategoryFilter.LARGE -> item.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES
                DownloadCategoryFilter.VIDEOS -> mime.startsWith("video/")
                DownloadCategoryFilter.DOCS -> !mime.startsWith("video/") && !mime.startsWith("image/") && !mime.startsWith("audio/")
                DownloadCategoryFilter.MEDIA -> mime.startsWith("image/") || mime.startsWith("audio/") || mime.startsWith("video/")
            }
            matchesQuery && matchesCat
        }
        if (sortLargestFirst) {
            matched.sortedByDescending { it.sizeBytes }
        } else {
            matched.sortedByDescending { it.dateModifiedMillis }
        }
    }

    val filteredAvailable = remember(availableMedia, searchQuery, filter, sortLargestFirst) {
        val q = searchQuery.trim()
        val matched = availableMedia.filter { item ->
            val name = item.mediaFileName.orEmpty()
            val matchesQuery = q.isEmpty() ||
                name.contains(q, ignoreCase = true) ||
                item.contactName.contains(q, ignoreCase = true)
            val isVid = item.mediaTypeName == MessageMediaType.VIDEO.name
            val isDoc = item.mediaTypeName == MessageMediaType.DOCUMENT.name
            val isMedia = isVid ||
                item.mediaTypeName == MessageMediaType.PHOTO.name ||
                item.mediaTypeName == MessageMediaType.AUDIO.name ||
                item.mediaTypeName == MessageMediaType.VOICE_NOTE.name
            val matchesCat = when (filter) {
                DownloadCategoryFilter.ALL -> true
                DownloadCategoryFilter.LARGE -> item.mediaSizeBytes >= LARGE_FILE_THRESHOLD_BYTES
                DownloadCategoryFilter.VIDEOS -> isVid
                DownloadCategoryFilter.DOCS -> isDoc
                DownloadCategoryFilter.MEDIA -> isMedia
            }
            matchesQuery && matchesCat
        }
        if (sortLargestFirst) {
            matched.sortedByDescending { it.mediaSizeBytes }
        } else {
            matched.sortedByDescending { it.sortTimestampMillis }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = navBottom + 104.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Downloads",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        color = cs.onBackground
                    )
                    Text(
                        text = "Saved directly to Downloads/Telegram",
                        fontSize = 13.sp,
                        color = cs.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.springClickable { onRefresh() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh downloads",
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Scan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary
                        )
                    }
                }
            }
        }

        // Live Active Downloads Strip
        item {
            AnimatedVisibility(visible = activeTransfers.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACTIVE TRANSFERS (${activeTransfers.size})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = cs.primary
                        )
                        Text(
                            text = "Max Priority",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF34C759)
                        )
                    }
                    activeTransfers.forEach { (state, fileName, chatTitle) ->
                        ActiveTransferCard(
                            fileName = fileName,
                            chatTitle = chatTitle,
                            fileState = state,
                            onCancel = { onCancelDownload(state.fileId) }
                        )
                    }
                }
            }
        }

        // Storage Summary Pill Card + Segmented Switcher
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = Formatter.formatShortFileSize(context, totalSavedBytes),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Text(
                                text = "${files.size} on device  •  ${availableMedia.size} available  •  $bigFilesCount big",
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.primary.copy(alpha = 0.14f),
                            modifier = Modifier.springClickable { sortLargestFirst = !sortLargestFirst }
                        ) {
                            Text(
                                text = if (sortLargestFirst) "Sort: Largest" else "Sort: Newest",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.background)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            DownloadsHubTab.SAVED to "On Device (${files.size})",
                            DownloadsHubTab.AVAILABLE to "Available (${availableMedia.size})"
                        ).forEach { (tab, title) ->
                            val selected = hubTab == tab
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { hubTab = tab },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) cs.surface else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search + Category Filter Chips
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (hubTab == DownloadsHubTab.SAVED) "Search saved files..." else "Search available files or chats...",
                            fontSize = 14.sp,
                            color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surface,
                        unfocusedContainerColor = cs.surface,
                        focusedBorderColor = cs.primary.copy(alpha = 0.6f),
                        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DownloadCategoryFilter.entries.forEach { cat ->
                        val selected = filter == cat
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) cs.primary else cs.surface,
                            border = if (selected) null else BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.springClickable { filter = cat }
                        ) {
                            Text(
                                text = cat.label,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (hubTab == DownloadsHubTab.AVAILABLE) {
            if (filteredAvailable.isEmpty()) {
                item {
                    EmptyDownloadsCard(
                        title = if (availableMedia.isEmpty()) "No downloadable files indexed yet" else "No matching files",
                        subtitle = if (availableMedia.isEmpty()) {
                            "Open any chat with documents, videos, or audio and they will appear here ready for fast 1-tap download."
                        } else {
                            "Try clearing the filter or search text."
                        }
                    )
                }
            } else {
                items(filteredAvailable, key = { it.messageId }) { hit ->
                    val liveState = fileStates[hit.mediaFileId]
                    val alreadySaved = savedDownloadFileIds.contains(hit.mediaFileId)
                    val localExists = !hit.mediaLocalPath.isNullOrBlank() && File(hit.mediaLocalPath).exists()
                    AvailableMediaRowCard(
                        hit = hit,
                        fileState = liveState,
                        isSavedToDevice = alreadySaved,
                        hasCachedLocal = localExists || (liveState?.isCompleted == true),
                        onDownloadOrSave = { onDownloadAvailableHit(hit) },
                        onCancel = { onCancelDownload(hit.mediaFileId) }
                    )
                }
            }
        } else {
            if (filteredSavedFiles.isEmpty()) {
                item {
                    EmptyDownloadsCard(
                        title = if (files.isEmpty()) "No downloaded files yet" else "No matching files",
                        subtitle = if (files.isEmpty()) {
                            "Tap Get on any video or document, or switch to Available above to download straight into Downloads/Telegram."
                        } else {
                            "Try clearing the filter or search query."
                        }
                    )
                }
            } else {
                items(filteredSavedFiles, key = { it.id }) { file ->
                    DownloadedFileRowCard(
                        file = file,
                        onOpen = { onOpenFile(file) },
                        onDelete = { pendingDelete = file }
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = cs.surface,
            title = { Text("Delete File?", fontWeight = FontWeight.SemiBold, color = cs.onSurface) },
            text = {
                Text(
                    "Remove \"${target.displayName}\" from Downloads/Telegram on device storage?",
                    color = cs.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFile(target)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFFF3B30), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = cs.primary)
                }
            }
        )
    }
}

@Composable
private fun ActiveTransferCard(
    fileName: String,
    chatTitle: String,
    fileState: TelegramFileState,
    onCancel: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val animatedProgress by animateFloatAsState(
        targetValue = fileState.progress.coerceIn(0.02f, 1f),
        label = "activeTransferProgress"
    )
    val speedStr = formatTransferSpeed(fileState.speedBytesPerSec)
    val pct = (fileState.progress * 100f).toInt().coerceIn(0, 100)
    val downloadedText = Formatter.formatShortFileSize(context, fileState.downloadedBytes)
    val totalText = if (fileState.expectedBytes > 0L) {
        Formatter.formatShortFileSize(context, fileState.expectedBytes)
    } else {
        "..."
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(0.7.dp, cs.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(cs.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    IosDownloadIcon(tint = cs.primary, size = 18.dp, withTray = true)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileName,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(chatTitle)
                            append(" • ")
                            append(downloadedText)
                            append(" / ")
                            append(totalText)
                            if (speedStr.isNotEmpty()) {
                                append(" • ")
                                append(speedStr)
                            }
                        },
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFF3B30).copy(alpha = 0.14f),
                    modifier = Modifier.springClickable { onCancel() }
                ) {
                    Text(
                        text = "Stop",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFF3B30),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(cs.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(cs.primary, Color(0xFF30D158))
                                )
                            )
                    )
                }
                Text(
                    text = "$pct%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
            }
        }
    }
}

@Composable
private fun AvailableMediaRowCard(
    hit: DownloadableMediaHit,
    fileState: TelegramFileState?,
    isSavedToDevice: Boolean,
    hasCachedLocal: Boolean,
    onDownloadOrSave: () -> Unit,
    onCancel: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val typeBadgeColor = when (hit.mediaTypeName) {
        MessageMediaType.VIDEO.name -> Color(0xFFFF9500)
        MessageMediaType.AUDIO.name, MessageMediaType.VOICE_NOTE.name -> Color(0xFF34C759)
        MessageMediaType.PHOTO.name -> Color(0xFFAF52DE)
        else -> cs.primary
    }
    val typeShort = when (hit.mediaTypeName) {
        MessageMediaType.VIDEO.name -> "VID"
        MessageMediaType.AUDIO.name -> "AUD"
        MessageMediaType.VOICE_NOTE.name -> "VOX"
        MessageMediaType.PHOTO.name -> "IMG"
        else -> hit.mediaFileName?.substringAfterLast('.', "")?.uppercase()?.take(4)?.ifEmpty { "DOC" } ?: "DOC"
    }
    val fileTitle = hit.mediaFileName?.takeIf { it.isNotBlank() } ?: "$typeShort #${hit.mediaFileId}"
    val sizeStr = if (hit.mediaSizeBytes > 0L) {
        Formatter.formatShortFileSize(context, hit.mediaSizeBytes)
    } else {
        "File"
    }
    val isDownloading = fileState?.isDownloading == true && fileState.isCompleted != true
    val pct = ((fileState?.progress ?: 0f) * 100f).toInt().coerceIn(0, 100)
    val speedStr = formatTransferSpeed(fileState?.speedBytesPerSec ?: 0L)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(typeBadgeColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = typeShort,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = typeBadgeColor
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileTitle,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${hit.contactName}  •  $sizeStr  •  ${LumaTimeFormatter.formatTimestamp(hit.sortTimestampMillis)}",
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when {
                    isDownloading -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFF3B30).copy(alpha = 0.14f),
                            modifier = Modifier.springClickable { onCancel() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Canvas(modifier = Modifier.size(9.dp)) {
                                    drawRoundRect(
                                        color = Color(0xFFFF3B30),
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                        cornerRadius = CornerRadius(2.dp.toPx())
                                    )
                                }
                                Text(
                                    text = "$pct%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF3B30)
                                )
                            }
                        }
                    }
                    isSavedToDevice -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF34C759).copy(alpha = 0.16f),
                            modifier = Modifier.springClickable { onDownloadOrSave() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Saved",
                                    tint = Color(0xFF34C759),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Saved",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF34C759)
                                )
                            }
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.primary,
                            modifier = Modifier.springClickable { onDownloadOrSave() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                IosDownloadIcon(tint = Color.White, size = 14.dp, withTray = true)
                                Text(
                                    text = if (hasCachedLocal) "Save" else "Get",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            if (isDownloading) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val progressAnim by animateFloatAsState(
                        targetValue = (fileState?.progress ?: 0.03f).coerceIn(0.03f, 1f),
                        label = "availProgress"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(cs.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressAnim)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(listOf(cs.primary, Color(0xFF30D158)))
                                )
                        )
                    }
                    if (speedStr.isNotEmpty()) {
                        Text(
                            text = speedStr,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadedFileRowCard(
    file: DownloadedDeviceFile,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val isBig = file.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES
    val mime = file.mimeType.lowercase()
    val badgeColor = when {
        mime.startsWith("video/") -> Color(0xFFFF9500)
        mime.startsWith("image/") -> Color(0xFFAF52DE)
        mime.startsWith("audio/") -> Color(0xFF34C759)
        else -> cs.primary
    }
    val badgeLabel = when {
        mime.startsWith("video/") -> "VID"
        mime.startsWith("image/") -> "IMG"
        mime.startsWith("audio/") -> "AUD"
        else -> file.displayName.substringAfterLast('.', "").uppercase().take(4).ifEmpty { "FILE" }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .springClickable { onOpen() },
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.displayName,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = Formatter.formatShortFileSize(context, file.sizeBytes),
                        fontSize = 12.sp,
                        fontWeight = if (isBig) FontWeight.Bold else FontWeight.Medium,
                        color = if (isBig) Color(0xFFFF9500) else cs.onSurfaceVariant
                    )
                    Text(text = "•", fontSize = 11.sp, color = cs.onSurfaceVariant.copy(alpha = 0.6f))
                    Text(
                        text = LumaTimeFormatter.formatTimestamp(file.dateModifiedMillis),
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.primary.copy(alpha = 0.12f),
                modifier = Modifier.springClickable { onOpen() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Open",
                        tint = cs.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Open",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary
                    )
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color(0xFFFF3B30).copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyDownloadsCard(
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                IosDownloadIcon(tint = cs.primary, size = 24.dp, withTray = true)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = cs.onSurfaceVariant
            )
        }
    }
}
