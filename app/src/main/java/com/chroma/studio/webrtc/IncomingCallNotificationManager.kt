package com.chroma.studio.webrtc

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.util.LruCache
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.chroma.studio.ChatNotificationBuilder
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles system-level incoming call presentation when the app is not in foreground:
 * - Screen off / device locked -> Wakes screen + FullScreenIntent + launches IncomingCallActivity
 * - Screen unlocked & user running another app -> Compact heads-up CallStyle pop-up notification (no full-screen takeover)
 */
object IncomingCallNotificationManager {
    private const val TAG = "IncomingCallNotif"
    const val CALL_CHANNEL_ID = "incoming_calls_v2"
    const val CUSTOM_CALL_CHANNEL_ID = "incoming_calls_custom_v1"
    const val REMINDER_CHANNEL_ID = "call_reminders_v1"

    const val ACTION_DECLINE_CALL = "com.chroma.studio.action.CALL_DECLINE"
    const val ACTION_DISMISS_CALL = "com.chroma.studio.action.CALL_DISMISSED"
    const val ACTION_HANG_UP_CALL = "com.chroma.studio.action.CALL_HANG_UP"
    const val ACTION_CALL_REMINDER = "com.chroma.studio.action.CALL_REMINDER"

    const val EXTRA_CALL_ID = "extra_call_id"
    const val EXTRA_ROOM_ID = "extra_room_id"
    const val EXTRA_CALLER_ID = "extra_caller_id"
    const val EXTRA_CALLER_NAME = "extra_caller_name"
    const val EXTRA_CALLER_AVATAR = "extra_caller_avatar"
    const val EXTRA_CALLEE_ID = "extra_callee_id"
    const val EXTRA_CALL_TYPE = "extra_call_type"
    const val EXTRA_CALL_TIMESTAMP = "extra_call_timestamp"
    const val EXTRA_CALLER_HANDLE = "extra_caller_handle"
    const val EXTRA_CALLER_VERIFIED = "extra_caller_verified"
    const val EXTRA_AUTO_ANSWER = "extra_auto_answer"
    const val EXTRA_REMINDER_OPTION = "extra_reminder_option"

    private data class ActiveCallNotifMeta(
        val call: CallModel,
        val callerHandle: String,
        val isVerified: Boolean
    )

    private val avatarCache = LruCache<String, Bitmap>(16)
    private val activeCallMeta = ConcurrentHashMap<String, ActiveCallNotifMeta>()
    private val silencedCallIds = Collections.synchronizedSet(HashSet<String>())
    private val customChannelCallIds = Collections.synchronizedSet(HashSet<String>())

    fun isNotificationActiveForCall(callId: String): Boolean =
        callId.isNotBlank() && activeCallMeta.containsKey(callId)

    fun isSystemNotificationPlayingAudioForCall(callId: String): Boolean =
        isNotificationActiveForCall(callId) && !customChannelCallIds.contains(callId)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        if (nm.getNotificationChannel(CALL_CHANNEL_ID) == null) {
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val channel = NotificationChannel(
                CALL_CHANNEL_ID,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming Oscellion audio and video calls"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 750, 950, 750)
                enableLights(true)
                lightColor = Color.parseColor("#34C759")
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                if (ringtoneUri != null) {
                    setSound(
                        ringtoneUri,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            }
            nm.createNotificationChannel(channel)
        }

        // Silent channel (vibration handled coherently) so custom in-app local ringtones play without OS default collision
        if (nm.getNotificationChannel(CUSTOM_CALL_CHANNEL_ID) == null) {
            val customChannel = NotificationChannel(
                CUSTOM_CALL_CHANNEL_ID,
                "Incoming Calls (Custom Ringtone)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming Oscellion calls using your selected custom app ringtone"
                enableVibration(false)
                enableLights(true)
                lightColor = Color.parseColor("#34C759")
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                setSound(null, null)
            }
            nm.createNotificationChannel(customChannel)
        }
    }

    fun notificationIdForCall(callId: String): Int {
        return ("incoming_call:" + callId).hashCode()
    }

    @SuppressLint("MissingPermission")
    fun showIncomingCallNotification(
        context: Context,
        call: CallModel,
        callerHandle: String = "",
        isVerified: Boolean = false
    ) {
        if (call.id.isBlank()) return
        val app = context.applicationContext
        ensureChannel(app)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "POST_NOTIFICATIONS missing; cannot show incoming call notification")
            return
        }
        val nmCompat = NotificationManagerCompat.from(app)
        if (!nmCompat.areNotificationsEnabled()) return

