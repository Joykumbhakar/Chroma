package com.chroma.studio.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.chroma.studio.data.MusicMoodCollection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders the flagship gradient + subtle film grain background for each [MusicMoodCollection] card:
 * - [MusicMoodCollection.MORNING_COFFEE]: Deep emerald-teal & warm oat-cream diagonal ribbon field.
 * - [MusicMoodCollection.GOLDEN_HOUR]: Warm amber-gold, tangerine, rose & violet mesh gradient.
 * - [MusicMoodCollection.CITY_NIGHTS]: Midnight indigo, electric violet & rose-magenta grainy gradient.
 * - [MusicMoodCollection.WEEKEND_DRIVE]: Exact animated "BG_01" Ribbon Field (#FFFFFF, #78B8F9, #5667FF, #4D2FF9).
 */
@Composable
fun CuratedMoodCardBackground(
    collection: MusicMoodCollection,
    modifier: Modifier = Modifier
) {
    val grainBitmap = remember { createTileableGrainBitmap(size = 96, seed = 174074637) }

    when (collection) {
        MusicMoodCollection.WEEKEND_DRIVE -> {
            RibbonFieldBg01Canvas(
                grainBitmap = grainBitmap,
                modifier = modifier.fillMaxSize()
            )
        }
        MusicMoodCollection.GOLDEN_HOUR -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                // Base warm orange-coral wash
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFA726),
                            Color(0xFFFF6D1F),
                            Color(0xFFFF3D6E)
                        ),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f)
                    )
                )
                // Soft yellow-gold glow bottom-left
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE066), Color(0xCCFFBA38), Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.88f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.08f, size.height * 0.88f)
                )
                // Pink-magenta highlight top-left & top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xE6FF5EC4), Color(0x66FF47A3), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.05f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.14f, size.height * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xE6FF2E7E), Color(0x88FF4B6E), Color.Transparent),
                        center = Offset(size.width * 0.96f, size.height * 0.25f),
                        radius = size.width * 0.60f
                    ),
                    radius = size.width * 0.60f,
                    center = Offset(size.width * 0.96f, size.height * 0.25f)
                )
                // Vibrant violet-purple bottom sweep
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xE69D34FF), Color(0x66B845FF), Color.Transparent),
                        center = Offset(size.width * 0.58f, size.height * 1.05f),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.58f, size.height * 1.05f)
                )
                drawFineGrainOverlay(grainBitmap, alpha = 0.07f)
            }
        }
        MusicMoodCollection.CITY_NIGHTS -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                // Deep midnight navy -> electric indigo -> rose -> peach mesh
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF0E0C2A),
                            0.28f to Color(0xFF3E2AC8),
                            0.58f to Color(0xFFD8468F),
                            1.00f to Color(0xFFF29C99)
                        ),
                        start = Offset(0f, size.height * 0.9f),
                        end = Offset(size.width, size.height * 0.15f)
                    )
                )
                // Deep navy anchor on bottom-left
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xF20D0A24), Color(0x881A1447), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.78f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.10f, size.height * 0.78f)
                )
                // Electric blue-violet arc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xB35A3BFF), Color(0x44472CE0), Color.Transparent),
                        center = Offset(size.width * 0.36f, size.height * 0.30f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.36f, size.height * 0.30f)
                )
                // Warm rose-coral bloom on right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xCCF7A79B), Color(0x55E35D94), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.80f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.90f, size.height * 0.80f)
                )
                drawFineGrainOverlay(grainBitmap, alpha = 0.16f)
            }
        }
        MusicMoodCollection.MORNING_COFFEE -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                // Deep forest/teal diagonal ribbon bands with warm oat-cream highlight
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF102423),
                            0.22f to Color(0xFF285852),
                            0.40f to Color(0xFF0A1413),
                            0.62f to Color(0xFF2F5E55),
                            0.82f to Color(0xFFDDD8BE),
                            0.94f to Color(0xFF162825),
                            1.00f to Color(0xFF0B1413)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                // Soft cream light ribbon glow bottom-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xCCF0ECD4), Color(0x4468948A), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.78f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.82f, size.height * 0.78f)
                )
                // Subtle top-left mist highlight
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x779DBCB2), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.12f),
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.25f, size.height * 0.12f)
                )
                drawFineGrainOverlay(grainBitmap, alpha = 0.15f)
            }
        }
    }
}

/**
 * Static, pre-blurred "BG_01" Ribbon Field renderer:
 * - Palette: #FFFFFF @ 18%, #78B8F9 @ 57%, #5667FF @ 18%, #4D2FF9 @ 100%
 * - Wave: (14 / 100) * 0.35 * sin(cross * 2.4 * 2π + 20.75)
 * - Pre-computed once with a multi-pass separable blur so the waves blend smoothly at zero per-frame cost.
 */
