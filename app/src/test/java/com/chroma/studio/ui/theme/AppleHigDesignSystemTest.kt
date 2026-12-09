package com.chroma.studio.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AppleHigDesignSystemTest {

    @Test
    fun lightPaletteUsesAppleHigAndLiquidGlassTokens() {
        assertEquals(Color(0xFF007AFF), LightPalette.primary)
        assertEquals(Color(0xFF007AFF), LightPalette.appleBlue)
        assertEquals(Color(0xFF0A84FF), LightPalette.sliderActive)
        assertEquals(Color(0xFF34C759), LightPalette.toggleActive)
        assertEquals(Color(0xFFE5E5EA), LightPalette.inactiveTrack)
        assertEquals(Color(0xFFFF3B30), LightPalette.error)
        assertEquals(Color(0xFFF2F2F7), LightPalette.cardSurface)
        assertEquals(12.dp, LightPalette.cardCornerRadius)
        assertEquals(10.dp, LightPalette.buttonCornerRadius)
    }

    @Test
    fun darkPaletteUsesAppleHigDarkSystemTokens() {
        assertEquals(Color(0xFF0A84FF), DarkPalette.primary)
        assertEquals(Color(0xFF0A84FF), DarkPalette.appleBlue)
        assertEquals(Color(0xFF0A84FF), DarkPalette.sliderActive)
        assertEquals(Color(0xFF30D158), DarkPalette.toggleActive)
        assertEquals(Color(0xFF39393D), DarkPalette.inactiveTrack)
        assertEquals(Color(0xFFFF453A), DarkPalette.error)
        assertEquals(Color(0xFF1C1C1E), DarkPalette.cardSurface)
    }

    @Test
    fun palettesDoNotUseLegacyOneUiBlueTokens() {
        val samsungOneUiBlue = Color(0xFF0381FE)
        val samsungOneUiPrimaryDark = Color(0xFF0072DE)
        val samsungOneUiControlActive = Color(0xFF3E91FF)

        listOf(LightPalette, DarkPalette).forEach { palette ->
            assertNotEquals(samsungOneUiBlue, palette.primary)
            assertNotEquals(samsungOneUiBlue, palette.appleBlue)
            assertNotEquals(samsungOneUiBlue, palette.sliderActive)
            assertNotEquals(samsungOneUiPrimaryDark, palette.primaryDark)
            assertNotEquals(samsungOneUiControlActive, palette.colorControlActive)
        }
    }
}
