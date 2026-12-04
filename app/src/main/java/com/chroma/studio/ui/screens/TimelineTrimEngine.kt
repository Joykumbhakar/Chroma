package com.chroma.studio.ui.screens

import kotlin.math.max
import kotlin.math.min

/**
 * Result of applying a single timeline edge trim or photo expand operation.
 *
 * [timelineDurationDeltaSec] is `newTimelineDuration - oldTimelineDuration`, which the UI uses
 * on Left-handle drags to shift scroll position so the opposite (Right) edge stays visually
 * anchored under screen space while the Left handle tracks the finger 1:1.
 */
data class TrimAdjustmentResult(
    val trimStartSec: Float,
    val trimEndSec: Float,
    val durationSec: Float,
    val keyframes: List<FcpKeyframe>,
    val timelineDurationDeltaSec: Float
)

/**
 * Pure, deterministic trim & slip math engine for Video and Photo clips on the timeline.
 */
object TimelineTrimEngine {

    const val MIN_TRIM_MEDIA_SEC = 0.25f
    const val MIN_TIMELINE_DUR_SEC = 0.20f
    const val MAX_PHOTO_DUR_SEC = 60.0f

    fun applyLeftTrim(
        clip: FcpClip,
        deltaTimelineSec: Float,
        isPhoto: Boolean
    ): TrimAdjustmentResult = applyLeftTrim(
        trimStartSec = clip.trimStartSec,
        trimEndSec = clip.trimEndSec,
        durationSec = clip.durationSec,
        speed = clip.speed,
        keyframes = clip.keyframes,
        deltaTimelineSec = deltaTimelineSec,
        isPhoto = isPhoto
    )

    fun applyLeftTrim(
        trimStartSec: Float,
        trimEndSec: Float,
        durationSec: Float,
        speed: Float = 1f,
        keyframes: List<FcpKeyframe> = emptyList(),
        deltaTimelineSec: Float,
        isPhoto: Boolean
    ): TrimAdjustmentResult {
        val safeSpeed = speed.coerceAtLeast(0.1f)
        val oldTimelineDur = ((trimEndSec - trimStartSec).coerceAtLeast(MIN_TRIM_MEDIA_SEC) / safeSpeed)
            .coerceAtLeast(MIN_TIMELINE_DUR_SEC)
        val deltaMediaSec = deltaTimelineSec * safeSpeed

        if (isPhoto) {
            // Unify photo trim/expand: keep trimStartSec = 0 so left handle never flips sides
            val currentPhotoDur = (trimEndSec - trimStartSec).coerceIn(MIN_TRIM_MEDIA_SEC, MAX_PHOTO_DUR_SEC)
            val newDur = (currentPhotoDur - deltaMediaSec).coerceIn(MIN_TRIM_MEDIA_SEC, MAX_PHOTO_DUR_SEC)
            val newTimelineDur = (newDur / safeSpeed).coerceAtLeast(MIN_TIMELINE_DUR_SEC)
            val trimmedShiftSec = (currentPhotoDur - newDur) / safeSpeed
            val shiftedKfs = shiftKeyframesForLeftDelta(keyframes, trimmedShiftSec, newTimelineDur)
            return TrimAdjustmentResult(
                trimStartSec = 0f,
                trimEndSec = newDur,
                durationSec = max(durationSec, newDur),
                keyframes = shiftedKfs,
                timelineDurationDeltaSec = newTimelineDur - oldTimelineDur
            )
        }

        val maxStart = (trimEndSec - MIN_TRIM_MEDIA_SEC).coerceAtLeast(0f)
        val newStart = (trimStartSec + deltaMediaSec).coerceIn(0f, maxStart)
        val trimmedShiftSec = (newStart - trimStartSec) / safeSpeed
        val newTimelineDur = ((trimEndSec - newStart) / safeSpeed).coerceAtLeast(MIN_TIMELINE_DUR_SEC)
        val shiftedKfs = shiftKeyframesForLeftDelta(keyframes, trimmedShiftSec, newTimelineDur)

        return TrimAdjustmentResult(
            trimStartSec = newStart,
            trimEndSec = trimEndSec,
            durationSec = durationSec,
            keyframes = shiftedKfs,
            timelineDurationDeltaSec = newTimelineDur - oldTimelineDur
        )
    }

