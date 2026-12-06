package com.chroma.studio.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import android.graphics.Color as AndroidColor

@Immutable
data class HorizonWavePalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val brightCore: Color
)

val DefaultSearchHorizonPalette = HorizonWavePalette(
    primary = Color(0xFF4285F4),
    secondary = Color(0xFF38BDF8),
    accent = Color(0xFF8B5CF6),
    brightCore = Color(0xFF93C5FD)
)

object MusicBeatWaveLogic {

    private val CuratedPalettes = listOf(
        // Midnight Echoes — Electric Blue & Cyan Aurora
        HorizonWavePalette(
            primary = Color(0xFF2563EB),
            secondary = Color(0xFF38BDF8),
            accent = Color(0xFF7C3AED),
            brightCore = Color(0xFF7DD3FC)
        ),
        // Acoustic Rain — Warm Copper & Terracotta
        HorizonWavePalette(
            primary = Color(0xFFC25E44),
            secondary = Color(0xFFE08D6E),
            accent = Color(0xFFA84A36),
            brightCore = Color(0xFFF3B39B)
        ),
        // Midnight Synth — Neon Indigo & Ultraviolet
        HorizonWavePalette(
            primary = Color(0xFF5B4BDB),
            secondary = Color(0xFF7C6CF0),
            accent = Color(0xFF9333EA),
            brightCore = Color(0xFFA5B4FC)
        ),
        // Mint Pulse — Arctic Teal & System Blue
        HorizonWavePalette(
            primary = Color(0xFF0EA5E9),
            secondary = Color(0xFF2DD4BF),
            accent = Color(0xFF3B82F6),
            brightCore = Color(0xFF67E8F9)
        )
    )

    fun paletteForTrackSeed(seed: Long): HorizonWavePalette {
        val idx = abs((seed % CuratedPalettes.size).toInt())
        return CuratedPalettes[idx]
    }

