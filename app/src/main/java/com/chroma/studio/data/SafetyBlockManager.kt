package com.chroma.studio.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Process-wide reactive Trust & Safety registry for the signed-in user:
 * - Mutual block enforcement (blocked + blockedBy) across Flash, Discover, Stories, Search, and Comments
 * - Mute (hides content without unfollowing)
 * - Restrict (quarantines comments & softens notifications)
 * - Hidden Words keyword filtering for comments & DM requests
 */
object SafetyBlockManager {
    private const val TAG = "SafetyBlockManager"

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private var activeUid: String? = null
    private var userDocListener: ListenerRegistration? = null
    private var blockedByListener: ListenerRegistration? = null

    private val _blockedUserIds = MutableStateFlow<Set<String>>(emptySet())
    val blockedUserIds: StateFlow<Set<String>> = _blockedUserIds.asStateFlow()

    private val _blockedByUserIds = MutableStateFlow<Set<String>>(emptySet())
    val blockedByUserIds: StateFlow<Set<String>> = _blockedByUserIds.asStateFlow()

    private val _mutedUserIds = MutableStateFlow<Set<String>>(emptySet())
    val mutedUserIds: StateFlow<Set<String>> = _mutedUserIds.asStateFlow()

    private val _restrictedUserIds = MutableStateFlow<Set<String>>(emptySet())
    val restrictedUserIds: StateFlow<Set<String>> = _restrictedUserIds.asStateFlow()

    private val _hiddenWords = MutableStateFlow<List<String>>(emptyList())
    val hiddenWords: StateFlow<List<String>> = _hiddenWords.asStateFlow()

    private val _hideOffensiveComments = MutableStateFlow(false)
    val hideOffensiveComments: StateFlow<Boolean> = _hideOffensiveComments.asStateFlow()

    private val defaultOffensiveWords = setOf(
        "kys", "kill yourself", "scam", "phishing", "free nitro", "crypto giveaway"
    )

    fun startObserving(uid: String? = auth.currentUser?.uid) {
        val targetUid = uid?.takeIf { it.isNotBlank() } ?: run {
            reset()
            return
        }
        if (activeUid == targetUid && userDocListener != null) return
        reset()
        activeUid = targetUid

        userDocListener = db.collection("users").document(targetUid)
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val blocked = ((snap.get("blockedUserIds") as? List<*>) ?: emptyList<Any?>())
                    .plus((snap.get("blockedUsers") as? List<*>) ?: emptyList<Any?>())
                    .mapNotNull { it as? String }
                    .filter { it.isNotBlank() }
                    .toSet()
                val muted = (snap.get("mutedUserIds") as? List<*>)
                    ?.mapNotNull { it as? String }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
                val restricted = (snap.get("restrictedUserIds") as? List<*>)
                    ?.mapNotNull { it as? String }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
                val words = (snap.get("hiddenWords") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.lowercase(Locale.ROOT) }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()

                _blockedUserIds.value = blocked
                _mutedUserIds.value = muted
                _restrictedUserIds.value = restricted
                _hiddenWords.value = words
                _hideOffensiveComments.value = snap.getBoolean("hideOffensiveComments") == true
            }

