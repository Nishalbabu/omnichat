package com.omnichat.app.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import com.omnichat.app.security.PasscodeCheckResult
import com.omnichat.app.security.PasscodeHasher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LumaAccent(
    val label: String,
    val darkColor: Long,
    val lightColor: Long,
    val bubbleEndDark: Long,
    val bubbleEndLight: Long
) {
    BLUE("Blue", 0xFF0A84FF, 0xFF007AFF, 0xFF006AE6, 0xFF005EC4),
    INDIGO("Indigo", 0xFF5E5CE6, 0xFF5856D6, 0xFF4340C7, 0xFF3E3BB5),
    EMERALD("Mint", 0xFF30D158, 0xFF28CD41, 0xFF21A642, 0xFF1BA330),
    AMBER("Amber", 0xFFFF9F0A, 0xFFFF9500, 0xFFE07B00, 0xFFCC7000),
    ROSE("Rose", 0xFFFF375F, 0xFFFF2D55, 0xFFD91E46, 0xFFC7183B),
    CYAN("Cyan", 0xFF32ADE6, 0xFF00B4D8, 0xFF0E88C7, 0xFF008AB8)
}

enum class LumaChatWallpaper(val label: String) {
    CLASSIC("Classic"),
    AURORA_MESH("Aurora"),
    AURA("Glow"),
    MIDNIGHT("Dusk"),
    TOPOGRAPHIC("Topo"),
    DOTTED("Micro Grid")
}

enum class LumaThemePreset(
    val label: String,
    val subtitle: String,
    val darkBg: Long,
    val darkSurface: Long,
    val darkSurfaceVar: Long,
    val lightBg: Long,
    val lightSurface: Long,
    val lightSurfaceVar: Long,
    val suggestedAccent: LumaAccent,
    val suggestedWallpaper: LumaChatWallpaper
) {
    CLASSIC("Classic", "True OLED & crisp iOS", 0xFF000000, 0xFF1C1C1E, 0xFF2C2C2E, 0xFFF2F2F7, 0xFFFFFFFF, 0xFFE5E5EA, LumaAccent.BLUE, LumaChatWallpaper.CLASSIC),
    MIDNIGHT_SLATE("Midnight", "Titanium cool slate", 0xFF0B0E14, 0xFF141923, 0xFF1F2735, 0xFFF0F4FA, 0xFFFFFFFF, 0xFFE2E8F0, LumaAccent.CYAN, LumaChatWallpaper.AURORA_MESH),
    OBSIDIAN_GLASS("Obsidian", "Velvet indigo depth", 0xFF0F0D18, 0xFF191627, 0xFF26223A, 0xFFF5F3FF, 0xFFFFFFFF, 0xFFE9E5F8, LumaAccent.INDIGO, LumaChatWallpaper.AURA),
    WARM_CREAM("Editorial", "Warm ink & parchment", 0xFF12100E, 0xFF1D1A17, 0xFF2B2723, 0xFFFAF7F2, 0xFFFFFEFA, 0xFFEDE7DC, LumaAccent.AMBER, LumaChatWallpaper.TOPOGRAPHIC),
    FOREST_NOIR("Botanical", "Pine shadow & sage", 0xFF09120E, 0xFF12211A, 0xFF1C3027, 0xFFF1F7F4, 0xFFFFFFFF, 0xFFDCEBE3, LumaAccent.EMERALD, LumaChatWallpaper.AURORA_MESH)
}

enum class LumaFontFamily(val label: String, val previewSample: String) {
    SYSTEM("Luma Sans", "Clean modern geometry"),
    EDITORIAL("Editorial", "Crisp literary serif"),
    MONO("Mono Studio", "Precision monospace")
}

enum class LumaAvatarShape(val label: String, val cornerPercent: Int) {
    CIRCLE("Circle", 50),
    SQUIRCLE("Squircle", 32),
    ROUNDED("Rounded", 22)
}

enum class LumaBubbleFill(val label: String) {
    GRADIENT("Gradient"),
    SOLID("Solid"),
    GLASS_TINT("Tinted")
}

enum class LumaTimestampStyle(val label: String) {
    INLINE("Inline"),
    BELOW("Below"),
    HIDDEN("Minimal")
}

enum class LumaChatHeaderStyle(val label: String) {
    DYNAMIC("Dynamic"),
    COMPACT("Compact"),
    MINIMAL("Minimal")
}

enum class LumaTabBarStyle(val label: String) {
    FLOATING_PILL("Floating Pill"),
    DOCKED_BAR("Docked Bar"),
    COMPACT_ICONS("Compact Icons")
}

enum class LumaBubbleStyle(val label: String) {
    IOS_TAIL("iOS Tail"),
    PILL_SOFT("Soft Pill"),
    COMPACT("Crisp")
}

enum class LumaMessageTextSize(val label: String, val spValue: Float) {
    SMALL("Small", 14.5f),
    MEDIUM("Default", 16f),
    LARGE("Large", 18f)
}

enum class LumaThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class LumaUiDensity(val label: String, val spacingScale: Float) {
    COMPACT("Compact", 0.85f),
    COMFORTABLE("Balanced", 1.0f),
    SPACIOUS("Spacious", 1.15f)
}

enum class LumaCornerStyle(val label: String, val cornerScale: Float) {
    CRISP("Crisp", 0.72f),
    BALANCED("Balanced", 1.0f),
    ROUNDED("Rounded", 1.28f)
}

enum class LumaInAppTone(val label: String) {
    WHATSAPP_POP("Luma Pop"),
    SOFT_CHIME("Soft Chime"),
    CRYSTAL_DROP("Crystal Drop"),
    OFF("Silent")
}

enum class LumaFocusSpace(val label: String, val tagline: String) {
    ALL("All Chats", "Standard unified workspace"),
    WORK("Work", "Prioritize Personal, Groups & @mentions"),
    STUDY("Study", "Quiet distractions & focus channels"),
    PERSONAL("Personal", "Direct messages & VIP contacts"),
    GAMING("Gaming", "Groups & communities")
}

