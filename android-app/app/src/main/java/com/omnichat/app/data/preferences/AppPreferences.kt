package com.omnichat.app.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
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
    AURA("Aura"),
    MIDNIGHT("Dusk"),
    DOTTED("Micro Grid")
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
    val showTimeInBubbles: Boolean = true
)

/**
 * Local preferences store persisting appearance, gesture, chat density, and workspace flags.
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _customization = MutableStateFlow(loadCustomization())
    val customization: StateFlow<LumaCustomization> = _customization.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(_customization.value.isDarkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private fun loadCustomization(): LumaCustomization {
        val accentName = prefs.getString(KEY_ACCENT, LumaAccent.BLUE.name)
        val wallpaperName = prefs.getString(KEY_WALLPAPER, LumaChatWallpaper.CLASSIC.name)
        val bubbleName = prefs.getString(KEY_BUBBLE_STYLE, LumaBubbleStyle.IOS_TAIL.name)
        val textSizeName = prefs.getString(KEY_TEXT_SIZE, LumaMessageTextSize.MEDIUM.name)

        return LumaCustomization(
            isDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            accent = LumaAccent.entries.firstOrNull { it.name == accentName } ?: LumaAccent.BLUE,
            wallpaper = LumaChatWallpaper.entries.firstOrNull { it.name == wallpaperName } ?: LumaChatWallpaper.CLASSIC,
            bubbleStyle = LumaBubbleStyle.entries.firstOrNull { it.name == bubbleName } ?: LumaBubbleStyle.IOS_TAIL,
            textSize = LumaMessageTextSize.entries.firstOrNull { it.name == textSizeName } ?: LumaMessageTextSize.MEDIUM,
            compactRows = prefs.getBoolean(KEY_COMPACT_ROWS, false),
            swipeToReply = prefs.getBoolean(KEY_SWIPE_TO_REPLY, true),
            showGroupAvatars = prefs.getBoolean(KEY_SHOW_GROUP_AVATARS, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            showTimeInBubbles = prefs.getBoolean(KEY_SHOW_TIME_IN_BUBBLES, true)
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
            .apply()
        _customization.value = next
        _isDarkTheme.value = next.isDarkTheme
    }

    fun setDarkTheme(enabled: Boolean) = updateCustomization { it.copy(isDarkTheme = enabled) }
    fun setAccent(accent: LumaAccent) = updateCustomization { it.copy(accent = accent) }
    fun setWallpaper(wallpaper: LumaChatWallpaper) = updateCustomization { it.copy(wallpaper = wallpaper) }
    fun setBubbleStyle(style: LumaBubbleStyle) = updateCustomization { it.copy(bubbleStyle = style) }
    fun setTextSize(size: LumaMessageTextSize) = updateCustomization { it.copy(textSize = size) }
    fun setCompactRows(enabled: Boolean) = updateCustomization { it.copy(compactRows = enabled) }
    fun setSwipeToReply(enabled: Boolean) = updateCustomization { it.copy(swipeToReply = enabled) }
    fun setShowGroupAvatars(enabled: Boolean) = updateCustomization { it.copy(showGroupAvatars = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = updateCustomization { it.copy(hapticsEnabled = enabled) }
    fun setShowTimeInBubbles(enabled: Boolean) = updateCustomization { it.copy(showTimeInBubbles = enabled) }
    fun resetCustomization() = updateCustomization { LumaCustomization(isDarkTheme = it.isDarkTheme) }

    var hasCleanedLegacyMultiPlatform: Boolean
        get() = prefs.getBoolean(KEY_CLEANED_LEGACY_MULTI_PLATFORM, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEANED_LEGACY_MULTI_PLATFORM, value).apply()

    companion object {
        private const val PREFS_NAME = "omnichat_prefs"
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
        private const val KEY_CLEANED_LEGACY_MULTI_PLATFORM = "cleaned_legacy_multi_platform_v1"
    }
}