@Composable
private fun RibbonFieldBg01Canvas(
    grainBitmap: ImageBitmap,
    modifier: Modifier = Modifier
) {
    val blurredRibbonBitmap = remember { createBlurredBg01Bitmap(width = 96, height = 54) }

    Canvas(modifier = modifier) {
        drawImage(
            image = blurredRibbonBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(blurredRibbonBitmap.width, blurredRibbonBitmap.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High
        )

        drawFineGrainOverlay(grainBitmap, alpha = 0.14f)
    }
}

private fun createBlurredBg01Bitmap(width: Int, height: Int): ImageBitmap {
    var src = IntArray(width * height)
    val angleRad = (32f * PI / 180.0).toFloat()
    val cosA = cos(angleRad)
    val sinA = sin(angleRad)
    val waveClock = 20.75f
    val waveAmp = (14f / 100f) * 0.35f
    val twoPi = (2.0 * PI).toFloat()

    for (py in 0 until height) {
        val ny = py.toFloat() / (height - 1).toFloat() - 0.5f
        for (px in 0 until width) {
            val nx = px.toFloat() / (width - 1).toFloat() - 0.5f
            val along = nx * cosA + ny * sinA + 0.5f
            val cross = -nx * sinA + ny * cosA + 0.5f
            val waveOffset = waveAmp * sin(cross * 2.4f * twoPi + waveClock)
            val u = (along + waveOffset).coerceIn(0f, 1f)
            src[py * width + px] = sampleBg01Color(u)
        }
    }

    // 3-pass separable box blur approximates a smooth Gaussian blend
    var tmp = IntArray(width * height)
    val radius = 6
    repeat(3) {
        boxBlurHorizontal(src, tmp, width, height, radius)
        boxBlurVertical(tmp, src, width, height, radius)
    }

    return Bitmap.createBitmap(src, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val window = r * 2 + 1
    for (y in 0 until h) {
        val rowOffset = y * w
        for (x in 0 until w) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (k in -r..r) {
                val sx = (x + k).coerceIn(0, w - 1)
                val c = src[rowOffset + sx]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            dst[rowOffset + x] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
        }
    }
}

private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val window = r * 2 + 1
    for (x in 0 until w) {
        for (y in 0 until h) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (k in -r..r) {
                val sy = (y + k).coerceIn(0, h - 1)
                val c = src[sy * w + x]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            dst[y * w + x] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
        }
    }
}

private fun sampleBg01Color(u: Float): Int {
    // Softness feathered stops matching BG_01:
    // 0.00..0.155 #FFFFFF -> 0.155..0.205 blend to #5667FF -> 0.375..0.4218 blend to #78B8F9 -> 0.7382..0.785 blend to #4D2FF9 -> 1.0
    return when {
        u < 0.15f -> 0xFFFFFFFF.toInt()
        u < 0.21f -> lerpArgb(0xFFFFFFFF.toInt(), 0xFF5667FF.toInt(), (u - 0.15f) / 0.06f)
        u < 0.375f -> 0xFF5667FF.toInt()
        u < 0.4218f -> lerpArgb(0xFF5667FF.toInt(), 0xFF78B8F9.toInt(), (u - 0.375f) / 0.0468f)
        u < 0.7382f -> 0xFF78B8F9.toInt()
        u < 0.785f -> lerpArgb(0xFF78B8F9.toInt(), 0xFF4D2FF9.toInt(), (u - 0.7382f) / 0.0468f)
        else -> 0xFF4D2FF9.toInt()
    }
}

private fun lerpArgb(c0: Int, c1: Int, t: Float): Int {
    val f = t.coerceIn(0f, 1f)
    val smooth = f * f * (3f - 2f * f)
    val r0 = (c0 ushr 16) and 0xFF
    val g0 = (c0 ushr 8) and 0xFF
    val b0 = c0 and 0xFF
    val r1 = (c1 ushr 16) and 0xFF
    val g1 = (c1 ushr 8) and 0xFF
    val b1 = c1 and 0xFF
    val r = (r0 + (r1 - r0) * smooth).toInt().coerceIn(0, 255)
    val g = (g0 + (g1 - g0) * smooth).toInt().coerceIn(0, 255)
    val b = (b0 + (b1 - b0) * smooth).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private fun createTileableGrainBitmap(size: Int, seed: Int): ImageBitmap {
    val rng = Random(seed)
    val pixels = IntArray(size * size)
    for (i in pixels.indices) {
        val v = rng.nextInt(256)
        val a = if (v > 128) (v - 128) * 2 else (128 - v) * 2
        val lum = if (v > 128) 255 else 0
        pixels[i] = (a.coerceIn(0, 255) shl 24) or (lum shl 16) or (lum shl 8) or lum
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun DrawScope.drawFineGrainOverlay(grain: ImageBitmap, alpha: Float) {
    val tileW = grain.width
    val tileH = grain.height
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            drawImage(
                image = grain,
                dstOffset = IntOffset(x, y),
                dstSize = IntSize(tileW, tileH),
                alpha = alpha
            )
            x += tileW
        }
        y += tileH
    }
}
