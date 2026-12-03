package com.chroma.studio.data

import com.chroma.studio.ui.storystudio.PublishedStoryWidget
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryTemplateEngineTest {

    @After
    fun tearDown() {
        PendingStoryTemplateHandoffStore.clear()
    }

    @Test
    fun `compress and decompress preserves full StoryTemplatePayload losslessly`() {
        val original = StoryTemplatePayload(
            schemaVersion = 1,
            backdropIndex = 4,
            filters = StoryTemplateFilterSpec(
                preset = "Cinema",
                brightness = 112f,
                contrast = 108f,
                saturate = 92f,
                sepia = 12f,
                grayscale = 0f,
                vignette = 24f
            ),
            textItems = listOf(
                StoryTemplateTextItemSpec(
                    text = "Sunday Dump",
                    fontName = "SERIF",
                    colorArgb = 0xFFFFD54F.toInt(),
                    bgModeName = "GLOW",
                    alignName = "CENTER",
                    sizeSp = 36f,
                    animName = "PULSE",
                    xDp = 12.5f,
                    yDp = -140f,
                    scale = 1.15f,
                    rotation = -3.5f
                )
            ),
            emojiItems = listOf(
                StoryTemplateEmojiItemSpec(
                    emoji = "📸",
                    xDp = 96f,
                    yDp = -180f,
                    scale = 1.3f,
                    rotation = 12f
                )
            ),
            strokes = listOf(
                StoryTemplateStrokeSpec(
                    brushName = "NEON",
                    colorArgb = 0xFF00E5FF.toInt(),
                    emoji = "✨",
                    sizeDp = 8f,
                    lineStyleName = "DASHED",
                    glowEnabled = true,
                    points = listOf(
                        StoryTemplatePointSpec(0.1f, 0.2f),
                        StoryTemplatePointSpec(0.5f, 0.4f),
                        StoryTemplatePointSpec(0.85f, 0.75f)
                    )
                )
            ),
            widgetItems = listOf(
                PublishedStoryWidget(
                    id = "w_add_yours_1",
                    widgetType = "ADD_YOURS",
                    xNorm = 0f,
                    yNorm = 0.28f,
                    scale = 1.0f,
                    rotation = 0f,
                    prompt = "Add your weekend highlight",
                    stickerStyle = 1
                )
            ),
            musicTrack = StoryTemplateMusicSpec(
                trackId = "track_99",
                title = "Midnight Drive",
                artist = "Chroma Collective",
                album = "Nights",
                coverUrl = "https://cdn.example.com/cover.jpg",
                audioUrl = "https://cdn.example.com/audio.mp3",
                startSec = 15,
                durationSec = 30,
                showLyricsSticker = true
            ),
            overlayPngUrl = "https://res.cloudinary.com/demo/image/upload/v1/stories/overlays/frame.png"
        )

        val compressed = StoryTemplateCompressionEngine.compress(original)
        assertTrue(compressed.isNotBlank())

        val decoded = StoryTemplateCompressionEngine.decompress(compressed)
        assertNotNull(decoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `decompress returns null for blank or corrupt input`() {
        assertNull(StoryTemplateCompressionEngine.decompress(""))
        assertNull(StoryTemplateCompressionEngine.decompress("not-valid-base64-or-json!!!"))
    }

    @Test
    fun `isStoryVideoUrl accurately distinguishes videos images and text stories`() {
        assertTrue(StoryTemplateCompressionEngine.isStoryVideoUrl("https://res.cloudinary.com/demo/video/upload/v1/stories/videos/clip.mp4"))
        assertTrue(StoryTemplateCompressionEngine.isStoryVideoUrl("https://cdn.example.com/reel.MOV"))
        assertTrue(StoryTemplateCompressionEngine.isStoryVideoUrl("https://cdn.example.com/blob123", mediaType = "video"))

        assertFalse(StoryTemplateCompressionEngine.isStoryVideoUrl("https://res.cloudinary.com/demo/image/upload/v1/stories/pic.jpg"))
        assertFalse(StoryTemplateCompressionEngine.isStoryVideoUrl("text:story|1|Hello", mediaType = "text"))
        assertFalse(StoryTemplateCompressionEngine.isStoryVideoUrl("", mediaType = ""))
    }

    @Test
    fun `clampStoryVideoDurationMs enforces 3s minimum and 60s maximum`() {
        assertEquals(15_000L, StoryTemplateCompressionEngine.clampStoryVideoDurationMs(0L))
        assertEquals(3_000L, StoryTemplateCompressionEngine.clampStoryVideoDurationMs(1_200L))
        assertEquals(28_500L, StoryTemplateCompressionEngine.clampStoryVideoDurationMs(28_500L))
        assertEquals(StoryTemplateCompressionEngine.MAX_STORY_VIDEO_DURATION_MS, StoryTemplateCompressionEngine.clampStoryVideoDurationMs(95_000L))
    }

    @Test
    fun `PendingStoryTemplateHandoffStore set peek consume and clear work atomically`() {
        assertNull(PendingStoryTemplateHandoffStore.peek())
        val (record, payload) = BuiltInStoryTemplates.all.first()
        val handoff = PendingStoryTemplateHandoff(
            template = record,
            payload = payload,
            chosenMediaUri = null,
            chosenIsVideo = true,
            chosenVideoDurationMs = 42_000L
        )

        PendingStoryTemplateHandoffStore.set(handoff)
        assertEquals(handoff, PendingStoryTemplateHandoffStore.peek())

        val consumed = PendingStoryTemplateHandoffStore.consume()
        assertEquals(handoff, consumed)
        assertNull(PendingStoryTemplateHandoffStore.peek())
        assertNull(PendingStoryTemplateHandoffStore.consume())
    }

    @Test
    fun `BuiltInStoryTemplates all contain valid compressed payloads`() {
        assertTrue(BuiltInStoryTemplates.all.size >= 2)
        for ((record, payload) in BuiltInStoryTemplates.all) {
            assertTrue(record.id.isNotBlank())
            assertTrue(record.title.isNotBlank())
            assertTrue(record.compressedTemplateJson.isNotBlank())
            val decompressed = StoryTemplateCompressionEngine.decompress(record.compressedTemplateJson)
            assertNotNull("Expected valid payload for ${record.id}", decompressed)
            assertEquals(payload, decompressed)
        }
    }
}
