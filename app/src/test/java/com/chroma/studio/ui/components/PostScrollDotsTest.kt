package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PostScrollDotsTest {

    @Test
    fun `returns empty frames for single or zero slides`() {
        assertTrue(computePostScrollDotFrames(0, 0f).isEmpty())
        assertTrue(computePostScrollDotFrames(1, 0f).isEmpty())
    }

    @Test
    fun `continuous swipe fraction symmetrically morphs active and adjacent dots`() {
        val atZero = computePostScrollDotFrames(totalDots = 4, continuousPage = 0f)
        assertEquals(18f, atZero[0].widthDp, 1e-3f)
        assertEquals(1f, atZero[0].activeFraction, 1e-3f)
        assertEquals(6f, atZero[1].widthDp, 1e-3f)

        val atHalf = computePostScrollDotFrames(totalDots = 4, continuousPage = 0.5f)
        assertEquals(0.5f, atHalf[0].activeFraction, 1e-3f)
        assertEquals(0.5f, atHalf[1].activeFraction, 1e-3f)
        assertEquals(atHalf[0].widthDp, atHalf[1].widthDp, 1e-3f)
        assertEquals(12f, atHalf[0].widthDp, 1e-3f)

        // Clamping beyond bounds stays stable on last dot
        val clamped = computePostScrollDotFrames(totalDots = 4, continuousPage = 10f)
        assertEquals(18f, clamped[3].widthDp, 1e-3f)
        assertEquals(0f, clamped[3].gapAfterDp, 1e-3f)
    }

    @Test
    fun `sliding window tapers edge dots and hides off-window dots for long carousels`() {
        val mid = computePostScrollDotFrames(totalDots = 9, continuousPage = 4f, maxVisibleDots = 5)
        // Active center dot (4) is full pill width 18dp
        assertEquals(18f, mid[4].widthDp, 1e-3f)
        assertEquals(1f, mid[4].visibilityAlpha, 1e-3f)

        // Outer window edges (2 and 6) remain visible and slightly tapered (< 6dp)
        assertTrue(mid[2].visibilityAlpha in 0.5f..0.9f)
        assertTrue(mid[2].widthDp < 6f)
        assertEquals(mid[2].widthDp, mid[6].widthDp, 1e-3f)

        // Far off-window dots (0 and 8) collapse cleanly with zero gap
        assertEquals(0f, mid[0].visibilityAlpha, 1e-3f)
        assertEquals(0f, mid[0].gapAfterDp, 1e-3f)
        assertEquals(0f, mid[8].visibilityAlpha, 1e-3f)
        assertEquals(0f, mid[8].gapAfterDp, 1e-3f)
    }
}
