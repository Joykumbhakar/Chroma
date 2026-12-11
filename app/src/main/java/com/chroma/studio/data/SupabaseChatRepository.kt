package com.chroma.studio.data

import android.util.Log
import com.chroma.studio.model.ChatMessage
import com.chroma.studio.model.ChatRoom
import com.chroma.studio.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.map
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import io.github.jan.supabase.postgrest.query.Order

data class ObservedMessagesBatch(
    val messages: List<ChatMessage>,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean,
    val rawServerCount: Int,
    val minRawTimestamp: Long?
)

/**
 * Advanced Chat Repository using Supabase for PostgreSQL Messages & Firebase for Auth/Profiles.
 */
class SupabaseChatRepository {
    private val client = SupabaseClient.client
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // We still use Firebase for profiles and room metadata temporarily, or move it all to Supabase.
    // For this hybrid approach:
    // Firebase: ChatRoom metadata (last message, unread count), Users
    // Supabase: Messages table (for heavy writing and reading with real-time sockets)

    private val chatsCollection = firestore.collection("chats")
    private val usersCollection = firestore.collection("users")
    private val pushScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // High-performance in-memory cache to eliminate repeated Firestore round-trips when sending messages
    private val roomParticipantsCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private val roomGroupNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val roomIsGroupCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    private val userPublicKeyCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val decryptedMessageCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val roomDeletedAtCache = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val roomDisappearingHoursCache = java.util.concurrent.ConcurrentHashMap<String, Int>()
    @Volatile
    private var syncedPublicKeyUserId: String? = null

    private val _archivedChats = kotlinx.coroutines.flow.MutableStateFlow<List<ChatRoom>>(emptyList())
    val archivedChatsFlow: kotlinx.coroutines.flow.StateFlow<List<ChatRoom>> = _archivedChats

    fun clearCaches() {
        roomParticipantsCache.clear()
        roomGroupNameCache.clear()
        roomIsGroupCache.clear()
        userPublicKeyCache.clear()
        decryptedMessageCache.clear()
        roomDeletedAtCache.clear()
        roomDisappearingHoursCache.clear()
        _archivedChats.value = emptyList()
        syncedPublicKeyUserId = null
        NotificationDispatcher.clearPushCaches()
    }

