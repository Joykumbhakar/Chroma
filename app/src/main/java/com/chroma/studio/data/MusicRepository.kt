package com.chroma.studio.data

import android.content.Context
import android.util.Log
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class MusicMoodCollection(val id: String, val title: String) {
    MORNING_COFFEE("MORNING_COFFEE", "Morning Coffee"),
    GOLDEN_HOUR("GOLDEN_HOUR", "Golden Hour"),
    CITY_NIGHTS("CITY_NIGHTS", "City Nights"),
    WEEKEND_DRIVE("WEEKEND_DRIVE", "Weekend Drive");

    companion object {
        fun fromRaw(raw: String?): MusicMoodCollection {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.id.equals(clean, ignoreCase = true) ||
                    it.title.equals(clean, ignoreCase = true)
            } ?: CITY_NIGHTS
        }
    }
}

data class MusicLyricLine(
    val timeSec: Int = 0,
    val text: String = ""
)

data class CatalogMusicTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val description: String = "",
    val category: String = "Chill",
    val collection: MusicMoodCollection = MusicMoodCollection.CITY_NIGHTS,
    val coverUrl: String = "",
    val audioUrl: String = "",
    val durationSec: Int = 30,
    val bestPartStartSec: Int = 0,
    val bestPartEndSec: Int = 20,
    val isTrending: Boolean = false,
    val isExplicit: Boolean = false,
    val isFeatured: Boolean = false,
    val status: String = "active",
    val useCount: Int = 0,
    val lyrics: List<MusicLyricLine> = emptyList(),
    val saved: Boolean = false,
    val createdAt: Long = 0L
)

data class CatalogFetchResult(
    val tracks: List<CatalogMusicTrack>,
    val errorMessage: String? = null
)

/**
 * Pure selection snapshot emitted by [StoryMusicPickerModal] across Flash, Posts, Stories, and Chat.
 */
data class AttachedMusicSelection(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String,
    val audioUrl: String,
    val startSec: Int,
    val durationSec: Int,
    val totalTrackSec: Int,
    val showLyricsSticker: Boolean = true,
    val mixedInVideo: Boolean = false
)

fun normalizeMusicStreamUrl(rawUrl: String?): String {
    val clean = rawUrl?.trim().orEmpty()
    if (clean.startsWith("http://res.cloudinary.com/", ignoreCase = true) ||
        clean.startsWith("http://api.cloudinary.com/", ignoreCase = true)
    ) {
        return "https://${clean.removePrefix("http://").removePrefix("HTTP://")}"
    }
    return clean
}

fun isLocalAudioUri(rawUrl: String?): Boolean {
    val clean = rawUrl?.trim()?.lowercase().orEmpty()
    return clean.startsWith("content://") || clean.startsWith("file://")
}

fun CatalogMusicTrack.toAttachedSelection(): AttachedMusicSelection {
    val safeStart = bestPartStartSec.coerceIn(0, maxOf(0, durationSec - 1))
    val clipLen = (bestPartEndSec - safeStart).coerceIn(5, maxOf(5, durationSec))
    return AttachedMusicSelection(
        trackId = id,
        title = title,
        artist = artist,
        album = album,
        coverUrl = coverUrl,
        audioUrl = audioUrl,
        startSec = safeStart,
        durationSec = clipLen,
        totalTrackSec = durationSec,
        showLyricsSticker = true
    )
}

/**
 * Lightweight in-memory handoff for Instagram-style "Use Audio" across AudioDetailModal -> Studio / Flash creation.
 */
object PendingMusicHandoff {
    @Volatile
    private var pending: AttachedMusicSelection? = null

    fun set(selection: AttachedMusicSelection?) {
        pending = selection
    }

    fun peek(): AttachedMusicSelection? = pending

    fun consume(): AttachedMusicSelection? {
        val value = pending
        pending = null
        return value
    }
}

/**
 * Firebase Firestore repository for Music Library tracks (backed by Music Cloudinary audio streams).
 * All track metadata lives in `music_tracks/{trackId}`; per-user bookmarks persist locally in SharedPrefs.
 */
class MusicRepository {

    companion object {
        private const val TAG = "MusicRepository"
        private const val PREFS_NAME = "oscellion_saved_music"
        private const val KEY_SAVED_IDS = "saved_track_ids"

        @Volatile
        private var instance: MusicRepository? = null

        fun getInstance(): MusicRepository = instance ?: synchronized(this) {
            instance ?: MusicRepository().also { instance = it }
        }
    }

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val tracksCol = db.collection("music_tracks")

    fun getSavedTrackIds(context: Context): Set<String> {
        val uid = auth.currentUser?.uid ?: "guest"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet("${KEY_SAVED_IDS}_$uid", emptySet())?.toSet() ?: emptySet()
    }

