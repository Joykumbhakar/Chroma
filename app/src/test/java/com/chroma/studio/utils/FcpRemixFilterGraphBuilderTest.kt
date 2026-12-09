package com.chroma.studio.utils

import com.chroma.studio.model.FlashRemixConfig
import com.chroma.studio.model.FlashRemixMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FcpRemixFilterGraphBuilderTest {

    private fun baseConfig(
        mode: FlashRemixMode,
        swapPanels: Boolean = false,
        fitInsteadOfCrop: Boolean = false
    ) = FlashRemixConfig(
        sourcePostId = "post_orig_1",
        sourceVideoUrl = "https://cdn.example.com/orig.mp4",
        sourceLocalVideoUri = "file:///cache/orig.mp4",
        sourceDurationMs = 15_000L,
        sourceHasAudio = true,
        sourceAuthorId = "author_1",
        sourceAuthorUsername = "creator",
        mode = mode,
        swapPanels = swapPanels,
        fitInsteadOfCrop = fitInsteadOfCrop,
        pipNormalizedX = 0.6f,
        pipNormalizedY = 0.1f,
        pipScale = 0.33f,
        stitchTrimStartMs = 2_000L,
        stitchTrimEndMs = 6_500L,
        originalAudioVolume = 0.8f,
        creatorMicVolume = 1.2f
    )

    @Test
    fun sideBySideUsesHstackFfmpeg4MixAndHonorsSwapAndFit() {
        val defaultRes = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = null,
            creatorVideoStream = "[v_concat]",
            creatorAudioStream = "[a_concat]",
            creatorDurationSec = 10f,
            config = baseConfig(FlashRemixMode.SIDE_BY_SIDE, swapPanels = false, fitInsteadOfCrop = false),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true
        )

        assertTrue(defaultRes.filterFragment.contains("scale=540:1920:force_original_aspect_ratio=increase,crop=540:1920"))
        assertTrue(defaultRes.filterFragment.contains("[v_rmx_orig][v_rmx_creator]hstack=inputs=2"))
        assertTrue(defaultRes.filterFragment.contains("amix=inputs=2:duration=first:dropout_transition=2,volume=2.0"))
        assertFalse(defaultRes.filterFragment.contains("normalize="))
        assertFalse(defaultRes.filterFragment.contains("geq="))
        assertEquals("[v_remix]", defaultRes.outputVideoStream)
        assertEquals("[a_remix]", defaultRes.outputAudioStream)

        val swappedFit = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = null,
            creatorVideoStream = "[v_concat]",
            creatorAudioStream = "[a_concat]",
            creatorDurationSec = 10f,
            config = baseConfig(FlashRemixMode.SIDE_BY_SIDE, swapPanels = true, fitInsteadOfCrop = true),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true
        )
        assertTrue(swappedFit.filterFragment.contains("scale=540:1920:force_original_aspect_ratio=decrease,pad=540:1920"))
        assertTrue(swappedFit.filterFragment.contains("[v_rmx_creator][v_rmx_orig]hstack=inputs=2"))
    }

    @Test
    fun topBottomUsesVstackWithEvenDimensions() {
        val res = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = null,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 8f,
            config = baseConfig(FlashRemixMode.TOP_BOTTOM),
            targetW = 1081,
            targetH = 1921,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true
        )
        assertTrue(res.filterFragment.contains("scale=1080:960"))
        assertTrue(res.filterFragment.contains("vstack=inputs=2"))
    }

    @Test
    fun pipReactUsesAlphaMaskPngWithEvenDimensionsAndNoGeq() {
        val primary = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = 2,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 12f,
            config = baseConfig(FlashRemixMode.PIP_REACT),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true,
            compatibilityMode = false
        )
        // 1080 * 0.33 = 356.4 -> rounded even 356; 1920 * 0.33 = 633.6 -> rounded even 634
        assertTrue(primary.filterFragment.contains("scale=356:634"))
        assertTrue(primary.filterFragment.contains("[2:v]scale=356:634,format=gray[v_pip_mask]"))
        assertTrue(primary.filterFragment.contains("alphamerge[v_pip_fg]"))
        assertTrue(primary.filterFragment.contains("overlay=x="))
        assertTrue(primary.filterFragment.contains("eof_action=repeat:shortest=1"))
        assertFalse(primary.filterFragment.contains("geq="))

        val compat = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = 2,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 12f,
            config = baseConfig(FlashRemixMode.PIP_REACT),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true,
            compatibilityMode = true
        )
        assertFalse(compat.filterFragment.contains("alphamerge"))
        assertTrue(compat.filterFragment.contains("overlay=x="))
    }

    @Test
    fun stitchAndSequenceResetPtsAndFallbackSilentAudioWithAnullsrc() {
        val stitchCfg = baseConfig(FlashRemixMode.STITCH)
        assertEquals(4.5f, FcpRemixFilterGraphBuilder.computeSequentialPrependSec(stitchCfg), 0.01f)

        val res = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = null,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "",
            creatorDurationSec = 7f,
            config = stitchCfg,
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = false,
            creatorHasAudio = false
        )

        assertTrue(res.filterFragment.contains("trim=start=2.000:end=6.500,setpts=PTS-STARTPTS"))
        assertTrue(res.filterFragment.contains("anullsrc=channel_layout=stereo:sample_rate=44100"))
        assertTrue(res.filterFragment.contains("[v_seq_orig][a_seq_orig][v_seq_creator][a_seq_creator]concat=n=2:v=1:a=1[v_remix][a_remix]"))
    }

    @Test
    fun greenScreenUsesAlphaMergeInPrimaryModeAndWatermarkOverlayBuildsCorrectly() {
        val primary = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = 2,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 9f,
            config = baseConfig(FlashRemixMode.GREEN_SCREEN),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true,
            compatibilityMode = false
        )
        assertTrue(primary.filterFragment.contains("[1:v]trim=start=0:end=9.000,setpts=PTS-STARTPTS,scale=1080:1920"))
        assertTrue(primary.filterFragment.contains("alphamerge[v_gs_fg]"))
        assertTrue(primary.filterFragment.contains("[v_gs_bg][v_gs_fg]overlay=x="))

        val swapped = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = 2,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 9f,
            config = baseConfig(FlashRemixMode.GREEN_SCREEN, swapPanels = true),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true,
            compatibilityMode = false
        )
        assertTrue(swapped.filterFragment.contains("[v_clip_0]trim=start=0:end=9.000,setpts=PTS-STARTPTS,scale=1080:1920"))
        assertTrue(swapped.filterFragment.contains("[1:v]trim=start=0:end=9.000,setpts=PTS-STARTPTS,scale=670:1190"))
        assertTrue(swapped.filterFragment.contains("alphamerge[v_gs_fg]"))

        val compat = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = 2,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 9f,
            config = baseConfig(FlashRemixMode.GREEN_SCREEN),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true,
            compatibilityMode = true
        )
        assertFalse(compat.filterFragment.contains("alphamerge"))
        assertTrue(compat.filterFragment.contains("overlay=x="))

        assertEquals("Oscellion • @pixel_artist", FcpRemixFilterGraphBuilder.attributionWatermarkText("@@pixel_artist".removePrefix("@")))
        val wm = FcpRemixFilterGraphBuilder.buildWatermarkOverlayFilter(
            videoStream = "[0:v]",
            watermarkInputIndex = 1,
            marginPx = 24,
            isBottomRight = true,
            outputLabel = "[v_wm]"
        )
        assertEquals("[0:v][1:v]overlay=x=main_w-overlay_w-24:y=main_h-overlay_h-24:format=auto,format=yuv420p[v_wm]", wm)
    }

    @Test
    fun exporterNormalizedSilentCreatorAudioStreamIsConsumedWithoutDanglingPad() {
        val res = FcpRemixFilterGraphBuilder.buildRemixStage(
            remixInputIndex = 1,
            maskInputIndex = null,
            creatorVideoStream = "[v_clip_0]",
            creatorAudioStream = "[a_clip_0]",
            creatorDurationSec = 4f,
            config = baseConfig(FlashRemixMode.SIDE_BY_SIDE),
            targetW = 1080,
            targetH = 1920,
            targetFps = 30,
            sourceHasAudio = true,
            creatorHasAudio = true
        )
        assertTrue(res.filterFragment.contains("[a_clip_0]aformat=sample_rates=44100"))
        assertTrue(res.filterFragment.contains("[1:a]aformat=sample_rates=44100"))
    }
}
