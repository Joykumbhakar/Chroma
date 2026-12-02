package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayTourGuideTest {

    @Test
    fun placesBubbleAboveBottomDockTargetAndPointsDown() {
        val placement = TourBubblePlacementMath.compute(
            targetLeft = 400f,
            targetTop = 1900f,
            targetRight = 560f,
            targetBottom = 2020f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2200f,
            cardWidthPx = 800f,
            cardHeightPx = 420f,
            horizontalMarginPx = 32f,
            topSafeMarginPx = 100f,
            bottomSafeMarginPx = 60f,
            gapFromTargetPx = 24f,
            arrowMarginFromEdgePx = 68f
        )

        assertTrue(placement.pointsDown)
        assertEquals(1900f - 24f - 420f, placement.cardTopPx, 0.01f)
        // Target center X = 480, cardLeft = 480 - 400 = 80 -> arrow center inside card = 400
        assertEquals(80f, placement.cardLeftPx, 0.01f)
        assertEquals(400f, placement.arrowTipXInCardPx, 0.01f)
    }

    @Test
    fun placesBubbleBelowHeaderButtonAndPointsUp() {
        val placement = TourBubblePlacementMath.compute(
            targetLeft = 40f,
            targetTop = 110f,
            targetRight = 148f,
            targetBottom = 218f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2200f,
            cardWidthPx = 820f,
            cardHeightPx = 420f,
            horizontalMarginPx = 32f,
            topSafeMarginPx = 100f,
            bottomSafeMarginPx = 60f,
            gapFromTargetPx = 24f,
            arrowMarginFromEdgePx = 68f
        )

        assertFalse(placement.pointsDown)
        assertEquals(218f + 24f, placement.cardTopPx, 0.01f)
        // Target center X = 94 -> clamped cardLeft = 32 -> relative X = 62 -> clamped arrow edge = 68
        assertEquals(32f, placement.cardLeftPx, 0.01f)
        assertEquals(68f, placement.arrowTipXInCardPx, 0.01f)
    }

    @Test
    fun clampsRightCornerDockTargetWithoutClippingCardOffscreen() {
        val placement = TourBubblePlacementMath.compute(
            targetLeft = 920f,
            targetTop = 1920f,
            targetRight = 1040f,
            targetBottom = 2040f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2200f,
            cardWidthPx = 820f,
            cardHeightPx = 400f,
            horizontalMarginPx = 32f,
            topSafeMarginPx = 100f,
            bottomSafeMarginPx = 60f,
            gapFromTargetPx = 24f,
            arrowMarginFromEdgePx = 68f
        )

        val expectedCardLeft = 1080f - 32f - 820f // 228f
        assertEquals(expectedCardLeft, placement.cardLeftPx, 0.01f)
        // target center X = 980 -> relative arrow = 980 - 228 = 752f (== 820 - 68f!)
        assertEquals(752f, placement.arrowTipXInCardPx, 0.01f)
    }
}
