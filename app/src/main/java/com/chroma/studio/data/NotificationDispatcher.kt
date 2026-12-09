package com.chroma.studio.data

import android.util.Log
import com.chroma.studio.model.ChromaNotification
import com.chroma.studio.model.NotificationActionType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Real-time notification dispatcher and management pipeline for ChromaStudio / ChromaMelt.
 * Centralizes dispatching, deleting, reading, and clearing activity notifications in Firestore.
 */
object NotificationDispatcher {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private data class CachedSenderProfile(val displayName: String, val avatarUrl: String, val cachedAtMs: Long)
    private data class CachedPushTarget(
        val fcmToken: String,
        val isBlocked: Boolean,
        val isMuted: Boolean,
        val cachedAtMs: Long
    )

    private const val PUSH_CACHE_TTL_MS = 60_000L
    private val senderProfileCache = java.util.concurrent.ConcurrentHashMap<String, CachedSenderProfile>()
    private val pushTargetCache = java.util.concurrent.ConcurrentHashMap<String, CachedPushTarget>()

    fun clearPushCaches() {
        senderProfileCache.clear()
        pushTargetCache.clear()
    }

    private suspend fun getCachedSenderProfile(uid: String, fallbackName: String?): Pair<String, String> {
        val now = System.currentTimeMillis()
        senderProfileCache[uid]?.let { cached ->
            if (now - cached.cachedAtMs < PUSH_CACHE_TTL_MS) {
                return cached.displayName to cached.avatarUrl
            }
        }
        val actor = try { db.collection("users").document(uid).get().await() } catch (_: Exception) { null }
        val actorName = actor?.getString("displayName")?.ifBlank { null } ?: fallbackName ?: "New message"
        val avatar = actor?.getString("avatarUrl") ?: ""
        senderProfileCache[uid] = CachedSenderProfile(actorName, avatar, now)
        return actorName to avatar
    }

    private suspend fun getCachedPushTarget(meUid: String, targetUid: String, roomId: String): CachedPushTarget {
        val cacheKey = "${meUid}_${targetUid}_$roomId"
        val now = System.currentTimeMillis()
        pushTargetCache[cacheKey]?.let { cached ->
            if (now - cached.cachedAtMs < PUSH_CACHE_TTL_MS) return cached
        }
        val userDoc = try { db.collection("users").document(targetUid).get().await() } catch (_: Exception) { null }
        val token = userDoc?.getString("fcmToken").orEmpty()
        val blocked = (userDoc?.get("blockedUsers") as? List<*>)?.contains(meUid) == true
        val muted = try {
            db.collection("user_chat_prefs").document("${targetUid}_$roomId").get().await()
                .getBoolean("muted") == true
        } catch (_: Exception) { false }
        val resolved = CachedPushTarget(token, blocked, muted, now)
        pushTargetCache[cacheKey] = resolved
        return resolved
    }

    suspend fun preloadChatPushContext(recipientIds: List<String>, roomId: String) = withContext(Dispatchers.IO) {
        val me = auth.currentUser ?: return@withContext
        try {
            val senderJob = async { getCachedSenderProfile(me.uid, me.displayName) }
            val recipientJobs = recipientIds.filter { it.isNotBlank() && it != me.uid }.map { uid ->
                async { getCachedPushTarget(me.uid, uid, roomId) }
            }
            senderJob.await()
            recipientJobs.awaitAll()
        } catch (_: Exception) {}
    }