    fun applyRightTrim(
        clip: FcpClip,
        deltaTimelineSec: Float,
        isPhoto: Boolean
    ): TrimAdjustmentResult = applyRightTrim(
        trimStartSec = clip.trimStartSec,
        trimEndSec = clip.trimEndSec,
        durationSec = clip.durationSec,
        speed = clip.speed,
        keyframes = clip.keyframes,
        deltaTimelineSec = deltaTimelineSec,
        isPhoto = isPhoto
    )

    fun applyRightTrim(
        trimStartSec: Float,
        trimEndSec: Float,
        durationSec: Float,
        speed: Float = 1f,
        keyframes: List<FcpKeyframe> = emptyList(),
        deltaTimelineSec: Float,
        isPhoto: Boolean
    ): TrimAdjustmentResult {
        val safeSpeed = speed.coerceAtLeast(0.1f)
        val oldTimelineDur = ((trimEndSec - trimStartSec).coerceAtLeast(MIN_TRIM_MEDIA_SEC) / safeSpeed)
            .coerceAtLeast(MIN_TIMELINE_DUR_SEC)
        val deltaMediaSec = deltaTimelineSec * safeSpeed
        val maxMediaEnd = if (isPhoto) MAX_PHOTO_DUR_SEC else max(durationSec, trimEndSec)
        val safeStart = if (isPhoto) 0f else trimStartSec
        val currentEnd = if (isPhoto) (trimEndSec - trimStartSec).coerceAtLeast(MIN_TRIM_MEDIA_SEC) else trimEndSec
        val newEnd = (currentEnd + deltaMediaSec).coerceIn(safeStart + MIN_TRIM_MEDIA_SEC, maxMediaEnd)
        val newTimelineDur = ((newEnd - safeStart) / safeSpeed).coerceAtLeast(MIN_TIMELINE_DUR_SEC)

        val clampedKfs = if (keyframes.isEmpty()) emptyList() else {
            keyframes.filter { it.timeOffsetSec <= newTimelineDur + 0.05f }
                .map { it.copy(timeOffsetSec = it.timeOffsetSec.coerceAtMost(newTimelineDur)) }
        }

        return TrimAdjustmentResult(
            trimStartSec = safeStart,
            trimEndSec = newEnd,
            durationSec = if (isPhoto) max(durationSec, newEnd) else durationSec,
            keyframes = clampedKfs,
            timelineDurationDeltaSec = newTimelineDur - oldTimelineDur
        )
    }

    /**
     * Slides `[trimStartSec, trimEndSec]` together inside a trimmed video's available source bounds
     * (`0f .. durationSec`) without altering its timeline duration.
     */
    fun applyClipSlip(
        clip: FcpClip,
        deltaMediaSec: Float,
        isPhoto: Boolean
    ): Pair<Float, Float> = applyClipSlip(
        trimStartSec = clip.trimStartSec,
        trimEndSec = clip.trimEndSec,
        durationSec = clip.durationSec,
        deltaMediaSec = deltaMediaSec,
        isPhoto = isPhoto
    )

    fun applyClipSlip(
        trimStartSec: Float,
        trimEndSec: Float,
        durationSec: Float,
        deltaMediaSec: Float,
        isPhoto: Boolean
    ): Pair<Float, Float> {
        if (isPhoto) return 0f to trimEndSec
        val windowLen = (trimEndSec - trimStartSec).coerceAtLeast(MIN_TRIM_MEDIA_SEC)
        val totalSource = max(durationSec, trimEndSec)
        val maxStart = (totalSource - windowLen).coerceAtLeast(0f)
        val nextStart = (trimStartSec + deltaMediaSec).coerceIn(0f, maxStart)
        val nextEnd = min(totalSource, nextStart + windowLen)
        return nextStart to nextEnd
    }

    private fun shiftKeyframesForLeftDelta(
        keyframes: List<FcpKeyframe>,
        trimmedShiftSec: Float,
        newTimelineDur: Float
    ): List<FcpKeyframe> {
        if (keyframes.isEmpty()) return emptyList()
        return keyframes.mapNotNull { kf ->
            val nextT = kf.timeOffsetSec - trimmedShiftSec
            if (nextT in -0.05f..newTimelineDur) {
                kf.copy(timeOffsetSec = nextT.coerceIn(0f, newTimelineDur))
            } else {
                null
            }
        }
    }
}
