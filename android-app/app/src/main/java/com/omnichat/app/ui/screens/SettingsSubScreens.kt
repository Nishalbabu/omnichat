package com.omnichat.app.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.integration.telegram.TelegramStorageSummary
import com.omnichat.app.ui.chat.formatFileSize
import com.omnichat.app.ui.theme.Ios18AlertDialog
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.IosDownloadIcon
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.springClickable

private fun formatHourLabel(hour24: Int): String =
    "${hour24.coerceIn(0, 23).toString().padStart(2, '0')}:00"

/**
 * Dedicated Notifications, Sounds, Quiet Hours & Daily Digest sub-page.
 */
@Composable
fun NotificationsSettingsScreen(
    hasNotificationPermission: Boolean,
    customization: LumaCustomization,
    onRequestNotificationPermission: () -> Unit,
    onToggleNotifyPersonal: (Boolean) -> Unit,
    onToggleNotifyGroups: (Boolean) -> Unit,
    onToggleNotifyChannels: (Boolean) -> Unit,
    onToggleNotifyShowPreview: (Boolean) -> Unit,
    onToggleNotifyMentionsOnly: (Boolean) -> Unit,
    onToggleQuietHours: (Boolean) -> Unit,
    onSelectQuietHoursRange: (Int, Int) -> Unit,
    onToggleDailyDigest: (Boolean) -> Unit,
    onSelectDailyDigestHour: (Int) -> Unit,
    onToggleBackgroundLiveSync: (Boolean) -> Unit,
    onToggleInAppSound: (Boolean) -> Unit,
    onSelectInAppTone: (LumaInAppTone) -> Unit,
    onBackClick: () -> Unit
) {
    val tokens = LumaTheme.tokens
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val playableTones = remember { LumaInAppTone.entries.filter { it != LumaInAppTone.OFF } }
    val rowSpacing = (16f * tokens.spacingScale).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        IosPushTopBar(
            title = "Notifications & Sounds",
            backLabel = "Settings",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            if (!hasNotificationPermission) {
                item {
                    IosGroupedCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.Notifications,
                            iconColor = tokens.statusDestructive,
                            title = "Allow System Notifications",
                            subtitle = "Enable Android delivery for incoming messages",
                            trailingBadge = "Enable",
                            onClick = onRequestNotificationPermission
                        )
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Message Alerts")
                    IosGroupedCard {
                        SettingsSwitchRow(
                            title = "Direct Messages",
                            subtitle = "1-on-1 conversations",
                            checked = customization.notifyPersonal,
                            onCheckedChange = onToggleNotifyPersonal
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Group Chats",
                            subtitle = "Multi-member group threads",
                            checked = customization.notifyGroups,
                            onCheckedChange = onToggleNotifyGroups
                        )
                        if (customization.notifyGroups) {
                            SettingsDivider()
                            SettingsSwitchRow(
                                title = "Mentions Only in Groups",
                                subtitle = "Silence routine chatter unless you are @mentioned",
                                checked = customization.notifyMentionsOnlyForGroups,
                                onCheckedChange = onToggleNotifyMentionsOnly
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Channels",
                            subtitle = "Broadcast feeds and announcements",
                            checked = customization.notifyChannels,
                            onCheckedChange = onToggleNotifyChannels
                        )
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Sounds & Lockscreen")
                    IosGroupedCard {
                        SettingsSwitchRow(
                            title = "In-App Chime",
                            subtitle = "Subtle audio feedback while Luma is open",
                            checked = customization.inAppNotificationSound,
                            onCheckedChange = { enabled ->
                                onToggleInAppSound(enabled)
                                if (enabled && customization.inAppTone == LumaInAppTone.OFF) {
                                    onSelectInAppTone(LumaInAppTone.WHATSAPP_POP)
                                }
                            }
                        )
                        if (customization.inAppNotificationSound) {
                            val selectedTone = customization.inAppTone
                                .takeIf { it != LumaInAppTone.OFF }
                                ?: LumaInAppTone.WHATSAPP_POP
                            Ios18SegmentedControl(
                                items = playableTones,
                                selectedItem = selectedTone,
                                labelOf = { it.label },
                                onItemSelected = onSelectInAppTone,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Show Lockscreen Previews",
                            subtitle = "Display sender name and message excerpt on lockscreen",
                            checked = customization.notifyShowPreview,
                            onCheckedChange = onToggleNotifyShowPreview
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Background Live Sync",
                            subtitle = "Keep a lightweight service running for instant delivery",
                            checked = customization.backgroundLiveSyncEnabled,
                            onCheckedChange = onToggleBackgroundLiveSync
                        )
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Schedules & Digest")
                    IosGroupedCard {
                        SettingsSwitchRow(
                            title = "Quiet Hours",
                            subtitle = if (customization.quietHoursEnabled) {
                                "Deliver non-VIP alerts silently ${formatHourLabel(customization.quietHoursStartHour)}–${formatHourLabel(customization.quietHoursEndHour)}"
                            } else {
                                "Automatically silence overnight alerts"
                            },
                            checked = customization.quietHoursEnabled,
                            onCheckedChange = onToggleQuietHours
                        )
                        if (customization.quietHoursEnabled) {
                            Column(
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HourStepperPill(
                                        label = "Starts",
                                        hour24 = customization.quietHoursStartHour,
                                        onHourChange = { next ->
                                            onSelectQuietHoursRange(next, customization.quietHoursEndHour)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    HourStepperPill(
                                        label = "Ends",
                                        hour24 = customization.quietHoursEndHour,
                                        onHourChange = { next ->
                                            onSelectQuietHoursRange(customization.quietHoursStartHour, next)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Daily Unread Digest",
                            subtitle = if (customization.dailyDigestEnabled) {
                                "Summary delivered daily at ${formatHourLabel(customization.dailyDigestHour)}"
                            } else {
                                "One concise recap of unread threads each day"
                            },
                            checked = customization.dailyDigestEnabled,
                            onCheckedChange = onToggleDailyDigest
                        )
                        if (customization.dailyDigestEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(9, 18, 20, 21).forEach { hr ->
                                    val selected = customization.dailyDigestHour == hr
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .springClickable { onSelectDailyDigestHour(hr) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = formatHourLabel(hr),
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) tokens.onAccentContent else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Privacy, Stealth Read, Link Hygiene & App Lock sub-page.
 */
@Composable
fun PrivacySettingsScreen(
    customization: LumaCustomization,
    appLockEnabled: Boolean,
    onConfigureAppLock: () -> Unit,
    onSelectAutoLockTimeout: (Int) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onToggleGhostReadMode: (Boolean) -> Unit,
    onToggleStripTrackingParams: (Boolean) -> Unit,
    onBackClick: () -> Unit
) {
    val tokens = LumaTheme.tokens
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val timeoutOptions = remember { listOf(0, 1, 60, 300) }
    val rowSpacing = (16f * tokens.spacingScale).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        IosPushTopBar(
            title = "Privacy & Stealth",
            backLabel = "Settings",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            item {
                Column {
                    IosSectionLabel("Stealth & Link Hygiene")
                    IosGroupedCard {
                        SettingsSwitchRow(
                            title = "Ghost Mode (Stealth Read)",
                            subtitle = "Browse threads and read messages without sending read receipts or typing states",
                            checked = customization.ghostReadMode,
                            onCheckedChange = onToggleGhostReadMode
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Clean Shared Links",
                            subtitle = "Automatically strip referral and tracking tags from URLs",
                            checked = customization.stripTrackingParams,
                            onCheckedChange = onToggleStripTrackingParams
                        )
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Passcode & Screen Protection")
                    IosGroupedCard {
                        SettingsNavRow(
                            icon = Icons.Rounded.Lock,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = "Passcode & Biometric Lock",
                            trailingText = if (appLockEnabled) "Enabled" else "Off",
                            onClick = onConfigureAppLock
                        )
                        if (appLockEnabled) {
                            SettingsDivider(startPaddingDp = 56)
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Auto-Lock When Backgrounded",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Ios18SegmentedControl(
                                    items = timeoutOptions,
                                    selectedItem = if (customization.autoLockTimeoutSecs in timeoutOptions) {
                                        customization.autoLockTimeoutSecs
                                    } else {
                                        0
                                    },
                                    labelOf = { secs ->
                                        when (secs) {
                                            1 -> "Now"
                                            60 -> "1m"
                                            300 -> "5m"
                                            else -> "Off"
                                        }
                                    },
                                    onItemSelected = onSelectAutoLockTimeout
                                )
                            }
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Screen Capture Protection",
                            subtitle = "Block screenshots and hide chat content in app switcher",
                            checked = customization.flagSecureEnabled,
                            onCheckedChange = onToggleFlagSecure
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Storage, Data Saver, Device Downloads & Cache Optimization sub-page.
 */
@Composable
fun StorageSettingsScreen(
    customization: LumaCustomization,
    storageSummary: TelegramStorageSummary?,
    downloadsCount: Int,
    onToggleDataSaverMode: (Boolean) -> Unit,
    onToggleDirectDownloadStorage: (Boolean) -> Unit,
    onOpenDownloads: () -> Unit,
    onRefreshStorage: () -> Unit,
    onOptimizeStorage: () -> Unit,
    onEraseAllData: () -> Unit,
    onBackClick: () -> Unit
) {
    val tokens = LumaTheme.tokens
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var confirmEraseDialog by remember { mutableStateOf(false) }
    val rowSpacing = (16f * tokens.spacingScale).dp

    LaunchedEffect(Unit) {
        onRefreshStorage()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        IosPushTopBar(
            title = "Storage & Data",
            backLabel = "Settings",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            item {
                Column {
                    IosSectionLabel("Bandwidth & Downloads")
                    IosGroupedCard {
                        SettingsSwitchRow(
                            title = "Data & Battery Saver",
                            subtitle = "Pause automatic GIF, sticker, and media prefetching",
                            checked = customization.dataSaverMode,
                            onCheckedChange = onToggleDataSaverMode
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Save Directly to Downloads",
                            subtitle = "Export saved files straight to your system Downloads folder",
                            checked = customization.saveDownloadsDirectToStorage,
                            onCheckedChange = onToggleDirectDownloadStorage
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsNavRow(
                            icon = Icons.Rounded.Refresh,
                            iconColor = tokens.statusInfo,
                            title = "Downloads Manager",
                            trailingText = downloadsCount.toString(),
                            onClick = onOpenDownloads,
                            customBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(tokens.statusInfo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IosDownloadIcon(tint = Color.White, size = 16.dp)
                                }
                            }
                        )
                    }
                }
            }

            item {
                Column {
                    IosSectionLabel("Local Cache")
                    val storageSubtitle = storageSummary?.let {
                        val totalBytes = it.filesSizeBytes + it.databaseSizeBytes + it.logSizeBytes
                        val sizeStr = formatFileSize(totalBytes).ifBlank { "0 B" }
                        "$sizeStr across ${it.fileCount} cached items"
                    } ?: "Review and compact offline media cache"

                    IosGroupedCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.Delete,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = "Local Media Cache",
                            subtitle = storageSubtitle,
                            trailingBadge = "Optimize",
                            onClick = onOptimizeStorage
                        )
                        SettingsDivider(startPaddingDp = 56)
                        SettingsActionRow(
                            icon = Icons.Rounded.Warning,
                            iconColor = tokens.statusDestructive,
                            title = "Erase All Local Cache",
                            subtitle = "Remove locally cached chats, bookmarks, and reminders",
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { confirmEraseDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (confirmEraseDialog) {
        Ios18AlertDialog(
            title = "Erase Local Cache?",
            message = "This removes cached Telegram chats, messages, saved memories, and reminders stored locally on this device.",
            confirmLabel = "Erase",
            isDestructive = true,
            onDismiss = { confirmEraseDialog = false },
            onConfirm = {
                confirmEraseDialog = false
                onEraseAllData()
            }
        )
    }
}

@Composable
private fun HourStepperPill(
    label: String,
    hour24: Int,
    onHourChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatHourLabel(hour24),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StepCircleChip("-") { onHourChange((hour24 + 23) % 24) }
                StepCircleChip("+") { onHourChange((hour24 + 1) % 24) }
            }
        }
    }
}

@Composable
private fun StepCircleChip(symbol: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .springClickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
