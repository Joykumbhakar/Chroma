package com.chroma.studio.data

import com.chroma.studio.model.SharedItemKind
import com.chroma.studio.model.SharedTargetAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class IncomingShareParserTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun classifyShareMimeAndExtensionHandlesImagesVideosAudioAndDocuments() {
        assertEquals(
            SharedItemKind.IMAGE,
            IncomingShareParser.classifyShareMimeAndExtension("image/jpeg", "100001234")
        )
        assertEquals(
            SharedItemKind.IMAGE,
            IncomingShareParser.classifyShareMimeAndExtension("*/*", "vacation_photo.HEIC")
        )
        assertEquals(
            SharedItemKind.VIDEO,
            IncomingShareParser.classifyShareMimeAndExtension("video/mp4", null)
        )
        assertEquals(
            SharedItemKind.VIDEO,
            IncomingShareParser.classifyShareMimeAndExtension("application/octet-stream", "clip_final.mkv")
        )
        assertEquals(
            SharedItemKind.AUDIO,
            IncomingShareParser.classifyShareMimeAndExtension("audio/mpeg", null)
        )
        assertEquals(
            SharedItemKind.AUDIO,
            IncomingShareParser.classifyShareMimeAndExtension(null, "track_demo.flac")
        )
        assertEquals(
            SharedItemKind.DOCUMENT,
            IncomingShareParser.classifyShareMimeAndExtension("application/pdf", "invoice_2026.pdf")
        )
        assertEquals(
            SharedItemKind.DOCUMENT,
            IncomingShareParser.classifyShareMimeAndExtension("*/*", "release.apk")
        )
        assertEquals(
            SharedItemKind.DOCUMENT,
            IncomingShareParser.classifyShareMimeAndExtension("application/zip", "archive")
        )
    }

    @Test
    fun extractExtensionStripsQueryAndPathSegments() {
        assertEquals("png", IncomingShareParser.extractExtension("/storage/emulated/0/DCIM/IMG_1.PNG?alt=media"))
        assertEquals("pdf", IncomingShareParser.extractExtension("report.v2.pdf#page=3"))
        assertEquals("", IncomingShareParser.extractExtension("content://media/picker/0/12345"))
    }

    @Test
    fun sanitizeSharedFileNamePreservesExtensionOrAppliesFallback() {
        val clean = IncomingShareParser.sanitizeSharedFileName("My Report (Final)!.pdf", "bin")
        assertEquals("My_Report__Final__.pdf", clean)

        val noExt = IncomingShareParser.sanitizeSharedFileName("photo_from_picker", "jpg")
        assertEquals("photo_from_picker.jpg", noExt)

        val blank = IncomingShareParser.sanitizeSharedFileName("   ", "mp4")
        assertTrue(blank.startsWith("shared_"))
        assertTrue(blank.endsWith(".mp4"))
    }

    @Test
    fun resolveSupportedShareActionsMatchesEveryShareContentMatrix() {
        val imageActions = IncomingShareParser.resolveSupportedShareActions(
            hasImages = true,
            hasVideos = false,
            hasAudio = false,
            hasDocuments = false,
            hasText = false,
            hasUris = true
        )
        assertEquals(
            listOf(
                SharedTargetAction.CHAT_MESSAGE,
                SharedTargetAction.STORY_EDITOR,
                SharedTargetAction.POST_CREATION,
                SharedTargetAction.VIDEO_EDITOR
            ),
            imageActions
        )

        val videoActions = IncomingShareParser.resolveSupportedShareActions(
            hasImages = false,
            hasVideos = true,
            hasAudio = false,
            hasDocuments = false,
            hasText = false,
            hasUris = true
        )
        assertEquals(
            listOf(
                SharedTargetAction.CHAT_MESSAGE,
                SharedTargetAction.STORY_EDITOR,
                SharedTargetAction.POST_CREATION,
                SharedTargetAction.VIDEO_EDITOR
            ),
            videoActions
        )

        val audioActions = IncomingShareParser.resolveSupportedShareActions(
            hasImages = false,
            hasVideos = false,
            hasAudio = true,
            hasDocuments = false,
            hasText = false,
            hasUris = true
        )
        assertEquals(
            listOf(
                SharedTargetAction.CHAT_MESSAGE,
                SharedTargetAction.AUDIO_STUDIO
            ),
            audioActions
        )

        val docActions = IncomingShareParser.resolveSupportedShareActions(
            hasImages = false,
            hasVideos = false,
            hasAudio = false,
            hasDocuments = true,
            hasText = false,
            hasUris = true
        )
        assertEquals(listOf(SharedTargetAction.CHAT_MESSAGE), docActions)

        val textOnlyActions = IncomingShareParser.resolveSupportedShareActions(
            hasImages = false,
            hasVideos = false,
            hasAudio = false,
            hasDocuments = false,
            hasText = true,
            hasUris = false
        )
        assertEquals(
            listOf(
                SharedTargetAction.CHAT_MESSAGE,
                SharedTargetAction.STORY_EDITOR,
                SharedTargetAction.POST_CREATION
            ),
            textOnlyActions
        )

        val mixedMediaAndDocActions = IncomingShareParser.resolveSupportedShareActions(
            hasImages = true,
            hasVideos = false,
            hasAudio = false,
            hasDocuments = true,
            hasText = false,
            hasUris = true
        )
        assertTrue(SharedTargetAction.POST_CREATION in mixedMediaAndDocActions)
    }

    @Test
    fun buildDirectShareShortcutIdUsesStablePrefix() {
        assertEquals("share_room:room_abc_123", IncomingShareParser.buildDirectShareShortcutId("room_abc_123"))
    }

    @Test
    fun pruneStaleSharedImportsDeletesExpiredFilesOnly() {
        val cacheDir = tempFolder.newFolder("cache")
        val sharedDir = File(cacheDir, "shared_imports").apply { mkdirs() }
        val staleFile = File(sharedDir, "stale.jpg").apply {
            writeText("old")
            setLastModified(System.currentTimeMillis() - 3L * 60L * 60L * 1000L)
        }
        val freshFile = File(sharedDir, "fresh.jpg").apply {
            writeText("new")
            setLastModified(System.currentTimeMillis())
        }

        IncomingShareParser.pruneStaleSharedImports(cacheDir, maxAgeMs = 60L * 60L * 1000L)

        assertFalse(staleFile.exists())
        assertTrue(freshFile.exists())
    }
}
