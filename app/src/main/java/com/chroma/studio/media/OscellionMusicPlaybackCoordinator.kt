package com.chroma.studio.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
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
import com.chroma.studio.ui.components.AppleRepeatMode
import com.chroma.studio.ui.components.DeviceAudioTrack
import com.chroma.studio.ui.components.DeviceMusicPlayerEngine
import com.chroma.studio.utils.DevicePerformanceManager
import com.chroma.studio.widget.OscellionMusicWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

data class MusicPlaybackSnapshot(
    val trackId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val formatBadge: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val repeatMode: AppleRepeatMode = AppleRepeatMode.OFF,
    val isShuffleEnabled: Boolean = false,
    val volume: Float = 1f,
    val speed: Float = 1f,
    val errorMessage: String? = null,
    val hasQueue: Boolean = false,
    val artwork: Bitmap? = null,
    val isDismissed: Boolean = false
)

/**
 * Process-scoped coordinator powering both the in-app Apple Music Player modal and the
 * Android System Notification Media Player (lock screen + notification shade + widgets).
 */
object OscellionMusicPlaybackCoordinator {

    private const val TAG = "OscellionMusicCoord"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var sharedPlayer: ExoPlayer? = null

    private var positionTickerJob: Job? = null
    private var artworkLoadJob: Job? = null
    private var isPlayerListenerAttached = false
    private var isTrimLoopActive = false
    private var trimLoopStartMs = 0L
    private var trimLoopEndMs = 0L

    private var queuePoolTracks: List<DeviceAudioTrack> = emptyList()
    private var orderedQueueIds: List<Long> = emptyList()

    private val _activeTrack = MutableStateFlow<DeviceAudioTrack?>(null)
    val activeTrack: StateFlow<DeviceAudioTrack?> = _activeTrack.asStateFlow()

    private val _snapshot = MutableStateFlow(MusicPlaybackSnapshot())
    val snapshot: StateFlow<MusicPlaybackSnapshot> = _snapshot.asStateFlow()

    fun hasActiveTrack(): Boolean = _activeTrack.value != null

