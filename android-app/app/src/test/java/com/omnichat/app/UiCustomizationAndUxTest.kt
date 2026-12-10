package com.omnichat.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.omnichat.app.data.preferences.LumaAccent
import com.omnichat.app.data.preferences.LumaChatWallpaper
import com.omnichat.app.data.preferences.LumaFontFamily
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.data.preferences.LumaThemePreset
import com.omnichat.app.ui.chat.buildContextualQuickReplies
import com.omnichat.app.ui.theme.buildLumaTypography
import com.omnichat.app.ui.theme.computeContrastOnAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiCustomizationAndUxTest {

    @Test
    fun `computeContrastOnAccent switches to dark ink on luminous accents`() {
        assertEquals(Color.White, computeContrastOnAccent(Color(LumaAccent.BLUE.darkColor)))
        assertEquals(Color.White, computeContrastOnAccent(Color(LumaAccent.INDIGO.darkColor)))
        assertEquals(Color.White, computeContrastOnAccent(Color(LumaAccent.ROSE.darkColor)))

        assertEquals(Color(0xFF0A1014), computeContrastOnAccent(Color(LumaAccent.EMERALD.darkColor)))
        assertEquals(Color(0xFF0A1014), computeContrastOnAccent(Color(LumaAccent.AMBER.darkColor)))
        assertEquals(Color(0xFF0A1014), computeContrastOnAccent(Color(LumaAccent.CYAN.darkColor)))
    }

    @Test
    fun `typography honors all three LumaFontFamily options`() {
        val sans = buildLumaTypography(LumaMessageTextSize.MEDIUM, LumaFontFamily.SYSTEM)
        val serif = buildLumaTypography(LumaMessageTextSize.MEDIUM, LumaFontFamily.EDITORIAL)
        val mono = buildLumaTypography(LumaMessageTextSize.MEDIUM, LumaFontFamily.MONO)

        assertEquals(FontFamily.Default, sans.bodyLarge.fontFamily)
        assertEquals(FontFamily.Serif, serif.bodyLarge.fontFamily)
        assertEquals(FontFamily.Monospace, mono.bodyLarge.fontFamily)
    }

    @Test
    fun `presets wallpapers and tone copy stay distinct and brand consistent`() {
        assertEquals(5, LumaThemePreset.entries.size)
        assertTrue(LumaChatWallpaper.entries.contains(LumaChatWallpaper.AURORA_MESH))
        assertTrue(LumaChatWallpaper.entries.contains(LumaChatWallpaper.TOPOGRAPHIC))
        assertEquals("Luma Pop", LumaInAppTone.WHATSAPP_POP.label)
        assertFalse(LumaInAppTone.entries.any { it.label.contains("WhatsApp", ignoreCase = true) })
    }

    @Test
    fun `contextual quick replies adapt to questions gratitude links and greetings`() {
        assertTrue(buildContextualQuickReplies("Are you free at 4?").contains("Let me check"))
        assertTrue(buildContextualQuickReplies("Thanks for the help!").contains("You're welcome!"))
        assertTrue(buildContextualQuickReplies("Check https://example.com").contains("Got it, checking!"))
        assertTrue(buildContextualQuickReplies("Hey there").contains("Hey there!"))
        assertEquals(4, buildContextualQuickReplies(null).size)
    }
}
