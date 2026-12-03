package com.chroma.studio.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FcpTextPresetScalingTest {

    @Test
    fun canonicalPresetFontSp_matchesDefaultPresetSizesForAllPresets() {
        FcpTitlePresetType.entries.forEach { preset ->
            val created = createFcpTextLayer(preset, layerIndex = 0)
            assertEquals(
                "Canonical design font size must match initial preset font size for $preset",
                created.fontSizeSp,
                canonicalPresetFontSp(preset),
                0.001f
            )
            assertEquals(
                "Default created preset must render at exact 1.0x graphic scale",
                1.0f,
                computePresetGraphicScale(created.fontSizeSp, preset),
                0.001f
            )
        }
    }

    @Test
    fun computePresetGraphicScale_scalesUniformlyAndClampsSafely() {
        val base = canonicalPresetFontSp(FcpTitlePresetType.SCRIPT_HEADLINE)
        assertEquals(2.0f, computePresetGraphicScale(base * 2f, FcpTitlePresetType.SCRIPT_HEADLINE), 0.001f)
        assertEquals(0.5f, computePresetGraphicScale(base * 0.5f, FcpTitlePresetType.SCRIPT_HEADLINE), 0.001f)
        assertEquals(0.25f, computePresetGraphicScale(1f, FcpTitlePresetType.SCRIPT_HEADLINE), 0.001f)
        assertEquals(5.0f, computePresetGraphicScale(500f, FcpTitlePresetType.SCRIPT_HEADLINE), 0.001f)
        assertTrue(canonicalPresetFontSp(FcpTitlePresetType.SUBTITLE_CARD) > 0f)
    }
}
