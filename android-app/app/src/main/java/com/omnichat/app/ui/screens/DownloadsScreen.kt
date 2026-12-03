package com.omnichat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.integration.telegram.DownloadedDeviceFile
import com.omnichat.app.ui.chat.LumaTimeFormatter
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18CollapsingHeader
import com.omnichat.app.ui.theme.Ios18SearchField
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.IosDownloadIcon
import com.omnichat.app.ui.theme.springClickable

enum class DownloadCategoryFilter(val label: String) {
    ALL("All"),
    LARGE("Big (5MB+)"),
    VIDEOS("Videos"),
    DOCS("Docs"),
    MEDIA("Media")
}

private const val LARGE_FILE_THRESHOLD_BYTES = 5L * 1024L * 1024L

/**
 * Device-storage Downloads hub displaying files saved directly to `Downloads/Telegram`,
 * optimized to spot and manage large downloads quickly.
 */
@Composable
fun DownloadsScreen(
    files: List<DownloadedDeviceFile>,
    onRefresh: () -> Unit,
    onOpenFile: (DownloadedDeviceFile) -> Unit,
    onDeleteFile: (DownloadedDeviceFile) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(DownloadCategoryFilter.ALL) }
    var sortLargestFirst by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<DownloadedDeviceFile?>(null) }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    val filteredFiles = remember(files, searchQuery, filter, sortLargestFirst) {
        val q = searchQuery.trim()
        files.filter { file ->
            val matchesQuery = q.isEmpty() || file.displayName.contains(q, ignoreCase = true)
            val mime = file.mimeType.lowercase()
            val matchesCat = when (filter) {
                DownloadCategoryFilter.ALL -> true
                DownloadCategoryFilter.LARGE -> file.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES
                DownloadCategoryFilter.VIDEOS -> mime.startsWith("video/")
                DownloadCategoryFilter.DOCS -> !mime.startsWith("video/") && !mime.startsWith("image/") && !mime.startsWith("audio/")
                DownloadCategoryFilter.MEDIA -> mime.startsWith("image/") || mime.startsWith("audio/")
            }
            matchesQuery && matchesCat
        }.let { list ->
            if (sortLargestFirst) {
                list.sortedByDescending { it.sizeBytes }
            } else {
                list.sortedByDescending { it.dateModifiedMillis }
            }
        }
    }

    val totalBytes = remember(files) { files.sumOf { it.sizeBytes } }
    val largeCount = remember(files) { files.count { it.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES } }

    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 28
        }
    }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Ios18CollapsingHeader(
            title = "Downloads",
            subtitle = if (!isCollapsed) "Downloads/Telegram" else null,
            isCollapsed = isCollapsed,
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .springClickable(pressedScale = 0.92f) {
                                sortLargestFirst = !sortLargestFirst
                            }
                            .clip(CircleShape),
                        shape = CircleShape,
                        color = if (sortLargestFirst) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                        }
                    ) {
                        Text(
                            text = if (sortLargestFirst) "Largest" else "Newest",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sortLargestFirst) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .springClickable(pressedScale = 0.9f, onClick = onRefresh)
                            .clip(CircleShape),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh downloads",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp + navBottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "downloads_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Ios18SearchField(
                        query = searchQuery,
                        placeholder = "Search downloaded files",
                        onQueryChange = { searchQuery = it }
                    )
                    Ios18SegmentedControl(
                        items = DownloadCategoryFilter.entries,
                        selectedItem = filter,
                        labelOf = { entry ->
                            if (entry == DownloadCategoryFilter.LARGE && largeCount > 0) {
                                "Big ($largeCount)"
                            } else {
                                entry.label
                            }
                        },
                        onItemSelected = { filter = it }
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${files.size} saved files • ${formatReadableBytes(totalBytes)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Saved directly in Downloads/Telegram (no duplicate app cache)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (filteredFiles.isEmpty()) {
                item(key = "downloads_empty") {
                    InfoCard(
                        title = if (files.isEmpty()) "No Device Downloads Yet" else "No Matching Files",
                        body = if (files.isEmpty()) {
                            "Download any document, video, audio, or photo in a chat. It saves directly to Downloads/Telegram and appears here."
                        } else {
                            "Try clearing the filter or search query."
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(filteredFiles, key = { it.id }) { file ->
                    val isLarge = file.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES
                    val ext = file.displayName.substringAfterLast('.', "").uppercase().take(4)
                    val isVideo = file.mimeType.startsWith("video/", ignoreCase = true)
                    val dateLabel = remember(file.dateModifiedMillis) {
                        if (file.dateModifiedMillis > 0L) {
                            LumaTimeFormatter.formatTimestamp(file.dateModifiedMillis)
                        } else ""
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .springClickable(pressedScale = 0.985f) { onOpenFile(file) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(42.dp),
                                shape = CircleShape,
                                color = if (isLarge) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        isVideo -> Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        ext.isNotBlank() -> Text(
                                            text = ext,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                        else -> IosDownloadIcon(
                                            tint = MaterialTheme.colorScheme.primary,
                                            size = 19.dp,
                                            withTray = true
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = file.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isLarge) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        }
                                    ) {
                                        Text(
                                            text = formatReadableBytes(file.sizeBytes),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isLarge) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isLarge) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    if (dateLabel.isNotBlank()) {
                                        Text(
                                            text = "• $dateLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { pendingDelete = file },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete from device storage",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        Ios18AlertDialog(
            title = "Delete Download?",
            message = "Remove \"${target.displayName}\" from your device Downloads/Telegram folder?",
            confirmLabel = "Delete",
            isDestructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                val removing = target
                pendingDelete = null
                onDeleteFile(removing)
            }
        )
    }
}

private fun formatReadableBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