    /**
     * Dedicated CHAT PUSH: Uses warm in-memory profile/token cache + parallel FCM HTTP v1 dispatch.
     * Automatically skips users who muted the chat or blocked the sender, and purges dead FCM tokens.
     */
    suspend fun sendChatPush(
        recipientIds: List<String>,
        roomId: String,
        groupName: String?,
        body: String,
        messageType: String,
        messageId: String = ""
    ) = withContext(Dispatchers.IO) {
        val me = auth.currentUser ?: return@withContext
        val (actorName, avatar) = getCachedSenderProfile(me.uid, me.displayName)

        recipientIds.filter { it.isNotBlank() && it != me.uid }.map { uid ->
            async {
                try {
                    val target = getCachedPushTarget(me.uid, uid, roomId)
                    if (target.fcmToken.isBlank() || target.isBlocked || target.isMuted) return@async

                    val result = FcmPushSender.sendPushNotification(
                        context = com.chroma.studio.ChromaApp.instance,
                        targetUid = uid,
                        targetFcmToken = target.fcmToken,
                        roomId = roomId,
                        senderId = me.uid,
                        senderName = actorName,
                        messageText = body,
                        avatarUrl = avatar,
                        messageType = messageType,
                        groupName = groupName ?: "",
                        messageId = messageId,
                        notificationType = NotificationActionType.MESSAGE.name,
                        targetId = roomId
                    )
                    if (result == FcmResult.UNREGISTERED) {
                        pushTargetCache.remove("${me.uid}_${uid}_$roomId")
                        db.collection("users").document(uid).update("fcmToken", FieldValue.delete())
                    }
                } catch (e: Exception) {
                    Log.w("NotificationDispatcher", "Chat push to $uid failed: ${e.message}")
                }
            }
        }.awaitAll()
    }

    /**
     * Dispatches a high-priority DATA-ONLY incoming call push to the callee so
     * backgrounded, locked, or other-app sessions trigger IncomingCallNotificationManager immediately.
     */
    suspend fun sendIncomingCallPush(call: com.chroma.studio.webrtc.CallModel) = withContext(Dispatchers.IO) {
        if (call.calleeId.isBlank() || call.id.isBlank()) return@withContext
        try {
            val calleeDoc = db.collection("users").document(call.calleeId).get().await()
            val targetFcmToken = calleeDoc.getString("fcmToken").orEmpty()
            val isBlocked = (calleeDoc.get("blockedUserIds") as? List<*>)?.contains(call.callerId) == true ||
                (calleeDoc.get("blockedUsers") as? List<*>)?.contains(call.callerId) == true
            if (targetFcmToken.isBlank() || isBlocked) return@withContext

            val callerDoc = if (call.callerId.isNotBlank()) {
                try { db.collection("users").document(call.callerId).get().await() } catch (_: Exception) { null }
            } else null
            val callerVerified = (callerDoc?.getBoolean("verified") == true).toString()
            val rawHandle = callerDoc?.getString("username").orEmpty().trim()
            val callerHandle = if (rawHandle.isNotBlank()) {
                if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"
            } else ""

            val result = FcmPushSender.sendCallPushNotification(
                context = com.chroma.studio.ChromaApp.instance,
                targetUid = call.calleeId,
                targetFcmToken = targetFcmToken,
                ttlSeconds = 45,
                dataMap = mapOf(
                    "notificationType" to "INCOMING_CALL",
                    "callId" to call.id,
                    "roomId" to call.roomId,
                    "callerId" to call.callerId,
                    "callerName" to call.callerName,
                    "callerAvatar" to call.callerAvatar,
                    "calleeId" to call.calleeId,
                    "callType" to call.type,
                    "callerVerified" to callerVerified,
                    "callerHandle" to callerHandle,
                    "timestamp" to call.timestamp.toString()
                )
            )
            if (result == FcmResult.UNREGISTERED) {
                db.collection("users").document(call.calleeId).update("fcmToken", FieldValue.delete())
            }
        } catch (e: Exception) {
            Log.w("NotificationDispatcher", "Incoming call push failed: ${e.message}")
        }
    }

    /**
     * Signals the remote participant via FCM push to dismiss/cancel an active or ringing incoming call.
     */
    suspend fun sendCallEndedPush(
        targetUserId: String,
        callId: String,
        status: String = "ended"
    ) = withContext(Dispatchers.IO) {
        if (targetUserId.isBlank() || callId.isBlank()) return@withContext
        try {
            val targetDoc = db.collection("users").document(targetUserId).get().await()
            val targetFcmToken = targetDoc.getString("fcmToken").orEmpty()
            if (targetFcmToken.isBlank()) return@withContext
            FcmPushSender.sendCallPushNotification(
                context = com.chroma.studio.ChromaApp.instance,
                targetUid = targetUserId,
                targetFcmToken = targetFcmToken,
                ttlSeconds = 30,
                dataMap = mapOf(
                    "notificationType" to "CALL_ENDED",
                    "callId" to callId,
                    "callStatus" to status,
                    "timestamp" to System.currentTimeMillis().toString()
                )
            )
        } catch (e: Exception) {
            Log.w("NotificationDispatcher", "Call ended push failed: ${e.message}")
        }
    }

