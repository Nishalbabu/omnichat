package com.omnichat.app

import com.omnichat.app.data.preferences.LumaCornerStyle
import com.omnichat.app.data.preferences.LumaMessageTextSize
import com.omnichat.app.data.preferences.LumaThemeMode
import com.omnichat.app.data.preferences.LumaUiDensity
import com.omnichat.app.ui.theme.buildLumaShapes
import com.omnichat.app.ui.theme.buildLumaTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3DesignSystemTest {

    @Test
    fun typographyScalesProportionallyAcrossAllHierarchyTiers() {
        val small = buildLumaTypography(LumaMessageTextSize.SMALL)
        val medium = buildLumaTypography(LumaMessageTextSize.MEDIUM)
        val large = buildLumaTypography(LumaMessageTextSize.LARGE)

        assertTrue(small.bodyLarge.fontSize.value < medium.bodyLarge.fontSize.value)
        assertTrue(medium.bodyLarge.fontSize.value < large.bodyLarge.fontSize.value)
        assertTrue(small.titleMedium.fontSize.value < medium.titleMedium.fontSize.value)
        assertTrue(medium.titleMedium.fontSize.value < large.titleMedium.fontSize.value)
        assertTrue(small.headlineLarge.fontSize.value < large.headlineLarge.fontSize.value)
    }

    @Test
    fun shapesAndDensityEnumsMaintainOrderedScales() {
        val crisp = buildLumaShapes(LumaCornerStyle.CRISP.cornerScale)
        val balanced = buildLumaShapes(LumaCornerStyle.BALANCED.cornerScale)
        val rounded = buildLumaShapes(LumaCornerStyle.ROUNDED.cornerScale)

        assertTrue(crisp.medium != balanced.medium)
        assertTrue(balanced.medium != rounded.medium)
        assertTrue(LumaUiDensity.COMPACT.spacingScale < LumaUiDensity.COMFORTABLE.spacingScale)
        assertTrue(LumaUiDensity.COMFORTABLE.spacingScale < LumaUiDensity.SPACIOUS.spacingScale)
        assertEquals(listOf(LumaThemeMode.SYSTEM, LumaThemeMode.DARK, LumaThemeMode.LIGHT), LumaThemeMode.entries)
    }
}
