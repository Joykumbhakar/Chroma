package com.chroma.studio.chat.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IosCameraMathTest {

    @Test
    fun `computeAccelerometerRollDegrees and horizon level detection work accurately`() {
        assertEquals(0f, IosCameraMath.computeAccelerometerRollDegrees(0f, 9.81f), 0.1f)
        assertTrue(IosCameraMath.isHorizonLeveled(0.9f))
        assertTrue(IosCameraMath.isHorizonLeveled(-89.2f))
        assertFalse(IosCameraMath.isHorizonLeveled(14f))

        assertEquals(12f, IosCameraMath.normalizeReticleTiltDegrees(12f), 0.01f)
        assertEquals(-5f, IosCameraMath.normalizeReticleTiltDegrees(85f), 0.01f)
    }

    @Test
    fun `resolveCenterCropRect computes accurate centered square and 4_3 crops`() {
        val squareFromTall = IosCameraMath.resolveCenterCropRect(
            sourceWidth = 1080,
            sourceHeight = 1920,
            targetWidthRatio = 1f,
            targetHeightRatio = 1f
        )
        assertEquals(CameraCropRect(left = 0, top = 420, width = 1080, height = 1080), squareFromTall)

        val fourThreeFromTall = IosCameraMath.resolveCenterCropRect(
            sourceWidth = 1080,
            sourceHeight = 1920,
            targetWidthRatio = 3f,
            targetHeightRatio = 4f
        )
        assertEquals(1080, fourThreeFromTall.width)
        assertEquals(1440, fourThreeFromTall.height)
        assertEquals(240, fourThreeFromTall.top)
    }

    @Test
    fun `formatEvLabel formatRecordingDuration and resolveVisibleZoomStops behave cleanly`() {
        assertEquals("+1.0 EV", IosCameraMath.formatEvLabel(3, stepEv = 0.333f))
        assertEquals("-0.7 EV", IosCameraMath.formatEvLabel(-2, stepEv = 0.333f))
        assertEquals("00:05", IosCameraMath.formatRecordingDuration(5))
        assertEquals("01:05", IosCameraMath.formatRecordingDuration(65))

        assertEquals(listOf(0.5f, 1f, 2f, 3f, 5f), IosCameraMath.resolveVisibleZoomStops(0.5f, 8f))
        assertEquals(listOf(1f, 2f), IosCameraMath.resolveVisibleZoomStops(1f, 2.2f))
    }
}
