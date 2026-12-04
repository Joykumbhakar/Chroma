package com.chroma.studio.webrtc

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.media.OscellionMusicPlaybackCoordinator
import java.util.concurrent.atomic.AtomicLong

/**
 * Main-thread-isolated ExoPlayer controller for:
 * 1) Playing a callee's Online CallerTune (ringback) while an outgoing call is in [CallState.CALLING].
 * 2) Clean previewing of CallerTunes or custom trimmed local Ringtones inside Settings.
 */
object CallerTunePlayer {

    private const val TAG = "CallerTunePlayer"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionCounter = AtomicLong(0L)

    private var player: ExoPlayer? = null
    private var activeCallId: String? = null
    private var onPreviewStopped: (() -> Unit)? = null

    /**
     * Plays [tune] looped cleanly on [C.USAGE_VOICE_COMMUNICATION] while [callId] is dialing.
     * Safe to call from any thread; all ExoPlayer mutations are serialized onto the main thread.
     */
    fun startForOutgoingCall(context: Context, callId: String, tune: CallerTuneConfig) {
        if (callId.isBlank()) return
        val normalizedUrl = normalizeMusicStreamUrl(tune.audioUrl)
        if (!CallAudioPreferences.isValidCallerTune(normalizedUrl, tune.title)) return

        val app = context.applicationContext
        val startMs = (tune.startSec.coerceAtLeast(0) * 1000L)
        val endMs = startMs + (tune.durationSec.coerceIn(5, 60) * 1000L)
        val token = sessionCounter.incrementAndGet()

        runOnMain {
            if (sessionCounter.get() != token) return@runOnMain
            releasePlayerOnMain()
            try {
                if (OscellionMusicPlaybackCoordinator.hasActiveTrack()) {
                    OscellionMusicPlaybackCoordinator.pausePlayback(app)
                }
            } catch (_: Throwable) {}

            activeCallId = callId
            startExoPlayerOnMain(
                app = app,
                uri = Uri.parse(normalizedUrl),
                clipStartMs = startMs,
                clipEndMs = endMs,
                usage = C.USAGE_VOICE_COMMUNICATION,
                contentType = C.AUDIO_CONTENT_TYPE_SPEECH,
                volume = 0.55f,
                token = token
            )
        }
    }

    /**
     * Previews a CallerTune or Ringtone inside Call Audio Settings on [C.USAGE_MEDIA].
     */
    fun startPreview(
        context: Context,
        uri: Uri,
        clipStartMs: Long = 0L,
        clipEndMs: Long = 0L,
        volume: Float = 1f,
        onEndedOrStopped: () -> Unit = {}
    ) {
        val app = context.applicationContext
        val token = sessionCounter.incrementAndGet()

        runOnMain {
            if (sessionCounter.get() != token) return@runOnMain
            releasePlayerOnMain()
            try {
                if (OscellionMusicPlaybackCoordinator.hasActiveTrack()) {
                    OscellionMusicPlaybackCoordinator.pausePlayback(app)
                }
            } catch (_: Throwable) {}

            activeCallId = "__preview__"
            onPreviewStopped = onEndedOrStopped
            startExoPlayerOnMain(
                app = app,
                uri = uri,
                clipStartMs = clipStartMs,
                clipEndMs = clipEndMs,
                usage = C.USAGE_MEDIA,
                contentType = C.AUDIO_CONTENT_TYPE_MUSIC,
                volume = volume.coerceIn(0f, 1f),
                token = token
            )
        }
    }

    fun stop(callId: String? = null) {
        val token = sessionCounter.incrementAndGet()
        runOnMain {
            if (callId != null && activeCallId != null && activeCallId != callId) {
                return@runOnMain
            }
            if (sessionCounter.get() == token || callId == null || activeCallId == callId) {
                releasePlayerOnMain()
            }
        }
    }

    fun stopPreview() {
        stop("__preview__")
    }

    private fun startExoPlayerOnMain(
        app: Context,
        uri: Uri,
        clipStartMs: Long,
        clipEndMs: Long,
        usage: Int,
        contentType: Int,
        volume: Float,
        token: Long
    ) {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(contentType)
                .build()

            val mediaItemBuilder = MediaItem.Builder().setUri(uri)
            if (clipEndMs > clipStartMs + 1000L) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clipStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clipEndMs)
                        .build()
                )
            }

            val exo = ExoPlayer.Builder(app)
                .setAudioAttributes(attrs, false)
                .build()

            exo.repeatMode = Player.REPEAT_MODE_ONE
            exo.volume = volume
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    Log.w(TAG, "Playback warning (${error.errorCodeName}): ${error.message}")
                    if (sessionCounter.get() == token) {
                        releasePlayerOnMain()
                    }
                }
            })
            exo.setMediaItem(mediaItemBuilder.build())
            exo.prepare()
            exo.playWhenReady = true
            player = exo
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to start CallerTunePlayer: ${e.message}")
            releasePlayerOnMain()
        }
    }

    fun setVolume(volume: Float) {
        val safe = volume.coerceIn(0f, 1f)
        runOnMain {
            try {
                player?.volume = safe
            } catch (_: Throwable) {}
        }
    }

    private fun releasePlayerOnMain() {
        val callback = onPreviewStopped
        onPreviewStopped = null
        activeCallId = null
        try {
            player?.let { p ->
                p.stop()
                p.release()
            }
        } catch (_: Throwable) {
        } finally {
            player = null
        }
        try {
            callback?.invoke()
        } catch (_: Throwable) {}
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }
}
