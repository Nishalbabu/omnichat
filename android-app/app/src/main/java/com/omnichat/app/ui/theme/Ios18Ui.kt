package com.omnichat.app.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.data.preferences.LumaTabBarStyle
import kotlin.math.roundToInt

enum class LumaTabVectorGlyph {
    NONE,
    CHATS,
    GROUPS_CHANNELS,
    DOWNLOADS,
    PROFILE
}

data class IosTabDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val customGlyph: LumaTabVectorGlyph = LumaTabVectorGlyph.NONE
)

/**
 * Detached frosted iOS 18 floating pill tab bar with an animated sliding active capsule
 * and bouncy icon scaling.
 */
@Composable
fun Ios18FloatingTabBar(
    tabs: List<IosTabDestination>,
    currentRoute: String?,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedFraction: Float? = null
) {
    if (tabs.isEmpty()) return
    val tokens = LumaTheme.tokens
    val tabBarStyle = tokens.tabBarStyle
    val glassBg = tokens.glassBarBg
    val activeThumbBg = tokens.glassThumbBg
    val rimColor = tokens.glassRim

    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val clampedFraction = selectedFraction?.coerceIn(0f, (tabs.size - 1).toFloat())
    val activeIndex = clampedFraction?.roundToInt() ?: selectedIndex
    val isDocked = tabBarStyle == LumaTabBarStyle.DOCKED_BAR
    val isCompactIcons = tabBarStyle == LumaTabBarStyle.COMPACT_ICONS

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isDocked) {
                    Modifier
                } else {
                    Modifier
                        .navigationBarsPadding()
                        .padding(
                            horizontal = if (isCompactIcons) 36.dp else 16.dp,
                            vertical = 10.dp
                        )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val containerShape = when {
            isDocked -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            else -> RoundedCornerShape(34.dp)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = containerShape,
            color = glassBg,
            border = BorderStroke(0.7.dp, rimColor),
            shadowElevation = if (isDocked) 8.dp else 14.dp
        ) {
            val baseHeight = if (isCompactIcons) 54f else 62f
            val tabBarHeight = (baseHeight * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)).dp
            Column(
                modifier = if (isDocked) Modifier.navigationBarsPadding() else Modifier
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tabBarHeight)
                        .padding(4.dp)
                ) {
                    val segmentWidth = maxWidth / tabs.size
                    val thumbOffset by animateDpAsState(
                        targetValue = segmentWidth * selectedIndex,
                        animationSpec = if (tokens.reducedMotion) snap() else spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabThumbSlide"
                    )

                    val thumbModifier = if (clampedFraction != null) {
                        Modifier.offset {
                            IntOffset((segmentWidth * clampedFraction).roundToPx(), 0)
                        }
                    } else {
                        Modifier.offset(x = thumbOffset)
                    }

                    // Sliding active pill thumb
                    Box(
                        modifier = thumbModifier
                            .width(segmentWidth)
                            .fillMaxHeight()
                            .clip(if (isDocked) MaterialTheme.shapes.large else RoundedCornerShape(30.dp))
                            .background(activeThumbBg)
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = index == activeIndex
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected && !tokens.reducedMotion) 1.12f else 1f,
                                animationSpec = if (tokens.reducedMotion) snap() else spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tabIconScale"
                            )
                            val tint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                label = "tabTint"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics(mergeDescendants = true) {
                                        this.role = Role.Tab
                                        this.selected = isSelected
                                        this.contentDescription = if (tab.badgeCount > 0) {
                                            "${tab.label}, ${tab.badgeCount} unread"
                                        } else {
                                            tab.label
                                        }
                                    }
                                    .springClickable(pressedScale = 0.92f) { onSelectTab(tab.route) }
                                    .padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    val glyphModifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                    val iconDp = if (isCompactIcons) 24.dp else 22.dp
                                    when (tab.customGlyph) {
                                        LumaTabVectorGlyph.CHATS -> IosChatsIcon(
                                            tint = tint,
                                            filled = isSelected,
                                            size = iconDp,
                                            modifier = glyphModifier
                                        )
                                        LumaTabVectorGlyph.GROUPS_CHANNELS -> IosGroupsIcon(
                                            tint = tint,
                                            size = iconDp,
                                            modifier = glyphModifier
                                        )
                                        LumaTabVectorGlyph.DOWNLOADS -> IosDownloadIcon(
                                            tint = tint,
                                            size = iconDp - 1.dp,
                                            withTray = true,
                                            modifier = glyphModifier
                                        )
                                        LumaTabVectorGlyph.PROFILE -> IosProfileIcon(
                                            tint = tint,
                                            size = iconDp,
                                            modifier = glyphModifier
                                        )
                                        LumaTabVectorGlyph.NONE -> Icon(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier
                                                .size(iconDp)
                                                .then(glyphModifier)
                                        )
                                    }
                                    if (tab.badgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 10.dp, y = (-4).dp)
                                                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                                .clip(CircleShape)
                                                .background(tokens.statusDestructive)
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString(),
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 11.sp
                                            )
                                        }
                                    }
                                }
                                if (!isCompactIcons) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = tint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

