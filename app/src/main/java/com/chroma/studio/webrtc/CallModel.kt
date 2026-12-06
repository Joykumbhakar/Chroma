package com.chroma.studio.webrtc

import androidx.annotation.Keep

@Keep
enum class CallState {
    IDLE,
    CALLING,
    RINGING,
    ACTIVE,
    ENDED
}

@Keep
enum class CallPresentationMode {
    FULL_SCREEN,
    POPUP_NOTIFICATION
}

/**
 * Pure deterministic router deciding whether an incoming call renders as the full-screen
 * Apple incoming call interface or a compact pop-up notification.
 *
 * - Device locked or screen not in use (!isAppForeground): FULL_SCREEN
 * - Screen in use & user running another app (!isAppForeground): POPUP_NOTIFICATION
 * - In app & user is on a Chat screen/tab: FULL_SCREEN
 * - In app & user is on other screens/tabs: POPUP_NOTIFICATION
 */
fun resolveIncomingCallPresentation(
    isAppForeground: Boolean,
    isScreenInteractive: Boolean,
    isDeviceLocked: Boolean,
    isOnChatScreen: Boolean
): CallPresentationMode {
    return if (!isAppForeground) {
        if (!isScreenInteractive || isDeviceLocked) {
            CallPresentationMode.FULL_SCREEN
        } else {
            CallPresentationMode.POPUP_NOTIFICATION
        }
    } else {
        if (isOnChatScreen) {
            CallPresentationMode.FULL_SCREEN
        } else {
            CallPresentationMode.POPUP_NOTIFICATION
        }
    }
}

/**
 * Returns true when an incoming call must be alerted via system notification / lock-screen activity
 * instead of relying solely on an in-app foreground overlay (including when the phone is locked,
 * transitioning to background, or when the user is inside an auxiliary Activity such as the Editor
 * where HomeActivity's call overlay host is not resumed).
 */
fun shouldDispatchSystemCallAlert(
    isAppForeground: Boolean,
    isScreenInteractive: Boolean,
    isDeviceLocked: Boolean,
    isHomeCallHostActive: Boolean = isAppForeground
): Boolean = !isAppForeground || !isScreenInteractive || isDeviceLocked || !isHomeCallHostActive

/**
 * Selects the freshest active incoming call (`calling` or `ringing`) within the valid signaling
 * time window, discarding stale historical call docs cleanly on the client.
 */
fun selectLatestFreshIncomingCall(
    calls: List<CallModel>,
    nowMs: Long,
    maxAgeMs: Long = 120_000L
): CallModel? {
    val cutoff = nowMs - maxAgeMs
    return calls
        .filter { c -> (c.status == "calling" || c.status == "ringing") && c.timestamp >= cutoff }
        .maxByOrNull { it.timestamp }
}

/** Result of verifying a ringing call document directly from Firestore. */
enum class RemoteCallFetchOutcome {
    ACTIVE,
    TERMINAL,
    NOT_FOUND,
    NETWORK_ERROR
}

/**
 * Prevents transient empty collection snapshots or network blips from cancelling an active
 * FCM push-delivered ringing call prematurely before server confirmation or timeout.
 */
fun shouldDismissRingingCall(
    outcome: RemoteCallFetchOutcome,
    ringAgeMs: Long,
    minPushGraceMs: Long = 12_000L,
    maxRingAgeMs: Long = 90_000L
): Boolean = when (outcome) {
    RemoteCallFetchOutcome.ACTIVE -> false
    RemoteCallFetchOutcome.TERMINAL -> true
    RemoteCallFetchOutcome.NOT_FOUND -> ringAgeMs >= minPushGraceMs
    RemoteCallFetchOutcome.NETWORK_ERROR -> ringAgeMs >= maxRingAgeMs
}

/**
 * Determines whether the system CallStyle notification should attach `fullScreenIntent`.
 * On Android 10+, OS automatically auto-launches the full-screen Activity when locked/asleep
 * and renders a high-priority heads-up pop-up banner when unlocked and outside the app.
 */
