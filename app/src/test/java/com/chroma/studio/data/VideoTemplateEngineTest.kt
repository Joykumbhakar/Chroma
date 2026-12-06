package com.chroma.studio.data

import com.chroma.studio.model.TemplateAttributionRef
import com.chroma.studio.model.TemplateMediaType
import com.chroma.studio.model.VideoTemplateAudioSpec
import com.chroma.studio.model.VideoTemplateCanvasSpec
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.model.VideoTemplateKeyframeSpec
import com.chroma.studio.model.VideoTemplateSlotSpec
import com.chroma.studio.model.VideoTemplateTextSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoTemplateEngineTest {

    @Test
    fun `compressToStoragePayload compresses JSON with gzip and round-trips losslessly`() {
        val doc = VideoTemplateDocument(
            schemaVersion = 1,
            id = "tpl_test_1",
            title = "Velocity Glow Cut",
            description = "3-slot velocity edit with zoom keyframes and beat transitions",
            aspectRatioName = "VERTICAL_9_16",
            canvas = VideoTemplateCanvasSpec(typeName = "BLUR", blurRadius = 28f),
            dialogueGainDb = -6f,
            voiceIsolation = true,
            aiMaskEnabled = true,
            bokehAperture = 2.0f,
            slots = listOf(
                VideoTemplateSlotSpec(
                    slotIndex = 0,
                    label = "Opening Beat",
                    mediaType = TemplateMediaType.VIDEO,
                    requiredDurationSec = 2.5f,
                    speed = 1f,
                    brightness = 14f,
                    exposure = 8f,
                    highlights = -12f,
                    shadows = 18f,
                    contrast = 112f,
                    lutName = "TEAL_ORANGE",
                    effectName = "FILM_GRAIN",
                    animationName = "ZOOM_IN",
                    transitionToNextName = "WHIP_SPIN",
                    transitionDurationSec = 0.45f,
                    keyframes = listOf(
                        VideoTemplateKeyframeSpec(0f, scale = 1.0f, panX = -20f, easingName = "EASE_IN_OUT"),
                        VideoTemplateKeyframeSpec(2.5f, scale = 1.25f, panX = 20f, easingName = "EASE_OUT")
                    )
                ),
                VideoTemplateSlotSpec(
                    slotIndex = 1,
                    label = "Peak Drop",
                    mediaType = TemplateMediaType.ANY,
                    requiredDurationSec = 3.0f,
                    speed = 1.5f,
                    lutName = "CYBER",
                    effectName = "GLITCH"
                )
            ),
            textLayers = listOf(
                VideoTemplateTextSpec(
                    name = "Hook Title",
                    presetName = "KINETIC_PUNCH",
                    primaryText = "SUMMER NIGHTS",
                    subtitleText = "OSCELLION TEMPLATE",
                    fontSizeSp = 30f,
                    inAnimationName = "BOUNCE_IN",
                    timelineStartSec = 0f,
                    timelineEndSec = 2.5f
                )
            ),
            audio = VideoTemplateAudioSpec(
                name = "Midnight Drive · Neon",
                durationSec = 18f,
                volume = 0.9f,
                muteOriginalVideo = true,
                musicTrackId = "trk_01",
                musicAudioUrl = "https://cdn.example.com/audio.mp3"
            ),
            tags = listOf("velocity", "trending")
        )

        val compressed = VideoTemplateEngine.compressToStoragePayload(doc)
        assertTrue(compressed.compressedText.startsWith("gz:"))
        assertTrue(
            "Expected gzip payload (${compressed.compressedSizeBytes}) < raw JSON (${compressed.rawSizeBytes})",
            compressed.compressedSizeBytes < compressed.rawSizeBytes
        )

        val restored = VideoTemplateEngine.decompressFromStoragePayload(compressed.compressedText)
        assertNotNull(restored)
        assertEquals(doc, restored)
    }

    @Test
    fun `validateSlotMedia strictly rejects videos shorter than required slot length`() {
        val slot = VideoTemplateSlotSpec(
            slotIndex = 0,
            label = "Intro Cut",
            mediaType = TemplateMediaType.VIDEO,
            requiredDurationSec = 4.0f,
            speed = 1.0f
        )

        val result = VideoTemplateEngine.validateSlotMedia(
            slot = slot,
            isVideo = true,
            sourceDurationSec = 2.4f
        )

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
        assertTrue(result.errorMessage!!.contains("2.4s"))
        assertTrue(result.errorMessage!!.contains("4s"))
    }

    @Test
    fun `validateSlotMedia enforces speed-adjusted source duration`() {
        // 2.0s timeline slot at 2.0x speed requires 4.0s of source video
        val fastSlot = VideoTemplateSlotSpec(
            slotIndex = 1,
            label = "Speed Ramp",
            mediaType = TemplateMediaType.VIDEO,
            requiredDurationSec = 2.0f,
            speed = 2.0f
        )

        val tooShort = VideoTemplateEngine.validateSlotMedia(
            slot = fastSlot,
            isVideo = true,
            sourceDurationSec = 3.2f
        )
        assertFalse(tooShort.isValid)

        val validLong = VideoTemplateEngine.validateSlotMedia(
            slot = fastSlot,
            isVideo = true,
            sourceDurationSec = 6.5f,
            desiredTrimStartSec = 10.0f // Should clamp safely to maxStart = 2.5f
        )
        assertTrue(validLong.isValid)
        assertNull(validLong.errorMessage)
        assertEquals(2.5f, validLong.trimStartSec, 0.001f)
        assertEquals(6.5f, validLong.trimEndSec, 0.001f)
    }

    @Test
    fun `validateSlotMedia enforces media type rules across VIDEO PHOTO and ANY`() {
        val videoOnly = VideoTemplateSlotSpec(0, "Video Slot", TemplateMediaType.VIDEO, 3.0f)
        val photoOnly = VideoTemplateSlotSpec(1, "Photo Slot", TemplateMediaType.PHOTO, 2.5f)
        val eitherSlot = VideoTemplateSlotSpec(2, "Flex Slot", TemplateMediaType.ANY, 2.0f)

        assertFalse(VideoTemplateEngine.validateSlotMedia(videoOnly, isVideo = false, sourceDurationSec = null).isValid)
        assertFalse(VideoTemplateEngine.validateSlotMedia(photoOnly, isVideo = true, sourceDurationSec = 5.0f).isValid)

        val validPhoto = VideoTemplateEngine.validateSlotMedia(photoOnly, isVideo = false, sourceDurationSec = null)
        assertTrue(validPhoto.isValid)
        assertEquals(2.5f, validPhoto.trimEndSec, 0.001f)

        assertTrue(VideoTemplateEngine.validateSlotMedia(eitherSlot, isVideo = false, sourceDurationSec = null).isValid)
        val validVid = VideoTemplateEngine.validateSlotMedia(eitherSlot, isVideo = true, sourceDurationSec = 8.0f)
        assertTrue(validVid.isValid)
        assertEquals(0f, validVid.trimStartSec, 0.001f)
        assertEquals(2.0f, validVid.trimEndSec, 0.001f)
    }

    @Test
    fun `built-in templates store valid compressed json and decompress cleanly`() {
        assertTrue(BuiltInVideoTemplates.all.isNotEmpty())
        BuiltInVideoTemplates.all.forEach { (record, doc) ->
            assertTrue(record.compressedTemplateJson.startsWith("gz:"))
            assertTrue(record.compressedSizeBytes < record.rawSizeBytes)
            assertTrue(record.slotCount > 0)
            val decoded = VideoTemplateEngine.decompressFromStoragePayload(record.compressedTemplateJson)
            assertNotNull("Built-in template ${record.id} failed to decompress", decoded)
            assertEquals(doc, decoded)
        }
    }

    @Test
    fun `buildFallbackFlashTemplateDocument preserves duration aspect ratio tags and music`() {
        val music = AttachedMusicSelection(
            trackId = "trk_flash_9",
            title = "Midnight Horizon",
            artist = "Nova",
            album = "Afterglow",
            coverUrl = "https://cdn.example.com/c.jpg",
            audioUrl = "https://cdn.example.com/a.mp3",
            startSec = 4,
            durationSec = 15,
            totalTrackSec = 32,
            showLyricsSticker = true
        )
        val doc = VideoTemplateEngine.buildFallbackFlashTemplateDocument(
            title = "Summer Sunset Cut",
            description = "Quick color grade & beat",
            durationSec = 14.5f,
            aspectRatioLabel = "16:9",
            tags = listOf("#Flash", "Sunset", "flash"),
            music = music
        )

        assertEquals("Summer Sunset Cut", doc.title)
        assertEquals("WIDESCREEN_16_9", doc.aspectRatioName)
        assertEquals(1, doc.slots.size)
        assertEquals(14.5f, doc.slots.first().requiredDurationSec, 0.001f)
        assertEquals(listOf("flash", "sunset"), doc.tags)
        assertNotNull(doc.audio)
        assertEquals("trk_flash_9", doc.audio?.musicTrackId)
        assertEquals("Midnight Horizon", doc.audio?.musicTitle)
        assertEquals("VERTICAL_9_16", VideoTemplateEngine.aspectRatioNameFromLabel("9:16"))
        assertEquals("SQUARE_1_1", VideoTemplateEngine.aspectRatioNameFromLabel("1:1"))
        assertEquals("CINEMATIC_21_9", VideoTemplateEngine.aspectRatioNameFromLabel("21:9"))
    }

    @Test
    fun `PendingEditedTemplateRecipeStore stores peeks and consumes cleanly`() {
        PendingEditedTemplateRecipeStore.clear()
        assertNull(PendingEditedTemplateRecipeStore.peek())

        val doc = VideoTemplateDocument(id = "recipe_1", title = "Edited Cut")
        PendingEditedTemplateRecipeStore.set(doc)
        assertEquals("recipe_1", PendingEditedTemplateRecipeStore.peek()?.id)
        val consumed = PendingEditedTemplateRecipeStore.consume()
        assertEquals("recipe_1", consumed?.id)
        assertNull(PendingEditedTemplateRecipeStore.peek())
    }

    @Test
    fun `PendingVideoTemplateHandoff defaults to restricted template mode`() {
        val (rec, doc) = BuiltInVideoTemplates.all.first()
        val handoff = PendingVideoTemplateHandoff(
            templateRecord = rec,
            document = doc,
            selections = emptyList()
        )
        assertTrue(handoff.isTemplateRestricted)
        VideoTemplateHandoffStore.set(handoff)
        val consumed = VideoTemplateHandoffStore.consume()
        assertNotNull(consumed)
        assertTrue(consumed!!.isTemplateRestricted)
        assertNull(VideoTemplateHandoffStore.peek())
    }

    @Test
    fun `durationLocked false round-trips and allows flexible shorter clips`() {
        val unlockedSlot = VideoTemplateSlotSpec(
            slotIndex = 0,
            label = "Flex Shot",
            mediaType = TemplateMediaType.VIDEO,
            requiredDurationSec = 4.0f,
            speed = 1.0f,
            durationLocked = false
        )
        val doc = VideoTemplateDocument(
            id = "tpl_flex",
            title = "Flex Cut",
            slots = listOf(unlockedSlot),
            audio = VideoTemplateAudioSpec(
                name = "Demo",
                durationSec = 10f,
                musicAudioUrl = "https://cdn.example.com/demo.mp3",
                localAudioUriString = "content://media/external/audio/99"
            )
        )
        val compressed = VideoTemplateEngine.compressToStoragePayload(doc)
        val restored = VideoTemplateEngine.decompressFromStoragePayload(compressed.compressedText)
        assertNotNull(restored)
        assertFalse(restored!!.slots.first().durationLocked)
        assertEquals("https://cdn.example.com/demo.mp3", restored.audio?.musicAudioUrl)
        // Transient device-local URI is intentionally excluded from portable cloud template JSON.
        assertNull(restored.audio?.localAudioUriString)

        val flexOk = VideoTemplateEngine.validateSlotMedia(unlockedSlot, isVideo = true, sourceDurationSec = 2.2f)
        assertTrue(flexOk.isValid)
        assertEquals(0f, flexOk.trimStartSec, 0.001f)
        assertEquals(2.2f, flexOk.trimEndSec, 0.001f)

        val tooTiny = VideoTemplateEngine.validateSlotMedia(unlockedSlot, isVideo = true, sourceDurationSec = 0.2f)
        assertFalse(tooTiny.isValid)
    }

    @Test
    fun `PendingUsedTemplateAttributionStore and ActiveRestrictedTemplateSessionStore manage attribution cleanly`() {
        PendingUsedTemplateAttributionStore.clear()
        ActiveRestrictedTemplateSessionStore.clear()
        assertNull(PendingUsedTemplateAttributionStore.peek())
        assertNull(ActiveRestrictedTemplateSessionStore.peek())

        val attr = TemplateAttributionRef(
            templateId = "tpl_viral_1",
            templateTitle = "Neon Velocity",
            creatorId = "u_creator",
            creatorUsername = "novacut"
        )
        PendingUsedTemplateAttributionStore.set(attr)
        assertEquals(attr, PendingUsedTemplateAttributionStore.peek())
        assertEquals(attr, PendingUsedTemplateAttributionStore.consume())
        assertNull(PendingUsedTemplateAttributionStore.peek())

        val (rec, doc) = BuiltInVideoTemplates.all.first()
        val handoff = PendingVideoTemplateHandoff(templateRecord = rec, document = doc, selections = emptyList())
        ActiveRestrictedTemplateSessionStore.set(handoff)
        assertEquals(rec.id, ActiveRestrictedTemplateSessionStore.peek()?.templateRecord?.id)
        ActiveRestrictedTemplateSessionStore.clear()
        assertNull(ActiveRestrictedTemplateSessionStore.peek())
    }

    @Test
    fun `all BuiltInVideoTemplates decompress with non-empty valid slots`() {
        assertTrue(BuiltInVideoTemplates.all.isNotEmpty())
        BuiltInVideoTemplates.all.forEach { (record, doc) ->
            assertTrue(record.isBuiltIn)
            assertTrue("Expected slots for ${record.id}", doc.slots.isNotEmpty())
            assertEquals(doc.slots.size, record.slotCount)

            val restored = VideoTemplateEngine.decompressFromStoragePayload(record.compressedTemplateJson)
            assertNotNull("Failed to decompress ${record.id}", restored)
            assertEquals(doc.slots.size, restored!!.slots.size)

            doc.slots.forEach { slot ->
                val useVideo = slot.mediaType == TemplateMediaType.VIDEO
                val validation = VideoTemplateEngine.validateSlotMedia(
                    slot = slot,
                    isVideo = useVideo,
                    sourceDurationSec = if (useVideo) maxOf(slot.requiredSourceDurationSec + 1f, 6f) else null
                )
                assertTrue(
                    "Slot ${slot.slotIndex} (${slot.label}) failed validation for ${record.id}: ${validation.errorMessage}",
                    validation.isValid
                )
            }
        }
    }

    @Test
    fun `latched template handoff retains restricted selections after store consume`() {
        VideoTemplateHandoffStore.clear()
        val (record, doc) = BuiltInVideoTemplates.all.first()
        val selections = doc.slots.map { slot ->
            com.chroma.studio.model.VideoTemplateSlotSelection(
                slotIndex = slot.slotIndex,
                uriString = "content://media/external/video/media/${slot.slotIndex + 100}",
                displayName = slot.label,
                isVideo = slot.mediaType != TemplateMediaType.PHOTO,
                sourceDurationSec = slot.requiredDurationSec + 1f,
                trimStartSec = 0f,
                trimEndSec = slot.requiredDurationSec
            )
        }
        val handoff = PendingVideoTemplateHandoff(
            templateRecord = record,
            document = doc,
            selections = selections,
            isTemplateRestricted = true
        )
        VideoTemplateHandoffStore.set(handoff)

        // Simulates HomeActivity latching peek() before FinalCutProVideoEditorScreen consumes it.
        val latched = VideoTemplateHandoffStore.peek()
        assertNotNull(latched)

        val consumed = VideoTemplateHandoffStore.consume()
        assertEquals(latched, consumed)
        assertNull(VideoTemplateHandoffStore.peek())

        assertTrue(latched!!.isTemplateRestricted)
        assertEquals(doc.slots.size, latched.selections.size)
        VideoTemplateHandoffStore.clear()
    }
}
