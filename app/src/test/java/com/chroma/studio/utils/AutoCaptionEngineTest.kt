package com.chroma.studio.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoCaptionEngineTest {

    @Test
    fun parseAndEncodeRoundTripSortedCues() {
        val input = listOf(
            TimedCaptionCue(2500L, 4500L, "Second phrase"),
            TimedCaptionCue(200L, 1800L, "First phrase")
        )
        val json = AutoCaptionEngine.encodeCaptionsJson(input)
        assertTrue(json.startsWith("["))

        val parsed = AutoCaptionEngine.parseCaptionsJson(json)
        assertEquals(2, parsed.size)
        assertEquals("First phrase", parsed[0].text)
        assertEquals("Second phrase", parsed[1].text)
        assertEquals(parsed[0], AutoCaptionEngine.findActiveCue(parsed, 900L))
        assertNull(AutoCaptionEngine.findActiveCue(parsed, 2100L))
    }

    @Test
    fun generateCuesStripsHashtagsAndRespectsDuration() {
        val cues = AutoCaptionEngine.generateCuesFromText(
            captionText = "Creating smooth glowing mesh gradients inside Oscellion Studio today #design #motion #art",
            totalDurationMs = 10_000L
        )
        assertTrue(cues.isNotEmpty())
        cues.forEach { cue ->
            assertFalse(cue.text.contains("#design"))
            assertTrue(cue.startMs >= 0L)
            assertTrue(cue.endMs <= 10_000L)
            assertTrue(cue.endMs > cue.startMs)
        }
        assertNotNull(AutoCaptionEngine.findActiveCue(cues, 500L))
    }
}
