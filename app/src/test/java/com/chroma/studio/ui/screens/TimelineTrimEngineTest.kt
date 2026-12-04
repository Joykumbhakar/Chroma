package com.chroma.studio.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineTrimEngineTest {

    @Test
    fun `video left trim adjusts trimStart only and shifts keyframes cleanly`() {
        val keyframes = listOf(
            FcpKeyframe(timeOffsetSec = 0.5f, scale = 1.1f),
            FcpKeyframe(timeOffsetSec = 4.0f, scale = 1.4f)
        )

        // Dragging Left handle right (+2s) trims trimStart forward to 3s while end stays 10s
        val trimmed = TimelineTrimEngine.applyLeftTrim(
            trimStartSec = 1f,
            trimEndSec = 10f,
            durationSec = 10f,
            keyframes = keyframes,
            deltaTimelineSec = 2f,
            isPhoto = false
        )
        assertEquals(3f, trimmed.trimStartSec, 0.001f)
        assertEquals(10f, trimmed.trimEndSec, 0.001f)
        assertEquals(-2f, trimmed.timelineDurationDeltaSec, 0.001f)
        assertEquals(1, trimmed.keyframes.size)
        assertEquals(2.0f, trimmed.keyframes.first().timeOffsetSec, 0.001f)

        // Dragging Left handle past trimEnd clamps to MIN_TRIM_MEDIA_SEC
        val clamped = TimelineTrimEngine.applyLeftTrim(
            trimStartSec = 1f,
            trimEndSec = 10f,
            durationSec = 10f,
            keyframes = keyframes,
            deltaTimelineSec = 25f,
            isPhoto = false
        )
        assertEquals(9.75f, clamped.trimStartSec, 0.001f)
        assertEquals(10f, clamped.trimEndSec, 0.001f)
    }

    @Test
    fun `photo left handle trims and expands uniformly without mode-flip bugs`() {
        // Dragging Left handle LEFT (-2.3s) expands duration cleanly to 6.9s with trimStartSec staying 0
        val expanded = TimelineTrimEngine.applyLeftTrim(
            trimStartSec = 0f,
            trimEndSec = 4.6f,
            durationSec = 4.6f,
            deltaTimelineSec = -2.3f,
            isPhoto = true
        )
        assertEquals(0f, expanded.trimStartSec, 0.001f)
        assertEquals(6.9f, expanded.trimEndSec, 0.001f)
        assertEquals(2.3f, expanded.timelineDurationDeltaSec, 0.001f)

        // Dragging Left handle RIGHT (+1.6s) trims duration down cleanly to 5.3s with trimStartSec staying 0
        val shrunk = TimelineTrimEngine.applyLeftTrim(
            trimStartSec = expanded.trimStartSec,
            trimEndSec = expanded.trimEndSec,
            durationSec = expanded.durationSec,
            deltaTimelineSec = 1.6f,
            isPhoto = true
        )
        assertEquals(0f, shrunk.trimStartSec, 0.001f)
        assertEquals(5.3f, shrunk.trimEndSec, 0.001f)
        assertEquals(-1.6f, shrunk.timelineDurationDeltaSec, 0.001f)

        // Clamps within 0.25s..60s
        val maxExpanded = TimelineTrimEngine.applyLeftTrim(
            trimStartSec = 0f,
            trimEndSec = 4.6f,
            durationSec = 4.6f,
            deltaTimelineSec = -120f,
            isPhoto = true
        )
        assertEquals(TimelineTrimEngine.MAX_PHOTO_DUR_SEC, maxExpanded.trimEndSec, 0.001f)
        val minShrunk = TimelineTrimEngine.applyLeftTrim(
            trimStartSec = 0f,
            trimEndSec = 4.6f,
            durationSec = 4.6f,
            deltaTimelineSec = 30f,
            isPhoto = true
        )
        assertEquals(TimelineTrimEngine.MIN_TRIM_MEDIA_SEC, minShrunk.trimEndSec, 0.001f)
    }

    @Test
    fun `right trim clamps video to duration and expands photo to 60s`() {
        val expandedVideo = TimelineTrimEngine.applyRightTrim(
            trimStartSec = 2f,
            trimEndSec = 6f,
            durationSec = 8f,
            deltaTimelineSec = 10f,
            isPhoto = false
        )
        assertEquals(8f, expandedVideo.trimEndSec, 0.001f)

        val expandedPhoto = TimelineTrimEngine.applyRightTrim(
            trimStartSec = 0f,
            trimEndSec = 5f,
            durationSec = 5f,
            deltaTimelineSec = 10f,
            isPhoto = true
        )
        assertEquals(15f, expandedPhoto.trimEndSec, 0.001f)
        assertEquals(15f, expandedPhoto.durationSec, 0.001f)
    }

    @Test
    fun `applyClipSlip preserves clip window duration and clamps inside video source`() {
        val (s1, e1) = TimelineTrimEngine.applyClipSlip(
            trimStartSec = 2f,
            trimEndSec = 6f,
            durationSec = 15f,
            deltaMediaSec = 5f,
            isPhoto = false
        )
        assertEquals(7f, s1, 0.001f)
        assertEquals(11f, e1, 0.001f)
        assertEquals(4f, e1 - s1, 0.001f)

        val (sMax, eMax) = TimelineTrimEngine.applyClipSlip(
            trimStartSec = 2f,
            trimEndSec = 6f,
            durationSec = 15f,
            deltaMediaSec = 50f,
            isPhoto = false
        )
        assertEquals(11f, sMax, 0.001f)
        assertEquals(15f, eMax, 0.001f)

        val (sMin, eMin) = TimelineTrimEngine.applyClipSlip(
            trimStartSec = 2f,
            trimEndSec = 6f,
            durationSec = 15f,
            deltaMediaSec = -20f,
            isPhoto = false
        )
        assertEquals(0f, sMin, 0.001f)
        assertEquals(4f, eMin, 0.001f)
    }
}
