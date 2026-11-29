package com.omnichat.app.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight local preferences store for appearance and Telegram workspace flags.
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDarkTheme = MutableStateFlow(prefs.getBoolean(KEY_DARK_THEME, true))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
        _isDarkTheme.value = enabled
    }

    var hasCleanedLegacyMultiPlatform: Boolean
        get() = prefs.getBoolean(KEY_CLEANED_LEGACY_MULTI_PLATFORM, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEANED_LEGACY_MULTI_PLATFORM, value).apply()

    companion object {
        private const val PREFS_NAME = "omnichat_prefs"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_CLEANED_LEGACY_MULTI_PLATFORM = "cleaned_legacy_multi_platform_v1"
    }
}
