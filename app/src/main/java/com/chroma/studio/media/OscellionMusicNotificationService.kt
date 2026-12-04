@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.chroma.studio.media

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import com.chroma.studio.HomeActivity
import com.chroma.studio.R
import com.chroma.studio.widget.OscellionQuickActionsWidgetProvider

/**
 * Foreground MediaPlayback Service rendering an interactive Android Notification Music Player
 * (`Notification.MediaStyle` + `MediaSession`) synced with lock screen controls, notification shade
 * scrubbing, Quick Settings media player, and headphone/Bluetooth disconnect handling.
 */
class OscellionMusicNotificationService : Service() {

    private var mediaSession: MediaSession? = null
    private var noisyReceiverRegistered = false
    private var fallbackArtworkBitmap: Bitmap? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                OscellionMusicPlaybackCoordinator.pausePlayback(context)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        activeServiceInstance = this
        ensureMusicChannel()

        val session = MediaSession(this, "OscellionMusicSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    OscellionMusicPlaybackCoordinator.togglePlayPause(this@OscellionMusicNotificationService)
                }

                override fun onPause() {
                    OscellionMusicPlaybackCoordinator.pausePlayback(this@OscellionMusicNotificationService)
                }

                override fun onSkipToNext() {
                    OscellionMusicPlaybackCoordinator.skipNext(this@OscellionMusicNotificationService)
                }

                override fun onSkipToPrevious() {
                    OscellionMusicPlaybackCoordinator.skipPrevious(this@OscellionMusicNotificationService)
                }

                override fun onSeekTo(pos: Long) {
                    OscellionMusicPlaybackCoordinator.seekTo(pos)
                }

