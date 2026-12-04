package com.chroma.studio.webrtc

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.chroma.studio.media.OscellionMusicPlaybackCoordinator
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates continuous incoming call ringing + vibration without restarting or leaking
 * when transitioning between Dynamic Island pop-up, heads-up notification, and full-screen call UI.
 * Supports custom local device ringtones (including trimmed chorus ranges) with safe fallback to
 * the system default ringtone if the local file/URI is unavailable.
 */
object CallRingtoneController {
    private const val TAG = "CallRingtoneController"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionCounter = AtomicLong(0L)

    @Volatile private var activeCallId: String? = null
    @Volatile private var mediaPlayer: MediaPlayer? = null
    @Volatile private var vibrator: Vibrator? = null
    @Volatile private var audioManagerRef: AudioManager? = null
    @Volatile private var focusRequest: AudioFocusRequest? = null
    private var trimMonitorRunnable: Runnable? = null

    @Synchronized
    fun start(
        context: Context,
        callId: String,
        playAudio: Boolean = true,
        vibrate: Boolean = true
    ) {
        if (callId.isBlank() || (!playAudio && !vibrate)) return
        if (activeCallId == callId) return
        stop()

        activeCallId = callId
        val sessionToken = sessionCounter.incrementAndGet()
        val app = context.applicationContext
        val cfg = CallAudioPreferences.getRingtoneConfig(app)

        try {
            CallerTunePlayer.stopPreview()
            if (OscellionMusicPlaybackCoordinator.hasActiveTrack()) {
                OscellionMusicPlaybackCoordinator.pausePlayback(app)
            }
        } catch (_: Throwable) {}

        val audioManager = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManagerRef = audioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        if (playAudio && ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            requestRingtoneAudioFocus(audioManager)
            val customUri = if (cfg.useCustom) {
                CallAudioPreferences.resolvePlayableRingtoneUri(app, cfg)
            } else {
                null
            }
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val startedCustom = if (customUri != null) {
                startPlayerInternal(
                    app = app,
                    uri = customUri,
                    volume = cfg.volume,
                    trimStartSec = cfg.trimStartSec,
                    trimEndSec = cfg.trimEndSec,
                    sessionToken = sessionToken,
                    fallbackUri = defaultUri
                )
            } else {
                false
            }

            if (!startedCustom && defaultUri != null) {
                startPlayerInternal(
                    app = app,
                    uri = defaultUri,
                    volume = cfg.volume,
                    trimStartSec = 0f,
                    trimEndSec = 0f,
                    sessionToken = sessionToken,
                    fallbackUri = null
                )
            }
        }

        if (vibrate && cfg.vibrate && ringerMode != AudioManager.RINGER_MODE_SILENT) {
            try {
                val vib = resolveVibrator(app)
                vibrator = vib
                val pattern = longArrayOf(0, 750, 950)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(pattern, 0)
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to start call vibration: ${e.message}")
            }
        }
    }

