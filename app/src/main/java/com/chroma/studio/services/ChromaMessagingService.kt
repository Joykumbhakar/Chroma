package com.chroma.studio.services

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import android.util.Log
import com.chroma.studio.ChatInAppEvent
import com.chroma.studio.ChatNotificationBuilder
import com.chroma.studio.ChatStateManager
import com.chroma.studio.data.SupabaseChatRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

open class ChromaMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "ChromaMessagingService"
        private val seenMessageIds = object : LinkedHashMap<String, Boolean>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?) = size > 50
        }

        fun syncTokenForCurrentUser() {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
            try {
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        if (!token.isNullOrBlank()) {
                            FirebaseFirestore.getInstance().collection("users").document(uid)
                                .set(mapOf("fcmToken" to token, "lastTokenUpdate" to System.currentTimeMillis()), SetOptions.merge())
                                .addOnSuccessListener { Log.d(TAG, "FCM token synced for $uid") }
                        }
                    }
                    .addOnFailureListener { e -> Log.w(TAG, "Failed to retrieve FCM token", e) }
            } catch (e: Exception) {
                Log.e(TAG, "Error syncing FCM token", e)
            }
        }

        fun isActivityCategoryAllowed(context: android.content.Context, typeStr: String): Boolean {
            val prefs = context.getSharedPreferences("oscellion_notif_prefs", android.content.Context.MODE_PRIVATE)
            if (prefs.getBoolean("quiet_mode_enabled", false)) return false
            if (!prefs.getBoolean("push_notifications_enabled", true)) return false
            val key = when (typeStr.uppercase()) {
                "LIKE", "LIKE_COMMENT", "STORY_LIKE", "STORY_REACTION" -> "notif_likes"
                "COMMENT", "REPLY", "STORY_REPLY" -> "notif_comments"
                "FOLLOW", "FOLLOW_REQUEST" -> "notif_follows"
                "MENTION" -> "notif_mentions"
                "REMIX" -> "notif_remixes"
                "SYSTEM_DROP" -> "notif_drops"
                "PROJECT_EXPORT" -> "notif_project_exports"
                "PROJECT_COLLAB" -> "notif_project_collab"
                else -> return true
            }
            return if (prefs.contains(key)) {
                prefs.getBoolean(key, true)
            } else {
                context.getSharedPreferences("chat_ui_preferences", android.content.Context.MODE_PRIVATE)
                    .getBoolean(key, true)
            }
        }

        fun isNotifSoundEnabled(context: android.content.Context): Boolean {
            val prefs = context.getSharedPreferences("oscellion_notif_prefs", android.content.Context.MODE_PRIVATE)
            return if (prefs.contains("notif_sounds")) {
                prefs.getBoolean("notif_sounds", true)
            } else {
                context.getSharedPreferences("chat_ui_preferences", android.content.Context.MODE_PRIVATE)
                    .getBoolean("notif_sounds", true)
            }
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .set(mapOf("fcmToken" to token, "lastTokenUpdate" to System.currentTimeMillis()), SetOptions.merge())
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        handleMessagePayload(remoteMessage)
    }

    /** Runs a short network call to completion before the service is allowed to die. */
    private fun runBounded(block: suspend () -> Unit) {
        try {
            runBlocking { withTimeoutOrNull(5_000) { block() } }
        } catch (e: Exception) {
            Log.w(TAG, "Bounded task failed: ${e.message}")
        }
    }

    private fun handleMessagePayload(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        if (data.isEmpty() && remoteMessage.notification == null) return

        val pushKind = com.chroma.studio.chat.data.FcmPayloadClassifier.classify(data)
        if (pushKind == com.chroma.studio.chat.data.FcmPushKind.APP_UPDATE) {
            com.chroma.studio.data.AppUpdateManager.handleRemotePushPayload(applicationContext, data)
            return
        }

        if (pushKind == com.chroma.studio.chat.data.FcmPushKind.CALL_SIGNAL_UPDATE) {
            val callId = data["callId"].orEmpty()
            val callStatus = data["callStatus"] ?: "ended"
            if (callId.isNotBlank()) {
                com.chroma.studio.webrtc.IncomingCallNotificationManager.cancelIncomingCallNotification(this, callId)
                com.chroma.studio.webrtc.CallManager.getInstance(this)
                    .handleRemoteCallCancelledFromPush(callId, callStatus)
            }
            return
        }

        if (pushKind == com.chroma.studio.chat.data.FcmPushKind.INCOMING_CALL) {
            handleIncomingCallPush(data)
            return
        }

        val senderId = data["senderId"] ?: data["sender_id"] ?: data["userId"] ?: ""
        val recipientId = data["recipientId"] ?: data["recipient_id"] ?: ""
        val roomId = data["roomId"] ?: data["room_id"] ?: ""
        val targetId = data["targetId"] ?: roomId
        val notificationType = (data["notificationType"] ?: data["type"] ?: "").uppercase()
        val messageType = data["messageType"] ?: data["message_type"] ?: "text"
        val groupName = data["groupName"] ?: ""
        val messageId = data["messageId"] ?: ""
        val senderName = data["senderName"] ?: data["sender_name"] ?: data["title"]
            ?: remoteMessage.notification?.title
            ?: if (pushKind == com.chroma.studio.chat.data.FcmPushKind.CHAT_MESSAGE) "New Message" else "Oscellion"
        val rawBody = data["body"] ?: data["text"] ?: data["message"] ?: remoteMessage.notification?.body ?: ""
        val body = when {
            rawBody.isNotBlank() -> rawBody
            pushKind == com.chroma.studio.chat.data.FcmPushKind.SOCIAL_ACTIVITY -> "New activity on Oscellion"
            messageType == "audio" || messageType == "voice" -> "🎤 Voice message"
            messageType == "video" -> "🎥 Sent a video"
            messageType == "image" -> "📷 Sent a photo"
            messageType == "file" -> "📎 Sent a file"
            else -> "You have a new message."
        }
        val avatarUrl = data["avatarUrl"] ?: data["avatar_url"] ?: data["senderAvatar"] ?: ""

        // De-duplicate (FCM can redeliver the same payload)
        val dedupToken = messageId.ifBlank { "${pushKind.name}:${notificationType}:${senderId}:${targetId}:${body.hashCode()}" }
        if (dedupToken.isNotBlank()) {
            synchronized(seenMessageIds) {
                if (seenMessageIds.containsKey(dedupToken)) return
                seenMessageIds[dedupToken] = true
            }
        }

        val currentUserId = ChatStateManager.currentUserId.value ?: FirebaseAuth.getInstance().currentUser?.uid

        // Rule 1: own action -> nothing
        if (senderId.isNotBlank() && currentUserId != null && senderId == currentUserId) return

        val isForeground = ChatStateManager.isAppInForeground.value
        val notifPrefs = getSharedPreferences("oscellion_notif_prefs", MODE_PRIVATE)
        val quietMode = notifPrefs.getBoolean("quiet_mode_enabled", false)
        val masterPushEnabled = notifPrefs.getBoolean("push_notifications_enabled", true)

        // Route non-chat pushes (Like, Follow, Comment, Remix, Mention, etc.) cleanly away from chat notifications
        if (pushKind == com.chroma.studio.chat.data.FcmPushKind.SOCIAL_ACTIVITY) {
            if (quietMode || !masterPushEnabled || isForeground || !isActivityCategoryAllowed(this, notificationType)) {
                // In foreground, HomeActivity's real-time notifications listener renders the proper typed Dynamic Island
                // (Like / Follow / Comment / Remix / StoryReaction), never a Chat bubble.
                return
            }
            ChatNotificationBuilder.showActivityNotification(
                context = this,
                notificationType = notificationType,
                senderId = senderId,
                senderName = senderName,
                body = body,
                avatarUrl = avatarUrl,
                targetId = targetId
            )
            return
        }

        val pushTs = data["timestamp"]?.toLongOrNull()
            ?: data["sentAt"]?.toLongOrNull()
            ?: System.currentTimeMillis()

        val isUserViewingThisChat = ChatStateManager.isChatScreenVisible(roomId) ||
            ChatStateManager.isChatActive(recipientId = senderId.ifBlank { recipientId }, roomId = roomId)

        // Rule 2: foreground + actively viewing this exact chat -> no popup, cancel notifications, mark read (also sets delivered)
        if (isForeground && isUserViewingThisChat) {
            if (roomId.isNotBlank()) {
                ChatNotificationBuilder.cancelForRoom(
                    context = applicationContext,
                    roomId = roomId,
                    senderId = senderId,
                    latestReadMessageId = messageId.ifBlank { null },
                    latestReadMessageTs = pushTs
                )
                if (currentUserId != null) {
                    try {
                        com.chroma.studio.chat.data.ChatLocalCacheManager.markRoomReadLocally(
                            context = applicationContext,
                            roomId = roomId,
                            latestMessageTimestampMs = pushTs,
                            latestMessageId = messageId.ifBlank { null },
                            userId = currentUserId
                        )
                    } catch (_: Exception) {}
                }
                runBounded {
                    SupabaseChatRepository().markAsRead(roomId)
                }
            }
            return
        }

        // Ignore delayed FCM pushes for messages already seen/read or already processed in local cache
        if (currentUserId != null && roomId.isNotBlank()) {
            val alreadyProcessedOrRead = try {
                com.chroma.studio.chat.data.ChatLocalCacheManager.isPushAlreadyProcessedOrSeen(
                    context = applicationContext,
                    roomId = roomId,
                    messageId = messageId.ifBlank { null },
                    timestampMs = pushTs,
                    userId = currentUserId
                )
            } catch (_: Exception) { false }
            if (alreadyProcessedOrRead) return
        }

        // Check DM push preference
        val dmPushEnabled = notifPrefs.getBoolean("push_notifications_dm", true)

        // Check locked & hidden chats using the canonical security SharedPreferences file
        val secPrefs = getSharedPreferences("chroma_chat_security_prefs", MODE_PRIVATE)
        val lockedIds = secPrefs.getStringSet("locked_chat_ids", emptySet()) ?: emptySet()
        val hiddenIds = secPrefs.getStringSet("hidden_chat_ids", emptySet()) ?: emptySet()
        val isLocked = (roomId.isNotBlank() && (roomId in lockedIds || roomId in hiddenIds)) ||
            (senderId.isNotBlank() && (senderId in lockedIds || senderId in hiddenIds))

        // Pre-write incoming push message & room preview into local SQLite + L1 RAM
        // so opening the app or tapping the notification shows the message on Frame 0.
        if (!isLocked && currentUserId != null && roomId.isNotBlank()) {
            try {
                if (messageId.isNotBlank()) {
                    val cachedMsg = com.chroma.studio.model.ChatMessage(
                        id = messageId,
                        senderId = senderId,
                        text = body,
                        messageType = messageType,
                        timestamp = pushTs,
                        isDelivered = true
                    )
                    com.chroma.studio.chat.data.ChatLocalCacheManager.appendOrUpdateMessage(
                        context = applicationContext,
                        roomId = roomId,
                        message = cachedMsg,
                        userId = currentUserId
                    )
                }
                com.chroma.studio.chat.data.ChatLocalCacheManager.updateRoomOnIncomingPush(
                    context = applicationContext,
                    roomId = roomId,
                    senderId = senderId,
                    lastMessagePreview = body,
                    timestamp = pushTs,
                    messageId = messageId.ifBlank { null },
                    incrementUnread = true,
                    userId = currentUserId
                )
            } catch (_: Exception) {}
        }

        if (quietMode || !masterPushEnabled || !dmPushEnabled) {
            if (roomId.isNotBlank()) runBounded { SupabaseChatRepository().markAsDelivered(roomId, messageId.ifBlank { null }) }
            return
        }

        val inAppEvent = ChatInAppEvent(
            roomId = roomId,
            senderId = senderId,
            senderName = if (isLocked) "Locked Chat" else if (groupName.isNotBlank()) "$senderName in $groupName" else senderName,
            messageText = if (isLocked) "New message" else body,
            avatarUrl = if (isLocked) "" else avatarUrl,
            timestamp = pushTs,
            messageId = messageId
        )

        // Rule 3: foreground, different screen -> in-app Dynamic Island overlay (sound is played once by IosDynamicIslandHost)
        if (isForeground) {
            ChatStateManager.emitInAppEvent(inAppEvent)
            if (com.chroma.studio.ui.components.DynamicIslandManager.isSuppressed) {
                com.chroma.studio.chat.sound.SoundManager.playNotification(this)
            }
            if (roomId.isNotBlank()) runBounded { SupabaseChatRepository().markAsDelivered(roomId, messageId.ifBlank { null }) }
            return
        }

        // Rule 4: background / killed / locked -> deduplicate against HomeActivity Firestore listener before WhatsApp-style heads-up popup.
        if (!ChatStateManager.markAndCheckEventNotDuplicate(inAppEvent.canonicalKey())) {
            if (roomId.isNotBlank()) runBounded { SupabaseChatRepository().markAsDelivered(roomId, messageId.ifBlank { null }) }
            return
        }
        ChatNotificationBuilder.showHeadsUpNotification(
            context = this,
            roomId = roomId,
            senderId = senderId,
            senderName = senderName,
            messageText = body,
            avatarUrl = avatarUrl,
            isLocked = isLocked,
            groupName = groupName,
            messageType = messageType,
            messageId = messageId,
            messageTimestampMs = pushTs
        )
        if (roomId.isNotBlank()) runBounded { SupabaseChatRepository().markAsDelivered(roomId, messageId.ifBlank { null }) }
    }

    private fun handleIncomingCallPush(data: Map<String, String>) {
        val callId = data["callId"].orEmpty()
        if (callId.isBlank()) return

        val callerId = data["callerId"] ?: data["senderId"] ?: ""
        val currentUserId = ChatStateManager.currentUserId.value ?: FirebaseAuth.getInstance().currentUser?.uid
        if (callerId.isNotBlank() && currentUserId != null && callerId == currentUserId) return

        val pushTs = data["timestamp"]?.toLongOrNull() ?: System.currentTimeMillis()
        if (!com.chroma.studio.webrtc.isIncomingCallPushFresh(pushTs, System.currentTimeMillis())) return

        synchronized(seenMessageIds) {
            val dedupKey = "call:$callId"
            if (seenMessageIds.containsKey(dedupKey)) return
            seenMessageIds[dedupKey] = true
        }

        val notifPrefs = getSharedPreferences("oscellion_notif_prefs", MODE_PRIVATE)
        if (notifPrefs.getBoolean("quiet_mode_enabled", false)) return

        val call = com.chroma.studio.webrtc.CallModel(
            id = callId,
            roomId = data["roomId"].orEmpty(),
            callerId = callerId,
            callerName = data["callerName"] ?: data["senderName"] ?: "Oscellion User",
            callerAvatar = data["callerAvatar"] ?: data["avatarUrl"] ?: "",
            calleeId = data["calleeId"] ?: currentUserId.orEmpty(),
            type = data["callType"] ?: "audio",
            status = "ringing",
            timestamp = pushTs
        )

        val callerHandle = data["callerHandle"].orEmpty()
        val isVerified = data["callerVerified"]?.toBooleanStrictOrNull() ?: false

        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isScreenInteractive = powerManager?.isInteractive ?: true
        val isDeviceLocked = keyguardManager?.isKeyguardLocked ?: false

        val cpuWakeLock = try {
            powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "oscellion:fcm_incoming_call_wake")
                ?.apply { acquire(12_000L) }
        } catch (_: Throwable) {
            null
        }

        val callManager = com.chroma.studio.webrtc.CallManager.getInstance(applicationContext)
        callManager.presentIncomingCallFromPush(call)

        if (!isScreenInteractive || isDeviceLocked) {
            ChatNotificationBuilder.wakeUpScreen(applicationContext)
        }

        if (com.chroma.studio.webrtc.shouldDispatchSystemCallAlert(
                isAppForeground = ChatStateManager.isAppInForeground.value,
                isScreenInteractive = isScreenInteractive,
                isDeviceLocked = isDeviceLocked,
                isHomeCallHostActive = ChatStateManager.isHomeCallHostActive.value
            )
        ) {
            com.chroma.studio.webrtc.IncomingCallNotificationManager.showIncomingCallNotification(
                context = this,
                call = call,
                callerHandle = callerHandle,
                isVerified = isVerified
            )
        }

        // Concurrently validate Firestore state while holding bounded CPU wake lock against Doze
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val remoteCall = withTimeoutOrNull(7_000L) {
                    com.chroma.studio.webrtc.CallSignalingClient().getCall(callId)
                }
                if (remoteCall != null) {
                    if (remoteCall.status !in listOf("calling", "ringing")) {
                        com.chroma.studio.webrtc.IncomingCallNotificationManager.cancelIncomingCallNotification(
                            applicationContext,
                            callId
                        )
                        callManager.handleRemoteCallCancelledFromPush(callId, remoteCall.status)
                    } else {
                        callManager.presentIncomingCallFromPush(remoteCall)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    if (cpuWakeLock?.isHeld == true) cpuWakeLock.release()
                } catch (_: Throwable) {}
            }
        }
    }
}