                override fun onStop() {
                    OscellionMusicPlaybackCoordinator.stopAndDismiss(this@OscellionMusicNotificationService)
                }
            })
            isActive = true
        }
        mediaSession = session

        if (!noisyReceiverRegistered) {
            try {
                registerReceiver(noisyReceiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
                noisyReceiverRegistered = true
            } catch (_: Throwable) {}
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureMusicChannel()
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> {
                OscellionMusicPlaybackCoordinator.togglePlayPause(this)
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                OscellionMusicPlaybackCoordinator.skipNext(this)
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                OscellionMusicPlaybackCoordinator.skipPrevious(this)
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                stopAndRemoveNotification()
                return START_NOT_STICKY
            }
            else -> {
                val snap = OscellionMusicPlaybackCoordinator.snapshot.value
                val hasTrack = OscellionMusicPlaybackCoordinator.hasActiveTrack()
                if (!MusicNotificationLogic.shouldDisplayNotification(hasTrack, snap.isDismissed)) {
                    stopAndRemoveNotification()
                    return START_NOT_STICKY
                }
                publishMediaSessionAndNotification(snap)
                return START_NOT_STICKY
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val snap = OscellionMusicPlaybackCoordinator.snapshot.value
        if (!snap.isPlaying) {
            OscellionMusicPlaybackCoordinator.stopAndDismiss(this)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        activeServiceInstance = null
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyReceiverRegistered = false
        }
        mediaSession?.let {
            runCatching {
                it.isActive = false
                it.release()
            }
        }
        mediaSession = null
        fallbackArtworkBitmap = null
        super.onDestroy()
    }

    internal fun updateSessionPlaybackStateOnly(snap: MusicPlaybackSnapshot) {
        val session = mediaSession ?: return
        val hasTrack = OscellionMusicPlaybackCoordinator.hasActiveTrack()
        val transport = MusicNotificationLogic.resolveTransportState(hasTrack, snap.isBuffering, snap.isPlaying)
        val commands = MusicNotificationLogic.resolveCommandSet(
            hasTrack = hasTrack,
            isPlaying = snap.isPlaying,
            hasQueue = snap.hasQueue,
            durationMs = snap.durationMs
        )
        val stateCode = when (transport) {
            MediaTransportState.PLAYING -> PlaybackState.STATE_PLAYING
            MediaTransportState.BUFFERING -> PlaybackState.STATE_BUFFERING
            MediaTransportState.PAUSED -> PlaybackState.STATE_PAUSED
            MediaTransportState.STOPPED -> PlaybackState.STATE_STOPPED
        }
        var actions = 0L
        if (commands.canPlay) actions = actions or PlaybackState.ACTION_PLAY
        if (commands.canPause) actions = actions or PlaybackState.ACTION_PAUSE
        if (commands.canPlay || commands.canPause) actions = actions or PlaybackState.ACTION_PLAY_PAUSE
        if (commands.canSeek) actions = actions or PlaybackState.ACTION_SEEK_TO
        if (commands.canSkipPrevious) actions = actions or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        if (commands.canSkipNext) actions = actions or PlaybackState.ACTION_SKIP_TO_NEXT
        if (commands.canStop) actions = actions or PlaybackState.ACTION_STOP

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(stateCode, snap.positionMs.coerceAtLeast(0L), if (snap.isPlaying) snap.speed else 0f)
                .build()
        )
    }

    @SuppressLint("MissingPermission")
    private fun publishMediaSessionAndNotification(snap: MusicPlaybackSnapshot) {
        val session = mediaSession ?: return
        val artworkBitmap = snap.artwork ?: getOrCreateFallbackArtwork()

        val subtitle = MusicNotificationLogic.buildNotificationSubtitle(snap.artist, snap.formatBadge)
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snap.title.ifBlank { "Oscellion Music" })
            .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, snap.album.ifBlank { "Oscellion Studio" })
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snap.durationMs.coerceAtLeast(0L))
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artworkBitmap)
            .putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, artworkBitmap)
            .build()
        session.setMetadata(metadata)
        updateSessionPlaybackStateOnly(snap)

        val openPlayerIntent = Intent(this, HomeActivity::class.java).apply {
            putExtra(
                OscellionQuickActionsWidgetProvider.EXTRA_WIDGET_ACTION,
                OscellionQuickActionsWidgetProvider.ACTION_MUSIC_PLAYER
            )
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_PLAYER,
            openPlayerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_widget_prev),
            "Previous",
            buildServicePendingIntent(ACTION_PREV, REQ_PREV)
        ).build()

        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(
                this,
                if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            ),
            if (snap.isPlaying) "Pause" else "Play",
            buildServicePendingIntent(ACTION_PLAY_PAUSE, REQ_PLAY_PAUSE)
        ).build()

        val nextAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_widget_next),
            "Next",
            buildServicePendingIntent(ACTION_NEXT, REQ_NEXT)
        ).build()

        val closeAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_media_stop_close),
            "Close",
            buildServicePendingIntent(ACTION_STOP, REQ_STOP)
        ).build()

        val smallIconRes = try {
            val id = resources.getIdentifier("ic_oscellion_notification", "drawable", packageName)
            if (id != 0) id else applicationInfo.icon
        } catch (_: Exception) {
            applicationInfo.icon
        }

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setLargeIcon(artworkBitmap)
            .setContentTitle(snap.title.ifBlank { "Oscellion Music" })
            .setContentText(subtitle)
            .setSubText("Oscellion Music")
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(buildServicePendingIntent(ACTION_STOP, REQ_DELETE))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(closeAction)
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()

        val hasNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            if (!snap.isPlaying) {
                // Keep notification visible in shade while paused so Play/Resume works seamlessly
                stopForeground(STOP_FOREGROUND_DETACH)
                if (hasNotifPermission) {
                    getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed starting foreground/notifying media player: ${t.message}")
            if (hasNotifPermission) {
                runCatching {
                    getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
                }
            }
        }
    }

    private fun stopAndRemoveNotification() {
        mediaSession?.let { session ->
            runCatching {
                session.setPlaybackState(
                    PlaybackState.Builder()
                        .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                        .build()
                )
            }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
        stopSelf()
    }

    private fun buildServicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, OscellionMusicNotificationService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureMusicChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Music Player",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Media playback controls in notification shade & lock screen"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    private fun getOrCreateFallbackArtwork(): Bitmap {
        fallbackArtworkBitmap?.let { return it }
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(Color.parseColor("#1D1B2A"), Color.parseColor("#FA2D48"), Color.parseColor("#14121C")),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 36f, 36f, bgPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.argb(90, 255, 255, 255)
        }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.28f, ringPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.08f, dotPaint)

        fallbackArtworkBitmap = bmp
        return bmp
    }

    companion object {
        private const val TAG = "OscellionMusicNotifSvc"
        const val CHANNEL_ID = "oscellion_music_playback_v1"
        const val NOTIFICATION_ID = 0x7613

        const val ACTION_SYNC = "com.chroma.studio.media.ACTION_SYNC"
        const val ACTION_PLAY_PAUSE = "com.chroma.studio.media.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.chroma.studio.media.ACTION_NEXT"
        const val ACTION_PREV = "com.chroma.studio.media.ACTION_PREV"
        const val ACTION_STOP = "com.chroma.studio.media.ACTION_STOP"

        private const val REQ_OPEN_PLAYER = 7601
        private const val REQ_PREV = 7602
        private const val REQ_PLAY_PAUSE = 7603
        private const val REQ_NEXT = 7604
        private const val REQ_STOP = 7605
        private const val REQ_DELETE = 7606

        @Volatile
        private var activeServiceInstance: OscellionMusicNotificationService? = null

        fun refreshSessionStateOnly() {
            activeServiceInstance?.updateSessionPlaybackStateOnly(
                OscellionMusicPlaybackCoordinator.snapshot.value
            )
        }
    }
}