    /**
     * Samples the dominant vibrant colors from album artwork so the mini-player's
     * bottom horizon wave glow and play button harmonize with the currently playing song.
     */
    fun extractVibrantPaletteFromBitmap(bitmap: Bitmap?, fallbackSeed: Long): HorizonWavePalette {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) {
            return paletteForTrackSeed(fallbackSeed)
        }
        return try {
            val cols = 7
            val rows = 7
            val hsv = FloatArray(3)
            var bestScore = -1f
            var bestHsv = FloatArray(3)
            var sumR = 0f
            var sumG = 0f
            var sumB = 0f
            var weightedTotal = 0f

            for (r in 0 until rows) {
                val y = ((r + 0.5f) / rows * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                for (c in 0 until cols) {
                    val x = ((c + 0.5f) / cols * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                    val pixel = bitmap.getPixel(x, y)
                    val alpha = AndroidColor.alpha(pixel)
                    if (alpha < 128) continue
                    AndroidColor.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    // Prefer vivid mid-to-bright hues; ignore washed-out whites and pure blacks
                    val lumaPenalty = if (value < 0.16f || (value > 0.94f && sat < 0.18f)) 0.15f else 1f
                    val score = (sat * 1.45f + (1f - abs(value - 0.62f)) * 0.55f) * lumaPenalty
                    if (score > bestScore) {
                        bestScore = score
                        bestHsv = hsv.copyOf()
                    }
                    if (sat > 0.18f && value in 0.18f..0.95f) {
                        val w = sat * sat + 0.1f
                        sumR += AndroidColor.red(pixel) * w
                        sumG += AndroidColor.green(pixel) * w
                        sumB += AndroidColor.blue(pixel) * w
                        weightedTotal += w
                    }
                }
            }

            if (bestScore < 0.30f && weightedTotal <= 0f) {
                return paletteForTrackSeed(fallbackSeed)
            }

            val baseHue = bestHsv[0]
            val baseSat = bestHsv[1].coerceIn(0.48f, 0.88f)
            val baseVal = bestHsv[2].coerceIn(0.56f, 0.90f)

            val primaryColor = Color(AndroidColor.HSVToColor(floatArrayOf(baseHue, baseSat, baseVal)))
            val secondaryHue = (baseHue + 26f) % 360f
            val secondaryColor = Color(
                AndroidColor.HSVToColor(
                    floatArrayOf(secondaryHue, (baseSat * 0.92f).coerceIn(0.42f, 0.85f), (baseVal + 0.10f).coerceAtMost(0.95f))
                )
            )
            val accentHue = (baseHue + 334f) % 360f
            val accentColor = Color(
                AndroidColor.HSVToColor(
                    floatArrayOf(accentHue, (baseSat * 0.96f).coerceIn(0.45f, 0.90f), (baseVal * 0.92f).coerceAtLeast(0.48f))
                )
            )
            val coreColor = lerp(secondaryColor, Color.White, 0.34f)

            HorizonWavePalette(
                primary = primaryColor,
                secondary = secondaryColor,
                accent = accentColor,
                brightCore = coreColor
            )
        } catch (_: Throwable) {
            paletteForTrackSeed(fallbackSeed)
        }
    }

    /**
     * Computes a normalized beat-synced energy envelope [0f..1f] from the track's waveform bars,
     * current playback position, and active rhythmic groove when playing.
     */
    fun computeWaveformBeatEnergy(
        waveform: List<Float>,
        progress: Float,
        isPlaying: Boolean,
        elapsedSec: Float
    ): Float {
        if (!isPlaying) return 0f

        val clampedProgress = progress.coerceIn(0f, 1f)
        val waveAmplitude = if (waveform.isNotEmpty()) {
            val exactIdx = clampedProgress * (waveform.size - 1).coerceAtLeast(0)
            val i0 = exactIdx.toInt().coerceIn(0, waveform.lastIndex)
            val i1 = (i0 + 1).coerceIn(0, waveform.lastIndex)
            val frac = (exactIdx - i0).coerceIn(0f, 1f)
            val currentAmp = (waveform[i0] * (1f - frac) + waveform[i1] * frac).coerceIn(0f, 1f)

            val start = (i0 - 2).coerceAtLeast(0)
            val end = (i0 + 2).coerceAtMost(waveform.lastIndex)
            var sum = 0f
            for (idx in start..end) {
                sum += waveform[idx].coerceIn(0f, 1f)
            }
            val localAvg = sum / (end - start + 1).coerceAtLeast(1)
            val transientPunch = (currentAmp - localAvg * 0.72f).coerceAtLeast(0f) * 1.45f
            (currentAmp * 0.62f + transientPunch * 0.55f).coerceIn(0.10f, 1f)
        } else {
            0.48f
        }

        // Smooth ~126 BPM dual-harmonic groove envelope synced with playback
        val beatCycle = ((sin(elapsedSec * 2f * PI.toFloat() * 2.10f) + 1f) * 0.5f).pow(1.45f)
        val subGroove = (sin(elapsedSec * 2f * PI.toFloat() * 4.20f + 0.6f) + 1f) * 0.5f
        val rhythmEnvelope = (beatCycle * 0.72f + subGroove * 0.28f).coerceIn(0f, 1f)

        return (waveAmplitude * 0.58f + rhythmEnvelope * 0.42f + waveAmplitude * beatCycle * 0.22f)
            .coerceIn(0.14f, 1f)
    }
}

/**
 * Shared Gaussian-falloff radial light ellipse matching AppleHigSearchBar optical rendering.
 */
fun DrawScope.drawHorizonSoftEllipse(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    coreColor: Color,
    midColor: Color = coreColor.copy(alpha = coreColor.alpha * 0.52f)
) {
    val safeRx = radiusX.coerceAtLeast(1f)
    val safeRy = radiusY.coerceAtLeast(1f)
    scale(
        scaleX = 1f,
        scaleY = safeRy / safeRx,
        pivot = center
    ) {
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to coreColor,
                0.22f to coreColor.copy(alpha = coreColor.alpha * 0.72f),
                0.45f to midColor,
                0.70f to midColor.copy(alpha = midColor.alpha * 0.24f),
                0.88f to midColor.copy(alpha = midColor.alpha * 0.05f),
                1.00f to Color.Transparent,
                center = center,
                radius = safeRx
            ),
            radius = safeRx,
            center = center
        )
    }
}

/**
 * Soft diffused ambient light spill cast beneath a pill capsule onto the surface behind it.
 */
