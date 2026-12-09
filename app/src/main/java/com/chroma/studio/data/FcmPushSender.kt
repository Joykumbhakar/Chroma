package com.chroma.studio.data

import android.content.Context
import android.util.Log
import com.chroma.studio.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class FcmResult { SENT, FAILED, UNREGISTERED }

/**
 * Authenticated backend FCM dispatcher.
 *
 * All OAuth2 / Firebase Admin signing stays strictly on the server (`/api/push/dispatch`)
 * verified by the caller's Firebase ID token. Zero service account keys are shipped in the APK.
 */
object FcmPushSender {
    private const val TAG = "FcmPushSender"
    private const val DEFAULT_DISPATCH_URL = "https://oscellion.vercel.app/api/push/dispatch"

    private fun resolveDispatchUrl(): String =
        runCatching { BuildConfig.PUSH_DISPATCH_URL }
            .getOrNull()
            ?.takeIf { it.startsWith("https://") }
            ?: DEFAULT_DISPATCH_URL

    /** Retained as a lightweight no-op warmup hook so existing startup calls remain safe. */
    fun init(context: Context) {
        // No local key material loaded; auth uses per-user Firebase ID tokens.
    }

    /** Pre-fetches the current user's cached Firebase ID token when signed in. */
    suspend fun warmup(context: Context) = withContext(Dispatchers.IO) {
        try {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()
        } catch (_: Exception) {}
    }

    private suspend fun postDispatch(
        targetUid: String,
        notificationType: String,
        roomId: String = "",
        ttlSeconds: Int? = null,
        dataMap: Map<String, String>
    ): FcmResult = withContext(Dispatchers.IO) {
        if (targetUid.isBlank()) return@withContext FcmResult.FAILED
        val currentUser = FirebaseAuth.getInstance().currentUser ?: return@withContext FcmResult.FAILED
        val idToken = try {
            currentUser.getIdToken(false).await()?.token
        } catch (e: Exception) {
            Log.w(TAG, "Unable to fetch Firebase ID token for push dispatch: ${e.message}")
            null
        } ?: return@withContext FcmResult.FAILED

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(resolveDispatchUrl()).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 8000
                readTimeout = 8000
            }

            val payload = JSONObject().apply {
                put("targetUid", targetUid)
                put("notificationType", notificationType)
                if (roomId.isNotBlank()) put("roomId", roomId)
                if (ttlSeconds != null) put("ttlSeconds", ttlSeconds)
                put("data", JSONObject().apply {
                    dataMap.forEach { (k, v) -> put(k, v) }
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(payload.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val bodyText = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            if (code in 200..299) {
                val resp = runCatching { JSONObject(bodyText) }.getOrNull()
                val status = resp?.optString("status").orEmpty()
                return@withContext if (status == "UNREGISTERED") FcmResult.UNREGISTERED else FcmResult.SENT
            }
            Log.w(TAG, "Push dispatch returned HTTP $code: $bodyText")
            FcmResult.FAILED
        } catch (e: Exception) {
            Log.w(TAG, "Push dispatch failed cleanly: ${e.message}")
            FcmResult.FAILED
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Dispatches a DATA-ONLY high-priority notification through the verified backend endpoint.
     */
    suspend fun sendPushNotification(
        context: Context,
        targetUid: String = "",
        targetFcmToken: String = "",
        roomId: String,
        senderId: String,
        senderName: String,
        messageText: String,
        avatarUrl: String = "",
        messageType: String = "text",
        groupName: String = "",
        messageId: String = "",
        notificationType: String = "MESSAGE",
        targetId: String = roomId,
        targetPreviewUrl: String = "",
        actorHandle: String = ""
    ): FcmResult {
        if (targetUid.isBlank()) return FcmResult.FAILED
        val isChat = notificationType.equals("MESSAGE", ignoreCase = true)
        val body = when {
            messageText.isNotBlank() -> messageText
            !isChat -> "New notification"
            messageType == "audio" || messageType == "voice" -> "🎤 Voice message"
            messageType == "video" -> "🎥 Sent a video"
            messageType == "image" -> "📷 Sent a photo"
            messageType == "file" -> "📎 Sent a file"
            messageType == "location" -> "📍 Shared a location"
            else -> "New message"
        }

        val data = linkedMapOf(
            "notificationType" to notificationType,
            "roomId" to if (isChat) roomId else "",
            "targetId" to targetId,
            "targetPreviewUrl" to targetPreviewUrl,
            "actorHandle" to actorHandle,
            "senderId" to senderId,
            "senderName" to senderName,
            "groupName" to groupName,
            "title" to if (isChat && groupName.isNotBlank()) "$senderName in $groupName" else senderName,
            "body" to body,
            "message" to body,
            "avatarUrl" to avatarUrl,
            "messageType" to messageType,
            "messageId" to messageId,
            "sentAt" to System.currentTimeMillis().toString()
        )
        return postDispatch(
            targetUid = targetUid,
            notificationType = notificationType,
            roomId = if (isChat) roomId else "",
            ttlSeconds = 86400,
            dataMap = data
        )
    }

    /**
     * Dispatches an ultra-low-TTL, high-priority DATA-ONLY incoming/ended call signal via backend.
     */
    suspend fun sendCallPushNotification(
        context: Context,
        targetUid: String = "",
        targetFcmToken: String = "",
        ttlSeconds: Int = 45,
        dataMap: Map<String, String>
    ): FcmResult {
        val resolvedTarget = targetUid.ifBlank { dataMap["calleeId"].orEmpty() }
        if (resolvedTarget.isBlank()) return FcmResult.FAILED
        val notifType = dataMap["notificationType"] ?: "INCOMING_CALL"
        return postDispatch(
            targetUid = resolvedTarget,
            notificationType = notifType,
            roomId = dataMap["roomId"].orEmpty(),
            ttlSeconds = ttlSeconds,
            dataMap = dataMap
        )
    }
}
