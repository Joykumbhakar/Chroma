package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicPickerPlaybackLogicTest {

    @Test
    fun `evaluateClipPlaybackTick computes progress and wraps cleanly at end of clip`() {
        val start = MusicPickerPlaybackLogic.evaluateClipPlaybackTick(
            positionMs = 30_000L,
            startSec = 30,
            loopDurationSec = 30
        )
        assertEquals(0f, start.progress, 0.001f)
        assertEquals(0, start.elapsedSec)
        assertFalse(start.shouldWrapToStart)

        val mid = MusicPickerPlaybackLogic.evaluateClipPlaybackTick(
            positionMs = 45_000L,
            startSec = 30,
            loopDurationSec = 30
        )
        assertEquals(0.5f, mid.progress, 0.001f)
        assertEquals(15, mid.elapsedSec)
        assertFalse(mid.shouldWrapToStart)

        val earlyMp3Keyframe = MusicPickerPlaybackLogic.evaluateClipPlaybackTick(
            positionMs = 29_500L,
            startSec = 30,
            loopDurationSec = 30
        )
        assertEquals(0f, earlyMp3Keyframe.progress, 0.001f)
        assertEquals(0, earlyMp3Keyframe.elapsedSec)
        assertFalse(earlyMp3Keyframe.shouldWrapToStart)

        val wrapped = MusicPickerPlaybackLogic.evaluateClipPlaybackTick(
            positionMs = 60_050L,
            startSec = 30,
            loopDurationSec = 30
        )
        assertEquals(0f, wrapped.progress, 0.001f)
        assertTrue(wrapped.shouldWrapToStart)
    }

    @Test
    fun `resolveMiniPlayerWindow preserves active trimmed clip instead of shrinking to 20s`() {
        val preserved = MusicPickerPlaybackLogic.resolveMiniPlayerWindow(
            playingTrackId = "track_1",
            activePreviewTrackId = "track_1",
            previewStartSec = 30,
            previewDurationSec = 60,
            trackChorusSec = 10,
            trackDurationSec = 245
        )
        assertEquals(30 to 60, preserved)

        val quickRowPreview = MusicPickerPlaybackLogic.resolveMiniPlayerWindow(
            playingTrackId = "track_2",
            activePreviewTrackId = "track_1",
            previewStartSec = 30,
            previewDurationSec = 60,
            trackChorusSec = 30,
            trackDurationSec = 73
        )
        assertEquals(30 to 20, quickRowPreview)
    }
}
