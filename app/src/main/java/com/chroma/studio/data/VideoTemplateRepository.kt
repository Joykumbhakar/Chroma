package com.chroma.studio.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.model.VideoTemplateRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Coordinates publishing, caching, decompressing, and fetching CapCut-style video templates.
 * Stores compressed GZIP+Base64 `.json` payloads in Firestore (`video_templates` collection)
 * and persists compact `.json` copies locally in `filesDir/video_templates/`.
 */
class VideoTemplateRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val collection = db.collection("video_templates")

    companion object {
        private const val TAG = "VideoTemplateRepo"

        @Volatile
        private var instance: VideoTemplateRepository? = null

        fun getInstance(): VideoTemplateRepository =
            instance ?: synchronized(this) {
                instance ?: VideoTemplateRepository().also { instance = it }
            }
    }

    private val _templates = MutableStateFlow<List<VideoTemplateRecord>>(
        BuiltInVideoTemplates.all.map { it.first }
    )
    val templates: StateFlow<List<VideoTemplateRecord>> = _templates.asStateFlow()

    suspend fun loadTemplates(limit: Long = 30): List<VideoTemplateRecord> = withContext(Dispatchers.IO) {
        val remote = try {
            val snap = collection
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                doc.toObject(VideoTemplateRecord::class.java)?.let { rec ->
                    if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load remote templates: ${e.message}")
            emptyList()
        }

        val builtIns = BuiltInVideoTemplates.all.map { it.first }
        val merged = (remote + builtIns).distinctBy { it.id }
        _templates.value = merged
        merged
    }

    suspend fun publishTemplate(
        context: Context,
        document: VideoTemplateDocument,
        category: String,
        previewBitmap: Bitmap? = null,
        publishToCommunity: Boolean = true
    ): Result<VideoTemplateRecord> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser
            if (publishToCommunity && user == null) {
                return@withContext Result.failure(IllegalStateException("Sign in to publish templates to Community."))
            }

            val compressed = VideoTemplateEngine.compressToStoragePayload(document)
            val templateId = document.id.ifBlank {
                if (publishToCommunity) collection.document().id else java.util.UUID.randomUUID().toString()
            }
            val finalDoc = document.copy(id = templateId)
            val finalCompressed = if (finalDoc.id != document.id) {
                VideoTemplateEngine.compressToStoragePayload(finalDoc)
            } else {
                compressed
            }

            // Save raw + compressed `.json` locally for instant offline access
            saveLocalTemplateJson(context, templateId, finalCompressed.rawJson)

            // Upload cover thumbnail when available
            var previewUrl = ""
            if (previewBitmap != null && publishToCommunity) {
                val out = ByteArrayOutputStream()
                previewBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                previewUrl = CloudinaryClient.uploadImage(
                    imageBytes = out.toByteArray(),
                    folder = "oscellion/video_templates"
                ).orEmpty()
            }

            val profile = if (user != null) {
                runCatching { DiscoverRepository.getInstance().getUserProfile(user.uid) }.getOrNull()
            } else {
                null
            }

            val aspectLabel = when (finalDoc.aspectRatioName) {
                "SQUARE_1_1" -> "1:1"
                "WIDESCREEN_16_9" -> "16:9"
                "CINEMATIC_21_9" -> "21:9"
                else -> "9:16"
            }

            val record = VideoTemplateRecord(
                id = templateId,
                creatorId = user?.uid ?: "local_creator",
                authorUsername = profile?.username?.ifBlank { user?.displayName.orEmpty() }
                    ?: "creator",
                authorDisplayName = profile?.displayName?.ifBlank { profile.username }
                    ?: user?.displayName
                    ?: "Oscellion Creator",
                authorAvatarUrl = profile?.avatarUrl.orEmpty(),
                authorVerified = profile?.verified == true,
                authorVerifiedTone = profile?.verifiedTone,
                title = finalDoc.title,
                description = finalDoc.description,
                category = category.ifBlank { "Trending" },
                tags = finalDoc.tags,
                aspectRatio = aspectLabel,
                slotCount = finalDoc.slots.size,
                totalDurationSec = finalDoc.totalDurationSec,
                previewImageUrl = previewUrl,
                compressedTemplateJson = finalCompressed.compressedText,
                rawSizeBytes = finalCompressed.rawSizeBytes,
                compressedSizeBytes = finalCompressed.compressedSizeBytes,
                useCount = 0,
                likesCount = 0,
                timestamp = System.currentTimeMillis(),
                isBuiltIn = false
            )

            if (publishToCommunity) {
                collection.document(templateId).set(record).await()
            }

            val nextList = (listOf(record) + _templates.value).distinctBy { it.id }
            _templates.value = nextList
            Result.success(record)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to publish template", e)
            Result.failure(e)
        }
    }

    suspend fun incrementUseCount(templateId: String) {
        if (templateId.isBlank() || templateId.startsWith("builtin_")) return
        withContext(Dispatchers.IO) {
            try {
                collection.document(templateId).update("useCount", FieldValue.increment(1L)).await()
            } catch (_: Exception) {
                // Non-fatal counter bump
            }
        }
    }

    suspend fun toggleLike(templateId: String, userId: String, forceLike: Boolean = false) {
        if (templateId.isBlank() || userId.isBlank() || templateId.startsWith("builtin_")) return
        var currentlyLiked = false
        _templates.value = _templates.value.map { tpl ->
            if (tpl.id != templateId) tpl
            else {
                currentlyLiked = tpl.likedBy.contains(userId)
                if (forceLike && currentlyLiked) return@map tpl
                val nextLiked = if (forceLike) true else !currentlyLiked
                val nextLikedBy = if (nextLiked) (tpl.likedBy + userId).distinct() else (tpl.likedBy - userId)
                val delta = if (nextLiked && !currentlyLiked) 1 else if (!nextLiked && currentlyLiked) -1 else 0
                tpl.copy(
                    likesCount = maxOf(0, tpl.likesCount + delta),
                    likedBy = nextLikedBy
                )
            }
        }
        val shouldLike = if (forceLike) true else !currentlyLiked
        if (forceLike && currentlyLiked) return
        withContext(Dispatchers.IO) {
            try {
                val updates = if (shouldLike) {
                    mapOf(
                        "likedBy" to FieldValue.arrayUnion(userId),
                        "likesCount" to FieldValue.increment(1L)
                    )
                } else {
                    mapOf(
                        "likedBy" to FieldValue.arrayRemove(userId),
                        "likesCount" to FieldValue.increment(-1L)
                    )
                }
                collection.document(templateId).update(updates).await()
            } catch (_: Exception) {
                // Non-fatal offline/network failure
            }
        }
    }

    suspend fun toggleSave(templateId: String, userId: String) {
        if (templateId.isBlank() || userId.isBlank() || templateId.startsWith("builtin_")) return
        var currentlySaved = false
        _templates.value = _templates.value.map { tpl ->
            if (tpl.id != templateId) tpl
            else {
                currentlySaved = tpl.savedBy.contains(userId)
                val nextSavedBy = if (!currentlySaved) (tpl.savedBy + userId).distinct() else (tpl.savedBy - userId)
                tpl.copy(savedBy = nextSavedBy)
            }
        }
        val shouldSave = !currentlySaved
        withContext(Dispatchers.IO) {
            try {
                val updateVal = if (shouldSave) FieldValue.arrayUnion(userId) else FieldValue.arrayRemove(userId)
                collection.document(templateId).update("savedBy", updateVal).await()
            } catch (_: Exception) {
                // Non-fatal offline/network failure
            }
        }
    }

    private fun saveLocalTemplateJson(context: Context, templateId: String, rawJson: String) {
        try {
            val dir = File(context.filesDir, "video_templates")
            if (!dir.exists()) dir.mkdirs()
            File(dir, "$templateId.json").writeText(rawJson)
        } catch (e: Exception) {
            Log.w(TAG, "Could not cache template JSON locally: ${e.message}")
        }
    }
}
