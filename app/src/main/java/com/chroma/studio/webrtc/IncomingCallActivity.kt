package com.chroma.studio.webrtc

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.chroma.studio.data.OfflineDataCacheManager
import com.chroma.studio.ui.components.setupUnifiedEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference

/**
 * Full-screen Apple Incoming & Active Call Activity used when:
 * - Device is locked / screen was off and an incoming call wakes the phone
 * - User taps the incoming call heads-up notification (or its Answer button) while in another app
 */
class IncomingCallActivity : ComponentActivity() {

    companion object {
        @Volatile
        private var currentRef: WeakReference<IncomingCallActivity>? = null

        @Volatile
        private var currentCallId: String? = null

        fun isShowingForCall(callId: String?): Boolean {
            if (callId.isNullOrBlank()) return false
            val act = currentRef?.get() ?: return false
            return currentCallId == callId && !act.isFinishing && !act.isDestroyed
        }

        fun dismissIfShowing(callId: String) {
            if (callId.isBlank()) return
            val act = currentRef?.get() ?: return
            if (currentCallId == callId && !act.isFinishing && !act.isDestroyed) {
                act.runOnUiThread {
                    if (!act.isFinishing && !act.isDestroyed) {
                        act.closeCallActivity()
                    }
                }
            }
        }
    }

    private var activeCallState by mutableStateOf<CallModel?>(null)
    private var callerHandleState by mutableStateOf("")
    private var callerVerifiedState by mutableStateOf(false)
    private var autoAnswerState by mutableStateOf(false)
    private var isDeviceLockedState by mutableStateOf(false)
    private var conferenceCandidatesState by mutableStateOf<List<String>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureLockScreenWindow()
        refreshKeyguardState()
        setupUnifiedEdgeToEdge(isDark = true, alwaysDarkBars = true)

        readIntentExtras(intent)
        val initialCall = activeCallState
        if (initialCall == null) {
            finish()
            return
        }

        currentRef = WeakReference(this)
        currentCallId = initialCall.id

        val callManager = CallManager.getInstance(applicationContext)
        callManager.presentIncomingCallFromPush(initialCall)