enum class InboxSwipeAction(val label: String) {
    TOGGLE_READ("Read / Unread"),
    ARCHIVE("Archive"),
    PIN("Pin / Unpin"),
    MUTE("Mute / Unmute")
}

@Immutable
data class ChatMacro(
    val trigger: String,
    val expansion: String
)

@Immutable
data class LumaCustomization(
    val isDarkTheme: Boolean = true,
    val accent: LumaAccent = LumaAccent.BLUE,
    val wallpaper: LumaChatWallpaper = LumaChatWallpaper.CLASSIC,
    val bubbleStyle: LumaBubbleStyle = LumaBubbleStyle.IOS_TAIL,
    val textSize: LumaMessageTextSize = LumaMessageTextSize.MEDIUM,
    val compactRows: Boolean = false,
    val swipeToReply: Boolean = true,
    val showGroupAvatars: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showTimeInBubbles: Boolean = true,
    val separateGroupsChannelsTab: Boolean = false,
    val showDownloadsTab: Boolean = true,
    val showProfileTab: Boolean = true,
    val saveDownloadsDirectToStorage: Boolean = true,
    val hideUnstartedChats: Boolean = true,
    val animateDpOnChatScroll: Boolean = true,
    val showChatBackLabel: Boolean = false,
    val highQualityProfilePreview: Boolean = true,
    val notifyPersonal: Boolean = true,
    val notifyGroups: Boolean = true,
    val notifyChannels: Boolean = true,
    val inAppNotificationSound: Boolean = true,
    val inAppTone: LumaInAppTone = LumaInAppTone.WHATSAPP_POP,
    val autoLockTimeoutSecs: Int = 0,
    val flagSecureEnabled: Boolean = false,
    val ghostReadMode: Boolean = false,
    val dataSaverMode: Boolean = false,
    val stripTrackingParams: Boolean = true,
    val quickReplyBarEnabled: Boolean = true,
    val themeMode: LumaThemeMode = LumaThemeMode.DARK,
    val uiDensity: LumaUiDensity = LumaUiDensity.COMFORTABLE,
    val cornerStyle: LumaCornerStyle = LumaCornerStyle.BALANCED,
    val reducedMotion: Boolean = false,
    val notifyShowPreview: Boolean = true,
    val notifyMentionsOnlyForGroups: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 7,
    val backgroundLiveSyncEnabled: Boolean = false,
    val activeSpace: LumaFocusSpace = LumaFocusSpace.ALL,
    val leftSwipeAction: InboxSwipeAction = InboxSwipeAction.ARCHIVE,
    val rightSwipeAction: InboxSwipeAction = InboxSwipeAction.TOGGLE_READ,
    val dailyDigestEnabled: Boolean = false,
    val dailyDigestHour: Int = 20,
    val themePreset: LumaThemePreset = LumaThemePreset.CLASSIC,
    val fontFamily: LumaFontFamily = LumaFontFamily.SYSTEM,
    val avatarShape: LumaAvatarShape = LumaAvatarShape.CIRCLE,
    val bubbleFill: LumaBubbleFill = LumaBubbleFill.GRADIENT,
    val timestampStyle: LumaTimestampStyle = LumaTimestampStyle.INLINE,
    val chatHeaderStyle: LumaChatHeaderStyle = LumaChatHeaderStyle.DYNAMIC,
    val tabBarStyle: LumaTabBarStyle = LumaTabBarStyle.FLOATING_PILL
)

enum class PasscodeVerifyOutcome {
    NONE_REQUIRED,
    REAL_UNLOCK,
    DECOY_UNLOCK,
    INVALID
}

