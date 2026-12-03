package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private data class FakeTrackMeta(
    override val id: Long,
    override val title: String,
    override val artist: String = "Artist",
    override val album: String = "Album",
    override val durationMs: Long = 90_000L,
    override val dateAddedSec: Long = 1_000L,
    override val mimeType: String = "audio/mpeg",
    override val displayName: String = "$title.mp3"
) : DeviceTrackMeta

class DeviceMusicPlayerEngineTest {

    private val sampleTracks = listOf(
        FakeTrackMeta(1L, "Zulu Beat", artist = "Neo", durationMs = 20_000L, dateAddedSec = 300L, displayName = "zulu.flac", mimeType = "audio/flac"),
        FakeTrackMeta(2L, "Alpha Drift", artist = "Luna", durationMs = 95_000L, dateAddedSec = 100L, displayName = "alpha.mp3", mimeType = "audio/mpeg"),
        FakeTrackMeta(3L, "Midday Glow", artist = "Solaris", album = "Sunlit", durationMs = 190_000L, dateAddedSec = 500L, displayName = "midday.m4a", mimeType = "audio/mp4a-latm"),
        FakeTrackMeta(4L, "Echoes", artist = "Kora", durationMs = 15_000L, dateAddedSec = 400L, displayName = "echoes.wav", mimeType = "audio/wav")
    )

    @Test
    fun `AppleRepeatMode next cycles cleanly OFF to ALL to ONE to OFF`() {
        assertEquals(AppleRepeatMode.ALL, AppleRepeatMode.OFF.next())
        assertEquals(AppleRepeatMode.ONE, AppleRepeatMode.ALL.next())
        assertEquals(AppleRepeatMode.OFF, AppleRepeatMode.ONE.next())
    }

    @Test
    fun `filterAndSortTracks filters by query and duration buckets and sorts cleanly`() {
        val shortTitleAsc = DeviceMusicPlayerEngine.filterAndSortTracks(
            sampleTracks, query = "", filter = DeviceLibraryFilter.SHORT, sortOrder = DeviceMusicSortOrder.TITLE_ASC
        )
        assertEquals(listOf(4L, 1L), shortTitleAsc.map { it.id })

        val standard = DeviceMusicPlayerEngine.filterAndSortTracks(
            sampleTracks, query = "", filter = DeviceLibraryFilter.STANDARD, sortOrder = DeviceMusicSortOrder.TITLE_ASC
        )
        assertEquals(listOf(2L), standard.map { it.id })

        val longTracks = DeviceMusicPlayerEngine.filterAndSortTracks(
            sampleTracks, query = "", filter = DeviceLibraryFilter.LONG, sortOrder = DeviceMusicSortOrder.TITLE_ASC
        )
        assertEquals(listOf(3L), longTracks.map { it.id })

        val byLongest = DeviceMusicPlayerEngine.filterAndSortTracks(
            sampleTracks, query = "", filter = DeviceLibraryFilter.ALL, sortOrder = DeviceMusicSortOrder.LONGEST
        )
        assertEquals(listOf(3L, 2L, 1L, 4L), byLongest.map { it.id })

        val byRecent = DeviceMusicPlayerEngine.filterAndSortTracks(
            sampleTracks, query = "sunlit", filter = DeviceLibraryFilter.RECENT, sortOrder = DeviceMusicSortOrder.TITLE_ASC
        )
        assertEquals(listOf(3L), byRecent.map { it.id })
    }

    @Test
    fun `buildPlaybackQueueIds keeps anchor track first when shuffling`() {
        val pool = listOf(10L, 20L, 30L, 40L, 50L)
        val shuffled = DeviceMusicPlayerEngine.buildPlaybackQueueIds(
            poolIds = pool,
            shuffleEnabled = true,
            anchorTrackId = 30L,
            seed = 42L
        )
        assertEquals(5, shuffled.size)
        assertEquals(30L, shuffled.first())
        assertEquals(pool.toSet(), shuffled.toSet())
    }

    @Test
    fun `resolveTrackAfterCompletion respects OFF ALL and ONE repeat modes`() {
        val queue = listOf(1L, 2L, 3L)

        // Mid-queue advances normally in OFF and ALL
        assertEquals(2L, DeviceMusicPlayerEngine.resolveTrackAfterCompletion(queue, 1L, AppleRepeatMode.OFF))
        assertEquals(2L, DeviceMusicPlayerEngine.resolveTrackAfterCompletion(queue, 1L, AppleRepeatMode.ALL))

        // End of queue stops for OFF, wraps for ALL
        assertNull(DeviceMusicPlayerEngine.resolveTrackAfterCompletion(queue, 3L, AppleRepeatMode.OFF))
        assertEquals(1L, DeviceMusicPlayerEngine.resolveTrackAfterCompletion(queue, 3L, AppleRepeatMode.ALL))

        // Repeat ONE keeps replaying current track
        assertEquals(2L, DeviceMusicPlayerEngine.resolveTrackAfterCompletion(queue, 2L, AppleRepeatMode.ONE))
    }

    @Test
    fun `resolveManualSkipTrackId wraps cleanly forward and backward`() {
        val queue = listOf(11L, 22L, 33L)
        assertEquals(22L, DeviceMusicPlayerEngine.resolveManualSkipTrackId(queue, 11L, +1))
        assertEquals(33L, DeviceMusicPlayerEngine.resolveManualSkipTrackId(queue, 11L, -1))
        assertEquals(11L, DeviceMusicPlayerEngine.resolveManualSkipTrackId(queue, 33L, +1))
    }

    @Test
    fun `detectAudioFormatBadge and isLosslessBadge identify codecs cleanly`() {
        val flac = DeviceMusicPlayerEngine.detectAudioFormatBadge("Track", "song.flac", "audio/flac")
        val wav = DeviceMusicPlayerEngine.detectAudioFormatBadge("Master", "master.WAV", "")
        val mp3 = DeviceMusicPlayerEngine.detectAudioFormatBadge("Mix", "mix.mp3", "audio/mpeg")
        val aac = DeviceMusicPlayerEngine.detectAudioFormatBadge("Demo", "demo.m4a", "audio/mp4a-latm")

        assertEquals("LOSSLESS · FLAC", flac)
        assertTrue(DeviceMusicPlayerEngine.isLosslessBadge(flac))
        assertEquals("LOSSLESS · WAV", wav)
        assertTrue(DeviceMusicPlayerEngine.isLosslessBadge(wav))
        assertEquals("MP3", mp3)
        assertFalse(DeviceMusicPlayerEngine.isLosslessBadge(mp3))
        assertEquals("AAC · M4A", aac)
    }

    @Test
    fun `formatTotalLibraryDuration and normalizeWaveformPeaks produce clean ranges`() {
        assertEquals("2h 5m", DeviceMusicPlayerEngine.formatTotalLibraryDuration((2 * 3600 + 5 * 60) * 1000L))
        assertEquals("14m", DeviceMusicPlayerEngine.formatTotalLibraryDuration(14 * 60 * 1000L))

        val bars = DeviceMusicPlayerEngine.normalizeWaveformPeaks(floatArrayOf(0f, 50f, 100f, 25f), targetBars = 16)
        assertEquals(16, bars.size)
        assertTrue(bars.all { it in 0.18f..1.0f })
        assertEquals(1.0f, bars.maxOrNull() ?: 0f, 0.001f)
    }
}
