package com.chroma.studio.webrtc

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.*

class CallManager(
    context: Context
) {
    companion object {
        @Volatile
        private var instance: CallManager? = null

        fun getInstance(context: Context): CallManager {
            return instance ?: synchronized(this) {
                instance ?: CallManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    val signaling = CallSignalingClient()
    val audioManager = AppAudioManager(appContext)

    private val _callState = MutableStateFlow(CallState.IDLE)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _activeCall = MutableStateFlow<CallModel?>(null)
    val activeCall: StateFlow<CallModel?> = _activeCall.asStateFlow()

    private val _incomingCall = MutableStateFlow<CallModel?>(null)
    val incomingCall: StateFlow<CallModel?> = _incomingCall.asStateFlow()

    private val _isMicMuted = MutableStateFlow(false)
    val isMicMuted: StateFlow<Boolean> = _isMicMuted.asStateFlow()

    private val _isCameraEnabled = MutableStateFlow(true)
    val isCameraEnabled: StateFlow<Boolean> = _isCameraEnabled.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _callDurationSec = MutableStateFlow(0)
    val callDurationSec: StateFlow<Int> = _callDurationSec.asStateFlow()

    private val _connectionQuality = MutableStateFlow(CallConnectionQuality.CONNECTING)
    val connectionQuality: StateFlow<CallConnectionQuality> = _connectionQuality.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(true)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _hasRemoteVideo = MutableStateFlow(false)
    val hasRemoteVideo: StateFlow<Boolean> = _hasRemoteVideo.asStateFlow()

    private val _isCaller = MutableStateFlow(false)
    val isCaller: StateFlow<Boolean> = _isCaller.asStateFlow()

    private val _activeCallerTune = MutableStateFlow<CallerTuneConfig?>(null)
    val activeCallerTune: StateFlow<CallerTuneConfig?> = _activeCallerTune.asStateFlow()

    private val _webRTCClient = MutableStateFlow<WebRTCClient?>(null)
    val webRTCClientFlow: StateFlow<WebRTCClient?> = _webRTCClient.asStateFlow()

    var webRTCClient: WebRTCClient?
        get() = _webRTCClient.value
        private set(value) {
            _webRTCClient.value = value
        }

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null

    private var timerJob: Job? = null
    private var callSessionJob: Job? = null
    private var incomingCallJob: Job? = null
    private var incomingPushSessionJob: Job? = null
    private var ringVerificationJob: Job? = null
    private var candidateJob: Job? = null
    private var ringingTimeoutJob: Job? = null
    private var iceDisconnectJob: Job? = null
    private var callerTuneLookupJob: Job? = null

    // Synchronization flags preventing ICE/SDP/role race conditions
    @Volatile private var listeningUserId: String? = null
    @Volatile private var ringingStartedAtMs: Long = 0L
    @Volatile private var ringDeliveredViaPush: Boolean = false
    @Volatile private var isCallerRole: Boolean = false
    @Volatile private var callDocReady: Boolean = false
    @Volatile private var hasRemoteDescription: Boolean = false
    @Volatile private var lastAppliedRemoteOfferSdp: String? = null
    @Volatile private var lastAppliedRemoteAnswerSdp: String? = null
    @Volatile private var lastSentOfferSdp: String? = null
    @Volatile private var lastSentAnswerSdp: String? = null
    @Volatile private var timerStarted: Boolean = false
    @Volatile private var isCleaningUp: Boolean = false
    private val iceLock = Any()
    private val sdpLock = Any()
    private val pendingLocalCandidates = mutableListOf<IceCandidate>()
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    private val addedRemoteCandidateKeys = HashSet<String>()

    var onCallEndedListener: ((call: CallModel, durationSec: Int, status: String) -> Unit)? = null

    fun startListeningForIncomingCalls(currentUserId: String) {
        if (currentUserId.isBlank()) return
        if (listeningUserId == currentUserId && incomingCallJob?.isActive == true) return
        listeningUserId = currentUserId
        incomingCallJob?.cancel()
        incomingCallJob = scope.launch {
            signaling.listenForIncomingCalls(currentUserId).collect { call ->
                if (call != null) {
                    ringVerificationJob?.cancel()
                    ringVerificationJob = null
                    val state = _callState.value
                    if (state == CallState.IDLE || state == CallState.ENDED) {
                        ringDeliveredViaPush = false
                        ringingStartedAtMs = System.currentTimeMillis()
                        _incomingCall.value = call
                        _callState.value = CallState.RINGING
                        maybeDispatchFallbackSystemAlert(call)
                    } else if (state == CallState.RINGING && _incomingCall.value?.id == call.id) {
                        // Enrich metadata-only FCM push CallModel with full Firestore offer SDP
                        _incomingCall.value = call
                        maybeDispatchFallbackSystemAlert(call)
                    } else if (_activeCall.value?.id != call.id && _incomingCall.value?.id != call.id) {
                        // Busy line if already in another call
                        scope.launch {
                            try {
                                signaling.endCall(call.id, "busy")
                            } catch (_: Throwable) {}
                        }
                    }
                } else if (_callState.value == CallState.RINGING) {
                    val prevCallId = _incomingCall.value?.id ?: return@collect
                    verifyAndMaybeDismissRingingCall(prevCallId)
                }
            }
        }
    }

    private fun maybeDispatchFallbackSystemAlert(call: CallModel) {
        if (!com.chroma.studio.ChatStateManager.isHomeCallHostActive.value &&
            !IncomingCallNotificationManager.isNotificationActiveForCall(call.id) &&
            !IncomingCallActivity.isShowingForCall(call.id)
        ) {
            IncomingCallNotificationManager.showIncomingCallNotification(
                context = appContext,
                call = call
            )
        }
    }

    private fun verifyAndMaybeDismissRingingCall(callId: String) {
        ringVerificationJob?.cancel()
        ringVerificationJob = scope.launch {
            val (remoteCall, outcome) = withTimeoutOrNull(4_000L) {
                signaling.getCallSnapshotOutcome(callId)
            } ?: (null to RemoteCallFetchOutcome.NETWORK_ERROR)

            if (_callState.value != CallState.RINGING || _incomingCall.value?.id != callId) {
                return@launch
            }
            if (remoteCall != null && outcome == RemoteCallFetchOutcome.ACTIVE) {
                _incomingCall.value = remoteCall
                return@launch
            }
            val ringAgeMs = (System.currentTimeMillis() - ringingStartedAtMs).coerceAtLeast(0L)
            val shouldDismiss = if (ringDeliveredViaPush) {
                shouldDismissRingingCall(outcome = outcome, ringAgeMs = ringAgeMs)
            } else {
                outcome == RemoteCallFetchOutcome.TERMINAL ||
                    shouldDismissRingingCall(outcome = outcome, ringAgeMs = ringAgeMs, minPushGraceMs = 4_000L)
            }
            if (shouldDismiss) {
                clearIncomingRingingState(callId)
            }
        }
    }

    private fun clearIncomingRingingState(callId: String) {
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = null
        ringVerificationJob?.cancel()
        ringVerificationJob = null
        ringDeliveredViaPush = false
        ringingStartedAtMs = 0L
        _incomingCall.value = null
        if (_callState.value == CallState.RINGING) {
            _callState.value = CallState.IDLE
        }
        CallRingtoneController.stop(callId)
        if (callId.isNotBlank()) {
            IncomingCallNotificationManager.cancelIncomingCallNotification(appContext, callId)
        }
    }

    /**
     * Surfaces an incoming call delivered via high-priority FCM push immediately before
     * Firestore listener catches up (e.g., cold start or app returning from background).
     */
    fun presentIncomingCallFromPush(call: CallModel) {
        if (call.id.isBlank()) return
        val state = _callState.value
        if (state == CallState.IDLE || state == CallState.ENDED) {
            ringDeliveredViaPush = true
            ringingStartedAtMs = System.currentTimeMillis()
            _incomingCall.value = call
            _callState.value = CallState.RINGING
            watchIncomingPushSession(call.id)
        } else if (state == CallState.RINGING && _incomingCall.value?.id == call.id) {
            val current = _incomingCall.value
            // Preserve offer SDP if already hydrated from Firestore
            _incomingCall.value = if (call.offer.isNullOrEmpty() && !current?.offer.isNullOrEmpty()) {
                call.copy(offer = current.offer)
            } else {
                call
            }
            if (incomingPushSessionJob?.isActive != true) {
                watchIncomingPushSession(call.id)
            }
        }
    }

    private fun watchIncomingPushSession(callId: String) {
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = scope.launch {
            signaling.listenToCall(callId).collect { session ->
                if (_callState.value != CallState.RINGING || _incomingCall.value?.id != callId) {
                    cancel()
                    return@collect
                }
                if (session != null) {
                    if (session.status !in listOf("calling", "ringing")) {
                        clearIncomingRingingState(callId)
                        cancel()
                    } else {
                        _incomingCall.value = session
                    }
                }
            }
        }
    }

    /**
     * Cancels an active or ringing call when remote caller hangs up / cancels via FCM push.
     */
    fun handleRemoteCallCancelledFromPush(callId: String, status: String) {
        if (callId.isBlank()) return
        scope.launch {
            if (_incomingCall.value?.id == callId && _callState.value == CallState.RINGING) {
                clearIncomingRingingState(callId)
            } else if (_activeCall.value?.id == callId) {
                cleanupAndEnd(status)
            }
        }
    }

    fun stopListeningForIncomingCalls() {
        listeningUserId = null
        incomingCallJob?.cancel()
        incomingCallJob = null
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = null
        ringVerificationJob?.cancel()
        ringVerificationJob = null
    }

    fun startCall(
        roomId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        calleeId: String,
        calleeName: String,
        calleeAvatar: String,
        isVideo: Boolean
    ) {
        if (_callState.value != CallState.IDLE && _callState.value != CallState.ENDED) return
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = null
        ringVerificationJob?.cancel()
        ringVerificationJob = null
        ringDeliveredViaPush = false
        ringingStartedAtMs = 0L

        val callId = "${if (roomId.isNotBlank()) roomId.replace("/", "_") else "call"}_${System.currentTimeMillis()}"
        val call = CallModel(
            id = callId,
            roomId = roomId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            calleeId = calleeId,
            calleeName = calleeName,
            calleeAvatar = calleeAvatar,
            type = if (isVideo) "video" else "audio",
            status = "calling",
            timestamp = System.currentTimeMillis()
        )

        isCleaningUp = false
        isCallerRole = true
        _isCaller.value = true
        callDocReady = false
        hasRemoteDescription = false
        lastAppliedRemoteOfferSdp = null
        lastAppliedRemoteAnswerSdp = null
        lastSentOfferSdp = null
        lastSentAnswerSdp = null
        timerStarted = false
        synchronized(iceLock) {
            pendingLocalCandidates.clear()
            pendingRemoteCandidates.clear()
            addedRemoteCandidateKeys.clear()
        }

        _activeCall.value = call
        _callState.value = CallState.CALLING
        _connectionQuality.value = CallConnectionQuality.CONNECTING
        _hasRemoteVideo.value = false
        _isFrontCamera.value = true
        _isCameraEnabled.value = isVideo
        _isSpeakerOn.value = isVideo
        _isMicMuted.value = false
        _activeCallerTune.value = null
        CallerTunePlayer.stop()
        try {
            if (com.chroma.studio.media.OscellionMusicPlaybackCoordinator.hasActiveTrack()) {
                com.chroma.studio.media.OscellionMusicPlaybackCoordinator.pausePlayback(appContext)
            }
        } catch (_: Throwable) {}

        // Look up callee's Online CallerTune and play while dialing (never if already accepted/ended)
        callerTuneLookupJob?.cancel()
        callerTuneLookupJob = if (calleeId.isNotBlank()) {
            scope.launch(Dispatchers.IO) {
                try {
                    val calleeProfile = com.chroma.studio.data.DiscoverRepository.getInstance()
                        .getUserProfileFresh(calleeId)
                    val tune = CallAudioPreferences.fromUserProfile(calleeProfile) ?: return@launch
                    withContext(Dispatchers.Main) {
                        if (!isCleaningUp && _callState.value == CallState.CALLING && _activeCall.value?.id == callId) {
                            _activeCallerTune.value = tune
                            CallerTunePlayer.startForOutgoingCall(appContext, callId, tune)
                        }
                    }
                } catch (_: Throwable) {}
            }
        } else null

        // 45-second Ringing Timeout
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = scope.launch {
            delay(45_000L)
            if (_callState.value == CallState.CALLING) {
                Log.w("CallManager", "Call timed out with no answer after 45s")
                endCall("missed")
            }
        }

        try {
            ActiveCallService.start(appContext, call)
        } catch (_: Throwable) {}

        try {
            audioManager.start(isSpeakerDefault = isVideo)
            initWebRTC(isVideo)

            // Capture local camera if video, or local audio track
            if (isVideo) {
                val started = webRTCClient?.startLocalVideoCapture(localRenderer) ?: false
                if (!started) {
                    _isCameraEnabled.value = false
                }
            } else {
                webRTCClient?.startLocalAudio()
            }

            // Start listening immediately for peer status changes / answer / candidates
            listenToCallSession(callId, isCaller = true)

            scope.launch {
                try {
                    // Create Offer FIRST, publish call doc with offer populated,
                    // then set local description and flush buffered local ICE candidates.
                    webRTCClient?.createOffer(
                        isVideo = isVideo,
                        onSuccess = { sdp ->
                            val compressedSdp = com.chroma.studio.utils.DataCompressionUtils.compressText(sdp.description)
                            lastSentOfferSdp = sdp.description
                            scope.launch {
                                val callWithOffer = call.copy(
                                    offer = mapOf("type" to "OFFER", "sdp" to compressedSdp)
                                )
                                val created = signaling.createCall(callWithOffer)
                                if (!created) {
                                    Log.e("CallManager", "Failed to create Firestore call document")
                                    cleanupAndEnd("error")
                                    return@launch
                                }
                                callDocReady = true
                                _activeCall.value = callWithOffer

                                // Notify callee via high-priority FCM push so locked/background/other-app alerts ring immediately
                                scope.launch {
                                    try {
                                        com.chroma.studio.data.NotificationDispatcher.sendIncomingCallPush(callWithOffer)
                                    } catch (e: Throwable) {
                                        Log.w("CallManager", "Incoming call push dispatch warning: ${e.message}")
                                    }
                                }

                                webRTCClient?.setLocalDescription(
                                    desc = sdp,
                                    onError = { err ->
                                        Log.e("CallManager", "Set local offer error: $err")
                                        scope.launch { cleanupAndEnd("error") }
                                    }
                                ) {
                                    flushPendingLocalCandidates(callId)
                                }
                            }
                        },
                        onError = { error ->
                            Log.e("CallManager", "Create offer error: $error")
                            scope.launch { endCall("error") }
                        }
                    )
                } catch (e: Throwable) {
                    Log.e("CallManager", "Error in startCall coroutine", e)
                }
            }
        } catch (e: Throwable) {
            Log.e("CallManager", "Error starting call", e)
            cleanupAndEnd()
        }
    }

    fun answerCall(call: CallModel) {
        val resolvedCall = _incomingCall.value?.takeIf { it.id == call.id && !it.offer.isNullOrEmpty() } ?: call
        if (_callState.value == CallState.ACTIVE && _activeCall.value?.id == resolvedCall.id) return
        CallerTunePlayer.stop()
        _activeCallerTune.value = null
        CallRingtoneController.stop(resolvedCall.id)
        IncomingCallNotificationManager.cancelIncomingCallNotification(
            context = appContext,
            callId = resolvedCall.id,
            dismissActivity = false
        )
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = null
        ringVerificationJob?.cancel()
        ringVerificationJob = null
        ringDeliveredViaPush = false
        ringingStartedAtMs = 0L
        isCleaningUp = false
        isCallerRole = false
        _isCaller.value = false
        callDocReady = !resolvedCall.offer.isNullOrEmpty()
        hasRemoteDescription = false
        lastAppliedRemoteOfferSdp = null
        lastAppliedRemoteAnswerSdp = null
        lastSentOfferSdp = null
        lastSentAnswerSdp = null
        timerStarted = false
        synchronized(iceLock) {
            pendingLocalCandidates.clear()
            pendingRemoteCandidates.clear()
            addedRemoteCandidateKeys.clear()
        }

        _incomingCall.value = null
        _activeCall.value = resolvedCall
        _callState.value = CallState.ACTIVE
        _connectionQuality.value = CallConnectionQuality.CONNECTING
        _hasRemoteVideo.value = false
        _isFrontCamera.value = true

        val isVideo = resolvedCall.isVideo
        _isCameraEnabled.value = isVideo
        _isSpeakerOn.value = isVideo
        _isMicMuted.value = false

        try {
            ActiveCallService.start(appContext, resolvedCall)
        } catch (_: Throwable) {}

        try {
            audioManager.start(isSpeakerDefault = isVideo)
            initWebRTC(isVideo)

            if (isVideo) {
                val started = webRTCClient?.startLocalVideoCapture(localRenderer) ?: false
                if (!started) {
                    _isCameraEnabled.value = false
                }
            } else {
                webRTCClient?.startLocalAudio()
            }

            listenToCallSession(resolvedCall.id, isCaller = false)

            scope.launch {
                try {
                    signaling.updateCallStatus(resolvedCall.id, "accepted")
                    val rawOfferSdp = resolvedCall.offer?.get("sdp")
                        ?: signaling.getCall(resolvedCall.id)?.also { fetched ->
                            callDocReady = true
                            _activeCall.value = fetched
                        }?.offer?.get("sdp")
                    if (!rawOfferSdp.isNullOrBlank()) {
                        val offerSdp = com.chroma.studio.utils.DataCompressionUtils.decompressSdp(rawOfferSdp)
                        if (offerSdp.isNotBlank()) {
                            applyRemoteOfferAndSendAnswer(resolvedCall.id, offerSdp, isVideo)
                        }
                    }
                } catch (e: Throwable) {
                    Log.e("CallManager", "Error in answerCall coroutine", e)
                }
            }
        } catch (e: Throwable) {
            Log.e("CallManager", "Error answering call", e)
            endCall("error")
        }
    }

    private fun applyRemoteOfferAndSendAnswer(callId: String, offerSdp: String, isVideo: Boolean) {
        val shouldApply = synchronized(sdpLock) {
            if (isCleaningUp || lastAppliedRemoteOfferSdp == offerSdp) {
                false
            } else {
                lastAppliedRemoteOfferSdp = offerSdp
                true
            }
        }
        if (!shouldApply) return

        val sdp = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        webRTCClient?.setRemoteDescription(
            desc = sdp,
            onError = { err ->
                Log.e("CallManager", "Set remote offer failed: $err")
                scope.launch { endCall("error") }
            }
        ) {
            hasRemoteDescription = true
            flushPendingRemoteCandidates()
            webRTCClient?.createAnswer(
                isVideo = isVideo || _isCameraEnabled.value,
                onSuccess = { answerSdp ->
                    webRTCClient?.setLocalDescription(
                        desc = answerSdp,
                        onError = { err ->
                            Log.e("CallManager", "Set local answer failed: $err")
                            scope.launch { endCall("error") }
                        }
                    ) {
                        scope.launch {
                            try {
                                lastSentAnswerSdp = answerSdp.description
                                signaling.sendAnswer(callId, answerSdp.description)
                                flushPendingLocalCandidates(callId)
                                startCallTimerOnce()
                            } catch (e: Throwable) {
                                Log.e("CallManager", "Error sending answer", e)
                            }
                        }
                    }
                },
                onError = { error ->
                    Log.e("CallManager", "Create answer error: $error")
                    scope.launch { endCall("error") }
                }
            )
        }
    }

    fun rejectCall(call: CallModel) {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = null
        ringVerificationJob?.cancel()
        ringVerificationJob = null
        ringDeliveredViaPush = false
        ringingStartedAtMs = 0L
        CallRingtoneController.stop(call.id)
        IncomingCallNotificationManager.cancelIncomingCallNotification(appContext, call.id)
        scope.launch {
            try {
                signaling.endCall(call.id, "rejected")
                if (call.callerId.isNotBlank()) {
                    com.chroma.studio.data.NotificationDispatcher.sendCallEndedPush(
                        targetUserId = call.callerId,
                        callId = call.id,
                        status = "rejected"
                    )
                }
            } catch (e: Throwable) {
                Log.e("CallManager", "Error rejecting call", e)
            }
        }
        _incomingCall.value = null
        _callState.value = CallState.IDLE
        try {
            val listener = onCallEndedListener
            if (listener != null) {
                listener.invoke(call, 0, "rejected")
            } else {
                CallHistoryLogger.logCallEnded(call, 0, "rejected")
            }
        } catch (e: Throwable) {
            Log.e("CallManager", "Error invoking onCallEndedListener on reject", e)
        }
    }

    private fun listenToCallSession(callId: String, isCaller: Boolean) {
        callSessionJob?.cancel()
        callSessionJob = scope.launch {
            signaling.listenToCall(callId).collect { session ->
                if (session != null) {
                    callDocReady = true
                }
                if (shouldEndCallFromSessionSnapshot(
                        sessionStatus = session?.status,
                        sessionExists = session != null,
                        callDocReady = callDocReady
                    )
                ) {
                    cleanupAndEnd(session?.status ?: "ended")
                    return@collect
                }
                if (session == null) return@collect

                _activeCall.value = session

                if (session.status == "accepted") {
                    ringingTimeoutJob?.cancel()
                    ringingTimeoutJob = null
                    callerTuneLookupJob?.cancel()
                    callerTuneLookupJob = null
                    CallerTunePlayer.stop(callId)
                    _activeCallerTune.value = null
                }

                val rawOfferSdp = session.offer?.get("sdp")
                val offerSdp = rawOfferSdp?.takeIf { it.isNotBlank() }?.let {
                    com.chroma.studio.utils.DataCompressionUtils.decompressSdp(it)
                }
                if (!offerSdp.isNullOrBlank() &&
                    offerSdp != lastAppliedRemoteOfferSdp &&
                    offerSdp != lastSentOfferSdp &&
                    (!isCaller || session.status == "accepted")
                ) {
                    // Handles initial callee offer as well as mid-call renegotiation offers from either peer
                    if (!isCaller || session.offer["type"] == "OFFER") {
                        applyRemoteOfferAndSendAnswer(callId, offerSdp, session.isVideo || _isCameraEnabled.value)
                    }
                }

                val rawAnswerSdp = session.answer?.get("sdp")
                val answerSdp = rawAnswerSdp?.takeIf { it.isNotBlank() }?.let {
                    com.chroma.studio.utils.DataCompressionUtils.decompressSdp(it)
                }
                val shouldApplyAnswer = if (!answerSdp.isNullOrBlank()) {
                    synchronized(sdpLock) {
                        if (answerSdp != lastAppliedRemoteAnswerSdp && answerSdp != lastSentAnswerSdp) {
                            lastAppliedRemoteAnswerSdp = answerSdp
                            true
                        } else false
                    }
                } else false
                if (shouldApplyAnswer && answerSdp != null) {
                    callerTuneLookupJob?.cancel()
                    callerTuneLookupJob = null
                    CallerTunePlayer.stop(callId)
                    _activeCallerTune.value = null
                    val sdp = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
                    webRTCClient?.setRemoteDescription(
                        desc = sdp,
                        onError = { err ->
                            Log.e("CallManager", "Set remote answer failed: $err")
                        }
                    ) {
                        hasRemoteDescription = true
                        flushPendingRemoteCandidates()
                        scope.launch {
                            if (_callState.value != CallState.ACTIVE) {
                                _callState.value = CallState.ACTIVE
                            }
                            startCallTimerOnce()
                        }
                    }
                }
            }
        }

        // Listen for candidates from peer, buffering until remoteDescription is set and deduplicating
        candidateJob?.cancel()
        candidateJob = scope.launch {
            val flow = if (isCaller) signaling.listenCalleeCandidates(callId) else signaling.listenCallerCandidates(callId)
            flow.collect { candidate ->
                val key = "${candidate.sdpMid}:${candidate.sdpMLineIndex}:${candidate.sdp}"
                val shouldAddNow = synchronized(iceLock) {
                    if (!addedRemoteCandidateKeys.add(key)) {
                        return@collect
                    }
                    if (hasRemoteDescription) true
                    else {
                        pendingRemoteCandidates.add(candidate)
                        false
                    }
                }
                if (shouldAddNow) {
                    webRTCClient?.addIceCandidate(candidate)
                }
            }
        }
    }

    private fun flushPendingLocalCandidates(callId: String) {
        val toSend = synchronized(iceLock) {
            val copy = pendingLocalCandidates.toList()
            pendingLocalCandidates.clear()
            copy
        }
        if (toSend.isEmpty()) return
        scope.launch {
            for (ice in toSend) {
                try {
                    if (isCallerRole) signaling.addCallerCandidate(callId, ice)
                    else signaling.addCalleeCandidate(callId, ice)
                } catch (e: Throwable) {
                    Log.e("CallManager", "Error flushing local ICE candidate", e)
                }
            }
        }
    }

    private fun flushPendingRemoteCandidates() {
        val toApply = synchronized(iceLock) {
            val copy = pendingRemoteCandidates.toList()
            pendingRemoteCandidates.clear()
            copy
        }
        for (ice in toApply) {
            webRTCClient?.addIceCandidate(ice)
        }
    }

    private fun initWebRTC(isVideo: Boolean) {
        try {
            val observer = object : PeerConnection.Observer {
                override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    when (state) {
                        PeerConnection.IceConnectionState.NEW,
                        PeerConnection.IceConnectionState.CHECKING -> {
                            _connectionQuality.value = CallConnectionQuality.CONNECTING
                        }
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            iceDisconnectJob?.cancel()
                            iceDisconnectJob = null
                            _connectionQuality.value = CallConnectionQuality.GOOD
                            scope.launch { startCallTimerOnce() }
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            _connectionQuality.value = CallConnectionQuality.RECONNECTING
                            // Give ICE 8s to recover across transient Wi-Fi / 4G switches before ending
                            iceDisconnectJob?.cancel()
                            iceDisconnectJob = scope.launch {
                                delay(8_000L)
                                if (!isCleaningUp && _callState.value == CallState.ACTIVE) {
                                    _connectionQuality.value = CallConnectionQuality.DISCONNECTED
                                    cleanupAndEnd("ended")
                                }
                            }
                        }
                        PeerConnection.IceConnectionState.FAILED,
                        PeerConnection.IceConnectionState.CLOSED -> {
                            _connectionQuality.value = CallConnectionQuality.DISCONNECTED
                            scope.launch {
                                if (!isCleaningUp && _callState.value != CallState.IDLE) {
                                    cleanupAndEnd("ended")
                                }
                            }
                        }
                        null -> {}
                    }
                }
                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidate(candidate: IceCandidate?) {
                    candidate?.let { ice ->
                        val call = _activeCall.value ?: return
                        val sendNow = synchronized(iceLock) {
                            if (callDocReady) true
                            else {
                                pendingLocalCandidates.add(ice)
                                false
                            }
                        }
                        if (!sendNow) return
                        scope.launch {
                            try {
                                if (isCallerRole) {
                                    signaling.addCallerCandidate(call.id, ice)
                                } else {
                                    signaling.addCalleeCandidate(call.id, ice)
                                }
                            } catch (e: Throwable) {
                                Log.e("CallManager", "Error adding ice candidate", e)
                            }
                        }
                    }
                }
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {
                    if (stream != null && stream.videoTracks.isNotEmpty()) {
                        val remoteTrack = stream.videoTracks[0]
                        _hasRemoteVideo.value = true
                        webRTCClient?.setRemoteVideoTrack(remoteTrack)
                    }
                }
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(channel: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    val track = receiver?.track()
                    if (track is VideoTrack) {
                        _hasRemoteVideo.value = true
                        webRTCClient?.setRemoteVideoTrack(track)
                    }
                }
            }

            webRTCClient = WebRTCClient(appContext, observer)
        } catch (e: Throwable) {
            Log.e("CallManager", "Error creating WebRTCClient", e)
            webRTCClient = null
        }
    }

    private fun startCallTimerOnce() {
        if (timerStarted || isCleaningUp) return
        timerStarted = true
        timerJob?.cancel()
        _callDurationSec.value = 0
        timerJob = scope.launch {
            while (isActive) {
                delay(1000)
                _callDurationSec.value += 1
            }
        }
    }

    fun attachLocalSurface(renderer: SurfaceViewRenderer) {
        try {
            localRenderer = renderer
            webRTCClient?.attachLocalSink(renderer)
        } catch (e: Throwable) {
            Log.e("CallManager", "Error attaching local surface", e)
        }
    }

    fun detachLocalSurface(renderer: SurfaceViewRenderer) {
        try {
            if (localRenderer == renderer) localRenderer = null
            webRTCClient?.detachLocalSink(renderer)
        } catch (e: Throwable) {
            Log.e("CallManager", "Error detaching local surface", e)
        }
    }

    fun attachRemoteSurface(renderer: SurfaceViewRenderer) {
        try {
            remoteRenderer = renderer
            webRTCClient?.attachRemoteSink(renderer)
        } catch (e: Throwable) {
            Log.e("CallManager", "Error attaching remote surface", e)
        }
    }

    fun detachRemoteSurface(renderer: SurfaceViewRenderer) {
        try {
            if (remoteRenderer == renderer) remoteRenderer = null
            webRTCClient?.detachRemoteSink(renderer)
        } catch (e: Throwable) {
            Log.e("CallManager", "Error detaching remote surface", e)
        }
    }

    fun toggleMicrophone(): Boolean {
        val next = !_isMicMuted.value
        _isMicMuted.value = next
        webRTCClient?.setAudioEnabled(!next)
        audioManager.setMicrophoneMute(next)
        return next
    }

    fun toggleCamera(): Boolean {
        val next = !_isCameraEnabled.value
        if (next && webRTCClient?.localVideoTrack == null) {
            val started = webRTCClient?.startLocalVideoCapture(localRenderer) ?: false
            if (!started) {
                _isCameraEnabled.value = false
                return false
            }
            _isCameraEnabled.value = true
            _isFrontCamera.value = webRTCClient?.isFrontCamera?.value ?: true
            // Renegotiate if an active audio-only call is upgrading to video mid-call (either peer)
            val activeId = _activeCall.value?.id
            val signalingStable = webRTCClient?.peerConnection?.signalingState() == PeerConnection.SignalingState.STABLE
            if (!activeId.isNullOrBlank() && _callState.value == CallState.ACTIVE && signalingStable) {
                webRTCClient?.createOffer(
                    isVideo = true,
                    onSuccess = { offerSdp ->
                        lastSentOfferSdp = offerSdp.description
                        webRTCClient?.setLocalDescription(offerSdp) {
                            scope.launch { signaling.sendRenegotiationOffer(activeId, offerSdp.description) }
                        }
                    }
                )
            }
            return true
        }
        _isCameraEnabled.value = next
        webRTCClient?.setVideoEnabled(next)
        return next
    }

    fun selectAudioDevice(device: AudioOutputDevice) {
        _isSpeakerOn.value = device.type == AudioDeviceType.SPEAKER
        audioManager.selectOutputDevice(device)
    }

    fun toggleSpeaker(): Boolean {
        val next = !_isSpeakerOn.value
        _isSpeakerOn.value = next
        audioManager.setSpeakerphone(next)
        return next
    }

    fun setAudioRouteSpeaker(speaker: Boolean) {
        _isSpeakerOn.value = speaker
        audioManager.setSpeakerphone(speaker)
    }

    fun setOnHold(onHold: Boolean) {
        val mutedByHold = onHold || _isMicMuted.value
        webRTCClient?.setAudioEnabled(!mutedByHold)
        audioManager.setMicrophoneMute(mutedByHold)
    }

    fun switchCamera() {
        webRTCClient?.switchCamera(onSwitched = { isFront ->
            _isFrontCamera.value = isFront
        })
    }

    fun endCall(reason: String = "ended") {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        val currentCall = _activeCall.value
        if (currentCall != null) {
            scope.launch {
                try {
                    signaling.endCall(currentCall.id, reason)
                    val peerUid = if (isCallerRole) currentCall.calleeId else currentCall.callerId
                    if (peerUid.isNotBlank()) {
                        com.chroma.studio.data.NotificationDispatcher.sendCallEndedPush(
                            targetUserId = peerUid,
                            callId = currentCall.id,
                            status = reason
                        )
                    }
                } catch (e: Throwable) {
                    Log.e("CallManager", "Error ending call", e)
                }
            }
        }
        cleanupAndEnd(reason)
    }

    private fun cleanupAndEnd(reason: String = "ended") {
        if (isCleaningUp) return
        isCleaningUp = true
        val endedId = _activeCall.value?.id ?: _incomingCall.value?.id
        callerTuneLookupJob?.cancel()
        callerTuneLookupJob = null
        CallerTunePlayer.stop()
        _activeCallerTune.value = null
        CallRingtoneController.stop(endedId)
        if (!endedId.isNullOrBlank()) {
            IncomingCallNotificationManager.cancelIncomingCallNotification(appContext, endedId)
        }
        try {
            ActiveCallService.stop(appContext)
        } catch (_: Throwable) {}
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        incomingPushSessionJob?.cancel()
        incomingPushSessionJob = null
        ringVerificationJob?.cancel()
        ringVerificationJob = null
        ringDeliveredViaPush = false
        ringingStartedAtMs = 0L
        iceDisconnectJob?.cancel()
        iceDisconnectJob = null
        timerJob?.cancel()
        timerJob = null
        callSessionJob?.cancel()
        callSessionJob = null
        candidateJob?.cancel()
        candidateJob = null
        callDocReady = false
        hasRemoteDescription = false
        lastAppliedRemoteOfferSdp = null
        lastAppliedRemoteAnswerSdp = null
        lastSentOfferSdp = null
        lastSentAnswerSdp = null
        timerStarted = false
        synchronized(iceLock) {
            pendingLocalCandidates.clear()
            pendingRemoteCandidates.clear()
            addedRemoteCandidateKeys.clear()
        }

        audioManager.stop()

        webRTCClient?.destroy()
        webRTCClient = null
        localRenderer = null
        remoteRenderer = null

        val lastCall = _activeCall.value
        val lastDuration = _callDurationSec.value

        _activeCall.value = null
        _incomingCall.value = null
        _callDurationSec.value = 0
        _connectionQuality.value = CallConnectionQuality.DISCONNECTED
        _hasRemoteVideo.value = false
        _isCaller.value = false
        _callState.value = CallState.ENDED

        if (lastCall != null) {
            try {
                val listener = onCallEndedListener
                if (listener != null) {
                    listener.invoke(lastCall, lastDuration, reason)
                } else {
                    CallHistoryLogger.logCallEnded(lastCall, lastDuration, reason)
                }
            } catch (e: Throwable) {
                Log.e("CallManager", "Error invoking onCallEndedListener", e)
            }
        }

        scope.launch {
            delay(500)
            if (_callState.value == CallState.ENDED) {
                _callState.value = CallState.IDLE
            }
        }
    }
}
