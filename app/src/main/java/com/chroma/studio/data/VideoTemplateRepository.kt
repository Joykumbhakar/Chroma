package com.chroma.studio.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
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

    suspend fun getTemplateById(templateId: String): VideoTemplateRecord? = withContext(Dispatchers.IO) {
        val cleanId = templateId.trim()
        if (cleanId.isBlank()) return@withContext null
        _templates.value.firstOrNull { it.id == cleanId }?.let { return@withContext it }
        BuiltInVideoTemplates.all.firstOrNull { it.first.id == cleanId }?.first?.let { return@withContext it }
        try {
            val snap = collection.document(cleanId).get().await()
            val rec = snap.toObject(VideoTemplateRecord::class.java)?.let {
                if (it.id.isBlank()) it.copy(id = snap.id) else it
            }
            if (rec != null) {
                _templates.value = (listOf(rec) + _templates.value).distinctBy { it.id }
            }
            rec
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading template $cleanId: ${e.message}")
            null
        }
    }

    suspend fun publishTemplate(
        context: Context,
        document: VideoTemplateDocument,
        category: String,
        previewBitmap: Bitmap? = null,
        previewVideoFile: File? = null,
        fallbackMediaUri: Uri? = null,
        publishToCommunity: Boolean = true
    ): Result<VideoTemplateRecord> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser
            if (publishToCommunity && user == null) {
                return@withContext Result.failure(IllegalStateException("Sign in to publish templates to Community."))
            }

            // If creator used local/extracted audio without a remote stream URL, upload it so all devices hear it
            val resolvedAudio = document.audio?.let { spec ->
                val rawUrl = spec.musicAudioUrl.orEmpty().trim()
                val localUriStr = spec.localAudioUriString.orEmpty().trim()
                if (publishToCommunity && rawUrl.isBlank() && localUriStr.isNotBlank()) {
                    val uploadedAudioUrl = uploadLocalAudioUri(context, localUriStr)
                    if (!uploadedAudioUrl.isNullOrBlank()) {
                        spec.copy(musicAudioUrl = uploadedAudioUrl, localAudioUriString = null)
                    } else {
                        spec.copy(localAudioUriString = null)
                    }
                } else {
                    spec.copy(localAudioUriString = null)
                }
            }
            val cleanedDoc = document.copy(audio = resolvedAudio)

            val templateId = cleanedDoc.id.ifBlank {
                if (publishToCommunity) collection.document().id else java.util.UUID.randomUUID().toString()
            }
            val finalDoc = cleanedDoc.copy(id = templateId)
            val finalCompressed = VideoTemplateEngine.compressToStoragePayload(finalDoc)

            // Save raw + compressed `.json` locally for instant offline access
            saveLocalTemplateJson(context, templateId, finalCompressed.rawJson)

            // Guarantee a cover frame whenever video/media source is available
            var ownedFallbackBitmap: Bitmap? = null
            val effectiveBitmap = previewBitmap?.takeIf { !it.isRecycled } ?: run {
                val probeTarget = previewVideoFile?.let { Uri.fromFile(it) } ?: fallbackMediaUri
                if (probeTarget != null) {
                    extractFirstFrameBitmap(context, probeTarget)?.also { ownedFallbackBitmap = it }
                } else null
            }

            // Upload cover thumbnail + optional looping preview MP4 when publishing
            var previewUrl = ""
            if (effectiveBitmap != null && publishToCommunity) {
                val out = ByteArrayOutputStream()
                effectiveBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                previewUrl = CloudinaryClient.uploadImage(
                    imageBytes = out.toByteArray(),
                    folder = "oscellion/video_templates"
                ).orEmpty()
            }
            ownedFallbackBitmap?.let { if (!it.isRecycled) it.recycle() }

            var previewVideoUrl = ""
            if (previewVideoFile != null && previewVideoFile.exists() && previewVideoFile.length() > 0L && publishToCommunity) {
                previewVideoUrl = CloudinaryClient.uploadVideoFile(
                    file = previewVideoFile,
                    folder = "oscellion/video_template_previews"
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
            val audioTitle = finalDoc.audio?.musicTitle?.takeIf { it.isNotBlank() }
                ?: finalDoc.audio?.name?.takeIf { it.isNotBlank() }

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
                previewVideoUrl = previewVideoUrl,
                previewAudioTitle = audioTitle,
                compressedTemplateJson = finalCompressed.compressedText,
                rawSizeBytes = finalCompressed.rawSizeBytes,
                compressedSizeBytes = finalCompressed.compressedSizeBytes,
                useCount = 0,
                likesCount = 0,
                likedBy = emptyList(),
                savedBy = emptyList(),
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
        _templates.value = _templates.value.map { tpl ->
            if (tpl.id == templateId) tpl.copy(useCount = tpl.useCount + 1) else tpl
        }
        withContext(Dispatchers.IO) {
            try {
                collection.document(templateId).update("useCount", FieldValue.increment(1L)).await()
            } catch (_: Exception) {
                // Non-fatal counter bump
            }
        }
    }

    suspend fun deleteTemplate(context: Context, templateId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Sign in to delete templates."))
            if (templateId.isBlank() || templateId.startsWith("builtin_")) {
                return@withContext Result.failure(IllegalArgumentException("Built-in templates cannot be deleted."))
            }
            val existing = _templates.value.firstOrNull { it.id == templateId }
            if (existing != null && existing.creatorId.isNotBlank() && existing.creatorId != uid && existing.creatorId != "local_creator") {
                return@withContext Result.failure(SecurityException("Only the template creator can delete this template."))
            }
            if (existing?.creatorId != "local_creator") {
                collection.document(templateId).delete().await()
            }
            runCatching { File(File(context.filesDir, "video_templates"), "$templateId.json").delete() }
            _templates.value = _templates.value.filterNot { it.id == templateId }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed deleting video template $templateId", e)
            Result.failure(e)
        }
    }

    suspend fun updateTemplateMetadata(
        templateId: String,
        title: String,
        description: String,
        category: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Sign in to edit templates."))
            val cleanTitle = title.trim().ifBlank { return@withContext Result.failure(IllegalArgumentException("Title cannot be empty.")) }
            val cleanDesc = description.trim()
            val cleanCat = category.trim().ifBlank { "Trending" }
            val existing = _templates.value.firstOrNull { it.id == templateId }
            if (existing != null && existing.creatorId != uid) {
                return@withContext Result.failure(SecurityException("Only the template creator can edit this template."))
            }
            collection.document(templateId).update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to cleanCat
                )
            ).await()
            _templates.value = _templates.value.map { tpl ->
                if (tpl.id == templateId) tpl.copy(title = cleanTitle, description = cleanDesc, category = cleanCat) else tpl
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed updating video template $templateId", e)
            Result.failure(e)
        }
    }

    suspend fun loadUserTemplates(creatorId: String, limit: Long = 40): List<VideoTemplateRecord> = withContext(Dispatchers.IO) {
        if (creatorId.isBlank()) return@withContext emptyList()
        try {
            val snap = collection
                .whereEqualTo("creatorId", creatorId)
                .limit(limit)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                doc.toObject(VideoTemplateRecord::class.java)?.let { rec ->
                    if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }.sortedByDescending { it.timestamp }
            _templates.value = (list + _templates.value).distinctBy { it.id }
            list
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading creator video templates: ${e.message}")
            _templates.value.filter { it.creatorId == creatorId && !it.isBuiltIn }
        }
    }

    suspend fun loadSavedTemplates(userId: String, limit: Long = 40): List<VideoTemplateRecord> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        try {
            val snap = collection
                .whereArrayContains("savedBy", userId)
                .limit(limit)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                doc.toObject(VideoTemplateRecord::class.java)?.let { rec ->
                    if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }.sortedByDescending { it.timestamp }
            _templates.value = (list + _templates.value).distinctBy { it.id }
            list
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading saved video templates: ${e.message}")
            _templates.value.filter { it.savedBy.contains(userId) && !it.isBuiltIn }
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

    private fun uploadLocalAudioUri(context: Context, uriString: String): String? {
        return try {
            val uri = Uri.parse(uriString)
            if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                return uriString
            }
            val bytes = when {
                uri.scheme.equals("file", true) || uri.scheme.isNullOrBlank() -> {
                    val file = File(uri.path ?: uriString)
                    if (!file.exists() || file.length() > 12L * 1024L * 1024L) return null
                    file.readBytes()
                }
                else -> {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(16 * 1024)
                        var total = 0
                        while (true) {
                            val read = input.read(chunk)
                            if (read <= 0) break
                            total += read
                            if (total > 12 * 1024 * 1024) return null
                            buffer.write(chunk, 0, read)
                        }
                        buffer.toByteArray()
                    } ?: return null
                }
            }
            if (bytes.isEmpty()) return null
            kotlinx.coroutines.runBlocking {
                CloudinaryClient.uploadAudio(
                    audioBytes = bytes,
                    extension = "m4a",
                    folder = "oscellion/template_audio"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Local audio upload failed: ${e.message}")
            null
        }
    }

    private fun extractFirstFrameBitmap(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            try {
                retriever.setDataSource(context, uri)
            } catch (_: Throwable) {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    retriever.setDataSource(pfd.fileDescriptor)
                }
            }
            retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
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
