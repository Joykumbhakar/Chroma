package com.chroma.studio.webrtc

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Pure policy & Android permission helpers for lock-screen full-screen incoming calls
 * (including Android 14+ `USE_FULL_SCREEN_INTENT` runtime approval and reminder scheduling).
 */
object CallPermissionHelper {

    private const val PREFS_NAME = "oscellion_notif_prefs"
    private const val KEY_FULL_SCREEN_PROMPT_DISMISSED_AT = "full_screen_call_prompt_dismissed_at"
    private const val PROMPT_COOLDOWN_MS = 7L * 24L * 60L * 60L * 1000L

    const val CALL_REMINDER_DELAY_1H_MS = 60L * 60L * 1000L
    const val CALL_REMINDER_DELAY_WHEN_LEAVE_MS = 20L * 60L * 1000L

    /**
     * Returns true when this app is allowed to show a full-screen incoming call Activity over the lock screen.
     * On Android 14+ (API 34+), non-dialer apps can have full-screen intent revoked by the user or OS.
     */
    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        return try {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.canUseFullScreenIntent() ?: NotificationManagerCompat.from(context).canUseFullScreenIntent()
        } catch (_: Throwable) {
            try {
                NotificationManagerCompat.from(context).canUseFullScreenIntent()
            } catch (_: Throwable) {
                true
            }
        }
    }

    /**
     * Pure deterministic check determining whether to nudge the user to grant Full-Screen Intent
     * permission for WhatsApp-style lock-screen incoming calls.
     */
    fun shouldPromptFullScreenPermission(
        sdkInt: Int,
        notificationsEnabled: Boolean,
        canUseFullScreen: Boolean,
        lastDismissedAtMs: Long,
        nowMs: Long
    ): Boolean {
        if (sdkInt < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        if (!notificationsEnabled || canUseFullScreen) return false
        if (lastDismissedAtMs > 0L && (nowMs - lastDismissedAtMs) in 0 until PROMPT_COOLDOWN_MS) {
            return false
        }
        return true
    }

    fun shouldShowFullScreenCallPermissionBanner(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val notificationsOk = areCallNotificationsAllowed(context)
        val canFullScreen = canUseFullScreenIntent(context)
        val dismissedAt = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_FULL_SCREEN_PROMPT_DISMISSED_AT, 0L)
        return shouldPromptFullScreenPermission(
            sdkInt = Build.VERSION.SDK_INT,
            notificationsEnabled = notificationsOk,
            canUseFullScreen = canFullScreen,
            lastDismissedAtMs = dismissedAt,
            nowMs = nowMs
        )
    }

    fun dismissFullScreenCallPermissionBanner(context: Context, nowMs: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_FULL_SCREEN_PROMPT_DISMISSED_AT, nowMs)
            .apply()
    }

    fun areCallNotificationsAllowed(context: Context): Boolean {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return try {
            NotificationManagerCompat.from(app).areNotificationsEnabled()
        } catch (_: Throwable) {
            true
        }
    }

    /**
     * Builds the system Settings intent to grant Full-Screen Intent permission on Android 14+,
     * falling back safely to app notification settings on older OS versions.
     */
    fun createFullScreenIntentSettingsIntent(context: Context): Intent {
        val packageUri = Uri.fromParts("package", context.packageName, null)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = packageUri
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, IncomingCallNotificationManager.CALL_CHANNEL_ID)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = packageUri
            }
        }
    }

    fun openFullScreenIntentSettings(context: Context): Boolean {
        val primary = createFullScreenIntentSettingsIntent(context)
        if (context !is android.app.Activity) {
            primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(primary)
            true
        } catch (_: Throwable) {
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallback)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun resolveReminderDelayMs(option: String): Long {
        return when {
            option.contains("hour", ignoreCase = true) -> CALL_REMINDER_DELAY_1H_MS
            else -> CALL_REMINDER_DELAY_WHEN_LEAVE_MS
        }
    }

    fun buildReminderNotificationText(
        callerName: String,
        isVideo: Boolean,
        option: String
    ): Pair<String, String> {
        val safeCaller = callerName.ifBlank { "Oscellion User" }
        val kind = if (isVideo) "video call" else "audio call"
        val title = "Call back $safeCaller"
        val body = if (option.isNotBlank()) {
            "Reminder ($option): Return $safeCaller's $kind"
        } else {
            "Return $safeCaller's $kind"
        }
        return title to body
    }
}