    fun toggleSavedTrack(context: Context, trackId: String): Boolean {
        val uid = auth.currentUser?.uid ?: "guest"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${KEY_SAVED_IDS}_$uid"
        val current = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        val nowSaved = if (trackId in current) {
            current.remove(trackId)
            false
        } else {
            current.add(trackId)
            true
        }
        prefs.edit().putStringSet(key, current).apply()
        return nowSaved
    }

    suspend fun fetchActiveCatalog(context: Context): List<CatalogMusicTrack> =
        fetchActiveCatalogResult(context).tracks

    suspend fun fetchActiveCatalogResult(context: Context): CatalogFetchResult = withContext(Dispatchers.IO) {
        val savedIds = getSavedTrackIds(context)
        try {
            val snap = tracksCol
                .whereEqualTo("status", "active")
                .limit(200)
                .get()
                .await()

            val parsed = snap.documents
                .mapNotNull { doc -> parseTrackDoc(doc.id, doc.data, doc.id in savedIds) }
                .sortedWith(
                    compareByDescending<CatalogMusicTrack> { it.isTrending }
                        .thenByDescending { it.isFeatured }
                        .thenByDescending { it.useCount }
                        .thenByDescending { it.createdAt }
                )
            CatalogFetchResult(tracks = parsed, errorMessage = null)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w(TAG, "Error loading active music catalog", e)
            CatalogFetchResult(
                tracks = emptyList(),
                errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach Music Library"
            )
        }
    }

    suspend fun fetchTrackById(context: Context, trackId: String): CatalogMusicTrack? = withContext(Dispatchers.IO) {
        if (trackId.isBlank()) return@withContext null
        val savedIds = getSavedTrackIds(context)
        try {
            val doc = tracksCol.document(trackId).get().await()
            if (!doc.exists()) return@withContext null
            parseTrackDoc(doc.id, doc.data, doc.id in savedIds)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w(TAG, "Error fetching track $trackId", e)
            null
        }
    }

    /**
     * Ensures [AttachedMusicSelection.audioUrl] points to a cloud-streamable HTTPS URL before
     * attaching to Posts, Stories, Flashes, or User Profiles. Local `content://` or `file://`
     * device tracks are uploaded to Cloudinary once and rewritten cleanly.
     */
    suspend fun resolvePlayableAudioSelection(
        context: Context,
        selection: AttachedMusicSelection
    ): AttachedMusicSelection = withContext(Dispatchers.IO) {
        val normalized = normalizeMusicStreamUrl(selection.audioUrl)
        if (!isLocalAudioUri(normalized)) {
            return@withContext if (normalized != selection.audioUrl) {
                selection.copy(audioUrl = normalized)
            } else {
                selection
            }
        }
        val uri = android.net.Uri.parse(normalized)
        val mime = try {
            context.contentResolver.getType(uri).orEmpty()
        } catch (_: Exception) {
            ""
        }
        val ext = when {
            mime.contains("mpeg", ignoreCase = true) || normalized.endsWith(".mp3", ignoreCase = true) -> "mp3"
            mime.contains("wav", ignoreCase = true) || normalized.endsWith(".wav", ignoreCase = true) -> "wav"
            mime.contains("ogg", ignoreCase = true) || normalized.endsWith(".ogg", ignoreCase = true) -> "ogg"
            mime.contains("aac", ignoreCase = true) || normalized.endsWith(".aac", ignoreCase = true) -> "aac"
            else -> "m4a"
        }
        val maxBytes = 25 * 1024 * 1024
        val bytes = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalStateException("Audio file exceeds the 25 MB upload limit. Please trim or pick a smaller track.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Unable to read selected device audio file: ${e.localizedMessage ?: "Permission denied"}")
        } ?: throw IllegalStateException("Unable to open selected device audio file.")

        if (bytes.isEmpty()) {
            throw IllegalStateException("Selected device audio file is empty.")
        }

        val uploadedUrl = CloudinaryClient.uploadAudio(
            audioBytes = bytes,
            extension = ext,
            folder = "music_uploads"
        ) ?: throw IllegalStateException("Could not upload device music to cloud storage. Check your internet connection.")

