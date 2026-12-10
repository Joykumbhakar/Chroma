package com.chroma.studio.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import com.chroma.studio.ui.components.FlatDoubleTapHeartOverlay
import com.chroma.studio.ui.components.rememberDoubleTapLikeState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.ui.components.IosAvatarView
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.chroma.studio.model.FlashDraft
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.IosAlertDialog
import com.chroma.studio.ui.components.OscellionLoadingSpinner
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.viewmodel.FlashViewModel
import com.composables.icons.lucide.*
import com.chroma.studio.ui.components.ShareFlashToChatSheet
import com.google.firebase.auth.FirebaseAuth
import com.chroma.studio.utils.ExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FlashFeedScreen(
    flashVm: FlashViewModel,
    commentVm: com.chroma.studio.viewmodel.FlashCommentViewModel,
    onNavigateToOldHome: () -> Unit,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToFlashPicker: () -> Unit,
    onRemixRequested: (Uri, String, String) -> Unit,
    onRequireLogin: () -> Unit,
    emptyContent: (@Composable () -> Unit)? = null,
    initialVideoId: String? = null,
    onRemixVideo: ((FlashVideo) -> Unit)? = null,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel? = null,
    onNavigateToPost: ((String) -> Unit)? = null,
    customTitle: String? = null,
    customFeed: List<FlashVideo>? = null,
    sourcePostsById: Map<String, com.chroma.studio.model.DiscoverPost> = emptyMap(),
    communityLikedIds: Set<String> = emptySet(),
    communitySavedIds: Set<String> = emptySet(),
    onToggleCommunityLike: ((com.chroma.studio.model.DiscoverPost) -> Unit)? = null,
    onToggleCommunitySave: ((com.chroma.studio.model.DiscoverPost) -> Unit)? = null,
    onRemixCommunityWork: ((com.chroma.studio.model.DiscoverPost) -> Unit)? = null,
    onCreatePostWithAudio: (() -> Unit)? = null,
    onOpenVideoTemplateEditor: (() -> Unit)? = null,
    onHashtagClick: ((String) -> Unit)? = null,
    onMentionClick: ((String) -> Unit)? = null,
    onViewInsights: (() -> Unit)? = null
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val effectiveChatVm = chatViewModel ?: androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.ChatViewModel>()

    val flashFeed by flashVm.flashFeed.collectAsState()
    val isLoading by flashVm.isLoading.collectAsState()
    val isLoadingMore by flashVm.isLoadingMore.collectAsState()
    val isRefreshing by flashVm.isRefreshing.collectAsState()
    val refreshEvent by flashVm.refreshEvent.collectAsState()
    val likedVideoIds by flashVm.likedVideoIds.collectAsState()
    val drafts by flashVm.drafts.collectAsState()
    val followingUserIds by com.chroma.studio.data.mutation.OptimisticFollowManager.followingUserIds.collectAsState()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
    val haptic = LocalHapticFeedback.current

    var selectedTab by remember { mutableStateOf("For You") }
    var shareVideoTarget by remember { mutableStateOf<FlashVideo?>(null) }
    var templateForUseFromFeed by remember { mutableStateOf<com.chroma.studio.model.VideoTemplateRecord?>(null) }
    var pendingScrollVideoId by remember { mutableStateOf<String?>(null) }
    val hiddenVideoIds = remember { mutableStateListOf<String>() }
    val feedCoroutineScope = rememberCoroutineScope()

    fun requireSignedIn(): Boolean {
        val signedIn = FirebaseAuth.getInstance().currentUser != null &&
            !com.chroma.studio.data.SavedAccountManager.isGuest(context)
        if (!signedIn) onRequireLogin()
        return signedIn
    }

    val displayedFeed = remember(flashFeed, customFeed, selectedTab, followingUserIds, currentUid, hiddenVideoIds.size) {
        val sourceList = customFeed ?: flashFeed
        val visible = sourceList.filterNot { it.id in hiddenVideoIds }
        if (customFeed == null && selectedTab == "Following") {
            visible.filter { v ->
                v.creatorId == currentUid ||
                    v.creatorId in followingUserIds ||
                    com.chroma.studio.data.mutation.FollowingLocalStorageManager.isFollowing(v.creatorId)
            }
        } else {
            visible
        }
    }

    val initialPage = remember(initialVideoId, displayedFeed) {
        if (!initialVideoId.isNullOrBlank()) {
            val idx = displayedFeed.indexOfFirst { it.id == initialVideoId }
            if (idx >= 0) idx else 0
        } else {
            0
        }
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { displayedFeed.size.coerceAtLeast(1) }
    )

    BackHandler {
        onNavigateToOldHome()
    }

    LaunchedEffect(initialVideoId, customFeed) {
        if (customFeed == null && !initialVideoId.isNullOrBlank()) {
            flashVm.ensureFlashInFeed(initialVideoId)
        }
    }

    LaunchedEffect(initialVideoId, displayedFeed) {
        if (!initialVideoId.isNullOrBlank() && displayedFeed.isNotEmpty()) {
            val idx = displayedFeed.indexOfFirst { it.id == initialVideoId }
            if (idx >= 0 && pagerState.currentPage != idx) {
                pagerState.scrollToPage(idx)
            }
        }
    }

    LaunchedEffect(pendingScrollVideoId, displayedFeed) {
        val targetId = pendingScrollVideoId ?: return@LaunchedEffect
        val idx = displayedFeed.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            if (pagerState.currentPage != idx) {
                pagerState.scrollToPage(idx)
            }
            pendingScrollVideoId = null
        }
    }

    LaunchedEffect(selectedTab) {
        if (displayedFeed.isNotEmpty() && pagerState.currentPage >= displayedFeed.size) {
            pagerState.scrollToPage(0)
        }
    }

    // ExoPlayer Pool of 3 recycled players using CacheDataSource with proper AudioAttributes and AudioFocus
    val exoPlayers = remember {
        val cache = com.chroma.studio.utils.MediaCacheManager.getInstance(context)
        val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
        val cacheDataSourceFactory = androidx.media3.datasource.cache.CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(httpDataSourceFactory)
            .setFlags(androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setUsage(androidx.media3.common.C.USAGE_MEDIA)
            .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val poolSize = if (com.chroma.studio.utils.DevicePerformanceManager.isLowEndDevice(context)) 2 else 3
        List(poolSize) {
            androidx.media3.exoplayer.ExoPlayer.Builder(context)
                .setLoadControl(com.chroma.studio.utils.DevicePerformanceManager.createOptimizedLoadControl(context))
                .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(cacheDataSourceFactory))
                .setAudioAttributes(audioAttributes, true)
                .build().apply {
                    repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
                    volume = 1f
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayers.forEach { it.release() } }
    }

    // Drafts bottom sheet
    var showDraftSheet by remember { mutableStateOf(false) }
    var draftToDelete by remember { mutableStateOf<FlashDraft?>(null) }

    // Global mute state
    var isMuted by remember { mutableStateOf(false) }

    // Sync all pooled players with global mute state
    LaunchedEffect(isMuted) {
        exoPlayers.forEach { it.volume = if (isMuted) 0f else 1f }
    }

    // Load more when near end, record seen impressions, and trigger AOT prefetching
    LaunchedEffect(pagerState.currentPage, displayedFeed.size, customFeed) {
        if (customFeed == null && selectedTab == "For You" && pagerState.currentPage >= displayedFeed.size - 3) {
            flashVm.loadMoreFeed()
        }

        // AOT Prefetching for the next 2-3 videos
        for (i in 1..3) {
            val idx = pagerState.currentPage + i
            if (idx < displayedFeed.size) {
                val url = displayedFeed[idx].videoUrl
                if (url.isNotBlank()) {
                    launch(Dispatchers.IO) {
                        com.chroma.studio.utils.VideoPrefetcher.prefetchVideo(context, url)
                    }
                }
            }
        }

        // Mark active Flash as seen after viewer pauses on it (>= 1.2s) so future refreshes bring new clips first
        if (customFeed == null) {
            val currentVideo = displayedFeed.getOrNull(pagerState.currentPage)
            if (currentVideo != null && !currentVideo.id.startsWith("temp_")) {
                delay(1200L)
                flashVm.markFlashSeen(currentVideo.id)
            }
        }
    }

    // Pull-to-refresh state & Page-0 gated NestedScrollConnection so normal video swipes stay crisp
    val pullToRefreshState = rememberPullToRefreshState(positionalThreshold = 76.dp)
    var hasPullHapticFired by remember { mutableStateOf(false) }
    var pinToTopOnRefresh by remember { mutableStateOf(false) }
    var refreshedBannerLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pullToRefreshState.progress, isRefreshing) {
        if (pullToRefreshState.progress >= 1f && !hasPullHapticFired && !isRefreshing) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            hasPullHapticFired = true
        } else if (pullToRefreshState.progress < 0.80f) {
            hasPullHapticFired = false
        }
    }

    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(Unit) {
            pinToTopOnRefresh = true
            flashVm.loadFeed(isRefresh = true, userInitiated = true)
        }
    }

    LaunchedEffect(isRefreshing) {
        if (!isRefreshing && pullToRefreshState.isRefreshing) {
            pullToRefreshState.endRefresh()
            hasPullHapticFired = false
        }
    }

    // Prevent VerticalPager key tracking from following the old Page-0 item down the list after a refresh
    LaunchedEffect(displayedFeed.firstOrNull()?.id, pinToTopOnRefresh) {
        if (pinToTopOnRefresh && !isRefreshing && displayedFeed.isNotEmpty()) {
            pagerState.scrollToPage(0)
            pinToTopOnRefresh = false
        }
    }

    LaunchedEffect(refreshEvent?.sequence) {
        val ev = refreshEvent ?: return@LaunchedEffect
        if (customFeed != null) return@LaunchedEffect
        pullToRefreshState.endRefresh()
        hasPullHapticFired = false
        if (displayedFeed.isNotEmpty() && pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
        pinToTopOnRefresh = false
        for (i in 0 until minOf(2, displayedFeed.size)) {
            val url = displayedFeed[i].videoUrl
            if (url.isNotBlank()) {
                launch(Dispatchers.IO) {
                    com.chroma.studio.utils.VideoPrefetcher.prefetchVideo(context, url)
                }
            }
        }
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        com.chroma.studio.chat.sound.SoundManager.playRefresh(context)
        val label = if (ev.hasUnseenFlashes) "Fresh Flashes loaded" else "Fresh mix loaded"
        refreshedBannerLabel = label
        delay(850L)
        if (refreshedBannerLabel == label) {
            refreshedBannerLabel = null
        }
    }

    val isDialogOrSheetOpen = shareVideoTarget != null || templateForUseFromFeed != null || showDraftSheet
    val canPullRefresh = customFeed == null &&
        !isDialogOrSheetOpen &&
        pagerState.currentPage == 0 &&
        (kotlin.math.abs(pagerState.currentPageOffsetFraction) <= 0.03f || pullToRefreshState.progress > 0f)

    val latestCanPullRefresh by rememberUpdatedState(canPullRefresh)
    val gatedPullToRefreshConnection = remember(pullToRefreshState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (pullToRefreshState.progress > 0f && available.y < 0f) {
                    pullToRefreshState.nestedScrollConnection.onPreScroll(available, source)
                } else {
                    Offset.Zero
                }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (latestCanPullRefresh && (available.y > 0f || pullToRefreshState.progress > 0f)) {
                    pullToRefreshState.nestedScrollConnection.onPostScroll(consumed, available, source)
                } else {
                    Offset.Zero
                }

            override suspend fun onPreFling(available: Velocity): Velocity =
                if (pullToRefreshState.progress > 0f) {
                    pullToRefreshState.nestedScrollConnection.onPreFling(available)
                } else {
                    Velocity.Zero
                }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                if (latestCanPullRefresh || pullToRefreshState.progress > 0f) {
                    pullToRefreshState.nestedScrollConnection.onPostFling(consumed, available)
                } else {
                    Velocity.Zero
                }
        }
    }

    val rawPullFraction = if (isRefreshing || pullToRefreshState.isRefreshing) {
        maxOf(pullToRefreshState.progress, 0.92f)
    } else {
        pullToRefreshState.progress.coerceIn(0f, 1.35f)
    }
    val animatedPullFraction by animateFloatAsState(
        targetValue = rawPullFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "flashPullFraction"
    )

    // Flash feed is always pure black edge-to-edge
    com.chroma.studio.ui.components.OverrideSystemBars(
        lightStatusBars = false,
        lightNavigationBars = false,
        layer = com.chroma.studio.ui.components.SystemBarLayer.SCREEN
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .nestedScroll(gatedPullToRefreshConnection)
    ) {
        if (customFeed == null && isLoading && flashFeed.isEmpty()) {
            FlashFeedSkeleton()
        } else if (displayedFeed.isEmpty()) {
            if (customFeed == null && selectedTab == "Following" && flashFeed.isNotEmpty()) {
                FollowingFlashEmptyState(
                    onExploreForYou = { selectedTab = "For You" },
                    onRefresh = { flashVm.loadFeed(isRefresh = true, userInitiated = true) }
                )
            } else if (emptyContent != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 56.dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(if (colors.isDark) Color(0xFF09090B) else Color.White)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.Gray.copy(alpha = 0.35f))
                            )
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            emptyContent()
                        }
                    }
                }
            } else {
                FlashEmptyState(
                    onUpload = {
                        if (requireSignedIn()) onNavigateToFlashPicker()
                    },
                    onRefresh = {
                        pinToTopOnRefresh = true
                        flashVm.loadFeed(isRefresh = true, userInitiated = true)
                    }
                )
            }
        } else {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                VerticalPager(
                    state = pagerState,
                    key = { page -> displayedFeed.getOrNull(page)?.id ?: page },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pullShift = animatedPullFraction * 54.dp.toPx()
                            translationY = pullShift
                            val s = (1f - animatedPullFraction * 0.025f).coerceIn(0.95f, 1f)
                            scaleX = s
                            scaleY = s
                        }
                ) { page ->
                val video = displayedFeed.getOrNull(page)
                if (video != null) {
                    val sourcePost = sourcePostsById[video.id]
                    val isCommunityWorkOnly = sourcePost != null && video.videoUrl.isBlank()
                    val resolvedIsLiked = if (isCommunityWorkOnly) {
                        video.id in communityLikedIds || video.id in likedVideoIds
                    } else {
                        video.id in likedVideoIds
                    }
                    val resolvedIsSaved = if (isCommunityWorkOnly) {
                        video.id in communitySavedIds || (currentUid != null && video.savedBy.contains(currentUid))
                    } else null
                    FlashVideoItem(
                        player = exoPlayers[page % exoPlayers.size],
                        video = video,
                        sourcePost = sourcePost,
                        isActive = pagerState.currentPage == page && shareVideoTarget == null && templateForUseFromFeed == null,
                        isLiked = resolvedIsLiked,
                        isSavedOverride = resolvedIsSaved,
                        isMuted = isMuted,
                        onToggleMute = { isMuted = !isMuted },
                        onRequireLogin = onRequireLogin,
                        onLike = {
                            if (requireSignedIn()) {
                                if (isCommunityWorkOnly && sourcePost != null && onToggleCommunityLike != null) {
                                    onToggleCommunityLike(sourcePost)
                                } else {
                                    flashVm.toggleLike(video.id)
                                }
                            }
                        },
                        onToggleCustomSave = if (isCommunityWorkOnly && sourcePost != null && onToggleCommunitySave != null) {
                            {
                                if (requireSignedIn()) {
                                    onToggleCommunitySave(sourcePost)
                                }
                            }
                        } else null,
                        onShare = {
                            shareVideoTarget = video
                        },
                        onAuthorClick = { onNavigateToProfile(video.creatorId) },
                        onHideVideo = {
                            hiddenVideoIds.add(video.id)
                            ToastManager.showToast("Hidden from this feed")
                        },
                        flashVm = flashVm,
                        commentVm = commentVm,
                        onRemixRequested = onRemixRequested,
                        onNavigateToFlashPicker = {
                            if (requireSignedIn()) onNavigateToFlashPicker()
                        },
                        onJumpToFlashVideo = { clickedFlash ->
                            flashVm.addOptimisticFlash(clickedFlash)
                            if (customFeed == null) {
                                if (selectedTab != "For You") {
                                    selectedTab = "For You"
                                }
                                pendingScrollVideoId = clickedFlash.id
                            } else if (displayedFeed.any { it.id == clickedFlash.id }) {
                                pendingScrollVideoId = clickedFlash.id
                            } else {
                                onNavigateToPost?.invoke(clickedFlash.id)
                            }
                        },
                        onNavigateToPost = onNavigateToPost,
                        onRemixVideo = { targetVideo ->
                            if (isCommunityWorkOnly && sourcePost != null && onRemixCommunityWork != null) {
                                onRemixCommunityWork(sourcePost)
                            } else if (onRemixVideo != null) {
                                onRemixVideo(targetVideo)
                            } else {
                                onRemixRequested(Uri.parse(targetVideo.videoUrl), targetVideo.id, targetVideo.authorUsername)
                            }
                        },
                        onUseFlashTemplate = { targetTemplateId ->
                            if (!requireSignedIn()) return@FlashVideoItem
                            feedCoroutineScope.launch {
                                val loaded = com.chroma.studio.data.VideoTemplateRepository
                                    .getInstance()
                                    .getTemplateById(targetTemplateId)
                                if (loaded != null) {
                                    templateForUseFromFeed = loaded
                                } else {
                                    ToastManager.showToast("Template is unavailable")
                                }
                            }
                        },
                        onCreatePostWithAudio = onCreatePostWithAudio,
                        onHashtagClick = onHashtagClick,
                        onMentionClick = onMentionClick,
                        onViewInsights = onViewInsights
                    )
                }
            }
            }
        }

        templateForUseFromFeed?.let { tpl ->
            com.chroma.studio.ui.components.VideoTemplateUseDialog(
                template = tpl,
                isDark = colors.isDark,
                onDismiss = { templateForUseFromFeed = null },
                onApplyAndOpenEditor = {
                    templateForUseFromFeed = null
                    onOpenVideoTemplateEditor?.invoke()
                }
            )
        }

        // ── Top Studio Header (Custom Scoped Section Title or For You / Following Tabs) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.68f),
                            Color.Black.copy(alpha = 0.24f),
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
                    .clickable { onNavigateToOldHome() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.ArrowLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (!customTitle.isNullOrBlank()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = customTitle,
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (displayedFeed.size > 1) {
                        Text(
                            text = "${(pagerState.currentPage + 1).coerceAtMost(displayedFeed.size)} of ${displayedFeed.size}",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Following", "For You").forEach { tab ->
                        val selected = selectedTab == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (selected) {
                                        if (customFeed == null) {
                                            pinToTopOnRefresh = true
                                            feedCoroutineScope.launch {
                                                if (pagerState.currentPage > 0) {
                                                    pagerState.animateScrollToPage(0)
                                                }
                                                flashVm.loadFeed(isRefresh = true, userInitiated = true)
                                            }
                                        }
                                    } else {
                                        selectedTab = tab
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = tab,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.56f),
                                fontSize = 15.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 20.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }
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

                if (drafts.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showDraftSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Lucide.FileVideo, "Drafts", tint = Color.White, modifier = Modifier.size(19.dp))
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0A84FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${drafts.size}", fontSize = 8.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable {
                            if (requireSignedIn()) onNavigateToFlashPicker()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Camera,
                        contentDescription = "Create Flash",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Dark frosted glass pull-to-refresh, completion confirmation, & end-of-feed mix pill
        val isAtFeedEnd = customFeed == null &&
            displayedFeed.size >= 2 &&
            pagerState.currentPage == displayedFeed.lastIndex &&
            !isLoadingMore &&
            !isRefreshing &&
            !pullToRefreshState.isRefreshing
        val showPullIndicator = isRefreshing || pullToRefreshState.isRefreshing || animatedPullFraction > 0.08f
        val showFloatingStatusPill = showPullIndicator || refreshedBannerLabel != null || isAtFeedEnd

        AnimatedVisibility(
            visible = showFloatingStatusPill,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { -it / 3 }),
            exit = fadeOut(tween(220)) + slideOutVertically(targetOffsetY = { -it / 3 }),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 56.dp)
                .align(Alignment.TopCenter)
        ) {
            val pillAlpha = when {
                isRefreshing || pullToRefreshState.isRefreshing || refreshedBannerLabel != null || isAtFeedEnd -> 1f
                else -> (animatedPullFraction / 0.35f).coerceIn(0f, 1f)
            }
            val statusLabel = when {
                isRefreshing || pullToRefreshState.isRefreshing -> "Finding fresh Flashes…"
                refreshedBannerLabel != null -> refreshedBannerLabel!!
                showPullIndicator && pullToRefreshState.progress >= 1f -> "Release for fresh Flashes"
                showPullIndicator -> "Pull to refresh"
                else -> "Caught up • Tap for Fresh Mix"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = pillAlpha
                        translationY = if (showPullIndicator) {
                            (animatedPullFraction.coerceIn(0f, 1.2f) * 10.dp.toPx())
                        } else 0f
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xD8121218))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .then(
                            if (isAtFeedEnd && !showPullIndicator && refreshedBannerLabel == null) {
                                Modifier.clickable {
                                    pinToTopOnRefresh = true
                                    feedCoroutineScope.launch {
                                        pagerState.animateScrollToPage(0)
                                        flashVm.loadFeed(isRefresh = true, userInitiated = true)
                                    }
                                }
                            } else Modifier
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    when {
                        isRefreshing || pullToRefreshState.isRefreshing -> {
                            OscellionLoadingSpinner(color = Color.White, modifier = Modifier.size(16.dp))
                        }
                        refreshedBannerLabel != null -> {
                            Icon(
                                imageVector = Lucide.Check,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        showPullIndicator -> {
                            val arcSweep = (animatedPullFraction.coerceIn(0f, 1f) * 300f)
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val strokeW = 2.dp.toPx()
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.22f),
                                    style = Stroke(width = strokeW)
                                )
                                drawArc(
                                    color = if (pullToRefreshState.progress >= 1f) Color(0xFF38BDF8) else Color.White,
                                    startAngle = -90f,
                                    sweepAngle = arcSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        else -> {
                            Icon(
                                imageVector = Lucide.RefreshCw,
                                contentDescription = "Refresh Mix",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = statusLabel,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Drafts bottom sheet
    if (showDraftSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDraftSheet = false },
            containerColor = if (colors.isDark) Color(0xFF13131A) else Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) },
            windowInsets = WindowInsets(0.dp)
        ) {
            com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth().navigationBarsPadding()) {
                Text(
                    "Drafts",
                    color = colors.textMain,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
                drafts.forEach { draft ->
                    DraftItem(
                        draft = draft,
                        onResume = {
                            showDraftSheet = false
                            if (requireSignedIn()) onNavigateToFlashPicker()
                        },
                        onDelete = { draftToDelete = draft }
                    )
                }
            }
        }
    }

    if (draftToDelete != null) {
        val draft = draftToDelete!!
        IosAlertDialog(
            title = "Delete Draft?",
            message = "Are you sure you want to delete this Flash video draft? This action cannot be undone.",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                val toDelete = draft
                draftToDelete = null
                flashVm.deleteDraft(toDelete.id)
                ToastManager.showToast("Draft deleted")
            },
            dismissText = "Cancel",
            onDismiss = { draftToDelete = null }
        )
    }

    shareVideoTarget?.let { videoToShare ->
        ShareFlashToChatSheet(
            flashVideo = videoToShare,
            chatViewModel = effectiveChatVm,
            onDismissRequest = { shareVideoTarget = null },
            onExternalShare = {
                flashVm.shareFlash(videoToShare.id)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Check out this Flash on Oscellion: https://oscellion.app/flash/${videoToShare.id}")
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
            },
            onShareSuccess = {
                flashVm.shareFlash(videoToShare.id)
            }
        )
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
private fun FlashVideoItem(
    player: androidx.media3.exoplayer.ExoPlayer,
    video: FlashVideo,
    sourcePost: com.chroma.studio.model.DiscoverPost? = null,
    isActive: Boolean,
    isLiked: Boolean,
    isSavedOverride: Boolean? = null,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLike: () -> Unit,
    onToggleCustomSave: (() -> Unit)? = null,
    onShare: () -> Unit,
    onAuthorClick: () -> Unit,
    onHideVideo: () -> Unit,
    flashVm: FlashViewModel,
    commentVm: com.chroma.studio.viewmodel.FlashCommentViewModel,
    onRemixRequested: (Uri, String, String) -> Unit,
    onNavigateToFlashPicker: () -> Unit = {},
    onJumpToFlashVideo: (FlashVideo) -> Unit = {},
    onNavigateToPost: ((String) -> Unit)? = null,
    onRemixVideo: ((FlashVideo) -> Unit)? = null,
    onUseFlashTemplate: ((String) -> Unit)? = null,
    onCreatePostWithAudio: (() -> Unit)? = null,
    onRequireLogin: () -> Unit = {},
    onHashtagClick: ((String) -> Unit)? = null,
    onMentionClick: ((String) -> Unit)? = null,
    onViewInsights: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    val discoverRepo = remember { com.chroma.studio.data.DiscoverRepository() }
    val isPhotoOrWorkPost = video.videoUrl.isBlank()

    val followingUserIds by com.chroma.studio.data.mutation.OptimisticFollowManager.followingUserIds.collectAsState()
    val isFollowing = followingUserIds.contains(video.creatorId) || com.chroma.studio.data.mutation.FollowingLocalStorageManager.isFollowing(video.creatorId)
    val isSaved = isSavedOverride ?: (auth.currentUser?.uid?.let { video.savedBy.contains(it) } ?: false)
    var showComments by remember { mutableStateOf(false) }
    var isBottomExpanded by remember(video.id) { mutableStateOf(false) }

    BackHandler(enabled = isBottomExpanded && isActive) {
        isBottomExpanded = false
    }

    val currentUserAvatar = remember(context, auth.currentUser?.uid) {
        val uid = auth.currentUser?.uid
        val saved = uid?.let { u -> com.chroma.studio.data.SavedAccountManager.getSavedAccounts(context).firstOrNull { it.uid == u } }
        saved?.avatarUrl?.takeIf { it.isNotBlank() } ?: auth.currentUser?.photoUrl?.toString().orEmpty()
    }
    val currentUserName = remember(context, auth.currentUser?.uid) {
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "You"
    }

    fun requireSignedIn(): Boolean {
        val signedIn = auth.currentUser != null && !com.chroma.studio.data.SavedAccountManager.isGuest(context)
        if (!signedIn) onRequireLogin()
        return signedIn
    }

    var liveCreatorProfile by remember(video.creatorId) { mutableStateOf<com.chroma.studio.model.UserProfile?>(null) }
    val resolvedCreatorAvatar = liveCreatorProfile?.avatarUrl?.takeIf { it.isNotBlank() } ?: video.authorAvatarUrl
    val resolvedCreatorDisplayName = liveCreatorProfile?.displayName?.takeIf { it.isNotBlank() } ?: video.authorDisplayName.ifBlank { video.authorUsername }
    val resolvedCreatorUsername = liveCreatorProfile?.username?.takeIf { it.isNotBlank() } ?: video.authorUsername
    val resolvedCreatorVerified = liveCreatorProfile?.verified ?: video.authorVerified
    val resolvedCreatorVerifiedTone = liveCreatorProfile?.verifiedTone ?: video.authorVerifiedTone

    LaunchedEffect(video.creatorId) {
        if (video.creatorId.isNotBlank()) {
            liveCreatorProfile = discoverRepo.getUserProfile(video.creatorId)
        }
        val currentUid = auth.currentUser?.uid
        if (!currentUid.isNullOrBlank() && currentUid != video.creatorId && !com.chroma.studio.data.mutation.OptimisticFollowManager.isFollowing(video.creatorId)) {
            val serverFollowing = discoverRepo.checkIsFollowing(currentUid, video.creatorId)
            if (serverFollowing) {
                com.chroma.studio.data.mutation.OptimisticFollowManager.seedFollowing(setOf(video.creatorId), currentUid)
            } else if (!com.chroma.studio.data.mutation.OptimisticFollowManager.hasPendingMutation(video.creatorId, currentUid)) {
                com.chroma.studio.data.mutation.OptimisticFollowManager.removeFollowing(video.creatorId, currentUid)
            }
        }
    }

    val colors = LocalOscellionColors.current
    val doubleTapLikeState = rememberDoubleTapLikeState()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var isPlaying by remember { mutableStateOf(false) }
    var userPaused by remember(video.id, isActive) { mutableStateOf(false) }
    var overlayShowsPauseIcon by remember { mutableStateOf(false) }
    var showPlayPauseOverlay by remember { mutableStateOf(false) }
    var is2xSpeed by remember(video.id, isActive) { mutableStateOf(false) }
    var showMoreOptionsSheet by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val currentUserUid = auth.currentUser?.uid
    val isOwner = currentUserUid == video.creatorId
    var localCollabs by remember(video.id, video.collaborators) { mutableStateOf(video.collaborators) }
    var localPendingCollabIds by remember(video.id, video.pendingCollaboratorIds) { mutableStateOf(video.pendingCollaboratorIds) }
    var localAcceptedCollabIds by remember(video.id, video.collaboratorIds) { mutableStateOf(video.collaboratorIds) }
    var isRespondingCollab by remember(video.id) { mutableStateOf(false) }
    var showCollabSheet by remember(video.id) { mutableStateOf(false) }
    var showStopSharingConfirm by remember(video.id) { mutableStateOf(false) }
    var showManageCollabPicker by remember(video.id) { mutableStateOf(false) }
    var showAudioDetailModal by remember(video.id) { mutableStateOf(false) }
    var showViewRemixesSheet by remember(video.id) { mutableStateOf(false) }
    var showClosedCaptions by remember(video.id) { mutableStateOf(true) }
    var localPinnedToProfile by remember(video.id, video.isPinnedToProfile) { mutableStateOf(video.isPinnedToProfile) }
    val acceptedCollaborators = remember(localCollabs, localAcceptedCollabIds) {
        com.chroma.studio.model.resolveAcceptedCollaborators(localCollabs, localAcceptedCollabIds)
    }
    val isPendingInvitee = !currentUserUid.isNullOrBlank() && localPendingCollabIds.contains(currentUserUid)
    val isAcceptedCollaborator = !currentUserUid.isNullOrBlank() && localAcceptedCollabIds.contains(currentUserUid)
    var currentPosition by remember(video.id) { mutableLongStateOf(0L) }
    var videoDuration by remember(video.id) { mutableLongStateOf(video.duration.coerceAtLeast(1L)) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var scrubberWidthPx by remember { mutableFloatStateOf(1f) }

    var isPlayerReady by remember(video.videoUrl, player) { mutableStateOf(false) }
    var isBuffering by remember(video.videoUrl, player) { mutableStateOf(false) }
    var showBufferingSpinner by remember { mutableStateOf(false) }
    var hasPlaybackError by remember(video.videoUrl, player) { mutableStateOf(false) }
    var videoRatio by remember(video.videoUrl) { mutableFloatStateOf(9f / 16f) }
    var attachedTextureView by remember { mutableStateOf<android.view.TextureView?>(null) }

    LaunchedEffect(isBuffering, isActive, isPlayerReady, hasPlaybackError) {
        if (isBuffering && isActive && !isPlayerReady && !hasPlaybackError) {
            delay(350)
            showBufferingSpinner = true
        } else {
            showBufferingSpinner = false
        }
    }

    // Prepare the pooled player cleanly only when its URI differs or needs preparation
    LaunchedEffect(video.videoUrl, isPhotoOrWorkPost, player, isActive) {
        if (isPhotoOrWorkPost) {
            isPlayerReady = true
            hasPlaybackError = false
            return@LaunchedEffect
        }
        if (isActive || player.currentMediaItem?.localConfiguration?.uri?.toString() != video.videoUrl) {
            val loadedUri = player.currentMediaItem?.localConfiguration?.uri?.toString()
            if (loadedUri != video.videoUrl) {
                isPlayerReady = false
                hasPlaybackError = false
                player.setMediaItem(androidx.media3.common.MediaItem.fromUri(video.videoUrl))
                player.prepare()
            } else if (player.playbackState == androidx.media3.common.Player.STATE_IDLE) {
                hasPlaybackError = false
                player.prepare()
            }
            if (isActive) {
                attachedTextureView?.let { tv ->
                    player.setVideoTextureView(tv)
                }
            }
        }
    }

    // Track app lifecycle to pause video when app goes to background
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var lifecycleEvent by remember { mutableStateOf(androidx.lifecycle.Lifecycle.Event.ON_ANY) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            lifecycleEvent = event
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync mute cleanly without resetting user pause state
    LaunchedEffect(isMuted, player) {
        player.volume = if (isMuted) 0f else 1f
    }

    // Sync 2x speed cleanly
    LaunchedEffect(is2xSpeed, isActive, player) {
        player.setPlaybackSpeed(if (isActive && is2xSpeed) 2.0f else 1.0f)
    }

    val isLifecycleActive = lifecycleEvent == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
        lifecycleEvent == androidx.lifecycle.Lifecycle.Event.ON_START ||
        lifecycleEvent == androidx.lifecycle.Lifecycle.Event.ON_ANY

    val flashMusicUrl = remember(video.musicAudioUrl) {
        com.chroma.studio.data.normalizeMusicStreamUrl(video.musicAudioUrl)
    }
    val needsSyncedFlashMusic = !video.musicMixedInVideo && flashMusicUrl.isNotBlank()
    val flashMusicPlayer = remember(video.id) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            volume = 1f
        }
    }
    DisposableEffect(flashMusicPlayer) {
        onDispose {
            try {
                flashMusicPlayer.stop()
                flashMusicPlayer.release()
            } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(video.id, flashMusicUrl, needsSyncedFlashMusic, video.musicStartSec, isActive) {
        if (isActive && needsSyncedFlashMusic) {
            try {
                if (flashMusicPlayer.currentMediaItem?.localConfiguration?.uri?.toString() != flashMusicUrl) {
                    flashMusicPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(flashMusicUrl))
                    flashMusicPlayer.prepare()
                }
                flashMusicPlayer.seekTo((video.musicStartSec * 1000L).coerceAtLeast(0L))
            } catch (_: Throwable) {}
        } else {
            try {
                flashMusicPlayer.pause()
            } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(isActive, needsSyncedFlashMusic, userPaused, isMuted, isLifecycleActive, video.musicStartSec, video.musicDurationSec) {
        if (isActive && needsSyncedFlashMusic && !userPaused && !isMuted && isLifecycleActive) {
            try {
                flashMusicPlayer.volume = 1f
                flashMusicPlayer.playWhenReady = true
                if (!flashMusicPlayer.isPlaying) flashMusicPlayer.play()
                val durSec = video.musicDurationSec
                if (durSec > 0) {
                    val startMs = (video.musicStartSec * 1000L).coerceAtLeast(0L)
                    val endMs = startMs + durSec * 1000L
                    while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) {
                        delay(250L)
                        if (flashMusicPlayer.isPlaying && flashMusicPlayer.currentPosition >= endMs) {
                            flashMusicPlayer.seekTo(startMs)
                        }
                    }
                }
            } catch (_: Throwable) {}
        } else {
            try {
                flashMusicPlayer.playWhenReady = false
                if (flashMusicPlayer.isPlaying) flashMusicPlayer.pause()
            } catch (_: Throwable) {}
        }
    }

    // Play/Pause logic respecting active pager item, lifecycle, and explicit user pause
    LaunchedEffect(isActive, isPhotoOrWorkPost, lifecycleEvent, userPaused, player) {
        val canRunLifecycle = lifecycleEvent == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
            lifecycleEvent == androidx.lifecycle.Lifecycle.Event.ON_START ||
            lifecycleEvent == androidx.lifecycle.Lifecycle.Event.ON_ANY
        if (!isPhotoOrWorkPost && isActive && !userPaused && canRunLifecycle) {
            attachedTextureView?.let { player.setVideoTextureView(it) }
            player.volume = if (isMuted) 0f else 1f
            player.play()
        } else {
            player.pause()
        }
    }

    var accumulatedDwellMs by remember(video.id) { mutableStateOf(0L) }
    var reportedViewForItem by remember(video.id) { mutableStateOf(false) }
    var reportedCompletionForItem by remember(video.id) { mutableStateOf(false) }

    // Record Flash view count, cumulative watch time, and playback completion
    LaunchedEffect(video.id, isActive, isPlaying) {
        if (isActive && (isPlaying || isPhotoOrWorkPost)) {
            var unflushedWatchMs = 0L
            var lastTickMs = android.os.SystemClock.elapsedRealtime()
            val repo = com.chroma.studio.data.FlashRepository()
            try {
                while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) {
                    delay(1_000L)
                    val now = android.os.SystemClock.elapsedRealtime()
                    val delta = (now - lastTickMs).coerceIn(0L, 5_000L)
                    lastTickMs = now
                    accumulatedDwellMs += delta
                    unflushedWatchMs += delta

                    val completedNow = !reportedCompletionForItem &&
                        !isPhotoOrWorkPost &&
                        videoDuration > 0L &&
                        player.currentPosition >= (videoDuration - 600L)

                    val shouldFlushInitial = !reportedViewForItem && accumulatedDwellMs >= 2_000L
                    if (shouldFlushInitial || completedNow || (reportedViewForItem && unflushedWatchMs >= 5_000L)) {
                        val flushMs = unflushedWatchMs
                        unflushedWatchMs = 0L
                        reportedViewForItem = true
                        if (completedNow) reportedCompletionForItem = true
                        repo.recordFlashView(
                            videoId = video.id,
                            watchTimeMs = flushMs.coerceAtLeast(500L),
                            completed = completedNow
                        )
                    }
                }
            } finally {
                val now = android.os.SystemClock.elapsedRealtime()
                val tailDelta = (now - lastTickMs).coerceIn(0L, 5_000L)
                accumulatedDwellMs += tailDelta
                unflushedWatchMs += tailDelta
                val completedAtExit = !reportedCompletionForItem &&
                    !isPhotoOrWorkPost &&
                    videoDuration > 0L &&
                    player.currentPosition >= (videoDuration - 600L)
                val shouldFlushOnExit = (reportedViewForItem && (unflushedWatchMs >= 500L || completedAtExit)) ||
                    (!reportedViewForItem && accumulatedDwellMs >= 2_000L)
                if (shouldFlushOnExit) {
                    reportedViewForItem = true
                    if (completedAtExit) reportedCompletionForItem = true
                    val flushMs = unflushedWatchMs.coerceAtLeast(500L)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                        repo.recordFlashView(
                            videoId = video.id,
                            watchTimeMs = flushMs,
                            completed = completedAtExit
                        )
                    }
                }
            }
        }
    }

    // Attach listener cleanly for the active item/player pair
    DisposableEffect(player, video.videoUrl, isActive) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == androidx.media3.common.Player.STATE_BUFFERING
                if (playbackState == androidx.media3.common.Player.STATE_READY) {
                    isPlayerReady = true
                    hasPlaybackError = false
                }
            }
            override fun onRenderedFirstFrame() {
                isPlayerReady = true
                isBuffering = false
                hasPlaybackError = false
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                hasPlaybackError = true
                isBuffering = false
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoRatio = com.chroma.studio.ui.components.resolveVideoDisplayAspectRatio(
                        width = videoSize.width,
                        height = videoSize.height,
                        pixelWidthHeightRatio = videoSize.pixelWidthHeightRatio,
                        unappliedRotationDegrees = videoSize.unappliedRotationDegrees,
                        fallbackRatio = 9f / 16f
                    )
                }
            }
        }
        player.addListener(listener)
        if (isActive && player.playbackState == androidx.media3.common.Player.STATE_READY) {
            isPlayerReady = true
            isPlaying = player.isPlaying
        }
        onDispose {
            player.removeListener(listener)
            if (isActive) {
                player.setPlaybackSpeed(1.0f)
                player.pause()
            }
        }
    }

    LaunchedEffect(player, isPlaying, isActive, isScrubbing) {
        while (isActive && (isPlaying || isScrubbing)) {
            if (!isScrubbing) {
                currentPosition = player.currentPosition
                videoDuration = player.duration.coerceAtLeast(1L)
            }
            delay(50)
        }
    }

    val playPauseScale by animateFloatAsState(
        targetValue = if (showPlayPauseOverlay) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "playPauseScale"
    )
    val playPauseAlpha by animateFloatAsState(
        targetValue = if (showPlayPauseOverlay) 1f else 0f,
        animationSpec = tween(260),
        label = "playPauseAlpha"
    )

    LaunchedEffect(showPlayPauseOverlay) {
        if (showPlayPauseOverlay) {
            delay(550)
            showPlayPauseOverlay = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.25f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "likeScale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "disc_spin")
    val discRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_rot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.id, isActive, isPhotoOrWorkPost) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        doubleTapLikeState.trigger(offset)
                        if (isPhotoOrWorkPost) {
                            if (!isLiked) onLike()
                        } else if (requireSignedIn()) {
                            flashVm.toggleLike(video.id, forceLike = true)
                        }
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    },
                    onLongPress = {
                        if (!isPhotoOrWorkPost && isActive && isPlaying) {
                            is2xSpeed = true
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (is2xSpeed) {
                            is2xSpeed = false
                        }
                    },
                    onTap = {
                        if (!isPhotoOrWorkPost || needsSyncedFlashMusic) {
                            val nextPaused = !userPaused
                            userPaused = nextPaused
                            overlayShowsPauseIcon = nextPaused
                            if (!isPhotoOrWorkPost) {
                                if (nextPaused) {
                                    player.pause()
                                } else {
                                    attachedTextureView?.let { player.setVideoTextureView(it) }
                                    player.play()
                                }
                            }
                            showPlayPauseOverlay = true
                        }
                    }
                )
            }
    ) {
        // Video player or photo/work stage (strictly aspect-preserved in both vertical and horizontal layouts)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (isPhotoOrWorkPost) {
                val mediaSlides = buildList {
                    sourcePost?.imageUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    sourcePost?.imageUrls?.filter { it.isNotBlank() }?.forEach { add(it) }
                    sourcePost?.workUrls?.filter { it.isNotBlank() }?.forEach { add(it) }
                    if (isEmpty() && video.thumbnailUrl.isNotBlank()) add(video.thumbnailUrl)
                }.distinct()
                if (mediaSlides.size > 1) {
                    val slidePagerState = rememberPagerState(pageCount = { mediaSlides.size })
                    Box(modifier = Modifier.fillMaxSize()) {
                        androidx.compose.foundation.pager.HorizontalPager(
                            state = slidePagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { slideIndex ->
                            AsyncImage(
                                model = mediaSlides[slideIndex],
                                contentDescription = video.caption,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 60.dp, end = 16.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black.copy(alpha = 0.56f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${slidePagerState.currentPage + 1}/${mediaSlides.size}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.caption,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!sourcePost?.jsonUrl.isNullOrBlank()) {
                    val localWorkRepo = remember(context) { com.chroma.studio.data.WorkRepository(context) }
                    com.chroma.studio.ui.components.PostWorkSlideView(
                        jsonUrl = sourcePost?.jsonUrl.orEmpty(),
                        repository = localWorkRepo,
                        isInViewport = isActive,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else videoRatio
                val safeRatio = videoRatio.coerceIn(0.25f, 4f)
                val fitModifier = if (com.chroma.studio.ui.components.shouldMatchVideoHeightInContainer(containerRatio, safeRatio)) {
                    Modifier.fillMaxHeight().aspectRatio(safeRatio)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(safeRatio)
                }

                AndroidView(
                    factory = { ctx ->
                        val frameLayout = androidx.media3.ui.AspectRatioFrameLayout(ctx)
                        frameLayout.resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                        val textureView = android.view.TextureView(ctx)
                        frameLayout.addView(
                            textureView,
                            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                        )
                        frameLayout.tag = textureView
                        frameLayout
                    },
                    update = { view ->
                        val frameLayout = view as androidx.media3.ui.AspectRatioFrameLayout
                        val textureView = frameLayout.tag as android.view.TextureView
                        attachedTextureView = textureView
                        if (isActive) {
                            player.setVideoTextureView(textureView)
                        }
                        frameLayout.setAspectRatio(safeRatio)
                    },
                    onRelease = { view ->
                        val frameLayout = view as? androidx.media3.ui.AspectRatioFrameLayout
                        val textureView = frameLayout?.tag as? android.view.TextureView
                        if (textureView != null) {
                            player.clearVideoTextureView(textureView)
                        }
                    },
                    modifier = fitModifier
                )
            }
        }

        // Thumbnail overlay until first rendered frame
        androidx.compose.animation.AnimatedVisibility(
            visible = !isPhotoOrWorkPost && !isPlayerReady,
            enter = fadeIn(),
            exit = fadeOut(animationSpec = tween(160))
        ) {
            if (video.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = "Thumbnail",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Bottom dark gradient overlay — strictly hidden in collapsed state, fades in smoothly when expanded
        val bottomScrimAlpha by animateFloatAsState(
            targetValue = if (isBottomExpanded) 1f else 0f,
            animationSpec = tween(220),
            label = "bottomScrimAlpha"
        )
        if (bottomScrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.50f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f * bottomScrimAlpha),
                                Color.Black.copy(alpha = 0.72f * bottomScrimAlpha),
                                Color.Black.copy(alpha = 0.92f * bottomScrimAlpha)
                            )
                        )
                    )
            )
        }

        // Buffering spinner (only when stalled >350ms)
        if (showBufferingSpinner) {
            OscellionLoadingSpinner(
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
            )
        }

        // Error retry pill
        if (!isPhotoOrWorkPost && hasPlaybackError) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable {
                        hasPlaybackError = false
                        isPlayerReady = false
                        player.setMediaItem(androidx.media3.common.MediaItem.fromUri(video.videoUrl))
                        player.prepare()
                        player.play()
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Lucide.RefreshCw, contentDescription = "Retry", tint = Color.White, modifier = Modifier.size(16.dp))
                Text(
                    text = "Video unavailable · Tap to retry",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Pending Collaborator Invite Banner
        if (isPendingInvitee && currentUserUid != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            ) {
                com.chroma.studio.ui.components.PendingCollabReviewStrip(
                    creatorHandle = resolvedCreatorUsername,
                    isProcessing = isRespondingCollab,
                    darkSurface = true,
                    onAccept = {
                        isRespondingCollab = true
                        coroutineScope.launch {
                            val ok = discoverRepo.respondToCollabInvite(video.id, accept = true)
                            if (ok) {
                                val nextState = com.chroma.studio.model.applyCollabInviteResponse(
                                    participants = localCollabs,
                                    pendingIds = localPendingCollabIds,
                                    acceptedIds = localAcceptedCollabIds,
                                    responderUid = currentUserUid,
                                    accept = true
                                )
                                localCollabs = nextState.collaborators
                                localPendingCollabIds = nextState.pendingCollaboratorIds
                                localAcceptedCollabIds = nextState.collaboratorIds
                                ToastManager.showToast("Joined collaboration!")
                            } else {
                                ToastManager.showToast("Could not accept invite")
                            }
                            isRespondingCollab = false
                        }
                    },
                    onDecline = {
                        isRespondingCollab = true
                        coroutineScope.launch {
                            val ok = discoverRepo.respondToCollabInvite(video.id, accept = false)
                            if (ok) {
                                val nextState = com.chroma.studio.model.applyCollabInviteResponse(
                                    participants = localCollabs,
                                    pendingIds = localPendingCollabIds,
                                    acceptedIds = localAcceptedCollabIds,
                                    responderUid = currentUserUid,
                                    accept = false
                                )
                                localCollabs = nextState.collaborators
                                localPendingCollabIds = nextState.pendingCollaboratorIds
                                localAcceptedCollabIds = nextState.collaboratorIds
                                ToastManager.showToast("Invite declined")
                            }
                            isRespondingCollab = false
                        }
                    }
                )
            }
        }

        // 2x Speed indicator during long-press
        AnimatedVisibility(
            visible = is2xSpeed,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Lucide.Zap, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Text(
                    text = "2x Speed",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Center Gradient Play / Pause Animated Feedback (matching gradient_play_pause_icons.html)
        val showCenterControl = showPlayPauseOverlay || (userPaused && !hasPlaybackError && !showBufferingSpinner && !is2xSpeed)
        val centerAlpha by animateFloatAsState(
            targetValue = if (showPlayPauseOverlay) playPauseAlpha else if (userPaused && !hasPlaybackError) 0.94f else 0f,
            animationSpec = tween(220),
            label = "flashCenterPlayPauseAlpha"
        )
        val centerScale by animateFloatAsState(
            targetValue = if (showPlayPauseOverlay) playPauseScale else if (userPaused) 1f else 0.72f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "flashCenterPlayPauseScale"
        )
        if ((!isPhotoOrWorkPost || needsSyncedFlashMusic) && showCenterControl && centerAlpha > 0.01f) {
            val renderPauseIcon = if (showPlayPauseOverlay) overlayShowsPauseIcon else false
            GradientFlashPlayPauseIcon(
                isPause = renderPauseIcon,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .scale(centerScale)
                    .graphicsLayer { alpha = centerAlpha }
            )
        }

        // Double-tap heart animation
        FlatDoubleTapHeartOverlay(
            state = doubleTapLikeState,
            modifier = Modifier.fillMaxSize(),
            heartSize = 110.dp
        )

        val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val overlayAlpha by animateFloatAsState(
            targetValue = if (isScrubbing || is2xSpeed) 0.25f else 1f,
            animationSpec = tween(180),
            label = "hudDimAlpha"
        )
        val rightColumnBottomDp by animateDpAsState(
            targetValue = if (isBottomExpanded) 74.dp + navBarBottomDp else 28.dp + navBarBottomDp,
            animationSpec = tween(220),
            label = "rightColumnBottomDp"
        )
        val leftPanelBottomDp by animateDpAsState(
            targetValue = if (isBottomExpanded) 70.dp + navBarBottomDp else 24.dp + navBarBottomDp,
            animationSpec = tween(220),
            label = "leftPanelBottomDp"
        )
        val textShadow = remember {
            androidx.compose.ui.graphics.Shadow(
                color = Color.Black.copy(alpha = 0.78f),
                blurRadius = 6f
            )
        }
        val captionCues = remember(video.captionsJson, video.caption, videoDuration) {
            com.chroma.studio.utils.AutoCaptionEngine.resolveCuesOrFallback(
                captionsJson = video.captionsJson,
                captionText = video.caption,
                totalDurationMs = videoDuration
            )
        }
        val activeCaptionCue = remember(captionCues, currentPosition, showClosedCaptions, hasPlaybackError) {
            if (showClosedCaptions && !hasPlaybackError && captionCues.isNotEmpty()) {
                com.chroma.studio.utils.AutoCaptionEngine.findActiveCue(captionCues, currentPosition)
            } else null
        }

        // Synchronized Closed-Captions (CC) subtitle pill
        AnimatedVisibility(
            visible = activeCaptionCue != null && !isBottomExpanded,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 32.dp, vertical = 0.dp)
                .padding(bottom = leftPanelBottomDp + 96.dp)
                .graphicsLayer { alpha = overlayAlpha }
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = activeCaptionCue?.text.orEmpty(),
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        }

        // ── Right-Side Vertical Action Column ─────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = rightColumnBottomDp)
                .graphicsLayer { alpha = overlayAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ReelsActionButton(
                icon = if (isLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                tint = if (isLiked) Color(0xFFF43F5E) else Color.White,
                label = if (video.hideLikesCount) "" else formatCount(maxOf(video.likesCount, video.likedBy.size)),
                scale = likeScale,
                onClick = onLike
            )

            if (!video.turnOffComments) {
                ReelsActionButton(
                    icon = Lucide.MessageCircle,
                    tint = Color.White,
                    label = formatCount(video.commentCount),
                    onClick = {
                        if (requireSignedIn()) {
                            showComments = true
                        }
                    }
                )
            }

            if (com.chroma.studio.model.FlashRemixPolicy.canAnyRemix(video)) {
                ReelsActionButton(
                    icon = Lucide.HeartHandshake,
                    tint = Color.White,
                    label = formatCount(video.remixCount),
                    onClick = {
                        if (!requireSignedIn()) return@ReelsActionButton
                        if (onRemixVideo != null) {
                            onRemixVideo(video)
                        } else {
                            ToastManager.showToast("Preparing remix…")
                            flashVm.downloadVideoForRemix(
                                context = context,
                                videoUrl = video.videoUrl,
                                onProgress = { },
                                onComplete = { uri ->
                                    if (uri != null) {
                                        onRemixRequested(uri, video.id, video.authorUsername)
                                    } else {
                                        ToastManager.showToast("Failed to download video")
                                    }
                                }
                            )
                        }
                    }
                )
            }

            ReelsActionButton(
                icon = Lucide.Send,
                tint = Color.White,
                label = formatCount(video.shareCount),
                onClick = onShare
            )

            ReelsActionButton(
                icon = if (isSaved) ChromaIcons.BookmarkFilled else Lucide.Bookmark,
                tint = if (isSaved) Color(0xFFFBBF24) else Color.White,
                label = formatCount(video.saveCount),
                onClick = {
                    if (onToggleCustomSave != null) {
                        onToggleCustomSave()
                    } else if (requireSignedIn()) {
                        flashVm.toggleSave(video.id)
                    }
                }
            )

            if (captionCues.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showClosedCaptions) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.45f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = if (showClosedCaptions) 0.95f else 0.35f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { showClosedCaptions = !showClosedCaptions }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CC",
                        color = if (showClosedCaptions) Color(0xFF0A0A0E) else Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { showMoreOptionsSheet = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Ellipsis,
                    contentDescription = "More",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Audio Disc Squircle (Borderless, clean contrast — tappable when curated track is attached)
            val hasAttachedTrack = !video.musicTrackId.isNullOrBlank() ||
                !video.musicAudioUrl.isNullOrBlank() ||
                !video.musicTitle.isNullOrBlank()
            val discImageUrl = video.musicCoverUrl?.takeIf { it.isNotBlank() } ?: resolvedCreatorAvatar
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF1B1B22))
                    .clickable(enabled = hasAttachedTrack) { showAudioDetailModal = true }
                    .rotate(if (isPlaying && isActive) discRotation else 0f),
                contentAlignment = Alignment.Center
            ) {
                if (discImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = discImageUrl,
                        contentDescription = "Audio Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Lucide.Music,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // ── Bottom-Left Creator & Collapsible Caption Info ────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 76.dp, bottom = leftPanelBottomDp)
                .graphicsLayer { alpha = overlayAlpha }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val firstCollab = acceptedCollaborators.firstOrNull()
                if (firstCollab != null) {
                    com.chroma.studio.ui.components.CollabStackedAvatars(
                        primaryName = resolvedCreatorDisplayName.ifBlank { resolvedCreatorUsername },
                        primaryAvatarUrl = resolvedCreatorAvatar,
                        secondaryName = firstCollab.displayName.ifBlank { firstCollab.username },
                        secondaryAvatarUrl = firstCollab.avatarUrl,
                        cutoutRingColor = Color(0xFF141418),
                        size = 32.dp,
                        onClick = { showCollabSheet = true }
                    )
                } else {
                    IosAvatarView(
                        name = resolvedCreatorDisplayName.ifBlank { resolvedCreatorUsername },
                        avatarUrl = resolvedCreatorAvatar,
                        size = 36.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onAuthorClick() }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable {
                            if (acceptedCollaborators.isNotEmpty()) showCollabSheet = true else onAuthorClick()
                        }
                ) {
                    if (acceptedCollaborators.isNotEmpty()) {
                        com.chroma.studio.ui.components.CollabCoAuthorTitleRow(
                            primaryLabel = resolvedCreatorUsername.ifBlank { resolvedCreatorDisplayName.ifBlank { "Creator" } },
                            primaryVerified = resolvedCreatorVerified,
                            primaryVerifiedTone = resolvedCreatorVerifiedTone,
                            acceptedCollaborators = acceptedCollaborators,
                            textColor = Color.White,
                            mutedColor = Color.White.copy(alpha = 0.80f),
                            fontSize = 14.sp,
                            onPrimaryClick = onAuthorClick,
                            onCollaboratorClick = { showCollabSheet = true }
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = resolvedCreatorDisplayName.ifBlank { resolvedCreatorUsername.ifBlank { "Creator" } },
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = androidx.compose.ui.text.TextStyle(shadow = textShadow)
                            )
                            if (resolvedCreatorVerified) {
                                VerifiedBadge(
                                    size = 13.dp,
                                    tone = resolvedCreatorVerifiedTone
                                )
                            }
                        }
                        Text(
                            text = "@${resolvedCreatorUsername.ifBlank { "creator" }}",
                            color = Color.White.copy(alpha = 0.86f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = androidx.compose.ui.text.TextStyle(shadow = textShadow)
                        )
                    }
                }

                if (auth.currentUser?.uid != video.creatorId && !isFollowing) {
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A84FF))
                            .clickable {
                                if (!requireSignedIn()) return@clickable
                                val currentUid = auth.currentUser?.uid ?: return@clickable
                                com.chroma.studio.data.mutation.OptimisticFollowManager.toggleFollow(
                                    currentUserId = currentUid,
                                    targetUserId = video.creatorId,
                                    baseFollowing = false
                                )
                            }
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Follow",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isBottomExpanded) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { isBottomExpanded = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronDown,
                            contentDescription = "Collapse details",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(7.dp))

            val hasCuratedTrack = !video.musicTrackId.isNullOrBlank() ||
                !video.musicAudioUrl.isNullOrBlank() ||
                !video.musicTitle.isNullOrBlank()
            val audioLabelText = if (!video.musicTitle.isNullOrBlank()) {
                val artistLabel = video.musicArtist?.takeIf { it.isNotBlank() } ?: "Chroma Music"
                "${video.musicTitle} · $artistLabel"
            } else if (!video.remixedFromAuthorUsername.isNullOrBlank()) {
                "Original audio · @${video.remixedFromAuthorUsername}"
            } else {
                "${video.authorDisplayName.ifBlank { video.authorUsername.ifBlank { "Creator" } }} · Original audio"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = hasCuratedTrack) { showAudioDetailModal = true }
                    .padding(vertical = 2.dp, horizontal = 2.dp)
            ) {
                Icon(
                    imageVector = Lucide.Music,
                    contentDescription = "Audio",
                    tint = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = audioLabelText,
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = androidx.compose.ui.text.TextStyle(shadow = textShadow)
                )
                if (hasCuratedTrack) {
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(5.dp))

            // Visible clickable Remix Attribution Pill & View Remixes trigger (even while collapsed)
            val attributionText = com.chroma.studio.model.FlashRemixPolicy.attributionLabel(
                remixModeKey = video.remixMode,
                authorUsername = video.remixedFromAuthorUsername
            )
            if (attributionText != null || video.remixCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 5.dp)
                ) {
                    if (attributionText != null) {
                        val origPostId = video.remixedFromPostId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable(enabled = !origPostId.isNullOrBlank()) {
                                    val targetId = origPostId ?: return@clickable
                                    coroutineScope.launch {
                                        val existing = flashVm.flashFeed.value.firstOrNull { it.id == targetId }
                                            ?: com.chroma.studio.data.FlashRepository().getFlashById(targetId)
                                        if (existing != null) {
                                            onJumpToFlashVideo(existing)
                                        } else {
                                            onNavigateToPost?.invoke(targetId)
                                        }
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 3.5.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.HeartHandshake,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = attributionText,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (video.remixCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF0A84FF).copy(alpha = 0.28f))
                                .clickable { showViewRemixesSheet = true }
                                .padding(horizontal = 9.dp, vertical = 3.5.dp)
                        ) {
                            Text(
                                text = "${formatCount(video.remixCount)} remix${if (video.remixCount == 1) "" else "es"}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            val compactTitleText = video.caption
                .lineSequence()
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                ?: video.caption.trim()

            // Collapsed 1-line title / trigger vs Expanded full title, description, tags & details
            if (!isBottomExpanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isBottomExpanded = true }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = compactTitleText.ifBlank { "Tap for details & comments" },
                        color = Color.White.copy(alpha = if (compactTitleText.isBlank()) 0.80f else 0.98f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.ui.text.TextStyle(shadow = textShadow),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Lucide.ChevronUp,
                        contentDescription = "Expand details",
                        tint = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isBottomExpanded,
                enter = fadeIn(tween(200)) + expandVertically(tween(240), expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(200), shrinkTowards = Alignment.Bottom)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { isBottomExpanded = false }
                ) {
                    if (!video.templateId.isNullOrBlank()) {
                        val tplId = video.templateId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF007AFF).copy(alpha = 0.28f))
                                .border(0.75.dp, Color(0xFF60A5FA).copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                .clickable { onUseFlashTemplate?.invoke(tplId) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Layers,
                                contentDescription = null,
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Template · ${video.templateTitle?.takeIf { it.isNotBlank() } ?: "Use Template"}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (video.caption.isNotBlank()) {
                        @Suppress("DEPRECATION")
                        val captionAnnotated = remember(video.caption) {
                            androidx.compose.ui.text.buildAnnotatedString {
                                val regex = Regex("([@#][A-Za-z0-9_]+)")
                                var cursor = 0
                                for (m in regex.findAll(video.caption)) {
                                    if (m.range.first > cursor) {
                                        append(video.caption.substring(cursor, m.range.first))
                                    }
                                    val token = m.value
                                    val tagType = if (token.startsWith("#")) "HASHTAG" else "MENTION"
                                    val value = token.drop(1)
                                    pushStringAnnotation(tag = tagType, annotation = value)
                                    pushStyle(
                                        androidx.compose.ui.text.SpanStyle(
                                            color = if (tagType == "HASHTAG") Color(0xFF38BDF8) else Color(0xFF93C5FD),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    append(token)
                                    pop()
                                    pop()
                                    cursor = m.range.last + 1
                                }
                                if (cursor < video.caption.length) {
                                    append(video.caption.substring(cursor))
                                }
                            }
                        }
                        @Suppress("DEPRECATION")
                        androidx.compose.foundation.text.ClickableText(
                            text = captionAnnotated,
                            style = androidx.compose.ui.text.TextStyle(
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 13.5.sp,
                                lineHeight = 18.5.sp
                            ),
                            onClick = { offset ->
                                captionAnnotated.getStringAnnotations(start = offset, end = offset)
                                    .firstOrNull()?.let { ann ->
                                        when (ann.tag) {
                                            "HASHTAG" -> onHashtagClick?.invoke(ann.item)
                                            "MENTION" -> onMentionClick?.invoke(ann.item)
                                        }
                                    }
                            }
                        )
                    }

                    if (video.hashtags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            video.hashtags.forEach { tag ->
                                val clean = tag.removePrefix("#")
                                Text(
                                    text = "#$clean",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onHashtagClick?.invoke(clean) }
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Bottom Comment Prompt + Scrubbable Progress Rail ──────────────────
        val playbackFraction = if (videoDuration > 0L) {
            (currentPosition.toFloat() / videoDuration.toFloat()).coerceIn(0f, 1f)
        } else 0f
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
                    val scrubMs = (scrubFraction * videoDuration).toLong()
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${formatFlashTime(scrubMs)} / ${formatFlashTime(videoDuration)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isBottomExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (video.turnOffComments) Color.White.copy(alpha = 0.08f)
                                else Color.Black.copy(alpha = 0.44f)
                            )
                            .clickable(enabled = !video.turnOffComments) {
                                if (requireSignedIn()) {
                                    showComments = true
                                }
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!video.turnOffComments) {
                            IosAvatarView(
                                name = currentUserName,
                                avatarUrl = currentUserAvatar,
                                size = 24.dp,
                                modifier = Modifier.clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Lucide.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = if (video.turnOffComments) "Comments are turned off" else "Add a comment…",
                            color = Color.White.copy(alpha = if (video.turnOffComments) 0.45f else 0.72f),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (!video.turnOffComments) {
                            Icon(
                                imageVector = Lucide.MessageCircle,
                                contentDescription = "Comments",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (!isPhotoOrWorkPost) {
                // Interactive Scrubbable Progress Bar
                val barHeight by animateDpAsState(
                    targetValue = if (isScrubbing) 5.dp else 2.5.dp,
                    animationSpec = tween(140),
                    label = "scrubberHeight"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .onSizeChanged { size -> scrubberWidthPx = size.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(video.id, videoDuration) {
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
                                    val targetMs = (scrubFraction * videoDuration).toLong()
                                    player.seekTo(targetMs)
                                    currentPosition = targetMs
                                    isScrubbing = false
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                }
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
            } else {
                Spacer(Modifier.height(6.dp))
            }
        }

        // Comments Bottom Sheet
        if (showComments) {
            FlashCommentsSheet(
                video = video,
                commentVm = commentVm,
                onDismiss = { showComments = false },
                onRequireLogin = onRequireLogin,
                onCommentCountChanged = { delta ->
                    flashVm.incrementCommentCount(video.id, delta)
                },
                onReplyWithFlash = {
                    showComments = false
                    onNavigateToFlashPicker()
                }
            )
        }

        // More Options Bottom Sheet
        if (showMoreOptionsSheet) {
            FlashMoreOptionsSheet(
                video = video,
                isOwner = isOwner,
                isAcceptedCollaborator = isAcceptedCollaborator,
                isPinnedToProfile = localPinnedToProfile,
                onDismiss = { showMoreOptionsSheet = false },
                onDeleteClick = {
                    showMoreOptionsSheet = false
                    showDeleteConfirmDialog = true
                },
                onManageCollaboratorsClick = {
                    showMoreOptionsSheet = false
                    showManageCollabPicker = true
                },
                onViewInsightsClick = onViewInsights?.let { cb ->
                    {
                        showMoreOptionsSheet = false
                        cb()
                    }
                },
                onTogglePinClick = {
                    showMoreOptionsSheet = false
                    val targetPinned = !localPinnedToProfile
                    coroutineScope.launch {
                        val res = discoverRepo.setPinnedToProfile("flash_videos", video.id, targetPinned)
                        if (res.isSuccess) {
                            localPinnedToProfile = targetPinned
                            ToastManager.showToast(if (targetPinned) "Pinned to top of your Flash grid" else "Unpinned from profile")
                        } else {
                            ToastManager.showToast(res.exceptionOrNull()?.message ?: "Could not update pin state")
                        }
                    }
                },
                onStopSharingClick = {
                    showMoreOptionsSheet = false
                    showStopSharingConfirm = true
                },
                onShareClick = {
                    showMoreOptionsSheet = false
                    onShare()
                },
                onNotInterestedClick = {
                    showMoreOptionsSheet = false
                    onHideVideo()
                },
                onDownloadClick = {
                    showMoreOptionsSheet = false
                    ToastManager.showToast(if (isOwner) "Downloading video to gallery…" else "Preparing attributed video…")
                    coroutineScope.launch(Dispatchers.IO) {
                        var tempFile: java.io.File? = null
                        var outputToSave: java.io.File? = null
                        try {
                            val request = okhttp3.Request.Builder().url(video.videoUrl).build()
                            val response = okhttp3.OkHttpClient().newCall(request).execute()
                            val body = response.body
                            if (response.isSuccessful && body != null) {
                                tempFile = java.io.File(context.cacheDir, "flash_dl_${System.currentTimeMillis()}.mp4")
                                tempFile.outputStream().use { out ->
                                    body.byteStream().copyTo(out)
                                }
                                outputToSave = com.chroma.studio.utils.VideoProcessor.applyDownloadWatermarkIfNeeded(
                                    context = context,
                                    sourceFile = tempFile,
                                    creatorUsername = resolvedCreatorUsername,
                                    isOwner = isOwner
                                )
                                val savedUri = ExportHelper.saveVideoToGallery(context, outputToSave)
                                withContext(Dispatchers.Main) {
                                    if (savedUri != null) {
                                        ToastManager.showToast(if (isOwner) "Saved to gallery" else "Saved with @${resolvedCreatorUsername} attribution")
                                    } else {
                                        ToastManager.showToast("Failed to save to gallery")
                                    }
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    ToastManager.showToast("Failed to download video")
                                }
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                ToastManager.showToast("Download failed: ${e.localizedMessage}")
                            }
                        } finally {
                            if (outputToSave != null && outputToSave != tempFile) {
                                runCatching { outputToSave.delete() }
                            }
                            if (tempFile != null) {
                                runCatching { tempFile.delete() }
                            }
                        }
                    }
                }
            )
        }

        if (showDeleteConfirmDialog) {
            IosAlertDialog(
                title = "Delete Flash Video?",
                message = "Are you sure you want to permanently delete this Flash video? This action cannot be undone.",
                confirmText = "Delete",
                isDestructive = true,
                onConfirm = {
                    showDeleteConfirmDialog = false
                    flashVm.deleteFlash(video.id) { success ->
                        if (success) {
                            ToastManager.showToast("Flash video deleted")
                        } else {
                            ToastManager.showToast("Failed to delete video")
                        }
                    }
                },
                dismissText = "Cancel",
                onDismiss = { showDeleteConfirmDialog = false }
            )
        }

        if (showCollabSheet) {
            com.chroma.studio.ui.components.CollaboratorsDetailSheet(
                creatorUid = video.creatorId,
                creatorDisplayName = resolvedCreatorDisplayName.ifBlank { resolvedCreatorUsername },
                creatorUsername = resolvedCreatorUsername,
                creatorAvatarUrl = resolvedCreatorAvatar,
                creatorVerified = resolvedCreatorVerified,
                creatorVerifiedTone = resolvedCreatorVerifiedTone,
                collaborators = acceptedCollaborators,
                isCurrentUserCollaborator = isAcceptedCollaborator,
                onStopSharing = { showStopSharingConfirm = true },
                onAuthorClick = { uid ->
                    if (uid == video.creatorId) onAuthorClick()
                    else com.chroma.studio.ui.components.ToastManager.showToast("Viewing collaborator profile")
                },
                onDismiss = { showCollabSheet = false }
            )
        }

        if (showStopSharingConfirm && currentUserUid != null) {
            com.chroma.studio.ui.components.IosAlertDialog(
                title = "Stop Sharing Flash?",
                message = "This removes you as a collaborator and hides this Flash from your profile while keeping @${resolvedCreatorUsername}'s original video intact.",
                confirmText = "Stop Sharing",
                isDestructive = true,
                onConfirm = {
                    showStopSharingConfirm = false
                    coroutineScope.launch {
                        val ok = discoverRepo.leaveCollab(video.id)
                        if (ok) {
                            val nextState = com.chroma.studio.model.removeCollabParticipant(
                                participants = localCollabs,
                                pendingIds = localPendingCollabIds,
                                acceptedIds = localAcceptedCollabIds,
                                targetUid = currentUserUid
                            )
                            localCollabs = nextState.collaborators
                            localAcceptedCollabIds = nextState.collaboratorIds
                            ToastManager.showToast("Removed from your profile")
                        } else {
                            ToastManager.showToast("Could not update collaboration")
                        }
                    }
                },
                onDismiss = { showStopSharingConfirm = false }
            )
        }

        if (showManageCollabPicker && isOwner && currentUserUid != null) {
            com.chroma.studio.ui.components.CollabPickerModalSheet(
                currentUserUid = currentUserUid,
                initialSelection = localCollabs,
                repository = discoverRepo,
                onDone = { picked ->
                    showManageCollabPicker = false
                    val pickedUids = picked.map { it.uid }.toSet()
                    val existingUids = localCollabs.map { it.uid }.toSet()
                    val added = picked.filter { it.uid !in existingUids }
                    val removed = localCollabs.filter { it.uid !in pickedUids }.map { it.uid }
                    if (added.isNotEmpty() || removed.isNotEmpty()) {
                        coroutineScope.launch {
                            val ok = discoverRepo.updateCollaboratorsAsCreator(
                                postId = video.id,
                                addedCollaborators = added,
                                removedUids = removed
                            )
                            if (ok) {
                                ToastManager.showToast("Collaborators updated")
                                flashVm.loadFeed(isRefresh = true)
                            } else {
                                ToastManager.showToast("Failed to update collaborators")
                            }
                        }
                    }
                },
                onDismiss = { showManageCollabPicker = false }
            )
        }

        val hasModalAudio = !video.musicTrackId.isNullOrBlank() ||
            !video.musicAudioUrl.isNullOrBlank() ||
            !video.musicTitle.isNullOrBlank()
        if (showAudioDetailModal && hasModalAudio) {
            com.chroma.studio.ui.components.AudioDetailModal(
                trackId = video.musicTrackId,
                fallbackTitle = video.musicTitle,
                fallbackArtist = video.musicArtist,
                fallbackCoverUrl = video.musicCoverUrl,
                fallbackAudioUrl = video.musicAudioUrl,
                firstOriginalPostOverride = sourcePost,
                prioritizeFlashes = true,
                onDismiss = { showAudioDetailModal = false },
                onUseAudio = { track ->
                    showAudioDetailModal = false
                    if (requireSignedIn()) {
                        com.chroma.studio.data.PendingMusicHandoff.set(
                            com.chroma.studio.data.AttachedMusicSelection(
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
                        onNavigateToFlashPicker()
                    }
                },
                onCreatePostWithAudio = if (onCreatePostWithAudio != null) {
                    { track ->
                        showAudioDetailModal = false
                        if (requireSignedIn()) {
                            com.chroma.studio.data.PendingMusicHandoff.set(
                                com.chroma.studio.data.AttachedMusicSelection(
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
                            onCreatePostWithAudio()
                        }
                    }
                } else null,
                onFlashClick = { clickedFlash ->
                    showAudioDetailModal = false
                    onJumpToFlashVideo(clickedFlash)
                },
                onPostClick = { clickedPost ->
                    showAudioDetailModal = false
                    onNavigateToPost?.invoke(clickedPost.id)
                },
                onAuthorClick = { uid ->
                    showAudioDetailModal = false
                    if (uid == video.creatorId) onAuthorClick()
                    else onNavigateToPost?.invoke(uid)
                }
            )
        }
        if (showViewRemixesSheet) {
            com.chroma.studio.ui.components.FlashRemixesSheet(
                sourceVideo = video,
                onSelectRemix = { clickedRmx ->
                    showViewRemixesSheet = false
                    onJumpToFlashVideo(clickedRmx)
                },
                onRemixNow = if (com.chroma.studio.model.FlashRemixPolicy.canAnyRemix(video)) {
                    {
                        if (requireSignedIn()) {
                            onRemixVideo?.invoke(video)
                        }
                    }
                } else null,
                onDismiss = { showViewRemixesSheet = false }
            )
        }
    }
}

internal fun formatFlashTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "$min:${sec.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlashMoreOptionsSheet(
    video: FlashVideo,
    isOwner: Boolean,
    isAcceptedCollaborator: Boolean = false,
    isPinnedToProfile: Boolean = video.isPinnedToProfile,
    onDismiss: () -> Unit,
    onDeleteClick: () -> Unit,
    onManageCollaboratorsClick: () -> Unit = {},
    onViewInsightsClick: (() -> Unit)? = null,
    onTogglePinClick: (() -> Unit)? = null,
    onStopSharingClick: () -> Unit = {},
    onShareClick: () -> Unit,
    onNotInterestedClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    com.chroma.studio.ui.onboarding.OscellionHigTheme(darkTheme = colors.isDark) {
        val hig = com.chroma.studio.ui.onboarding.OscellionHigTheme.colors
        val sheetBg = if (hig.isDark) Color(0xFF161618) else Color(0xFFF2F2F7)
        val cardBg = if (hig.isDark) Color(0xFF232326) else Color.White
        val cancelBg = if (hig.isDark) Color(0xFF2C2C2E) else Color.White
        val indigoTint = if (hig.isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)

        val formattedDuration = remember(video.duration) {
            if (video.duration <= 0L) null else {
                val secs = (video.duration / 1000L).coerceAtLeast(1L)
                String.format("%d:%02d", secs / 60L, secs % 60L)
            }
        }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = sheetBg,
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            windowInsets = WindowInsets(0.dp)
        ) {
            com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = hig.isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Apple Grabber Capsule + Header Row
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(hig.fillPrimary)
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Flash Options",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                            color = hig.labelPrimary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        val closeInteraction = remember { MutableInteractionSource() }
                        val closePressed by closeInteraction.collectIsPressedAsState()
                        val closeScale by animateFloatAsState(
                            targetValue = if (closePressed) 0.90f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "flashOptCloseScale"
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(28.dp)
                                .scale(closeScale)
                                .clip(CircleShape)
                                .background(hig.fillTertiary)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = null,
                                    onClick = {
                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                        onDismiss()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close",
                                tint = hig.labelSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Compact Video Context Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(0.5.dp, hig.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF141418)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (video.thumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = "Flash thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Lucide.Film,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = video.caption.ifBlank { "Flash Video" },
                            color = hig.labelPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val creatorHandle = video.authorUsername.ifBlank { video.authorDisplayName.ifBlank { "creator" } }
                        val metaLine = buildString {
                            append("@$creatorHandle")
                            if (formattedDuration != null) {
                                append(" · ")
                                append(formattedDuration)
                            }
                        }
                        Text(
                            text = metaLine,
                            color = hig.labelSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(hig.accentTint)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Flash",
                            color = hig.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // 3-Up Apple Quick Action Tiles (Share / Copy Link / Save)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlashHigQuickActionTile(
                        icon = Lucide.Share2,
                        label = "Share",
                        tint = hig.accent,
                        badgeBg = hig.accentTint,
                        cardBg = cardBg,
                        borderColor = hig.borderSubtle,
                        labelColor = hig.labelPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onShareClick()
                        }
                    )
                    FlashHigQuickActionTile(
                        icon = Lucide.Link,
                        label = "Copy Link",
                        tint = indigoTint,
                        badgeBg = indigoTint.copy(alpha = if (hig.isDark) 0.22f else 0.13f),
                        cardBg = cardBg,
                        borderColor = hig.borderSubtle,
                        labelColor = hig.labelPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("Flash Video", "https://oscellion.app/flash/${video.id}")
                            clipboard.setPrimaryClip(clip)
                            ToastManager.showToast("Link copied to clipboard")
                            onDismiss()
                        }
                    )
                    FlashHigQuickActionTile(
                        icon = Lucide.Download,
                        label = "Save",
                        tint = hig.green,
                        badgeBg = hig.greenTint,
                        cardBg = cardBg,
                        borderColor = hig.borderSubtle,
                        labelColor = hig.labelPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onDownloadClick()
                        }
                    )
                }

                // Apple Inset Grouped Management / Preference Section
                if (isOwner) {
                    FlashHigGroupCard(cardBg = cardBg, borderColor = hig.borderSubtle) {
                        if (onViewInsightsClick != null) {
                            val showInsightViewCounts = remember(video.id) {
                                com.chroma.studio.data.InsightSettingsStore.load(context).showViewCountsInInsights
                            }
                            FlashHigSheetRow(
                                icon = Lucide.ChartColumn,
                                title = if (showInsightViewCounts) {
                                    "View Insights (${video.viewsCount} views)"
                                } else {
                                    "View Insights"
                                },
                                subtitle = "Watch retention, completion rate & remixes",
                                iconTint = Color(0xFF0A84FF),
                                iconBg = Color(0xFF0A84FF).copy(alpha = 0.14f),
                                titleColor = hig.labelPrimary,
                                subtitleColor = hig.labelSecondary,
                                pressOverlay = hig.fillQuaternary,
                                showChevron = true,
                                chevronColor = hig.labelTertiary,
                                onClick = {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onViewInsightsClick()
                                }
                            )
                            HorizontalDivider(color = hig.separator, thickness = 0.5.dp, modifier = Modifier.padding(start = 54.dp))
                        }
                        if (onTogglePinClick != null) {
                            FlashHigSheetRow(
                                icon = Lucide.Star,
                                title = if (isPinnedToProfile) "Unpin from Profile" else "Pin to Profile",
                                subtitle = if (isPinnedToProfile) "Return to chronological grid order" else "Keep featured at the top of your grid (max 3)",
                                iconTint = Color(0xFFFF9F0A),
                                iconBg = Color(0xFFFF9F0A).copy(alpha = 0.14f),
                                titleColor = hig.labelPrimary,
                                subtitleColor = hig.labelSecondary,
                                pressOverlay = hig.fillQuaternary,
                                showChevron = false,
                                chevronColor = hig.labelTertiary,
                                onClick = {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onTogglePinClick()
                                }
                            )
                            HorizontalDivider(color = hig.separator, thickness = 0.5.dp, modifier = Modifier.padding(start = 54.dp))
                        }
                        FlashHigSheetRow(
                            icon = Lucide.Users,
                            title = "Manage Collaborators",
                            subtitle = "Invite or edit video collaborators",
                            iconTint = hig.accent,
                            iconBg = hig.accentTint,
                            titleColor = hig.labelPrimary,
                            subtitleColor = hig.labelSecondary,
                            pressOverlay = hig.fillQuaternary,
                            showChevron = true,
                            chevronColor = hig.labelTertiary,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onManageCollaboratorsClick()
                            }
                        )
                    }

                    // Separate Destructive Group (Apple HIG)
                    FlashHigGroupCard(cardBg = cardBg, borderColor = hig.borderSubtle) {
                        FlashHigSheetRow(
                            icon = Lucide.Trash2,
                            title = "Delete Flash Video",
                            subtitle = "Permanently remove this video",
                            iconTint = hig.red,
                            iconBg = hig.redTint,
                            titleColor = hig.red,
                            subtitleColor = hig.labelSecondary,
                            pressOverlay = hig.fillQuaternary,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                onDeleteClick()
                            }
                        )
                    }
                } else {
                    FlashHigGroupCard(cardBg = cardBg, borderColor = hig.borderSubtle) {
                        FlashHigSheetRow(
                            icon = Lucide.EyeOff,
                            title = "Not Interested",
                            subtitle = "Show fewer videos like this",
                            iconTint = hig.orange,
                            iconBg = hig.orangeTint,
                            titleColor = hig.labelPrimary,
                            subtitleColor = hig.labelSecondary,
                            pressOverlay = hig.fillQuaternary,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onNotInterestedClick()
                            }
                        )
                    }

                    FlashHigGroupCard(cardBg = cardBg, borderColor = hig.borderSubtle) {
                        if (isAcceptedCollaborator) {
                            FlashHigSheetRow(
                                icon = Lucide.UserMinus,
                                title = "Stop Sharing",
                                subtitle = "Remove yourself as collaborator",
                                iconTint = hig.red,
                                iconBg = hig.redTint,
                                titleColor = hig.red,
                                subtitleColor = hig.labelSecondary,
                                pressOverlay = hig.fillQuaternary,
                                onClick = {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    onStopSharingClick()
                                }
                            )
                            HorizontalDivider(
                                color = hig.separator,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 58.dp)
                            )
                        }
                        FlashHigSheetRow(
                            icon = Lucide.Flag,
                            title = "Report Video",
                            subtitle = "Flag inappropriate or harmful content",
                            iconTint = hig.red,
                            iconBg = hig.redTint,
                            titleColor = hig.red,
                            subtitleColor = hig.labelSecondary,
                            pressOverlay = hig.fillQuaternary,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                val reporterUid = FirebaseAuth.getInstance().currentUser?.uid
                                if (!reporterUid.isNullOrBlank()) {
                                    val reportData = mapOf(
                                        "reporterId" to reporterUid,
                                        "targetId" to video.id,
                                        "targetType" to "flash_video",
                                        "targetAuthorId" to video.creatorId,
                                        "reason" to "Inappropriate content",
                                        "timestamp" to System.currentTimeMillis()
                                    )
                                    com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                        .collection("reports")
                                        .add(reportData)
                                }
                                ToastManager.showToast("Report submitted. Thank you.")
                                onDismiss()
                            }
                        )
                    }
                }

                // Detached Apple Pill Cancel Button
                val cancelInteraction = remember { MutableInteractionSource() }
                val cancelPressed by cancelInteraction.collectIsPressedAsState()
                val cancelScale by animateFloatAsState(
                    targetValue = if (cancelPressed) 0.98f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "flashCancelScale"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .scale(cancelScale)
                        .clip(CircleShape)
                        .background(cancelBg)
                        .border(0.5.dp, hig.borderSubtle, CircleShape)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            onClick = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        color = hig.accent,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashHigQuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    badgeBg: Color,
    cardBg: Color,
    borderColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "flashTileScale"
    )

    Column(
        modifier = modifier
            .height(78.dp)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(0.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.1).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FlashHigGroupCard(
    cardBg: Color,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(0.5.dp, borderColor, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun FlashHigSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color,
    iconBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    pressOverlay: Color,
    showChevron: Boolean = false,
    chevronColor: Color = Color.Unspecified,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) pressOverlay else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showChevron) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = chevronColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun ReelsActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    scale: Float = 1f,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .scale(scale),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        if (label.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = Color.Black.copy(alpha = 0.8f),
                        blurRadius = 4f
                    )
                )
            )
        }
    }
}

@Composable
private fun FlashEmptyState(
    onUpload: () -> Unit,
    onRefresh: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Lucide.Film,
            contentDescription = null,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(18.dp))
        Text("No Flash Videos Yet", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Share a short video or remix from the studio.",
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A84FF))
                    .clickable(onClick = onUpload)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Lucide.Plus, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("Create Flash", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Lucide.RefreshCw, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Refresh", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FollowingFlashEmptyState(
    onExploreForYou: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Lucide.Users,
            contentDescription = null,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(38.dp)
        )
        Spacer(Modifier.height(18.dp))
        Text("No Following Flash Yet", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Follow creators in For You to see their Flash videos here.",
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF0A84FF))
                    .clickable(onClick = onExploreForYou)
                    .padding(horizontal = 20.dp, vertical = 11.dp)
            ) {
                Text("Explore For You", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF1E1E28))
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 16.dp, vertical = 11.dp)
            ) {
                Text("Refresh", color = Color.White.copy(alpha = 0.85f), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun DraftItem(draft: FlashDraft, onResume: () -> Unit, onDelete: () -> Unit) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.cardSurfaceElevated)
            .clickable { onResume() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E7EB)),
            contentAlignment = Alignment.Center
        ) {
            if (draft.thumbnailUri.isNotBlank()) {
                AsyncImage(
                    model = draft.thumbnailUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Lucide.FileVideo, null, tint = colors.textMuted, modifier = Modifier.size(24.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                draft.mediaType.name.lowercase().replaceFirstChar { it.uppercase() },
                color = colors.textMain,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Text(
                draft.caption.ifBlank { "No caption" },
                color = colors.textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Lucide.Trash2, null, tint = Color(0xFFFF3B30), modifier = Modifier.size(20.dp))
        }
    }
    Spacer(Modifier.height(8.dp))
}

internal fun formatCount(rawCount: Int): String {
    val count = maxOf(0, rawCount)
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).trimEnd('0').trimEnd('.')
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0).trimEnd('0').trimEnd('.')
        else -> count.toString()
    }
}

@Composable
fun FlashCommentsSheet(
    video: FlashVideo,
    commentVm: com.chroma.studio.viewmodel.FlashCommentViewModel,
    onDismiss: () -> Unit,
    onCommentCountChanged: (Int) -> Unit = {},
    onReplyWithFlash: (String?) -> Unit,
    onRequireLogin: () -> Unit = {}
) {
    com.chroma.studio.ui.components.YouTubeCommentsSheet(
        targetId = video.id,
        targetCommentCount = video.commentCount,
        creatorId = video.creatorId,
        creatorUsername = video.authorUsername,
        creatorAvatarUrl = video.authorAvatarUrl,
        creatorVerified = video.authorVerified,
        creatorVerifiedTone = video.authorVerifiedTone,
        postCaption = video.caption,
        postThumbnailUrl = video.thumbnailUrl,
        turnOffComments = video.turnOffComments,
        commentVm = commentVm,
        onDismiss = onDismiss,
        onCommentCountChanged = onCommentCountChanged,
        onReplyWithFlash = onReplyWithFlash,
        onRequireLogin = onRequireLogin
    )
}

fun Modifier.flashShimmerEffect(): Modifier = composed {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -1000f,
        targetValue = 2000f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 1500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "shimmer_anim"
    )

    background(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.05f)
            ),
            start = androidx.compose.ui.geometry.Offset.Zero,
            end = androidx.compose.ui.geometry.Offset(x = translateAnim, y = translateAnim)
        )
    )
}