        setContent {
            val call = activeCallState
            if (call == null) {
                LaunchedEffect(Unit) { finish() }
                return@setContent
            }

            val rtcCallState by callManager.callState.collectAsState()
            val rtcIncomingCall by callManager.incomingCall.collectAsState()
            val rtcActiveCall by callManager.activeCall.collectAsState()
            val displayedCall = remember(call, rtcIncomingCall, rtcActiveCall) {
                when {
                    rtcActiveCall?.id == call.id -> rtcActiveCall!!
                    rtcIncomingCall?.id == call.id -> rtcIncomingCall!!
                    else -> call
                }
            }

            LaunchedEffect(displayedCall.id, displayedCall.callerId) {
                val candidates = withContext(Dispatchers.IO) {
                    val profiles = try {
                        OfflineDataCacheManager.getAllCachedProfiles(applicationContext)
                    } catch (_: Throwable) {
                        emptyMap()
                    }
                    val currentUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    val callerProfile = profiles[displayedCall.callerId]
                    if (callerProfile != null) {
                        if (callerHandleState.isBlank() && callerProfile.username.isNotBlank()) {
                            val uname = callerProfile.username
                            callerHandleState = if (uname.startsWith("@")) uname else "@$uname"
                        }
                        if (!callerVerifiedState && callerProfile.verified) {
                            callerVerifiedState = true
                        }
                    }
                    profiles.values
                        .filter {
                            it.uid != displayedCall.callerId &&
                                it.uid != currentUid &&
                                it.displayName.isNotBlank()
                        }
                        .map { it.displayName }
                        .distinct()
                        .take(8)
                }
                conferenceCandidatesState = candidates
            }

            var isAnswered by remember(displayedCall.id) {
                mutableStateOf(
                    callManager.callState.value == CallState.ACTIVE &&
                        callManager.activeCall.value?.id == displayedCall.id
                )
            }
            var waitingPermissionToAnswer by remember { mutableStateOf(false) }

            fun completeAnswer() {
                if (isAnswered) return
                isAnswered = true
                CallRingtoneController.stop(displayedCall.id)
                IncomingCallNotificationManager.cancelIncomingCallNotification(
                    context = applicationContext,
                    callId = displayedCall.id,
                    dismissActivity = false
                )
                // Intentionally keep the activity over Keyguard so user can pick up & converse without unlocking
                callManager.answerCall(displayedCall)
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val audioGranted = perms[Manifest.permission.RECORD_AUDIO] == true
                val cameraGranted = !displayedCall.isVideo || perms[Manifest.permission.CAMERA] == true
                if (audioGranted && cameraGranted) {
                    completeAnswer()
                } else {
                    waitingPermissionToAnswer = false
                }
            }

            fun requestAndAnswer() {
                val hasAudio = ContextCompat.checkSelfPermission(
                    this@IncomingCallActivity,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                val hasCamera = !displayedCall.isVideo || ContextCompat.checkSelfPermission(
                    this@IncomingCallActivity,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (hasAudio && hasCamera) {
                    completeAnswer()
                } else {
                    waitingPermissionToAnswer = true
                    val needed = if (displayedCall.isVideo) {
                        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                    } else {
                        arrayOf(Manifest.permission.RECORD_AUDIO)
                    }
                    val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km?.isKeyguardLocked == true) {
                        km.requestDismissKeyguard(
                            this@IncomingCallActivity,
                            object : KeyguardManager.KeyguardDismissCallback() {
                                override fun onDismissSucceeded() {
                                    refreshKeyguardState()
                                    permissionLauncher.launch(needed)
                                }

                                override fun onDismissCancelled() {
                                    waitingPermissionToAnswer = false
                                }

                                override fun onDismissError() {
                                    waitingPermissionToAnswer = false
                                }
                            }
                        )
                    } else {
                        permissionLauncher.launch(needed)
                    }
                }
            }

            LaunchedEffect(displayedCall.id, autoAnswerState) {
                if (autoAnswerState && !isAnswered && !waitingPermissionToAnswer) {
                    requestAndAnswer()
                } else if (!isAnswered) {
                    val systemNotifPlayingSound =
                        IncomingCallNotificationManager.isSystemNotificationPlayingAudioForCall(displayedCall.id)
                    CallRingtoneController.start(
                        context = applicationContext,
                        callId = displayedCall.id,
                        playAudio = !systemNotifPlayingSound,
                        vibrate = !systemNotifPlayingSound
                    )
                }
            }

            // Watch remote Firestore signaling doc so if caller cancels while ringing, activity closes immediately
            LaunchedEffect(displayedCall.id) {
                callManager.signaling.listenToCall(displayedCall.id).collect { remote ->
                    if (remote != null && remote.status in listOf("ended", "rejected", "busy", "missed", "error")) {
                        CallRingtoneController.stop(displayedCall.id)
                        IncomingCallNotificationManager.cancelIncomingCallNotification(applicationContext, displayedCall.id)
                        delay(250)
                        closeCallActivity()
                    }
                }
            }

            LaunchedEffect(rtcCallState) {
                if (rtcCallState == CallState.ENDED) {
                    CallRingtoneController.stop(displayedCall.id)
                    delay(450)
                    closeCallActivity()
                }
            }

            DisposableEffect(displayedCall.id) {
                onDispose {
                    CallRingtoneController.stop(displayedCall.id)
                }
            }

            BackHandler(enabled = true) {
                // Keep call screen protected while ringing/active unless declined/ended
            }

            IncomingCallOverlay(
                call = displayedCall,
                callManager = callManager,
                callerHandle = callerHandleState,
                isVerified = callerVerifiedState,
                initialStatus = if (isAnswered) CallStatus.ACTIVE else CallStatus.INCOMING,
                isDeviceLocked = isDeviceLockedState,
                conferenceCandidates = conferenceCandidatesState,
                canAnswerWithoutPrompt = {
                    val hasAudio = ContextCompat.checkSelfPermission(
                        this@IncomingCallActivity,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val hasCamera = !displayedCall.isVideo || ContextCompat.checkSelfPermission(
                        this@IncomingCallActivity,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    hasAudio && hasCamera
                },
                onAccept = { requestAndAnswer() },
                onDecline = {
                    CallRingtoneController.stop(displayedCall.id)
                    IncomingCallNotificationManager.cancelIncomingCallNotification(applicationContext, displayedCall.id)
                    ActiveCallService.stop(applicationContext)
                    callManager.rejectCall(displayedCall)
                    closeCallActivity()
                },
                onEndActiveCall = { reason ->
                    CallRingtoneController.stop(displayedCall.id)
                    IncomingCallNotificationManager.cancelIncomingCallNotification(applicationContext, displayedCall.id)
                    ActiveCallService.stop(applicationContext)
                    if (!isAnswered && (callManager.callState.value == CallState.RINGING || callManager.callState.value == CallState.IDLE)) {
                        callManager.rejectCall(displayedCall)
                    } else {
                        callManager.endCall(reason)
                    }
                    closeCallActivity()
                },
                onQuickMessageReply = { replyText ->
                    CallHistoryLogger.sendQuickReply(displayedCall.roomId, replyText)
                },
                onRemindLater = { option ->
                    IncomingCallNotificationManager.scheduleCallReminder(
                        context = applicationContext,
                        call = displayedCall,
                        option = option
                    )
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshKeyguardState()
        readIntentExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshKeyguardState()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            val id = activeCallState?.id
            if (!id.isNullOrBlank() && CallManager.getInstance(applicationContext).callState.value == CallState.RINGING) {
                IncomingCallNotificationManager.silenceIncomingCallNotification(applicationContext, id)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        val id = activeCallState?.id
        CallRingtoneController.stop(id)
        if (currentRef?.get() == this) {
            currentRef = null
            currentCallId = null
        }
        super.onDestroy()
    }

    private fun closeCallActivity() {
        if (isFinishing || isDestroyed) return
        if (isTaskRoot && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            finishAndRemoveTask()
        } else {
            finish()
        }
    }

    private fun refreshKeyguardState() {
        isDeviceLockedState = try {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isKeyguardLocked ?: false
        } catch (_: Throwable) {
            false
        }
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }

    private fun readIntentExtras(intent: Intent?) {
        if (intent == null) return
        val callId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALL_ID).orEmpty()
        if (callId.isBlank()) return

        val mgr = CallManager.getInstance(applicationContext)
        val alreadyActiveForCall = mgr.activeCall.value?.id == callId && mgr.callState.value == CallState.ACTIVE
        if (!alreadyActiveForCall || activeCallState?.id != callId) {
            activeCallState = CallModel(
                id = callId,
                roomId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_ROOM_ID).orEmpty(),
                callerId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLER_ID).orEmpty(),
                callerName = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLER_NAME).orEmpty(),
                callerAvatar = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLER_AVATAR).orEmpty(),
                calleeId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLEE_ID).orEmpty(),
                type = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALL_TYPE) ?: "audio",
                status = if (alreadyActiveForCall) "accepted" else "ringing",
                timestamp = intent.getLongExtra(
                    IncomingCallNotificationManager.EXTRA_CALL_TIMESTAMP,
                    System.currentTimeMillis()
                )
            )
        }
        callerHandleState = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLER_HANDLE)
            ?.takeIf { it.isNotBlank() } ?: callerHandleState
        if (intent.hasExtra(IncomingCallNotificationManager.EXTRA_CALLER_VERIFIED)) {
            callerVerifiedState = intent.getBooleanExtra(IncomingCallNotificationManager.EXTRA_CALLER_VERIFIED, false)
        }
        autoAnswerState = intent.getBooleanExtra(IncomingCallNotificationManager.EXTRA_AUTO_ANSWER, false)
    }
}