    /** Pre-warms room participants, RSA public keys, FCM token & push metadata in parallel when opening a room. */
    suspend fun prefetchRoomMetadata(roomId: String, knownParticipants: List<String>? = null) = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext
        try {
            val participants = knownParticipants?.takeIf { it.isNotEmpty() }
                ?: roomParticipantsCache[roomId]
                ?: run {
                    val snap = chatsCollection.document(roomId).get().await()
                    val room = snap.toChatRoomSafe()
                    if (room != null) {
                        roomParticipantsCache[roomId] = room.participants
                        roomIsGroupCache[roomId] = room.isGroup
                        if (!room.name.isNullOrBlank()) roomGroupNameCache[roomId] = room.name
                        room.participants
                    } else emptyList()
                }
            if (participants.isNotEmpty()) {
                roomParticipantsCache[roomId] = participants
            }

            // Ensure current user's publicKey is synced at most once per session
            if (syncedPublicKeyUserId != uid) {
                val myPubKey = com.chroma.studio.utils.CryptoHelper.getPublicKeyBase64()
                if (myPubKey.isNotEmpty()) {
                    syncedPublicKeyUserId = uid
                    usersCollection.document(uid).update("publicKey", myPubKey)
                }
            }

            val others = participants.filter { it != uid }
            coroutineScope {
                val pushPrep = async { NotificationDispatcher.preloadChatPushContext(others, roomId) }
                val fcmWarmup = async { FcmPushSender.warmup(com.chroma.studio.ChromaApp.instance) }
                val keyJobs = others.filter { userPublicKeyCache[it].isNullOrEmpty() }.map { pid ->
                    async {
                        try {
                            val fetchedKey = usersCollection.document(pid).get().await().getString("publicKey")
                            if (!fetchedKey.isNullOrEmpty()) userPublicKeyCache[pid] = fetchedKey
                        } catch (_: Exception) {}
                    }
                }
                pushPrep.await()
                fcmWarmup.await()
                keyJobs.awaitAll()
            }
        } catch (_: Exception) {}
    }

    private fun getChatRoomId(uid1: String, uid2: String): String {
        return if (uid1 < uid2) "${uid1}_$uid2" else "${uid2}_$uid1"
    }

    suspend fun getOrCreateChatRoom(otherUserId: String): ChatRoom? = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext null
        val roomId = getChatRoomId(currentUser.uid, otherUserId)

        try {
            val doc = chatsCollection.document(roomId).get().await()
            if (doc.exists()) {
                val room = doc.toChatRoomSafe()
                // If the current user previously deleted this chat, un-delete so it reappears
                // but keep the deletedAt timestamp so old messages remain hidden
                if (room != null && room.deletedBy.contains(currentUser.uid)) {
                    chatsCollection.document(roomId).update(
                        "deletedBy", com.google.firebase.firestore.FieldValue.arrayRemove(currentUser.uid)
                    ).await()
                    val res = room.copy(
                        deletedBy = room.deletedBy - currentUser.uid
                    )
                    roomParticipantsCache[res.id] = res.participants
                    return@withContext res
                }
                if (room != null) {
                    roomParticipantsCache[room.id] = room.participants
                }
                room
            } else {
                val newRoom = ChatRoom(
                    id = roomId,
                    participants = listOf(currentUser.uid, otherUserId),
                    lastMessage = "",
                    lastMessageTime = System.currentTimeMillis(),
                    unreadCount = mapOf(currentUser.uid to 0, otherUserId to 0)
                )
                chatsCollection.document(roomId).set(newRoom).await()
                roomParticipantsCache[newRoom.id] = newRoom.participants
                newRoom
            }
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error getting/creating chat room", e)
            null
        }
    }

    suspend fun toggleFavorite(roomId: String, userId: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        try {
            val update = if (isFavorite) {
                FieldValue.arrayUnion(userId)
            } else {
                FieldValue.arrayRemove(userId)
            }
            chatsCollection.document(roomId).update("favoritedBy", update).await()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error toggling favorite status", e)
        }
    }

    suspend fun createGroup(
        groupName: String,
        groupDescription: String? = null,
        participantIds: List<String>,
        imageUrl: String? = null,
        preGeneratedId: String? = null,
        onlyAdminsCanPost: Boolean = false,
        coAdminIds: List<String> = emptyList(),
        disappearingHours: Int = 0,
        inviteCode: String? = null,
        isPublicGroup: Boolean = false,
        editInfoAdminsOnly: Boolean = true,
        welcomeMessage: String? = null
    ): ChatRoom? = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext null
        val roomId = preGeneratedId ?: "group_${java.util.UUID.randomUUID()}"

        try {
            val allUsers = (participantIds + currentUser.uid).filter { it.isNotBlank() }.distinct()
            val allAdmins = (listOf(currentUser.uid) + coAdminIds).filter { it in allUsers }.distinct()
            val unreadMap = allUsers.associateWith { 0 }
            val cleanWelcome = welcomeMessage?.trim()?.takeIf { it.isNotBlank() }
            val initMsgText = cleanWelcome?.let { "👋 Welcome to $groupName! $it" } ?: "Group created"

            val newRoom = ChatRoom(
                id = roomId,
                name = groupName,
                groupDescription = groupDescription,
                isGroup = true,
                avatarUrl = imageUrl,
                participants = allUsers,
                admins = allAdmins,
                createdBy = currentUser.uid,
                lastMessage = initMsgText,
                lastMessageTime = System.currentTimeMillis(),
                unreadCount = unreadMap,
                onlyAdminsCanPost = onlyAdminsCanPost,
                disappearingHours = disappearingHours,
                inviteCode = inviteCode,
                isPublicGroup = isPublicGroup,
                editInfoAdminsOnly = editInfoAdminsOnly
            )
            chatsCollection.document(roomId).set(newRoom).await()
            roomParticipantsCache[newRoom.id] = newRoom.participants
            if (disappearingHours > 0) roomDisappearingHoursCache[newRoom.id] = disappearingHours
            sendMessage(roomId, initMsgText, messageType = "system")
            newRoom
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error creating group", e)
            null
        }
    }

    private data class PayloadEncryptionResult(
        val text: String,
        val iv: String,
        val encryptedKeys: Map<String, String>,
        val e2eeVersion: Int
    )

    suspend fun ensurePublicKeySynced() {
        val currentUserId = auth.currentUser?.uid ?: return
        if (syncedPublicKeyUserId == currentUserId) return
        try {
            val myPubKey = com.chroma.studio.utils.CryptoHelper.getPublicKeyBase64()
            if (myPubKey.isNotEmpty()) {
                usersCollection.document(currentUserId).update("publicKey", myPubKey).await()
                syncedPublicKeyUserId = currentUserId
            }
        } catch (_: Exception) {}
    }

    private suspend fun encryptPayload(
        roomId: String,
        text: String,
        currentUserId: String
    ): PayloadEncryptionResult {
        if (text.isBlank()) return PayloadEncryptionResult(text, "", emptyMap(), 1)
        return try {
            val aesKey = com.chroma.studio.utils.CryptoHelper.generateAESKey()
            val aesBytes = aesKey.encoded
            val compressedPlain = if (text.startsWith("[POLL]:") || text.length >= 160) {
                com.chroma.studio.utils.DataCompressionUtils.compressText(text)
            } else {
                text
            }
            val (encryptedMsg, iv) = com.chroma.studio.utils.CryptoHelper.encryptMessageWithAES(compressedPlain, aesKey)

            val encryptedKeysMap = mutableMapOf<String, String>()
            val myPubKey = com.chroma.studio.utils.CryptoHelper.getPublicKeyBase64()

            // Always encrypt for current user with their active local public key; only sync once per session
            if (myPubKey.isNotEmpty()) {
                val myEncKey = com.chroma.studio.utils.CryptoHelper.encryptAESKeyWithRSA(aesBytes, myPubKey)
                if (myEncKey.isNotEmpty()) encryptedKeysMap[currentUserId] = myEncKey
                if (syncedPublicKeyUserId != currentUserId) {
                    syncedPublicKeyUserId = currentUserId
                    usersCollection.document(currentUserId).update("publicKey", myPubKey)
                }
            }

            // Retrieve room participants using high-speed in-memory cache
            val participants = roomParticipantsCache[roomId] ?: run {
                val roomSnapshot = chatsCollection.document(roomId).get().await()
                val room = roomSnapshot.toChatRoomSafe()
                if (room != null) {
                    roomParticipantsCache[roomId] = room.participants
                    roomIsGroupCache[roomId] = room.isGroup
                    if (!room.name.isNullOrBlank()) roomGroupNameCache[roomId] = room.name
                    room.participants
                } else emptyList()
            }

            val others = participants.filter { it != currentUserId }
            val missingKeys = others.filter { userPublicKeyCache[it].isNullOrEmpty() }
            val webKeyByUid = mutableMapOf<String, String>()
            if (missingKeys.isNotEmpty()) {
                // Parallel fetch with short timeout so missing keys never stall message sending
                withTimeoutOrNull(1500L) {
                    coroutineScope {
                        missingKeys.map { participantId ->
                            async {
                                try {
                                    val uDoc = usersCollection.document(participantId).get().await()
                                    val fetchedKey = uDoc.getString("publicKey")
                                    if (!fetchedKey.isNullOrEmpty()) {
                                        userPublicKeyCache[participantId] = fetchedKey
                                    }
                                    val fetchedWebKey = uDoc.getString("webPublicKey")
                                    if (!fetchedWebKey.isNullOrEmpty()) {
                                        webKeyByUid[participantId] = fetchedWebKey
                                    }
                                } catch (_: Exception) {}
                            }
                        }.awaitAll()
                    }
                }
            }

            var allRecipientsCoveredByPublicKey = myPubKey.isNotEmpty()
            for (participantId in others) {
                var covered = false
                val pubKeyStr = userPublicKeyCache[participantId]
                if (!pubKeyStr.isNullOrEmpty()) {
                    try {
                        val encKey = com.chroma.studio.utils.CryptoHelper.encryptAESKeyWithRSA(aesBytes, pubKeyStr)
                        if (encKey.isNotEmpty()) {
                            encryptedKeysMap[participantId] = encKey
                            covered = true
                        }
                    } catch (_: Exception) {}
                }
                val webPub = webKeyByUid[participantId]
                if (!webPub.isNullOrEmpty()) {
                    val webEnc = com.chroma.studio.utils.CryptoHelper.encryptAESKeyWithRsaOaep(aesBytes, webPub)
                    if (webEnc.isNotEmpty()) {
                        encryptedKeysMap["${participantId}_web"] = webEnc
                        covered = true
                    }
                }
                if (!covered) {
                    allRecipientsCoveredByPublicKey = false
                }
            }

            // E2EE v2 omits deterministic room key whenever every participant has a verified public key.
            val e2eeVersion = if (allRecipientsCoveredByPublicKey && participants.isNotEmpty()) {
                2
            } else {
                @Suppress("DEPRECATION")
                val roomKey = com.chroma.studio.utils.CryptoHelper.deriveRoomKey(roomId)
                val (roomEncAes, roomAesIv) = com.chroma.studio.utils.CryptoHelper.encryptMessageWithAES(
                    android.util.Base64.encodeToString(aesBytes, android.util.Base64.NO_WRAP),
                    javax.crypto.spec.SecretKeySpec(roomKey, "AES")
                )
                encryptedKeysMap["_room_fallback"] = "$roomEncAes:$roomAesIv"
                1
            }

            PayloadEncryptionResult(encryptedMsg, iv, encryptedKeysMap, e2eeVersion)
        } catch (e: Exception) {
            android.util.Log.e("SupabaseChatRepository", "Encryption failed", e)
            PayloadEncryptionResult(text, "", emptyMap(), 1)
        }
    }

    suspend fun sendMessageDetailed(
        roomId: String,
        text: String,
        imageUrl: String? = null,
        workId: String? = null,
        preGeneratedId: String? = null,
        messageType: String = "text",
        durationSeconds: Int? = null,
        replyToMessageId: String? = null,
        storyId: String? = null,
        storyThumbnailUrl: String? = null,
        flashVideoId: String? = null,
        flashVideoThumbnailUrl: String? = null,
        flashVideoUrl: String? = null,
        flashVideoCaption: String? = null,
        flashVideoAuthorUsername: String? = null,
        flashVideoAuthorAvatarUrl: String? = null,
        flashVideoDurationMs: Long? = null,
        isForwarded: Boolean = false,
        callDuration: String? = null,
        callType: String? = null,
        mediaType: String? = null,
        fontStyle: String? = null,
        fileName: String? = null,
        fileSizeBytes: Long? = null,
        fileExtension: String? = null,
        musicTrackId: String? = null,
        musicTitle: String? = null,
        musicArtist: String? = null,
        musicAlbum: String? = null,
        musicCoverUrl: String? = null,
        musicAudioUrl: String? = null,
        musicStartSec: Int = 0,
        musicDurationSec: Int = 15,
        viewOnce: Boolean = false,
        locationLat: Double? = null,
        locationLng: Double? = null,
        locationLabel: String? = null
    ): com.chroma.studio.chat.data.SendMessageResult = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext com.chroma.studio.chat.data.SendMessageResult.Failure(
            reason = com.chroma.studio.chat.data.SendFailureReason.UNAUTHENTICATED,
            userMessage = "Sign in to send messages",
            isRetryable = false
        )
        try {
            val messageId = preGeneratedId ?: java.util.UUID.randomUUID().toString()
            val minTimestamp = (roomDeletedAtCache[roomId] ?: 0L) + 1L
            val timestamp = maxOf(System.currentTimeMillis(), minTimestamp)
            val encResult = if (messageType != "system" && messageType != "flash_video" && messageType != "music" && messageType != "call" && text.isNotBlank()) {
                encryptPayload(roomId, text, currentUser.uid)
            } else {
                PayloadEncryptionResult(text, "", emptyMap(), 1)
            }
            val finalMessageText = encResult.text
            val finalIv = encResult.iv
            val finalEncryptedKeys = encResult.encryptedKeys

            // Pre-populate decryption cache so sender's observeMessages skips KeyStore RSA decryption on this message
            if (finalIv.isNotEmpty() && finalMessageText.isNotEmpty()) {
                decryptedMessageCache["${messageId}_${finalMessageText.hashCode()}_$finalIv"] = text
            }

            val disappearingHours = roomDisappearingHoursCache[roomId] ?: 0
            val expiresAtMs = if (disappearingHours > 0 && messageType != "system") {
                timestamp + disappearingHours.toLong() * 3_600_000L
            } else {
                null
            }

            val message = ChatMessage(
                id = messageId,
                senderId = currentUser.uid,
                text = finalMessageText,
                timestamp = timestamp,
                isRead = false,
                imageUrl = imageUrl,
                mediaType = mediaType ?: if (messageType == "call") "call" else null,
                workId = workId,
                messageType = messageType,
                iv = finalIv,
                encryptedAesKeys = finalEncryptedKeys,
                durationSeconds = durationSeconds,
                replyToMessageId = replyToMessageId,
                storyId = storyId,
                storyThumbnailUrl = storyThumbnailUrl,
                flashVideoId = flashVideoId,
                flashVideoThumbnailUrl = flashVideoThumbnailUrl,
                flashVideoUrl = flashVideoUrl,
                flashVideoCaption = flashVideoCaption,
                flashVideoAuthorUsername = flashVideoAuthorUsername,
                flashVideoAuthorAvatarUrl = flashVideoAuthorAvatarUrl,
                flashVideoDurationMs = flashVideoDurationMs,
                isForwarded = isForwarded,
                callDuration = callDuration,
                callType = callType,
                fontStyle = fontStyle,
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                fileExtension = fileExtension,
                musicTrackId = musicTrackId,
                musicTitle = musicTitle,
                musicArtist = musicArtist,
                musicAlbum = musicAlbum,
                musicCoverUrl = musicCoverUrl,
                musicAudioUrl = musicAudioUrl,
                musicStartSec = musicStartSec,
                musicDurationSec = musicDurationSec,
                viewOnce = viewOnce,
                expiresAt = expiresAtMs,
                e2eeVersion = encResult.e2eeVersion,
                locationLat = locationLat,
                locationLng = locationLng,
                locationLabel = locationLabel
            )

            val roomRef = chatsCollection.document(roomId)
            val msgRef = roomRef.collection("messages").document(message.id)

            // Resolve participants from cache first (0 extra Firestore reads!)
            val cachedParticipants = roomParticipantsCache[roomId]
            var participants: List<String> = cachedParticipants ?: run {
                val roomSnap = try { roomRef.get().await() } catch (_: Exception) { null }
                val room = roomSnap?.toChatRoomSafe()
                if (room != null) {
                    roomParticipantsCache[roomId] = room.participants
                    roomIsGroupCache[roomId] = room.isGroup
                    if (!room.name.isNullOrBlank()) roomGroupNameCache[roomId] = room.name
                    room.participants
                } else emptyList()
            }

            // Ensure parent DM room document exists in Firestore before writing message subcollection
            // so Firestore rules checking get(/chats/{chatId}).data never fail with PERMISSION_DENIED.
            if (participants.isEmpty() && !roomId.startsWith("group_")) {
                val inferred = roomId.removePrefix("direct_").split("_")
                    .filter { it.isNotBlank() }
                    .distinct()
                if (inferred.size >= 2 && currentUser.uid in inferred) {
                    try {
                        val fallbackRoom = ChatRoom(
                            id = roomId,
                            participants = inferred,
                            createdBy = currentUser.uid,
                            lastMessage = "",
                            lastMessageTime = message.timestamp,
                            unreadCount = inferred.associateWith { 0 }
                        )
                        roomRef.set(fallbackRoom).await()
                        roomParticipantsCache[roomId] = inferred
                        roomIsGroupCache[roomId] = false
                        participants = inferred
                    } catch (_: Exception) {
                        // Room may already exist via race; proceed with batch/fallback
                        participants = inferred
                    }
                }
            }

            val displayMessage = if (messageType == "call") {
                val type = callType ?: "Audio"
                val dur = if (!callDuration.isNullOrBlank()) " • $callDuration" else ""
                "$type call$dur"
            } else if (messageType == "music" || musicTrackId != null) {
                "🎵 ${musicTitle?.takeIf { it.isNotBlank() } ?: "Shared a song"}"
            } else if (messageType == "flash_video" || flashVideoId != null) {
                "⚡ Shared a Flash video"
            } else if (storyThumbnailUrl != null || storyId != null) {
                "Replied to story: $text"
            } else if (messageType == "file") {
                com.chroma.studio.chat.data.formatFileRoomPreview(fileName, text)
            } else if (viewOnce) {
                if (messageType == "video") "1 Video" else "1 Photo"
            } else if (imageUrl != null) {
                if (messageType == "video") "Sent a video" else if (messageType == "audio") "Voice message" else "Sent an image"
            } else if (workId != null) {
                "Shared a work"
            } else if (text.startsWith("[POLL]:")) {
                val q = text.removePrefix("[POLL]:").substringBefore("|||").trim()
                "Poll: $q"
            } else {
                text
            }

            // 1 single atomic WriteBatch: creates message doc AND updates room metadata + unread counts in 1 RTT (zero transaction locks/retries!)
            val roomUpdates = mutableMapOf<String, Any?>(
                "lastMessage" to displayMessage,
                "lastMessageTime" to message.timestamp,
                "lastSender" to currentUser.uid,
                "lastMessageId" to message.id,
                "lastMessageIsRead" to false,
                "lastMessageIsDelivered" to false,
                "deletedBy" to emptyList<String>()
            )
            for (participantId in participants) {
                if (participantId != currentUser.uid) {
                    roomUpdates["unreadCount.$participantId"] = FieldValue.increment(1L)
                }
            }

            try {
                val batch = firestore.batch()
                batch.set(msgRef, message)
                if (participants.isNotEmpty()) {
                    batch.update(roomRef, roomUpdates)
                }
                batch.commit().await()
            } catch (batchErr: Exception) {
                // Fallback if parent room doc doesn't exist yet on first-ever race
                msgRef.set(message).await()
                try {
                    roomRef.update(roomUpdates).await()
                } catch (_: Exception) {}
            }

            // 2. Dispatch FCM push asynchronously in parallel without blocking message send completion
            val isGroup = roomIsGroupCache[roomId] ?: roomId.startsWith("group_")
            val groupName = if (isGroup) roomGroupNameCache[roomId] else null
            val recipients = participants.filter { it != currentUser.uid }.ifEmpty {
                if (!roomId.startsWith("group_") && roomId.contains("_")) {
                    roomId.split("_").filter { it.isNotBlank() && it != currentUser.uid }
                } else emptyList()
            }
            if (recipients.isNotEmpty()) {
                val displaySnippet = when {
                    viewOnce && messageType == "video" -> "🎥 View once video"
                    viewOnce -> "📷 View once photo"
                    messageType == "flash_video" || flashVideoId != null -> "⚡ Shared a Flash video"
                    messageType == "audio" || messageType == "voice" -> "🎤 Voice message"
                    messageType == "video" -> "🎥 Sent a video"
                    messageType == "image" || (imageUrl != null && messageType == "text") -> "📷 Sent a photo"
                    messageType == "file" -> com.chroma.studio.chat.data.formatFileRoomPreview(fileName, text)
                    imageUrl != null && messageType == "audio" -> "🎤 Voice message"
                    imageUrl != null -> "📎 Sent a file"
                    workId != null -> "🎨 Shared a work"
                    storyId != null || storyThumbnailUrl != null -> "↩️ Replied to your story"
                    text.startsWith("[POLL]:") -> {
                        val question = text.removePrefix("[POLL]:").substringBefore("|||").trim()
                        "📊 Poll: $question"
                    }
                    text.isNotBlank() -> text.take(200)
                    else -> "New message"
                }
                pushScope.launch {
                    try {
                        NotificationDispatcher.sendChatPush(
                            recipientIds = recipients,
                            roomId = roomId,
                            groupName = groupName,
                            body = displaySnippet,
                            messageType = messageType,
                            messageId = messageId
                        )
                    } catch (_: Exception) {}

                    if (messageType != "system" && messageType != "call" && text.isNotBlank() && !text.startsWith("[POLL]:")) {
                        try {
                            val surface = if (storyId != null) MentionSurface.STORY_REPLY else MentionSurface.CHAT
                            val customAction = if (surface == MentionSurface.CHAT && isGroup && !groupName.isNullOrBlank()) {
                                "mentioned you in $groupName"
                            } else {
                                surface.actionText
                            }
                            NotificationDispatcher.dispatchMentionNotifications(
                                texts = listOf(text),
                                surface = surface,
                                targetId = roomId,
                                targetPreviewUrl = storyThumbnailUrl ?: imageUrl,
                                customActionText = customAction,
                                detailSnippet = text
                            )
                        } catch (_: Exception) {}
                    }
                }
            }

            com.chroma.studio.chat.data.SendMessageResult.Success
        } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
            Log.e("SupabaseChatRepository", "Firestore error sending message (${e.code})", e)
            when (e.code) {
                com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    com.chroma.studio.chat.data.SendMessageResult.Failure(
                        reason = com.chroma.studio.chat.data.SendFailureReason.PERMISSION_DENIED,
                        userMessage = "You cannot send messages in this conversation right now.",
                        isRetryable = false
                    )
                com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    com.chroma.studio.chat.data.SendMessageResult.Failure(
                        reason = com.chroma.studio.chat.data.SendFailureReason.UNAUTHENTICATED,
                        userMessage = "Session expired. Please sign in again.",
                        isRetryable = false
                    )
                com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND ->
                    com.chroma.studio.chat.data.SendMessageResult.Failure(
                        reason = com.chroma.studio.chat.data.SendFailureReason.ROOM_NOT_FOUND,
                        userMessage = "Conversation unavailable. Tap to retry.",
                        isRetryable = true
                    )
                com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE,
                com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    com.chroma.studio.chat.data.SendMessageResult.Failure(
                        reason = com.chroma.studio.chat.data.SendFailureReason.NETWORK_OFFLINE,
                        userMessage = "Connection timed out. Tap to retry.",
                        isRetryable = true
                    )
                else ->
                    com.chroma.studio.chat.data.SendMessageResult.Failure(
                        reason = com.chroma.studio.chat.data.SendFailureReason.UNKNOWN,
                        userMessage = "Failed to send message. Tap to retry.",
                        isRetryable = true
                    )
            }
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error sending message", e)
            com.chroma.studio.chat.data.SendMessageResult.Failure(
                reason = com.chroma.studio.chat.data.SendFailureReason.UNKNOWN,
                userMessage = "Failed to send message. Tap to retry.",
                isRetryable = true
            )
        }
    }

    suspend fun sendMessage(
        roomId: String,
        text: String,
        imageUrl: String? = null,
        workId: String? = null,
        preGeneratedId: String? = null,
        messageType: String = "text",
        durationSeconds: Int? = null,
        replyToMessageId: String? = null,
        storyId: String? = null,
        storyThumbnailUrl: String? = null,
        flashVideoId: String? = null,
        flashVideoThumbnailUrl: String? = null,
        flashVideoUrl: String? = null,
        flashVideoCaption: String? = null,
        flashVideoAuthorUsername: String? = null,
        flashVideoAuthorAvatarUrl: String? = null,
        flashVideoDurationMs: Long? = null,
        isForwarded: Boolean = false,
        callDuration: String? = null,
        callType: String? = null,
        mediaType: String? = null,
        fontStyle: String? = null,
        fileName: String? = null,
        fileSizeBytes: Long? = null,
        fileExtension: String? = null,
        musicTrackId: String? = null,
        musicTitle: String? = null,
        musicArtist: String? = null,
        musicAlbum: String? = null,
        musicCoverUrl: String? = null,
        musicAudioUrl: String? = null,
        musicStartSec: Int = 0,
        musicDurationSec: Int = 15,
        viewOnce: Boolean = false
    ): Boolean = sendMessageDetailed(
        roomId = roomId,
        text = text,
        imageUrl = imageUrl,
        workId = workId,
        preGeneratedId = preGeneratedId,
        messageType = messageType,
        durationSeconds = durationSeconds,
        replyToMessageId = replyToMessageId,
        storyId = storyId,
        storyThumbnailUrl = storyThumbnailUrl,
        flashVideoId = flashVideoId,
        flashVideoThumbnailUrl = flashVideoThumbnailUrl,
        flashVideoUrl = flashVideoUrl,
        flashVideoCaption = flashVideoCaption,
        flashVideoAuthorUsername = flashVideoAuthorUsername,
        flashVideoAuthorAvatarUrl = flashVideoAuthorAvatarUrl,
        flashVideoDurationMs = flashVideoDurationMs,
        isForwarded = isForwarded,
        callDuration = callDuration,
        callType = callType,
        mediaType = mediaType,
        fontStyle = fontStyle,
        fileName = fileName,
        fileSizeBytes = fileSizeBytes,
        fileExtension = fileExtension,
        musicTrackId = musicTrackId,
        musicTitle = musicTitle,
        musicArtist = musicArtist,
        musicAlbum = musicAlbum,
        musicCoverUrl = musicCoverUrl,
        musicAudioUrl = musicAudioUrl,
        musicStartSec = musicStartSec,
        musicDurationSec = musicDurationSec,
        viewOnce = viewOnce
    ) is com.chroma.studio.chat.data.SendMessageResult.Success

    /**
     * Marks a View Once media message as opened by the current user (`viewedOnceBy.<uid>` + `readBy.<uid>`).
     * Allowed under `isValidMessageParticipantUpdate()` so recipients cannot re-open it.
     */
    suspend fun markViewOnceOpened(roomId: String, messageId: String): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        if (roomId.isBlank() || messageId.isBlank()) return@withContext false
        val now = System.currentTimeMillis()
        val msgRef = chatsCollection.document(roomId).collection("messages").document(messageId)
        try {
            val updates = mutableMapOf<String, Any>(
                "viewedOnceBy.${currentUser.uid}" to now,
                "readBy.${currentUser.uid}" to now,
                "isDelivered" to true,
                "delivered" to true
            )
            val isGroupRoom = roomIsGroupCache[roomId] ?: roomId.startsWith("group_")
            if (!isGroupRoom) {
                updates["isRead"] = true
                updates["read"] = true
                updates["readAt"] = now
            }
            msgRef.update(updates).await()
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SupabaseChatRepository", "Full View-Once update failed for $messageId, retrying minimal viewedOnceBy write: ${e.message}")
            try {
                msgRef.update(mapOf("viewedOnceBy.${currentUser.uid}" to now)).await()
                true
            } catch (fallbackEx: kotlinx.coroutines.CancellationException) {
                throw fallbackEx
            } catch (fallbackEx: Exception) {
                Log.e("SupabaseChatRepository", "Error marking View Once message opened", fallbackEx)
                false
            }
        }
    }

    suspend fun sendFlashVideoMessage(
        roomId: String,
        flashVideo: com.chroma.studio.model.FlashVideo,
        captionText: String? = null
    ): Boolean {
        return sendMessage(
            roomId = roomId,
            text = captionText ?: flashVideo.caption,
            messageType = "flash_video",
            imageUrl = flashVideo.thumbnailUrl,
            flashVideoId = flashVideo.id,
            flashVideoThumbnailUrl = flashVideo.thumbnailUrl,
            flashVideoUrl = flashVideo.videoUrl,
            flashVideoCaption = flashVideo.caption,
            flashVideoAuthorUsername = flashVideo.authorUsername,
            flashVideoAuthorAvatarUrl = flashVideo.authorAvatarUrl,
            flashVideoDurationMs = flashVideo.duration
        )
    }

    suspend fun markAsRead(roomId: String) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        val sendReceipts = com.chroma.studio.ChromaApp.instance
            .getSharedPreferences("oscellion_chat_privacy_prefs", android.content.Context.MODE_PRIVATE)
            .getBoolean("send_read_receipts", true)
        try {
            val roomRef = chatsCollection.document(roomId)

            // Queue local persistent zero-unread immediately so UI & Firestore offline cache clear with zero lag
            try {
                roomRef.update("unreadCount.${currentUser.uid}", 0)
            } catch (_: Exception) {}

            if (!sendReceipts) return@withContext

            // Fetch up to 50 recent messages (with CACHE fallback on offline/slow connections)
            val recentDocs = try {
                roomRef.collection("messages")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .await()
                    .documents
            } catch (_: Exception) {
                try {
                    roomRef.collection("messages")
                        .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                        .limit(50)
                        .get(com.google.firebase.firestore.Source.CACHE)
                        .await()
                        .documents
                } catch (_: Exception) {
                    emptyList()
                }
            }

            val now = System.currentTimeMillis()
            val participants = roomParticipantsCache[roomId] ?: run {
                val roomSnap = try {
                    roomRef.get(com.google.firebase.firestore.Source.CACHE).await()
                } catch (_: Exception) {
                    try { roomRef.get().await() } catch (_: Exception) { null }
                }
                val room = roomSnap?.toChatRoomSafe()
                if (room != null) {
                    roomParticipantsCache[roomId] = room.participants
                    roomIsGroupCache[roomId] = room.isGroup
                    room.participants
                } else emptyList()
            }
            val isGroupRoom = roomIsGroupCache[roomId] ?: (roomId.startsWith("group_") || participants.size > 2)

            val docsToUpdate = recentDocs.filter { doc ->
                val senderId = doc.getString("senderId")
                @Suppress("UNCHECKED_CAST")
                val readByMap = doc.get("readBy") as? Map<String, Any?>
                val userAlreadyRead = readByMap?.containsKey(currentUser.uid) == true
                val docIsRead = doc.getBoolean("isRead") ?: doc.getBoolean("read") ?: false
                senderId != null && senderId != currentUser.uid && (!userAlreadyRead || (!isGroupRoom && !docIsRead))
            }

            val batch = firestore.batch()
            val roomUpdates = mutableMapOf<String, Any>(
                "unreadCount.${currentUser.uid}" to 0
            )
            // Only mark room-level read/delivered flags if we actually verified the latest doc belongs to the other user
            val latestDoc = recentDocs.firstOrNull()
            val latestSender = latestDoc?.getString("senderId")
            val latestTs = latestDoc?.getLong("timestamp") ?: 0L
            if (latestDoc != null && latestSender != null && latestSender != currentUser.uid) {
                roomUpdates["lastMessageIsDelivered"] = true
                if (!isGroupRoom) {
                    roomUpdates["lastMessageIsRead"] = true
                } else {
                    @Suppress("UNCHECKED_CAST")
                    val latestReadBy = (latestDoc.get("readBy") as? Map<String, Any?>)?.keys.orEmpty()
                    val requiredReaders = participants.filter { it.isNotBlank() && it != latestSender }
                    if (requiredReaders.isNotEmpty() && requiredReaders.all { it == currentUser.uid || it in latestReadBy }) {
                        roomUpdates["lastMessageIsRead"] = true
                    }
                }
            }
            batch.update(roomRef, roomUpdates)

            for (doc in docsToUpdate) {
                val senderId = doc.getString("senderId") ?: ""
                @Suppress("UNCHECKED_CAST")
                val existingDeliveredBy = (doc.get("deliveredTo") as? Map<String, Any?>)?.containsKey(currentUser.uid) == true
                @Suppress("UNCHECKED_CAST")
                val existingReadByKeys = (doc.get("readBy") as? Map<String, Any?>)?.keys.orEmpty()
                val requiredReaders = participants.filter { it.isNotBlank() && it != senderId }
                val shouldSetGlobalRead = !isGroupRoom ||
                    (requiredReaders.isNotEmpty() && requiredReaders.all { it == currentUser.uid || it in existingReadByKeys })

                val updates = mutableMapOf<String, Any>(
                    "isDelivered" to true,
                    "delivered" to true,
                    "readBy.${currentUser.uid}" to now
                )
                if (!existingDeliveredBy) {
                    updates["deliveredTo.${currentUser.uid}"] = now
                }
                if (shouldSetGlobalRead) {
                    updates["isRead"] = true
                    updates["read"] = true
                    updates["readAt"] = now
                }
                batch.update(doc.reference, updates)
            }
            try {
                com.chroma.studio.chat.data.ChatLocalCacheManager.markRoomReadLocally(
                    context = com.chroma.studio.ChromaApp.instance,
                    roomId = roomId,
                    latestMessageTimestampMs = latestTs,
                    latestMessageId = latestDoc?.id,
                    userId = currentUser.uid
                )
            } catch (_: Exception) {}
            batch.commit().await()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error marking as read", e)
        }
    }

    suspend fun markAsUnread(roomId: String) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            chatsCollection.document(roomId)
                .update("unreadCount.${currentUser.uid}", 1)
                .await()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error marking as unread", e)
        }
    }

    suspend fun markAsDelivered(roomId: String, targetMessageId: String? = null) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        val now = System.currentTimeMillis()
        try {
            val roomRef = chatsCollection.document(roomId)

            // Fast 0-read WriteBatch path when triggered directly from an FCM push carrying messageId
            if (!targetMessageId.isNullOrBlank()) {
                try {
                    val batch = firestore.batch()
                    batch.update(roomRef, "lastMessageIsDelivered", true)
                    batch.update(
                        roomRef.collection("messages").document(targetMessageId),
                        mapOf(
                            "isDelivered" to true,
                            "delivered" to true,
                            "deliveredTo.${currentUser.uid}" to now
                        )
                    )
                    batch.commit().await()
                    return@withContext
                } catch (_: Exception) {
                    // Fall through to query-based fallback if target doc is missing/locked
                }
            }

            val recentMessages = try {
                roomRef.collection("messages")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(20)
                    .get()
                    .await()
                    .documents
            } catch (_: Exception) {
                emptyList()
            }

            val docsToUpdate = recentMessages.filter { doc ->
                val senderId = doc.getString("senderId")
                @Suppress("UNCHECKED_CAST")
                val deliveredMap = doc.get("deliveredTo") as? Map<String, Any?>
                val userAlreadyDelivered = deliveredMap?.containsKey(currentUser.uid) == true
                val isDelivered = doc.getBoolean("isDelivered") ?: doc.getBoolean("delivered") ?: false
                senderId != null && senderId != currentUser.uid && (!userAlreadyDelivered || !isDelivered)
            }

            val batch = firestore.batch()
            val latestDoc = recentMessages.firstOrNull()
            val latestSender = latestDoc?.getString("senderId")
            var hasWrites = false
            if (latestDoc != null && latestSender != null && latestSender != currentUser.uid) {
                batch.update(roomRef, "lastMessageIsDelivered", true)
                hasWrites = true
            }
            for (doc in docsToUpdate) {
                batch.update(
                    doc.reference,
                    mapOf(
                        "isDelivered" to true,
                        "delivered" to true,
                        "deliveredAt" to now,
                        "deliveredTo.${currentUser.uid}" to now
                    )
                )
                hasWrites = true
            }
            if (hasWrites) {
                batch.commit().await()
            }
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error marking as delivered", e)
        }
    }

    fun observeRecentChats(targetUid: String? = null): Flow<List<ChatRoom>> = callbackFlow {
        val uid = targetUid ?: auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = chatsCollection
            .whereArrayContains("participants", uid)
            .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, e ->
                if (e != null) {
                    Log.w("SupabaseChatRepository", "Listen failed for chats (offline/error): ${e.message}")
                    val cached = com.chroma.studio.chat.data.ChatLocalCacheManager.getCachedRecentChats(
                        com.chroma.studio.ChromaApp.instance,
                        uid
                    )
                    if (cached.isNotEmpty()) {
                        trySend(cached)
                    }
                    return@addSnapshotListener
                }

                val isFromCache = snapshot?.metadata?.isFromCache == true
                val hasPendingWrites = snapshot?.metadata?.hasPendingWrites() == true
                val rawChats = snapshot?.documents?.mapNotNull { it.toChatRoomSafe() }
                    ?.filter { uid in it.participants }
                    ?: emptyList()
                for (chat in rawChats) {
                    roomParticipantsCache[chat.id] = chat.participants
                    roomIsGroupCache[chat.id] = chat.isGroup
                    if (!chat.name.isNullOrBlank()) roomGroupNameCache[chat.id] = chat.name
                    val dAt = chat.deletedAt[uid] ?: 0L
                    roomDeletedAtCache[chat.id] = dAt
                    roomDisappearingHoursCache[chat.id] = chat.disappearingHours
                }
                val activeChats = rawChats.filter { !it.deletedBy.contains(uid) && !it.archivedBy.contains(uid) }
                _archivedChats.value = rawChats
                    .filter { !it.deletedBy.contains(uid) && it.archivedBy.contains(uid) }
                    .sortedByDescending { it.lastMessageTime }
                val reconciled = try {
                    com.chroma.studio.chat.data.ChatLocalCacheManager.reconcileSnapshotRooms(
                        context = com.chroma.studio.ChromaApp.instance,
                        snapshotRooms = activeChats,
                        isFromCacheSnapshot = isFromCache,
                        hasPendingWrites = hasPendingWrites,
                        userId = uid
                    )
                } catch (_: Exception) {
                    activeChats.sortedByDescending { it.lastMessageTime }
                }
                trySend(reconciled)
            }

        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    private fun resolveCanonicalRoomId(roomId: String, uid: String?): String {
        val clean = roomId.trim()
        if (clean.startsWith("direct_") && !uid.isNullOrBlank()) {
            return com.chroma.studio.chat.data.ChatRoomSuppressionLogic.normalizeRoomId(clean, uid)
        }
        return clean
    }

    fun observeMessages(roomId: String, limit: Long = 50, targetUid: String? = null): Flow<List<ChatMessage>> =
        observeMessagesWithMeta(roomId, limit, targetUid).map { it.messages }

    fun observeMessagesWithMeta(
        roomId: String,
        limit: Long = 50,
        targetUid: String? = null
    ): Flow<ObservedMessagesBatch> = callbackFlow {
        val currentUid = targetUid ?: auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            trySend(
                ObservedMessagesBatch(
                    messages = emptyList(),
                    isFromCache = false,
                    hasPendingWrites = false,
                    rawServerCount = 0,
                    minRawTimestamp = null
                )
            )
            close()
            return@callbackFlow
        }

        val canonicalRoomId = resolveCanonicalRoomId(roomId, currentUid)
        val deletedAt = roomDeletedAtCache[canonicalRoomId] ?: roomDeletedAtCache[roomId] ?: 0L
        val snapshotSeqGen = java.util.concurrent.atomic.AtomicLong(0L)
        val latestEmittedSeq = java.util.concurrent.atomic.AtomicLong(0L)

        var query = chatsCollection.document(canonicalRoomId).collection("messages")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)

        if (deletedAt > 0L) {
            query = query.whereGreaterThan("timestamp", deletedAt)
        }

        val firestoreListener = query.limit(limit)
            .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, e ->
                if (e != null) {
                    Log.w("SupabaseChatRepository", "Listen failed for messages in room $canonicalRoomId (offline/error): ${e.message}")
                    val cached = com.chroma.studio.chat.data.ChatLocalCacheManager.getCachedMessages(
                        com.chroma.studio.ChromaApp.instance,
                        canonicalRoomId,
                        currentUid
                    )
                    if (cached.isNotEmpty()) {
                        trySend(
                            ObservedMessagesBatch(
                                messages = cached,
                                isFromCache = true,
                                hasPendingWrites = false,
                                rawServerCount = cached.size,
                                minRawTimestamp = cached.minOfOrNull { it.timestamp }
                            )
                        )
                    }
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val seq = snapshotSeqGen.incrementAndGet()
                    val snapIsFromCache = snapshot.metadata.isFromCache
                    val snapHasPendingWrites = snapshot.metadata.hasPendingWrites()
                    val rawCount = snapshot.documents.size
                    val rawMinTs = snapshot.documents.mapNotNull { doc ->
                        val raw = doc.data?.get("timestamp")
                        when (raw) {
                            is Number -> raw.toLong()
                            is com.google.firebase.Timestamp -> raw.toDate().time
                            else -> null
                        }
                    }.minOrNull()
                    launch(Dispatchers.Default) {
                        val activeUid = targetUid ?: auth.currentUser?.uid
                        val messages = coroutineScope {
                            snapshot.documents.map { doc ->
                                async {
                                    val rawMsg = doc.toChatMessageSafe() ?: return@async null
                                    val docHasPendingWrites = doc.metadata.hasPendingWrites()
                                    val docIsRead = doc.getBoolean("isRead") ?: doc.getBoolean("read") ?: rawMsg.isRead
                                    val docIsDelivered = doc.getBoolean("isDelivered") ?: doc.getBoolean("delivered") ?: rawMsg.isDelivered
                                    val msg = rawMsg.copy(
                                        id = if (rawMsg.id.isBlank() || rawMsg.id != doc.id) doc.id else rawMsg.id,
                                        isRead = docIsRead,
                                        isDelivered = docIsDelivered || docIsRead,
                                        isPending = docHasPendingWrites
                                    )

                                    // Filter out messages deleted by current user for themselves
                                    if (activeUid != null && msg.deletedFor.contains(activeUid)) {
                                        return@async null
                                    }

                                    val disappearingHours = roomDisappearingHoursCache[roomId] ?: 0
                                    if (disappearingHours > 0 && msg.messageType != "system") {
                                        val cutoffMs = System.currentTimeMillis() - (disappearingHours.toLong() * 3600_000L)
                                        if (msg.timestamp < cutoffMs) {
                                            return@async null
                                        }
                                    }

                                    if (msg.messageType == "system" || msg.iv.isEmpty() || msg.text.isEmpty()) {
                                        return@async msg
                                    }

                                    val cacheKey = "${msg.id}_${msg.text.hashCode()}_${msg.iv}"
                                    val cached = decryptedMessageCache[cacheKey]
                                    if (cached != null) {
                                        return@async msg.copy(text = cached)
                                    }

                                    if (activeUid != null) {
                                        val persisted = com.chroma.studio.chat.data.ChatLocalCacheManager.getPersistedPlaintext(
                                            com.chroma.studio.ChromaApp.instance,
                                            cacheKey,
                                            activeUid
                                        )
                                        if (persisted != null) {
                                            decryptedMessageCache[cacheKey] = persisted
                                            return@async msg.copy(text = persisted)
                                        }
                                    }

                                    var decryptedText = msg.text
                                    var isDecrypted = false

                                    // 1. Try ultra-fast room key fallback first if available (pure CPU AES ~0.05ms vs AndroidKeyStore RSA ~30ms), then user-specific RSA
                                    try {
                                        val roomKey = com.chroma.studio.utils.CryptoHelper.deriveRoomKey(roomId)
                                        val fallbackEntry = msg.encryptedAesKeys["_room_fallback"]
                                        if (!fallbackEntry.isNullOrEmpty() && fallbackEntry.contains(":")) {
                                            val parts = fallbackEntry.split(":", limit = 2)
                                            val aesBase64 = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(parts[0], parts[1], roomKey)
                                            if (aesBase64.isNotEmpty()) {
                                                val aesBytes = android.util.Base64.decode(aesBase64, android.util.Base64.NO_WRAP)
                                                val res = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(msg.text, msg.iv, aesBytes)
                                                if (res.isNotEmpty() || msg.text.isEmpty()) {
                                                    decryptedText = res
                                                    isDecrypted = true
                                                }
                                            }
                                        }
                                    } catch (_: Exception) {}

                                    // 2. Fallback to user-specific RSA decryption if room fallback wasn't present
                                    if (!isDecrypted && currentUid != null && msg.encryptedAesKeys.containsKey(currentUid)) {
                                        try {
                                            val myEncryptedAes = msg.encryptedAesKeys[currentUid]
                                            if (!myEncryptedAes.isNullOrEmpty()) {
                                                val aesBytes = com.chroma.studio.utils.CryptoHelper.decryptAESKeyWithRSA(myEncryptedAes)
                                                if (aesBytes != null) {
                                                    val res = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(msg.text, msg.iv, aesBytes)
                                                    if (res.isNotEmpty() || msg.text.isEmpty()) {
                                                        decryptedText = res
                                                        isDecrypted = true
                                                    }
                                                }
                                            }
                                        } catch (_: Exception) {}
                                    }

                                    if (!isDecrypted) {
                                        try {
                                            val roomKey = com.chroma.studio.utils.CryptoHelper.deriveRoomKey(roomId)
                                            val direct = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(msg.text, msg.iv, roomKey)
                                            if (direct.isNotEmpty()) {
                                                decryptedText = direct
                                                isDecrypted = true
                                            }
                                        } catch (_: Exception) {}
                                    }

                                    if (!isDecrypted) {
                                        val isMedia = msg.imageUrl != null || msg.mediaUrl != null || msg.messageType in listOf("image", "video", "voice", "audio", "file")
                                        decryptedText = if (isMedia) {
                                            ""
                                        } else if (msg.text.isNotEmpty() && !msg.text.contains(" ") && msg.text.length > 20) {
                                            "🔒 Message encrypted"
                                        } else {
                                            msg.text
                                        }
                                    }

                                    if (isDecrypted) {
                                        decryptedText = com.chroma.studio.utils.DataCompressionUtils.decompressText(decryptedText)
                                        decryptedMessageCache[cacheKey] = decryptedText
                                        if (activeUid != null) {
                                            com.chroma.studio.chat.data.ChatLocalCacheManager.savePersistedPlaintext(
                                                com.chroma.studio.ChromaApp.instance,
                                                cacheKey,
                                                decryptedText,
                                                activeUid
                                            )
                                        }
                                    }
                                    msg.copy(text = decryptedText)
                                }
                            }.awaitAll().filterNotNull()
                        }
                        if (seq >= latestEmittedSeq.getAndUpdate { prev -> maxOf(prev, seq) }) {
                            trySend(
                                ObservedMessagesBatch(
                                    messages = messages,
                                    isFromCache = snapIsFromCache,
                                    hasPendingWrites = snapHasPendingWrites,
                                    rawServerCount = rawCount,
                                    minRawTimestamp = rawMinTs ?: messages.minOfOrNull { it.timestamp }
                                )
                            )
                        }
                    }
                }
            }
        awaitClose { firestoreListener.remove() }
    }.flowOn(Dispatchers.IO)

    suspend fun updateGroupName(roomId: String, name: String) = withContext(Dispatchers.IO) {
        try {
            chatsCollection.document(roomId).update("name", name).await()
            val currentUser = auth.currentUser
            val userName = currentUser?.let {
                usersCollection.document(it.uid).get().await().getString("displayName")
            } ?: "Someone"
            sendMessage(roomId, "$userName changed the group name to \"$name\"", messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating group name", e)
        }
    }

    suspend fun updateGroupImage(roomId: String, imageUrl: String) = withContext(Dispatchers.IO) {
        try {
            chatsCollection.document(roomId).update("avatarUrl", imageUrl).await()
            val currentUser = auth.currentUser
            val userName = currentUser?.let {
                usersCollection.document(it.uid).get().await().getString("displayName")
            } ?: "Someone"
            sendMessage(roomId, "$userName changed the group image", messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating group image", e)
        }
    }

    suspend fun updateGroupDescription(roomId: String, description: String) = withContext(Dispatchers.IO) {
        try {
            chatsCollection.document(roomId).update("groupDescription", description).await()
            val currentUser = auth.currentUser
            val userName = currentUser?.let {
                usersCollection.document(it.uid).get().await().getString("displayName")
            } ?: "Someone"
            sendMessage(roomId, "$userName changed the group description", messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating group description", e)
        }
    }

    suspend fun demoteAdmin(roomId: String, userId: String) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            var demotedName = "Someone"

            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can change admin permissions")
                    }
                    val newAdmins = room.admins.filter { it != userId }
                    if (newAdmins.isEmpty() && room.participants.isNotEmpty()) {
                        throw Exception("Cannot demote the sole group admin")
                    }
                    transaction.update(roomRef, "admins", newAdmins)
                }
            }.await()

            demotedName = try {
                usersCollection.document(userId).get().await().getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: usersCollection.document(userId).get().await().getString("username")?.takeIf { it.isNotBlank() }
                    ?: "Someone"
            } catch (_: Exception) { "Someone" }

            sendMessage(roomId, "$demotedName is no longer an admin", messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error demoting admin", e)
        }
    }

    suspend fun addParticipants(roomId: String, userIds: List<String>) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        if (userIds.isEmpty()) return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            var updatedParticipants = emptyList<String>()

            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can add participants")
                    }
                    val newParticipants = (room.participants + userIds).distinct()
                    updatedParticipants = newParticipants
                    val updatedUnread = room.unreadCount.toMutableMap()
                    userIds.forEach { uid ->
                        if (!updatedUnread.containsKey(uid)) {
                            updatedUnread[uid] = 0
                        }
                    }

                    transaction.update(roomRef, "participants", newParticipants)
                    transaction.update(roomRef, "unreadCount", updatedUnread)
                }
            }.await()

            if (updatedParticipants.isNotEmpty()) {
                roomParticipantsCache[roomId] = updatedParticipants
            }

            // Construct system message
            val names = userIds.map { uid ->
                try {
                    usersCollection.document(uid).get().await().getString("displayName")?.takeIf { it.isNotBlank() }
                        ?: usersCollection.document(uid).get().await().getString("username")?.takeIf { it.isNotBlank() }
                        ?: "Someone"
                } catch (_: Exception) { "Someone" }
            }
            val systemMsg = if (names.size == 1) {
                "${names[0]} was added to the group"
            } else {
                "${names.joinToString(", ")} were added to the group"
            }
            sendMessage(roomId, systemMsg, messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error adding participants", e)
        }
    }

    suspend fun removeParticipant(roomId: String, userId: String) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            var removedName = "Someone"
            var wasRemoved = false
            var updatedParticipants = emptyList<String>()

            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can remove participants")
                    }
                    val newParticipants = room.participants.filter { it != userId }
                    updatedParticipants = newParticipants
                    val newAdmins = room.admins.filter { it != userId }
                    val finalAdmins = if (newAdmins.isEmpty() && newParticipants.isNotEmpty()) {
                        listOf(currentUser.uid.takeIf { newParticipants.contains(it) } ?: newParticipants.first())
                    } else {
                        newAdmins
                    }
                    val updatedUnread = room.unreadCount.toMutableMap().apply { remove(userId) }

                    transaction.update(roomRef, "participants", newParticipants)
                    transaction.update(roomRef, "admins", finalAdmins)
                    transaction.update(roomRef, "unreadCount", updatedUnread)
                    wasRemoved = true
                }
            }.await()

            if (wasRemoved) {
                roomParticipantsCache[roomId] = updatedParticipants
                removedName = try {
                    usersCollection.document(userId).get().await().getString("displayName")?.takeIf { it.isNotBlank() }
                        ?: usersCollection.document(userId).get().await().getString("username")?.takeIf { it.isNotBlank() }
                        ?: "Someone"
                } catch (_: Exception) { "Someone" }
                sendMessage(roomId, "$removedName was removed from the group", messageType = "system")
            }
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error removing participant", e)
        }
    }

    suspend fun makeAdmin(roomId: String, userId: String) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            var adminName = "Someone"

            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can make other users admin")
                    }
                    if (!room.participants.contains(userId)) {
                        throw Exception("User is not a participant in this group")
                    }
                    val newAdmins = (room.admins + userId).distinct()
                    transaction.update(roomRef, "admins", newAdmins)
                }
            }.await()

            adminName = try {
                usersCollection.document(userId).get().await().getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: usersCollection.document(userId).get().await().getString("username")?.takeIf { it.isNotBlank() }
                    ?: "Someone"
            } catch (_: Exception) { "Someone" }
            sendMessage(roomId, "$adminName is now an admin", messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error making admin", e)
        }
    }

    suspend fun leaveGroup(roomId: String) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            val leftName = try {
                val uDoc = usersCollection.document(currentUser.uid).get().await()
                uDoc.getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: uDoc.getString("username")?.takeIf { it.isNotBlank() }
                    ?: "Someone"
            } catch (_: Exception) { "Someone" }

            // Send system "left the group" message BEFORE removing self from participants (required by Firestore rules)
            try {
                sendMessage(roomId, "$leftName left the group", messageType = "system")
            } catch (ex: Exception) {
                Log.w("SupabaseChatRepository", "Could not send leave system message", ex)
            }

            var updatedParticipants = emptyList<String>()

            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    val newParticipants = room.participants.filter { it != currentUser.uid }
                    updatedParticipants = newParticipants
                    val newAdmins = room.admins.filter { it != currentUser.uid }
                    val finalAdmins = if (newAdmins.isEmpty() && newParticipants.isNotEmpty()) {
                        listOf(newParticipants.first())
                    } else {
                        newAdmins
                    }
                    val updatedUnread = room.unreadCount.toMutableMap().apply { remove(currentUser.uid) }

                    transaction.update(roomRef, "participants", newParticipants)
                    transaction.update(roomRef, "admins", finalAdmins)
                    transaction.update(roomRef, "unreadCount", updatedUnread)
                }
            }.await()

            roomParticipantsCache[roomId] = updatedParticipants
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error leaving group", e)
        }
    }

    suspend fun updateOnlyAdminsCanPost(roomId: String, onlyAdminsCanPost: Boolean) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            var adminName = "Admin"
            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can modify group posting permissions")
                    }
                    transaction.update(roomRef, "onlyAdminsCanPost", onlyAdminsCanPost)
                }
            }.await()

            adminName = try {
                usersCollection.document(currentUser.uid).get().await().getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: usersCollection.document(currentUser.uid).get().await().getString("username")?.takeIf { it.isNotBlank() }
                    ?: "Admin"
            } catch (_: Exception) { "Admin" }

            val notice = if (onlyAdminsCanPost) {
                "$adminName changed group settings: Only admins can send messages"
            } else {
                "$adminName changed group settings: All members can send messages"
            }
            sendMessage(roomId, notice, messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating onlyAdminsCanPost", e)
        }
    }

    suspend fun updateDisappearingHours(roomId: String, hours: Int) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (room.isGroup && !room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can change disappearing messages timer")
                    }
                    transaction.update(roomRef, "disappearingHours", hours)
                }
            }.await()
            roomDisappearingHoursCache[roomId] = hours
            val label = when (hours) {
                24 -> "24 hours"
                168 -> "7 days"
                2160 -> "90 days"
                0 -> "Off"
                else -> "${hours}h"
            }
            sendMessage(roomId, "Disappearing messages timer set to $label", messageType = "system")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating disappearingHours", e)
        }
    }

    suspend fun updateEditInfoAdminsOnly(roomId: String, adminsOnly: Boolean) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can modify group edit permissions")
                    }
                    transaction.update(roomRef, "editInfoAdminsOnly", adminsOnly)
                }
            }.await()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating editInfoAdminsOnly", e)
        }
    }

    suspend fun updateInviteCode(roomId: String, inviteCode: String?) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            firestore.runTransaction { transaction ->
                val room = transaction.get(roomRef).toChatRoomSafe()
                if (room != null) {
                    if (!room.admins.contains(currentUser.uid)) {
                        throw Exception("Only admins can manage invite link")
                    }
                    transaction.update(roomRef, "inviteCode", inviteCode)
                }
            }.await()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating inviteCode", e)
        }
    }

    suspend fun joinGroupByInviteCode(codeOrRoomId: String): ChatRoom? = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext null
        try {
            val clean = codeOrRoomId.trim()
            if (clean.isBlank()) return@withContext null
            val byCodeSnap = chatsCollection
                .whereEqualTo("inviteCode", clean)
                .limit(1)
                .get()
                .await()
            val doc = byCodeSnap.documents.firstOrNull()
                ?: chatsCollection.document(clean).get().await().takeIf { it.exists() }
                ?: return@withContext null

            val initialRoom = doc.toChatRoomSafe() ?: return@withContext null
            if (!initialRoom.isGroup) return@withContext null
            // Direct room ID access is allowed for public groups or when inviteCode matches cleanly
            if (!initialRoom.isPublicGroup && initialRoom.inviteCode != clean && !initialRoom.participants.contains(currentUser.uid)) {
                return@withContext null
            }

            if (!initialRoom.participants.contains(currentUser.uid)) {
                chatsCollection.document(initialRoom.id).update(
                    mapOf(
                        "participants" to FieldValue.arrayUnion(currentUser.uid),
                        "unreadCount.${currentUser.uid}" to 0
                    )
                ).await()
                val joinedName = usersCollection.document(currentUser.uid).get().await().getString("displayName")
                    ?.takeIf { it.isNotBlank() } ?: "Someone"
                roomParticipantsCache[initialRoom.id] = (initialRoom.participants + currentUser.uid).distinct()
                sendMessage(initialRoom.id, "$joinedName joined via invite link", messageType = "system")
            }
            chatsCollection.document(initialRoom.id).get().await().toChatRoomSafe()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error joining group via invite link", e)
            null
        }
    }

    suspend fun getRoom(roomId: String): ChatRoom? = withContext(Dispatchers.IO) {
        try {
            val doc = chatsCollection.document(roomId).get().await()
            if (doc.exists()) {
                val room = doc.toChatRoomSafe()
                if (room != null) {
                    roomParticipantsCache[room.id] = room.participants
                    roomDisappearingHoursCache[room.id] = room.disappearingHours
                }
                room
            } else null
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error getting room $roomId", e)
            null
        }
    }

    suspend fun setTypingStatus(roomId: String, isTyping: Boolean) = withContext(Dispatchers.IO) {
        setActivityStatus(roomId, if (isTyping) "typing" else null)
    }

    suspend fun setRecordingStatus(roomId: String, isRecording: Boolean) = withContext(Dispatchers.IO) {
        setActivityStatus(roomId, if (isRecording) "recording" else null)
    }

    suspend fun setActivityStatus(roomId: String, activity: String?) = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext
        val showTyping = com.chroma.studio.ChromaApp.instance
            .getSharedPreferences("oscellion_chat_privacy_prefs", android.content.Context.MODE_PRIVATE)
            .getBoolean("show_typing_indicators", true)
        val effectiveActivity = if (activity == "typing" && !showTyping) null else activity
        val normalizedRoomId = OnlineStatusManager.normalizeRoomId(roomId, currentUser.uid)
        OnlineStatusManager.setChatActivity(normalizedRoomId, effectiveActivity)
    }

    // Helper for uploading chat media to Cloudinary CDN (reserving Supabase exclusively for avatars/banners)
    suspend fun uploadImageToSupabase(
        imageBytes: ByteArray,
        extension: String = "jpg",
        onProgress: ((Int) -> Unit)? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            CloudinaryClient.uploadImage(imageBytes, folder = "chat_media", onProgress = onProgress)
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error uploading chat image to Cloudinary", e)
            null
        }
    }

    // Helper for uploading audio voice note to Cloudinary CDN
        suspend fun uploadVideoToSupabase(
            videoBytes: ByteArray,
            extension: String = "mp4",
            onProgress: ((Int) -> Unit)? = null
        ): String? = withContext(Dispatchers.IO) {
        try {
            CloudinaryClient.uploadVideo(videoBytes, folder = "chat_videos", onProgress = onProgress)
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error uploading video", e)
            null
        }
    }

