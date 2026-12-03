package com.chroma.studio.ui.components

import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Apple Music 3-state repeat cycling: Off -> Repeat Queue (All) -> Repeat One -> Off.
 */
enum class AppleRepeatMode {
    OFF,
    ALL,
    ONE;

    fun next(): AppleRepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class DeviceMusicSortOrder(val label: String) {
    TITLE_ASC("Title A–Z"),
    RECENTLY_ADDED("Recently Added"),
    LONGEST("Longest First"),
    SHORTEST("Shortest First")
}

enum class DeviceLibraryFilter(val id: String, val label: String) {
    ALL("All", "All Songs"),
    RECENT("Recent", "Recent"),
    SHORT("Short", "< 30s"),
    STANDARD("Standard", "30s – 2m"),
    LONG("Long", "> 2m")
}

interface DeviceTrackMeta {
    val id: Long
    val title: String
    val artist: String
    val album: String
    val durationMs: Long
    val dateAddedSec: Long
    val mimeType: String
    val displayName: String

    val durationSec: Float
        get() = (durationMs / 1000f).coerceAtLeast(0.1f)
}

/**
 * Pure, testable playback queue, filtering, sorting, format detection,
 * and waveform normalization engine for the local Apple Music player.
 */
object DeviceMusicPlayerEngine {

    fun <T : DeviceTrackMeta> filterAndSortTracks(
        tracks: List<T>,
        query: String,
        filter: DeviceLibraryFilter,
        sortOrder: DeviceMusicSortOrder
    ): List<T> {
        var list = tracks

        val trimmed = query.trim().lowercase(Locale.US)
        if (trimmed.isNotEmpty()) {
            list = list.filter { track ->
                track.title.lowercase(Locale.US).contains(trimmed) ||
                    track.artist.lowercase(Locale.US).contains(trimmed) ||
                    track.album.lowercase(Locale.US).contains(trimmed) ||
                    track.displayName.lowercase(Locale.US).contains(trimmed)
            }
        }

        list = when (filter) {
            DeviceLibraryFilter.ALL -> list
            DeviceLibraryFilter.RECENT -> list.sortedByDescending { it.dateAddedSec }
            DeviceLibraryFilter.SHORT -> list.filter { it.durationSec <= 30f }
            DeviceLibraryFilter.STANDARD -> list.filter { it.durationSec in 30f..120f }
            DeviceLibraryFilter.LONG -> list.filter { it.durationSec > 120f }
        }

        return when (sortOrder) {
            DeviceMusicSortOrder.TITLE_ASC -> {
                if (filter == DeviceLibraryFilter.RECENT) list
                else list.sortedBy { it.title.lowercase(Locale.US) }
            }
            DeviceMusicSortOrder.RECENTLY_ADDED -> list.sortedByDescending { it.dateAddedSec }
            DeviceMusicSortOrder.LONGEST -> list.sortedByDescending { it.durationMs }
            DeviceMusicSortOrder.SHORTEST -> list.sortedBy { it.durationMs }
        }
    }

    /**
     * Builds an ordered playback queue of track IDs.
     * When [shuffleEnabled] is true, [anchorTrackId] stays at index 0 (if present) so
     * pressing Next moves smoothly through the shuffled remaining tracks without repeating it first.
     */
    fun buildPlaybackQueueIds(
        poolIds: List<Long>,
        shuffleEnabled: Boolean,
        anchorTrackId: Long? = null,
        seed: Long = System.nanoTime()
    ): List<Long> {
        if (poolIds.isEmpty()) return emptyList()
        if (!shuffleEnabled) return poolIds

        val rng = Random(seed)
        val remaining = if (anchorTrackId != null && anchorTrackId in poolIds) {
            poolIds.filter { it != anchorTrackId }.shuffled(rng)
        } else {
            poolIds.shuffled(rng)
        }
        return if (anchorTrackId != null && anchorTrackId in poolIds) {
            listOf(anchorTrackId) + remaining
        } else {
            remaining
        }
    }