    /**
     * Dispatch an activity notification to a target user.
     * Prevents self-notifications, reads the acting user's profile metadata,
     * and atomically writes the notification payload to `users/{targetUserId}/notifications/{notifId}`.
     */
    suspend fun sendNotification(
        targetUserId: String,
        type: NotificationActionType,
        actionText: String,
        detailText: String? = null,
        targetPreviewUrl: String? = null,
        targetId: String? = null,
        messageType: String = "text"
    ): Boolean = withContext(Dispatchers.IO) {
        val currentUid = auth.currentUser?.uid ?: return@withContext false
        if (targetUserId.isBlank() || targetUserId == currentUid) {
            return@withContext false // Never notify the acting user
        }

        try {
            // Retrieve current user's profile data for rich notification attribution
            val actorDoc = db.collection("users").document(currentUid).get().await()
            val actorName = actorDoc.getString("displayName")?.ifBlank { null }
                ?: auth.currentUser?.displayName
                ?: "Chroma Creator"
            val rawUsername = actorDoc.getString("username")
            val actorHandle = if (!rawUsername.isNullOrBlank()) {
                if (rawUsername.startsWith("@")) rawUsername else "@$rawUsername"
            } else "@user"
            val actorAvatarUrl = actorDoc.getString("avatarUrl")
            val actorGender = actorDoc.getString("gender")
            val isVerified = actorDoc.getBoolean("verified") ?: false

            val notifId = UUID.randomUUID().toString()
            val notification = ChromaNotification(
                id = notifId,
                type = type,
                actorUid = currentUid,
                actorName = actorName,
                actorHandle = actorHandle,
                actorAvatarUrl = actorAvatarUrl,
                actorGender = actorGender,
                isVerified = isVerified,
                actionText = actionText,
                detailText = detailText,
                targetPreviewUrl = targetPreviewUrl,
                timestamp = System.currentTimeMillis(),
                isRead = false,
                targetId = targetId
            )

            db.collection("users")
                .document(targetUserId)
                .collection("notifications")
                .document(notifId)
                .set(notification.toMap())
                .await()

            // Trigger real-time FCM push notification to target device
            try {
                val targetUserDoc = db.collection("users").document(targetUserId).get().await()
                val targetFcmToken = targetUserDoc.getString("fcmToken")
                if (!targetFcmToken.isNullOrBlank()) {
                    val pushTitle = if (type == NotificationActionType.MESSAGE) {
                        if (actionText.contains(" in ")) {
                            val groupName = actionText.substringAfter(" in ")
                            "$actorName in $groupName"
                        } else {
                            actorName
                        }
                    } else "$actorName ($actorHandle)"
                    val pushBody = if (type == NotificationActionType.MENTION) {
                        val snippet = detailText?.trim()?.takeIf { it.isNotBlank() }?.take(100)
                        if (snippet != null) "$actorHandle $actionText: $snippet" else "$actorHandle $actionText"
                    } else {
                        detailText ?: actionText
                    }
                    FcmPushSender.sendPushNotification(
                        context = com.chroma.studio.ChromaApp.instance,
                        targetUid = targetUserId,
                        targetFcmToken = targetFcmToken,
                        roomId = "",
                        senderId = currentUid,
                        senderName = pushTitle,
                        messageText = pushBody,
                        avatarUrl = actorAvatarUrl ?: "",
                        messageType = if (type == NotificationActionType.MESSAGE) messageType else type.name.lowercase(),
                        notificationType = type.name,
                        targetId = targetId ?: "",
                        targetPreviewUrl = targetPreviewUrl ?: "",
                        actorHandle = actorHandle
                    )
                }
            } catch (e: Exception) {
                Log.w("NotificationDispatcher", "Could not trigger FCM push: ${e.message}")
            }

            true
        } catch (e: Exception) {
            Log.e("NotificationDispatcher", "Failed to dispatch notification to $targetUserId", e)
            false
        }
    }