fun shouldAttachFullScreenIntent(
    isScreenInteractive: Boolean,
    isDeviceLocked: Boolean,
    canUseFullScreenIntent: Boolean
): Boolean = canUseFullScreenIntent

/**
 * Validates that an incoming call push is still within the active ringing window
 * before waking the lock screen or displaying a full-screen alert.
 */
fun isIncomingCallPushFresh(
    pushTimestampMs: Long,
    nowMs: Long,
    maxAgeMs: Long = 75_000L
): Boolean {
    if (pushTimestampMs <= 0L) return true
    return (nowMs - pushTimestampMs) <= maxAgeMs
}

@Keep
enum class CallConnectionQuality {
    CONNECTING,
    GOOD,
    RECONNECTING,
    POOR,
    DISCONNECTED
}

/** Formats call duration in MM:SS (or H:MM:SS if >= 1 hour). */
fun formatCallDuration(durationSec: Int): String {
    val safeSec = durationSec.coerceAtLeast(0)
    val hours = safeSec / 3600
    val minutes = (safeSec % 3600) / 60
    val seconds = safeSec % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

/** Formats human-readable live status subtitle for the call screen header. */
fun formatCallStatusText(
    callState: CallState,
    connectionQuality: CallConnectionQuality,
    durationSec: Int,
    isCaller: Boolean
): String = when (callState) {
    CallState.IDLE -> "Idle"
    CallState.CALLING -> if (isCaller) "Calling..." else "Connecting..."
    CallState.RINGING -> "Incoming call"
    CallState.ENDED -> "Call ended"
    CallState.ACTIVE -> when (connectionQuality) {
        CallConnectionQuality.RECONNECTING -> "Reconnecting..."
        CallConnectionQuality.CONNECTING -> if (durationSec > 0) formatCallDuration(durationSec) else "Connecting..."
        CallConnectionQuality.DISCONNECTED -> "Disconnected"
        CallConnectionQuality.GOOD,
        CallConnectionQuality.POOR -> formatCallDuration(durationSec)
    }
}

/** Resolves remote participant display name and avatar using the active call record with chat fallback. */
fun resolveRemotePeerInfo(
    activeCall: CallModel?,
    fallbackName: String,
    fallbackAvatar: String,
    currentUserId: String
): Pair<String, String> {
    if (activeCall == null) {
        return fallbackName.ifBlank { "Oscellion User" } to fallbackAvatar
    }
    val iAmCaller = currentUserId.isNotBlank() && activeCall.callerId == currentUserId
    val name = if (iAmCaller) activeCall.calleeName else activeCall.callerName
    val avatar = if (iAmCaller) activeCall.calleeAvatar else activeCall.callerAvatar
    return name.ifBlank { fallbackName }.ifBlank { "Oscellion User" } to avatar.ifBlank { fallbackAvatar }
}

/** Determines whether a Firestore call session snapshot should terminate the local active/ringing session. */
fun shouldEndCallFromSessionSnapshot(
    sessionStatus: String?,
    sessionExists: Boolean,
    callDocReady: Boolean
): Boolean {
    if (!sessionExists) return callDocReady
    return sessionStatus in setOf("ended", "rejected", "busy", "missed", "error")
}

@Keep
data class CallModel(
    val id: String = "",
    val roomId: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerAvatar: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val calleeAvatar: String = "",
    val type: String = "audio", // "audio" or "video"
    val status: String = "calling", // "calling", "ringing", "accepted", "rejected", "ended", "busy", "missed"
    val offer: Map<String, String>? = null,
    val answer: Map<String, String>? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    @get:com.google.firebase.firestore.Exclude
    val isVideo: Boolean get() = type.equals("video", ignoreCase = true)
}

@Keep
data class IceCandidateModel(
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val sdpCandidate: String = "",
    val serverUrl: String = ""
)
