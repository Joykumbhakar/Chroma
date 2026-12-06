package com.chroma.studio.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import com.chroma.studio.ui.storystudio.PublishedStoryWidget
import com.chroma.studio.utils.DataCompressionUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

@Serializable
data class StoryTemplateFilterSpec(
    val preset: String = "Original",
    val brightness: Float = 100f,
    val contrast: Float = 100f,
    val saturate: Float = 100f,
    val sepia: Float = 0f,
    val grayscale: Float = 0f,
    val vignette: Float = 0f
)

@Serializable
data class StoryTemplateTextItemSpec(
    val text: String = "",
    val fontName: String = "SYSTEM",
    val colorArgb: Int = -1,
    val bgModeName: String = "CLEAN",
    val alignName: String = "CENTER",
    val sizeSp: Float = 32f,
    val animName: String = "NONE",
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f
)

@Serializable
data class StoryTemplateEmojiItemSpec(
    val emoji: String = "✨",
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f
)

@Serializable
data class StoryTemplatePointSpec(
    val x: Float = 0f,
    val y: Float = 0f
)

@Serializable
data class StoryTemplateStrokeSpec(
    val brushName: String = "PEN",
    val colorArgb: Int = -1,
    val emoji: String = "✨",
    val sizeDp: Float = 6f,
    val lineStyleName: String = "SOLID",
    val glowEnabled: Boolean = false,
    val points: List<StoryTemplatePointSpec> = emptyList()
)

@Serializable
data class StoryTemplateMusicSpec(
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val coverUrl: String = "",
    val audioUrl: String = "",
    val startSec: Int = 0,
    val durationSec: Int = 15,
    val showLyricsSticker: Boolean = true
)

/**
 * Full portable Instagram-style Story Template definition: preserves backdrop gradient,
 * filters, typography layers, emoji stickers, hand-drawn ink strokes, interactive widgets,
 * soundtrack, and optional transparent PNG overlay for custom photo cutouts & video stories.
 */
@Serializable
data class StoryTemplatePayload(
    val schemaVersion: Int = 1,
    val backdropIndex: Int = 0,
    val filters: StoryTemplateFilterSpec = StoryTemplateFilterSpec(),
    val textItems: List<StoryTemplateTextItemSpec> = emptyList(),
    val emojiItems: List<StoryTemplateEmojiItemSpec> = emptyList(),
    val strokes: List<StoryTemplateStrokeSpec> = emptyList(),
    val widgetItems: List<PublishedStoryWidget> = emptyList(),
    val musicTrack: StoryTemplateMusicSpec? = null,
    val overlayPngUrl: String = ""
)

@IgnoreExtraProperties
@Immutable
data class StoryTemplateRecord(
    val id: String = "",
    val creatorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerified: Boolean = false,
    val authorVerifiedTone: String? = null,
    val title: String = "",
    val prompt: String = "",
    val category: String = "Add Yours",
    val previewImageUrl: String = "",
    val overlayPngUrl: String = "",
    val backdropIndex: Int = 0,
    val elementCount: Int = 0,
    val compressedTemplateJson: String = "",
    val useCount: Int = 0,
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val savedBy: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    @get:com.google.firebase.firestore.Exclude
    val isBuiltIn: Boolean = false
)

data class PendingStoryTemplateHandoff(
    val template: StoryTemplateRecord,
    val payload: StoryTemplatePayload,
    val chosenMediaUri: Uri? = null,
    val chosenIsVideo: Boolean = false,
    val chosenVideoDurationMs: Long = 0L
)

object PendingStoryTemplateHandoffStore {
    private val pendingRef = AtomicReference<PendingStoryTemplateHandoff?>(null)

    fun set(handoff: PendingStoryTemplateHandoff) {
        pendingRef.set(handoff)
    }

    fun peek(): PendingStoryTemplateHandoff? = pendingRef.get()

    fun consume(): PendingStoryTemplateHandoff? = pendingRef.getAndSet(null)

    fun clear() {
        pendingRef.set(null)
    }
}

object StoryTemplateCompressionEngine {
    const val MAX_STORY_VIDEO_DURATION_MS: Long = 60_000L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun serialize(payload: StoryTemplatePayload): String = json.encodeToString(payload)