    /**
     * Resolves what track should play automatically when the current track finishes.
     * Returns `null` when playback should stop cleanly at the end of the queue.
     */
    fun resolveTrackAfterCompletion(
        queueIds: List<Long>,
        currentTrackId: Long?,
        repeatMode: AppleRepeatMode
    ): Long? {
        if (queueIds.isEmpty()) return null
        if (repeatMode == AppleRepeatMode.ONE && currentTrackId != null) {
            return currentTrackId
        }
        val idx = if (currentTrackId == null) -1 else queueIds.indexOf(currentTrackId)
        if (idx == -1) return queueIds.firstOrNull()
        val nextIdx = idx + 1
        return if (nextIdx < queueIds.size) {
            queueIds[nextIdx]
        } else if (repeatMode == AppleRepeatMode.ALL) {
            queueIds.firstOrNull()
        } else {
            null
        }
    }

    /**
     * Resolves manual Next (+1) / Previous (-1) skip across the active queue cleanly.
     */
    fun resolveManualSkipTrackId(
        queueIds: List<Long>,
        currentTrackId: Long?,
        delta: Int
    ): Long? {
        if (queueIds.isEmpty()) return null
        val idx = if (currentTrackId == null) -1 else queueIds.indexOf(currentTrackId)
        val nextIdx = if (idx == -1) {
            0
        } else {
            ((idx + delta) % queueIds.size + queueIds.size) % queueIds.size
        }
        return queueIds[nextIdx]
    }

    fun detectAudioFormatBadge(
        title: String,
        displayName: String = "",
        mimeType: String = ""
    ): String {
        val ext = displayName.substringAfterLast('.', "")
            .ifBlank { title.substringAfterLast('.', "") }
            .lowercase(Locale.US)
        val mime = mimeType.lowercase(Locale.US)

        return when {
            ext == "flac" || mime.contains("flac") -> "LOSSLESS · FLAC"
            ext == "alac" || mime.contains("alac") -> "LOSSLESS · ALAC"
            ext == "wav" || mime.contains("wav") || mime.contains("x-wav") -> "LOSSLESS · WAV"
            ext == "aiff" || ext == "aif" || mime.contains("aiff") -> "LOSSLESS · AIFF"
            ext == "m4a" || mime.contains("mp4a") || mime.contains("aac") -> "AAC · M4A"
            ext == "mp3" || mime.contains("mpeg") -> "MP3"
            ext == "opus" || mime.contains("opus") -> "OPUS"
            ext == "ogg" || mime.contains("ogg") -> "OGG"
            else -> "LOCAL AUDIO"
        }
    }

    fun isLosslessBadge(badge: String): Boolean = badge.startsWith("LOSSLESS")

    fun formatTotalLibraryDuration(totalDurationMs: Long): String {
        val totalSec = (totalDurationMs / 1000L).coerceAtLeast(0L)
        if (totalSec == 0L) return "0m"
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m"
            else -> "${totalSec}s"
        }
    }

    /**
     * Normalizes raw extracted frame sizes or PCM amplitudes into smooth `[0.16f, 1.0f]` bars.
     */
    fun normalizeWaveformPeaks(rawValues: FloatArray, targetBars: Int = 56): List<Float> {
        val count = targetBars.coerceAtLeast(8)
        if (rawValues.isEmpty()) {
            return List(count) { idx -> 0.28f + ((idx * 17) % 10) * 0.05f }
        }
        val bucketMax = FloatArray(count)
        for (i in 0 until count) {
            val startIdx = (i * rawValues.size) / count
            val endIdx = max(startIdx + 1, ((i + 1) * rawValues.size) / count)
            var peak = 0f
            for (j in startIdx until min(endIdx, rawValues.size)) {
                val v = rawValues[j]
                if (v > peak) peak = v
            }
            bucketMax[i] = peak
        }
        val globalMax = bucketMax.maxOrNull()?.takeIf { it > 0.0001f } ?: return List(count) { 0.35f }
        return List(count) { i ->
            val normalized = (bucketMax[i] / globalMax).coerceIn(0f, 1f)
            (0.18f + normalized * 0.82f).coerceIn(0.18f, 1f)
        }
    }
}
