package com.chroma.studio.chat.ui.components

import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Pure crop rectangle in pixel coordinates for post-capture EXIF-oriented bitmaps.
 */
data class CameraCropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

/**
 * Pure JVM-testable geometry, sensor level, EV formatting, and zoom helpers for [IosCameraScreen].
 */
object IosCameraMath {

    /**
     * Computes device roll angle in degrees (`-180f..180f`) from accelerometer/gravity axes.
     * Upright portrait holding (gx ≈ 0, gy ≈ 9.81) yields `0f`.
     */
    fun computeAccelerometerRollDegrees(gx: Float, gy: Float): Float {
        if (abs(gx) < 0.01f && abs(gy) < 0.01f) return 0f
        val rad = atan2(gx.toDouble(), gy.toDouble())
        return Math.toDegrees(rad).toFloat()
    }

    /**
     * Returns true when device roll is aligned within [toleranceDeg] of 0° portrait or ±90° landscape.
     */
    fun isHorizonLeveled(rollDeg: Float, toleranceDeg: Float = 1.4f): Boolean {
        val a = abs(rollDeg)
        return a <= toleranceDeg || abs(a - 90f) <= toleranceDeg || abs(a - 180f) <= toleranceDeg
    }

    /**
     * Computes normalized tilt angle in `[-45f, 45f]` relative to nearest 90° cardinal axis
     * so the horizon reticle subtly rotates and snaps flat at cardinal orientations.
     */
    fun normalizeReticleTiltDegrees(rollDeg: Float): Float {
        val mod = ((rollDeg % 90f) + 90f) % 90f
        return if (mod > 45f) mod - 90f else mod
    }

    /**
     * Computes a centered [CameraCropRect] matching [targetWidthRatio] / [targetHeightRatio].
     */
    fun resolveCenterCropRect(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidthRatio: Float,
        targetHeightRatio: Float
    ): CameraCropRect {
        if (sourceWidth <= 0 || sourceHeight <= 0) {
            return CameraCropRect(0, 0, 1, 1)
        }
        val safeTargetRatio = (targetWidthRatio / targetHeightRatio.coerceAtLeast(0.01f)).coerceAtLeast(0.01f)
        val srcRatio = sourceWidth.toFloat() / sourceHeight.toFloat()

        return if (abs(srcRatio - safeTargetRatio) < 0.01f) {
            CameraCropRect(0, 0, sourceWidth, sourceHeight)
        } else if (srcRatio > safeTargetRatio) {
            val cropW = (sourceHeight * safeTargetRatio).roundToInt().coerceIn(1, sourceWidth)
            val left = ((sourceWidth - cropW) / 2).coerceAtLeast(0)
            CameraCropRect(left = left, top = 0, width = cropW, height = sourceHeight)
        } else {
            val cropH = (sourceWidth / safeTargetRatio).roundToInt().coerceIn(1, sourceHeight)
            val top = ((sourceHeight - cropH) / 2).coerceAtLeast(0)
            CameraCropRect(left = 0, top = top, width = sourceWidth, height = cropH)
        }
    }

    fun formatEvLabel(index: Int, stepEv: Float = 0.333f): String {
        val ev = index * stepEv
        val sign = if (ev > 0.05f) "+" else ""
        return String.format(Locale.US, "%s%.1f EV", sign, ev)
    }

    fun formatRecordingDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun resolveVisibleZoomStops(minZoom: Float, maxZoom: Float): List<Float> {
        val stops = mutableListOf<Float>()
        if (minZoom <= 0.65f) stops.add(0.5f)
        stops.add(1f)
        if (maxZoom >= 1.8f) stops.add(2f)
        if (maxZoom >= 2.8f) stops.add(3f)
        if (maxZoom >= 4.5f) stops.add(5f)
        return stops
    }
}
