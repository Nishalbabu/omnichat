package com.omnichat.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.data.preferences.ChatMacro
import com.omnichat.app.data.preferences.InboxSwipeAction
import com.omnichat.app.data.preferences.LumaAccent
import com.omnichat.app.data.preferences.LumaBubbleStyle
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.data.preferences.LumaCornerStyle
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.OmniChatColors
import com.omnichat.app.ui.theme.springClickable

/**
 * Full iOS 18 Customization Studio allowing live tuning of accent colors,
 * chat wallpapers, bubble geometry, message text size, gestures, and layout density.
 */
@Composable
fun CustomizeScreen(
    customization: LumaCustomization,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectThemeMode: (LumaThemeMode) -> Unit = {},
    onSelectAccent: (LumaAccent) -> Unit,
    onSelectWallpaper: (LumaChatWallpaper) -> Unit,
    onSelectBubbleStyle: (LumaBubbleStyle) -> Unit,
    onSelectTextSize: (LumaMessageTextSize) -> Unit,
    onSelectUiDensity: (LumaUiDensity) -> Unit = {},
    onSelectCornerStyle: (LumaCornerStyle) -> Unit = {},
    onToggleReducedMotion: (Boolean) -> Unit = {},
    onToggleCompactRows: (Boolean) -> Unit,
    onToggleSwipeToReply: (Boolean) -> Unit,
    onToggleGroupAvatars: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleShowTimeInBubbles: (Boolean) -> Unit,
    onToggleSeparateGroupsTab: (Boolean) -> Unit = {},
    onToggleShowDownloadsTab: (Boolean) -> Unit = {},
    onToggleShowProfileTab: (Boolean) -> Unit = {},
    onToggleDirectDownloadStorage: (Boolean) -> Unit = {},
    onToggleHideUnstartedChats: (Boolean) -> Unit = {},
    onToggleAnimateDpOnScroll: (Boolean) -> Unit = {},
    onToggleShowChatBackLabel: (Boolean) -> Unit = {},
    onToggleHighQualityProfilePreview: (Boolean) -> Unit = {},
    onToggleQuickReplyBar: (Boolean) -> Unit = {},
    macros: List<ChatMacro> = emptyList(),
    onSelectSwipeActions: ((InboxSwipeAction, InboxSwipeAction) -> Unit)? = null,
    onUpsertMacro: ((String, String) -> Unit)? = null,
    onDeleteMacro: ((String) -> Unit)? = null,
    onResetDefaults: () -> Unit,
    onBackClick: () -> Unit
) {
    val tokens = LumaTheme.tokens
    val isDark = tokens.isDark
    val headerBg = tokens.glassHeaderBg
    var showMacroEditor by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = headerBg,
                tonalElevation = 0.dp
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .springClickable(pressedScale = 0.92f, onClick = onBackClick)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "Settings",
                                fontSize = 16.5.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Personalize Luma",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Live chat preview reacting immediately to every option below
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Live Preview")
                    ChatWallpaperPreviewCard(customization = customization, isDark = isDark)
                }
            }

            // Accent & Theme
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Theme & Accent Color")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            Text(
                                text = "Appearance Mode",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp)
                            )
                            Ios18SegmentedControl(
                                items = LumaThemeMode.entries,
                                selectedItem = customization.themeMode,
                                labelOf = { it.label },
                                onItemSelected = onSelectThemeMode,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LumaAccent.entries.forEach { accent ->
                                    val selected = customization.accent == accent
                                    val swatchColor = Color(if (isDark) accent.darkColor else accent.lightColor)
                                    val scale by animateFloatAsState(
                                        targetValue = if (selected) 1.12f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "swatchScale"
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.springClickable(pressedScale = 0.88f) {
                                            onSelectAccent(accent)
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                }
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(2.dp, Color.White, CircleShape)
                                                    } else {
                                                        Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = accent.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = accent.label,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Chat Wallpaper
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Chat Wallpaper")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Ios18SegmentedControl(
                            items = LumaChatWallpaper.entries,
                            selectedItem = customization.wallpaper,
                            labelOf = { it.label },
                            onItemSelected = onSelectWallpaper,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            // Bubble Style & Text Size
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Bubbles & Text Size")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Bubble Geometry",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                            Ios18SegmentedControl(
                                items = LumaBubbleStyle.entries,
                                selectedItem = customization.bubbleStyle,
                                labelOf = { it.label },
                                onItemSelected = onSelectBubbleStyle
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 2.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "Message Font Size",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                            Ios18SegmentedControl(
                                items = LumaMessageTextSize.entries,
                                selectedItem = customization.textSize,
                                labelOf = { it.label },
                                onItemSelected = onSelectTextSize
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 2.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "Interface Density",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                            Ios18SegmentedControl(
                                items = LumaUiDensity.entries,
                                selectedItem = customization.uiDensity,
                                labelOf = { it.label },
                                onItemSelected = onSelectUiDensity
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 2.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "Corner Radius",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                            Ios18SegmentedControl(
                                items = LumaCornerStyle.entries,
                                selectedItem = customization.cornerStyle,
                                labelOf = { it.label },
                                onItemSelected = onSelectCornerStyle
                            )
                        }
                    }
                }
            }

            // Gestures & Comfort Toggles
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Gestures & Layout")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            CustomizeSwitchRow(
                                title = "Swipe Left-to-Right to Reply",
                                subtitle = "Slide any bubble rightward to quote reply",
                                checked = customization.swipeToReply,
                                onCheckedChange = onToggleSwipeToReply
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Group Member Avatars",
                                subtitle = "Show sender avatar beside group messages",
                                checked = customization.showGroupAvatars,
                                onCheckedChange = onToggleGroupAvatars
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Compact Chat Rows",
                                subtitle = "Fit more conversations in Chats list",
                                checked = customization.compactRows,
                                onCheckedChange = onToggleCompactRows
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Message Timestamps",
                                subtitle = "Show delivery time inside bubbles",
                                checked = customization.showTimeInBubbles,
                                onCheckedChange = onToggleShowTimeInBubbles
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Haptic Feedback",
                                subtitle = "Tactile taps on gestures and menus",
                                checked = customization.hapticsEnabled,
                                onCheckedChange = onToggleHaptics
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Reduce Motion",
                                subtitle = "Minimize spring & slide transitions",
                                checked = customization.reducedMotion,
                                onCheckedChange = onToggleReducedMotion
                            )
                        }
                    }
                }
            }

            // Tabs, Downloads & Chat Cleanliness
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Tabs, Downloads & Chats")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            CustomizeSwitchRow(
                                title = "Separate Groups & Channels Tab",
                                subtitle = "Off merges Direct, Groups & Channels into Chats",
                                checked = customization.separateGroupsChannelsTab,
                                onCheckedChange = onToggleSeparateGroupsTab
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Profile Tab in Pill",
                                subtitle = "Edit DP, Name, Bio, Username & Date of Birth",
                                checked = customization.showProfileTab,
                                onCheckedChange = onToggleShowProfileTab
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Downloads Tab in Pill",
                                subtitle = "Show Active progress, Available list & Saved files",
                                checked = customization.showDownloadsTab,
                                onCheckedChange = onToggleShowDownloadsTab
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Direct Device Storage",
                                subtitle = "Save downloads straight to Downloads/Telegram",
                                checked = customization.saveDownloadsDirectToStorage,
                                onCheckedChange = onToggleDirectDownloadStorage
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Clean Chat List",
                                subtitle = "Hide empty or unstarted contact suggestions",
                                checked = customization.hideUnstartedChats,
                                onCheckedChange = onToggleHideUnstartedChats
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Smart Quick-Reply Chips",
                                subtitle = "Show 1-tap reply chips when composer is empty",
                                checked = customization.quickReplyBarEnabled,
                                onCheckedChange = onToggleQuickReplyBar
                            )
                        }
                    }
                }
            }

            // Header Animation & Profile Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizeSectionHeader("Header & Profile Preview")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column {
                            CustomizeSwitchRow(
                                title = "Animate DP Left on Scroll",
                                subtitle = "Move DP left & align name straight while scrolling",
                                checked = customization.animateDpOnChatScroll,
                                onCheckedChange = onToggleAnimateDpOnScroll
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "Show \"Chats\" Back Label",
                                subtitle = "Display text beside back navigation arrow",
                                checked = customization.showChatBackLabel,
                                onCheckedChange = onToggleShowChatBackLabel
                            )
                            CustomizeDivider()
                            CustomizeSwitchRow(
                                title = "HD Profile Photo Preview",
                                subtitle = "Tap any DP for enlarged preview & Call/Info actions",
                                checked = customization.highQualityProfilePreview,
                                onCheckedChange = onToggleHighQualityProfilePreview
                            )
                        }
                    }
                }
            }

            // Swipe Gestures & Quick Macros
            if (onSelectSwipeActions != null || onUpsertMacro != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomizeSectionHeader("Power Gestures & Macros")
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (onSelectSwipeActions != null) {
                                    Text(
                                        text = "Inbox Swipe Left",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Ios18SegmentedControl(
                                        items = InboxSwipeAction.entries,
                                        selectedItem = customization.leftSwipeAction,
                                        labelOf = { it.label.substringBefore(" /") },
                                        onItemSelected = { left -> onSelectSwipeActions(left, customization.rightSwipeAction) }
                                    )
                                    Text(
                                        text = "Inbox Swipe Right",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Ios18SegmentedControl(
                                        items = InboxSwipeAction.entries,
                                        selectedItem = customization.rightSwipeAction,
                                        labelOf = { it.label.substringBefore(" /") },
                                        onItemSelected = { right -> onSelectSwipeActions(customization.leftSwipeAction, right) }
                                    )
                                }
                                if (onUpsertMacro != null) {
                                    CustomizeDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Text Macros (${macros.size})",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "+ Add Macro",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.springClickable { showMacroEditor = true }
                                        )
                                    }
                                    macros.forEach { macro ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = macro.trigger,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = macro.expansion,
                                                    fontSize = 12.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            if (onDeleteMacro != null) {
                                                Text(
                                                    text = "Remove",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier
                                                        .padding(start = 8.dp)
                                                        .springClickable { onDeleteMacro(macro.trigger) }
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

            // Reset option
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable(pressedScale = 0.985f, onClick = onResetDefaults),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset Style to Default",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showMacroEditor && onUpsertMacro != null) {
        var triggerInput by remember { mutableStateOf("/") }
        var expansionInput by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showMacroEditor = false },
            title = { Text("Add Text Macro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = triggerInput,
                        onValueChange = { triggerInput = it },
                        label = { Text("Trigger (e.g. /omw)") },
                        singleLine = true
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = expansionInput,
                        onValueChange = { expansionInput = it },
                        label = { Text("Expanded message") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        onUpsertMacro(triggerInput, expansionInput)
                        showMacroEditor = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showMacroEditor = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ChatWallpaperPreviewCard(
    customization: LumaCustomization,
    isDark: Boolean
) {
    val accentStart = Color(if (isDark) customization.accent.darkColor else customization.accent.lightColor)
    val accentEnd = Color(if (isDark) customization.accent.bubbleEndDark else customization.accent.bubbleEndLight)
    val incomingBg = if (isDark) OmniChatColors.IncomingBubbleDark else OmniChatColors.IncomingBubbleLight

    val cornerDp = when (customization.bubbleStyle) {
        LumaBubbleStyle.IOS_TAIL -> 18.dp
        LumaBubbleStyle.PILL_SOFT -> 22.dp
        LumaBubbleStyle.COMPACT -> 10.dp
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LumaChatWallpaperLayer(
                wallpaper = customization.wallpaper,
                accentColor = accentStart,
                isDark = isDark
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (customization.showGroupAvatars) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF7D7AFF), Color(0xFF5E5CE6)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("A", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = cornerDp,
                            topEnd = cornerDp,
                            bottomEnd = cornerDp,
                            bottomStart = if (customization.bubbleStyle == LumaBubbleStyle.IOS_TAIL) 4.dp else cornerDp
                        ),
                        color = incomingBg,
                        modifier = Modifier.widthIn(max = 220.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            if (customization.showGroupAvatars) {
                                Text(
                                    text = "Aarav",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentStart
                                )
                            }
                            Text(
                                text = "Swipe right to reply looks smooth!",
                                fontSize = customization.textSize.spValue.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = cornerDp,
                                    topEnd = cornerDp,
                                    bottomStart = cornerDp,
                                    bottomEnd = if (customization.bubbleStyle == LumaBubbleStyle.IOS_TAIL) 4.dp else cornerDp
                                )
                            )
                            .background(Brush.linearGradient(listOf(accentStart, accentEnd)))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Loving Luma on iOS 18 style",
                                fontSize = customization.textSize.spValue.sp,
                                color = Color.White
                            )
                            if (customization.showTimeInBubbles) {
                                Text(
                                    text = "19:20",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared dynamic chat wallpaper layer used in both ChatScreen and CustomizeScreen live preview.
 */
@Composable
fun LumaChatWallpaperLayer(
    wallpaper: LumaChatWallpaper,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val baseBg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        when (wallpaper) {
            LumaChatWallpaper.CLASSIC -> Unit
            LumaChatWallpaper.AURA -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    baseBg
                                ),
                                radius = 1100f
                            )
                        )
                )
            }
            LumaChatWallpaper.MIDNIGHT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF131826), Color(0xFF07090E))
                                } else {
                                    listOf(Color(0xFFE7ECF8), Color(0xFFF6F7FB))
                                }
                            )
                        )
                )
            }
            LumaChatWallpaper.DOTTED -> {
                val dotColor = if (isDark) Color(0x1EFFFFFF) else Color(0x1C000000)
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val step = 22.dp.toPx()
                            val strokePx = 2.4.dp.toPx()
                            val cols = ((size.width / step).toInt() + 1).coerceAtLeast(1)
                            val rows = ((size.height / step).toInt() + 1).coerceAtLeast(1)
                            val points = ArrayList<Offset>(cols * rows)
                            var y = step / 2f
                            while (y < size.height) {
                                var x = step / 2f
                                while (x < size.width) {
                                    points.add(Offset(x, y))
                                    x += step
                                }
                                y += step
                            }
                            onDrawBehind {
                                drawPoints(
                                    points = points,
                                    pointMode = PointMode.Points,
                                    color = dotColor,
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun CustomizeSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        modifier = Modifier.padding(start = 14.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CustomizeDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 14.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun CustomizeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val activeTrack by animateColorAsState(
        targetValue = Color(0xFF30D158),
        label = "switchTrack"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = activeTrack,
                checkedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