    private fun startPlayerInternal(
        app: Context,
        uri: Uri,
        volume: Float,
        trimStartSec: Float,
        trimEndSec: Float,
        sessionToken: Long,
        fallbackUri: Uri?
    ): Boolean {
        var player: MediaPlayer? = null
        return try {
            val safeVol = volume.coerceIn(0f, 1f)
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(app, uri)
                setVolume(safeVol, safeVol)
            }
            // Assign mediaPlayer before async/start callbacks so error listeners match failedPlayer deterministically
            mediaPlayer = player

            player.setOnErrorListener { failedPlayer, _, _ ->
                fallbackToDefaultOnMain(app, sessionToken, failedPlayer, fallbackUri, safeVol)
                true
            }

            player.setOnPreparedListener { preparedPlayer ->
                synchronized(this@CallRingtoneController) {
                    if (sessionCounter.get() != sessionToken || mediaPlayer !== preparedPlayer) {
                        try { preparedPlayer.release() } catch (_: Throwable) {}
                        return@synchronized
                    }
                    try {
                        val totalMs = preparedPlayer.duration.coerceAtLeast(0).toLong()
                        val (startMs, endMs) = CallAudioPreferences.resolveTrimWindowMs(
                            totalDurationMs = totalMs,
                            trimStartSec = trimStartSec,
                            trimEndSec = trimEndSec
                        )
                        val isTrimmed = endMs > startMs + 1000L
                        preparedPlayer.isLooping = !isTrimmed
                        if (isTrimmed) {
                            preparedPlayer.setOnCompletionListener { completed ->
                                synchronized(this@CallRingtoneController) {
                                    if (sessionCounter.get() == sessionToken && mediaPlayer === completed) {
                                        try {
                                            completed.seekTo(startMs.toInt())
                                            completed.start()
                                        } catch (_: Throwable) {}
                                    }
                                }
                            }
                        }
                        if (startMs > 0L) {
                            preparedPlayer.seekTo(startMs.toInt())
                        }
                        preparedPlayer.start()
                        if (isTrimmed) {
                            scheduleTrimLoopMonitor(sessionToken, preparedPlayer, startMs, endMs)
                        }
                    } catch (e: Throwable) {
                        Log.w(TAG, "Unable to begin ringtone playback: ${e.message}")
                        fallbackToDefaultOnMain(app, sessionToken, preparedPlayer, fallbackUri, safeVol)
                    }
                }
            }

            player.prepareAsync()
            true
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to initialize ringtone from $uri: ${e.message}")
            if (mediaPlayer === player) mediaPlayer = null
            try {
                player?.release()
            } catch (_: Throwable) {}
            false
        }
    }

    private fun scheduleTrimLoopMonitor(
        sessionToken: Long,
        targetPlayer: MediaPlayer,
        startMs: Long,
        endMs: Long
    ) {
        trimMonitorRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = object : Runnable {
            override fun run() {
                synchronized(this@CallRingtoneController) {
                    if (sessionCounter.get() != sessionToken || mediaPlayer !== targetPlayer) {
                        return
                    }
                    try {
                        if (targetPlayer.isPlaying && targetPlayer.currentPosition >= endMs) {
                            targetPlayer.seekTo(startMs.toInt())
                        }
                        mainHandler.postDelayed(this, 250L)
                    } catch (_: Throwable) {
                    }
                }
            }
        }
        trimMonitorRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun fallbackToDefaultOnMain(
        app: Context,
        sessionToken: Long,
        failedPlayer: MediaPlayer,
        fallbackUri: Uri?,
        volume: Float
    ) {
        mainHandler.post {
            synchronized(this@CallRingtoneController) {
                if (sessionCounter.get() != sessionToken || mediaPlayer !== failedPlayer) return@synchronized
                try {
                    failedPlayer.release()
                } catch (_: Throwable) {}
                mediaPlayer = null
                trimMonitorRunnable?.let { mainHandler.removeCallbacks(it) }
                trimMonitorRunnable = null
                if (fallbackUri != null) {
                    startPlayerInternal(app, fallbackUri, volume, 0f, 0f, sessionToken, null)
                }
            }
        }
    }

    /** Silences active ringing & vibration (e.g. hardware volume key) without rejecting the call. */
    @Synchronized
    fun silence(callId: String? = null) {
        stop(callId)
    }

    @Synchronized
    fun stop(callId: String? = null) {
        if (callId != null && activeCallId != null && activeCallId != callId) {
            return
        }
        sessionCounter.incrementAndGet()
        activeCallId = null
        trimMonitorRunnable?.let { mainHandler.removeCallbacks(it) }
        trimMonitorRunnable = null
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
        }
        try {
            vibrator?.cancel()
        } catch (_: Throwable) {
        } finally {
            vibrator = null
        }
        abandonRingtoneAudioFocus()
    }

    private fun requestRingtoneAudioFocus(audioManager: AudioManager?) {
        audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setWillPauseWhenDucked(true)
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_RING,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        } catch (_: Throwable) {}
    }

    private fun abandonRingtoneAudioFocus() {
        val am = audioManagerRef ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Throwable) {
        } finally {
            focusRequest = null
            audioManagerRef = null
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
