package com.chroma.studio.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicNotificationLogicTest {

    @Test
    fun resolveTransportState_mapsTrackBufferingAndPlayingCorrectly() {
        assertEquals(
            MediaTransportState.STOPPED,
            MusicNotificationLogic.resolveTransportState(hasTrack = false, isBuffering = true, isPlaying = true)
        )
        assertEquals(
            MediaTransportState.BUFFERING,
            MusicNotificationLogic.resolveTransportState(hasTrack = true, isBuffering = true, isPlaying = true)
        )
        assertEquals(
            MediaTransportState.PLAYING,
            MusicNotificationLogic.resolveTransportState(hasTrack = true, isBuffering = false, isPlaying = true)
        )
        assertEquals(
            MediaTransportState.PAUSED,
            MusicNotificationLogic.resolveTransportState(hasTrack = true, isBuffering = false, isPlaying = false)
        )
    }

    @Test
    fun resolveCommandSet_disablesAllWithoutTrackAndEnablesControlsWhenActive() {
        val none = MusicNotificationLogic.resolveCommandSet(
            hasTrack = false,
            isPlaying = false,
            hasQueue = false,
            durationMs = 0L
        )
        assertFalse(none.canPlay)
        assertFalse(none.canPause)
        assertFalse(none.canSeek)
        assertFalse(none.canSkipNext)
        assertFalse(none.canStop)

        val playing = MusicNotificationLogic.resolveCommandSet(
            hasTrack = true,
            isPlaying = true,
            hasQueue = true,
            durationMs = 185_000L
        )
        assertFalse(playing.canPlay)
        assertTrue(playing.canPause)
        assertTrue(playing.canSeek)
        assertTrue(playing.canSkipPrevious)
        assertTrue(playing.canSkipNext)
        assertTrue(playing.canStop)

        val pausedSingleTrack = MusicNotificationLogic.resolveCommandSet(
            hasTrack = true,
            isPlaying = false,
            hasQueue = false,
            durationMs = 185_000L
        )
        assertTrue(pausedSingleTrack.canPlay)
        assertFalse(pausedSingleTrack.canPause)
        assertFalse(pausedSingleTrack.canSkipNext)
    }

    @Test
    fun clampSeekPosition_clampsNegativeAndOverflowBounds() {
        assertEquals(0L, MusicNotificationLogic.clampSeekPosition(-500L, 120_000L))
        assertEquals(45_000L, MusicNotificationLogic.clampSeekPosition(45_000L, 120_000L))
        assertEquals(120_000L, MusicNotificationLogic.clampSeekPosition(250_000L, 120_000L))
        assertEquals(0L, MusicNotificationLogic.clampSeekPosition(-10L, 0L))
    }

    @Test
    fun buildNotificationSubtitle_combinesArtistAndBadgeCleanly() {
        assertEquals(
            "Daft Punk • LOSSLESS · FLAC",
            MusicNotificationLogic.buildNotificationSubtitle("Daft Punk", "LOSSLESS · FLAC")
        )
        assertEquals(
            "Local Artist",
            MusicNotificationLogic.buildNotificationSubtitle("Local Artist", "LOCAL AUDIO")
        )
        assertEquals(
            "Local Audio • MP3",
            MusicNotificationLogic.buildNotificationSubtitle("", "MP3")
        )
    }

    @Test
    fun shouldDisplayNotification_onlyWhenTrackActiveAndNotDismissed() {
        assertTrue(MusicNotificationLogic.shouldDisplayNotification(hasTrack = true, isDismissed = false))
        assertFalse(MusicNotificationLogic.shouldDisplayNotification(hasTrack = true, isDismissed = true))
        assertFalse(MusicNotificationLogic.shouldDisplayNotification(hasTrack = false, isDismissed = false))
    }
}