        activeCallMeta[call.id] = ActiveCallNotifMeta(call, callerHandle, isVerified)
        val callerName = call.callerName.ifBlank { "Oscellion User" }
        val cachedOrInitialAvatar = if (call.callerAvatar.startsWith("http")) {
            avatarCache.get(call.callerAvatar)
        } else {
            null
        } ?: initialAvatar(callerName, 192)

        postCallNotificationInternal(
            app = app,
            call = call,
            callerHandle = callerHandle,
            isVerified = isVerified,
            avatar = cachedOrInitialAvatar,
            silentUpdate = call.id in silencedCallIds,
            triggerScreenLaunch = true
        )

        // Hydrate caller photo off-thread without silencing an active OS default ringtone
        if (call.callerAvatar.startsWith("http") && avatarCache.get(call.callerAvatar) == null) {
            CoroutineScope(Dispatchers.IO).launch {
                val downloaded = loadCircularAvatar(call.callerAvatar, callerName)
                val meta = activeCallMeta[call.id] ?: return@launch
                val isCurrentlySilenced = call.id in silencedCallIds
                postCallNotificationInternal(
                    app = app,
                    call = meta.call,
                    callerHandle = meta.callerHandle,
                    isVerified = meta.isVerified,
                    avatar = downloaded,
                    silentUpdate = isCurrentlySilenced,
                    onlyAlertOnce = true,
                    triggerScreenLaunch = false
                )
            }
        }
    }

    /** Mutes notification sound/vibration (e.g. hardware volume button) while keeping the call alert active. */
    @SuppressLint("MissingPermission")
    fun silenceIncomingCallNotification(context: Context, callId: String) {
        if (callId.isBlank()) return
        CallRingtoneController.silence(callId)
        silencedCallIds.add(callId)
        val meta = activeCallMeta[callId] ?: return
        val app = context.applicationContext
        val callerName = meta.call.callerName.ifBlank { "Oscellion User" }
        val avatar = avatarCache.get(meta.call.callerAvatar) ?: initialAvatar(callerName, 192)
        postCallNotificationInternal(
            app = app,
            call = meta.call,
            callerHandle = meta.callerHandle,
            isVerified = meta.isVerified,
            avatar = avatar,
            silentUpdate = true,
            onlyAlertOnce = true,
            triggerScreenLaunch = false
        )
    }

    @SuppressLint("MissingPermission")
    @Synchronized
    private fun postCallNotificationInternal(
        app: Context,
        call: CallModel,
        callerHandle: String,
        isVerified: Boolean,
        avatar: Bitmap,
        silentUpdate: Boolean,
        triggerScreenLaunch: Boolean,
        onlyAlertOnce: Boolean = silentUpdate
    ) {
        if (!activeCallMeta.containsKey(call.id)) return
        val nm = NotificationManagerCompat.from(app)
        if (!nm.areNotificationsEnabled()) return

        val powerManager = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isScreenInteractive = powerManager?.isInteractive ?: true
        val isDeviceLocked = keyguardManager?.isKeyguardLocked ?: false

        val mode = resolveIncomingCallPresentation(
            isAppForeground = false,
            isScreenInteractive = isScreenInteractive,
            isDeviceLocked = isDeviceLocked,
            isOnChatScreen = false
        )

        val callerName = call.callerName.ifBlank { "Oscellion User" }
        val callLabel = if (call.isVideo) "FaceTime Video" else "Oscellion Audio"

        val fullScreenIntent = buildActivityIntent(app, call, callerHandle, isVerified, autoAnswer = false)
        val answerIntent = buildActivityIntent(app, call, callerHandle, isVerified, autoAnswer = true)

        val notifId = notificationIdForCall(call.id)
        val fullScreenPi = PendingIntent.getActivity(
            app,
            notifId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val answerPi = PendingIntent.getActivity(
            app,
            notifId + 1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val declineIntent = Intent(app, CallActionReceiver::class.java).apply {
            action = ACTION_DECLINE_CALL
            putExtra(EXTRA_CALL_ID, call.id)
            putExtra(EXTRA_ROOM_ID, call.roomId)
            putExtra(EXTRA_CALLER_ID, call.callerId)
        }
        val declinePi = PendingIntent.getBroadcast(
            app,
            notifId + 2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissIntent = Intent(app, CallActionReceiver::class.java).apply {
            action = ACTION_DISMISS_CALL
            putExtra(EXTRA_CALL_ID, call.id)
        }
        val dismissPi = PendingIntent.getBroadcast(
            app,
            notifId + 3,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callerPerson = Person.Builder()
            .setName(callerName)
            .setImportant(true)
            .setIcon(IconCompat.createWithBitmap(avatar))
            .build()

        val smallIconRes = try {
            val resId = app.resources.getIdentifier("ic_oscellion_notification", "drawable", app.packageName)
            if (resId != 0) resId else app.applicationInfo.icon
        } catch (_: Exception) {
            app.applicationInfo.icon
        }

        val useCustomRingtone = CallAudioPreferences.hasValidCustomRingtone(app)
        val channelId = if (useCustomRingtone) CUSTOM_CALL_CHANNEL_ID else CALL_CHANNEL_ID
        if (useCustomRingtone) {
            customChannelCallIds.add(call.id)
        } else {
            customChannelCallIds.remove(call.id)
        }

        val canFullScreen = CallPermissionHelper.canUseFullScreenIntent(app)
        val attachFullScreen = shouldAttachFullScreenIntent(
            isScreenInteractive = isScreenInteractive,
            isDeviceLocked = isDeviceLocked,
            canUseFullScreenIntent = canFullScreen
        )

        val builder = NotificationCompat.Builder(app, channelId)
            .setSmallIcon(smallIconRes)
            .setColor(Color.parseColor("#34C759"))
            .setContentTitle(callerName)
            .setContentText("Incoming $callLabel")
            .setLargeIcon(avatar)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setSilent(silentUpdate)
            .setTimeoutAfter(48_000L)
            .setContentIntent(fullScreenPi)
            .setDeleteIntent(dismissPi)
            .addPerson(callerPerson)

        // CallStyle from a non-FGS context on Android 12+ requires a fullScreenIntent;
        // if fullScreenIntent is suppressed, fall back cleanly to heads-up Answer/Decline actions.
        if (attachFullScreen) {
            builder
                .setStyle(
                    NotificationCompat.CallStyle.forIncomingCall(callerPerson, declinePi, answerPi)
                        .setIsVideo(call.isVideo)
                )
                .setFullScreenIntent(fullScreenPi, true)
        } else {
            builder
                .setStyle(NotificationCompat.BigTextStyle().bigText("Incoming $callLabel from $callerName"))
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePi)
                .addAction(android.R.drawable.ic_menu_call, "Answer", answerPi)
        }

        if (triggerScreenLaunch && mode == CallPresentationMode.FULL_SCREEN) {
            ChatNotificationBuilder.wakeUpScreen(app)
        }
        if (triggerScreenLaunch && useCustomRingtone && !silentUpdate) {
            CallRingtoneController.start(app, call.id, playAudio = true, vibrate = true)
        }

        if (!activeCallMeta.containsKey(call.id)) return

        val notification = builder.build()
        if (!silentUpdate && !useCustomRingtone) {
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
        }
        try {
            nm.notify(notifId, notification)
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to post incoming call notification: ${e.message}")
        }

        if (triggerScreenLaunch && mode == CallPresentationMode.FULL_SCREEN && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            try {
                app.startActivity(fullScreenIntent)
            } catch (e: Throwable) {
                Log.w(TAG, "Direct startActivity skipped (relying on fullScreenIntent): ${e.message}")
            }
        }
    }

    fun scheduleCallReminder(context: Context, call: CallModel, option: String) {
        val app = context.applicationContext
        val delayMs = CallPermissionHelper.resolveReminderDelayMs(option)
        val triggerAtMs = System.currentTimeMillis() + delayMs
        val reqCode = ("call_reminder:" + call.id + ":" + option).hashCode()
        val intent = Intent(app, CallActionReceiver::class.java).apply {
            action = ACTION_CALL_REMINDER
            putExtra(EXTRA_CALL_ID, call.id)
            putExtra(EXTRA_ROOM_ID, call.roomId)
            putExtra(EXTRA_CALLER_ID, call.callerId)
            putExtra(EXTRA_CALLER_NAME, call.callerName)
            putExtra(EXTRA_CALLER_AVATAR, call.callerAvatar)
            putExtra(EXTRA_CALL_TYPE, call.type)
            putExtra(EXTRA_REMINDER_OPTION, option)
        }
        val pi = PendingIntent.getBroadcast(
            app,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to schedule call reminder: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun showCallReminderNotification(
        context: Context,
        callId: String,
        roomId: String,
        callerId: String,
        callerName: String,
        isVideo: Boolean,
        option: String
    ) {
        val app = context.applicationContext
        if (!CallPermissionHelper.areCallNotificationsAllowed(app)) return
        ensureReminderChannel(app)

        val (title, body) = CallPermissionHelper.buildReminderNotificationText(
            callerName = callerName,
            isVideo = isVideo,
            option = option
        )
        val launch = (app.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: Intent().setClassName(app, "com.chroma.studio.HomeActivity")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (roomId.isNotBlank()) {
                putExtra("room_id", roomId)
                putExtra(ChatNotificationBuilder.EXTRA_ROOM_ID, roomId)
            }
            if (callerId.isNotBlank()) {
                putExtra("sender_id", callerId)
                putExtra(ChatNotificationBuilder.EXTRA_SENDER_ID, callerId)
            }
            putExtra("from_notification", true)
        }
        val callBackIntent = Intent(launch).apply {
            putExtra(ChatNotificationBuilder.EXTRA_CALL_BACK, true)
            putExtra(ChatNotificationBuilder.EXTRA_CALL_IS_VIDEO, isVideo)
        }
        val notifId = ("call_reminder_notif:" + callId.ifBlank { callerId }).hashCode()
        val contentPi = PendingIntent.getActivity(
            app,
            notifId,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val callBackPi = PendingIntent.getActivity(
            app,
            notifId + 1,
            callBackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val smallIconRes = try {
            val resId = app.resources.getIdentifier("ic_oscellion_notification", "drawable", app.packageName)
            if (resId != 0) resId else app.applicationInfo.icon
        } catch (_: Exception) {
            app.applicationInfo.icon
        }
        val notification = NotificationCompat.Builder(app, REMINDER_CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setColor(Color.parseColor("#0A84FF"))
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .addAction(
                NotificationCompat.Action.Builder(android.R.drawable.ic_menu_call, "Call Back", callBackPi)
                    .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_CALL)
                    .setShowsUserInterface(true)
                    .build()
            )
            .addAction(
                NotificationCompat.Action.Builder(android.R.drawable.ic_menu_send, "Open Chat", contentPi)
                    .setShowsUserInterface(true)
                    .build()
            )
            .build()
        NotificationManagerCompat.from(app).notify(notifId, notification)
    }

    private fun ensureReminderChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(REMINDER_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "Call Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled reminders to return missed or declined calls"
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    @Synchronized
    fun cancelIncomingCallNotification(
        context: Context,
        callId: String,
        dismissActivity: Boolean = true
    ) {
        if (callId.isBlank()) return
        val app = context.applicationContext
        activeCallMeta.remove(callId)
        silencedCallIds.remove(callId)
        customChannelCallIds.remove(callId)
        CallRingtoneController.stop(callId)
        try {
            NotificationManagerCompat.from(app).cancel(notificationIdForCall(callId))
        } catch (_: Throwable) {}
        if (dismissActivity) {
            IncomingCallActivity.dismissIfShowing(callId)
        }
    }

    fun buildActivityIntent(
        context: Context,
        call: CallModel,
        callerHandle: String = "",
        isVerified: Boolean = false,
        autoAnswer: Boolean = false
    ): Intent {
        return Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CALL_ID, call.id)
            putExtra(EXTRA_ROOM_ID, call.roomId)
            putExtra(EXTRA_CALLER_ID, call.callerId)
            putExtra(EXTRA_CALLER_NAME, call.callerName)
            putExtra(EXTRA_CALLER_AVATAR, call.callerAvatar)
            putExtra(EXTRA_CALLEE_ID, call.calleeId)
            putExtra(EXTRA_CALL_TYPE, call.type)
            putExtra(EXTRA_CALL_TIMESTAMP, call.timestamp)
            putExtra(EXTRA_CALLER_HANDLE, callerHandle)
            putExtra(EXTRA_CALLER_VERIFIED, isVerified)
            putExtra(EXTRA_AUTO_ANSWER, autoAnswer)
        }
    }

    private fun loadCircularAvatar(url: String, name: String): Bitmap {
        val size = 192
        if (url.startsWith("http")) {
            avatarCache.get(url)?.let { return it }
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 3500
                conn.readTimeout = 3500
                val rawBytes = conn.inputStream.use { it.readBytes() }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                var sample = 1
                while ((bounds.outWidth / (sample * 2)) >= size && (bounds.outHeight / (sample * 2)) >= size) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                    val circle = toCircle(bmp, size)
                    bmp.recycle()
                    avatarCache.put(url, circle)
                    return circle
                }
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
        }
        return initialAvatar(name, size)
    }

    private fun toCircle(src: Bitmap, size: Int): Bitmap {
        val minDim = minOf(src.width, src.height)
        if (minDim <= 0) return src
        val square = Bitmap.createBitmap(src, (src.width - minDim) / 2, (src.height - minDim) / 2, minDim, minDim)
        val scaled = Bitmap.createScaledBitmap(square, size, size, true)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(out).drawCircle(size / 2f, size / 2f, size / 2f, paint)
        return out
    }

    private fun initialAvatar(name: String, size: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawCircle(
            size / 2f,
            size / 2f,
            size / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A84FF") }
        )
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.44f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "O"
        c.drawText(initial, size / 2f, size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
        return out
    }
}