@Composable
fun HorizonAmbientFloorGlow(
    alphaLevel: Float,
    energyLevel: Float,
    pointerShiftPx: Float = 0f,
    palette: HorizonWavePalette = DefaultSearchHorizonPalette,
    modifier: Modifier = Modifier
) {
    val scaleY = 1f + energyLevel * 0.35f
    Canvas(
        modifier = modifier.graphicsLayer {
            translationX = pointerShiftPx * 0.45f
            this.scaleY = scaleY
            alpha = alphaLevel.coerceIn(0f, 0.96f)
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawHorizonSoftEllipse(
            center = Offset(w * 0.28f, h * 0.46f),
            radiusX = w * 0.26f,
            radiusY = h * 0.44f,
            coreColor = palette.secondary.copy(alpha = 0.24f)
        )
        drawHorizonSoftEllipse(
            center = Offset(w * 0.50f, h * 0.48f),
            radiusX = w * 0.34f,
            radiusY = h * 0.46f,
            coreColor = palette.primary.copy(alpha = 0.28f)
        )
        drawHorizonSoftEllipse(
            center = Offset(w * 0.72f, h * 0.46f),
            radiusX = w * 0.26f,
            radiusY = h * 0.44f,
            coreColor = palette.accent.copy(alpha = 0.24f)
        )
    }
}

/**
 * Shared multi-layer animated liquid-light horizon wave rendered inside the bottom curve
 * of capsule surfaces (powers both the Explore Search Bar and the Beat-Synced Mini Music Player).
 */
@Composable
fun HorizonWaveGlowCanvas(
    clockSeconds: Float,
    waveHeight: Dp,
    layerAlpha: Float,
    energyBoost: Float,
    voiceOrBeatLevel: Float,
    pointerShiftPx: Float = 0f,
    palette: HorizonWavePalette = DefaultSearchHorizonPalette,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
            alpha = layerAlpha.coerceIn(0f, 1f)
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val waveHeightPx = waveHeight.toPx().coerceIn(h * 0.48f, h * 1.15f)
        val verticalSpread = (waveHeightPx / h).coerceIn(0.60f, 1.12f)
        val parallaxX = pointerShiftPx * 0.30f
        val skyMid = lerp(palette.primary, palette.secondary, 0.45f)
        val lavenderTint = lerp(palette.accent, palette.brightCore, 0.40f)

        // 1. Seamless Repeated Tiled Horizon Gradient (zero Skia sub-pixel seams)
        val ribbonPhase = (clockSeconds / 8.5f) % 1f
        val ribbonStartX = -ribbonPhase * w + parallaxX
        val ribbonColors = listOf(
            palette.primary.copy(alpha = 0.44f + voiceOrBeatLevel * 0.14f),
            palette.secondary.copy(alpha = 0.54f + voiceOrBeatLevel * 0.16f),
            palette.accent.copy(alpha = 0.44f + voiceOrBeatLevel * 0.14f),
            skyMid.copy(alpha = 0.50f + voiceOrBeatLevel * 0.12f),
            palette.primary.copy(alpha = 0.44f + voiceOrBeatLevel * 0.14f)
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = ribbonColors,
                start = Offset(ribbonStartX, h),
                end = Offset(ribbonStartX + w, h),
                tileMode = TileMode.Repeated
            ),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )

        // 2. Three Organic Undulating Diffused Light Orbs surging smoothly with energy/beats
        val beatScaleBoost = voiceOrBeatLevel * 0.24f
        val orb1Progress = (1f - cos((clockSeconds / 6.2f) * PI.toFloat())) * 0.5f
        val orb1CenterX = w * (0.20f + orb1Progress * 0.32f) + parallaxX
        val orb1CenterY = h - 3.dp.toPx() - sin(orb1Progress * PI.toFloat()) * (3.dp.toPx() + voiceOrBeatLevel * 4.dp.toPx())
        val orb1Scale = 0.96f + sin(orb1Progress * PI.toFloat()) * 0.16f + beatScaleBoost
        drawHorizonSoftEllipse(
            center = Offset(orb1CenterX, orb1CenterY),
            radiusX = (w * 0.34f) * orb1Scale,
            radiusY = (h * 0.58f) * orb1Scale,
            coreColor = palette.secondary.copy(alpha = 0.62f),
            midColor = palette.primary.copy(alpha = 0.30f)
        )

        val orb2Progress = (1f - cos((clockSeconds / 7.6f) * PI.toFloat())) * 0.5f
        val orb2CenterX = w * (0.62f - orb2Progress * 0.30f) + parallaxX
        val orb2CenterY = h - 3.dp.toPx() - sin(orb2Progress * PI.toFloat()) * (4.dp.toPx() + voiceOrBeatLevel * 4.5.dp.toPx())
        val orb2Scale = 0.94f + sin(orb2Progress * PI.toFloat()) * 0.18f + beatScaleBoost
        drawHorizonSoftEllipse(
            center = Offset(orb2CenterX, orb2CenterY),
            radiusX = (w * 0.36f) * orb2Scale,
            radiusY = (h * 0.62f) * orb2Scale,
            coreColor = palette.primary.copy(alpha = 0.66f),
            midColor = palette.accent.copy(alpha = 0.36f)
        )

        val orb3Progress = (1f - cos((clockSeconds / 5.4f) * PI.toFloat())) * 0.5f
        val orb3CenterX = w * (0.80f - orb3Progress * 0.32f) + parallaxX
        val orb3CenterY = h - 3.dp.toPx() - sin(orb3Progress * PI.toFloat()) * (3.dp.toPx() + voiceOrBeatLevel * 3.5.dp.toPx())
        val orb3Scale = 0.94f + sin(orb3Progress * PI.toFloat()) * 0.18f + beatScaleBoost
        drawHorizonSoftEllipse(
            center = Offset(orb3CenterX, orb3CenterY),
            radiusX = (w * 0.32f) * orb3Scale,
            radiusY = (h * 0.58f) * orb3Scale,
            coreColor = lavenderTint.copy(alpha = 0.52f),
            midColor = palette.secondary.copy(alpha = 0.28f)
        )

        // 3. Luminous Soft Inner Horizon Core right along the bottom curve
        val coreShimmer = (sin((clockSeconds / 4.8f) * PI.toFloat() * 2f) + 1f) * 0.5f
        val coreHeight = 10.dp.toPx() + energyBoost * 3.dp.toPx() + voiceOrBeatLevel * 7.5.dp.toPx()
        val coreAlpha = (0.68f + energyBoost * 0.22f + voiceOrBeatLevel * 0.28f).coerceIn(0f, 1f)
        val coreShiftX = (coreShimmer - 0.5f) * w * 0.16f + parallaxX * 0.5f

        drawHorizonSoftEllipse(
            center = Offset(w * 0.5f + coreShiftX, h - 1.dp.toPx()),
            radiusX = w * (0.46f + coreShimmer * 0.04f + voiceOrBeatLevel * 0.05f),
            radiusY = coreHeight,
            coreColor = palette.brightCore.copy(alpha = 0.86f * coreAlpha),
            midColor = palette.secondary.copy(alpha = 0.54f * coreAlpha)
        )

        // 3b. Dynamic Beat-Reactive Liquid Crest Wave (ripples & surges subtly on audio transients)
        if (voiceOrBeatLevel > 0.01f) {
            val beatCrestLift = voiceOrBeatLevel * 12.dp.toPx()
            val crestCenterX = w * (0.50f + sin(clockSeconds * 2.1f) * 0.18f) + parallaxX * 0.35f
            drawHorizonSoftEllipse(
                center = Offset(crestCenterX, h - beatCrestLift * 0.28f),
                radiusX = w * (0.30f + voiceOrBeatLevel * 0.12f),
                radiusY = 7.dp.toPx() + beatCrestLift,
                coreColor = palette.brightCore.copy(alpha = (0.44f * voiceOrBeatLevel).coerceIn(0f, 0.52f)),
                midColor = palette.primary.copy(alpha = (0.28f * voiceOrBeatLevel).coerceIn(0f, 0.36f))
            )
            val secondaryCrestX = w * (0.34f + cos(clockSeconds * 1.65f) * 0.24f) + parallaxX * 0.25f
            drawHorizonSoftEllipse(
                center = Offset(secondaryCrestX, h - beatCrestLift * 0.20f),
                radiusX = w * (0.22f + voiceOrBeatLevel * 0.10f),
                radiusY = 6.dp.toPx() + beatCrestLift * 0.85f,
                coreColor = palette.secondary.copy(alpha = (0.38f * voiceOrBeatLevel).coerceIn(0f, 0.45f)),
                midColor = palette.accent.copy(alpha = (0.24f * voiceOrBeatLevel).coerceIn(0f, 0.32f))
            )
        }

        // 4. Full-Capsule Vertical Feathering Mask
        val fadeStart = (1f - 0.72f * verticalSpread).coerceIn(0.16f, 0.44f)
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Transparent,
                fadeStart to Color.Transparent,
                (fadeStart + (1f - fadeStart) * 0.24f) to Color.Black.copy(alpha = 0.04f),
                (fadeStart + (1f - fadeStart) * 0.48f) to Color.Black.copy(alpha = 0.18f),
                (fadeStart + (1f - fadeStart) * 0.72f) to Color.Black.copy(alpha = 0.48f),
                (fadeStart + (1f - fadeStart) * 0.88f) to Color.Black.copy(alpha = 0.80f),
                1.00f to Color.Black
            ),
            blendMode = BlendMode.DstIn
        )

        // 5. Gentle Full-Span Horizontal Feather
        drawRect(
            brush = Brush.horizontalGradient(
                0.00f to Color.Black.copy(alpha = 0.34f),
                0.10f to Color.Black.copy(alpha = 0.78f),
                0.22f to Color.Black,
                0.78f to Color.Black,
                0.90f to Color.Black.copy(alpha = 0.78f),
                1.00f to Color.Black.copy(alpha = 0.34f)
            ),
            blendMode = BlendMode.DstIn
        )
    }
}