    /**
     * Dispatch an official welcome notification to initialize the activity feed for a new or active user.
     */
    suspend fun sendWelcomeNotification(userId: String): Boolean = withContext(Dispatchers.IO) {
        val currentUid = auth.currentUser?.uid ?: return@withContext false
        if (userId.isBlank()) return@withContext false
        try {
            val notifId = "welcome_$userId"
            val notifRef = db.collection("users").document(userId).collection("notifications").document(notifId)
            val doc = notifRef.get().await()
            if (!doc.exists()) {
                val welcomeNotif = ChromaNotification(
                    id = notifId,
                    type = NotificationActionType.SYSTEM_DROP,
                    actorUid = currentUid,
                    actorName = "Oscellion",
                    actorHandle = "@oscellion",
                    actorAvatarUrl = null,
                    isVerified = true,
                    actionText = "Welcome to Oscellion Studio! Start creating, messaging, and sharing with the global community.",
                    detailText = "Your creative canvas and encrypted messaging studio are ready to explore.",
                    timestamp = System.currentTimeMillis(),
                    isRead = false
                )
                notifRef.set(welcomeNotif.toMap()).await()
            }
            true
        } catch (e: Exception) {
            Log.w("NotificationDispatcher", "Could not create welcome notification: ${e.message}")
            false
        }
    }

    /**
     * Mark all unread notifications as read for a given user.
     */
    suspend fun markAllAsRead(userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        try {
            val col = db.collection("users").document(userId).collection("notifications")
            val snapshot = col.whereEqualTo("isRead", false).limit(200).get().await()
            if (!snapshot.isEmpty) {
                val batch = db.batch()
                snapshot.documents.forEach { doc ->
                    batch.update(doc.reference, "isRead", true)
                }
                batch.commit().await()
            }
            true
        } catch (e: Exception) {
            Log.e("NotificationDispatcher", "Failed to mark all notifications read for $userId", e)
            false
        }
    }