    fun getOrCreatePlayer(context: Context): ExoPlayer {
        val ctx = context.applicationContext
        appContext = ctx
        sharedPlayer?.let { return it }

        val built = ExoPlayer.Builder(ctx)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setLoadControl(DevicePerformanceManager.createOptimizedLoadControl(ctx, forEditor = true))
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
            }
        attachSharedPlayerListener(built, ctx)
        sharedPlayer = built
        return built
    }

    private fun attachSharedPlayerListener(player: ExoPlayer, ctx: Context) {
        if (isPlayerListenerAttached) return
        isPlayerListenerAttached = true
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val track = _activeTrack.value
                val buffering = playbackState == Player.STATE_BUFFERING && player.playWhenReady
                var updatedTrack = track
                if (playbackState == Player.STATE_READY && track != null) {
                    val resolvedDur = player.duration
                    if (resolvedDur > 0L && (track.durationMs <= 1000L || abs(resolvedDur - track.durationMs) > 1500L)) {
                        updatedTrack = track.copy(durationMs = resolvedDur)
                        _activeTrack.value = updatedTrack
                        queuePoolTracks = queuePoolTracks.map { if (it.id == updatedTrack.id) updatedTrack else it }
                    }
                }

                if (playbackState == Player.STATE_ENDED && !isTrimLoopActive) {
                    val snap = _snapshot.value
                    val nextId = DeviceMusicPlayerEngine.resolveTrackAfterCompletion(
                        queueIds = orderedQueueIds,
                        currentTrackId = track?.id,
                        repeatMode = snap.repeatMode
                    )
                    if (nextId == null) {
                        updateSnapshot {
                            copy(
                                isPlaying = false,
                                isBuffering = false,
                                positionMs = 0L
                            )
                        }
                        syncNotificationService(ctx)
                        syncWidgets(ctx)
                        return
                    } else if (nextId == track?.id) {
                        player.seekTo(0L)
                        player.play()
                        updateSnapshot {
                            copy(
                                isPlaying = true,
                                isBuffering = false,
                                positionMs = 0L
                            )
                        }
                        syncNotificationService(ctx)
                        return
                    } else {
                        val nextTrack = queuePoolTracks.firstOrNull { it.id == nextId }
                        if (nextTrack != null) {
                            playTrackInternal(ctx, nextTrack)
                            return
                        }
                    }
                }

                val playingNow = player.isPlaying || (playbackState == Player.STATE_READY && player.playWhenReady)
                updateSnapshot {
                    copy(
                        durationMs = (updatedTrack?.durationMs ?: durationMs).coerceAtLeast(player.duration.coerceAtLeast(0L)),
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        isPlaying = playingNow,
                        isBuffering = buffering
                    )
                }
                if (updatedTrack != null) {
                    syncNotificationService(ctx)
                    syncWidgets(ctx)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (_activeTrack.value == null) return
                val playerPos = sharedPlayer?.currentPosition?.coerceAtLeast(0L) ?: _snapshot.value.positionMs
                updateSnapshot {
                    copy(
                        isPlaying = isPlaying,
                        isBuffering = if (isPlaying) false else isBuffering,
                        positionMs = playerPos
                    )
                }
                if (isPlaying) startPositionTicker() else stopPositionTicker()
                syncNotificationService(ctx)
                syncWidgets(ctx)
            }

            override fun onPlayerError(error: PlaybackException) {
                stopPositionTicker()
                updateSnapshot {
                    copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "Cannot play this file (${error.errorCodeName})"
                    )
                }
                syncNotificationService(ctx)
                syncWidgets(ctx)
            }
        })
    }

    fun updateQueue(
        poolTracks: List<DeviceAudioTrack>,
        queueIds: List<Long>,
        shuffleEnabled: Boolean,
        repeatMode: AppleRepeatMode
    ) {
        queuePoolTracks = poolTracks
        orderedQueueIds = if (queueIds.isNotEmpty()) queueIds else poolTracks.map { it.id }
        val currentId = _activeTrack.value?.id
        if (currentId != null) {
            poolTracks.firstOrNull { it.id == currentId }?.let { updated ->
                _activeTrack.value = updated
            }
        }
        updateSnapshot {
            copy(
                repeatMode = repeatMode,
                isShuffleEnabled = shuffleEnabled,
                hasQueue = orderedQueueIds.size > 1
            )
        }
        appContext?.let { ctx ->
            if (MusicNotificationLogic.shouldDisplayNotification(_activeTrack.value != null, _snapshot.value.isDismissed)) {
                syncNotificationService(ctx)
            }
        }
    }

    fun playTrack(
        context: Context,
        track: DeviceAudioTrack,
        poolTracks: List<DeviceAudioTrack> = queuePoolTracks,
        queueIds: List<Long> = orderedQueueIds
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        if (poolTracks.isNotEmpty()) {
            queuePoolTracks = poolTracks
        } else if (queuePoolTracks.none { it.id == track.id }) {
            queuePoolTracks = listOf(track) + queuePoolTracks
        }
        if (queueIds.isNotEmpty()) {
            orderedQueueIds = queueIds
        } else if (track.id !in orderedQueueIds) {
            orderedQueueIds = listOf(track.id) + orderedQueueIds
        }

        runOnMain {
            playTrackInternal(ctx, track)
        }
    }

    private fun playTrackInternal(ctx: Context, track: DeviceAudioTrack) {
        val player = getOrCreatePlayer(ctx)
        isTrimLoopActive = false
        _activeTrack.value = track

        val formatBadge = DeviceMusicPlayerEngine.detectAudioFormatBadge(
            title = track.title,
            displayName = track.displayName,
            mimeType = track.mimeType
        )
        val prevSnapshot = _snapshot.value
        val artworkChanged = prevSnapshot.trackId != track.id
        updateSnapshot {
            copy(
                trackId = track.id,
                title = track.title.ifBlank { "Untitled Track" },
                artist = track.artist.ifBlank { "Unknown Artist" },
                album = track.album,
                formatBadge = formatBadge,
                durationMs = track.durationMs.coerceAtLeast(0L),
                positionMs = 0L,
                isPlaying = true,
                isBuffering = false,
                errorMessage = null,
                hasQueue = orderedQueueIds.size > 1,
                artwork = if (artworkChanged) null else prevSnapshot.artwork,
                isDismissed = false
            )
        }

        if (artworkChanged) {
            loadArtworkForTrack(ctx, track)
        }

        try {
            player.stop()
            player.setMediaItem(MediaItem.fromUri(track.uri))
            player.prepare()
            player.seekTo(0L)
            player.setPlaybackSpeed(_snapshot.value.speed)
            player.volume = _snapshot.value.volume
            player.playWhenReady = true
            player.play()
            startPositionTicker()
        } catch (e: Exception) {
            Log.e(TAG, "Failed playing track ${track.title}", e)
            updateSnapshot {
                copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Unable to load this audio file"
                )
            }
        }

        syncNotificationService(ctx, startForegroundIfNeeded = true)
        syncWidgets(ctx)
    }

    fun togglePlayPause(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        runOnMain {
            val player = getOrCreatePlayer(ctx)
            val track = _activeTrack.value ?: return@runOnMain
            if (player.isPlaying) {
                player.pause()
                updateSnapshot { copy(isPlaying = false, positionMs = player.currentPosition.coerceAtLeast(0L)) }
                stopPositionTicker()
            } else {
                if (player.playbackState == Player.STATE_IDLE || player.mediaItemCount == 0) {
                    player.setMediaItem(MediaItem.fromUri(track.uri))
                    player.prepare()
                }
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.playWhenReady = true
                player.play()
                updateSnapshot { copy(isPlaying = true, isDismissed = false) }
                startPositionTicker()
            }
            syncNotificationService(ctx, startForegroundIfNeeded = player.playWhenReady)
            syncWidgets(ctx)
        }
    }

    fun pausePlayback(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        runOnMain {
            val player = sharedPlayer ?: return@runOnMain
            if (player.isPlaying) {
                player.pause()
            }
            stopPositionTicker()
            updateSnapshot { copy(isPlaying = false, positionMs = player.currentPosition.coerceAtLeast(0L)) }
            syncNotificationService(ctx)
            syncWidgets(ctx)
        }
    }

    fun skipNext(context: Context) {
        skipBy(context, delta = +1)
    }

    fun skipPrevious(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        runOnMain {
            val player = sharedPlayer
            val posMs = player?.currentPosition ?: _snapshot.value.positionMs
            if (posMs > 3000L && player != null) {
                player.seekTo(0L)
                updateSnapshot { copy(positionMs = 0L) }
                syncNotificationService(ctx)
                return@runOnMain
            }
            skipBy(ctx, delta = -1)
        }
    }

    private fun skipBy(context: Context, delta: Int) {
        val ctx = context.applicationContext
        appContext = ctx
        runOnMain {
            val current = _activeTrack.value ?: return@runOnMain
            val pool = queuePoolTracks
            if (pool.isEmpty()) return@runOnMain
            val qIds = if (orderedQueueIds.isNotEmpty()) orderedQueueIds else pool.map { it.id }
            val nextId = DeviceMusicPlayerEngine.resolveManualSkipTrackId(
                queueIds = qIds,
                currentTrackId = current.id,
                delta = delta
            ) ?: return@runOnMain
            val nextTrack = pool.firstOrNull { it.id == nextId } ?: return@runOnMain
            playTrackInternal(ctx, nextTrack)
        }
    }

    fun seekTo(positionMs: Long) {
        runOnMain {
            val player = sharedPlayer ?: return@runOnMain
            val dur = player.duration.takeIf { it > 0L } ?: _snapshot.value.durationMs
            val clamped = MusicNotificationLogic.clampSeekPosition(positionMs, dur)
            player.seekTo(clamped)
            updateSnapshot { copy(positionMs = clamped) }
            appContext?.let { syncNotificationService(it) }
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        runOnMain {
            sharedPlayer?.volume = clamped
            updateSnapshot { copy(volume = clamped) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        runOnMain {
            sharedPlayer?.setPlaybackSpeed(clamped)
            updateSnapshot { copy(speed = clamped) }
        }
    }

    fun setTrimLoopState(active: Boolean, startMs: Long = 0L, endMs: Long = 0L) {
        isTrimLoopActive = active
        trimLoopStartMs = startMs.coerceAtLeast(0L)
        trimLoopEndMs = endMs.coerceAtLeast(trimLoopStartMs + 500L)
    }

    fun stopAndDismiss(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        runOnMain {
            stopPositionTicker()
            artworkLoadJob?.cancel()
            isTrimLoopActive = false
            sharedPlayer?.let { player ->
                runCatching {
                    player.playWhenReady = false
                    player.stop()
                    player.clearMediaItems()
                }
            }
            _activeTrack.value = null
            _snapshot.value = MusicPlaybackSnapshot(
                repeatMode = _snapshot.value.repeatMode,
                isShuffleEnabled = _snapshot.value.isShuffleEnabled,
                volume = _snapshot.value.volume,
                speed = _snapshot.value.speed,
                isDismissed = true
            )
            runCatching {
                val stopIntent = Intent(ctx, OscellionMusicNotificationService::class.java).apply {
                    action = OscellionMusicNotificationService.ACTION_STOP
                }
                ctx.startService(stopIntent)
            }
            syncWidgets(ctx, forceStopped = true)
        }
    }

    private fun syncNotificationService(context: Context, startForegroundIfNeeded: Boolean = false) {
        val snap = _snapshot.value
        if (!MusicNotificationLogic.shouldDisplayNotification(_activeTrack.value != null, snap.isDismissed)) {
            return
        }
        val intent = Intent(context, OscellionMusicNotificationService::class.java).apply {
            action = OscellionMusicNotificationService.ACTION_SYNC
        }
        try {
            if (startForegroundIfNeeded || snap.isPlaying) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to sync music notification service: ${e.message}")
        }
    }

    private fun syncWidgets(context: Context, forceStopped: Boolean = false) {
        val snap = _snapshot.value
        val track = _activeTrack.value
        try {
            val prefs = context.getSharedPreferences(OscellionMusicWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            if (forceStopped || track == null) {
                prefs.edit()
                    .putBoolean(OscellionMusicWidgetProvider.KEY_IS_PLAYING, false)
                    .apply()
            } else {
                val artistLabel = snap.artist.ifBlank { "Local Audio" }
                prefs.edit()
                    .putString(OscellionMusicWidgetProvider.KEY_TRACK_TITLE, snap.title)
                    .putString(OscellionMusicWidgetProvider.KEY_TRACK_ARTIST, artistLabel)
                    .putBoolean(OscellionMusicWidgetProvider.KEY_IS_PLAYING, snap.isPlaying)
                    .apply()
            }
            OscellionMusicWidgetProvider.updateAllWidgets(context)
        } catch (_: Throwable) {}
    }

    private fun loadArtworkForTrack(context: Context, track: DeviceAudioTrack) {
        artworkLoadJob?.cancel()
        artworkLoadJob = scope.launch {
            val loaded = extractTrackArtworkBitmap(context, track.uri, track.albumId)
            withContext(Dispatchers.Main) {
                if (_activeTrack.value?.id == track.id && loaded != null) {
                    updateSnapshot { copy(artwork = loaded) }
                    syncNotificationService(context)
                }
            }
        }
    }

    private fun extractTrackArtworkBitmap(context: Context, uri: Uri, albumId: Long): Bitmap? {
        // Attempt 1: MediaMetadataRetriever embedded art
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val embedded = retriever.embeddedPicture
            if (embedded != null && embedded.isNotEmpty()) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(embedded, 0, embedded.size, opts)
                val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / (sample * 2) >= 256) sample *= 2
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(embedded, 0, embedded.size, decodeOpts)?.let { return it }
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { retriever.release() }
        }

        // Attempt 2: MediaStore album art content URI
        if (albumId > 0L) {
            try {
                val albumUri = Uri.parse(String.format(Locale.US, "content://media/external/audio/albumart/%d", albumId))
                context.contentResolver.openInputStream(albumUri)?.use { stream ->
                    return BitmapFactory.decodeStream(stream)
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            while (isActive) {
                val player = sharedPlayer
                val track = _activeTrack.value
                if (player == null || track == null) break
                val posMs = player.currentPosition.coerceAtLeast(0L)
                if (isTrimLoopActive && (posMs >= trimLoopEndMs || player.playbackState == Player.STATE_ENDED)) {
                    player.seekTo(trimLoopStartMs)
                    player.play()
                }
                if (_snapshot.value.isPlaying) {
                    val prevPos = _snapshot.value.positionMs
                    updateSnapshot { copy(positionMs = posMs) }
                    // Refresh MediaSession position every ~1s smoothly without notification spam
                    if (abs(posMs - prevPos) >= 950L) {
                        OscellionMusicNotificationService.refreshSessionStateOnly()
                    }
                } else {
                    break
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private inline fun updateSnapshot(block: MusicPlaybackSnapshot.() -> MusicPlaybackSnapshot) {
        _snapshot.value = _snapshot.value.block()
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }
}