/**
 * Fully rounded capsule shell for Mini Music Players with the Explore Search Bar's
 * animated horizon wave gradient dynamically tinted and synchronized to music beats.
 */
@Composable
fun MusicBeatSyncedCapsuleShell(
    isPlaying: Boolean,
    progress: Float,
    waveform: List<Float>,
    palette: HorizonWavePalette,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    minHeight: Dp = 66.dp,
    content: @Composable BoxScope.(smoothedBeat: Float, animatedPalette: HorizonWavePalette) -> Unit
) {
    val curve = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val colorAnimSpec = remember { tween<Color>(durationMillis = 520, easing = curve) }

    val animPrimary by animateColorAsState(palette.primary, colorAnimSpec, label = "wavePrimary")
    val animSecondary by animateColorAsState(palette.secondary, colorAnimSpec, label = "waveSecondary")
    val animAccent by animateColorAsState(palette.accent, colorAnimSpec, label = "waveAccent")
    val animBrightCore by animateColorAsState(palette.brightCore, colorAnimSpec, label = "waveBrightCore")
    val livePalette = remember(animPrimary, animSecondary, animAccent, animBrightCore) {
        HorizonWavePalette(animPrimary, animSecondary, animAccent, animBrightCore)
    }

    var horizonClock by remember { mutableFloatStateOf(0f) }
    var elapsedBeatClock by remember { mutableFloatStateOf(0f) }
    var smoothedBeat by remember { mutableFloatStateOf(0f) }

    // Keep latest playback values readable inside 60/120fps frame loop without restarting coroutine
    val latestIsPlaying = remember { mutableFloatStateOf(if (isPlaying) 1f else 0f) }
    val latestProgress = remember { mutableFloatStateOf(progress) }
    val latestWaveform = remember { mutableStateOf(waveform) }
    latestIsPlaying.floatValue = if (isPlaying) 1f else 0f
    latestProgress.floatValue = progress
    latestWaveform.value = waveform

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                val playingNow = latestIsPlaying.floatValue > 0.5f
                if (playingNow) {
                    elapsedBeatClock += dt
                }
                val targetBeat = MusicBeatWaveLogic.computeWaveformBeatEnergy(
                    waveform = latestWaveform.value,
                    progress = latestProgress.floatValue,
                    isPlaying = playingNow,
                    elapsedSec = elapsedBeatClock
                )
                val attackReleaseSpeed = if (targetBeat > smoothedBeat) 18f else 7.5f
                smoothedBeat += (targetBeat - smoothedBeat) * (dt * attackReleaseSpeed).coerceAtMost(1f)
                if (!playingNow && smoothedBeat < 0.002f) smoothedBeat = 0f

                val speedMultiplier = if (playingNow) 1.45f + smoothedBeat * 2.15f else 0.72f
                horizonClock += dt * speedMultiplier
            }
        }
    }

    val waveHeight by animateDpAsState(
        targetValue = if (isPlaying) (34.dp + 18.dp * smoothedBeat) else 25.dp,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        label = "miniWaveHeight"
    )
    val layerAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 0.98f else 0.78f,
        animationSpec = tween(320, easing = curve),
        label = "miniLayerAlpha"
    )
    val floorAlpha = if (isPlaying) (0.36f + smoothedBeat * 0.44f) else 0.18f

    val capsuleTop = if (isDark) Color(0xFF212228) else Color(0xFFFDFDFF)
    val capsuleBottom = if (isDark) Color(0xFF17181E) else Color(0xFFF4F6FB)
    val outerBorderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.06f)

    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        // Ambient floor glow cast beneath the rounded mini-player pill
        HorizonAmbientFloorGlow(
            alphaLevel = floorAlpha,
            energyLevel = smoothedBeat,
            palette = livePalette,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(34.dp)
                .offset(y = 10.dp)
        )

        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (isDark) 16.dp else 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, outerBorderColor, CircleShape)
                .clip(CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(capsuleTop, capsuleBottom)
                        )
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                // Animated Explore-style liquid horizon wave synced to music beats
                HorizonWaveGlowCanvas(
                    clockSeconds = horizonClock,
                    waveHeight = waveHeight,
                    layerAlpha = layerAlpha,
                    energyBoost = smoothedBeat * 0.95f,
                    voiceOrBeatLevel = smoothedBeat,
                    palette = livePalette,
                    modifier = Modifier.matchParentSize()
                )

                // Top crisp specular rim & bottom beat-reactive luminous rim inside the CircleShape pill
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas
                    val strokeW = 1.dp.toPx()
                    val topRim = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.96f)
                    val bottomRim = livePalette.brightCore.copy(
                        alpha = if (isPlaying) (0.30f + smoothedBeat * 0.36f) else 0.14f
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to topRim,
                            0.35f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1.0f to bottomRim
                        ),
                        topLeft = Offset(strokeW / 2f, strokeW / 2f),
                        size = Size(w - strokeW, h - strokeW),
                        cornerRadius = CornerRadius((h - strokeW) / 2f, (h - strokeW) / 2f),
                        style = Stroke(width = strokeW)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(minHeight),
                    contentAlignment = Alignment.CenterStart
                ) {
                    content(smoothedBeat, livePalette)
                }
            }
        }
    }
}