@Composable
private fun FlashFeedSkeleton() {
    // Flash feed is always pure black edge-to-edge
    com.chroma.studio.ui.components.OverrideSystemBars(
        lightStatusBars = false,
        lightNavigationBars = false,
        layer = com.chroma.studio.ui.components.SystemBarLayer.SCREEN
    )

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Mock Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(24.dp).clip(CircleShape).flashShimmerEffect())
            Box(Modifier.width(120.dp).height(20.dp).clip(RoundedCornerShape(4.dp)).flashShimmerEffect())
            Box(Modifier.size(24.dp).clip(CircleShape).flashShimmerEffect())
        }

        // Mock Bottom Info
        val skeletonNavBarDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 80.dp, bottom = 64.dp + skeletonNavBarDp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).flashShimmerEffect())
                Spacer(Modifier.width(10.dp))
                Box(Modifier.width(100.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).flashShimmerEffect())
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.width(220.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).flashShimmerEffect())
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(160.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).flashShimmerEffect())
        }

        // Mock Action Buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 68.dp + skeletonNavBarDp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            repeat(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(32.dp).clip(CircleShape).flashShimmerEffect())
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(24.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).flashShimmerEffect())
                }
            }
        }

        // Mock Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .align(Alignment.BottomCenter)
                .flashShimmerEffect()
        )
    }
}