/**
 * Local preferences store persisting appearance, gesture, chat density, and workspace flags.
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _customization = MutableStateFlow(loadCustomization())
    val customization: StateFlow<LumaCustomization> = _customization.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(!prefs.getString(KEY_PASSCODE_HASH, null).isNullOrBlank())
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _decoyPasscodeEnabled = MutableStateFlow(!prefs.getString(KEY_DECOY_PASSCODE_HASH, null).isNullOrBlank())
    val decoyPasscodeEnabled: StateFlow<Boolean> = _decoyPasscodeEnabled.asStateFlow()

    private val _biometricUnlockEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC_UNLOCK, true))
    val biometricUnlockEnabled: StateFlow<Boolean> = _biometricUnlockEnabled.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(_customization.value.isDarkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _recentSearchQueries = MutableStateFlow(loadRecentSearchQueries())
    val recentSearchQueries: StateFlow<List<String>> = _recentSearchQueries.asStateFlow()

    private val _vipConversationIds = MutableStateFlow(loadVipConversationIds())
    val vipConversationIds: StateFlow<Set<String>> = _vipConversationIds.asStateFlow()

    private val _perChatWallpapers = MutableStateFlow(loadPerChatWallpapers())
    val perChatWallpapers: StateFlow<Map<String, LumaChatWallpaper>> = _perChatWallpapers.asStateFlow()

    private val _macros = MutableStateFlow(loadMacros())
    val macros: StateFlow<List<ChatMacro>> = _macros.asStateFlow()

    private fun loadCustomization(): LumaCustomization {
        val accentName = prefs.getString(KEY_ACCENT, LumaAccent.BLUE.name)
        val wallpaperName = prefs.getString(KEY_WALLPAPER, LumaChatWallpaper.CLASSIC.name)
        val bubbleName = prefs.getString(KEY_BUBBLE_STYLE, LumaBubbleStyle.IOS_TAIL.name)
        val textSizeName = prefs.getString(KEY_TEXT_SIZE, LumaMessageTextSize.MEDIUM.name)
        val inAppToneName = prefs.getString(KEY_IN_APP_TONE, LumaInAppTone.WHATSAPP_POP.name)
        val isDarkSaved = prefs.getBoolean(KEY_DARK_THEME, true)
        val themeModeName = prefs.getString(
            KEY_THEME_MODE,
            if (isDarkSaved) LumaThemeMode.DARK.name else LumaThemeMode.LIGHT.name
        )
        val compactSaved = prefs.getBoolean(KEY_COMPACT_ROWS, false)
        val densityName = prefs.getString(
            KEY_UI_DENSITY,
            if (compactSaved) LumaUiDensity.COMPACT.name else LumaUiDensity.COMFORTABLE.name
        )
        val cornerName = prefs.getString(KEY_CORNER_STYLE, LumaCornerStyle.BALANCED.name)

        return LumaCustomization(
            isDarkTheme = isDarkSaved,
            accent = LumaAccent.entries.firstOrNull { it.name == accentName } ?: LumaAccent.BLUE,
            wallpaper = LumaChatWallpaper.entries.firstOrNull { it.name == wallpaperName } ?: LumaChatWallpaper.CLASSIC,
            bubbleStyle = LumaBubbleStyle.entries.firstOrNull { it.name == bubbleName } ?: LumaBubbleStyle.IOS_TAIL,
            textSize = LumaMessageTextSize.entries.firstOrNull { it.name == textSizeName } ?: LumaMessageTextSize.MEDIUM,
            compactRows = prefs.getBoolean(KEY_COMPACT_ROWS, false),
            swipeToReply = prefs.getBoolean(KEY_SWIPE_TO_REPLY, true),
            showGroupAvatars = prefs.getBoolean(KEY_SHOW_GROUP_AVATARS, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            showTimeInBubbles = prefs.getBoolean(KEY_SHOW_TIME_IN_BUBBLES, true),
            separateGroupsChannelsTab = prefs.getBoolean(KEY_SEPARATE_GROUPS_CHANNELS_TAB, false),
            showDownloadsTab = prefs.getBoolean(KEY_SHOW_DOWNLOADS_TAB, true),
            showProfileTab = prefs.getBoolean(KEY_SHOW_PROFILE_TAB, true),
            saveDownloadsDirectToStorage = prefs.getBoolean(KEY_DIRECT_DOWNLOAD_STORAGE, true),
            hideUnstartedChats = prefs.getBoolean(KEY_HIDE_UNSTARTED_CHATS, true),
            animateDpOnChatScroll = prefs.getBoolean(KEY_ANIMATE_DP_ON_SCROLL, true),
            showChatBackLabel = prefs.getBoolean(KEY_SHOW_CHAT_BACK_LABEL, false),
            highQualityProfilePreview = prefs.getBoolean(KEY_HQ_PROFILE_PREVIEW, true),
            notifyPersonal = prefs.getBoolean(KEY_NOTIFY_PERSONAL, true),
            notifyGroups = prefs.getBoolean(KEY_NOTIFY_GROUPS, true),
            notifyChannels = prefs.getBoolean(KEY_NOTIFY_CHANNELS, true),
            inAppNotificationSound = prefs.getBoolean(KEY_IN_APP_SOUND, true),
            inAppTone = LumaInAppTone.entries.firstOrNull { it.name == inAppToneName } ?: LumaInAppTone.WHATSAPP_POP,
            autoLockTimeoutSecs = prefs.getInt(KEY_AUTO_LOCK_TIMEOUT_SECS, 0),
            flagSecureEnabled = prefs.getBoolean(KEY_FLAG_SECURE, false),
            ghostReadMode = prefs.getBoolean(KEY_GHOST_READ_MODE, false),
            dataSaverMode = prefs.getBoolean(KEY_DATA_SAVER_MODE, false),
            stripTrackingParams = prefs.getBoolean(KEY_STRIP_TRACKING_PARAMS, true),
            quickReplyBarEnabled = prefs.getBoolean(KEY_QUICK_REPLY_BAR, true),
            themeMode = LumaThemeMode.entries.firstOrNull { it.name == themeModeName } ?: LumaThemeMode.DARK,
            uiDensity = LumaUiDensity.entries.firstOrNull { it.name == densityName } ?: LumaUiDensity.COMFORTABLE,
            cornerStyle = LumaCornerStyle.entries.firstOrNull { it.name == cornerName } ?: LumaCornerStyle.BALANCED,
            reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
            notifyShowPreview = prefs.getBoolean(KEY_NOTIFY_SHOW_PREVIEW, true),
            notifyMentionsOnlyForGroups = prefs.getBoolean(KEY_NOTIFY_MENTIONS_ONLY_GROUPS, false),
            quietHoursEnabled = prefs.getBoolean(KEY_QUIET_HOURS_ENABLED, false),
            quietHoursStartHour = prefs.getInt(KEY_QUIET_HOURS_START, 23).coerceIn(0, 23),
            quietHoursEndHour = prefs.getInt(KEY_QUIET_HOURS_END, 7).coerceIn(0, 23),
            backgroundLiveSyncEnabled = prefs.getBoolean(KEY_BACKGROUND_LIVE_SYNC, false),
            activeSpace = LumaFocusSpace.entries.firstOrNull {
                it.name == prefs.getString(KEY_ACTIVE_SPACE, LumaFocusSpace.ALL.name)
            } ?: LumaFocusSpace.ALL,
            leftSwipeAction = InboxSwipeAction.entries.firstOrNull {
                it.name == prefs.getString(KEY_LEFT_SWIPE_ACTION, InboxSwipeAction.ARCHIVE.name)
            } ?: InboxSwipeAction.ARCHIVE,
            rightSwipeAction = InboxSwipeAction.entries.firstOrNull {
                it.name == prefs.getString(KEY_RIGHT_SWIPE_ACTION, InboxSwipeAction.TOGGLE_READ.name)
            } ?: InboxSwipeAction.TOGGLE_READ,
            dailyDigestEnabled = prefs.getBoolean(KEY_DAILY_DIGEST_ENABLED, false),
            dailyDigestHour = prefs.getInt(KEY_DAILY_DIGEST_HOUR, 20).coerceIn(0, 23),
            themePreset = LumaThemePreset.entries.firstOrNull {
                it.name == prefs.getString(KEY_THEME_PRESET, LumaThemePreset.CLASSIC.name)
            } ?: LumaThemePreset.CLASSIC,
            fontFamily = LumaFontFamily.entries.firstOrNull {
                it.name == prefs.getString(KEY_FONT_FAMILY, LumaFontFamily.SYSTEM.name)
            } ?: LumaFontFamily.SYSTEM,
            avatarShape = LumaAvatarShape.entries.firstOrNull {
                it.name == prefs.getString(KEY_AVATAR_SHAPE, LumaAvatarShape.CIRCLE.name)
            } ?: LumaAvatarShape.CIRCLE,
            bubbleFill = LumaBubbleFill.entries.firstOrNull {
                it.name == prefs.getString(KEY_BUBBLE_FILL, LumaBubbleFill.GRADIENT.name)
            } ?: LumaBubbleFill.GRADIENT,
            timestampStyle = LumaTimestampStyle.entries.firstOrNull {
                it.name == prefs.getString(
                    KEY_TIMESTAMP_STYLE,
                    if (prefs.getBoolean(KEY_SHOW_TIME_IN_BUBBLES, true)) {
                        LumaTimestampStyle.INLINE.name
                    } else {
                        LumaTimestampStyle.HIDDEN.name
                    }
                )
            } ?: LumaTimestampStyle.INLINE,
            chatHeaderStyle = LumaChatHeaderStyle.entries.firstOrNull {
                it.name == prefs.getString(
                    KEY_CHAT_HEADER_STYLE,
                    if (prefs.getBoolean(KEY_ANIMATE_DP_ON_SCROLL, true)) {
                        LumaChatHeaderStyle.DYNAMIC.name
                    } else {
                        LumaChatHeaderStyle.COMPACT.name
                    }
                )
            } ?: LumaChatHeaderStyle.DYNAMIC,
            tabBarStyle = LumaTabBarStyle.entries.firstOrNull {
                it.name == prefs.getString(KEY_TAB_BAR_STYLE, LumaTabBarStyle.FLOATING_PILL.name)
            } ?: LumaTabBarStyle.FLOATING_PILL
        )
    }

    private fun updateCustomization(transform: (LumaCustomization) -> LumaCustomization) {
        val next = transform(_customization.value)
        prefs.edit()
            .putBoolean(KEY_DARK_THEME, next.isDarkTheme)
            .putString(KEY_ACCENT, next.accent.name)
            .putString(KEY_WALLPAPER, next.wallpaper.name)
            .putString(KEY_BUBBLE_STYLE, next.bubbleStyle.name)
            .putString(KEY_TEXT_SIZE, next.textSize.name)
            .putBoolean(KEY_COMPACT_ROWS, next.compactRows)
            .putBoolean(KEY_SWIPE_TO_REPLY, next.swipeToReply)
            .putBoolean(KEY_SHOW_GROUP_AVATARS, next.showGroupAvatars)
            .putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            .putBoolean(KEY_SHOW_TIME_IN_BUBBLES, next.showTimeInBubbles)
            .putBoolean(KEY_SEPARATE_GROUPS_CHANNELS_TAB, next.separateGroupsChannelsTab)
            .putBoolean(KEY_SHOW_DOWNLOADS_TAB, next.showDownloadsTab)
            .putBoolean(KEY_SHOW_PROFILE_TAB, next.showProfileTab)
            .putBoolean(KEY_DIRECT_DOWNLOAD_STORAGE, next.saveDownloadsDirectToStorage)
            .putBoolean(KEY_HIDE_UNSTARTED_CHATS, next.hideUnstartedChats)
            .putBoolean(KEY_ANIMATE_DP_ON_SCROLL, next.animateDpOnChatScroll)
            .putBoolean(KEY_SHOW_CHAT_BACK_LABEL, next.showChatBackLabel)
            .putBoolean(KEY_HQ_PROFILE_PREVIEW, next.highQualityProfilePreview)
            .putBoolean(KEY_NOTIFY_PERSONAL, next.notifyPersonal)
            .putBoolean(KEY_NOTIFY_GROUPS, next.notifyGroups)
            .putBoolean(KEY_NOTIFY_CHANNELS, next.notifyChannels)
            .putBoolean(KEY_IN_APP_SOUND, next.inAppNotificationSound)
            .putString(KEY_IN_APP_TONE, next.inAppTone.name)
            .putInt(KEY_AUTO_LOCK_TIMEOUT_SECS, next.autoLockTimeoutSecs)
            .putBoolean(KEY_FLAG_SECURE, next.flagSecureEnabled)
            .putBoolean(KEY_GHOST_READ_MODE, next.ghostReadMode)
            .putBoolean(KEY_DATA_SAVER_MODE, next.dataSaverMode)
            .putBoolean(KEY_STRIP_TRACKING_PARAMS, next.stripTrackingParams)
            .putBoolean(KEY_QUICK_REPLY_BAR, next.quickReplyBarEnabled)
            .putString(KEY_THEME_MODE, next.themeMode.name)
            .putString(KEY_UI_DENSITY, next.uiDensity.name)
            .putString(KEY_CORNER_STYLE, next.cornerStyle.name)
            .putBoolean(KEY_REDUCED_MOTION, next.reducedMotion)
            .putBoolean(KEY_NOTIFY_SHOW_PREVIEW, next.notifyShowPreview)
            .putBoolean(KEY_NOTIFY_MENTIONS_ONLY_GROUPS, next.notifyMentionsOnlyForGroups)
            .putBoolean(KEY_QUIET_HOURS_ENABLED, next.quietHoursEnabled)
            .putInt(KEY_QUIET_HOURS_START, next.quietHoursStartHour)
            .putInt(KEY_QUIET_HOURS_END, next.quietHoursEndHour)
            .putBoolean(KEY_BACKGROUND_LIVE_SYNC, next.backgroundLiveSyncEnabled)
            .putString(KEY_ACTIVE_SPACE, next.activeSpace.name)
            .putString(KEY_LEFT_SWIPE_ACTION, next.leftSwipeAction.name)
            .putString(KEY_RIGHT_SWIPE_ACTION, next.rightSwipeAction.name)
            .putBoolean(KEY_DAILY_DIGEST_ENABLED, next.dailyDigestEnabled)
            .putInt(KEY_DAILY_DIGEST_HOUR, next.dailyDigestHour)
            .putString(KEY_THEME_PRESET, next.themePreset.name)
            .putString(KEY_FONT_FAMILY, next.fontFamily.name)
            .putString(KEY_AVATAR_SHAPE, next.avatarShape.name)
            .putString(KEY_BUBBLE_FILL, next.bubbleFill.name)
            .putString(KEY_TIMESTAMP_STYLE, next.timestampStyle.name)
            .putString(KEY_CHAT_HEADER_STYLE, next.chatHeaderStyle.name)
            .putString(KEY_TAB_BAR_STYLE, next.tabBarStyle.name)
            .apply()
        _customization.value = next
        _isDarkTheme.value = next.isDarkTheme
    }

    fun setDarkTheme(enabled: Boolean) = updateCustomization {
        it.copy(
            isDarkTheme = enabled,
            themeMode = if (enabled) LumaThemeMode.DARK else LumaThemeMode.LIGHT
        )
    }
    fun setThemeMode(mode: LumaThemeMode) = updateCustomization {
        it.copy(
            themeMode = mode,
            isDarkTheme = when (mode) {
                LumaThemeMode.DARK -> true
                LumaThemeMode.LIGHT -> false
                LumaThemeMode.SYSTEM -> it.isDarkTheme
            }
        )
    }
    fun setAccent(accent: LumaAccent) = updateCustomization { it.copy(accent = accent) }
    fun setWallpaper(wallpaper: LumaChatWallpaper) = updateCustomization { it.copy(wallpaper = wallpaper) }
    fun setBubbleStyle(style: LumaBubbleStyle) = updateCustomization { it.copy(bubbleStyle = style) }
    fun setTextSize(size: LumaMessageTextSize) = updateCustomization { it.copy(textSize = size) }
    fun setUiDensity(density: LumaUiDensity) = updateCustomization {
        it.copy(
            uiDensity = density,
            compactRows = density == LumaUiDensity.COMPACT
        )
    }
    fun setCornerStyle(style: LumaCornerStyle) = updateCustomization { it.copy(cornerStyle = style) }
    fun setReducedMotion(enabled: Boolean) = updateCustomization { it.copy(reducedMotion = enabled) }
    fun setCompactRows(enabled: Boolean) = updateCustomization {
        it.copy(
            compactRows = enabled,
            uiDensity = if (enabled) LumaUiDensity.COMPACT else LumaUiDensity.COMFORTABLE
        )
    }
    fun setSwipeToReply(enabled: Boolean) = updateCustomization { it.copy(swipeToReply = enabled) }
    fun setShowGroupAvatars(enabled: Boolean) = updateCustomization { it.copy(showGroupAvatars = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = updateCustomization { it.copy(hapticsEnabled = enabled) }
    fun setShowTimeInBubbles(enabled: Boolean) = updateCustomization {
        it.copy(
            showTimeInBubbles = enabled,
            timestampStyle = if (enabled) {
                if (it.timestampStyle == LumaTimestampStyle.HIDDEN) LumaTimestampStyle.INLINE else it.timestampStyle
            } else {
                LumaTimestampStyle.HIDDEN
            }
        )
    }
    fun setThemePreset(preset: LumaThemePreset) = updateCustomization {
        it.copy(
            themePreset = preset,
            accent = preset.suggestedAccent,
            wallpaper = preset.suggestedWallpaper
        )
    }
    fun setFontFamily(family: LumaFontFamily) = updateCustomization { it.copy(fontFamily = family) }
    fun setAvatarShape(shape: LumaAvatarShape) = updateCustomization { it.copy(avatarShape = shape) }
    fun setBubbleFill(fill: LumaBubbleFill) = updateCustomization { it.copy(bubbleFill = fill) }
    fun setTimestampStyle(style: LumaTimestampStyle) = updateCustomization {
        it.copy(
            timestampStyle = style,
            showTimeInBubbles = style != LumaTimestampStyle.HIDDEN
        )
    }
    fun setChatHeaderStyle(style: LumaChatHeaderStyle) = updateCustomization {
        it.copy(
            chatHeaderStyle = style,
            animateDpOnChatScroll = style == LumaChatHeaderStyle.DYNAMIC
        )
    }
    fun setTabBarStyle(style: LumaTabBarStyle) = updateCustomization { it.copy(tabBarStyle = style) }
    fun setSeparateGroupsChannelsTab(enabled: Boolean) =
        updateCustomization { it.copy(separateGroupsChannelsTab = enabled) }
    fun setShowDownloadsTab(enabled: Boolean) =
        updateCustomization { it.copy(showDownloadsTab = enabled) }
    fun setShowProfileTab(enabled: Boolean) =
        updateCustomization { it.copy(showProfileTab = enabled) }
    fun setSaveDownloadsDirectToStorage(enabled: Boolean) =
        updateCustomization { it.copy(saveDownloadsDirectToStorage = enabled) }
    fun setHideUnstartedChats(enabled: Boolean) =
        updateCustomization { it.copy(hideUnstartedChats = enabled) }
    fun setAnimateDpOnChatScroll(enabled: Boolean) =
        updateCustomization { it.copy(animateDpOnChatScroll = enabled) }
    fun setShowChatBackLabel(enabled: Boolean) =
        updateCustomization { it.copy(showChatBackLabel = enabled) }
    fun setHighQualityProfilePreview(enabled: Boolean) =
        updateCustomization { it.copy(highQualityProfilePreview = enabled) }
    fun setNotifyPersonal(enabled: Boolean) =
        updateCustomization { it.copy(notifyPersonal = enabled) }
    fun setNotifyGroups(enabled: Boolean) =
        updateCustomization { it.copy(notifyGroups = enabled) }
    fun setNotifyChannels(enabled: Boolean) =
        updateCustomization { it.copy(notifyChannels = enabled) }
    fun setNotifyShowPreview(enabled: Boolean) =
        updateCustomization { it.copy(notifyShowPreview = enabled) }
    fun setNotifyMentionsOnlyForGroups(enabled: Boolean) =
        updateCustomization { it.copy(notifyMentionsOnlyForGroups = enabled) }
    fun setQuietHoursEnabled(enabled: Boolean) =
        updateCustomization { it.copy(quietHoursEnabled = enabled) }
    fun setQuietHoursRange(startHour: Int, endHour: Int) =
        updateCustomization {
            it.copy(
                quietHoursStartHour = startHour.coerceIn(0, 23),
                quietHoursEndHour = endHour.coerceIn(0, 23)
            )
        }
    fun setBackgroundLiveSyncEnabled(enabled: Boolean) =
        updateCustomization { it.copy(backgroundLiveSyncEnabled = enabled) }
    fun setActiveSpace(space: LumaFocusSpace) =
        updateCustomization { it.copy(activeSpace = space) }
    fun setSwipeActions(left: InboxSwipeAction, right: InboxSwipeAction) =
        updateCustomization { it.copy(leftSwipeAction = left, rightSwipeAction = right) }
    fun setDailyDigest(enabled: Boolean, hour24: Int = 20) =
        updateCustomization { it.copy(dailyDigestEnabled = enabled, dailyDigestHour = hour24.coerceIn(0, 23)) }

    fun toggleVipConversation(conversationId: String): Boolean {
        val current = _vipConversationIds.value
        val next = if (current.contains(conversationId)) current - conversationId else current + conversationId
        _vipConversationIds.value = next
        prefs.edit().putStringSet(KEY_VIP_CONVERSATIONS, next).apply()
        return next.contains(conversationId)
    }

    fun isVipConversation(conversationId: String): Boolean =
        _vipConversationIds.value.contains(conversationId)

    fun setPerChatWallpaper(conversationId: String, wallpaper: LumaChatWallpaper?) {
        val current = _perChatWallpapers.value.toMutableMap()
        if (wallpaper == null) current.remove(conversationId) else current[conversationId] = wallpaper
        _perChatWallpapers.value = current
        val serialized = current.entries.joinToString("\n") { "${it.key}=${it.value.name}" }
        prefs.edit().putString(KEY_PER_CHAT_WALLPAPERS, serialized).apply()
    }

    fun upsertMacro(triggerRaw: String, expansionRaw: String) {
        val cleanTrigger = normalizeMacroTrigger(triggerRaw) ?: return
        val cleanExpansion = expansionRaw.trim()
        if (cleanExpansion.isEmpty()) return
        val next = (_macros.value.filterNot { it.trigger.equals(cleanTrigger, ignoreCase = true) } +
            ChatMacro(cleanTrigger, cleanExpansion))
            .sortedBy { it.trigger }
        _macros.value = next
        saveMacros(next)
    }

    fun deleteMacro(trigger: String) {
        val next = _macros.value.filterNot { it.trigger.equals(trigger, ignoreCase = true) }
        _macros.value = next
        saveMacros(next)
    }

    private fun saveMacros(list: List<ChatMacro>) {
        val serialized = list.joinToString("\n") { "${it.trigger}\t${it.expansion.replace("\n", " ")}" }
        prefs.edit().putString(KEY_CHAT_MACROS, serialized).apply()
    }

    private fun loadVipConversationIds(): Set<String> =
        prefs.getStringSet(KEY_VIP_CONVERSATIONS, emptySet()).orEmpty().toSet()

    private fun loadPerChatWallpapers(): Map<String, LumaChatWallpaper> =
        prefs.getString(KEY_PER_CHAT_WALLPAPERS, "")
            .orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('=', limit = 2)
                if (parts.size != 2) return@mapNotNull null
                val wp = LumaChatWallpaper.entries.firstOrNull { it.name == parts[1] } ?: return@mapNotNull null
                parts[0] to wp
            }
            .toMap()

    private fun loadMacros(): List<ChatMacro> {
        val raw = prefs.getString(KEY_CHAT_MACROS, null)
        if (raw == null) {
            return DEFAULT_MACROS
        }
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t', limit = 2)
                if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) null
                else ChatMacro(parts[0], parts[1])
            }
            .toList()
    }
    fun setInAppNotificationSound(enabled: Boolean) =
        updateCustomization { it.copy(inAppNotificationSound = enabled) }
    fun setInAppTone(tone: LumaInAppTone) =
        updateCustomization { it.copy(inAppTone = tone) }
    fun setAutoLockTimeoutSecs(secs: Int) =
        updateCustomization { it.copy(autoLockTimeoutSecs = secs.coerceAtLeast(0)) }
    fun setFlagSecureEnabled(enabled: Boolean) =
        updateCustomization { it.copy(flagSecureEnabled = enabled) }
    fun setGhostReadMode(enabled: Boolean) =
        updateCustomization { it.copy(ghostReadMode = enabled) }
    fun setDataSaverMode(enabled: Boolean) =
        updateCustomization { it.copy(dataSaverMode = enabled) }
    fun setStripTrackingParams(enabled: Boolean) =
        updateCustomization { it.copy(stripTrackingParams = enabled) }
    fun setQuickReplyBarEnabled(enabled: Boolean) =
        updateCustomization { it.copy(quickReplyBarEnabled = enabled) }
    fun resetCustomization() = updateCustomization {
        LumaCustomization(
            isDarkTheme = it.isDarkTheme,
            themeMode = it.themeMode,
            notifyPersonal = it.notifyPersonal,
            notifyGroups = it.notifyGroups,
            notifyChannels = it.notifyChannels,
            inAppNotificationSound = it.inAppNotificationSound,
            inAppTone = it.inAppTone,
            notifyShowPreview = it.notifyShowPreview,
            notifyMentionsOnlyForGroups = it.notifyMentionsOnlyForGroups,
            quietHoursEnabled = it.quietHoursEnabled,
            quietHoursStartHour = it.quietHoursStartHour,
            quietHoursEndHour = it.quietHoursEndHour,
            backgroundLiveSyncEnabled = it.backgroundLiveSyncEnabled,
            dailyDigestEnabled = it.dailyDigestEnabled,
            dailyDigestHour = it.dailyDigestHour,
            autoLockTimeoutSecs = it.autoLockTimeoutSecs,
            flagSecureEnabled = it.flagSecureEnabled,
            ghostReadMode = it.ghostReadMode,
            dataSaverMode = it.dataSaverMode,
            stripTrackingParams = it.stripTrackingParams,
            saveDownloadsDirectToStorage = it.saveDownloadsDirectToStorage
        )
    }

    fun addRecentSearchQuery(query: String) {
        val next = mergeRecentSearchQueries(_recentSearchQueries.value, query, MAX_RECENT_SEARCHES)
        if (next == _recentSearchQueries.value) return
        _recentSearchQueries.value = next
        prefs.edit().putString(KEY_RECENT_SEARCH_QUERIES, next.joinToString("\n")).apply()
    }

    fun clearRecentSearchQueries() {
        _recentSearchQueries.value = emptyList()
        prefs.edit().remove(KEY_RECENT_SEARCH_QUERIES).apply()
    }

    private fun loadRecentSearchQueries(): List<String> =
        prefs.getString(KEY_RECENT_SEARCH_QUERIES, "")
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .take(MAX_RECENT_SEARCHES)
            .toList()

    var hasCleanedLegacyMultiPlatform: Boolean
        get() = prefs.getBoolean(KEY_CLEANED_LEGACY_MULTI_PLATFORM, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEANED_LEGACY_MULTI_PLATFORM, value).apply()

    fun setPasscode(pin: String) {
        val clean = pin.trim()
        if (clean.length < 4) return
        prefs.edit().putString(KEY_PASSCODE_HASH, PasscodeHasher.hash(clean)).apply()
        _appLockEnabled.value = true
    }

    fun verifyPasscode(pin: String): Boolean {
        val outcome = verifyPasscodeWithMode(pin)
        return outcome == PasscodeVerifyOutcome.NONE_REQUIRED ||
            outcome == PasscodeVerifyOutcome.REAL_UNLOCK ||
            outcome == PasscodeVerifyOutcome.DECOY_UNLOCK
    }

    fun verifyPasscodeWithMode(pin: String): PasscodeVerifyOutcome {
        val storedReal = prefs.getString(KEY_PASSCODE_HASH, null) ?: return PasscodeVerifyOutcome.NONE_REQUIRED
        val clean = pin.trim()
        if (verifyAndUpgrade(KEY_PASSCODE_HASH, clean, storedReal)) {
            return PasscodeVerifyOutcome.REAL_UNLOCK
        }
        val storedDecoy = prefs.getString(KEY_DECOY_PASSCODE_HASH, null)
        if (!storedDecoy.isNullOrBlank() && verifyAndUpgrade(KEY_DECOY_PASSCODE_HASH, clean, storedDecoy)) {
            return PasscodeVerifyOutcome.DECOY_UNLOCK
        }
        return PasscodeVerifyOutcome.INVALID
    }

    fun setDecoyPasscode(pin: String) {
        val clean = pin.trim()
        if (clean.length < 4) return
        prefs.edit().putString(KEY_DECOY_PASSCODE_HASH, PasscodeHasher.hash(clean)).apply()
        _decoyPasscodeEnabled.value = true
    }

    fun clearDecoyPasscode() {
        prefs.edit().remove(KEY_DECOY_PASSCODE_HASH).apply()
        _decoyPasscodeEnabled.value = false
    }

    fun disablePasscode() {
        prefs.edit()
            .remove(KEY_PASSCODE_HASH)
            .remove(KEY_DECOY_PASSCODE_HASH)
            .putBoolean(KEY_BIOMETRIC_UNLOCK, true)
            .apply()
        _appLockEnabled.value = false
        _decoyPasscodeEnabled.value = false
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_UNLOCK, enabled).apply()
        _biometricUnlockEnabled.value = enabled
    }

    private fun verifyAndUpgrade(prefKey: String, cleanPin: String, storedHash: String): Boolean {
        return when (val res = PasscodeHasher.verify(cleanPin, storedHash)) {
            is PasscodeCheckResult.Match -> {
                if (res.needsUpgrade) {
                    prefs.edit().putString(prefKey, PasscodeHasher.hash(cleanPin)).apply()
                }
                true
            }
            PasscodeCheckResult.Mismatch -> false
        }
    }

    companion object {
        private const val PREFS_NAME = "omnichat_prefs"
        private const val KEY_PASSCODE_HASH = "luma_passcode_hash_v1"
        private const val KEY_DECOY_PASSCODE_HASH = "luma_decoy_passcode_hash_v1"
        private const val KEY_BIOMETRIC_UNLOCK = "luma_biometric_unlock_v1"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_ACCENT = "luma_accent"
        private const val KEY_WALLPAPER = "luma_wallpaper"
        private const val KEY_BUBBLE_STYLE = "luma_bubble_style"
        private const val KEY_TEXT_SIZE = "luma_text_size"
        private const val KEY_COMPACT_ROWS = "luma_compact_rows"
        private const val KEY_SWIPE_TO_REPLY = "luma_swipe_to_reply"
        private const val KEY_SHOW_GROUP_AVATARS = "luma_group_avatars"
        private const val KEY_HAPTICS = "luma_haptics"
        private const val KEY_SHOW_TIME_IN_BUBBLES = "luma_show_time"
        private const val KEY_SEPARATE_GROUPS_CHANNELS_TAB = "luma_separate_groups_tab_v2"
        private const val KEY_SHOW_DOWNLOADS_TAB = "luma_show_downloads_tab"
        private const val KEY_SHOW_PROFILE_TAB = "luma_show_profile_tab"
        private const val KEY_DIRECT_DOWNLOAD_STORAGE = "luma_direct_download_storage"
        private const val KEY_HIDE_UNSTARTED_CHATS = "luma_hide_unstarted_chats"
        private const val KEY_ANIMATE_DP_ON_SCROLL = "luma_animate_dp_scroll"
        private const val KEY_SHOW_CHAT_BACK_LABEL = "luma_show_chat_back_label"
        private const val KEY_HQ_PROFILE_PREVIEW = "luma_hq_profile_preview"
        private const val KEY_NOTIFY_PERSONAL = "luma_notify_personal"
        private const val KEY_NOTIFY_GROUPS = "luma_notify_groups"
        private const val KEY_NOTIFY_CHANNELS = "luma_notify_channels"
        private const val KEY_IN_APP_SOUND = "luma_in_app_sound"
        private const val KEY_IN_APP_TONE = "luma_in_app_tone"
        private const val KEY_AUTO_LOCK_TIMEOUT_SECS = "luma_auto_lock_timeout_secs"
        private const val KEY_FLAG_SECURE = "luma_flag_secure_v1"
        private const val KEY_GHOST_READ_MODE = "luma_ghost_read_mode_v1"
        private const val KEY_DATA_SAVER_MODE = "luma_data_saver_mode_v1"
        private const val KEY_STRIP_TRACKING_PARAMS = "luma_strip_tracking_params_v1"
        private const val KEY_QUICK_REPLY_BAR = "luma_quick_reply_bar_v1"
        private const val KEY_THEME_MODE = "luma_theme_mode_v1"
        private const val KEY_UI_DENSITY = "luma_ui_density_v1"
        private const val KEY_CORNER_STYLE = "luma_corner_style_v1"
        private const val KEY_REDUCED_MOTION = "luma_reduced_motion_v1"
        private const val KEY_NOTIFY_SHOW_PREVIEW = "luma_notify_show_preview_v1"
        private const val KEY_NOTIFY_MENTIONS_ONLY_GROUPS = "luma_notify_mentions_only_groups_v1"
        private const val KEY_QUIET_HOURS_ENABLED = "luma_quiet_hours_enabled_v1"
        private const val KEY_QUIET_HOURS_START = "luma_quiet_hours_start_v1"
        private const val KEY_QUIET_HOURS_END = "luma_quiet_hours_end_v1"
        private const val KEY_BACKGROUND_LIVE_SYNC = "luma_background_live_sync_v1"
        private const val KEY_ACTIVE_SPACE = "luma_active_space_v1"
        private const val KEY_LEFT_SWIPE_ACTION = "luma_left_swipe_action_v1"
        private const val KEY_RIGHT_SWIPE_ACTION = "luma_right_swipe_action_v1"
        private const val KEY_DAILY_DIGEST_ENABLED = "luma_daily_digest_enabled_v1"
        private const val KEY_DAILY_DIGEST_HOUR = "luma_daily_digest_hour_v1"
        private const val KEY_VIP_CONVERSATIONS = "luma_vip_conversations_v1"
        private const val KEY_PER_CHAT_WALLPAPERS = "luma_per_chat_wallpapers_v1"
        private const val KEY_CHAT_MACROS = "luma_chat_macros_v1"
        private const val KEY_RECENT_SEARCH_QUERIES = "luma_recent_search_queries_v1"
        private const val KEY_THEME_PRESET = "luma_theme_preset_v1"
        private const val KEY_FONT_FAMILY = "luma_font_family_v1"
        private const val KEY_AVATAR_SHAPE = "luma_avatar_shape_v1"
        private const val KEY_BUBBLE_FILL = "luma_bubble_fill_v1"
        private const val KEY_TIMESTAMP_STYLE = "luma_timestamp_style_v1"
        private const val KEY_CHAT_HEADER_STYLE = "luma_chat_header_style_v1"
        private const val KEY_TAB_BAR_STYLE = "luma_tab_bar_style_v1"
        private const val KEY_CLEANED_LEGACY_MULTI_PLATFORM = "cleaned_legacy_multi_platform_v1"
        private const val MAX_RECENT_SEARCHES = 6

        val DEFAULT_MACROS = listOf(
            ChatMacro("/omw", "On my way!"),
            ChatMacro("/meeting", "In a meeting right now — I'll reply shortly."),
            ChatMacro("/thanks", "Thanks so much, appreciate it!")
        )

        fun normalizeMacroTrigger(raw: String): String? {
            val cleaned = raw.trim().lowercase().replace(Regex("\\s+"), "")
            if (cleaned.length < 2) return null
            return if (cleaned.startsWith("/")) cleaned else "/$cleaned"
        }

        fun matchingMacros(draftText: String, macros: List<ChatMacro>): List<ChatMacro> {
            val trimmed = draftText.trim()
            if (!trimmed.startsWith("/")) return emptyList()
            val token = trimmed.substringBefore(' ').lowercase()
            return macros.filter { it.trigger.startsWith(token) }.take(5)
        }

        internal fun mergeRecentSearchQueries(
            existing: List<String>,
            rawQuery: String,
            maxCount: Int = MAX_RECENT_SEARCHES
        ): List<String> {
            val cleaned = rawQuery.trim().replace("\n", " ")
            if (cleaned.length < 2) return existing
            return (listOf(cleaned) + existing.filterNot { it.equals(cleaned, ignoreCase = true) })
                .take(maxCount)
        }
    }
}
