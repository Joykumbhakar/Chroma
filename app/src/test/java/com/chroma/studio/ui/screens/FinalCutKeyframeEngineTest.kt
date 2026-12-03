package com.chroma.studio.ui.screens

import android.net.TestStubUri
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FinalCutKeyframeEngineTest {

    private fun stubUri(): Uri = TestStubUri.create()

    private fun sampleClip(
        durationSec: Float = 10f,
        scale: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f,
        rotationAngle: Float = 0f,
        keyframes: List<FcpKeyframe> = emptyList()
    ): FcpClip = FcpClip(
        id = "clip-test",
        uri = stubUri(),
        name = "TestClip",
        durationSec = durationSec,
        trimStartSec = 0f,
        trimEndSec = durationSec,
        scale = scale,
        panX = panX,
        panY = panY,
        rotationAngle = rotationAngle,
        keyframes = keyframes
    )

    @Test
    fun `evaluateKeyframeEasing hits exact endpoints and expected shapes`() {
        KeyframeEasing.entries.forEach { easing ->
            assertEquals("${easing.name} t=0", 0f, evaluateKeyframeEasing(easing, 0f), 1e-4f)
            assertEquals("${easing.name} t=1", 1f, evaluateKeyframeEasing(easing, 1f), 1e-4f)
        }

        // Linear is identity
        assertEquals(0.25f, evaluateKeyframeEasing(KeyframeEasing.LINEAR, 0.25f), 1e-4f)
        assertEquals(0.5f, evaluateKeyframeEasing(KeyframeEasing.LINEAR, 0.5f), 1e-4f)

        // Ease In starts slow (< linear at t=0.5), Ease Out finishes slow (> linear at t=0.5)
        assertTrue(evaluateKeyframeEasing(KeyframeEasing.EASE_IN, 0.5f) < 0.25f)
        assertTrue(evaluateKeyframeEasing(KeyframeEasing.EASE_OUT, 0.5f) > 0.75f)

        // Ease In-Out is symmetric around 0.5
        assertEquals(0.5f, evaluateKeyframeEasing(KeyframeEasing.EASE_IN_OUT, 0.5f), 1e-4f)

        // Spring overshoots slightly before settling to 1
        val springSamples = (1..20).map { evaluateKeyframeEasing(KeyframeEasing.SPRING, it / 20f) }
        assertTrue("Expected spring overshoot > 1.0", springSamples.any { it > 1.0f })
    }

    @Test
    fun `lerpAngleDegrees takes shortest angular path across 180 boundary`() {
        val mid = lerpAngleDegrees(170f, -170f, 0.5f)
        assertEquals(180f, abs(mid), 1e-3f)

        assertEquals(0f, lerpAngleDegrees(-20f, 20f, 0.5f), 1e-3f)
        // Shortest path from -100 to 180 (-180) is -80 deg -> at t=0.1, angle is -108 deg
        assertEquals(-108f, lerpAngleDegrees(-100f, 180f, 0.1f), 1e-3f)
        assertEquals(-90f, lerpAngleDegrees(-100f, 0f, 0.1f), 1e-3f)
    }

    @Test
    fun `evaluateClipTransformAt interpolates using segment outgoing easing and clamps outside bounds`() {
        val clip = sampleClip(
            keyframes = listOf(
                FcpKeyframe(0f, scale = 1f, panX = 0f, rotationAngle = 0f, easing = KeyframeEasing.LINEAR),
                FcpKeyframe(2f, scale = 2f, panX = 100f, rotationAngle = 90f, easing = KeyframeEasing.EASE_IN),
                FcpKeyframe(4f, scale = 4f, panX = 300f, rotationAngle = 180f)
            )
        )

        // Before first keyframe clamps to first
        val before = evaluateClipTransformAt(clip, -0.5f)
        assertEquals(1f, before.scale, 1e-4f)
        assertEquals(0f, before.panX, 1e-4f)

        // First segment [0, 2] uses LINEAR -> midpoint is exact mean
        val seg1Mid = evaluateClipTransformAt(clip, 1f)
        assertEquals(1.5f, seg1Mid.scale, 1e-4f)
        assertEquals(50f, seg1Mid.panX, 1e-4f)
        assertEquals(45f, seg1Mid.rotationAngle, 1e-4f)

        // Second segment [2, 4] uses EASE_IN -> at t=0.5 (t^3 = 0.125), progress is 0.125
        val seg2Mid = evaluateClipTransformAt(clip, 3f)
        assertEquals(2.25f, seg2Mid.scale, 1e-3f)
        assertEquals(125f, seg2Mid.panX, 1e-2f)

        // After last keyframe clamps to last
        val after = evaluateClipTransformAt(clip, 9f)
        assertEquals(4f, after.scale, 1e-4f)
        assertEquals(300f, after.panX, 1e-4f)
    }

    @Test
    fun `applyTransformToClipAtPlayhead updates snapped keyframe while preserving easing and inserts outside snap`() {
        val initial = sampleClip(
            keyframes = listOf(
                FcpKeyframe(1.0f, scale = 1.0f, easing = KeyframeEasing.SPRING)
            )
        )

        // Within FCP_KEYFRAME_SNAP_SEC (0.10f) -> replaces in place & keeps SPRING easing
        val updated = applyTransformToClipAtPlayhead(
            clip = initial,
            clipElapsedSec = 1.05f,
            newScale = 1.6f,
            newPanX = 24f,
            newPanY = -12f,
            newRotation = 15f
        )
        assertEquals(1, updated.keyframes.size)
        assertEquals(1.0f, updated.keyframes[0].timeOffsetSec, 1e-4f)
        assertEquals(1.6f, updated.keyframes[0].scale, 1e-4f)
        assertEquals(KeyframeEasing.SPRING, updated.keyframes[0].easing)

        // Outside snap tolerance -> inserts new sorted keyframe
        val inserted = applyTransformToClipAtPlayhead(
            clip = updated,
            clipElapsedSec = 2.5f,
            newScale = 2.0f,
            newPanX = 40f,
            newPanY = 0f,
            newRotation = 30f
        )
        assertEquals(2, inserted.keyframes.size)
        assertEquals(1.0f, inserted.keyframes[0].timeOffsetSec, 1e-4f)
        assertEquals(2.5f, inserted.keyframes[1].timeOffsetSec, 1e-4f)
    }

    @Test
    fun `toggleClipKeyframeAt adds interpolated keyframe then removes it within snap tolerance`() {
        val base = sampleClip(
            keyframes = listOf(
                FcpKeyframe(0f, scale = 1f, easing = KeyframeEasing.LINEAR),
                FcpKeyframe(4f, scale = 2f)
            )
        )

        val (withThird, added) = toggleClipKeyframeAt(base, 2f)
        assertTrue(added)
        assertEquals(3, withThird.keyframes.size)
        val midKf = withThird.keyframes[1]
        assertEquals(2f, midKf.timeOffsetSec, 1e-4f)
        assertEquals(1.5f, midKf.scale, 1e-3f)

        val (afterRemove, stillAdded) = toggleClipKeyframeAt(withThird, 2.04f)
        assertFalse(stillAdded)
        assertEquals(2, afterRemove.keyframes.size)
    }

    @Test
    fun `updateClipKeyframeEasingAt and applyKeyframePresetToClip configure keyframes cleanly`() {
        val clip = sampleClip(durationSec = 8f)

        val zoomIn = applyKeyframePresetToClip(clip, KeyframeMotionPreset.ZOOM_IN)
        assertEquals(2, zoomIn.keyframes.size)
        assertEquals(1.0f, zoomIn.keyframes.first().scale, 1e-4f)
        assertEquals(1.32f, zoomIn.keyframes.last().scale, 1e-4f)

        val zoomOut = applyKeyframePresetToClip(clip, KeyframeMotionPreset.ZOOM_OUT)
        assertEquals(2, zoomOut.keyframes.size)
        assertEquals(1.32f, zoomOut.keyframes.first().scale, 1e-4f)
        assertEquals(1.0f, zoomOut.keyframes.last().scale, 1e-4f)

        val panSweep = applyKeyframePresetToClip(clip, KeyframeMotionPreset.PAN_SWEEP)
        assertEquals(2, panSweep.keyframes.size)
        assertEquals(-48f, panSweep.keyframes.first().panX, 1e-4f)
        assertEquals(48f, panSweep.keyframes.last().panX, 1e-4f)

        val popIn = applyKeyframePresetToClip(clip, KeyframeMotionPreset.POP_IN)
        assertEquals(2, popIn.keyframes.size)
        assertEquals(KeyframeEasing.SPRING, popIn.keyframes.first().easing)

        val retuned = updateClipKeyframeEasingAt(popIn, 0f, KeyframeEasing.LINEAR)
        assertEquals(KeyframeEasing.LINEAR, retuned.keyframes.first().easing)
    }

    @Test
    fun `splitClipKeyframes preserves exact continuity at split point across both halves`() {
        val clip = sampleClip(
            durationSec = 6f,
            keyframes = listOf(
                FcpKeyframe(0f, scale = 1f, panX = 0f, easing = KeyframeEasing.LINEAR),
                FcpKeyframe(4f, scale = 2f, panX = 100f, easing = KeyframeEasing.EASE_OUT),
                FcpKeyframe(6f, scale = 2.5f, panX = 200f)
            )
        )

        val splitAt = 2.0f
        val (left, right) = splitClipKeyframes(clip, splitAt)

        // Left half ends cleanly at splitAt with interpolated scale=1.5, panX=50
        assertEquals(2, left.size)
        assertEquals(0f, left.first().timeOffsetSec, 1e-4f)
        assertEquals(2.0f, left.last().timeOffsetSec, 1e-4f)
        assertEquals(1.5f, left.last().scale, 1e-3f)
        assertEquals(50f, left.last().panX, 1e-2f)

        // Right half starts at 0f with exact same boundary transform and shifted downstream keyframes
        assertEquals(3, right.size)
        assertEquals(0f, right.first().timeOffsetSec, 1e-4f)
        assertEquals(1.5f, right.first().scale, 1e-3f)
        assertEquals(50f, right.first().panX, 1e-2f)
        assertEquals(2.0f, right[1].timeOffsetSec, 1e-4f)
        assertEquals(4.0f, right[2].timeOffsetSec, 1e-4f)
    }
}