    fun deserialize(raw: String): StoryTemplatePayload? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<StoryTemplatePayload>(raw) }.getOrNull()
    }

    fun compress(payload: StoryTemplatePayload): String =
        DataCompressionUtils.compressText(serialize(payload))

    fun decompress(compressed: String): StoryTemplatePayload? {
        if (compressed.isBlank()) return null
        val plain = DataCompressionUtils.decompressText(compressed)
        return deserialize(plain)
    }

    fun isStoryVideoUrl(mediaUrl: String, mediaType: String = ""): Boolean {
        if (mediaType.equals("video", ignoreCase = true)) return true
        val lower = mediaUrl.trim().lowercase()
        if (lower.isBlank() || lower.startsWith("text:") || lower.startsWith("markdown://")) return false
        return lower.contains("/video/upload/") ||
            lower.endsWith(".mp4") ||
            lower.endsWith(".mov") ||
            lower.endsWith(".webm") ||
            lower.endsWith(".mkv") ||
            lower.contains(".mp4?")
    }

    fun clampStoryVideoDurationMs(durationMs: Long): Long =
        if (durationMs <= 0L) 15_000L else durationMs.coerceIn(3_000L, MAX_STORY_VIDEO_DURATION_MS)
}

object BuiltInStoryTemplates {
    val all: List<Pair<StoryTemplateRecord, StoryTemplatePayload>> by lazy {
        listOf(
            buildEntry(
                id = "builtin_story_add_yours_sunday",
                title = "Sunday Dump",
                prompt = "Show your favorite photo or short clip from today",
                category = "Add Yours",
                useCount = 940,
                payload = StoryTemplatePayload(
                    backdropIndex = 2,
                    filters = StoryTemplateFilterSpec(preset = "Warm Film", brightness = 104f, contrast = 106f, vignette = 24f),
                    textItems = listOf(
                        StoryTemplateTextItemSpec(
                            text = "SUNDAY RECAP",
                            fontName = "BOLD",
                            bgModeName = "PILL",
                            sizeSp = 24f,
                            animName = "POP_IN",
                            yDp = -215f
                        ),
                        StoryTemplateTextItemSpec(
                            text = "drop yours below ↓",
                            fontName = "ITALIC",
                            bgModeName = "TRANSLUCENT",
                            sizeSp = 18f,
                            yDp = 215f
                        )
                    ),
                    emojiItems = listOf(
                        StoryTemplateEmojiItemSpec(emoji = "✨", xDp = -110f, yDp = -195f, scale = 1.15f),
                        StoryTemplateEmojiItemSpec(emoji = "🎞️", xDp = 112f, yDp = -195f, scale = 1.1f)
                    )
                )
            ),
            buildEntry(
                id = "builtin_story_golden_frame",
                title = "POV: Golden Hour",
                prompt = "Add a photo or short lengthy video (up to 60s)",
                category = "Photo & Video",
                useCount = 720,
                payload = StoryTemplatePayload(
                    backdropIndex = 3,
                    filters = StoryTemplateFilterSpec(preset = "Golden", brightness = 106f, contrast = 108f, saturate = 115f, vignette = 28f),
                    textItems = listOf(
                        StoryTemplateTextItemSpec(
                            text = "GOLDEN HOUR",
                            fontName = "SERIF",
                            bgModeName = "CLEAN",
                            sizeSp = 30f,
                            animName = "GLIDE_UP",
                            yDp = -220f
                        ),
                        StoryTemplateTextItemSpec(
                            text = "captured in motion",
                            fontName = "MONO",
                            bgModeName = "OUTLINE",
                            sizeSp = 15f,
                            yDp = 210f
                        )
                    ),
                    emojiItems = listOf(
                        StoryTemplateEmojiItemSpec(emoji = "🌅", xDp = 0f, yDp = -175f, scale = 1.2f)
                    )
                )
            )
        )
    }

    private fun buildEntry(
        id: String,
        title: String,
        prompt: String,
        category: String,
        useCount: Int,
        payload: StoryTemplatePayload
    ): Pair<StoryTemplateRecord, StoryTemplatePayload> {
        val rec = StoryTemplateRecord(
            id = id,
            creatorId = "system_oscellion",
            authorUsername = "oscellion",
            authorDisplayName = "Oscellion Studio",
            authorVerified = true,
            title = title,
            prompt = prompt,
            category = category,
            backdropIndex = payload.backdropIndex,
            elementCount = payload.textItems.size + payload.emojiItems.size + payload.widgetItems.size + payload.strokes.size,
            compressedTemplateJson = StoryTemplateCompressionEngine.compress(payload),
            useCount = useCount,
            timestamp = 1796000000000L,
            isBuiltIn = true
        )
        return rec to payload
    }
}

class StoryTemplateRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val collection = db.collection("story_templates")

    companion object {
        private const val TAG = "StoryTemplateRepo"

        @Volatile
        private var instance: StoryTemplateRepository? = null

        fun getInstance(): StoryTemplateRepository =
            instance ?: synchronized(this) {
                instance ?: StoryTemplateRepository().also { instance = it }
            }
    }

    private val _templates = MutableStateFlow<List<StoryTemplateRecord>>(
        BuiltInStoryTemplates.all.map { it.first }
    )
    val templates: StateFlow<List<StoryTemplateRecord>> = _templates.asStateFlow()

    suspend fun loadTemplates(limit: Long = 30): List<StoryTemplateRecord> = withContext(Dispatchers.IO) {
        val remote = try {
            val snap = collection
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                doc.toObject(StoryTemplateRecord::class.java)?.let { rec ->
                    if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load remote story templates: ${e.message}")
            emptyList()
        }
        val builtIns = BuiltInStoryTemplates.all.map { it.first }
        val merged = (remote + builtIns).distinctBy { it.id }
        _templates.value = merged
        merged
    }

    suspend fun fetchTemplateWithPayload(templateId: String): Pair<StoryTemplateRecord, StoryTemplatePayload>? =
        withContext(Dispatchers.IO) {
            if (templateId.isBlank()) return@withContext null
            val builtIn = BuiltInStoryTemplates.all.firstOrNull { it.first.id == templateId }
            if (builtIn != null) return@withContext builtIn

            val cachedRec = _templates.value.firstOrNull { it.id == templateId }
            val rec = cachedRec ?: try {
                val doc = collection.document(templateId).get().await()
                doc.toObject(StoryTemplateRecord::class.java)?.let { r ->
                    if (r.id.isBlank()) r.copy(id = doc.id) else r
                }
            } catch (_: Exception) {
                null
            } ?: return@withContext null

            val payload = StoryTemplateCompressionEngine.decompress(rec.compressedTemplateJson)
                ?: StoryTemplatePayload(backdropIndex = rec.backdropIndex, overlayPngUrl = rec.overlayPngUrl)
            rec to payload
        }

    suspend fun publishStoryTemplate(
        context: Context,
        title: String,
        prompt: String,
        category: String = "Add Yours",
        payload: StoryTemplatePayload,
        previewBitmap: Bitmap? = null,
        overlayBitmap: Bitmap? = null
    ): Result<StoryTemplateRecord> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser
                ?: return@withContext Result.failure(IllegalStateException("Sign in to share Story Templates."))

            val docId = collection.document().id.ifBlank { UUID.randomUUID().toString() }

            var previewUrl = ""
            if (previewBitmap != null && !previewBitmap.isRecycled) {
                val out = ByteArrayOutputStream()
                previewBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                previewUrl = CloudinaryClient.uploadImage(
                    imageBytes = out.toByteArray(),
                    folder = "oscellion/story_templates"
                ).orEmpty()
            }

            var overlayUrl = payload.overlayPngUrl
            if (overlayUrl.isBlank() && overlayBitmap != null && !overlayBitmap.isRecycled) {
                val out = ByteArrayOutputStream()
                overlayBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                overlayUrl = CloudinaryClient.uploadImage(
                    imageBytes = out.toByteArray(),
                    folder = "oscellion/story_template_overlays"
                ).orEmpty()
            }

            val finalPayload = payload.copy(overlayPngUrl = overlayUrl)
            val compressed = StoryTemplateCompressionEngine.compress(finalPayload)

            val profile = runCatching { DiscoverRepository.getInstance().getUserProfile(user.uid) }.getOrNull()
            val elemCount = finalPayload.textItems.size +
                finalPayload.emojiItems.size +
                finalPayload.widgetItems.size +
                finalPayload.strokes.size

            val record = StoryTemplateRecord(
                id = docId,
                creatorId = user.uid,
                authorUsername = profile?.username?.ifBlank { user.displayName.orEmpty() } ?: "creator",
                authorDisplayName = profile?.displayName?.ifBlank { profile.username } ?: user.displayName ?: "Oscellion Creator",
                authorAvatarUrl = profile?.avatarUrl.orEmpty(),
                authorVerified = profile?.verified == true,
                authorVerifiedTone = profile?.verifiedTone,
                title = title.trim().ifBlank { "Story Template" },
                prompt = prompt.trim().ifBlank { "Add your photo or short video" },
                category = category.trim().ifBlank { "Add Yours" },
                previewImageUrl = previewUrl,
                overlayPngUrl = overlayUrl,
                backdropIndex = finalPayload.backdropIndex,
                elementCount = elemCount,
                compressedTemplateJson = compressed,
                useCount = 0,
                likesCount = 0,
                likedBy = emptyList(),
                savedBy = emptyList(),
                timestamp = System.currentTimeMillis(),
                isBuiltIn = false
            )

            saveLocalStoryTemplateJson(context, docId, StoryTemplateCompressionEngine.serialize(finalPayload))
            collection.document(docId).set(record).await()
            _templates.value = (listOf(record) + _templates.value).distinctBy { it.id }
            Result.success(record)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Failed publishing story template", e)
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
            } catch (_: Exception) {}
        }
    }

    suspend fun deleteStoryTemplate(context: Context, templateId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Sign in to delete story templates."))
            if (templateId.isBlank() || templateId.startsWith("builtin_")) {
                return@withContext Result.failure(IllegalArgumentException("Built-in templates cannot be deleted."))
            }
            val existing = _templates.value.firstOrNull { it.id == templateId }
            if (existing != null && existing.creatorId != uid) {
                return@withContext Result.failure(SecurityException("Only the template creator can delete this template."))
            }
            collection.document(templateId).delete().await()
            runCatching { File(File(context.filesDir, "story_templates"), "$templateId.json").delete() }
            _templates.value = _templates.value.filterNot { it.id == templateId }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Failed deleting story template $templateId", e)
            Result.failure(e)
        }
    }

    suspend fun updateStoryTemplateMetadata(
        templateId: String,
        title: String,
        prompt: String,
        category: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Sign in to edit story templates."))
            val cleanTitle = title.trim().ifBlank { return@withContext Result.failure(IllegalArgumentException("Title cannot be empty.")) }
            val cleanPrompt = prompt.trim().ifBlank { "Use with your photo or short video" }
            val cleanCat = category.trim().ifBlank { "Add Yours" }
            val existing = _templates.value.firstOrNull { it.id == templateId }
            if (existing != null && existing.creatorId != uid) {
                return@withContext Result.failure(SecurityException("Only the template creator can edit this template."))
            }
            collection.document(templateId).update(
                mapOf(
                    "title" to cleanTitle,
                    "prompt" to cleanPrompt,
                    "category" to cleanCat
                )
            ).await()
            _templates.value = _templates.value.map { tpl ->
                if (tpl.id == templateId) tpl.copy(title = cleanTitle, prompt = cleanPrompt, category = cleanCat) else tpl
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Failed updating story template $templateId", e)
            Result.failure(e)
        }
    }

    suspend fun loadUserStoryTemplates(creatorId: String, limit: Long = 40): List<StoryTemplateRecord> = withContext(Dispatchers.IO) {
        if (creatorId.isBlank()) return@withContext emptyList()
        try {
            val snap = collection
                .whereEqualTo("creatorId", creatorId)
                .limit(limit)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                doc.toObject(StoryTemplateRecord::class.java)?.let { rec ->
                    if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }.sortedByDescending { it.timestamp }
            _templates.value = (list + _templates.value).distinctBy { it.id }
            list
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading creator story templates: ${e.message}")
            _templates.value.filter { it.creatorId == creatorId && !it.isBuiltIn }
        }
    }

    suspend fun loadSavedStoryTemplates(userId: String, limit: Long = 40): List<StoryTemplateRecord> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        try {
            val snap = collection
                .whereArrayContains("savedBy", userId)
                .limit(limit)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                doc.toObject(StoryTemplateRecord::class.java)?.let { rec ->
                    if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }.sortedByDescending { it.timestamp }
            _templates.value = (list + _templates.value).distinctBy { it.id }
            list
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading saved story templates: ${e.message}")
            _templates.value.filter { it.savedBy.contains(userId) && !it.isBuiltIn }
        }
    }

    private fun saveLocalStoryTemplateJson(context: Context, templateId: String, rawJson: String) {
        try {
            val dir = File(context.filesDir, "story_templates")
            if (!dir.exists()) dir.mkdirs()
            File(dir, "$templateId.json").writeText(rawJson)
        } catch (e: Exception) {
            Log.w(TAG, "Could not cache story template JSON locally: ${e.message}")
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
            } catch (_: Exception) {}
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
            } catch (_: Exception) {}
        }
    }
}
