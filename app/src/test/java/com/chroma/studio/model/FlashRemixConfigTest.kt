package com.chroma.studio.model

import com.chroma.studio.data.FlashRemixHandoffStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashRemixConfigTest {

    @After
    fun tearDown() {
        FlashRemixHandoffStore.clear()
    }

    @Test
    fun clampStitchWindowEnforcesOneToFiveSecondBounds() {
        val longNormal = FlashRemixPolicy.clampStitchWindow(15_000L, 2_000L, 10_000L)
        assertEquals(2_000L to 7_000L, longNormal)

        val tooShort = FlashRemixPolicy.clampStitchWindow(15_000L, 4_000L, 4_200L)
        assertEquals(4_000L to 5_000L, tooShort)

        val nearEnd = FlashRemixPolicy.clampStitchWindow(6_000L, 5_600L, 6_000L)
        assertEquals(5_000L to 6_000L, nearEnd)
    }

    @Test
    fun attributionLabelsMatchModeSemantics() {
        assertEquals("Duet with @maya", FlashRemixPolicy.attributionLabel("duet_side", "@maya"))
        assertEquals("Duet with @maya", FlashRemixPolicy.attributionLabel("duet_top_bottom", "maya"))
        assertEquals("Stitched with @maya", FlashRemixPolicy.attributionLabel("stitch", "maya"))
        assertEquals("Reacted to @maya", FlashRemixPolicy.attributionLabel("pip_react", "maya"))
        assertEquals("Remix after @maya", FlashRemixPolicy.attributionLabel("sequence_after", "maya"))
        assertEquals("Remixed from @maya", FlashRemixPolicy.attributionLabel(null, "maya"))
        assertNull(FlashRemixPolicy.attributionLabel("stitch", "  "))
    }

    @Test
    fun remixPermissionsHonorLegacyAndGranularToggles() {
        val legacyDisabled = FlashVideo(id = "v1", turnOffRemix = true, allowVisualRemix = true, allowStitch = true, allowAudioRemix = true)
        assertFalse(FlashRemixPolicy.canVisualRemix(legacyDisabled))
        assertFalse(FlashRemixPolicy.canStitchRemix(legacyDisabled))
        assertFalse(FlashRemixPolicy.canAudioRemix(legacyDisabled))
        assertFalse(FlashRemixPolicy.canAnyRemix(legacyDisabled))

        val audioOnlyCreator = FlashVideo(id = "v2", turnOffRemix = false, allowVisualRemix = false, allowStitch = false, allowAudioRemix = true)
        assertFalse(FlashRemixPolicy.canVisualRemix(audioOnlyCreator))
        assertFalse(FlashRemixPolicy.canStitchRemix(audioOnlyCreator))
        assertTrue(FlashRemixPolicy.canAudioRemix(audioOnlyCreator))
        assertTrue(FlashRemixPolicy.canAnyRemix(audioOnlyCreator))
    }

    @Test
    fun handoffStorePreservesAndClearsConfigAcrossEntries() {
        val cfg = FlashRemixConfig(
            sourcePostId = "orig_99",
            sourceVideoUrl = "https://cdn.example.com/v.mp4",
            sourceLocalVideoUri = "file:///cache/v.mp4",
            sourceDurationMs = 9_000L,
            mode = FlashRemixMode.STITCH
        )
        FlashRemixHandoffStore.set(cfg)
        assertEquals(cfg, FlashRemixHandoffStore.peekForEntry("entry_1"))
        assertEquals(cfg, FlashRemixHandoffStore.peekForEntry("entry_1"))

        FlashRemixHandoffStore.update { it.copy(swapPanels = true) }
        assertTrue(FlashRemixHandoffStore.peek()?.swapPanels == true)

        FlashRemixHandoffStore.clear()
        assertNull(FlashRemixHandoffStore.peek())
    }

    @Test
    fun shouldRenderVisualCompositePreventsDoubleCompositingAfterExport() {
        val rawClipUri = "file:///cache/camera_video_1.mp4"
        val bakedUri = "file:///cache/pro_export_2.mp4"
        val visualCfg = FlashRemixConfig(
            sourcePostId = "orig_1",
            sourceVideoUrl = "https://cdn.example.com/orig.mp4",
            sourceLocalVideoUri = "file:///cache/orig.mp4",
            sourceDurationMs = 12_000L,
            mode = FlashRemixMode.PIP_REACT
        )
        assertTrue(visualCfg.shouldRenderVisualComposite(listOf(rawClipUri)))

        val bakedCfg = visualCfg.copy(alreadyBakedVideoUri = bakedUri)
        assertFalse(bakedCfg.shouldRenderVisualComposite(listOf(bakedUri)))
        assertTrue(bakedCfg.shouldRenderVisualComposite(listOf(rawClipUri)))

        val audioOnlyCfg = visualCfg.copy(mode = FlashRemixMode.AUDIO_ONLY)
        assertFalse(audioOnlyCfg.shouldRenderVisualComposite(listOf(rawClipUri)))
    }
}
