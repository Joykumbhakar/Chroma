package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostVideoAspectRatioTest {

    @Test
    fun resolveVideoDisplayAspectRatio_handlesStandardAndRotatedStreams() {
        // Portrait 9:16 stream
        assertEquals(9f / 16f, resolveVideoDisplayAspectRatio(1080, 1920), 0.001f)

        // Landscape 16:9 stream with 90deg unapplied rotation swaps to portrait 9:16
        assertEquals(
            9f / 16f,
            resolveVideoDisplayAspectRatio(1920, 1080, unappliedRotationDegrees = 90),
            0.001f
        )

        // Landscape 16:9 stream with 270deg unapplied rotation swaps to portrait 9:16
        assertEquals(
            9f / 16f,
            resolveVideoDisplayAspectRatio(1920, 1080, unappliedRotationDegrees = 270),
            0.001f
        )

        // Invalid dimensions fall back cleanly
        assertEquals(9f / 16f, resolveVideoDisplayAspectRatio(0, 0), 0.001f)
    }

    @Test
    fun shouldMatchVideoHeightInContainer_preservesAspectRatioWithoutStretching() {
        val portraitVideo = 9f / 16f

        // Landscape screen (~16:9 = 1.777) playing portrait 9:16 video -> constrain by height
        assertTrue(shouldMatchVideoHeightInContainer(16f / 9f, portraitVideo))

        // Feed box clamped at 540dp height (412/540 = 0.763) playing portrait 9:16 -> constrain by height
        assertTrue(shouldMatchVideoHeightInContainer(412f / 540f, portraitVideo))

        // Tall portrait phone (9:20 = 0.45) playing portrait 9:16 -> constrain by width
        assertFalse(shouldMatchVideoHeightInContainer(9f / 20f, portraitVideo))

        // Portrait phone playing horizontal 16:9 video -> constrain by width
        assertFalse(shouldMatchVideoHeightInContainer(9f / 20f, 16f / 9f))
    }
}
