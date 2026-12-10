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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.omnichat.app.data.preferences.ChatMacro
import com.omnichat.app.data.preferences.InboxSwipeAction
import com.omnichat.app.data.preferences.LumaAccent
import com.omnichat.app.data.preferences.LumaAvatarShape
import com.omnichat.app.data.preferences.LumaBubbleFill
import com.omnichat.app.data.preferences.LumaBubbleStyle
import com.omnichat.app.data.preferences.LumaChatHeaderStyle
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.data.preferences.LumaCornerStyle
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaFontFamily
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.data.preferences.LumaTabBarStyle
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.data.preferences.LumaThemePreset
import com.omnichat.app.data.preferences.LumaTimestampStyle
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.ui.theme.Ios18SegmentedControl
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.computeContrastOnAccent
import com.omnichat.app.ui.theme.springClickable

private enum class StudioSection(val label: String) {
    THEMES("Themes"),
    CHAT("Chat & Type"),
    LAYOUT("Layout & Bar"),
    GESTURES("Gestures")
}

/**
 * Luma Customize Studio: sticky live preview paired with organized visual presets,
 * typography, geometry, wallpaper, tab-bar, and gesture controls.
 */
@Composable
fun CustomizeScreen(
    customization: LumaCustomization,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSelectThemeMode: (LumaThemeMode) -> Unit = {},
    onSelectThemePreset: (LumaThemePreset) -> Unit = {},
    onSelectAccent: (LumaAccent) -> Unit,
    onSelectWallpaper: (LumaChatWallpaper) -> Unit,
    onSelectFontFamily: (LumaFontFamily) -> Unit = {},
    onSelectAvatarShape: (LumaAvatarShape) -> Unit = {},
    onSelectBubbleStyle: (LumaBubbleStyle) -> Unit,
    onSelectBubbleFill: (LumaBubbleFill) -> Unit = {},
    onSelectTimestampStyle: (LumaTimestampStyle) -> Unit = {},
    onSelectChatHeaderStyle: (LumaChatHeaderStyle) -> Unit = {},
    onSelectTabBarStyle: (LumaTabBarStyle) -> Unit = {},
    onSelectTextSize: (LumaMessageTextSize) -> Unit,
    onSelectUiDensity: (LumaUiDensity) -> Unit = {},
    onSelectCornerStyle: (LumaCornerStyle) -> Unit = {},
    onToggleReducedMotion: (Boolean) -> Unit = {},
    onToggleCompactRows: (Boolean) -> Unit = {},
    onToggleSwipeToReply: (Boolean) -> Unit,
    onToggleGroupAvatars: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleShowTimeInBubbles: (Boolean) -> Unit = {},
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
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var activeSectionName by rememberSaveable { mutableStateOf(StudioSection.THEMES.name) }
    val activeSection = StudioSection.entries.firstOrNull { it.name == activeSectionName } ?: StudioSection.THEMES
    var showMacroEditor by remember { mutableStateOf(false) }
    val cardSpacing = (16f * tokens.spacingScale).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        IosPushTopBar(
            title = "Customize Studio",
            subtitle = "${customization.themePreset.label} • ${customization.accent.label}",
            backLabel = "Settings",
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChatWallpaperPreviewCard(
                customization = customization,
                isDark = isDark
            )

            Ios18SegmentedControl(
                items = StudioSection.entries,
                selectedItem = activeSection,
                labelOf = { it.label },
                onItemSelected = { activeSectionName = it.name }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 32.dp + navBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(cardSpacing)
        ) {
            when (activeSection) {
                StudioSection.THEMES -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosSectionLabel("1-Tap Studio Presets")
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                items(LumaThemePreset.entries, key = { it.name }) { preset ->
                                    val selected = customization.themePreset == preset
                                    PresetThemeCard(
                                        preset = preset,
                                        isDark = isDark,
                                        selected = selected,
                                        onClick = { onSelectThemePreset(preset) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column {
                            IosSectionLabel("Mode & Accent Ink")
                            IosGroupedCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Ios18SegmentedControl(
                                        items = LumaThemeMode.entries,
                                        selectedItem = customization.themeMode,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectThemeMode
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        LumaAccent.entries.forEach { accent ->
                                            val swatchColor = Color(if (isDark) accent.darkColor else accent.lightColor)
                                            val selected = customization.accent == accent
                                            val scale by animateFloatAsState(
                                                targetValue = if (selected) 1.12f else 1f,
                                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                                label = "accentScale"
                                            )
                                            val ringColor by animateColorAsState(
                                                targetValue = if (selected) swatchColor else Color.Transparent,
                                                label = "accentRing"
                                            )
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .springClickable { onSelectAccent(accent) }
                                                    .padding(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .graphicsLayer {
                                                            scaleX = scale
                                                            scaleY = scale
                                                        }
                                                        .border(2.dp, ringColor, CircleShape)
                                                        .padding(3.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = accent.label,
                                                            tint = computeContrastOnAccent(swatchColor),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = accent.label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column {
                            IosSectionLabel("Atmospheric Chat Wallpaper")
                            IosGroupedCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val accentColor = Color(if (isDark) customization.accent.darkColor else customization.accent.lightColor)
                                    LumaChatWallpaper.entries.chunked(3).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEach { wp ->
                                                val selected = customization.wallpaper == wp
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(MaterialTheme.shapes.small)
                                                        .springClickable { onSelectWallpaper(wp) }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(58.dp)
                                                            .clip(MaterialTheme.shapes.small)
                                                            .border(
                                                                width = if (selected) 2.dp else 0.6.dp,
                                                                color = if (selected) accentColor else tokens.cardBorder,
                                                                shape = MaterialTheme.shapes.small
                                                            )
                                                    ) {
                                                        LumaChatWallpaperLayer(
                                                            wallpaper = wp,
                                                            accentColor = accentColor,
                                                            isDark = isDark
                                                        )
                                                        if (selected) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .padding(4.dp)
                                                                    .size(18.dp)
                                                                    .clip(CircleShape)
                                                                    .background(accentColor),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = null,
                                                                    tint = computeContrastOnAccent(accentColor),
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = wp.label,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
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

                StudioSection.CHAT -> {
                    item {
                        Column {
                            IosSectionLabel("Typography & Sizing")
                            IosGroupedCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LumaFontFamily.entries.forEach { fontOpt ->
                                            val active = customization.fontFamily == fontOpt
                                            val sampleFamily = when (fontOpt) {
                                                LumaFontFamily.SYSTEM -> FontFamily.Default
                                                LumaFontFamily.EDITORIAL -> FontFamily.Serif
                                                LumaFontFamily.MONO -> FontFamily.Monospace
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(MaterialTheme.shapes.small)
                                                    .springClickable { onSelectFontFamily(fontOpt) },
                                                shape = MaterialTheme.shapes.small,
                                                color = if (active) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                },
                                                border = BorderStroke(
                                                    width = if (active) 1.2.dp else 0.5.dp,
                                                    color = if (active) MaterialTheme.colorScheme.primary else tokens.cardBorder
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "Aa",
                                                        fontFamily = sampleFamily,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = fontOpt.label,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Ios18SegmentedControl(
                                        items = LumaMessageTextSize.entries,
                                        selectedItem = customization.textSize,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectTextSize
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column {
                            IosSectionLabel("Bubbles, Timestamps & Header")
                            IosGroupedCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Bubble Geometry",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaBubbleStyle.entries,
                                        selectedItem = customization.bubbleStyle,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectBubbleStyle
                                    )
                                    Text(
                                        text = "Bubble Fill",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaBubbleFill.entries,
                                        selectedItem = customization.bubbleFill,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectBubbleFill
                                    )
                                    Text(
                                        text = "Message Timestamps",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaTimestampStyle.entries,
                                        selectedItem = customization.timestampStyle,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectTimestampStyle
                                    )
                                    Text(
                                        text = "Chat Header Style",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaChatHeaderStyle.entries,
                                        selectedItem = customization.chatHeaderStyle,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectChatHeaderStyle
                                    )
                                }
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Group Member Avatars",
                                    subtitle = "Display sender photo and initials inside group chats",
                                    checked = customization.showGroupAvatars,
                                    onCheckedChange = onToggleGroupAvatars
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "HD Profile Photo Preview",
                                    subtitle = "Open full profile sheet when tapping chat avatars",
                                    checked = customization.highQualityProfilePreview,
                                    onCheckedChange = onToggleHighQualityProfilePreview
                                )
                            }
                        }
                    }
                }

                StudioSection.LAYOUT -> {
                    item {
                        Column {
                            IosSectionLabel("Geometry & Spacing")
                            IosGroupedCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Avatar Shape",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaAvatarShape.entries,
                                        selectedItem = customization.avatarShape,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectAvatarShape
                                    )
                                    Text(
                                        text = "Card & Control Corners",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaCornerStyle.entries,
                                        selectedItem = customization.cornerStyle,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectCornerStyle
                                    )
                                    Text(
                                        text = "Interface Spacing",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaUiDensity.entries,
                                        selectedItem = customization.uiDensity,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectUiDensity
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column {
                            IosSectionLabel("Navigation Bar & Tabs")
                            IosGroupedCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Bottom Bar Style",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Ios18SegmentedControl(
                                        items = LumaTabBarStyle.entries,
                                        selectedItem = customization.tabBarStyle,
                                        labelOf = { it.label },
                                        onItemSelected = onSelectTabBarStyle
                                    )
                                }
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Separate Groups & Channels Tab",
                                    subtitle = "Give communities and channels a dedicated bottom tab",
                                    checked = customization.separateGroupsChannelsTab,
                                    onCheckedChange = onToggleSeparateGroupsTab
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Show Profile Tab",
                                    subtitle = "Pin your account & QR profile tab to the bar",
                                    checked = customization.showProfileTab,
                                    onCheckedChange = onToggleShowProfileTab
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Show Downloads Tab",
                                    subtitle = "Pin device downloads tab to the bottom bar",
                                    checked = customization.showDownloadsTab,
                                    onCheckedChange = onToggleShowDownloadsTab
                                )
                            }
                        }
                    }

                    item {
                        Column {
                            IosSectionLabel("Motion & Haptics")
                            IosGroupedCard {
                                SettingsSwitchRow(
                                    title = "Haptic Feedback",
                                    subtitle = "Crisp tactile clicks on swipes, reactions, and toggles",
                                    checked = customization.hapticsEnabled,
                                    onCheckedChange = onToggleHaptics
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Reduce Motion",
                                    subtitle = "Replace spring transitions with subtle fades",
                                    checked = customization.reducedMotion,
                                    onCheckedChange = onToggleReducedMotion
                                )
                            }
                        }
                    }
                }

                StudioSection.GESTURES -> {
                    item {
                        Column {
                            IosSectionLabel("Inbox Swipes & Chat Behavior")
                            IosGroupedCard {
                                if (onSelectSwipeActions != null) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Swipe Left Action",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Ios18SegmentedControl(
                                            items = InboxSwipeAction.entries,
                                            selectedItem = customization.leftSwipeAction,
                                            labelOf = { it.label.substringBefore(" ") },
                                            onItemSelected = { next ->
                                                onSelectSwipeActions(next, customization.rightSwipeAction)
                                            }
                                        )
                                        Text(
                                            text = "Swipe Right Action",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Ios18SegmentedControl(
                                            items = InboxSwipeAction.entries,
                                            selectedItem = customization.rightSwipeAction,
                                            labelOf = { it.label.substringBefore(" ") },
                                            onItemSelected = { next ->
                                                onSelectSwipeActions(customization.leftSwipeAction, next)
                                            }
                                        )
                                    }
                                    SettingsDivider()
                                }
                                SettingsSwitchRow(
                                    title = "Swipe to Reply",
                                    subtitle = "Drag incoming or outgoing messages right to quote",
                                    checked = customization.swipeToReply,
                                    onCheckedChange = onToggleSwipeToReply
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Clean Chat List",
                                    subtitle = "Hide empty threads with no synced messages",
                                    checked = customization.hideUnstartedChats,
                                    onCheckedChange = onToggleHideUnstartedChats
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = "Context Quick-Reply Chips",
                                    subtitle = "Show 1-tap reply suggestions above composer",
                                    checked = customization.quickReplyBarEnabled,
                                    onCheckedChange = onToggleQuickReplyBar
                                )
                            }
                        }
                    }

                    if (onUpsertMacro != null) {
                        item {
                            Column {
                                IosSectionLabel("Slash Text Macros")
                                IosGroupedCard {
                                    macros.forEachIndexed { idx, macro ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = macro.trigger,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = macro.expansion,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (onDeleteMacro != null) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .springClickable { onDeleteMacro(macro.trigger) }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Delete macro",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (idx < macros.lastIndex) SettingsDivider()
                                    }
                                    if (macros.isNotEmpty()) SettingsDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .springClickable { showMacroEditor = true }
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "+ Add Text Macro",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                IosGroupedCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springClickable(pressedScale = 0.985f, onClick = onResetDefaults)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset Visual Studio to Default",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showMacroEditor && onUpsertMacro != null) {
        var triggerInput by remember { mutableStateOf("/") }
        var expansionInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showMacroEditor = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tokens.dialogBg,
                border = BorderStroke(0.6.dp, tokens.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Add Slash Macro",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = triggerInput,
                        onValueChange = { triggerInput = it },
                        label = { Text("Trigger (e.g. /omw)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expansionInput,
                        onValueChange = { expansionInput = it },
                        label = { Text("Expanded message") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showMacroEditor = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(
                            onClick = {
                                onUpsertMacro(triggerInput, expansionInput)
                                showMacroEditor = false
                            }
                        ) {
                            Text("Save", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetThemeCard(
    preset: LumaThemePreset,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = Color(if (isDark) preset.darkBg else preset.lightBg)
    val surf = Color(if (isDark) preset.darkSurfaceVar else preset.lightSurfaceVar)
    val accent = Color(if (isDark) preset.suggestedAccent.darkColor else preset.suggestedAccent.lightColor)
    val onAccent = computeContrastOnAccent(accent)

    Surface(
        modifier = Modifier
            .width(126.dp)
            .clip(MaterialTheme.shapes.medium)
            .springClickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 0.6.dp,
            color = if (selected) accent else LumaTheme.tokens.cardBorder
        )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .padding(7.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(surf)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .width(62.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(accent)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChatWallpaperPreviewCard(
    customization: LumaCustomization,
    isDark: Boolean
) {
    val tokens = LumaTheme.tokens
    val preset = customization.themePreset
    val accentStart = Color(if (isDark) customization.accent.darkColor else customization.accent.lightColor)
    val accentEnd = Color(if (isDark) customization.accent.bubbleEndDark else customization.accent.bubbleEndLight)
    val onAccent = computeContrastOnAccent(accentStart)
    val incomingBg = Color(if (isDark) preset.darkSurfaceVar else preset.lightSurfaceVar)
    val fontFamily = when (customization.fontFamily) {
        LumaFontFamily.SYSTEM -> FontFamily.Default
        LumaFontFamily.EDITORIAL -> FontFamily.Serif
        LumaFontFamily.MONO -> FontFamily.Monospace
    }

    val baseBubbleDp = when (customization.bubbleStyle) {
        LumaBubbleStyle.IOS_TAIL -> 18f
        LumaBubbleStyle.PILL_SOFT -> 22f
        LumaBubbleStyle.COMPACT -> 11f
    }
    val cornerDp = (baseBubbleDp * customization.cornerStyle.cornerScale).coerceIn(8f, 26f).dp
    val msgGap = (7f * customization.uiDensity.spacingScale).dp
    val outgoingBgModifier = when (customization.bubbleFill) {
        LumaBubbleFill.GRADIENT -> Modifier.background(Brush.linearGradient(listOf(accentStart, accentEnd)))
        LumaBubbleFill.SOLID -> Modifier.background(accentStart)
        LumaBubbleFill.GLASS_TINT -> Modifier.background(accentStart.copy(alpha = if (isDark) 0.24f else 0.16f))
    }
    val outgoingTextColor = if (customization.bubbleFill == LumaBubbleFill.GLASS_TINT) {
        MaterialTheme.colorScheme.onSurface
    } else {
        onAccent
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(156.dp),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(0.6.dp, tokens.cardBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LumaChatWallpaperLayer(
                wallpaper = customization.wallpaper,
                accentColor = accentStart,
                isDark = isDark
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Miniature header bar preview matching ChatHeaderStyle & AvatarShape
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.glassHeaderBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (customization.chatHeaderStyle == LumaChatHeaderStyle.DYNAMIC) {
                        Arrangement.Center
                    } else {
                        Arrangement.Start
                    }
                ) {
                    if (customization.chatHeaderStyle != LumaChatHeaderStyle.MINIMAL) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(tokens.avatarShape)
                                .background(accentStart.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("A", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accentStart)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "Aarav · online",
                        fontSize = 11.5.sp,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(msgGap, Alignment.CenterVertically)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (customization.showGroupAvatars) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(tokens.avatarShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF7D7AFF), Color(0xFF5E5CE6)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("A", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                            border = BorderStroke(0.6.dp, tokens.incomingBubbleBorder),
                            modifier = Modifier.widthIn(max = 228.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                                Text(
                                    text = "Custom studio preview feels crisp!",
                                    fontFamily = fontFamily,
                                    fontSize = (customization.textSize.spValue - 1f).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 236.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = cornerDp,
                                        topEnd = cornerDp,
                                        bottomStart = cornerDp,
                                        bottomEnd = if (customization.bubbleStyle == LumaBubbleStyle.IOS_TAIL) 4.dp else cornerDp
                                    )
                                )
                                .then(outgoingBgModifier)
                                .then(
                                    if (customization.bubbleFill == LumaBubbleFill.GLASS_TINT) {
                                        Modifier.border(
                                            0.7.dp,
                                            accentStart.copy(alpha = 0.45f),
                                            RoundedCornerShape(
                                                topStart = cornerDp,
                                                topEnd = cornerDp,
                                                bottomStart = cornerDp,
                                                bottomEnd = if (customization.bubbleStyle == LumaBubbleStyle.IOS_TAIL) 4.dp else cornerDp
                                            )
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            if (customization.timestampStyle == LumaTimestampStyle.BELOW) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Designed uniquely for Luma",
                                        fontFamily = fontFamily,
                                        fontSize = (customization.textSize.spValue - 1f).sp,
                                        color = outgoingTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "19:20 ✓✓",
                                        fontSize = 9.5.sp,
                                        color = outgoingTextColor.copy(alpha = 0.78f),
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Designed uniquely for Luma",
                                        fontFamily = fontFamily,
                                        fontSize = (customization.textSize.spValue - 1f).sp,
                                        color = outgoingTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (customization.timestampStyle == LumaTimestampStyle.INLINE) {
                                        Text(
                                            text = "19:20",
                                            fontSize = 9.5.sp,
                                            color = outgoingTextColor.copy(alpha = 0.78f)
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
    val preset = LumaTheme.tokens.preset
    val baseBg = Color(if (isDark) preset.darkBg else preset.lightBg)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        when (wallpaper) {
            LumaChatWallpaper.CLASSIC -> Unit
            LumaChatWallpaper.AURORA_MESH -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val orbRadius = maxOf(w, h) * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.18f, h * 0.18f),
                            radius = orbRadius
                        ),
                        radius = orbRadius,
                        center = Offset(w * 0.18f, h * 0.18f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF5E5CE6).copy(alpha = if (isDark) 0.18f else 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.78f),
                            radius = orbRadius * 0.9f
                        ),
                        radius = orbRadius * 0.9f,
                        center = Offset(w * 0.88f, h * 0.78f)
                    )
                }
            }
            LumaChatWallpaper.AURA -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = maxOf(size.width, size.height) * 0.85f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                baseBg
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.42f),
                            radius = radius
                        )
                    )
                }
            }
            LumaChatWallpaper.MIDNIGHT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color(preset.darkSurface),
                                        accentColor.copy(alpha = 0.08f).compositeOver(baseBg),
                                        baseBg
                                    )
                                } else {
                                    listOf(
                                        accentColor.copy(alpha = 0.09f).compositeOver(baseBg),
                                        baseBg
                                    )
                                }
                            )
                        )
                )
            }
            LumaChatWallpaper.TOPOGRAPHIC -> {
                val lineColor = if (isDark) {
                    accentColor.copy(alpha = 0.14f)
                } else {
                    accentColor.copy(alpha = 0.11f)
                }
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val strokeW = 1.dp.toPx()
                            val path = Path()
                            val bands = 6
                            val stepY = size.height / bands
                            for (i in 1 until bands) {
                                val y = i * stepY
                                path.moveTo(0f, y)
                                path.cubicTo(
                                    size.width * 0.28f,
                                    y - stepY * 0.45f,
                                    size.width * 0.72f,
                                    y + stepY * 0.45f,
                                    size.width,
                                    y - stepY * 0.12f
                                )
                            }
                            onDrawBehind {
                                drawPath(path = path, color = lineColor, style = Stroke(width = strokeW))
                            }
                        }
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

private fun Color.compositeOver(background: Color): Color {
    val fgA = alpha
    val invA = 1f - fgA
    return Color(
        red = red * fgA + background.red * invA,
        green = green * fgA + background.green * invA,
        blue = blue * fgA + background.blue * invA,
        alpha = 1f
    )
}
