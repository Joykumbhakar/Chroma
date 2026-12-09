package com.chroma.studio.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chroma.studio.data.CloudinaryClient
import com.chroma.studio.data.FlashFeedRanker
import com.chroma.studio.data.FlashFeedRankingSignals
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.data.mutation.OptimisticFollowManager
import com.chroma.studio.model.FlashDraft
import com.chroma.studio.model.FlashMediaType
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.utils.VideoProcessor
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class FlashViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FlashRepository()
    private val prefs = application.getSharedPreferences("flash_drafts", Context.MODE_PRIVATE)

    // ── Feed state ───────────────────────────────────────────────────────────

    private val _flashFeed = MutableStateFlow<List<FlashVideo>>(emptyList())
    val flashFeed: StateFlow<List<FlashVideo>> = _flashFeed.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    data class FlashRefreshEvent(
        val sequence: Long,
        val hasUnseenFlashes: Boolean,
        val totalCount: Int
    )

    private val _refreshEvent = MutableStateFlow<FlashRefreshEvent?>(null)
    val refreshEvent: StateFlow<FlashRefreshEvent?> = _refreshEvent.asStateFlow()

    // ── Liked set ────────────────────────────────────────────────────────────

    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    // ── Upload state ─────────────────────────────────────────────────────────

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    // ── Drafts ───────────────────────────────────────────────────────────────

    private val _drafts = MutableStateFlow<List<FlashDraft>>(emptyList())
    val drafts: StateFlow<List<FlashDraft>> = _drafts.asStateFlow()

    // ── Pagination & Discovery Ranking State ─────────────────────────────────

    private val seenPrefs = application.getSharedPreferences("flash_seen_prefs", Context.MODE_PRIVATE)
    private val sessionSeenIds = LinkedHashSet<String>()
    private val persistedSeenIds: LinkedHashSet<String> = loadPersistedSeenIds()
    private val candidatePool = LinkedHashMap<String, FlashVideo>()
    private val recentOpenerIds = ArrayDeque<String>(4)
    private var lastTimestamp: Long? = null
    private var discoverySliceCursor: Long? = null
    private var refreshSeed: Long = System.nanoTime()
    private var refreshGeneration: Long = 0L

    init {
        loadFeed()
        loadDrafts()
        syncLikedIds()
    }

    private fun loadPersistedSeenIds(): LinkedHashSet<String> {
        val result = LinkedHashSet<String>()
        val raw = seenPrefs.getString("seen_ids_json", null) ?: return result
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "")
                if (id.isNotBlank()) result.add(id)
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun persistSeenIdsSnapshot() {
        val snapshot = synchronized(persistedSeenIds) { persistedSeenIds.toList() }
        val arr = JSONArray()
        snapshot.forEach { arr.put(it) }
        seenPrefs.edit().putString("seen_ids_json", arr.toString()).apply()
    }

    fun markFlashSeen(videoId: String) {
        if (videoId.isBlank() || videoId.startsWith("temp_")) return
        var changed = false
        synchronized(persistedSeenIds) {
            sessionSeenIds.add(videoId)
            val removed = persistedSeenIds.remove(videoId)
            persistedSeenIds.add(videoId)
            while (persistedSeenIds.size > 150) {
                val oldest = persistedSeenIds.firstOrNull() ?: break
                persistedSeenIds.remove(oldest)
            }
            if (!removed || persistedSeenIds.lastOrNull() == videoId) {
                changed = true
            }
        }
        if (changed) {
            viewModelScope.launch(Dispatchers.IO) {
                persistSeenIdsSnapshot()
            }
        }
    }

    private fun currentSeenIdSet(): Set<String> = synchronized(persistedSeenIds) {
        val merged = HashSet<String>(sessionSeenIds.size + persistedSeenIds.size)
        merged.addAll(sessionSeenIds)
        merged.addAll(persistedSeenIds)
        merged
    }

    private fun nextRefreshSeed(): Long {
        refreshGeneration += 1L
        val raw = System.nanoTime() xor (refreshGeneration * 0x9E3779B97F4A7C15uL.toLong())
        refreshSeed = if (raw == refreshSeed) raw + 1L else raw
        return refreshSeed
    }

    private fun reconcileLikes(items: List<FlashVideo>, uid: String?): List<FlashVideo> {
        if (uid.isNullOrBlank()) return items
        return items.map { v ->
            val key = "flash_like:${v.id}"
            if (mutationCoordinator.isInFlight(key)) {
                val desired = mutationCoordinator.getDesiredState<Boolean>(key)
                if (desired != null) applyFlashLikeToVideo(v, uid, desired) else v
            } else v
        }
    }

    // ── Feed ─────────────────────────────────────────────────────────────────

    fun addOptimisticFlash(flash: FlashVideo) {
        candidatePool[flash.id] = flash
        val current = _flashFeed.value
        _flashFeed.value = listOf(flash) + current.filter { it.id != flash.id }
    }

    fun removeOptimisticFlash(flashId: String) {
        candidatePool.remove(flashId)
        _flashFeed.value = _flashFeed.value.filter { it.id != flashId }
    }

    fun ensureFlashInFeed(videoId: String, post: com.chroma.studio.model.DiscoverPost? = null) {
        val current = _flashFeed.value
        if (current.any { it.id == videoId }) return

        if (post != null) {
            val video = FlashVideo(
                id = post.id,
                creatorId = post.creatorId,
                authorUsername = post.authorUsername,
                authorDisplayName = post.authorDisplayName,
                authorAvatarUrl = post.authorAvatarUrl,
                authorVerified = post.authorVerified,
                videoUrl = post.videoUrl ?: "",
                thumbnailUrl = post.thumbnailUrl ?: post.imageUrl ?: "",
                caption = post.description.ifBlank { post.title },
                hashtags = post.tags,
                mentions = post.mentions,
                likesCount = post.likesCount,
                likedBy = post.likedBy,
                commentCount = post.effectiveCommentsCount,
                remixCount = post.remixCount,
                remixedBy = post.remixedBy,
                shareCount = post.shareCount,
                sharedBy = post.sharedBy,
                saveCount = post.saveCount,
                savedBy = post.savedBy,
                remixedFromPostId = post.remixedFromPostId,
                remixedFromAuthorUsername = post.remixedFromAuthorUsername,
                timestamp = post.timestamp,
                hideLikesCount = post.hideLikesCount,
                turnOffComments = post.turnOffComments,
                turnOffRemix = post.turnOffRemix,
                audienceVisibility = post.audienceVisibility,
                allowedViewerIds = post.allowedViewerIds,
                location = post.location,
                musicTrackId = post.musicTrackId,
                musicTitle = post.musicTitle,
                musicArtist = post.musicArtist,
                musicAlbum = post.musicAlbum,
                musicCoverUrl = post.musicCoverUrl,
                musicAudioUrl = post.musicAudioUrl,
                musicStartSec = post.musicStartSec,
                musicDurationSec = post.musicDurationSec,
                musicShowLyrics = post.musicShowLyrics,
                musicMixedInVideo = post.musicMixedInVideo
            )
            _flashFeed.value = listOf(video) + current
            syncLikedIds()
        } else {
            viewModelScope.launch {
                val fetched = repository.getFlashById(videoId)
                if (fetched != null) {
                    candidatePool[fetched.id] = fetched
                    if (!_flashFeed.value.any { it.id == videoId }) {
                        _flashFeed.value = listOf(fetched) + _flashFeed.value
                        syncLikedIds()
                    }
                }
            }
        }
    }

    fun loadFeed(isRefresh: Boolean = false, userInitiated: Boolean = false) {
        if (_isLoading.value || _isRefreshing.value) return
        viewModelScope.launch {
            val fetchStartMs = System.currentTimeMillis()
            val previousFirstId = if (isRefresh) {
                _flashFeed.value.firstOrNull { !it.id.startsWith("temp_") }?.id
            } else {
                null
            }
            if (previousFirstId != null && recentOpenerIds.lastOrNull() != previousFirstId) {
                if (recentOpenerIds.size >= 4) recentOpenerIds.removeFirst()
                recentOpenerIds.addLast(previousFirstId)
            }
            if (isRefresh) {
                _isRefreshing.value = true
                lastTimestamp = null
                nextRefreshSeed()
            } else {
                _isLoading.value = true
            }
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                val fetchedFollowing = repository.getViewerFollowingIds(forceRefresh = isRefresh)
                val allFollowing = fetchedFollowing + OptimisticFollowManager.followingUserIds.value

                val freshBatch = repository.getFlashFeed(
                    limit = 32,
                    lastTimestamp = null,
                    followingIdsOverride = allFollowing
                )
                val discoveryBatch = if (isRefresh && discoverySliceCursor != null) {
                    repository.getFlashFeed(
                        limit = 14,
                        lastTimestamp = discoverySliceCursor,
                        followingIdsOverride = allFollowing
                    )
                } else {
                    emptyList()
                }

                discoverySliceCursor = if (discoveryBatch.isNotEmpty()) {
                    discoveryBatch.lastOrNull()?.timestamp
                } else if (isRefresh) {
                    freshBatch.lastOrNull()?.timestamp
                } else {
                    discoverySliceCursor ?: freshBatch.lastOrNull()?.timestamp
                }

                val pendingOptimistic = _flashFeed.value.filter { it.id.startsWith("temp_") }
                // Replace stale remote entries on refresh cleanly while retaining discovery mix + pending uploads
                if (isRefresh) {
                    val staleKeys = candidatePool.keys.filterNot { it.startsWith("temp_") }
                    if (freshBatch.isNotEmpty()) {
                        // Retain deeper discovery slice + fresh top pool so repeated refreshes stay rich
                        val existingDeeper = staleKeys.mapNotNull { candidatePool[it] }
                            .filter { cached -> freshBatch.none { it.id == cached.id } && discoveryBatch.none { it.id == cached.id } }
                            .take(24)
                        candidatePool.clear()
                        pendingOptimistic.forEach { candidatePool[it.id] = it }
                        freshBatch.forEach { candidatePool[it.id] = it }
                        discoveryBatch.forEach { candidatePool[it.id] = it }
                        existingDeeper.forEach { candidatePool[it.id] = it }
                    }
                } else {
                    pendingOptimistic.forEach { candidatePool[it.id] = it }
                    freshBatch.forEach { candidatePool[it.id] = it }
                }

                val merged = reconcileLikes(candidatePool.values.toList(), uid)
                val seenIds = currentSeenIdSet()
                val preferredTags = FlashFeedRanker.extractPreferredHashtags(merged, _likedVideoIds.value, uid)
                val preferredTemplates = FlashFeedRanker.extractPreferredTemplateIds(merged, _likedVideoIds.value, uid)

                val ranked = FlashFeedRanker.rank(
                    candidates = merged,
                    signals = FlashFeedRankingSignals(
                        followingUserIds = allFollowing,
                        preferredHashtags = preferredTags,
                        preferredTemplateIds = preferredTemplates,
                        seenFlashIds = seenIds,
                        currentUserId = uid,
                        refreshSeed = refreshSeed,
                        previousFirstId = previousFirstId,
                        recentOpenerIds = recentOpenerIds.toList()
                    )
                )

                if (userInitiated) {
                    val elapsed = System.currentTimeMillis() - fetchStartMs
                    if (elapsed < 380L) {
                        delay(380L - elapsed)
                    }
                }

                ranked.firstOrNull { !it.id.startsWith("temp_") }?.id?.let { nextOpener ->
                    if (recentOpenerIds.lastOrNull() != nextOpener) {
                        if (recentOpenerIds.size >= 4) recentOpenerIds.removeFirst()
                        recentOpenerIds.addLast(nextOpener)
                    }
                }

                _flashFeed.value = ranked
                lastTimestamp = freshBatch.lastOrNull()?.timestamp ?: discoverySliceCursor
                syncLikedIds()

                if (userInitiated) {
                    val hasUnseen = ranked.any { !seenIds.contains(it.id) }
                    _refreshEvent.value = FlashRefreshEvent(
                        sequence = refreshGeneration,
                        hasUnseenFlashes = hasUnseen,
                        totalCount = ranked.size
                    )
                }
            } catch (e: Exception) {
                Log.e("FlashViewModel", "loadFeed error", e)
            } finally {
                _isLoading.value = false
                _isRefreshing.value = false
            }
        }
    }

    fun loadMoreFeed() {
        if (_isLoadingMore.value || lastTimestamp == null) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                val allFollowing = repository.getViewerFollowingIds(forceRefresh = false) +
                    OptimisticFollowManager.followingUserIds.value
                val items = repository.getFlashFeed(
                    limit = 16,
                    lastTimestamp = lastTimestamp,
                    followingIdsOverride = allFollowing
                )
                val reconciledItems = reconcileLikes(items, uid)
                val existingIds = _flashFeed.value.mapTo(HashSet()) { it.id }
                val newOnly = reconciledItems.filter { it.id !in existingIds }
                reconciledItems.forEach { candidatePool[it.id] = it }

                if (newOnly.isNotEmpty()) {
                    val seenIds = currentSeenIdSet()
                    val rankedTail = FlashFeedRanker.rank(
                        candidates = newOnly,
                        signals = FlashFeedRankingSignals(
                            followingUserIds = allFollowing,
                            preferredHashtags = FlashFeedRanker.extractPreferredHashtags(_flashFeed.value, _likedVideoIds.value, uid),
                            preferredTemplateIds = FlashFeedRanker.extractPreferredTemplateIds(_flashFeed.value, _likedVideoIds.value, uid),
                            seenFlashIds = seenIds,
                            currentUserId = uid,
                            refreshSeed = refreshSeed
                        )
                    )
                    _flashFeed.value = (_flashFeed.value + rankedTail).distinctBy { it.id }
                }
                lastTimestamp = items.lastOrNull()?.timestamp
                syncLikedIds()
            } catch (e: Exception) {
                Log.e("FlashViewModel", "loadMoreFeed error", e)
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    // ── Interactions ─────────────────────────────────────────────────────────

    private val mutationCoordinator = com.chroma.studio.data.mutation.OptimisticMutationCoordinator(viewModelScope)

    private fun applyFlashLikeToVideo(video: FlashVideo, uid: String, liked: Boolean): FlashVideo {
        val wasLikedInVideo = video.likedBy.contains(uid)
        val newLikedBy = if (liked) (video.likedBy + uid).distinct() else (video.likedBy - uid)
        val baseLikes = maxOf(video.likesCount, video.likedBy.size)
        val newLikesCount = when {
            liked && !wasLikedInVideo -> maxOf(baseLikes + 1, newLikedBy.size)
            !liked && wasLikedInVideo -> maxOf(0, baseLikes - 1)
            else -> maxOf(baseLikes, newLikedBy.size)
        }
        return video.copy(
            likesCount = newLikesCount,
            likedBy = newLikedBy
        )
    }

    fun toggleLike(videoId: String, forceLike: Boolean = false) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val isLikedNow = _likedVideoIds.value.contains(videoId)
        if (forceLike && isLikedNow) return

        val targetLiked = if (forceLike) true else !isLikedNow

        mutationCoordinator.mutate(
            key = "flash_like:$videoId",
            desiredState = targetLiked,
            onOptimisticApply = { nextLiked ->
                _likedVideoIds.value = if (nextLiked) _likedVideoIds.value + videoId else _likedVideoIds.value - videoId

                _flashFeed.value = _flashFeed.value.map { v ->
                    if (v.id == videoId) applyFlashLikeToVideo(v, uid, nextLiked).also { candidatePool[v.id] = it } else v
                }
            },
            performServerSync = { nextLiked ->
                repository.setFlashLike(videoId, uid, nextLiked)
            },
            onRollback = {
                // Isolated per-videoId rollback: never wipes out concurrent likes on other videos
                val restoredLiked = !targetLiked
                _likedVideoIds.value = if (restoredLiked) _likedVideoIds.value + videoId else _likedVideoIds.value - videoId
                _flashFeed.value = _flashFeed.value.map { v ->
                    if (v.id == videoId) applyFlashLikeToVideo(v, uid, restoredLiked) else v
                }
            },
            onError = {
                com.chroma.studio.ui.components.ToastManager.showToast("Could not update like. Please try again.")
            }
        )
    }

    fun shareFlash(videoId: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        
        _flashFeed.value = _flashFeed.value.map { v ->
            if (v.id == videoId && !v.sharedBy.contains(uid)) {
                v.copy(shareCount = v.shareCount + 1, sharedBy = v.sharedBy + uid)
            } else v
        }
        
        viewModelScope.launch {
            repository.incrementShare(videoId, uid)
        }
    }

    fun toggleSave(videoId: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val currentVideo = _flashFeed.value.firstOrNull { it.id == videoId } ?: return
        val isSavedNow = currentVideo.savedBy.contains(uid)
        val targetSaved = !isSavedNow
        val prevFeed = _flashFeed.value

        mutationCoordinator.mutate(
            key = "flash_save:$videoId",
            desiredState = targetSaved,
            onOptimisticApply = { nextSaved ->
                _flashFeed.value = _flashFeed.value.map { v ->
                    if (v.id == videoId) {
                        val newSavedBy = if (nextSaved) v.savedBy + uid else v.savedBy - uid
                        v.copy(
                            saveCount = maxOf(0, v.saveCount + if (nextSaved) 1 else -1),
                            savedBy = newSavedBy.distinct()
                        )
                    } else v
                }
            },
            performServerSync = { nextSaved ->
                repository.setFlashSave(videoId, uid, nextSaved)
            },
            onRollback = {
                _flashFeed.value = prevFeed
            },
            onError = {
                com.chroma.studio.ui.components.ToastManager.showToast("Could not update saved post. Please try again.")
            }
        )
    }

    private fun syncLikedIds() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val liked = _flashFeed.value
            .filter { uid in it.likedBy }
            .map { it.id }
            .toMutableSet()
        val allKnownIds = liked + _likedVideoIds.value + _flashFeed.value.map { it.id }
        for (id in allKnownIds) {
            val key = "flash_like:$id"
            if (mutationCoordinator.isInFlight(key)) {
                val desired = mutationCoordinator.getDesiredState<Boolean>(key)
                if (desired == true) liked.add(id)
                else if (desired == false) liked.remove(id)
            }
        }
        _likedVideoIds.value = liked
    }

    // ── Publish ──────────────────────────────────────────────────────────────

    /**
     * Full publish pipeline:
     * 1. Trim video to [trimStartMs]..[trimEndMs]
     * 2. Compress video (MediaCodec)
     * 3. Upload video to Cloudinary
     * 4. Upload thumbnail to Cloudinary
     * 5. Write Firestore document
     */
    fun publishFlash(
        context: Context,
        mediaUri: Uri,
        mediaType: FlashMediaType,
        trimStartMs: Long,
        trimEndMs: Long,
        thumbnailBitmap: Bitmap?,
        caption: String,
        hashtags: List<String>,
        mentions: List<String>,
        filterName: String,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        hue: Float = 0f,
        imageUris: List<Uri> = emptyList(),
        durationPerSlideMs: Long = 3000L,
        remixedFromPostId: String? = null,
        remixedFromAuthorId: String? = null,
        remixedFromAuthorUsername: String? = null,
        remixedFromVideoUrl: String? = null,
        remixMode: String? = null,
        stitchTrimStartMs: Long = 0L,
        stitchTrimEndMs: Long = 0L,
        hideLikesCount: Boolean = false,
        turnOffComments: Boolean = false,
        turnOffRemix: Boolean = false,
        allowVisualRemix: Boolean = true,
        allowAudioRemix: Boolean = true,
        allowStitch: Boolean = true,
        audienceVisibility: String = "public",
        allowedViewerIds: List<String> = emptyList(),
        location: String = "",
        collaborators: List<com.chroma.studio.model.CollabParticipant> = emptyList(),
        musicTrack: com.chroma.studio.data.AttachedMusicSelection? = null,
        templateId: String? = null,
        templateTitle: String? = null,
        templateCreatorUsername: String? = null,
        captionsJson: String = "",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val appContext = context.applicationContext
        // Run in FlashUploadManager.uploadScope so popping PostCreationFlowScreen never cancels an active upload.
        com.chroma.studio.data.FlashUploadManager.uploadScope.launch {
            _isUploading.value = true
            _uploadProgress.value = 0f
            _uploadError.value = null
            CloudinaryClient.resetCircuitBreaker()
            com.chroma.studio.data.FlashUploadManager.updateProgress(0.05f, "Preparing video…")

            try {
                // Step 1 & 2: Process video
                val processedFile = when (mediaType) {
                    FlashMediaType.VIDEO -> {
                        _uploadProgress.value = 0.15f
                        com.chroma.studio.data.FlashUploadManager.updateProgress(0.15f, "Preparing video…")
                        val videoDur = VideoProcessor.getVideoDurationMs(appContext, mediaUri)
                        val isAlreadyExported = mediaUri.scheme == "file" && (mediaUri.path?.contains("pro_export_") == true || mediaUri.path?.contains("fcp_export_") == true)
                        val shouldTrim = !isAlreadyExported && (trimStartMs > 100L || (trimEndMs > 0L && videoDur > 0L && trimEndMs < videoDur - 100L))
                        val trimmed = if (shouldTrim) {
                            com.chroma.studio.data.FlashUploadManager.updateProgress(0.25f, "Trimming video clip…")
                            val res = try {
                                VideoProcessor.trimVideo(appContext, mediaUri, trimStartMs, trimEndMs)
                            } catch (e: Exception) {
                                Log.w("FlashViewModel", "Trimming failed, falling back to source video", e)
                                null
                            }
                            if (res != null && res.exists() && res.length() > 1024L) res else null
                        } else null

                        val finalSource = trimmed ?: if (mediaUri.scheme == "file" && !mediaUri.path.isNullOrBlank()) {
                            val f = java.io.File(mediaUri.path!!)
                            if (f.exists() && f.length() > 0L) f
                            else {
                                val tempFile = java.io.File(appContext.cacheDir, "ready_flash_${System.currentTimeMillis()}.mp4")
                                appContext.contentResolver.openInputStream(mediaUri)?.use { input ->
                                    java.io.FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                                }
                                tempFile
                            }
                        } else {
                            val tempFile = java.io.File(appContext.cacheDir, "ready_flash_${System.currentTimeMillis()}.mp4")
                            appContext.contentResolver.openInputStream(mediaUri)?.use { input ->
                                java.io.FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                            }
                            tempFile
                        }

                        if (!finalSource.exists() || finalSource.length() == 0L) {
                            throw Exception("Video file is missing or 0 bytes (${finalSource.absolutePath})")
                        }

                        _uploadProgress.value = 0.45f
                        com.chroma.studio.data.FlashUploadManager.updateProgress(0.45f, "Video ready for upload")
                        finalSource
                    }
                    FlashMediaType.SLIDESHOW -> {
                        _uploadProgress.value = 0.2f
                        com.chroma.studio.data.FlashUploadManager.updateProgress(0.2f, "Creating slideshow…")
                        VideoProcessor.createSlideshow(appContext, imageUris, durationPerSlideMs)
                            ?: throw Exception("Slideshow creation failed")
                    }
                    FlashMediaType.PHOTO -> {
                        // Single photo: create 3-second slideshow
                        _uploadProgress.value = 0.2f
                        com.chroma.studio.data.FlashUploadManager.updateProgress(0.2f, "Converting photo to video…")
                        VideoProcessor.createSlideshow(appContext, listOf(mediaUri), 3000L)
                            ?: throw Exception("Photo-to-video conversion failed")
                    }
                }

                // Step 3: Upload video directly via streaming
                _uploadProgress.value = 0.50f
                com.chroma.studio.data.FlashUploadManager.updateProgress(0.50f, "Uploading video to Cloudinary…")
                var videoUrl = CloudinaryClient.uploadVideoFile(
                    file = processedFile,
                    folder = "flash_videos",
                    onProgress = { p ->
                        val clampedP = p.coerceIn(0f, 1f)
                        val prog = 0.50f + clampedP * 0.35f
                        val statusMsg = if (clampedP >= 0.99f) {
                            "Finalizing video upload…"
                        } else {
                            "Uploading video… ${(clampedP * 100).toInt()}%"
                        }
                        _uploadProgress.value = prog
                        com.chroma.studio.data.FlashUploadManager.updateProgress(prog, statusMsg)
                    }
                ) ?: throw Exception(CloudinaryClient.lastErrorMessage ?: "Video upload to Cloudinary failed. Please check your network or Cloudinary preset.")
                
                // Apply filter transformation to delivery URL
                videoUrl = CloudinaryClient.applyTransformation(videoUrl, filterName, brightness, contrast, saturation, hue)

                // Step 4: Upload thumbnail
                _uploadProgress.value = 0.88f
                com.chroma.studio.data.FlashUploadManager.updateProgress(0.88f, "Uploading cover thumbnail…")
                val thumbBytes = withContext(Dispatchers.IO) {
                    val bmp = thumbnailBitmap ?: VideoProcessor.extractThumbnail(appContext, Uri.fromFile(processedFile), 100L)
                    if (bmp != null) {
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                        baos.toByteArray()
                    } else null
                }
                val thumbUrl = if (thumbBytes != null) {
                    CloudinaryClient.uploadFlashThumbnail(thumbBytes) ?: ""
                } else ""

                // Step 5: Resolve local device audio to cloud URL & write Firestore document
                _uploadProgress.value = 0.95f
                com.chroma.studio.data.FlashUploadManager.updateProgress(0.95f, "Publishing to Community…")
                val resolvedMusic = musicTrack?.let {
                    com.chroma.studio.data.MusicRepository.getInstance()
                        .resolvePlayableAudioSelection(appContext, it)
                }
                val duration = if (trimEndMs > trimStartMs) trimEndMs - trimStartMs else VideoProcessor.getVideoDurationMs(appContext, Uri.fromFile(processedFile))
                repository.publishFlash(
                    videoUrl = videoUrl,
                    thumbnailUrl = thumbUrl,
                    caption = caption,
                    hashtags = hashtags,
                    mentions = mentions,
                    duration = duration.coerceIn(1_000L, 60_000L),
                    remixedFromPostId = remixedFromPostId,
                    remixedFromAuthorId = remixedFromAuthorId,
                    remixedFromAuthorUsername = remixedFromAuthorUsername,
                    remixedFromVideoUrl = remixedFromVideoUrl,
                    remixMode = remixMode,
                    stitchTrimStartMs = stitchTrimStartMs,
                    stitchTrimEndMs = stitchTrimEndMs,
                    hideLikesCount = hideLikesCount,
                    turnOffComments = turnOffComments,
                    turnOffRemix = turnOffRemix,
                    allowVisualRemix = allowVisualRemix,
                    allowAudioRemix = allowAudioRemix,
                    allowStitch = allowStitch,
                    audienceVisibility = audienceVisibility,
                    allowedViewerIds = allowedViewerIds,
                    location = location,
                    collaborators = collaborators,
                    musicTrack = resolvedMusic,
                    templateId = templateId,
                    templateTitle = templateTitle,
                    templateCreatorUsername = templateCreatorUsername,
                    captionsJson = captionsJson
                )

                // Cleanup temporary working files only; never delete user's rendered editor output
                val originalPath = if (mediaUri.scheme == "file") mediaUri.path else null
                if (processedFile.exists() && processedFile.absolutePath != originalPath && !processedFile.name.startsWith("pro_export_")) {
                    withContext(Dispatchers.IO) { try { processedFile.delete() } catch (_: Throwable) {} }
                }

                _uploadProgress.value = 1f
                com.chroma.studio.data.FlashUploadManager.setSuccess("Posted! 🎉")
                loadFeed(isRefresh = true)
                
                try {
                    withContext(Dispatchers.Main) { onSuccess() }
                } catch (navEx: Exception) {
                    if (navEx is kotlinx.coroutines.CancellationException) throw navEx
                    Log.e("FlashViewModel", "Navigation/Success callback error", navEx)
                    // Still successful upload, just callback failed
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    com.chroma.studio.data.FlashUploadManager.setFailedIfUploading("Upload interrupted — tap Retry")
                    throw e
                }
                Log.e("FlashViewModel", "publishFlash error", e)
                val rawErr = e.message ?: "Upload failed: ${e.javaClass.simpleName}"
                val errMsg = if (
                    com.chroma.studio.data.OfflinePublishQueueManager.isLikelyNetworkFailure(e) &&
                    mediaUri.scheme == "file"
                ) {
                    com.chroma.studio.data.OfflinePublishQueueManager.enqueueFlashPublish(
                        appContext,
                        com.chroma.studio.data.PendingOfflineFlashPayload(
                            mediaUriString = mediaUri.toString(),
                            mediaType = mediaType.name,
                            trimStartMs = trimStartMs,
                            trimEndMs = trimEndMs,
                            caption = caption,
                            hashtags = hashtags,
                            mentions = mentions,
                            remixedFromPostId = remixedFromPostId,
                            remixedFromAuthorId = remixedFromAuthorId,
                            remixedFromAuthorUsername = remixedFromAuthorUsername,
                            remixedFromVideoUrl = remixedFromVideoUrl,
                            remixMode = remixMode,
                            stitchTrimStartMs = stitchTrimStartMs,
                            stitchTrimEndMs = stitchTrimEndMs,
                            hideLikesCount = hideLikesCount,
                            turnOffComments = turnOffComments,
                            turnOffRemix = turnOffRemix,
                            allowVisualRemix = allowVisualRemix,
                            allowAudioRemix = allowAudioRemix,
                            allowStitch = allowStitch,
                            audienceVisibility = audienceVisibility,
                            allowedViewerIds = allowedViewerIds,
                            location = location,
                            captionsJson = captionsJson
                        )
                    )
                    "No connection — queued to auto-publish when back online"
                } else {
                    rawErr
                }
                _uploadError.value = errMsg
                com.chroma.studio.data.FlashUploadManager.setFailed(errMsg)
                withContext(Dispatchers.Main) { onError(errMsg) }
            } finally {
                _isUploading.value = false
            }
        }
    }

    // ── Drafts (JSON persisted in SharedPreferences) ─────────────────────────

    fun saveDraft(draft: FlashDraft) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = loadDraftsFromPrefs().toMutableList()
            list.removeAll { it.id == draft.id }
            list.add(0, draft)
            saveDraftsToPrefs(list)
            withContext(Dispatchers.Main) { _drafts.value = list }
        }
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = loadDraftsFromPrefs().toMutableList()
            list.removeAll { it.id == draftId }
            saveDraftsToPrefs(list)
            withContext(Dispatchers.Main) { _drafts.value = list }
        }
    }

    private fun loadDrafts() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = loadDraftsFromPrefs()
            withContext(Dispatchers.Main) { _drafts.value = list }
        }
    }

    private fun loadDraftsFromPrefs(): List<FlashDraft> {
        val json = prefs.getString("drafts_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                FlashDraft(
                    id = obj.optString("id"),
                    localUri = obj.optString("localUri"),
                    mediaType = FlashMediaType.valueOf(obj.optString("mediaType", "VIDEO")),
                    thumbnailUri = obj.optString("thumbnailUri"),
                    caption = obj.optString("caption"),
                    trimStartMs = obj.optLong("trimStartMs"),
                    trimEndMs = obj.optLong("trimEndMs"),
                    filterName = obj.optString("filterName", "None"),
                    brightness = obj.optDouble("brightness", 0.0).toFloat(),
                    contrast = obj.optDouble("contrast", 1.0).toFloat(),
                    saturation = obj.optDouble("saturation", 1.0).toFloat(),
                    hue = obj.optDouble("hue", 0.0).toFloat(),
                    createdAt = obj.optLong("createdAt"),
                    remixedFromPostId = obj.optString("remixedFromPostId").takeIf { it.isNotBlank() },
                    remixedFromAuthorId = obj.optString("remixedFromAuthorId").takeIf { it.isNotBlank() },
                    remixedFromAuthorUsername = obj.optString("remixedFromAuthorUsername").takeIf { it.isNotBlank() },
                    remixedFromVideoUrl = obj.optString("remixedFromVideoUrl").takeIf { it.isNotBlank() },
                    remixMode = obj.optString("remixMode").takeIf { it.isNotBlank() },
                    stitchTrimStartMs = obj.optLong("stitchTrimStartMs", 0L),
                    stitchTrimEndMs = obj.optLong("stitchTrimEndMs", 0L)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveDraftsToPrefs(drafts: List<FlashDraft>) {
        val arr = JSONArray()
        drafts.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("localUri", d.localUri)
                put("mediaType", d.mediaType.name)
                put("thumbnailUri", d.thumbnailUri)
                put("caption", d.caption)
                put("trimStartMs", d.trimStartMs)
                put("trimEndMs", d.trimEndMs)
                put("filterName", d.filterName)
                put("brightness", d.brightness.toDouble())
                put("contrast", d.contrast.toDouble())
                put("saturation", d.saturation.toDouble())
                put("hue", d.hue.toDouble())
                put("createdAt", d.createdAt)
                if (!d.remixedFromPostId.isNullOrBlank()) put("remixedFromPostId", d.remixedFromPostId)
                if (!d.remixedFromAuthorId.isNullOrBlank()) put("remixedFromAuthorId", d.remixedFromAuthorId)
                if (!d.remixedFromAuthorUsername.isNullOrBlank()) put("remixedFromAuthorUsername", d.remixedFromAuthorUsername)
                if (!d.remixedFromVideoUrl.isNullOrBlank()) put("remixedFromVideoUrl", d.remixedFromVideoUrl)
                if (!d.remixMode.isNullOrBlank()) put("remixMode", d.remixMode)
                if (d.stitchTrimStartMs > 0L) put("stitchTrimStartMs", d.stitchTrimStartMs)
                if (d.stitchTrimEndMs > 0L) put("stitchTrimEndMs", d.stitchTrimEndMs)
            })
        }
        prefs.edit().putString("drafts_json", arr.toString()).apply()
    }

    // ── Remix Helper ─────────────────────────────────────────────────────────

    fun downloadVideoForRemix(context: Context, videoUrl: String, onProgress: (Float) -> Unit, onComplete: (Uri?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) { onProgress(0.1f) }
                val url = java.net.URL(videoUrl)
                val connection = url.openConnection()
                connection.connect()
                val fileLength = connection.contentLength
                val input = java.io.BufferedInputStream(url.openStream(), 8192)
                val outFile = java.io.File(context.cacheDir, "remix_temp_${System.currentTimeMillis()}.mp4")
                val output = java.io.FileOutputStream(outFile)

                val data = ByteArray(1024)
                var total: Long = 0
                var count: Int
                while (input.read(data).also { count = it } != -1) {
                    total += count
                    if (fileLength > 0) {
                        withContext(Dispatchers.Main) {
                            onProgress(0.1f + (total.toFloat() / fileLength.toFloat()) * 0.9f)
                        }
                    }
                    output.write(data, 0, count)
                }

                output.flush()
                output.close()
                input.close()
                
                withContext(Dispatchers.Main) {
                    onComplete(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", outFile))
                }
            } catch (e: Exception) {
                Log.e("FlashViewModel", "Error downloading remix video", e)
                withContext(Dispatchers.Main) { onComplete(null) }
            }
        }
    }

    // ── Delete Flash Video ───────────────────────────────────────────────────

    fun deleteFlash(videoId: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val success = repository.deleteFlash(videoId)
                if (success) {
                    candidatePool.remove(videoId)
                    _flashFeed.value = _flashFeed.value.filter { it.id != videoId }
                }
                withContext(Dispatchers.Main) {
                    onResult?.invoke(success)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e("FlashViewModel", "deleteFlash error", e)
                withContext(Dispatchers.Main) {
                    onResult?.invoke(false)
                }
            }
        }
    }

    fun incrementCommentCount(videoId: String, delta: Int = 1) {
        _flashFeed.value = _flashFeed.value.map {
            if (it.id == videoId) it.copy(commentCount = maxOf(0, it.commentCount + delta)) else it
        }
    }

    fun clearUploadError() { _uploadError.value = null }
}