        selection.copy(audioUrl = normalizeMusicStreamUrl(uploadedUrl))
    }

    suspend fun incrementTrackUsage(trackId: String?) {
        val cleanId = trackId?.trim().orEmpty()
        if (cleanId.isBlank() || cleanId.startsWith("sample_") || cleanId.matches(Regex("^t\\d+$"))) {
            // Skip synthetic fallback IDs that don't exist in Firestore
            return
        }
        withContext(Dispatchers.IO) {
            try {
                tracksCol.document(cleanId).update("useCount", FieldValue.increment(1L)).await()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.w(TAG, "Failed incrementing useCount for $cleanId", e)
            }
        }
    }

    suspend fun fetchMediaUsingTrack(
        trackId: String,
        fallbackAudioUrl: String? = null
    ): Pair<List<FlashVideo>, List<DiscoverPost>> =
        withContext(Dispatchers.IO) {
            val cleanId = trackId.trim()
            val normalizedFallbackAudio = normalizeMusicStreamUrl(fallbackAudioUrl)
            if (cleanId.isBlank() && normalizedFallbackAudio.isBlank()) {
                return@withContext emptyList<FlashVideo>() to emptyList()
            }
            val flashes = try {
                val byTrack = if (cleanId.isNotBlank()) {
                    db.collection("flash_videos")
                        .whereEqualTo("musicTrackId", cleanId)
                        .limit(60)
                        .get()
                        .await()
                        .documents
                        .mapNotNull { doc ->
                            doc.toObject(FlashVideo::class.java)?.let { fv ->
                                if (fv.id.isBlank()) fv.copy(id = doc.id) else fv
                            }
                        }
                } else emptyList()

                val resolved = if (byTrack.isNotEmpty() || normalizedFallbackAudio.isBlank()) {
                    byTrack
                } else {
                    db.collection("flash_videos")
                        .whereEqualTo("musicAudioUrl", normalizedFallbackAudio)
                        .limit(60)
                        .get()
                        .await()
                        .documents
                        .mapNotNull { doc ->
                            doc.toObject(FlashVideo::class.java)?.let { fv ->
                                if (fv.id.isBlank()) fv.copy(id = doc.id) else fv
                            }
                        }
                }
                resolved
                    .filter { !it.isArchived && !it.isTakedown }
                    .sortedByDescending { it.timestamp }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                emptyList()
            }

            val posts = if (cleanId.isNotBlank()) {
                try {
                    db.collection("community_works")
                        .whereEqualTo("musicTrackId", cleanId)
                        .limit(60)
                        .get()
                        .await()
                        .documents
                        .mapNotNull { doc ->
                            doc.toObject(DiscoverPost::class.java)?.let { p ->
                                if (p.id.isBlank()) p.copy(id = doc.id) else p
                            }
                        }
                        .filter { !it.isArchived && !it.isTakedown }
                        .sortedByDescending { it.timestamp }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    emptyList()
                }
            } else emptyList()

            flashes to posts
        }

    private fun parseTrackDoc(
        id: String,
        data: Map<String, Any?>?,
        isSaved: Boolean
    ): CatalogMusicTrack? {
        if (data == null) return null
        val durationSec = (data["durationSec"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 30
        val bestStart = (data["bestPartStartSec"] as? Number)?.toInt()?.coerceIn(0, maxOf(0, durationSec - 1)) ?: 0
        val bestEnd = (data["bestPartEndSec"] as? Number)?.toInt()?.coerceIn(bestStart + 1, durationSec)
            ?: minOf(durationSec, bestStart + 20)
        @Suppress("UNCHECKED_CAST")
        val rawLyrics = data["lyrics"] as? List<Map<String, Any?>> ?: emptyList()
        val parsedLyrics = rawLyrics.mapNotNull { cue ->
            val text = cue["text"]?.toString()?.trim().orEmpty()
            if (text.isEmpty()) null else MusicLyricLine(
                timeSec = (cue["timeSec"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                text = text
            )
        }

        return CatalogMusicTrack(
            id = id,
            title = data["title"]?.toString()?.takeIf { it.isNotBlank() } ?: "Untitled Track",
            artist = data["artist"]?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Artist",
            album = data["album"]?.toString().orEmpty(),
            description = data["description"]?.toString().orEmpty(),
            category = data["category"]?.toString()?.takeIf { it.isNotBlank() } ?: "Chill",
            collection = MusicMoodCollection.fromRaw(data["collection"]?.toString()),
            coverUrl = normalizeMusicStreamUrl(data["coverUrl"]?.toString()),
            audioUrl = normalizeMusicStreamUrl(data["audioUrl"]?.toString()),
            durationSec = durationSec,
            bestPartStartSec = bestStart,
            bestPartEndSec = bestEnd,
            isTrending = data["isTrending"] as? Boolean ?: false,
            isExplicit = data["isExplicit"] as? Boolean ?: false,
            isFeatured = data["isFeatured"] as? Boolean ?: false,
            status = data["status"]?.toString() ?: "active",
            useCount = (data["useCount"] as? Number)?.toInt() ?: 0,
            lyrics = parsedLyrics,
            saved = isSaved,
            createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L
        )
    }
}