        blockedByListener = db.collection("users").document(targetUid)
            .collection("blocked_by")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                _blockedByUserIds.value = snap.documents.map { it.id }.toSet()
            }
    }

    fun reset() {
        userDocListener?.remove()
        userDocListener = null
        blockedByListener?.remove()
        blockedByListener = null
        activeUid = null
        _blockedUserIds.value = emptySet()
        _blockedByUserIds.value = emptySet()
        _mutedUserIds.value = emptySet()
        _restrictedUserIds.value = emptySet()
        _hiddenWords.value = emptyList()
        _hideOffensiveComments.value = false
    }

    fun isBlockedMutual(uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        return uid in _blockedUserIds.value || uid in _blockedByUserIds.value
    }

    fun isHiddenInFeed(creatorId: String?, viewerUid: String? = auth.currentUser?.uid): Boolean {
        if (creatorId.isNullOrBlank()) return false
        if (!viewerUid.isNullOrBlank() && creatorId == viewerUid) return false
        return isBlockedMutual(creatorId) || creatorId in _mutedUserIds.value
    }

    fun shouldHideComment(
        authorId: String?,
        text: String?,
        viewerUid: String? = auth.currentUser?.uid
    ): Boolean {
        if (!authorId.isNullOrBlank() && authorId == viewerUid) return false
        if (isBlockedMutual(authorId)) return true
        if (!authorId.isNullOrBlank() && authorId in _restrictedUserIds.value) return true
        return containsHiddenWord(text)
    }

    fun containsHiddenWord(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lower = text.lowercase(Locale.ROOT)
        if (_hiddenWords.value.any { word -> word.isNotBlank() && lower.contains(word) }) {
            return true
        }
        if (_hideOffensiveComments.value && defaultOffensiveWords.any { lower.contains(it) }) {
            return true
        }
        return false
    }

    suspend fun blockUser(targetUid: String): Boolean {
        val me = auth.currentUser?.uid ?: return false
        if (targetUid.isBlank() || targetUid == me) return false
        return try {
            _blockedUserIds.value = _blockedUserIds.value + targetUid
            val batch = db.batch()
            batch.update(db.collection("users").document(me), "blockedUserIds", FieldValue.arrayUnion(targetUid))
            batch.set(
                db.collection("users").document(targetUid).collection("blocked_by").document(me),
                mapOf("timestamp" to System.currentTimeMillis())
            )
            // Automatically sever follow edges cleanly
            batch.delete(db.collection("users").document(me).collection("following").document(targetUid))
            batch.delete(db.collection("users").document(me).collection("followers").document(targetUid))
            batch.delete(db.collection("users").document(targetUid).collection("followers").document(me))
            batch.delete(db.collection("users").document(targetUid).collection("following").document(me))
            batch.commit().await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "blockUser failed", e)
            false
        }
    }

    suspend fun unblockUser(targetUid: String): Boolean {
        val me = auth.currentUser?.uid ?: return false
        if (targetUid.isBlank()) return false
        return try {
            _blockedUserIds.value = _blockedUserIds.value - targetUid
            val batch = db.batch()
            batch.update(db.collection("users").document(me), "blockedUserIds", FieldValue.arrayRemove(targetUid))
            batch.update(db.collection("users").document(me), "blockedUsers", FieldValue.arrayRemove(targetUid))
            batch.delete(db.collection("users").document(targetUid).collection("blocked_by").document(me))
            batch.commit().await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "unblockUser failed", e)
            false
        }
    }

    suspend fun setUserMuted(targetUid: String, muted: Boolean): Boolean {
        val me = auth.currentUser?.uid ?: return false
        if (targetUid.isBlank() || targetUid == me) return false
        return try {
            _mutedUserIds.value = if (muted) _mutedUserIds.value + targetUid else _mutedUserIds.value - targetUid
            val op = if (muted) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            db.collection("users").document(me).update("mutedUserIds", op).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "setUserMuted failed", e)
            false
        }
    }

    suspend fun setUserRestricted(targetUid: String, restricted: Boolean): Boolean {
        val me = auth.currentUser?.uid ?: return false
        if (targetUid.isBlank() || targetUid == me) return false
        return try {
            _restrictedUserIds.value = if (restricted) _restrictedUserIds.value + targetUid else _restrictedUserIds.value - targetUid
            val op = if (restricted) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            db.collection("users").document(me).update("restrictedUserIds", op).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "setUserRestricted failed", e)
            false
        }
    }

    suspend fun updateHiddenWords(words: List<String>, hideOffensive: Boolean): Boolean {
        val me = auth.currentUser?.uid ?: return false
        val normalized = words.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct().take(200)
        return try {
            _hiddenWords.value = normalized
            _hideOffensiveComments.value = hideOffensive
            db.collection("users").document(me).update(
                mapOf(
                    "hiddenWords" to normalized,
                    "hideOffensiveComments" to hideOffensive
                )
            ).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "updateHiddenWords failed", e)
            false
        }
    }
}