    /**
     * Delete a single notification.
     */
    suspend fun deleteNotification(userId: String, notifId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || notifId.isBlank()) return@withContext false
        try {
            db.collection("users").document(userId)
                .collection("notifications").document(notifId)
                .delete()
                .await()
            true
        } catch (e: Exception) {
            Log.e("NotificationDispatcher", "Failed to delete notification $notifId for $userId", e)
            false
        }
    }

    /**
     * Toggle or update read status for a single notification.
     */
    suspend fun updateNotificationRead(userId: String, notifId: String, isRead: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || notifId.isBlank()) return@withContext false
        try {
            db.collection("users").document(userId)
                .collection("notifications").document(notifId)
                .update("isRead", isRead)
                .await()
            true
        } catch (e: Exception) {
            Log.e("NotificationDispatcher", "Failed to update notification read status for $userId", e)
            false
        }
    }

    /**
     * Clear all notifications for a user in batches.
     */
    suspend fun clearAllNotifications(userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        try {
            val col = db.collection("users").document(userId).collection("notifications")
            val snapshot = col.limit(300).get().await()
            if (!snapshot.isEmpty) {
                val batch = db.batch()
                snapshot.documents.forEach { doc ->
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            true
        } catch (e: Exception) {
            Log.e("NotificationDispatcher", "Failed to clear notifications for $userId", e)
            false
        }
    }

    /**
     * Resolves a list of normalized `@username` handles to distinct Firestore user IDs.
     * Uses `usernames/{handle}` primary lookup with a `users.whereEqualTo("username", handle)` fallback.
     */
    suspend fun resolveUserIdsByUsernames(handles: List<String>): List<String> = withContext(Dispatchers.IO) {
        if (handles.isEmpty()) return@withContext emptyList()
        val currentUid = auth.currentUser?.uid
        val resolved = handles.distinct().map { handle ->
            async {
                try {
                    val usernameDoc = db.collection("usernames").document(handle).get().await()
                    val directUid = usernameDoc.getString("uid")
                    if (!directUid.isNullOrBlank()) return@async directUid

                    val querySnap = db.collection("users")
                        .whereEqualTo("username", handle)
                        .limit(1)
                        .get()
                        .await()
                    querySnap.documents.firstOrNull()?.id
                } catch (_: Exception) {
                    null
                }
            }
        }.awaitAll()

        resolved.filterNotNull()
            .filter { it.isNotBlank() && it != currentUid }
            .distinct()
    }

    /**
     * Extracts `@username` mentions across [texts] and [explicitMentions] and immediately dispatches
     * [NotificationActionType.MENTION] notifications to every resolved mentioned user (excluding self).
     */
    suspend fun dispatchMentionNotifications(
        texts: List<String?>,
        explicitMentions: List<String> = emptyList(),
        previousTexts: List<String?>? = null,
        surface: MentionSurface,
        targetId: String? = null,
        targetPreviewUrl: String? = null,
        customActionText: String? = null,
        detailSnippet: String? = null
    ) = withContext(Dispatchers.IO) {
        auth.currentUser ?: return@withContext
        val candidateHandles = if (previousTexts != null) {
            findNewlyAddedMentions(
                previousTexts = previousTexts,
                newTexts = texts,
                explicitNewMentions = explicitMentions
            )
        } else {
            mergeMentionedUsernames(
                explicitMentions = explicitMentions,
                *texts.toTypedArray()
            )
        }
        if (candidateHandles.isEmpty()) return@withContext

        val targetUids = resolveUserIdsByUsernames(candidateHandles)
        if (targetUids.isEmpty()) return@withContext

        val action = customActionText?.ifBlank { null } ?: surface.actionText
        val resolvedTargetId = when {
            targetId.isNullOrBlank() -> null
            surface.targetPrefix.isNotEmpty() && !targetId.startsWith(surface.targetPrefix) ->
                "${surface.targetPrefix}$targetId"
            else -> targetId
        }
        val cleanSnippet = (detailSnippet ?: texts.firstOrNull { !it.isNullOrBlank() })
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.take(140)

        targetUids.map { uid ->
            async {
                val allowTagging = try {
                    val uDoc = db.collection("users").document(uid).get().await()
                    uDoc.getBoolean("allowTagging") ?: true
                } catch (_: Exception) { true }
                if (!allowTagging) return@async false
                sendNotification(
                    targetUserId = uid,
                    type = NotificationActionType.MENTION,
                    actionText = action,
                    detailText = cleanSnippet,
                    targetPreviewUrl = targetPreviewUrl,
                    targetId = resolvedTargetId
                )
            }
        }.awaitAll()
    }

    /**
     * Immediately notifies users invited to collaborate on a Post or Flash.
     */
    suspend fun dispatchCollabInviteNotifications(
        invitedUids: List<String>,
        postId: String,
        isFlash: Boolean,
        previewUrl: String? = null,
        titleSnippet: String? = null
    ) = withContext(Dispatchers.IO) {
        val currentUid = auth.currentUser?.uid ?: return@withContext
        val targets = invitedUids.filter { it.isNotBlank() && it != currentUid }.distinct()
        if (targets.isEmpty() || postId.isBlank()) return@withContext

        val actionText = if (isFlash) {
            "invited you to collaborate on a Flash"
        } else {
            "invited you to collaborate on a post"
        }
        val targetId = if (isFlash) "collab_flash:$postId" else "collab:$postId"
        val cleanDetail = titleSnippet?.trim()?.takeIf { it.isNotBlank() }?.take(120)

        targets.map { uid ->
            async {
                sendNotification(
                    targetUserId = uid,
                    type = NotificationActionType.PROJECT_COLLAB,
                    actionText = actionText,
                    detailText = cleanDetail,
                    targetPreviewUrl = previewUrl,
                    targetId = targetId
                )
            }
        }.awaitAll()
    }

    /**
     * Notifies the primary creator when an invited collaborator accepts or declines.
     */
    suspend fun dispatchCollabResponseNotification(
        creatorUid: String,
        postId: String,
        isFlash: Boolean,
        accepted: Boolean,
        previewUrl: String? = null
    ) = withContext(Dispatchers.IO) {
        val currentUid = auth.currentUser?.uid ?: return@withContext
        if (creatorUid.isBlank() || creatorUid == currentUid || postId.isBlank()) return@withContext
        val targetId = if (isFlash) "collab_flash:$postId" else "collab:$postId"
        sendNotification(
            targetUserId = creatorUid,
            type = NotificationActionType.PROJECT_COLLAB,
            actionText = if (accepted) "accepted your collaboration invite" else "declined your collaboration invite",
            targetPreviewUrl = previewUrl,
            targetId = targetId
        )
    }
}
