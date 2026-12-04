package com.chroma.studio.webrtc

import android.util.Log
import com.chroma.studio.data.SupabaseChatRepository
import com.google.firebase.auth.FirebaseAuth
import java.util.Collections
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Process-wide helper for call summary logging and quick call replies so calls handled
 * purely from a lock-screen or cold-start notification (without HomeActivity alive)
 * still log cleanly to chat history and deliver quick replies.
 */
object CallHistoryLogger {

    private const val TAG = "CallHistoryLogger"
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val loggedCallIds: MutableSet<String> = Collections.synchronizedSet(
        Collections.newSetFromMap(
            object : LinkedHashMap<String, Boolean>(32, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?) = size > 64
            }
        )
    )

    internal fun formatDurationLabel(durationSec: Int, status: String): String = when (status) {
        "missed" -> "Missed"
        "rejected" -> "Declined"
        "busy" -> "Busy"
        else -> {
            val safe = durationSec.coerceAtLeast(0)
            val m = safe / 60
            val s = safe % 60
            if (m > 0) "${m}m ${s}s" else "${s}s"
        }
    }

    internal fun formatSnippet(callTypeStr: String, durationLabel: String, status: String): String = when (status) {
        "missed" -> "Missed $callTypeStr call"
        "rejected" -> "Declined $callTypeStr call"
        "busy" -> "$callTypeStr call • Busy"
        else -> "$callTypeStr call ended • $durationLabel"
    }

    fun logCallEnded(
        call: CallModel,
        durationSec: Int,
        status: String
    ) {
        val targetRoomId = call.roomId.takeIf { it.isNotBlank() } ?: return
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        // Preserve caller-only ownership to avoid duplicate chat entries from both ends
        if (call.callerId != currentUid) return
        if (call.id.isNotBlank() && !loggedCallIds.add(call.id)) return

        val callTypeStr = if (call.isVideo) "Video" else "Audio"
        val durationStr = formatDurationLabel(durationSec, status)
        val textSnippet = formatSnippet(callTypeStr, durationStr, status)

        appScope.launch {
            try {
                SupabaseChatRepository().sendMessage(
                    roomId = targetRoomId,
                    text = textSnippet,
                    messageType = "call",
                    mediaType = "call",
                    callDuration = durationStr,
                    callType = callTypeStr
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Error logging call history for ${call.id}", e)
            }
        }
    }

    fun sendQuickReply(roomId: String, replyText: String) {
        if (roomId.isBlank() || replyText.isBlank()) return
        appScope.launch {
            try {
                SupabaseChatRepository().sendMessage(
                    roomId = roomId,
                    text = replyText
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to send lock-screen quick call reply", e)
            }
        }
    }
}