/**
 * Circular spinning vinyl artwork with frosted center spindle hole & subtle beat pulse.
 */
@Composable
fun BeatSyncedVinylDisc(
    isPlaying: Boolean,
    beatEnergy: Float,
    palette: HorizonWavePalette,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    artwork: @Composable BoxScope.() -> Unit
) {
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    val playingFlag = remember { mutableFloatStateOf(if (isPlaying) 1f else 0f) }
    val beatFlag = remember { mutableFloatStateOf(beatEnergy) }
    playingFlag.floatValue = if (isPlaying) 1f else 0f
    beatFlag.floatValue = beatEnergy

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos
                if (playingFlag.floatValue > 0.5f) {
                    rotationDegrees = (rotationDegrees + dt * (42f + beatFlag.floatValue * 22f)) % 360f
                }
            }
        }
    }

    val discScale = if (isPlaying) 1f + beatEnergy * 0.04f else 1f
    Box(
        modifier = modifier
            .size(size)
            .scale(discScale)
            .shadow(
                elevation = if (isPlaying) 6.dp else 2.dp,
                shape = CircleShape,
                ambientColor = palette.primary.copy(alpha = 0.45f),
                spotColor = palette.primary.copy(alpha = 0.50f)
            )
            .clip(CircleShape)
            .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotationDegrees },
            contentAlignment = Alignment.Center
        ) {
            artwork()
        }
        // Translucent frosted center vinyl spindle hole
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.72f))
                .border(0.75.dp, Color.Black.copy(alpha = 0.14f), CircleShape)
        )
    }
}

