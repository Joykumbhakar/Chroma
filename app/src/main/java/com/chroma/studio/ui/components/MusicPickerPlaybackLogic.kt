package com.chroma.studio.ui.components

import kotlin.math.max
import kotlin.math.min

/**
 * Result of sampling the current clip playback position relative to `[startSec, startSec + loopDurationSec]`.
 */
data class ClipPlaybackTick(
    val progress: Float,
    val elapsedSec: Int,
    val shouldWrapToStart: Boolean
)

/**
 * Pure JVM-testable playback math helpers for the Music Picker & Precision Clip Trimmer.
 */
object MusicPickerPlaybackLogic {

    /**
     * Converts an ExoPlayer position in milliseconds into normalized clip progress `[0f, 1f]`,
     * whole elapsed seconds, and loop-wrap signal.
     *
     * Slight negative offsets (e.g. an MP3 keyframe landing a few hundred ms before `startSec`)
     * clamp cleanly to `0f` / `0s` without locking out subsequent progress updates.
     */
    fun evaluateClipPlaybackTick(
        positionMs: Long,
        startSec: Int,
        loopDurationSec: Int
    ): ClipPlaybackTick {
        val safeLoopSec = max(1, loopDurationSec)
        val startMs = max(0, startSec) * 1000L
        val loopMs = safeLoopSec * 1000L
        val endMs = startMs + loopMs

        if (positionMs >= endMs) {
            return ClipPlaybackTick(
                progress = 0f,
                elapsedSec = 0,
                shouldWrapToStart = true
            )
        }

        val relMs = (positionMs - startMs).coerceAtLeast(0L)
        val progress = (relMs.toFloat() / loopMs.toFloat()).coerceIn(0f, 1f)
        val elapsedSec = (relMs / 1000L).toInt().coerceIn(0, safeLoopSec)
        return ClipPlaybackTick(
            progress = progress,
            elapsedSec = elapsedSec,
            shouldWrapToStart = false
        )
    }

    /**
     * Resolves the `(startSec, durationSec)` preview loop window used when the user minimizes the
     * trimmer sheet down to the floating mini-player, preserving their trimmed selection if the
     * same track was being auditioned in the trimmer.
     */
    fun resolveMiniPlayerWindow(
        playingTrackId: String?,
        activePreviewTrackId: String?,
        previewStartSec: Int,
        previewDurationSec: Int,
        trackChorusSec: Int,
        trackDurationSec: Int
    ): Pair<Int, Int> {
        val safeTotal = max(1, trackDurationSec)
        if (!playingTrackId.isNullOrBlank() && playingTrackId == activePreviewTrackId) {
            val dur = previewDurationSec.coerceIn(1, safeTotal)
            val maxStart = max(0, safeTotal - dur)
            val start = previewStartSec.coerceIn(0, maxStart)
            return start to dur
        }
        val defaultDur = min(20, safeTotal)
        val maxStart = max(0, safeTotal - defaultDur)
        return trackChorusSec.coerceIn(0, maxStart) to defaultDur
    }
}
