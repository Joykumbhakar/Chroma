package com.chroma.studio.webrtc

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebRTCCallHelpersTest {

    @Test
    fun `formatCallDuration formats seconds minutes and hours`() {
        assertEquals("0:00", formatCallDuration(-4))
        assertEquals("0:09", formatCallDuration(9))
        assertEquals("1:05", formatCallDuration(65))
        assertEquals("1:02:03", formatCallDuration(3723))
    }

    @Test
    fun `formatCallStatusText reflects dialing connecting reconnecting and live duration`() {
        assertEquals("Calling...", formatCallStatusText(CallState.CALLING, CallConnectionQuality.CONNECTING, 0, isCaller = true))
        assertEquals("Connecting...", formatCallStatusText(CallState.CALLING, CallConnectionQuality.CONNECTING, 0, isCaller = false))
        assertEquals("Incoming call", formatCallStatusText(CallState.RINGING, CallConnectionQuality.CONNECTING, 0, isCaller = false))
        assertEquals("Connecting...", formatCallStatusText(CallState.ACTIVE, CallConnectionQuality.CONNECTING, 0, isCaller = false))
        assertEquals("0:12", formatCallStatusText(CallState.ACTIVE, CallConnectionQuality.GOOD, 12, isCaller = true))
        assertEquals("Reconnecting...", formatCallStatusText(CallState.ACTIVE, CallConnectionQuality.RECONNECTING, 12, isCaller = true))
        assertEquals("Call ended", formatCallStatusText(CallState.ENDED, CallConnectionQuality.DISCONNECTED, 12, isCaller = true))
    }

    @Test
    fun `resolveRemotePeerInfo picks opposite participant and falls back cleanly`() {
        val call = CallModel(
            id = "c1",
            callerId = "u_alice",
            callerName = "Alice",
            callerAvatar = "alice.jpg",
            calleeId = "u_bob",
            calleeName = "Bob",
            calleeAvatar = "bob.jpg"
        )

        assertEquals("Bob" to "bob.jpg", resolveRemotePeerInfo(call, "ChatName", "chat.jpg", "u_alice"))
        assertEquals("Alice" to "alice.jpg", resolveRemotePeerInfo(call, "ChatName", "chat.jpg", "u_bob"))
        assertEquals("ChatName" to "chat.jpg", resolveRemotePeerInfo(null, "ChatName", "chat.jpg", "u_alice"))
        assertEquals("Oscellion User" to "", resolveRemotePeerInfo(null, "", "", "u_alice"))
    }

    @Test
    fun `selectCommunicationAudioDeviceType prioritizes speaker or headsets over earpiece`() {
        val allDevices = listOf(
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        )

        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, selectCommunicationAudioDeviceType(allDevices, preferSpeaker = true))
        assertEquals(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, selectCommunicationAudioDeviceType(allDevices, preferSpeaker = false))
        assertEquals(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            selectCommunicationAudioDeviceType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, AudioDeviceInfo.TYPE_WIRED_HEADSET),
                preferSpeaker = false
            )
        )
        assertEquals(
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            selectCommunicationAudioDeviceType(listOf(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE), preferSpeaker = false)
        )
        assertNull(selectCommunicationAudioDeviceType(emptyList(), preferSpeaker = true))
    }

    @Test
    fun `resolveIncomingCallPresentation enforces full screen vs popup rules across all 4 states`() {
        // 1. App backgrounded & screen not in use (off or locked) -> FULL_SCREEN
        assertEquals(
            CallPresentationMode.FULL_SCREEN,
            resolveIncomingCallPresentation(
                isAppForeground = false,
                isScreenInteractive = false,
                isDeviceLocked = true,
                isOnChatScreen = false
            )
        )
        assertEquals(
            CallPresentationMode.FULL_SCREEN,
            resolveIncomingCallPresentation(
                isAppForeground = false,
                isScreenInteractive = true,
                isDeviceLocked = true,
                isOnChatScreen = false
            )
        )

        // 2. App backgrounded & screen in use (unlocked, user in another app) -> POPUP_NOTIFICATION
        assertEquals(
            CallPresentationMode.POPUP_NOTIFICATION,
            resolveIncomingCallPresentation(
                isAppForeground = false,
                isScreenInteractive = true,
                isDeviceLocked = false,
                isOnChatScreen = false
            )
        )

        // 3. App in foreground & user is on a Chat -> FULL_SCREEN
        assertEquals(
            CallPresentationMode.FULL_SCREEN,
            resolveIncomingCallPresentation(
                isAppForeground = true,
                isScreenInteractive = true,
                isDeviceLocked = false,
                isOnChatScreen = true
            )
        )

        // 4. App in foreground & user is on other screens/tabs -> POPUP_NOTIFICATION
        assertEquals(
            CallPresentationMode.POPUP_NOTIFICATION,
            resolveIncomingCallPresentation(
                isAppForeground = true,
                isScreenInteractive = true,
                isDeviceLocked = false,
                isOnChatScreen = false
            )
        )
    }

    @Test
    fun `shouldDispatchSystemCallAlert covers closed app, screen off, and locked device`() {
        // App closed / backgrounded -> always alert via system notification & lockscreen pipeline
        assertTrue(shouldDispatchSystemCallAlert(isAppForeground = false, isScreenInteractive = true, isDeviceLocked = false))
        assertTrue(shouldDispatchSystemCallAlert(isAppForeground = false, isScreenInteractive = false, isDeviceLocked = true))

        // Screen off or Keyguard locked even before ProcessLifecycleOwner reports background -> alert!
        assertTrue(shouldDispatchSystemCallAlert(isAppForeground = true, isScreenInteractive = false, isDeviceLocked = false))
        assertTrue(shouldDispatchSystemCallAlert(isAppForeground = true, isScreenInteractive = true, isDeviceLocked = true))

        // Unlocked foreground app user -> handled cleanly via in-app UI
        assertFalse(shouldDispatchSystemCallAlert(isAppForeground = true, isScreenInteractive = true, isDeviceLocked = false))
    }

    @Test
    fun `shouldAttachFullScreenIntent attaches fullScreenIntent whenever permitted`() {
        assertTrue(shouldAttachFullScreenIntent(isScreenInteractive = false, isDeviceLocked = true, canUseFullScreenIntent = true))
        assertTrue(shouldAttachFullScreenIntent(isScreenInteractive = true, isDeviceLocked = false, canUseFullScreenIntent = true))
        assertFalse(shouldAttachFullScreenIntent(isScreenInteractive = false, isDeviceLocked = true, canUseFullScreenIntent = false))
    }

    @Test
    fun `isIncomingCallPushFresh enforces max age window and handles missing timestamp`() {
        val now = 1_700_000_000_000L
        assertTrue(isIncomingCallPushFresh(pushTimestampMs = 0L, nowMs = now))
        assertTrue(isIncomingCallPushFresh(pushTimestampMs = now - 30_000L, nowMs = now))
        assertTrue(isIncomingCallPushFresh(pushTimestampMs = now - 75_000L, nowMs = now))
        assertFalse(isIncomingCallPushFresh(pushTimestampMs = now - 75_001L, nowMs = now))
    }

    @Test
    fun `shouldPromptFullScreenPermission gates on Android 14 notifications permission and cooldown`() {
        val now = 1_700_000_000_000L
        val oneDayMs = 24L * 60L * 60L * 1000L

        // Below Android 14 (API 33) -> never prompt
        assertFalse(CallPermissionHelper.shouldPromptFullScreenPermission(33, notificationsEnabled = true, canUseFullScreen = false, lastDismissedAtMs = 0L, nowMs = now))
        // Android 14+, notifications disabled or permission already granted -> do not prompt
        assertFalse(CallPermissionHelper.shouldPromptFullScreenPermission(34, notificationsEnabled = false, canUseFullScreen = false, lastDismissedAtMs = 0L, nowMs = now))
        assertFalse(CallPermissionHelper.shouldPromptFullScreenPermission(34, notificationsEnabled = true, canUseFullScreen = true, lastDismissedAtMs = 0L, nowMs = now))
        // Android 14+, notifications allowed, full-screen missing -> prompt when not recently dismissed
        assertTrue(CallPermissionHelper.shouldPromptFullScreenPermission(34, notificationsEnabled = true, canUseFullScreen = false, lastDismissedAtMs = 0L, nowMs = now))
        assertFalse(CallPermissionHelper.shouldPromptFullScreenPermission(34, notificationsEnabled = true, canUseFullScreen = false, lastDismissedAtMs = now - oneDayMs, nowMs = now))
        assertTrue(CallPermissionHelper.shouldPromptFullScreenPermission(34, notificationsEnabled = true, canUseFullScreen = false, lastDismissedAtMs = now - (8L * oneDayMs), nowMs = now))
    }

    @Test
    fun `reminder helpers and CallHistoryLogger format outputs cleanly`() {
        assertEquals(CallPermissionHelper.CALL_REMINDER_DELAY_1H_MS, CallPermissionHelper.resolveReminderDelayMs("In 1 hour"))
        assertEquals(CallPermissionHelper.CALL_REMINDER_DELAY_WHEN_LEAVE_MS, CallPermissionHelper.resolveReminderDelayMs("When I leave"))

        val (title, body) = CallPermissionHelper.buildReminderNotificationText("Alice", isVideo = true, option = "In 1 hour")
        assertEquals("Call back Alice", title)
        assertTrue(body.contains("Alice"))
        assertTrue(body.contains("video call"))

        assertEquals("Declined", CallHistoryLogger.formatDurationLabel(0, "rejected"))
        assertEquals("Missed", CallHistoryLogger.formatDurationLabel(0, "missed"))
        assertEquals("2m 5s", CallHistoryLogger.formatDurationLabel(125, "ended"))
        assertEquals("Video call ended • 2m 5s", CallHistoryLogger.formatSnippet("Video", "2m 5s", "ended"))
        assertEquals("Missed Audio call", CallHistoryLogger.formatSnippet("Audio", "Missed", "missed"))
    }

    @Test
    fun `CallAudioPreferences trim window clamping handles full track, bounds, and micro clips`() {
        // Full track -> 0 to 0 (native MediaPlayer looping)
        assertEquals(0L to 0L, CallAudioPreferences.resolveTrimWindowMs(30_000L, 0f, 30f))
        assertEquals(0L to 0L, CallAudioPreferences.resolveTrimWindowMs(30_000L, 0.1f, 29.8f))
        // Sub-1s window or invalid total -> fallback 0 to 0
        assertEquals(0L to 0L, CallAudioPreferences.resolveTrimWindowMs(0L, 5f, 15f))
        assertEquals(0L to 0L, CallAudioPreferences.resolveTrimWindowMs(30_000L, 10f, 10.4f))
        // Valid sub-clip -> clamped milliseconds
        assertEquals(12_000L to 27_000L, CallAudioPreferences.resolveTrimWindowMs(40_000L, 12f, 27f))
        assertEquals(0L to 10_000L, CallAudioPreferences.resolveTrimWindowMs(15_000L, -3f, 10f))
        // Oversized trim range covering whole track optimizes to 0 to 0 native loop
        assertEquals(0L to 0L, CallAudioPreferences.resolveTrimWindowMs(15_000L, -3f, 25f))
    }

    @Test
    fun `CallAudioPreferences CallerTune validation rejects local URIs and hydrates from UserProfile`() {
        assertTrue(CallAudioPreferences.isValidCallerTune("https://res.cloudinary.com/demo/video/upload/song.mp3", "Midnight"))
        assertTrue(CallAudioPreferences.isValidCallerTune("http://res.cloudinary.com/demo/video/upload/song.mp3", "Midnight"))
        assertFalse(CallAudioPreferences.isValidCallerTune("content://media/external/audio/media/42", "Local Track"))
        assertFalse(CallAudioPreferences.isValidCallerTune("file:///storage/emulated/0/Music/song.mp3", "Local Track"))
        assertFalse(CallAudioPreferences.isValidCallerTune("https://res.cloudinary.com/demo/song.mp3", ""))

        val profile = com.chroma.studio.model.UserProfile(
            uid = "u1",
            callertuneTrackId = "tr_1",
            callertuneTitle = "Neon Sky",
            callertuneArtist = "Aria",
            callertuneAudioUrl = "http://res.cloudinary.com/demo/song.mp3",
            callertuneStartSec = 18,
            callertuneDurationSec = 25
        )
        val ct = CallAudioPreferences.fromUserProfile(profile)
        assertEquals("tr_1", ct?.trackId)
        assertEquals("Neon Sky", ct?.title)
        assertEquals("https://res.cloudinary.com/demo/song.mp3", ct?.audioUrl)
        assertEquals(18, ct?.startSec)
        assertEquals(25, ct?.durationSec)

        assertEquals(
            "0:10 – 0:35",
            CallAudioPreferences.formatTrimRangeLabel(10f, 35f, 120f)
        )
        assertEquals(
            "Full track",
            CallAudioPreferences.formatTrimRangeLabel(0f, 0f, 0f)
        )
    }

    @Test
    fun `ChatNotificationBuilder missed call detection matches audio and video calls cleanly`() {
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("call", "Missed Audio call"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("call", "Missed Video call"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Missed Audio call"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Missed Video call"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Audio call • Missed"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Video call • Missed"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Missed call"))

        assertFalse(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("call", "Audio call ended • 2m 10s"))
        assertFalse(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Audio call • 2m 10s"))
        assertFalse(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", "Hey, I had a missed call earlier"))
        assertFalse(com.chroma.studio.ChatNotificationBuilder.isMissedCallMessage("text", ""))

        assertFalse(com.chroma.studio.ChatNotificationBuilder.isMissedVideoCallMessage("Missed Audio call"))
        assertTrue(com.chroma.studio.ChatNotificationBuilder.isMissedVideoCallMessage("Missed Video call"))
    }

    @Test
    fun `DataCompressionUtils compresses WebRTC SDP payloads and round-trips losslessly`() {
        val sampleSdp = buildString {
            appendLine("v=0")
            appendLine("o=- 4611731400430051336 2 IN IP4 127.0.0.1")
            appendLine("s=-")
            appendLine("t=0 0")
            appendLine("a=group:BUNDLE 0 1")
            repeat(8) { idx ->
                appendLine("a=rtpmap:${96 + idx} VP8/90000")
                appendLine("a=rtcp-fb:${96 + idx} nack pli")
                appendLine("a=fmtp:${96 + idx} x-google-start-bitrate=800")
            }
        }
        val compressed = com.chroma.studio.utils.DataCompressionUtils.compressText(sampleSdp)
        assertTrue(compressed.startsWith("gz:"))
        assertTrue(compressed.length < sampleSdp.length)
        assertEquals(sampleSdp.trim(), com.chroma.studio.utils.DataCompressionUtils.decompressText(compressed))
        // Legacy uncompressed SDP strings pass through unchanged
        assertEquals(sampleSdp, com.chroma.studio.utils.DataCompressionUtils.decompressText(sampleSdp))
    }

    @Test
    fun `shouldEndCallFromSessionSnapshot ignores missing doc before callDocReady and terminates on end statuses`() {
        // Callee answering from FCM push before Firestore snapshot resolves must not end prematurely
        assertFalse(shouldEndCallFromSessionSnapshot(sessionStatus = null, sessionExists = false, callDocReady = false))
        // Deleted doc after being observed terminates the session
        assertTrue(shouldEndCallFromSessionSnapshot(sessionStatus = null, sessionExists = false, callDocReady = true))
        // Active signaling statuses remain alive
        assertFalse(shouldEndCallFromSessionSnapshot(sessionStatus = "calling", sessionExists = true, callDocReady = true))
        assertFalse(shouldEndCallFromSessionSnapshot(sessionStatus = "ringing", sessionExists = true, callDocReady = true))
        assertFalse(shouldEndCallFromSessionSnapshot(sessionStatus = "accepted", sessionExists = true, callDocReady = true))
        // Terminal statuses end the session
        listOf("ended", "rejected", "busy", "missed", "error").forEach { terminal ->
            assertTrue(
                "Expected $terminal to end call",
                shouldEndCallFromSessionSnapshot(sessionStatus = terminal, sessionExists = true, callDocReady = true)
            )
        }
    }
}