/**
 * Authentic iOS 18 collapsing navigation header (Large Title smoothly transitioning
 * into a centered compact translucent navigation bar on scroll).
 */
@Composable
fun Ios18CollapsingHeader(
    title: String,
    isCollapsed: Boolean,
    subtitle: String? = null,
    statusDotColor: Color? = null,
    statusPulseAlpha: Float = 1f,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LumaTheme.tokens
    val headerBg by animateColorAsState(
        targetValue = if (isCollapsed) {
            tokens.glassHeaderBg
        } else {
            MaterialTheme.colorScheme.background
        },
        label = "headerBg"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        // Compact nav strip (shows centered title when collapsed, actions always cleanly pinned top-right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 16.dp)
        ) {
            if (!subtitle.isNullOrBlank() && !isCollapsed) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (statusDotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer { alpha = statusPulseAlpha }
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isCollapsed,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.25).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (trailingContent != null) {
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    trailingContent()
                }
            }
        }

        // Large iOS 18 title row when near top
        AnimatedVisibility(visible = !isCollapsed) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 10.dp)
            )
        }

        if (isCollapsed) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * Pure iOS 18 rounded search bar with sliding System Blue "Cancel" action on focus.
 */
@Composable
fun Ios18SearchField(
    query: String,
    placeholder: String = "Search",
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    val showCancel = isFocused || query.isNotEmpty()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(11.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                            .springClickable(pressedScale = 0.85f) { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showCancel,
            enter = slideInHorizontally { it / 2 } + fadeIn(),
            exit = slideOutHorizontally { it / 2 } + fadeOut()
        ) {
            Text(
                text = "Cancel",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 10.dp)
                    .springClickable(pressedScale = 0.92f) {
                        onQueryChange("")
                        focusManager.clearFocus()
                    }
            )
        }
    }
}

/**
 * Authentic iOS 18 UISegmentedControl with smooth sliding elevated pill thumb.
 */
