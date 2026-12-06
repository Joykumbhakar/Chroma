package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HorizonWaveGlowTest {

    @Test
    fun computeWaveformBeatEnergy_returnsZeroWhenPaused() {
        val waveform = listOf(0.2f, 0.9f, 0.4f, 0.8f)
        val energy = MusicBeatWaveLogic.computeWaveformBeatEnergy(
            waveform = waveform,
            progress = 0.5f,
            isPlaying = false,
            elapsedSec = 1.2f
        )
        assertEquals(0f, energy, 0.0001f)
    }

    @Test
    fun computeWaveformBeatEnergy_staysClampedWithinNormalizedRange() {
        val highWaveform = List(32) { 1f }
        val quietWaveform = List(32) { 0f }

        val peakEnergy = MusicBeatWaveLogic.computeWaveformBeatEnergy(
            waveform = highWaveform,
            progress = 0.5f,
            isPlaying = true,
            elapsedSec = 0.12f
        )
        val quietEnergy = MusicBeatWaveLogic.computeWaveformBeatEnergy(
            waveform = quietWaveform,
            progress = 0.5f,
            isPlaying = true,
            elapsedSec = 0.36f
        )

        assertTrue("Expected peak energy in [0.14, 1.0], got $peakEnergy", peakEnergy in 0.14f..1f)
        assertTrue("Expected quiet energy in [0.14, 1.0], got $quietEnergy", quietEnergy in 0.14f..1f)
        assertTrue("Expected loud waveform ($peakEnergy) > quiet waveform ($quietEnergy)", peakEnergy > quietEnergy)
    }

    @Test
    fun computeWaveformBeatEnergy_handlesEmptyWaveformAndOutOfBoundsProgress() {
        val energyStart = MusicBeatWaveLogic.computeWaveformBeatEnergy(
            waveform = emptyList(),
            progress = -2.0f,
            isPlaying = true,
            elapsedSec = 0.0f
        )
        val energyEnd = MusicBeatWaveLogic.computeWaveformBeatEnergy(
            waveform = emptyList(),
            progress = 3.5f,
            isPlaying = true,
            elapsedSec = 0.24f
        )

        assertTrue(energyStart in 0.14f..1f)
        assertTrue(energyEnd in 0.14f..1f)
    }

    @Test
    fun paletteForTrackSeed_handlesNegativeSeedsAndCyclesCuratedPalettes() {
        val p0 = MusicBeatWaveLogic.paletteForTrackSeed(0L)
        val p1 = MusicBeatWaveLogic.paletteForTrackSeed(1L)
        val pNeg = MusicBeatWaveLogic.paletteForTrackSeed(-5L)

        assertNotEquals(p0.primary, p1.primary)
        assertEquals(p1.primary, pNeg.primary)
    }

    @Test
    fun extractVibrantPaletteFromBitmap_fallsBackCleanlyOnNullBitmap() {
        val fallback = MusicBeatWaveLogic.paletteForTrackSeed(2L)
        val resolved = MusicBeatWaveLogic.extractVibrantPaletteFromBitmap(bitmap = null, fallbackSeed = 2L)
        assertEquals(fallback, resolved)
    }
}
