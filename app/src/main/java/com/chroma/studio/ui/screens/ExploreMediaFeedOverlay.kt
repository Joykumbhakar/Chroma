@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.chroma.studio.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import coil.compose.AsyncImage
import com.chroma.studio.data.AttachedMusicSelection
import com.chroma.studio.data.CatalogMusicTrack
import com.chroma.studio.data.MusicRepository
import com.chroma.studio.data.PendingMusicHandoff
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.AudioDetailModal
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.ui.components.ExploreFeedCardItem
import com.chroma.studio.ui.components.FlatDoubleTapHeartOverlay
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.components.formatCompactMetric
import com.chroma.studio.ui.components.formatRelativeTimeLabel
import com.chroma.studio.ui.components.rememberDoubleTapLikeState
import com.chroma.studio.ui.components.resolvePostCoverUrl
import com.chroma.studio.ui.components.resolveVideoDisplayAspectRatio
import com.chroma.studio.ui.components.shouldMatchVideoHeightInContainer
import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.viewmodel.DiscoverViewModel
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Converts a community [DiscoverPost] (Flash video, photo post, or drawing work) into a
 * [FlashVideo] item so any Explore/Search card section can open inside [FlashFeedScreen].
 */
fun convertDiscoverPostToFlashVideo(post: DiscoverPost): FlashVideo {
    val combinedCaption = buildString {
        if (post.title.isNotBlank()) append(post.title.trim())
        if (post.description.isNotBlank() && post.description.trim() != post.title.trim()) {
            if (isNotEmpty()) append('\n')
            append(post.description.trim())
        }
    }
    return FlashVideo(
        id = post.id,
        creatorId = post.creatorId,
        authorUsername = post.authorUsername,
        authorDisplayName = post.authorDisplayName,
        authorAvatarUrl = post.authorAvatarUrl,
        authorVerified = post.authorVerified,
        authorVerifiedTone = post.authorVerifiedTone,
        videoUrl = post.videoUrl?.trim().orEmpty(),
        thumbnailUrl = resolvePostCoverUrl(post),
        caption = combinedCaption,
        hashtags = post.tags,
        mentions = post.mentions,
        collaborators = post.collaborators,
        pendingCollaboratorIds = post.pendingCollaboratorIds,
        collaboratorIds = post.collaboratorIds,
        likesCount = post.likesCount,
        likedBy = post.likedBy,
        commentCount = post.effectiveCommentsCount,
        remixCount = post.remixCount,
        remixedBy = post.remixedBy,
        shareCount = post.shareCount,
        sharedBy = post.sharedBy,
        saveCount = post.saveCount,
        savedBy = post.savedBy,
        duration = if (post.musicDurationSec > 0) post.musicDurationSec * 1000L else 0L,
        remixedFromPostId = post.remixedFromPostId,
        remixedFromAuthorUsername = post.remixedFromAuthorUsername,
        timestamp = post.timestamp,
        hideLikesCount = post.hideLikesCount,
        turnOffComments = post.turnOffComments,
        turnOffRemix = post.turnOffRemix,
        audienceVisibility = post.audienceVisibility,
        allowedViewerIds = post.allowedViewerIds,
        location = post.location,
        isArchived = post.isArchived,
        isTrending = post.isTrending,
        trendingExcluded = post.trendingExcluded,
        trendingOrder = post.trendingOrder,
        trendingTag = post.trendingTag,
        isFeatured = post.isFeatured,
        isTakedown = post.isTakedown,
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
}

/**
 * Resolved origin attribution for a music/audio card, surfacing the creator/uploader
 * and the earliest (first) post where the sound was originally introduced.
 */
data class AudioOriginInfo(
    val creatorId: String,
    val creatorName: String,
    val creatorHandle: String,
    val creatorAvatarUrl: String,
    val creatorVerified: Boolean,
    val creatorVerifiedTone: String?,
    val firstOriginalPost: DiscoverPost?,
    val isOriginalAudio: Boolean
)

/**
 * Finds the earliest matching post using [track] (or [fallbackPost]) across [allWorks]
 * so Trending Audio cards always show who originally uploaded/used Original Audio along
 * with a direct link to the first original post.
 */
fun resolveAudioOriginInfo(
    track: CatalogMusicTrack,
    fallbackPost: DiscoverPost?,
    allWorks: List<DiscoverPost>
): AudioOriginInfo {
    val cleanTrackId = track.id.trim()
    val cleanTrackUrl = normalizeMusicStreamUrl(track.audioUrl)
    val matchingPosts = buildList {
        allWorks.forEach { post ->
            if (post.isTakedown || post.isArchived) return@forEach
            val sameId = cleanTrackId.isNotBlank() &&
                !cleanTrackId.startsWith("post_audio_") &&
                post.musicTrackId == cleanTrackId
            val sameUrl = cleanTrackUrl.isNotBlank() &&
                normalizeMusicStreamUrl(post.musicAudioUrl) == cleanTrackUrl
            if (sameId || sameUrl) add(post)
        }
        if (fallbackPost != null && none { it.id == fallbackPost.id }) {
            add(fallbackPost)
        }
    }.sortedBy { if (it.timestamp > 0L) it.timestamp else Long.MAX_VALUE }

    val firstPost = matchingPosts.firstOrNull()
    val firstPostAuthorName = firstPost?.authorDisplayName
        ?.takeIf { it.isNotBlank() }
        ?: firstPost?.authorUsername.orEmpty()
    val isOriginal = cleanTrackId.startsWith("post_audio_") ||
        cleanTrackId.isBlank() ||
        track.title.contains("original", ignoreCase = true) ||
        (firstPost != null && (
            track.artist.isBlank() ||
                track.artist.equals(firstPost.authorDisplayName, ignoreCase = true) ||
                track.artist.equals(firstPost.authorUsername, ignoreCase = true)
            ))

    val creatorName = firstPostAuthorName.ifBlank {
        track.artist.ifBlank { "Creator" }
    }
    val creatorHandle = firstPost?.authorUsername?.takeIf { it.isNotBlank() }
        ?: creatorName.lowercase().replace(" ", "")

    return AudioOriginInfo(
        creatorId = firstPost?.creatorId.orEmpty(),
        creatorName = creatorName,
        creatorHandle = creatorHandle,
        creatorAvatarUrl = firstPost?.authorAvatarUrl.orEmpty(),
        creatorVerified = firstPost?.authorVerified ?: false,
        creatorVerifiedTone = firstPost?.authorVerifiedTone,
        firstOriginalPost = firstPost,
        isOriginalAudio = isOriginal
    )
}

/**
 * Full-screen vertical scroll feed (`VerticalPager`) for Trending Audio cards inside Explore/Search,
 * styled identically to the Flash Video Feed screen with continuous audio playback, scrub rail,
 * Like/Comment/Create Post with Audio/Bookmark/Share/Info/More/Spinning Disc controls, plus
 * Original Audio creator & first-original-post attribution.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreAudioScrollFeedScreen(
    audioItems: List<ExploreFeedCardItem>,
    initialIndex: Int,
    allWorks: List<DiscoverPost>,
    discoverViewModel: DiscoverViewModel,
    onClose: () -> Unit,
    onCreatePostWithAudio: (CatalogMusicTrack) -> Unit,
    onUseAudioInFlash: (CatalogMusicTrack) -> Unit,
    onNavigateToPost: (creatorId: String, postId: String) -> Unit,
    onNavigateToProfile: (String) -> Unit,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    val musicRepo = remember { MusicRepository.getInstance() }
    val likedWorkIds by discoverViewModel.likedWorkIds.collectAsState()
    val colors = LocalOscellionColors.current

    BackHandler(onBack = onClose)

    if (audioItems.isEmpty()) {
        onClose()
        return
    }

    val safeInitial = initialIndex.coerceIn(0, (audioItems.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { audioItems.size })

    var isMuted by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var savedTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeAudioModalState by remember { mutableStateOf<Pair<CatalogMusicTrack, DiscoverPost?>?>(null) }
    var moreOptionsItem by remember { mutableStateOf<ExploreFeedCardItem?>(null) }

    LaunchedEffect(Unit) {
        val ids = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            musicRepo.getSavedTrackIds(context)
        }
        savedTrackIds = ids
    }

    val audioPlayer = remember {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                audioPlayer.stop()
                audioPlayer.release()
            } catch (_: Throwable) {}
        }
    }

    fun requireSignedIn(): Boolean {
        val signedIn = auth.currentUser != null && !SavedAccountManager.isGuest(context)
        if (!signedIn) onRequireLogin()
        return signedIn
    }

    fun toCatalogTrack(item: ExploreFeedCardItem): CatalogMusicTrack {
        return item.musicTrack ?: CatalogMusicTrack(
            id = item.id.removePrefix("audio_"),
            title = item.title,
            artist = item.subtitle,
            coverUrl = item.imageUrl,
            audioUrl = normalizeMusicStreamUrl(item.audioUrl)
        )
    }

    fun handoffTrack(track: CatalogMusicTrack, openPostEditor: Boolean) {
        if (!requireSignedIn()) return
        PendingMusicHandoff.set(
            AttachedMusicSelection(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                coverUrl = track.coverUrl,
                audioUrl = track.audioUrl,
                startSec = track.bestPartStartSec,
                durationSec = (track.bestPartEndSec - track.bestPartStartSec).coerceIn(5, maxOf(5, track.durationSec)),
                totalTrackSec = track.durationSec,
                showLyricsSticker = true
            )
        )
        if (openPostEditor) {
            onCreatePostWithAudio(track)
        } else {
            onUseAudioInFlash(track)
        }
    }

    // Track current audio URL for active page
    val currentCard = audioItems.getOrNull(pagerState.currentPage)
    val currentTrack = currentCard?.let(::toCatalogTrack)
    val currentAudioUrl = remember(currentCard) {
        normalizeMusicStreamUrl(currentTrack?.audioUrl ?: currentCard?.audioUrl)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var lifecycleEvent by remember { mutableStateOf(Lifecycle.Event.ON_ANY) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> lifecycleEvent = event }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val canRunLifecycle = lifecycleEvent == Lifecycle.Event.ON_RESUME ||
        lifecycleEvent == Lifecycle.Event.ON_START ||
        lifecycleEvent == Lifecycle.Event.ON_ANY

    LaunchedEffect(pagerState.currentPage) {
        userPaused = false
    }

    LaunchedEffect(currentAudioUrl) {
        if (currentAudioUrl.isNotBlank()) {
            try {
                if (audioPlayer.currentMediaItem?.localConfiguration?.uri?.toString() != currentAudioUrl) {
                    audioPlayer.setMediaItem(MediaItem.fromUri(currentAudioUrl))
                    audioPlayer.prepare()
                }
            } catch (_: Throwable) {}
        } else {
            try {
                audioPlayer.pause()
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(isMuted, userPaused, canRunLifecycle, currentAudioUrl, activeAudioModalState) {
        val modalOpen = activeAudioModalState != null
        try {
            audioPlayer.volume = if (isMuted) 0f else 1f
            if (currentAudioUrl.isNotBlank() && !userPaused && canRunLifecycle && !modalOpen) {
                audioPlayer.play()
            } else {
                audioPlayer.pause()
            }
        } catch (_: Throwable) {}
    }

    var trackPositionMs by remember { mutableLongStateOf(0L) }
    var trackDurationMs by remember { mutableLongStateOf(1L) }
    var isAudioPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(audioPlayer, pagerState.currentPage, userPaused) {
        while (true) {
            isAudioPlaying = try { audioPlayer.isPlaying } catch (_: Throwable) { false }
            trackPositionMs = try { audioPlayer.currentPosition.coerceAtLeast(0L) } catch (_: Throwable) { 0L }
            val d = try { audioPlayer.duration } catch (_: Throwable) { C.TIME_UNSET }
            trackDurationMs = if (d > 0L && d != C.TIME_UNSET) d else maxOf(1L, (currentTrack?.durationSec ?: 15) * 1000L)
            delay(180L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { index -> audioItems[index].id }
        ) { page ->
            val item = audioItems[page]
            val track = remember(item) { toCatalogTrack(item) }
            val originInfo = remember(track, item.post, allWorks) {
                resolveAudioOriginInfo(track = track, fallbackPost = item.post, allWorks = allWorks)
            }
            val isActive = pagerState.currentPage == page
            val linkedPost = originInfo.firstOriginalPost ?: item.post
            val linkedPostVideoUrl = linkedPost?.videoUrl?.trim().orEmpty()
            val hasLinkedVideo = linkedPostVideoUrl.isNotBlank()
            val isLiked = linkedPost != null && likedWorkIds.contains(linkedPost.id)
            val isSaved = savedTrackIds.contains(track.id)

            AudioFeedPageItem(
                item = item,
                track = track,
                originInfo = originInfo,
                linkedPost = linkedPost,
                linkedPostVideoUrl = if (hasLinkedVideo) linkedPostVideoUrl else null,
                isActive = isActive && activeAudioModalState == null,
                isPlaying = isActive && isAudioPlaying && !userPaused,
                userPaused = isActive && userPaused,
                isLiked = isLiked,
                isSaved = isSaved,
                currentPositionMs = if (isActive) trackPositionMs else 0L,
                durationMs = if (isActive) trackDurationMs else maxOf(1L, track.durationSec * 1000L),
                onTogglePlayPause = {
                    SoundManager.playTap(context)
                    userPaused = !userPaused
                },
                onDoubleTapLike = {
                    if (linkedPost != null && requireSignedIn()) {
                        discoverViewModel.toggleLike(linkedPost.id, auth.currentUser?.uid.orEmpty(), forceLike = true)
                    } else {
                        SoundManager.playReaction()
                        ToastManager.showToast("Liked \"${track.title}\"")
                    }
                },
                onLikeClick = {
                    if (linkedPost != null) {
                        if (requireSignedIn()) {
                            SoundManager.playReaction()
                            discoverViewModel.toggleLike(linkedPost.id, auth.currentUser?.uid.orEmpty())
                        }
                    } else {
                        SoundManager.playReaction()
                        ToastManager.showToast("Liked \"${track.title}\"")
                    }
                },
                onCommentClick = {
                    if (linkedPost != null) {
                        onNavigateToPost(linkedPost.creatorId, linkedPost.id)
                    } else {
                        activeAudioModalState = track to originInfo.firstOriginalPost
                    }
                },
                onCreatePostClick = { handoffTrack(track, openPostEditor = true) },
                onUseInFlashClick = { handoffTrack(track, openPostEditor = false) },
                onSaveClick = {
                    if (!requireSignedIn()) return@AudioFeedPageItem
                    val nowSaved = musicRepo.toggleSavedTrack(context, track.id)
                    savedTrackIds = if (nowSaved) savedTrackIds + track.id else savedTrackIds - track.id
                    ToastManager.showToast(if (nowSaved) "Saved Audio" else "Removed from Saved Audio")
                },
                onShareClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Listen to \"${track.title}\" by ${originInfo.creatorName} on Oscellion: https://oscellion.app/audio/${track.id}"
                        )
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Audio"))
                },
                onInfoClick = {
                    SoundManager.playTap(context)
                    activeAudioModalState = track to originInfo.firstOriginalPost
                },
                onMoreClick = { moreOptionsItem = item },
                onOriginalCreatorClick = {
                    val uid = originInfo.creatorId
                    if (uid.isNotBlank()) onNavigateToProfile(uid)
                },
                onFirstPostClick = {
                    val fp = originInfo.firstOriginalPost
                    if (fp != null) {
                        onNavigateToPost(fp.creatorId, fp.id)
                    } else {
                        activeAudioModalState = track to null
                    }
                },
                onSeekTo = { targetMs ->
                    try {
                        audioPlayer.seekTo(targetMs)
                        trackPositionMs = targetMs
                    } catch (_: Throwable) {}
                }
            )
        }

        // Top Flash-style Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.ArrowLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Trending Audio",
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pagerState.currentPage + 1} of ${audioItems.size}",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isMuted = !isMuted },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) Lucide.VolumeX else Lucide.Volume2,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.34f))
                        .clickable {
                            currentTrack?.let { trk ->
                                val orig = resolveAudioOriginInfo(trk, currentCard?.post, allWorks)
                                activeAudioModalState = trk to orig.firstOriginalPost
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Info,
                        contentDescription = "Audio Info",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Audio Info Modal (same AudioDetailModal + Original Audio First Post attribution)
    activeAudioModalState?.let { (track, firstOrig) ->
        AudioDetailModal(
            trackId = track.id.takeIf { !it.startsWith("post_audio_") },
            fallbackTitle = track.title,
            fallbackArtist = track.artist,
            fallbackCoverUrl = track.coverUrl,
            fallbackAudioUrl = track.audioUrl,
            firstOriginalPostOverride = firstOrig,
            onDismiss = { activeAudioModalState = null },
            onUseAudio = { selected ->
                activeAudioModalState = null
                handoffTrack(selected, openPostEditor = false)
            },
            onCreatePostWithAudio = { selected ->
                activeAudioModalState = null
                handoffTrack(selected, openPostEditor = true)
            },
            onAuthorClick = { uid ->
                activeAudioModalState = null
                onNavigateToProfile(uid)
            },
            onFlashClick = { fv ->
                activeAudioModalState = null
                onNavigateToPost(fv.creatorId, fv.id)
            },
            onPostClick = { post ->
                activeAudioModalState = null
                onNavigateToPost(post.creatorId, post.id)
            }
        )
    }

    // More Options Bottom Sheet (exact Flash options style for Trending Audio)
    moreOptionsItem?.let { item ->
        val track = toCatalogTrack(item)
        val originInfo = resolveAudioOriginInfo(track, item.post, allWorks)
        ModalBottomSheet(
            onDismissRequest = { moreOptionsItem = null },
            containerColor = colors.cardSurface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) },
            windowInsets = WindowInsets(0.dp)
        ) {
            ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = track.title.ifBlank { "Trending Audio" },
                    color = colors.textMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )

                AudioMoreActionRow(
                    icon = Lucide.Plus,
                    title = "Create a post with this audio",
                    subtitle = "Open Post Composer with this track attached",
                    tint = Color(0xFF007AFF),
                    onClick = {
                        moreOptionsItem = null
                        handoffTrack(track, openPostEditor = true)
                    }
                )
                AudioMoreActionRow(
                    icon = Lucide.Film,
                    title = "Use in Flash video",
                    subtitle = "Start a new Flash video synced to this sound",
                    tint = Color(0xFF3897F0),
                    onClick = {
                        moreOptionsItem = null
                        handoffTrack(track, openPostEditor = false)
                    }
                )
                AudioMoreActionRow(
                    icon = Lucide.Info,
                    title = "Audio Info & Credits",
                    subtitle = if (originInfo.isOriginalAudio) "Original audio by ${originInfo.creatorName}" else "Artist: ${track.artist.ifBlank { originInfo.creatorName }}",
                    tint = colors.textMain,
                    onClick = {
                        moreOptionsItem = null
                        activeAudioModalState = track to originInfo.firstOriginalPost
                    }
                )
                originInfo.firstOriginalPost?.let { firstPost ->
                    AudioMoreActionRow(
                        icon = Lucide.Sparkles,
                        title = "View First Original Post",
                        subtitle = "Uploaded by ${originInfo.creatorName} (@${originInfo.creatorHandle})",
                        tint = Color(0xFF007AFF),
                        onClick = {
                            moreOptionsItem = null
                            onNavigateToPost(firstPost.creatorId, firstPost.id)
                        }
                    )
                }
                AudioMoreActionRow(
                    icon = Lucide.Send,
                    title = "Share Audio",
                    subtitle = "Send track link to friends",
                    tint = colors.textMain,
                    onClick = {
                        moreOptionsItem = null
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Check out \"${track.title}\" on Oscellion: https://oscellion.app/audio/${track.id}"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Audio"))
                    }
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun AudioMoreActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.inputBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                color = colors.textMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(16.dp))
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun AudioFeedPageItem(
    item: ExploreFeedCardItem,
    track: CatalogMusicTrack,
    originInfo: AudioOriginInfo,
    linkedPost: DiscoverPost?,
    linkedPostVideoUrl: String?,
    isActive: Boolean,
    isPlaying: Boolean,
    userPaused: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onCreatePostClick: () -> Unit,
    onUseInFlashClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onInfoClick: () -> Unit,
    onMoreClick: () -> Unit,
    onOriginalCreatorClick: () -> Unit,
    onFirstPostClick: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    val context = LocalContext.current
    val doubleTapLikeState = rememberDoubleTapLikeState()
    var showPlayPauseFeedback by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var scrubberWidthPx by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(showPlayPauseFeedback, userPaused) {
        if (showPlayPauseFeedback) {
            delay(550L)
            showPlayPauseFeedback = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "audio_spin")
    val discRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "audio_disc_rot"
    )
    val eqPulse1 by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val eqPulse2 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val eqPulse3 by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )

    val textShadow = remember {
        Shadow(color = Color.Black.copy(alpha = 0.8f), blurRadius = 6f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(item.id, isActive) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        doubleTapLikeState.trigger(offset)
                        onDoubleTapLike()
                    },
                    onTap = {
                        onTogglePlayPause()
                        showPlayPauseFeedback = true
                    }
                )
            }
    ) {
        // Stage Backdrop: play linked Original Post video muted if available, else rich album art studio backdrop
        val artworkUrl = track.coverUrl.ifBlank {
            item.imageUrl.ifBlank { linkedPost?.let(::resolvePostCoverUrl).orEmpty() }
        }
        if (!linkedPostVideoUrl.isNullOrBlank()) {
            val bgVideoPlayer = remember(linkedPostVideoUrl) {
                ExoPlayer.Builder(context).build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = 0f
                    setMediaItem(MediaItem.fromUri(linkedPostVideoUrl))
                    prepare()
                }
            }
            DisposableEffect(bgVideoPlayer) {
                onDispose {
                    try {
                        bgVideoPlayer.stop()
                        bgVideoPlayer.release()
                    } catch (_: Throwable) {}
                }
            }
            LaunchedEffect(isActive, userPaused) {
                try {
                    if (isActive && !userPaused) bgVideoPlayer.play() else bgVideoPlayer.pause()
                } catch (_: Throwable) {}
            }
            val safeRatio = remember(linkedPost) {
                resolveVideoDisplayAspectRatio(0, 0, fallbackRatio = 9f / 16f).coerceIn(0.25f, 4f)
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else safeRatio
                val fitMod = if (shouldMatchVideoHeightInContainer(containerRatio, safeRatio)) {
                    Modifier.fillMaxHeight().aspectRatio(safeRatio)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(safeRatio)
                }
                AndroidView(
                    factory = { ctx ->
                        AspectRatioFrameLayout(ctx).apply {
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            val tv = android.view.TextureView(ctx)
                            addView(
                                tv,
                                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                            )
                            tag = tv
                        }
                    },
                    update = { frame ->
                        val tv = frame.tag as android.view.TextureView
                        bgVideoPlayer.setVideoTextureView(tv)
                        frame.setAspectRatio(safeRatio)
                    },
                    onRelease = { frame ->
                        val tv = (frame as? AspectRatioFrameLayout)?.tag as? android.view.TextureView
                        if (tv != null) bgVideoPlayer.clearVideoTextureView(tv)
                    },
                    modifier = fitMod
                )
            }
        } else {
            // Atmospheric blurred artwork backdrop + centered floating Vinyl Sleeve Card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(item.gradientColors + listOf(Color(0xFF050A14))))
            )
            if (artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.38f)
                        .blur(36.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.42f),
                                Color.Black.copy(alpha = 0.20f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            // Centerpiece Album Art Card + Waveform
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(item.gradientColors))
                        .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkUrl.isNotBlank()) {
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Lucide.Disc3,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier
                                .size(78.dp)
                                .rotate(if (isPlaying) discRotation else 0f)
                        )
                    }
                }

                // Live Animated Waveform Bars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(26.dp)
                ) {
                    val factors = listOf(eqPulse1, eqPulse2, eqPulse3, eqPulse1, eqPulse2)
                    factors.forEach { f ->
                        val h = if (isPlaying) (6f + f * 18f).dp else 6.dp
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(h)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF3897F0), Color(0xFF007AFF))
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Bottom readable scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.46f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Center Gradient Play / Pause overlay feedback (identical icon to Flash Feed)
        val centerAlpha by animateFloatAsState(
            targetValue = if (showPlayPauseFeedback || userPaused) 0.94f else 0f,
            animationSpec = tween(220),
            label = "audioPlayPauseAlpha"
        )
        val centerScale by animateFloatAsState(
            targetValue = if (showPlayPauseFeedback || userPaused) 1f else 0.72f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "audioPlayPauseScale"
        )
        if ((showPlayPauseFeedback || userPaused) && centerAlpha > 0.01f) {
            GradientFlashPlayPauseIcon(
                isPause = showPlayPauseFeedback && !userPaused,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .scale(centerScale)
                    .graphicsLayer { alpha = centerAlpha }
            )
        }

        FlatDoubleTapHeartOverlay(
            state = doubleTapLikeState,
            modifier = Modifier.fillMaxSize(),
            heartSize = 110.dp
        )

        val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        // ── Right-Side Vertical Action Column (Same Flash Feed options + Audio Create & Info) ──
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 32.dp + navBarBottomDp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val likesDisplay = linkedPost?.likesCount ?: maxOf(0, track.useCount)
            ReelsActionButton(
                icon = if (isLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                tint = if (isLiked) Color(0xFFF43F5E) else Color.White,
                label = formatCompactMetric(likesDisplay),
                onClick = onLikeClick
            )

            ReelsActionButton(
                icon = Lucide.MessageCircle,
                tint = Color.White,
                label = if (linkedPost != null) formatCompactMetric(linkedPost.effectiveCommentsCount) else "Post",
                onClick = onCommentClick
            )

            ReelsActionButton(
                icon = Lucide.Plus,
                tint = Color(0xFF38BDF8),
                label = "Create",
                onClick = onCreatePostClick
            )

            ReelsActionButton(
                icon = if (isSaved) ChromaIcons.BookmarkFilled else Lucide.Bookmark,
                tint = if (isSaved) Color(0xFFFBBF24) else Color.White,
                label = if (isSaved) "Saved" else "Save",
                onClick = onSaveClick
            )

            ReelsActionButton(
                icon = Lucide.Send,
                tint = Color.White,
                label = formatCompactMetric(linkedPost?.shareCount ?: 0),
                onClick = onShareClick
            )

            ReelsActionButton(
                icon = Lucide.Info,
                tint = Color.White,
                label = "Info",
                onClick = onInfoClick
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Lucide.Ellipsis, contentDescription = "More", tint = Color.White, modifier = Modifier.size(22.dp))
            }

            // Spinning Audio Disc -> opens Info Modal
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF1B1B22))
                    .clickable(onClick = onInfoClick)
                    .rotate(if (isPlaying) discRotation else 0f),
                contentAlignment = Alignment.Center
            ) {
                if (artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Lucide.Music, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }

        // ── Bottom-Left Track Metadata + Original Audio Creator & First Post Card + Quick Actions ──
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 78.dp, bottom = 28.dp + navBarBottomDp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Original Audio / Creator Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = originInfo.creatorId.isNotBlank(), onClick = onOriginalCreatorClick)
                    .padding(vertical = 2.dp)
            ) {
                IosAvatarView(
                    name = originInfo.creatorName,
                    avatarUrl = originInfo.creatorAvatarUrl,
                    size = 34.dp,
                    modifier = Modifier.clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = originInfo.creatorName,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = textShadow)
                        )
                        if (originInfo.creatorVerified) {
                            VerifiedBadge(
                                size = 14.dp,
                                tone = originInfo.creatorVerifiedTone,
                                userId = originInfo.creatorId
                            )
                        }
                    }
                    Text(
                        text = if (originInfo.isOriginalAudio) {
                            "Original Audio • @${originInfo.creatorHandle}"
                        } else {
                            "@${originInfo.creatorHandle} · Featured Audio"
                        },
                        color = Color(0xFF93C5FD),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Track Title & Uses Metric
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Lucide.Music, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(
                    text = "${track.title} · ${formatCompactMetric(maxOf(1, track.useCount))} uses",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = textShadow)
                )
            }

            // First Original Post Banner when Original Audio or uploaded post is present
            originInfo.firstOriginalPost?.let { firstPost ->
                val thumbUrl = resolvePostCoverUrl(firstPost)
                val firstTitle = firstPost.title.ifBlank { firstPost.description.ifBlank { "Original Post" } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onFirstPostClick)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (thumbUrl.isNotBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = firstTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF007AFF).copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Lucide.Film, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (originInfo.isOriginalAudio) "ORIGINAL AUDIO · FIRST POST" else "FIRST FEATURED POST",
                            color = Color(0xFF93C5FD),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                        Text(
                            text = "$firstTitle · ${formatRelativeTimeLabel(firstPost.timestamp)}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(15.dp))
                }
            }

            // Explicit Create Post with this Audio + Flash + Info Pill Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF3897F0), Color(0xFF007AFF))))
                        .clickable(onClick = onCreatePostClick)
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Lucide.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("Create Post", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onUseInFlashClick)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Lucide.Film, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Text("Use in Flash", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onInfoClick)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Lucide.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Text("Info", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Bottom Scrubbing Progress Rail (identical to Flash Video Feed)
        val safeDur = durationMs.coerceAtLeast(1L)
        val playbackFraction = (currentPositionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
        val shownProgress = if (isScrubbing) scrubFraction else playbackFraction

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        ) {
            if (isScrubbing) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val scrubMs = (scrubFraction * safeDur).toLong()
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${formatFlashTime(scrubMs)} / ${formatFlashTime(safeDur)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            val barHeight by animateDpAsState(
                targetValue = if (isScrubbing) 5.dp else 2.5.dp,
                animationSpec = tween(140),
                label = "audioScrubberHeight"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .onSizeChanged { size -> scrubberWidthPx = size.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(item.id, safeDur) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isScrubbing = true
                                scrubFraction = (offset.x / scrubberWidthPx).coerceIn(0f, 1f)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                scrubFraction = (change.position.x / scrubberWidthPx).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                onSeekTo((scrubFraction * safeDur).toLong())
                                isScrubbing = false
                            },
                            onDragCancel = { isScrubbing = false }
                        )
                    },
                contentAlignment = Alignment.BottomStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(shownProgress)
                            .fillMaxHeight()
                            .background(if (isScrubbing) Color(0xFF38BDF8) else Color.White)
                    )
                }
            }
        }
    }
}
