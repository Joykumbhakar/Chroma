package com.chroma.studio.webrtc

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat

/**
 * Foreground Service keeping active WebRTC audio/video calls, microphone, and camera capture
 * alive when the user answers from the lock screen without opening or unlocking the app.
 */
class ActiveCallService : Service() {

    companion object {
        private const val TAG = "ActiveCallService"
        private const val ONGOING_CHANNEL_ID = "active_calls_ongoing_v1"
        private const val SERVICE_NOTIF_ID = 94821

        private const val EXTRA_CALL_ID = "extra_service_call_id"
        private const val EXTRA_CALLER_NAME = "extra_service_caller_name"
        private const val EXTRA_CALLER_ID = "extra_service_caller_id"
        private const val EXTRA_ROOM_ID = "extra_service_room_id"
        private const val EXTRA_CALLER_AVATAR = "extra_service_caller_avatar"
        private const val EXTRA_IS_VIDEO = "extra_service_is_video"

        fun start(context: Context, call: CallModel) {
            if (call.id.isBlank()) return
            val app = context.applicationContext
            val hasMic = ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) return

            val intent = Intent(app, ActiveCallService::class.java).apply {
                putExtra(EXTRA_CALL_ID, call.id)
                putExtra(EXTRA_CALLER_NAME, call.callerName.ifBlank { call.calleeName })
                putExtra(EXTRA_CALLER_ID, call.callerId)
                putExtra(EXTRA_ROOM_ID, call.roomId)
                putExtra(EXTRA_CALLER_AVATAR, call.callerAvatar.ifBlank { call.calleeAvatar })
                putExtra(EXTRA_IS_VIDEO, call.isVideo)
            }
            try {
                ContextCompat.startForegroundService(app, intent)
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to start ActiveCallService: ${e.message}")
            }
        }

        fun stop(context: Context) {
            try {
                context.applicationContext.stopService(Intent(context.applicationContext, ActiveCallService::class.java))
            } catch (_: Throwable) {}
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val callId = intent?.getStringExtra(EXTRA_CALL_ID).orEmpty()
        val callerName = intent?.getStringExtra(EXTRA_CALLER_NAME).orEmpty().ifBlank { "Oscellion Call" }
        val callerId = intent?.getStringExtra(EXTRA_CALLER_ID).orEmpty()
        val roomId = intent?.getStringExtra(EXTRA_ROOM_ID).orEmpty()
        val callerAvatar = intent?.getStringExtra(EXTRA_CALLER_AVATAR).orEmpty()
        val isVideo = intent?.getBooleanExtra(EXTRA_IS_VIDEO, false) ?: false

        if (callId.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        ensureOngoingChannel()

        val call = CallModel(
            id = callId,
            roomId = roomId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            type = if (isVideo) "video" else "audio",
            status = "accepted"
        )
        val openCallIntent = IncomingCallNotificationManager.buildActivityIntent(
            context = this,
            call = call,
            autoAnswer = false
        )
        val openCallPi = PendingIntent.getActivity(
            this,
            SERVICE_NOTIF_ID + 1,
            openCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hangUpIntent = Intent(this, CallActionReceiver::class.java).apply {
            action = IncomingCallNotificationManager.ACTION_HANG_UP_CALL
            putExtra(IncomingCallNotificationManager.EXTRA_CALL_ID, callId)
            putExtra(IncomingCallNotificationManager.EXTRA_CALLER_ID, callerId)
        }
        val hangUpPi = PendingIntent.getBroadcast(
            this,
            SERVICE_NOTIF_ID + 2,
            hangUpIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val person = Person.Builder()
            .setName(callerName)
            .setImportant(true)
            .build()

        val smallIconRes = try {
            val resId = resources.getIdentifier("ic_oscellion_notification", "drawable", packageName)
            if (resId != 0) resId else applicationInfo.icon
        } catch (_: Exception) {
            applicationInfo.icon
        }

        val notification = NotificationCompat.Builder(this, ONGOING_CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setContentTitle(callerName)
            .setContentText(if (isVideo) "Ongoing video call" else "Ongoing audio call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .setUsesChronometer(true)
            .setContentIntent(openCallPi)
            .setStyle(
                NotificationCompat.CallStyle.forOngoingCall(person, hangUpPi)
                    .setIsVideo(isVideo)
            )
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var serviceTypes = 0
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    serviceTypes = serviceTypes or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                }
                if (isVideo && ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    serviceTypes = serviceTypes or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
                if (serviceTypes != 0) {
                    startForeground(SERVICE_NOTIF_ID, notification, serviceTypes)
                } else {
                    stopSelf()
                    return START_NOT_STICKY
                }
            } else {
                startForeground(SERVICE_NOTIF_ID, notification)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "startForeground failed: ${e.message}")
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun ensureOngoingChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(ONGOING_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            ONGOING_CHANNEL_ID,
            "Active Calls",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Active Oscellion audio and video call controls"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }
}