@Composable
fun <T> Ios18SegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val tokens = LumaTheme.tokens
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val thumbBg = if (tokens.isDark) tokens.glassThumbBg else MaterialTheme.colorScheme.surface
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    val controlHeight = (34f * LocalDensity.current.fontScale.coerceIn(1f, 1.35f)).dp
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(MaterialTheme.shapes.small)
            .background(trackBg)
            .height(controlHeight)
            .padding(2.dp)
    ) {
        val segmentWidth = maxWidth / items.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = if (tokens.reducedMotion) snap() else spring(
                dampingRatio = 0.84f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "segmentedThumb"
        )

        Surface(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight(),
            shape = MaterialTheme.shapes.extraSmall,
            color = thumbBg,
            shadowElevation = if (tokens.isDark) 0.dp else 2.dp
        ) {}

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val active = item == selectedItem
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            role = Role.Tab
                            selected = active
                        }
                        .springClickable(pressedScale = 0.96f) { onItemSelected(item) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (active) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
                if (index < items.lastIndex && index != selectedIndex && index + 1 != selectedIndex) {
                    Box(
                        modifier = Modifier
                            .width(0.6.dp)
                            .height(14.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

data class Ios18SheetAction(
    val label: String,
    val subtitle: String? = null,
    val isDestructive: Boolean = false,
    val isPrimary: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Detached iOS 18 Action Sheet: rounded grouped options card + separate bold "Cancel" card below.
 */
@Composable
fun Ios18ActionSheet(
    title: String? = null,
    subtitle: String? = null,
    actions: List<Ios18SheetAction>,
    headerContent: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tokens = LumaTheme.tokens
    val sheetBg = tokens.sheetBg

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.scrimBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (headerContent != null) {
                        headerContent()
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        color = sheetBg
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (!title.isNullOrBlank() || !subtitle.isNullOrBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (!title.isNullOrBlank()) {
                                        Text(
                                            text = title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                )
                            }

                            actions.forEachIndexed { idx, action ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springClickable(pressedScale = 0.98f) {
                                            onDismiss()
                                            action.onClick()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = action.label,
                                        fontSize = 18.sp,
                                        fontWeight = if (action.isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            action.isDestructive -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                    if (!action.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = action.subtitle,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                if (idx < actions.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springClickable(pressedScale = 0.98f, role = Role.Button, onClick = onDismiss),
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Centered iOS 18 Alert Dialog with crisp 0.5dp horizontal and vertical hairline button dividers.
 */
@Composable
fun Ios18AlertDialog(
    title: String,
    message: String? = null,
    confirmLabel: String,
    dismissLabel: String = "Cancel",
    isDestructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    bodyContent: (@Composable () -> Unit)? = null
) {
    val tokens = LumaTheme.tokens
    val dialogBg = tokens.dialogBg

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(284.dp),
            shape = RoundedCornerShape(15.dp),
            color = dialogBg,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    if (!message.isNullOrBlank()) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (bodyContent != null) {
                        bodyContent()
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .heightIn(min = 46.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .springClickable(pressedScale = 0.96f, role = Role.Button, onClick = onDismiss)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dismissLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .springClickable(pressedScale = 0.96f, role = Role.Button, onClick = onConfirm)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isDestructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp Telegram-style vector download arrow icon drawn cleanly without extended icon dependencies.
 */
@Composable
fun IosDownloadIcon(
    tint: Color,
    size: Dp = 19.dp,
    withTray: Boolean = false,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.11f
        val arrowBottom = if (withTray) h * 0.68f else h * 0.82f
        val arrowTop = if (withTray) h * 0.16f else h * 0.18f

        val path = Path().apply {
            moveTo(w * 0.5f, arrowTop)
            lineTo(w * 0.5f, arrowBottom)
            moveTo(w * 0.24f, arrowBottom - w * 0.24f)
            lineTo(w * 0.5f, arrowBottom)
            lineTo(w * 0.76f, arrowBottom - w * 0.24f)
            if (withTray) {
                moveTo(w * 0.2f, h * 0.86f)
                lineTo(w * 0.8f, h * 0.86f)
            }
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Clean dual-silhouette vector glyph representing Groups & Channels in the floating tab bar.
 */
@Composable
fun IosGroupsIcon(
    tint: Color,
    size: Dp = 22.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.085f
        // Primary user head & shoulders
        drawCircle(
            color = tint,
            radius = w * 0.16f,
            center = androidx.compose.ui.geometry.Offset(w * 0.38f, h * 0.34f),
            style = Stroke(width = strokeW)
        )
        val primaryShoulders = Path().apply {
            moveTo(w * 0.13f, h * 0.82f)
            cubicTo(w * 0.15f, h * 0.59f, w * 0.61f, h * 0.59f, w * 0.63f, h * 0.82f)
        }
        drawPath(
            path = primaryShoulders,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        // Secondary user offset right
        drawCircle(
            color = tint,
            radius = w * 0.125f,
            center = androidx.compose.ui.geometry.Offset(w * 0.71f, h * 0.38f),
            style = Stroke(width = strokeW * 0.92f)
        )
        val secondaryShoulders = Path().apply {
            moveTo(w * 0.68f, h * 0.62f)
            cubicTo(w * 0.82f, h * 0.64f, w * 0.89f, h * 0.72f, w * 0.90f, h * 0.82f)
        }
        drawPath(
            path = secondaryShoulders,
            color = tint,
            style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Crisp single-person circular badge icon for the Profile tab.
 */
@Composable
fun IosProfileIcon(
    tint: Color,
    size: Dp = 22.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.088f
        // Outer subtle ring
        drawCircle(
            color = tint,
            radius = w * 0.41f,
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = strokeW)
        )
        // Head
        drawCircle(
            color = tint,
            radius = w * 0.145f,
            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.38f),
            style = Stroke(width = strokeW * 0.92f)
        )
        // Shoulders arc inside circle
        val arc = Path().apply {
            moveTo(w * 0.27f, h * 0.77f)
            cubicTo(w * 0.33f, h * 0.58f, w * 0.67f, h * 0.58f, w * 0.73f, h * 0.77f)
        }
        drawPath(
            path = arc,
            color = tint,
            style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Crisp signature Luma chat bubble icon replacing generic home glyph in tab navigation.
 */
@Composable
fun IosChatsIcon(
    tint: Color,
    filled: Boolean = false,
    size: Dp = 22.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.088f
        val bubble = Path().apply {
            moveTo(w * 0.20f, h * 0.20f)
            lineTo(w * 0.80f, h * 0.20f)
            cubicTo(w * 0.89f, h * 0.20f, w * 0.92f, h * 0.27f, w * 0.92f, h * 0.36f)
            lineTo(w * 0.92f, h * 0.64f)
            cubicTo(w * 0.92f, h * 0.74f, w * 0.86f, h * 0.79f, w * 0.76f, h * 0.79f)
            lineTo(w * 0.42f, h * 0.79f)
            lineTo(w * 0.22f, h * 0.90f)
            lineTo(w * 0.24f, h * 0.76f)
            cubicTo(w * 0.13f, h * 0.74f, w * 0.08f, h * 0.69f, w * 0.08f, h * 0.60f)
            lineTo(w * 0.08f, h * 0.36f)
            cubicTo(w * 0.08f, h * 0.25f, w * 0.12f, h * 0.20f, w * 0.20f, h * 0.20f)
            close()
        }
        if (filled) {
            drawPath(path = bubble, color = tint.copy(alpha = 0.2f))
        }
        drawPath(
            path = bubble,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.43f),
            end = androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.43f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.58f),
            end = androidx.compose.ui.geometry.Offset(w * 0.56f, h * 0.58f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