/**
 * Exact Jetpack Compose reproduction of `gradient_play_pause_icons.html`:
 * - 3-stop diagonal System Blue gradient circle (`#3897F0` -> `#007AFF` -> `#0066C0`)
 * - Crisp white rounded pause bars (`x=8.15/12.9, y=7.9, w=2.95, h=8.2, rx=1.15`) or
 *   crisp white rounded play triangle path in a 24x24 viewport.
 */
@Composable
internal fun GradientFlashPlayPauseIcon(
    isPause: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val gradientBrush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF3897F0),
                0.52f to Color(0xFF007AFF),
                1.0f to Color(0xFF0066C0)
            ),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.10f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.90f)
        )

        drawCircle(
            brush = gradientBrush,
            radius = 10f * s,
            center = androidx.compose.ui.geometry.Offset(12f * s, 12f * s)
        )

        if (isPause) {
            val barCorner = androidx.compose.ui.geometry.CornerRadius(1.15f * s, 1.15f * s)
            val barSize = androidx.compose.ui.geometry.Size(2.95f * s, 8.2f * s)
            drawRoundRect(
                color = Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(8.15f * s, 7.9f * s),
                size = barSize,
                cornerRadius = barCorner
            )
            drawRoundRect(
                color = Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(12.9f * s, 7.9f * s),
                size = barSize,
                cornerRadius = barCorner
            )
        } else {
            val playPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(9.1f * s, 9.15f * s)
                quadraticBezierTo(9.1f * s, 7.8f * s, 10.28f * s, 8.48f * s)
                lineTo(15.35f * s, 11.34f * s)
                quadraticBezierTo(16.55f * s, 12f * s, 15.35f * s, 12.66f * s)
                lineTo(10.28f * s, 15.52f * s)
                quadraticBezierTo(9.1f * s, 16.2f * s, 9.1f * s, 14.85f * s)
                close()
            }
            drawPath(path = playPath, color = Color.White)
        }
    }
}
