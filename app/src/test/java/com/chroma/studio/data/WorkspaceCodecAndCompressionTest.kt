package com.chroma.studio.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.chroma.studio.model.AnimStatus
import com.chroma.studio.model.AnimStyle
import com.chroma.studio.model.BlobPoint
import com.chroma.studio.model.ChromaBlendMode
import com.chroma.studio.model.ColorBlindMode
import com.chroma.studio.model.ColorStop
import com.chroma.studio.model.GradientLayer
import com.chroma.studio.model.LayerType
import com.chroma.studio.model.PostProcessingFx
import com.chroma.studio.model.WorkspaceFxConfig
import com.chroma.studio.utils.DataCompressionUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceCodecAndCompressionTest {

    private fun sampleLayers(
        type: LayerType = LayerType.AURORA,
        animated: Boolean = false
    ): List<GradientLayer> = listOf(
        GradientLayer(
            id = "layer-1",
            name = "Primary Layer",
            type = type,
            blendMode = ChromaBlendMode.SCREEN,
            opacity = 0.85f,
            angle = 135f,
            animated = animated,
            animSpeed = 68f,
            animIntensity = 75f,
            blobs = listOf(
                BlobPoint(x = 25f, y = 40f, width = 55f, height = 55f, feather = 90f, opacity = 0.9f),
                BlobPoint(x = 75f, y = 60f, width = 45f, height = 45f, feather = 80f, opacity = 0.8f)
            ),
            meshPoints = listOf(Offset(20f, 30f), Offset(80f, 70f)),
            stops = listOf(
                ColorStop(id = "s-1", color = Color(0xFF4F46E5), position = 0f),
                ColorStop(id = "s-2", color = Color(0xFF06B6D4), position = 50f),
                ColorStop(id = "s-3", color = Color(0xFFEC4899), position = 100f)
            )
        )
    )

    @Test
    fun serializeAndDeserializeWorkspace_preservesAllEnginesAndCompresses() {
        val layers = sampleLayers(type = LayerType.MESH, animated = true)
        val fx = WorkspaceFxConfig(
            animStatus = AnimStatus.PLAYING,
            animStyle = AnimStyle.HUE,
            animSpeed = 78f,
            animAmount = 64f,
            postFxMode = PostProcessingFx.HALFTONE,
            colorBlindMode = ColorBlindMode.PROTANOPIA,
            mouseReactivity = true,
            canvasShape = "circle",
            textContent = "OSCELLION"
        )

        val encoded = WorkspaceCodec.serializeWorkspace(layers, fx)
        assertTrue("Expected GZIP prefix on compressed workspace payload", encoded.startsWith("gz:"))

        // Idempotent re-compression when Publish calls DataCompressionUtils.compressText(work.layersJson)
        val recompressed = DataCompressionUtils.compressText(encoded)
        assertEquals(encoded, recompressed)

        val decoded = WorkspaceCodec.deserializeWorkspaceRaw(recompressed)
        assertEquals(1, decoded.layers.size)
        assertEquals(LayerType.MESH, decoded.layers.first().type)
        assertEquals(ChromaBlendMode.SCREEN, decoded.layers.first().blendMode)
        assertEquals(fx, decoded.fx)
    }

    @Test
    fun serializeDefaultFx_usesCompactLayerArrayForLegacyAndWebCompat() {
        val layers = sampleLayers(type = LayerType.LINEAR, animated = false)
        val encoded = WorkspaceCodec.serializeWorkspace(layers, WorkspaceFxConfig())
        assertTrue(encoded.startsWith("gz:"))

        val decompressed = DataCompressionUtils.decompressText(encoded).trim()
        assertTrue("Default FX should serialize directly as JSON array", decompressed.startsWith("["))

        val decoded = WorkspaceCodec.deserializeWorkspaceRaw(encoded)
        assertEquals(1, decoded.layers.size)
        assertEquals(WorkspaceFxConfig(), decoded.fx)
        assertFalse(decoded.fx.hasCustomSettings())
    }

    @Test
    fun resolveLiveFeedFx_autoPlaysLegacyAuroraAndAnimatedLayers_whileRespectingExplicitPause() {
        val auroraLayers = sampleLayers(type = LayerType.AURORA, animated = false)
        val legacyAutoFx = WorkspaceCodec.resolveLiveFeedFx(auroraLayers, WorkspaceFxConfig())
        assertEquals(AnimStatus.PLAYING, legacyAutoFx.animStatus)
        assertEquals(68f, legacyAutoFx.animSpeed, 0.01f)

        val explicitPausedFx = WorkspaceCodec.resolveLiveFeedFx(
            auroraLayers,
            WorkspaceFxConfig(
                animStatus = AnimStatus.PAUSED,
                postFxMode = PostProcessingFx.GRAIN
            )
        )
        assertEquals(AnimStatus.PAUSED, explicitPausedFx.animStatus)
        assertEquals(PostProcessingFx.GRAIN, explicitPausedFx.postFxMode)

        val staticLinear = sampleLayers(type = LayerType.LINEAR, animated = false)
        val resolvedStatic = WorkspaceCodec.resolveLiveFeedFx(staticLinear, WorkspaceFxConfig())
        assertEquals(AnimStatus.STOPPED, resolvedStatic.animStatus)
    }

    @Test
    fun decompressText_recoversAccidentallyDoubleCompressedGzPayloads() {
        val json = """{"layers":[{"id":"l1","name":"Test Blob Layer","type":"BLOB","opacity":0.9,"stops":[{"id":"s1","color":-11581723,"position":0.0},{"id":"s2","color":-12627531,"position":100.0}]}],"fx":{"postFxMode":"DITHER","colorBlindMode":"TRITANOPIA"}}"""
        val single = DataCompressionUtils.compressText(json)
        assertTrue(single.startsWith("gz:"))
        // Simulate legacy double-gzipped string if compressText had been called before idempotency guard
        val fakeDoubleBytes = java.io.ByteArrayOutputStream().apply {
            java.util.zip.GZIPOutputStream(this).use { it.write(single.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()
        val doubleCompressed = "gz:" + java.util.Base64.getEncoder().encodeToString(fakeDoubleBytes)

        val decoded = WorkspaceCodec.deserializeWorkspaceRaw(doubleCompressed)
        assertEquals(1, decoded.layers.size)
        assertEquals(LayerType.BLOB, decoded.layers.first().type)
        assertEquals(PostProcessingFx.DITHER, decoded.fx.postFxMode)
        assertEquals(ColorBlindMode.TRITANOPIA, decoded.fx.colorBlindMode)
    }
}
