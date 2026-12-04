package com.chroma.studio.webrtc

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.chroma.studio.data.NotificationDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Handles Decline & Dismiss actions from the incoming call heads-up/lockscreen notification
 * without forcing the UI open.
 */
class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val callId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALL_ID).orEmpty()
        val callerId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLER_ID).orEmpty()

        when (intent.action) {
            IncomingCallNotificationManager.ACTION_DISMISS_CALL -> {
                if (callId.isNotBlank()) {
                    IncomingCallNotificationManager.cancelIncomingCallNotification(app, callId)
                } else {
                    CallRingtoneController.stop(null)
                }
            }

            IncomingCallNotificationManager.ACTION_DECLINE_CALL -> {
                if (callId.isBlank()) return
                IncomingCallNotificationManager.cancelIncomingCallNotification(app, callId)
                ActiveCallService.stop(app)
                CallManager.getInstance(app).handleRemoteCallCancelledFromPush(callId, "rejected")

                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeoutOrNull(6_000) {
                            CallSignalingClient().endCall(callId, "rejected")
                            if (callerId.isNotBlank()) {
                                NotificationDispatcher.sendCallEndedPush(
                                    targetUserId = callerId,
                                    callId = callId,
                                    status = "rejected"
                                )
                            }
                        }
                    } catch (e: Throwable) {
                        Log.w("CallActionReceiver", "Decline call signal warning: ${e.message}")
                    } finally {
                        pending.finish()
                    }
                }
            }

            IncomingCallNotificationManager.ACTION_HANG_UP_CALL -> {
                if (callId.isBlank()) return
                IncomingCallNotificationManager.cancelIncomingCallNotification(app, callId)
                ActiveCallService.stop(app)
                CallManager.getInstance(app).endCall("ended")
                IncomingCallActivity.dismissIfShowing(callId)
            }

            IncomingCallNotificationManager.ACTION_CALL_REMINDER -> {
                val roomId = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_ROOM_ID).orEmpty()
                val callerName = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALLER_NAME).orEmpty()
                val isVideo = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_CALL_TYPE) == "video"
                val option = intent.getStringExtra(IncomingCallNotificationManager.EXTRA_REMINDER_OPTION).orEmpty()
                IncomingCallNotificationManager.showCallReminderNotification(
                    context = app,
                    callId = callId,
                    roomId = roomId,
                    callerId = callerId,
                    callerName = callerName,
                    isVideo = isVideo,
                    option = option
                )
            }
        }
    }
}