suspend fun uploadAudioToSupabase(audioBytes: ByteArray, extension: String = "m4a"): String? = withContext(Dispatchers.IO) {
        try {
            CloudinaryClient.uploadAudio(audioBytes, extension = extension, folder = "chat_audio")
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error uploading chat audio to Cloudinary", e)
            null
        }
    }

    suspend fun toggleReaction(messageId: String, roomId: String, emoji: String): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            // 1. Update Firestore
            val msgRef = chatsCollection.document(roomId).collection("messages").document(messageId)
            firestore.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (snap.exists()) {
                    val msg = snap.toChatMessageSafe()
                    if (msg != null) {
                        val updatedReactions = msg.reactions.toMutableMap()
                        if (updatedReactions[currentUser.uid] == emoji) {
                            updatedReactions.remove(currentUser.uid)
                        } else {
                            updatedReactions[currentUser.uid] = emoji
                        }
                        tx.update(msgRef, "reactions", updatedReactions)
                    }
                }
            }.await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error toggling reaction", e)
            false
        }
    }


    suspend fun addReaction(messageId: String, roomId: String, emoji: String): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val msgRef = chatsCollection.document(roomId).collection("messages").document(messageId)
            firestore.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (snap.exists()) {
                    val msg = snap.toChatMessageSafe()
                    if (msg != null) {
                        val updatedReactions = msg.reactions.toMutableMap()
                        if (updatedReactions[currentUser.uid] != emoji) {
                            updatedReactions[currentUser.uid] = emoji
                            tx.update(msgRef, "reactions", updatedReactions)
                        }
                    }
                }
            }.await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error adding reaction", e)
            false
        }
    }

    suspend fun pinMessage(roomId: String, messageId: String?, messageText: String?): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val roomRef = chatsCollection.document(roomId)
            if (messageId != null && messageText != null) {
                roomRef.update(
                    mapOf(
                        "pinnedMessageId" to messageId,
                        "pinnedMessageText" to messageText,
                        "pinnedMessageBy" to currentUser.uid,
                        "pinnedAt" to System.currentTimeMillis()
                    )
                ).await()
            } else {
                roomRef.update(
                    mapOf(
                        "pinnedMessageId" to null,
                        "pinnedMessageText" to null,
                        "pinnedMessageBy" to null,
                        "pinnedAt" to 0L
                    )
                ).await()
            }
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error pinning/unpinning message", e)
            false
        }
    }

    suspend fun blockUser(targetUserId: String, isBlocked: Boolean): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val userRef = usersCollection.document(currentUser.uid)
            val operation = if (isBlocked) {
                com.google.firebase.firestore.FieldValue.arrayUnion(targetUserId)
            } else {
                com.google.firebase.firestore.FieldValue.arrayRemove(targetUserId)
            }
            userRef.update("blockedUsers", operation).await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error updating blocked status for $targetUserId", e)
            false
        }
    }

    suspend fun reportUser(
        reportedUserId: String?,
        roomId: String,
        reason: String,
        snippetMessages: List<String>
    ): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val reportDoc = firestore.collection("reports").document()
            val reportData = mapOf(
                "id" to reportDoc.id,
                "reporterId" to currentUser.uid,
                "reportedUserId" to (reportedUserId ?: ""),
                "roomId" to roomId,
                "reason" to reason,
                "snippetMessages" to snippetMessages,
                "timestamp" to System.currentTimeMillis(),
                "status" to "pending"
            )
            reportDoc.set(reportData).await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error submitting abuse report", e)
            false
        }
    }

    suspend fun loadBlockedUsers(): Set<String> = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext emptySet()
        try {
            val doc = usersCollection.document(currentUser.uid).get().await()
            val list = doc.get("blockedUsers") as? List<*> ?: emptyList<Any>()
            list.mapNotNull { it?.toString() }.toSet()
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error loading blocked users", e)
            emptySet()
        }
    }

    private fun decryptMessagePlaintextForPreview(msg: ChatMessage, roomId: String): String {
        if (msg.iv.isEmpty()) {
            return com.chroma.studio.utils.DataCompressionUtils.decompressText(msg.text)
        }
        val cacheKey = "${msg.id}_${msg.text.hashCode()}_${msg.iv}"
        val cached = decryptedMessageCache[cacheKey]
        if (cached != null) return cached

        var plain = ""
        val uid = auth.currentUser?.uid
        try {
            val fb = msg.encryptedAesKeys["_room_fallback"]
            if (!fb.isNullOrEmpty() && fb.contains(":")) {
                val parts = fb.split(":", limit = 2)
                val rk = com.chroma.studio.utils.CryptoHelper.deriveRoomKey(roomId)
                val aesB64 = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(parts[0], parts[1], rk)
                if (aesB64.isNotEmpty()) {
                    val aesBytes = android.util.Base64.decode(aesB64, android.util.Base64.NO_WRAP)
                    plain = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(msg.text, msg.iv, aesBytes)
                }
            }
        } catch (_: Exception) {}

        if (plain.isEmpty() && uid != null && msg.encryptedAesKeys.containsKey(uid)) {
            try {
                val aesBytes = com.chroma.studio.utils.CryptoHelper.decryptAESKeyWithRSA(msg.encryptedAesKeys[uid]!!)
                if (aesBytes != null) {
                    plain = com.chroma.studio.utils.CryptoHelper.decryptMessageWithAES(msg.text, msg.iv, aesBytes)
                }
            } catch (_: Exception) {}
        }

        if (plain.isEmpty()) {
            return ""
        }
        val decompressed = com.chroma.studio.utils.DataCompressionUtils.decompressText(plain)
        decryptedMessageCache[cacheKey] = decompressed
        return decompressed
    }

    private suspend fun refreshRoomMetadataAfterDelete(
        canonicalRoomId: String,
        deletedIds: Set<String>
    ) {
        try {
            val roomRef = chatsCollection.document(canonicalRoomId)
            val roomSnap = try { roomRef.get(Source.SERVER).await() } catch (_: Exception) {
                try { roomRef.get().await() } catch (_: Exception) { null }
            }
            if (roomSnap == null || !roomSnap.exists()) return
            val existingRoom = roomSnap.toChatRoomSafe()

            val latestDocsSnap = try {
                roomRef.collection("messages")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(10)
                    .get(Source.SERVER)
                    .await()
            } catch (_: Exception) {
                roomRef.collection("messages")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(10)
                    .get()
                    .await()
            }

            val latestRemaining = latestDocsSnap.documents
                .mapNotNull { doc -> doc.toChatMessageSafe()?.let { if (it.id.isBlank() || it.id != doc.id) it.copy(id = doc.id) else it } }
                .firstOrNull { it.id !in deletedIds }

            val updates = if (latestRemaining != null) {
                val decrypted = if (latestRemaining.iv.isNotEmpty() || latestRemaining.text.startsWith("gz:")) {
                    decryptMessagePlaintextForPreview(latestRemaining, canonicalRoomId)
                } else {
                    latestRemaining.text
                }
                val preview = com.chroma.studio.chat.data.MessageDeletionLogic.formatLastMessagePreview(
                    msg = latestRemaining,
                    decryptedText = decrypted.ifEmpty { null }
                )
                mutableMapOf<String, Any?>(
                    "lastMessage" to preview,
                    "lastMessageTime" to latestRemaining.timestamp,
                    "lastSender" to latestRemaining.senderId.ifBlank { null },
                    "lastMessageId" to latestRemaining.id,
                    "lastMessageIsRead" to (latestRemaining.isRead || latestRemaining.readBy.isNotEmpty()),
                    "lastMessageIsDelivered" to (latestRemaining.isDelivered || latestRemaining.deliveredTo.isNotEmpty() || latestRemaining.isRead)
                )
            } else {
                mutableMapOf<String, Any?>(
                    "lastMessage" to "",
                    "lastMessageTime" to 0L,
                    "lastSender" to null,
                    "lastMessageId" to null,
                    "lastMessageIsRead" to false,
                    "lastMessageIsDelivered" to false
                )
            }
            if (existingRoom != null && !existingRoom.pinnedMessageId.isNullOrBlank() && existingRoom.pinnedMessageId in deletedIds) {
                updates["pinnedMessageId"] = null
                updates["pinnedMessageText"] = null
                updates["pinnedMessageBy"] = null
                updates["pinnedAt"] = 0L
            }

            roomRef.update(updates).await()
        } catch (ex: Exception) {
            Log.w("SupabaseChatRepository", "Could not refresh lastMessage after delete in $canonicalRoomId", ex)
        }
    }

    suspend fun deleteMessage(messageId: String, roomId: String): Boolean =
        deleteMessages(listOf(messageId), roomId)

    /**
     * Hard-deletes one or more authored messages from Firestore for everyone in [roomId],
     * safely ignoring local-only or already-deleted IDs, then refreshes room metadata once.
     */
    suspend fun deleteMessages(messageIds: List<String>, roomId: String): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        val canonicalRoomId = resolveCanonicalRoomId(roomId, currentUser.uid)
        val cleanIds = messageIds.map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("last_") }
            .distinct()
        if (cleanIds.isEmpty() || canonicalRoomId.isBlank()) return@withContext true

        val messagesRef = chatsCollection.document(canonicalRoomId).collection("messages")
        var allSucceeded = true

        try {
            for (chunk in cleanIds.chunked(400)) {
                try {
                    val batch = firestore.batch()
                    for (id in chunk) {
                        batch.delete(messagesRef.document(id))
                    }
                    batch.commit().await()
                } catch (batchErr: Exception) {
                    if (batchErr is kotlinx.coroutines.CancellationException) throw batchErr
                    Log.w(
                        "SupabaseChatRepository",
                        "Batch delete fallback to per-message delete for ${chunk.size} items in $canonicalRoomId",
                        batchErr
                    )
                    for (id in chunk) {
                        val docRef = messagesRef.document(id)
                        try {
                            docRef.delete().await()
                        } catch (docErr: FirebaseFirestoreException) {
                            when (docErr.code) {
                                FirebaseFirestoreException.Code.NOT_FOUND -> {
                                    // Already deleted
                                }
                                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                                    // Firestore rules throw PERMISSION_DENIED on `resource.data.senderId` if the
                                    // doc doesn't exist yet/anymore; verify before treating as failure.
                                    val stillExists = try {
                                        docRef.get(Source.SERVER).await().exists()
                                    } catch (_: Exception) {
                                        true
                                    }
                                    if (stillExists) {
                                        Log.e("SupabaseChatRepository", "Permission denied deleting message $id in $canonicalRoomId", docErr)
                                        allSucceeded = false
                                    }
                                }
                                else -> {
                                    Log.e("SupabaseChatRepository", "Firestore error deleting message $id", docErr)
                                    allSucceeded = false
                                }
                            }
                        } catch (docErr: Exception) {
                            if (docErr is kotlinx.coroutines.CancellationException) throw docErr
                            Log.e("SupabaseChatRepository", "Error deleting message $id", docErr)
                            allSucceeded = false
                        }
                    }
                }
            }

            refreshRoomMetadataAfterDelete(canonicalRoomId, cleanIds.toSet())
            allSucceeded
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e("SupabaseChatRepository", "Error deleting messages in $canonicalRoomId", e)
            false
        }
    }

    suspend fun editMessage(messageId: String, roomId: String, newText: String): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val canonicalRoomId = resolveCanonicalRoomId(roomId, currentUser.uid)
            val (finalText, finalIv, finalEncryptedKeys) = encryptPayload(canonicalRoomId, newText, currentUser.uid)
            chatsCollection.document(canonicalRoomId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to finalText,
                        "iv" to finalIv,
                        "encryptedAesKeys" to finalEncryptedKeys,
                        "isEdited" to true
                    )
                )
                .await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error editing message", e)
            false
        }
    }

    suspend fun deleteMessageForMe(messageId: String, roomId: String): Boolean =
        deleteMessagesForMe(listOf(messageId), roomId)

    suspend fun deleteMessagesForMe(messageIds: List<String>, roomId: String): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        val canonicalRoomId = resolveCanonicalRoomId(roomId, currentUser.uid)
        val cleanIds = messageIds.map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("last_") }
            .distinct()
        if (cleanIds.isEmpty() || canonicalRoomId.isBlank()) return@withContext true

        val messagesRef = chatsCollection.document(canonicalRoomId).collection("messages")
        var allSucceeded = true

        try {
            for (chunk in cleanIds.chunked(400)) {
                try {
                    val batch = firestore.batch()
                    for (id in chunk) {
                        batch.update(messagesRef.document(id), "deletedFor", FieldValue.arrayUnion(currentUser.uid))
                    }
                    batch.commit().await()
                } catch (batchErr: Exception) {
                    if (batchErr is kotlinx.coroutines.CancellationException) throw batchErr
                    Log.w(
                        "SupabaseChatRepository",
                        "Batch deleteForMe fallback to per-message update in $canonicalRoomId",
                        batchErr
                    )
                    for (id in chunk) {
                        val docRef = messagesRef.document(id)
                        try {
                            docRef.update("deletedFor", FieldValue.arrayUnion(currentUser.uid)).await()
                        } catch (docErr: FirebaseFirestoreException) {
                            if (docErr.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                                // Already deleted from server
                            } else if (docErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                                val stillExists = try {
                                    docRef.get(Source.SERVER).await().exists()
                                } catch (_: Exception) {
                                    true
                                }
                                if (stillExists) {
                                    Log.e("SupabaseChatRepository", "Permission denied deleting message $id for me", docErr)
                                    allSucceeded = false
                                }
                            } else {
                                Log.e("SupabaseChatRepository", "Firestore error deleting message $id for me", docErr)
                                allSucceeded = false
                            }
                        } catch (docErr: Exception) {
                            if (docErr is kotlinx.coroutines.CancellationException) throw docErr
                            Log.e("SupabaseChatRepository", "Error deleting message $id for me", docErr)
                            allSucceeded = false
                        }
                    }
                }
            }
            allSucceeded
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e("SupabaseChatRepository", "Error deleting messages for me in $canonicalRoomId", e)
            false
        }
    }

    suspend fun deleteChat(roomId: String) = withContext(Dispatchers.IO) {
        try {
            val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return@withContext
            val roomRef = chatsCollection.document(roomId)
            val deleteTimestamp = System.currentTimeMillis()

            // Use a transaction to atomically mark deletion and check if all users deleted
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(roomRef)
                val room = snapshot.toChatRoomSafe() ?: return@runTransaction

                // Add to deletedBy and set deletion timestamp
                val updatedDeletedBy = room.deletedBy.toMutableList()
                if (!updatedDeletedBy.contains(currentUserId)) {
                    updatedDeletedBy.add(currentUserId)
                }
                val updatedDeletedAt = room.deletedAt.toMutableMap()
                updatedDeletedAt[currentUserId] = deleteTimestamp

                transaction.update(roomRef, mapOf(
                    "deletedBy" to updatedDeletedBy,
                    "deletedAt" to updatedDeletedAt
                ))
            }.await()

            // After the transaction, check if all participants have deleted
            val roomDoc = roomRef.get().await()
            val room = roomDoc.toChatRoomSafe()
            if (room != null) {
                val allDeleted = room.participants.all { room.deletedBy.contains(it) }
                if (allDeleted) {
                    // Both users deleted — permanently purge all messages
                    purgeMessages(roomId)
                    // Reset room to clean state (keeps the document for future chats)
                    roomRef.update(mapOf(
                        "lastMessage" to "",
                        "lastSender" to null,
                        "lastMessageTime" to 0L,
                        "unreadCount" to room.participants.associateWith { 0 }
                    )).await()
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e("SupabaseChatRepo", "deleteChat error", e)
        }
    }

    private suspend fun purgeMessages(roomId: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            val messagesRef = chatsCollection.document(roomId).collection("messages")
            // Only purge messages authored by currentUser to comply with Firestore senderId delete rule
            var snapshot = messagesRef.whereEqualTo("senderId", uid).limit(100).get().await()
            while (snapshot.documents.isNotEmpty()) {
                val batch = firestore.batch()
                for (doc in snapshot.documents) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
                snapshot = messagesRef.whereEqualTo("senderId", uid).limit(100).get().await()
            }
            android.util.Log.d("SupabaseChatRepo", "Purged own messages from $roomId")
        } catch (e: Exception) {
            android.util.Log.e("SupabaseChatRepo", "Error purging messages for $roomId", e)
        }
    }

    suspend fun uploadGroupImageAndUpdate(roomId: String, imageBytes: ByteArray, extension: String) {
        try {
            val imageUrl = uploadImageToSupabase(imageBytes, extension)
            if (imageUrl != null) {
                updateGroupImage(roomId, imageUrl)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e("SupabaseChatRepo", "uploadGroupImageAndUpdate error", e)
        }
    }

    suspend fun loadMutedChatIds(): Set<String> {
        val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return emptySet()
        return try {
            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            val snapshot = db.collection("user_chat_prefs")
                .whereEqualTo("userId", currentUserId)
                .whereEqualTo("muted", true)
                .get().await()
            snapshot.documents.mapNotNull { it.getString("roomId") }.toSet()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            emptySet()
        }
    }

    suspend fun muteChat(roomId: String, mute: Boolean) {
        try {
            val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return
            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            val ref = db.collection("user_chat_prefs").document("${currentUserId}_${roomId}")
            if (mute) {
                ref.set(mapOf("muted" to true, "roomId" to roomId, "userId" to currentUserId)).await()
            } else {
                ref.delete().await()
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e("SupabaseChatRepo", "muteChat error", e)
        }
    }

    suspend fun archiveChat(roomId: String, archive: Boolean) = withContext(Dispatchers.IO) {
        val currentUserId = auth.currentUser?.uid ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            if (archive) {
                roomRef.update("archivedBy", com.google.firebase.firestore.FieldValue.arrayUnion(currentUserId)).await()
            } else {
                roomRef.update("archivedBy", com.google.firebase.firestore.FieldValue.arrayRemove(currentUserId)).await()
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e("SupabaseChatRepo", "archiveChat error", e)
        }
    }

    suspend fun clearChatHistory(roomId: String) = withContext(Dispatchers.IO) {
        val currentUserId = auth.currentUser?.uid ?: return@withContext
        try {
            val roomRef = chatsCollection.document(roomId)
            roomRef.update("deletedAt.$currentUserId", System.currentTimeMillis()).await()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e("SupabaseChatRepo", "clearChatHistory error", e)
        }
    }

    suspend fun votePoll(
        roomId: String,
        messageId: String,
        optionIndex: Int,
        allowMultiple: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val msgRef = chatsCollection.document(roomId).collection("messages").document(messageId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(msgRef)
                val msg = snapshot.toChatMessageSafe() ?: return@runTransaction
                val currentVotes = msg.pollVotes.toMutableMap()
                val userCurrentVote = currentVotes[currentUser.uid] ?: ""
                val userIndices = if (userCurrentVote.isEmpty()) mutableListOf() else userCurrentVote.split(",").filter { it.isNotBlank() }.toMutableList()

                val optStr = optionIndex.toString()
                if (userIndices.contains(optStr)) {
                    userIndices.remove(optStr)
                } else {
                    if (!allowMultiple) {
                        userIndices.clear()
                    }
                    userIndices.add(optStr)
                }

                if (userIndices.isEmpty()) {
                    currentVotes.remove(currentUser.uid)
                } else {
                    currentVotes[currentUser.uid] = userIndices.joinToString(",")
                }
                transaction.update(msgRef, "pollVotes", currentVotes)
            }.await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error voting on poll", e)
            false
        }
    }


    suspend fun retractPollVote(
        roomId: String,
        messageId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val currentUser = auth.currentUser ?: return@withContext false
        try {
            val msgRef = chatsCollection.document(roomId).collection("messages").document(messageId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(msgRef)
                val msg = snapshot.toChatMessageSafe() ?: return@runTransaction
                val currentVotes = msg.pollVotes.toMutableMap()
                currentVotes.remove(currentUser.uid)
                transaction.update(msgRef, "pollVotes", currentVotes)
            }.await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error retracting poll vote", e)
            false
        }
    }

    suspend fun closePoll(
        roomId: String,
        messageId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val currentUid = auth.currentUser?.uid
        val canonicalRoomId = resolveCanonicalRoomId(roomId, currentUid)
        try {
            val msgRef = chatsCollection.document(canonicalRoomId).collection("messages").document(messageId)
            msgRef.update("isPollClosed", true).await()
            true
        } catch (e: Exception) {
            Log.e("SupabaseChatRepository", "Error closing poll", e)
            false
        }
    }
}