/**
 * Shared Beat-Synced Fully Rounded Mini Music Player Pill matching the Explore Search Bar
 * optical horizon wave gradient, spinning vinyl artwork, progress bar + time, and controls.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BeatSyncedMiniPlayerCapsule(
    title: String,
    artist: String,
    progress: Float,
    timeText: String,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    waveform: List<Float>,
    palette: HorizonWavePalette,
    isDark: Boolean,
    onCardClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionDescription: String = "Trim or queue",
    modifier: Modifier = Modifier,
    artworkContent: @Composable BoxScope.() -> Unit
) {
    val primaryTextColor = if (isDark) Color.White else Color(0xFF0F172A)
    val secondaryTextColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)
    val trackBgColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFCBD5E1).copy(alpha = 0.72f)
    val iconTint = if (isDark) Color(0xFFD1D5DB) else Color(0xFF64748B)

    MusicBeatSyncedCapsuleShell(
        isPlaying = isPlaying,
        progress = progress,
        waveform = waveform,
        palette = palette,
        isDark = isDark,
        minHeight = 64.dp,
        modifier = modifier
    ) { smoothedBeat, livePalette ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCardClick)
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BeatSyncedVinylDisc(
                isPlaying = isPlaying,
                beatEnergy = smoothedBeat,
                palette = livePalette,
                size = 44.dp,
                artwork = artworkContent
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                )
                Text(
                    text = artist,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                    ) {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = trackBgColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius
                        )
                        val clamped = progress.coerceIn(0f, 1f)
                        if (clamped > 0.004f) {
                            val fillW = (size.width * clamped).coerceAtLeast(size.height)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(livePalette.secondary, livePalette.primary)
                                ),
                                topLeft = Offset.Zero,
                                size = Size(fillW, size.height),
                                cornerRadius = radius
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = timeText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryTextColor,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (onPrevious != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onPrevious)
                            .semantics { contentDescription = "Previous track" }
                    ) {
                        MiniSkipGlyph(
                            forward = false,
                            tint = iconTint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                val playScale = if (isPlaying) 1f + smoothedBeat * 0.05f else 1f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .scale(playScale)
                        .shadow(
                            elevation = if (isPlaying) 6.dp else 3.dp,
                            shape = CircleShape,
                            ambientColor = livePalette.primary.copy(alpha = 0.55f),
                            spotColor = livePalette.primary.copy(alpha = 0.60f)
                        )
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(livePalette.secondary, livePalette.primary),
                                start = Offset(0f, 0f),
                                end = Offset(100f, 100f)
                            )
                        )
                        .clickable(role = Role.Button, onClick = onTogglePlay)
                        .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        MiniPlayPauseGlyph(
                            isPlaying = isPlaying,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                if (onNext != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onNext)
                            .semantics { contentDescription = "Next track" }
                    ) {
                        MiniSkipGlyph(
                            forward = true,
                            tint = iconTint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                if (onSecondaryAction != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onSecondaryAction)
                            .semantics { contentDescription = secondaryActionDescription }
                    ) {
                        MiniQueueActionGlyph(
                            tint = iconTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Close mini player" }
                ) {
                    MiniCloseGlyph(
                        tint = iconTint,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSkipGlyph(
    forward: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        if (forward) {
            val path = Path().apply {
                moveTo(w * 0.14f, h * 0.14f)
                lineTo(w * 0.72f, h * 0.50f)
                lineTo(w * 0.14f, h * 0.86f)
                close()
            }
            drawPath(path = path, color = tint)
            drawLine(
                color = tint,
                start = Offset(w * 0.84f, h * 0.16f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        } else {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.16f),
                end = Offset(w * 0.16f, h * 0.84f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            val path = Path().apply {
                moveTo(w * 0.86f, h * 0.14f)
                lineTo(w * 0.28f, h * 0.50f)
                lineTo(w * 0.86f, h * 0.86f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}

@Composable
private fun MiniPlayPauseGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isPlaying) {
            val barW = w * 0.23f
            val corner = CornerRadius(barW / 2f, barW / 2f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.22f, h * 0.16f),
                size = Size(barW, h * 0.68f),
                cornerRadius = corner
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.55f, h * 0.16f),
                size = Size(barW, h * 0.68f),
                cornerRadius = corner
            )
        } else {
            val path = Path().apply {
                moveTo(w * 0.26f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.50f)
                lineTo(w * 0.26f, h * 0.86f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}

@Composable
private fun MiniQueueActionGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.45.dp.toPx()
        // Three compact horizontal lines on top/left + downward chevron indicator
        drawLine(tint, Offset(w * 0.10f, h * 0.24f), Offset(w * 0.84f, h * 0.24f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.60f, h * 0.50f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.10f, h * 0.76f), Offset(w * 0.48f, h * 0.76f), stroke, StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(w * 0.74f, h * 0.46f)
            lineTo(w * 0.74f, h * 0.80f)
            moveTo(w * 0.61f, h * 0.67f)
            lineTo(w * 0.74f, h * 0.81f)
            lineTo(w * 0.87f, h * 0.67f)
        }
        drawPath(
            path = arrow,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun MiniCloseGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.6.dp.toPx()
        drawLine(tint, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
    }
}
