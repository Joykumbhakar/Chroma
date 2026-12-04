package com.chroma.studio.media

enum class MediaTransportState {
    STOPPED,
    PAUSED,
    PLAYING,
    BUFFERING
}

data class MediaNotificationCommandSet(
    val canPlay: Boolean,
    val canPause: Boolean,
    val canSeek: Boolean,
    val canSkipPrevious: Boolean,
    val canSkipNext: Boolean,
    val canStop: Boolean
)

/**
 * Pure JVM-testable logic for Notification Music Player state mapping, seek bounds,
 * metadata formatting, and foreground lifecycle gating.
 */
object MusicNotificationLogic {

    fun resolveTransportState(
        hasTrack: Boolean,
        isBuffering: Boolean,
        isPlaying: Boolean
    ): MediaTransportState {
        return when {
            !hasTrack -> MediaTransportState.STOPPED
            isBuffering -> MediaTransportState.BUFFERING
            isPlaying -> MediaTransportState.PLAYING
            else -> MediaTransportState.PAUSED
        }
    }

    fun resolveCommandSet(
        hasTrack: Boolean,
        isPlaying: Boolean,
        hasQueue: Boolean,
        durationMs: Long
    ): MediaNotificationCommandSet {
        if (!hasTrack) {
            return MediaNotificationCommandSet(
                canPlay = false,
                canPause = false,
                canSeek = false,
                canSkipPrevious = false,
                canSkipNext = false,
                canStop = false
            )
        }
        return MediaNotificationCommandSet(
            canPlay = !isPlaying,
            canPause = isPlaying,
            canSeek = durationMs > 0L,
            canSkipPrevious = true,
            canSkipNext = hasQueue,
            canStop = true
        )
    }

    fun clampSeekPosition(targetMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return targetMs.coerceAtLeast(0L)
        return targetMs.coerceIn(0L, durationMs)
    }

    fun buildNotificationSubtitle(artist: String, formatBadge: String): String {
        val cleanArtist = artist.trim().ifBlank { "Local Audio" }
        val cleanBadge = formatBadge.trim()
        return if (cleanBadge.isNotEmpty() && cleanBadge != "LOCAL AUDIO") {
            "$cleanArtist • $cleanBadge"
        } else {
            cleanArtist
        }
    }

    fun shouldDisplayNotification(hasTrack: Boolean, isDismissed: Boolean): Boolean {
        return hasTrack && !isDismissed
    }
}
