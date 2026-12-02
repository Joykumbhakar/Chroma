@file:OptIn(

    androidx.compose.foundation.ExperimentalFoundationApi::class,

    androidx.compose.material3.ExperimentalMaterial3Api::class,

    androidx.compose.foundation.layout.ExperimentalLayoutApi::class

)



package com.chroma.studio.ui.screens



import com.chroma.studio.ui.theme.InterFontFamily

import com.chroma.studio.ui.components.LiquidGlassProgressBar

import com.chroma.studio.ui.components.AiWaveSphereIcon

import com.chroma.studio.ui.components.ApplePhotosGraphic

import com.chroma.studio.ui.components.rememberAppleGraphicAnimationState

import com.chroma.studio.ui.components.FlatDoubleTapHeartOverlay

import com.chroma.studio.ui.components.rememberDoubleTapLikeState

import com.chroma.studio.ui.components.PostMediaCarousel

import com.chroma.studio.ui.components.PostScrollDotsIndicator

import com.chroma.studio.ui.components.resolvePostMediaSlides

import com.chroma.studio.ui.components.isVideoPost

import com.chroma.studio.ui.components.extractVideoUrlFromPost

import com.chroma.studio.ui.components.VerifiedBadge

import com.chroma.studio.ui.components.ShareStoryAudienceSheet

import com.chroma.studio.ui.components.OnlyFriendsManagementSheet

import com.chroma.studio.ui.components.LiveStudioSheet

import com.composables.icons.lucide.Radio

import androidx.compose.foundation.pager.rememberPagerState

import android.content.Context

import android.content.Intent

import android.net.Uri

import androidx.activity.compose.BackHandler

import androidx.activity.compose.rememberLauncherForActivityResult

import androidx.activity.result.PickVisualMediaRequest

import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.*

import androidx.compose.animation.core.*

import androidx.compose.ui.draw.alpha

import androidx.compose.ui.draw.clipToBounds

import androidx.compose.ui.focus.FocusRequester

import androidx.compose.ui.focus.focusRequester

import androidx.compose.ui.platform.LocalSoftwareKeyboardController

import androidx.compose.foundation.text.KeyboardActions

import androidx.compose.foundation.text.KeyboardOptions

import androidx.compose.ui.text.input.ImeAction

import androidx.compose.ui.unit.DpOffset

import androidx.compose.ui.unit.Dp

import kotlinx.coroutines.delay

import androidx.compose.foundation.Image

import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.background

import androidx.compose.foundation.border

import androidx.compose.foundation.clickable

import androidx.compose.foundation.horizontalScroll

import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.gestures.detectTapGestures

import androidx.compose.foundation.interaction.MutableInteractionSource

import androidx.compose.foundation.interaction.collectIsPressedAsState

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.ui.input.nestedscroll.NestedScrollConnection

import androidx.compose.ui.input.nestedscroll.NestedScrollSource

import androidx.compose.ui.input.nestedscroll.nestedScroll

import androidx.compose.ui.unit.Velocity

import androidx.compose.ui.platform.LocalDensity

import androidx.compose.foundation.lazy.LazyRow

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.text.BasicTextField

import androidx.compose.material3.*

import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState

import androidx.compose.runtime.*

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Alignment

import androidx.compose.ui.geometry.Offset

import androidx.compose.ui.Modifier

import androidx.compose.ui.draw.clip

import androidx.compose.ui.draw.rotate

import androidx.compose.ui.draw.scale

import androidx.compose.ui.draw.shadow

import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.filled.Add

import androidx.compose.material.icons.filled.Notifications

//

import androidx.compose.material.icons.filled.Send

import androidx.compose.foundation.Canvas

import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.Path

import androidx.compose.ui.graphics.RectangleShape

import androidx.compose.ui.graphics.SolidColor

import androidx.compose.ui.graphics.StrokeCap

import androidx.compose.ui.graphics.StrokeJoin

import androidx.compose.ui.graphics.drawscope.Stroke

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.graphics.vector.ImageVector

import androidx.compose.ui.graphics.vector.path

import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.ui.layout.ContentScale

import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.platform.LocalClipboardManager

import androidx.compose.ui.res.painterResource

import androidx.compose.ui.text.AnnotatedString

import androidx.compose.ui.text.SpanStyle

import androidx.compose.ui.text.buildAnnotatedString

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.text.style.TextAlign

import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.ui.text.withStyle

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import coil.compose.AsyncImage

import coil.request.ImageRequest

import com.chroma.studio.R

import com.chroma.studio.data.DiscoverRepository

import com.chroma.studio.data.WorkRepository

import androidx.compose.ui.text.TextStyle

import androidx.compose.ui.text.font.FontFamily

import com.chroma.studio.model.UserStoryGroup

import com.chroma.studio.model.UserProfile

import com.chroma.studio.model.Story

import com.chroma.studio.model.DiscoverPost

import com.chroma.studio.model.GradientLayer

import com.chroma.studio.ui.components.*

import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.components.LucideFilled

import com.chroma.studio.ui.theme.LocalOscellionColors

import com.chroma.studio.viewmodel.DiscoverViewModel

import com.chroma.studio.viewmodel.StoryViewModel

import com.composables.icons.lucide.*

import com.composables.icons.lucide.Images

import com.composables.icons.lucide.Video

import com.composables.icons.lucide.CirclePlus

import com.composables.icons.lucide.Palette

import com.google.firebase.auth.FirebaseAuth

import com.google.firebase.firestore.FirebaseFirestore

import androidx.compose.ui.graphics.asImageBitmap

import com.chroma.studio.data.FlashUploadManager

import com.chroma.studio.data.FlashUploadTask

import com.chroma.studio.data.UploadStatus

import kotlinx.coroutines.Dispatchers

import kotlinx.coroutines.launch

import kotlinx.coroutines.tasks.await

import kotlinx.coroutines.withContext

import androidx.compose.ui.window.Dialog

import java.text.NumberFormat

import java.util.Locale

import java.util.concurrent.TimeUnit



// Fluid Cubic Bézier transitions matching creator_feed_mobile_app_ui.html

private val FluidCubicBezier = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private val PopoverBezier = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)



fun getTimeAgo(timestamp: Long): String {

    val now = System.currentTimeMillis()

    val diff = (now - timestamp).coerceAtLeast(0L)



    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)

    val hours = TimeUnit.MILLISECONDS.toHours(diff)

    val days = TimeUnit.MILLISECONDS.toDays(diff)

    val weeks = days / 7



    return when {

        minutes < 1 -> "Just now"

        minutes < 60 -> "${minutes}m ago"

        hours < 24 -> "${hours}h ago"

        days < 7 -> "${days}d ago"

        else -> "${weeks}w ago"

    }

}



object LayerCache {

    private val cache = android.util.LruCache<String, List<GradientLayer>>(100)

    fun get(url: String): List<GradientLayer>? = cache.get(url)

    fun put(url: String, layers: List<GradientLayer>) { cache.put(url, layers) }

}



/**

 * Clean Cupertino Category Tabs for Community Feed.

 * Adheres strictly to the Chroma brand identity (Text + Icon + Animated Hr Line indicator; No Pills, No Capsules).

 */

enum class CommunityFeedTab(val label: String, val icon: ImageVector, val activeIcon: ImageVector) {

    ALL("For You", Lucide.Sparkles, LucideFilled.Sparkles),

    FOLLOWING("Following", Lucide.Users, LucideFilled.Users),

    SAVED("Saved", Lucide.Bookmark, ChromaIcons.BookmarkFilled),

    FLASH("Flash Videos", Lucide.Film, ChromaIcons.FilmFilled),

    TRENDING("Trending", Lucide.Flame, ChromaIcons.FlameFilled)

}



enum class CommunitySortOrder(val label: String, val icon: ImageVector, val activeIcon: ImageVector) {

    FOR_YOU("For You", Lucide.Sparkles, LucideFilled.Sparkles),

    LATEST("Latest Drops", Lucide.Clock, ChromaIcons.ClockFilled),

    TOP_LIKED("Most Liked", Lucide.Heart, ChromaIcons.HeartFilled),

    MOST_REMIXED("Most Remixed", Lucide.Sparkles, LucideFilled.Sparkles)

}

@Composable
private fun CommunityRefreshTimestamp(
    lastRefreshedTimestamp: Long,
    isRefreshing: Boolean,
    isPulledPastThreshold: Boolean,
    pullProgress: Float
) {
    val colors = LocalOscellionColors.current
    val now = System.currentTimeMillis()
    val diffMs = (now - lastRefreshedTimestamp).coerceAtLeast(0L)
    val timeText = remember(lastRefreshedTimestamp, diffMs) {
        when {
            diffMs < 60_000L -> "Just now"
            diffMs < 3600_000L -> "${diffMs / 60_000L}m ago"
            diffMs < 86400_000L -> {
                val sdf = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                "Today at ${sdf.format(java.util.Date(lastRefreshedTimestamp))}"
            }
            else -> {
                val sdf = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault())
                sdf.format(java.util.Date(lastRefreshedTimestamp))
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = if (isRefreshing) {
                "Refreshing community feed..."
            } else if (isPulledPastThreshold) {
                "Release to refresh"
            } else {
                "Pull down to refresh"
            },
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = InterFontFamily,
            color = colors.textMain,
            letterSpacing = (-0.2).sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Last updated • $timeText",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Normal,
            fontFamily = InterFontFamily,
            color = if (colors.isDark) Color(0xFF8E8E93) else Color(0xFF636366),
            letterSpacing = (-0.1).sp
        )
    }
}

@Composable
fun DiscoverScreen(

    works: List<DiscoverPost>,

    isLoading: Boolean,

    isLoadingMore: Boolean,

    isRefreshing: Boolean,

    likedWorkIds: Set<String>,

    savedWorkIds: Set<String> = emptySet(),

    repository: WorkRepository,

    discoverViewModel: DiscoverViewModel? = null,

    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel,

    storyViewModel: StoryViewModel? = null,

    isScreenVisible: Boolean = true,

    onRefresh: () -> Unit,

    onLoadMore: () -> Unit,

    onRequireLogin: () -> Unit,

    onToggleLike: (String, String) -> Unit,

    onAuthorClick: (String, String?) -> Unit,

    onDownloadWork: (DiscoverPost) -> Unit,

    onRemixWork: (DiscoverPost) -> Unit,

    onDeleteWork: (String) -> Unit,

    onEditWork: (String, String, String) -> Unit,

    onCreatePost: () -> Unit,

    onCreateFlash: () -> Unit = onCreatePost,

    onPublishWork: () -> Unit,

    onNavigateToNotifications: () -> Unit,

    onStoryViewerChange: ((Boolean) -> Unit)? = null,

    onNavigateToCreateStory: ((android.net.Uri?) -> Unit)? = null,

    onNavigateToDrafts: () -> Unit = {},

    onFlashVideoClick: ((String) -> Unit)? = null

) {

    val colors = LocalOscellionColors.current

    val uploadTask by FlashUploadManager.currentTask.collectAsState()



    LaunchedEffect(uploadTask?.status) {

        if (uploadTask?.status == UploadStatus.SUCCESS) {

            onRefresh()

        }

    }



    var searchQuery by remember { mutableStateOf("") }

    val stories by (storyViewModel?.storyGroups ?: chatViewModel.stories).collectAsState()

    val myStories by (storyViewModel?.myStories ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()

    val likedStoryIds by (storyViewModel?.likedStoryIds ?: kotlinx.coroutines.flow.MutableStateFlow(emptySet())).collectAsState()

    val isUploadingStory by (storyViewModel?.isUploading ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsState()

    val failedStoryUpload by (storyViewModel?.failedStoryUpload ?: kotlinx.coroutines.flow.MutableStateFlow(null)).collectAsState()

    val trendingWorks by (discoverViewModel?.trendingWorks ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()

    val trendingConfig by (discoverViewModel?.trendingConfig ?: kotlinx.coroutines.flow.MutableStateFlow(com.chroma.studio.model.TrendingConfig())).collectAsState()

    val context = LocalContext.current



    var showStoryViewer by remember { mutableStateOf(false) }

    var showStoryCreationSheet by remember { mutableStateOf(false) }

    var showStoryGalleryPicker by remember { mutableStateOf(false) }

    var showStoryCamera by remember { mutableStateOf(false) }

    var editingStoryImageUri by remember { mutableStateOf<Uri?>(null) }

    var pendingUploadStoryUri by remember { mutableStateOf<Uri?>(null) }

    var showShareStoryAudienceSheet by remember { mutableStateOf(false) }

    var showOnlyFriendsManagementSheet by remember { mutableStateOf(false) }

    var showLiveStudioSheet by remember { mutableStateOf(false) }



    val shouldHideBottomNav = showStoryViewer || showStoryCreationSheet || showStoryGalleryPicker ||

        showStoryCamera || (editingStoryImageUri != null) || showShareStoryAudienceSheet || showOnlyFriendsManagementSheet

    LaunchedEffect(shouldHideBottomNav) {

        onStoryViewerChange?.invoke(shouldHideBottomNav)

    }



    var storyViewerInitialIndex by remember { mutableIntStateOf(0) }

    val currentUserId = remember { FirebaseAuth.getInstance().currentUser?.uid ?: "" }

    var myProfile by remember { mutableStateOf<com.chroma.studio.model.UserProfile?>(null) }

    LaunchedEffect(currentUserId) {

        if (currentUserId.isNotBlank()) {

            val repo = DiscoverRepository()

            myProfile = repo.getUserProfile(currentUserId)

        }

    }



    var hasPendingNewDrops by remember { mutableStateOf(false) }

    val refreshProgressAnim = remember { Animatable(0f) }

    val coroutineScope = rememberCoroutineScope()

    var toastMessage by remember { mutableStateOf<String?>(null) }



    var isSearchExpanded by remember { mutableStateOf(false) }

    var showCreateMenu by remember { mutableStateOf(false) }

    var hasUnreadNotifications by remember { mutableStateOf(false) }

    DisposableEffect(currentUserId) {
        if (currentUserId.isBlank()) {
            hasUnreadNotifications = false
            return@DisposableEffect onDispose {}
        }
        val registration = FirebaseFirestore.getInstance()
            .collection("users")
            .document(currentUserId)
            .collection("notifications")
            .whereEqualTo("isRead", false)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    hasUnreadNotifications = !snapshot.isEmpty
                }
            }
        onDispose {
            registration.remove()
        }
    }

    val listState = rememberLazyListState()



    val density = LocalDensity.current

    val collapseProgress = 0f



    // Global feed audio mute state (synced across all feed videos and photo music posts)

    var isFeedMuted by rememberSaveable { mutableStateOf(false) }



    // Instagram-style active viewport video detection

    val activePlayingPostId by remember {

        derivedStateOf {

            val layoutInfo = listState.layoutInfo

            val visibleItems = layoutInfo.visibleItemsInfo

            if (visibleItems.isEmpty()) return@derivedStateOf null



            val viewportStart = layoutInfo.viewportStartOffset

            val viewportEnd = layoutInfo.viewportEndOffset

            val viewportHeight = viewportEnd - viewportStart

            val viewportCenter = viewportStart + viewportHeight / 2



            var bestPostId: String? = null

            var minCenterDistance = Int.MAX_VALUE



            for (item in visibleItems) {

                val key = item.key as? String ?: continue

                if (

                    key == "stories" ||

                    key == "community_upload_progress_banner" ||

                    key == "active_feed_filter_badge" ||

                    key == "trending_spotlight_reel" ||

                    key.startsWith("category_")

                ) {

                    continue

                }



                val itemTop = item.offset

                val itemBottom = item.offset + item.size

                val visibleTop = maxOf(itemTop, viewportStart)

                val visibleBottom = minOf(itemBottom, viewportEnd)

                val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)



                val visibleFraction = if (item.size > 0) visibleHeight.toFloat() / item.size.toFloat() else 0f

                if (visibleFraction < 0.35f && visibleHeight < 300) {

                    continue

                }



                val itemCenter = itemTop + item.size / 2

                val distance = kotlin.math.abs(itemCenter - viewportCenter)



                if (distance < minCenterDistance) {

                    minCenterDistance = distance

                    bestPostId = key

                }

            }



            bestPostId

        }

    }

    // Record scrolled-past / actively viewed posts silently so next refresh promotes unseen content
    LaunchedEffect(activePlayingPostId) {
        val postId = activePlayingPostId ?: return@LaunchedEffect
        kotlinx.coroutines.delay(650L)
        discoverViewModel?.markPostSeen(postId)
    }

    fun showToast(msg: String) {

        coroutineScope.launch {

            toastMessage = msg

            kotlinx.coroutines.delay(2400)

            if (toastMessage == msg) {

                toastMessage = null

            }

        }

    }



    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val prefs = remember(context) {
        context.getSharedPreferences("chroma_community_prefs", Context.MODE_PRIVATE)
    }
    var lastRefreshedTimestamp by remember {
        mutableLongStateOf(
            discoverViewModel?.lastRefreshedTime?.value
                ?: prefs.getLong("community_last_refresh_time", System.currentTimeMillis())
        )
    }

    // Material3 Pull-to-Refresh state driving custom One UI stretch header
    val pullToRefreshState = rememberPullToRefreshState(positionalThreshold = 72.dp)
    var hasHapticTriggeredForCurrentPull by remember { mutableStateOf(false) }

    // Slide-in from top animation state after refresh completes
    val slideInOffsetAnim = remember { Animatable(0f) }
    val slideInAlphaAnim = remember { Animatable(1f) }
    var wasRefreshing by remember { mutableStateOf(false) }
    var refreshInitiatedByUser by remember { mutableStateOf(false) }

    fun triggerFeedRefresh() {
        if (isRefreshing) return
        showCreateMenu = false
        hasHapticTriggeredForCurrentPull = false
        hasPendingNewDrops = false
        refreshInitiatedByUser = true
        onRefresh()
        storyViewModel?.loadStories()
        storyViewModel?.loadMyStories()
        coroutineScope.launch {
            refreshProgressAnim.snapTo(0f)
            refreshProgressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
            refreshProgressAnim.snapTo(0f)
        }
    }

    LaunchedEffect(pullToRefreshState.progress) {
        if (pullToRefreshState.progress >= 1f && !hasHapticTriggeredForCurrentPull && !isRefreshing) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            hasHapticTriggeredForCurrentPull = true
        } else if (pullToRefreshState.progress < 0.85f) {
            hasHapticTriggeredForCurrentPull = false
        }
    }

    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(Unit) {
            triggerFeedRefresh()
        }
    }

    LaunchedEffect(isRefreshing) {
        if (wasRefreshing && !isRefreshing) {
            pullToRefreshState.endRefresh()
            val now = System.currentTimeMillis()
            lastRefreshedTimestamp = now
            prefs.edit().putLong("community_last_refresh_time", now).apply()
            hasHapticTriggeredForCurrentPull = false

            if (refreshInitiatedByUser) {
                refreshInitiatedByUser = false
                if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                    listState.animateScrollToItem(0)
                }
                com.chroma.studio.chat.sound.SoundManager.playRefresh(context)
                showToast("Feed refreshed • Fresh picks loaded")
            }

            slideInOffsetAnim.snapTo(-90f)
            slideInAlphaAnim.snapTo(0.25f)
            coroutineScope.launch {
                slideInAlphaAnim.animateTo(1f, tween(durationMillis = 320, easing = LinearOutSlowInEasing))
            }
            coroutineScope.launch {
                slideInOffsetAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
        wasRefreshing = isRefreshing
    }



    val followingUserIds by (discoverViewModel?.followingUserIds ?: com.chroma.studio.data.mutation.OptimisticFollowManager.followingUserIds).collectAsState()
    val feedRefreshSeed by (discoverViewModel?.feedRefreshSeed ?: kotlinx.coroutines.flow.MutableStateFlow(0L)).collectAsState()
    val seenPostIdsSnapshot by (discoverViewModel?.seenPostIdsSnapshot ?: kotlinx.coroutines.flow.MutableStateFlow(emptySet())).collectAsState()

    var selectedFeedTab by remember { mutableStateOf(CommunityFeedTab.ALL) }

    var selectedSortOrder by remember { mutableStateOf(CommunitySortOrder.FOR_YOU) }

    var showCommunityGuidelines by remember { mutableStateOf(false) }



    // Trending Masterworks respects Admin Trending Curation (curated_first / curated_only, trendingOrder, trendingExcluded)
    val qualifyingMasterworks = remember(trendingWorks, works, trendingConfig) {
        val pool = (trendingWorks + works)
            .distinctBy { it.id }
            .filter { !it.isArchived && !it.isTakedown && !it.trendingExcluded }
            .filter { trendingConfig.mode != "curated_only" || it.isTrending }

        pool.sortedWith(
            compareByDescending<DiscoverPost> { it.isTrending }
                .thenBy { if (it.isTrending) (it.trendingOrder ?: 9999) else Int.MAX_VALUE }
                .thenByDescending { it.likesCount + it.effectiveCommentsCount * 2 + it.remixCount * 3 }
        )
    }

    val spotlightMasterworks = remember(qualifyingMasterworks, trendingConfig) {
        qualifyingMasterworks.take(trendingConfig.maxSpotlight.coerceIn(3, 20))
    }



    val preferredTags = remember(works, likedWorkIds, savedWorkIds) {
        com.chroma.studio.data.CommunityFeedRanker.extractPreferredTags(
            works = works,
            likedWorkIds = likedWorkIds,
            savedWorkIds = savedWorkIds
        )
    }

    val filteredWorks = remember(works, searchQuery, selectedFeedTab, selectedSortOrder, qualifyingMasterworks, followingUserIds, savedWorkIds, preferredTags, seenPostIdsSnapshot, feedRefreshSeed, currentUserId) {

        val baseList = when (selectedFeedTab) {

            CommunityFeedTab.ALL -> works.filter { !it.isArchived && !it.isTakedown }

            CommunityFeedTab.TRENDING -> qualifyingMasterworks

            CommunityFeedTab.FLASH -> works.filter { !it.isArchived && !it.isTakedown && (isVideoPost(it) || it.postType == "video" || it.aspectRatio.trim() == "9:16") }

            CommunityFeedTab.FOLLOWING -> works.filter { !it.isArchived && !it.isTakedown && followingUserIds.contains(it.creatorId) }

            CommunityFeedTab.SAVED -> works.filter { !it.isArchived && !it.isTakedown && savedWorkIds.contains(it.id) }

        }



        val searchFiltered = if (searchQuery.isBlank()) {

            baseList

        } else {

            val cleanQ = searchQuery.trim().removePrefix("#").removePrefix("@")

            baseList.filter {

                it.title.contains(cleanQ, ignoreCase = true) ||

                it.description.contains(cleanQ, ignoreCase = true) ||

                it.authorUsername.contains(cleanQ, ignoreCase = true) ||

                it.authorDisplayName.contains(cleanQ, ignoreCase = true) ||

                it.tags.any { tag -> tag.contains(cleanQ, ignoreCase = true) }

            }

        }



        when (selectedSortOrder) {

            CommunitySortOrder.FOR_YOU -> {
                if (selectedFeedTab == CommunityFeedTab.TRENDING) {
                    // Preserve Trending rank order (#1..#N pinned first, then top engagement)
                    searchFiltered
                } else {
                    com.chroma.studio.data.CommunityFeedRanker.rank(
                        candidates = searchFiltered,
                        signals = com.chroma.studio.data.FeedRankingSignals(
                            followingUserIds = followingUserIds,
                            preferredTags = preferredTags,
                            seenPostIds = seenPostIdsSnapshot,
                            currentUserId = currentUserId,
                            refreshSeed = feedRefreshSeed
                        )
                    )
                }
            }

            CommunitySortOrder.LATEST -> {
                if (selectedFeedTab == CommunityFeedTab.TRENDING) {
                    // Preserve Trending rank order (#1..#N pinned first, then top engagement)
                    searchFiltered
                } else {
                    searchFiltered.sortedByDescending { it.timestamp }
                }
            }

            CommunitySortOrder.TOP_LIKED -> searchFiltered.sortedByDescending { it.likesCount }

            CommunitySortOrder.MOST_REMIXED -> searchFiltered.sortedByDescending { it.remixCount }

        }

    }



    val shouldLoadMore by remember {

        derivedStateOf {

            val totalItems = listState.layoutInfo.totalItemsCount

            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0

            totalItems > 0 && lastVisible >= totalItems - 2

        }

    }



    LaunchedEffect(shouldLoadMore) {

        if (shouldLoadMore && !isLoading && !isLoadingMore) {

            onLoadMore()

        }

    }



    Box(

        modifier = Modifier

            .fillMaxSize()

            .background(if (colors.isDark) Color(0xFF000000) else Color.White)

    ) {

        BackHandler(enabled = isSearchExpanded) {

            isSearchExpanded = false

            searchQuery = ""

        }

        BackHandler(enabled = showCreateMenu) {

            showCreateMenu = false

        }

        BackHandler(enabled = showStoryCamera) {

            showStoryCamera = false

        }

        BackHandler(enabled = editingStoryImageUri != null) {

            editingStoryImageUri = null

        }

        BackHandler(enabled = showStoryGalleryPicker) {

            showStoryGalleryPicker = false

        }

        BackHandler(enabled = showStoryCreationSheet) {

            showStoryCreationSheet = false

        }

        BackHandler(enabled = showStoryViewer) {

            showStoryViewer = false

        }

        BackHandler(enabled = showLiveStudioSheet) {

            showLiveStudioSheet = false

        }







        val headerSubtitle = remember(selectedFeedTab, filteredWorks.size) {

            when (selectedFeedTab) {

                CommunityFeedTab.ALL -> "${filteredWorks.size} creations • For You"

                CommunityFeedTab.FOLLOWING -> "From creators you follow"

                CommunityFeedTab.SAVED -> "${filteredWorks.size} saved creations"

                CommunityFeedTab.FLASH -> "Vertical motion drops"

                CommunityFeedTab.TRENDING -> "Top community masterworks"

            }

        }



        val isFeedRefreshing = isRefreshing || refreshProgressAnim.value > 0f



        Column(

            modifier = Modifier

                .fillMaxSize()

                .background(if (colors.isDark) Color(0xFF000000) else Color.White)

        ) {

            // Top App Bar: "Community" Title, [+], [Notifications], [Refresh], [Search]

            CreatorFeedHeader(

                title = "Community",

                subtitle = headerSubtitle,

                collapseProgress = collapseProgress,

                selectedFeedTab = selectedFeedTab,

                selectedSortOrder = selectedSortOrder,

                savedCount = savedWorkIds.size,

                onSelectFeedTab = { tab ->
                    val alreadyOnForYou = selectedFeedTab == CommunityFeedTab.ALL && tab == CommunityFeedTab.ALL
                    selectedFeedTab = tab
                    if (alreadyOnForYou) {
                        discoverViewModel?.rerollForYouFeed()
                        showToast("Refreshed For You picks")
                    }
                    coroutineScope.launch { listState.animateScrollToItem(0) }
                },

                onSelectSortOrder = { sort ->

                    selectedSortOrder = sort

                    coroutineScope.launch { listState.animateScrollToItem(0) }

                },

                isSearchExpanded = isSearchExpanded,

                searchQuery = searchQuery,

                isPlusMenuOpen = showCreateMenu,

                hasUnreadNotifications = hasUnreadNotifications,

                isRefreshing = isFeedRefreshing,

                hasPendingNewDrops = hasPendingNewDrops,

                refreshProgress = refreshProgressAnim.value,

                onTogglePlusMenu = { showCreateMenu = !showCreateMenu },

                onToggleNotificationDrawer = {

                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                        onRequireLogin()

                    } else {

                        showCreateMenu = false

                        hasUnreadNotifications = false

                        onNavigateToNotifications()

                    }

                },

                onRefreshFeed = { triggerFeedRefresh() },

                onExpandSearch = { isSearchExpanded = true },

                onCollapseSearch = {

                    isSearchExpanded = false

                    searchQuery = ""

                },

                onSearchQueryChange = { searchQuery = it },

                createMenuContent = {

                    PlusCreatePopoverMenu(

                        expanded = showCreateMenu,

                        onDismissRequest = { showCreateMenu = false },

                        onSelectOption = { optionTitle ->

                            showCreateMenu = false

                            if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                onRequireLogin()

                            } else {

                                when (optionTitle) {

                                    "Post", "Create new Post" -> onCreatePost()

                                    "Flash", "Create new Flash(Video)" -> onCreateFlash()

                                    "Story", "Add New Story" -> {

                                        showStoryGalleryPicker = true

                                    }

                                    "Work", "Create or post work" -> onPublishWork()

                                    "Live Studio" -> showLiveStudioSheet = true

                                }

                            }

                        }

                    )

                }

            )



            // Pull to Refresh / Top Stretch Area + Feed Column
            val effectivePullFraction = if (isRefreshing || pullToRefreshState.isRefreshing) {
                maxOf(pullToRefreshState.progress, 1f)
            } else {
                pullToRefreshState.progress.coerceIn(0f, 1.45f)
            }
            val animatedPullFraction by animateFloatAsState(
                targetValue = effectivePullFraction,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh
                ),
                label = "pullStretch"
            )
            val stretchHeightDp = (72.dp * animatedPullFraction).coerceAtLeast(0.dp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .nestedScroll(pullToRefreshState.nestedScrollConnection)
            ) {
                if (stretchHeightDp > 6.dp) {
                    val pullProgress = effectivePullFraction.coerceIn(0f, 1f)
                    val isPulledPast = effectivePullFraction >= 1f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(stretchHeightDp)
                            .align(Alignment.TopCenter),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .graphicsLayer {
                                    alpha = (pullProgress / 0.35f).coerceIn(0f, 1f)
                                    val s = 0.85f + (0.15f * pullProgress)
                                    scaleX = s
                                    scaleY = s
                                }
                        ) {
                            OscellionLoadingSpinner(
                                color = Color(0xFF0381FE),
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        if (!isRefreshing) {
                                            rotationZ = pullProgress * 360f
                                        }
                                    }
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            CommunityRefreshTimestamp(
                                lastRefreshedTimestamp = lastRefreshedTimestamp,
                                isRefreshing = isRefreshing,
                                isPulledPastThreshold = isPulledPast,
                                pullProgress = pullProgress
                            )
                        }
                    }
                }

            LazyColumn(

                state = listState,

                contentPadding = PaddingValues(top = 2.dp, bottom = 110.dp),

                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = with(density) { stretchHeightDp.toPx() }
                    }

            ) {

                // Unified Stories Section

                item(key = "stories") {

                    CommunityStoriesCard(

                        stories = if (isLoading) emptyList() else stories,

                        isLoading = isLoading,

                        hasMyStory = if (isLoading) false else myStories.isNotEmpty(),

                        myStoryAvatarUrl = if (isLoading) "" else (myProfile?.avatarUrl ?: ""),

                        myStoryGender = if (isLoading) null else myProfile?.gender,

                        myStoriesList = if (isLoading) emptyList() else myStories,
                        isMyStoryVerified = (myProfile?.verified == true || myProfile?.isPro == true),
                        isUploading = isUploadingStory,

                        isUploadFailed = failedStoryUpload != null,

                        onRetryUpload = {
                            storyViewModel?.retryFailedUpload(context)
                        },

                        onMyStoryClick = {

                            if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                onRequireLogin()

                            } else if (myStories.isNotEmpty()) {

                                storyViewerInitialIndex = -1

                                showStoryViewer = true

                            } else {

                                showStoryCreationSheet = true

                            }

                        },

                        onAddStoryClick = {

                            if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                onRequireLogin()

                            } else {

                                showStoryCreationSheet = true

                            }

                        },

                        onStoryClick = { groupIndex ->

                            if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                onRequireLogin()

                            } else {

                                storyViewerInitialIndex = groupIndex

                                showStoryViewer = true

                            }

                        }

                    )

                }





                // ── INSTAGRAM-STYLE FLASH VIDEO / POST UPLOAD PROGRESS BANNER ──

                if (uploadTask != null && uploadTask?.status != UploadStatus.IDLE) {

                    item(key = "community_upload_progress_banner") {

                        CommunityUploadProgressBanner(

                            task = uploadTask!!,

                            onRetry = { FlashUploadManager.retry() },

                            onViewDrafts = { onNavigateToDrafts() },

                            onDismiss = { FlashUploadManager.dismiss() }

                        )

                        HorizontalDivider(

                            color = colors.glassBorder,

                            thickness = 0.5.dp,

                            modifier = Modifier.padding(vertical = 2.dp)

                        )

                    }

                }



                // ── TRENDING MASTERWORKS SPOTLIGHT REEL ──

                if (!isLoading &&

                    selectedFeedTab == CommunityFeedTab.ALL &&

                    spotlightMasterworks.isNotEmpty() &&

                    searchQuery.isBlank()

                ) {

                    item(key = "trending_spotlight_reel") {

                        Box(

                            modifier = Modifier

                                .fillMaxWidth()

                                .graphicsLayer {

                                    translationY = slideInOffsetAnim.value

                                    alpha = slideInAlphaAnim.value

                                }

                        ) {

                            CommunityTrendingSpotlightReel(

                                trendingWorks = spotlightMasterworks,

                                repository = repository,

                                onWorkClick = { work ->

                                    if (isVideoPost(work)) {

                                        onFlashVideoClick?.invoke(work.id)

                                    } else {

                                        onAuthorClick(work.creatorId, work.id)

                                    }

                                }

                            )

                        }

                    }

                }



                // Feed Posts / Skeletons

                if (isLoading) {

                    items(

                        count = 4,

                        key = { "skeleton_post_$it" }

                    ) {

                        SkeletonPost()

                    }

                } else if (filteredWorks.isEmpty()) {

                    item(key = "empty_state") {

                        CommunityInteractiveEmptyState(

                            selectedTab = selectedFeedTab,

                            searchQuery = searchQuery,

                            onCreatePostClick = {

                            if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                onRequireLogin()

                            } else {

                                onCreatePost()

                            }

                        },

                            onRefreshClick = { triggerFeedRefresh() },

                            onTopicClick = { topic ->

                                searchQuery = topic

                                isSearchExpanded = true

                            }

                        )

                    }

                } else {

                        items(

                            items = filteredWorks,

                            key = { it.id },

                            contentType = { work -> if (isVideoPost(work)) "video_feed_item" else "post_feed_item" }

                        ) { work ->

                            Box(

                                modifier = Modifier

                                    .fillMaxWidth()

                                    .graphicsLayer {

                                        translationY = slideInOffsetAnim.value

                                        alpha = slideInAlphaAnim.value

                                    }

                            ) {

                                val isFollowing = followingUserIds.contains(work.creatorId) || com.chroma.studio.data.mutation.FollowingLocalStorageManager.isFollowing(work.creatorId)

                                FeedPostCard(

                                work = work,

                                isLiked = likedWorkIds.contains(work.id),

                                isSaved = savedWorkIds.contains(work.id),

                                isFollowingCreator = isFollowing,

                                isInViewport = isScreenVisible && !showStoryViewer && !isSearchExpanded && !showCreateMenu && (activePlayingPostId == work.id),

                                isFeedMuted = isFeedMuted,

                                onToggleFeedMute = { isFeedMuted = !isFeedMuted },

                                onToggleFollowCreator = {

                                    val uid = FirebaseAuth.getInstance().currentUser?.uid

                                    if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.toggleFollow(work.creatorId, uid)

                                    }

                                },

                                onShowGuidelines = { showCommunityGuidelines = true },

                                onShowToast = { showToast(it) },

                                repository = repository,

                                onRequireLogin = onRequireLogin,

                                onAuthorClick = { authorId -> onAuthorClick(authorId, null) },

                                onLikeClick = {

                                    val authUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid

                                    if (!authUserId.isNullOrBlank() && !com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onToggleLike(work.id, authUserId)

                                    } else {

                                        onRequireLogin()

                                    }

                                },

                                onForceLike = {

                                    val authUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid

                                    if (!authUserId.isNullOrBlank() && !com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        discoverViewModel?.toggleLike(work.id, authUserId, forceLike = true)

                                    } else {

                                        onRequireLogin()

                                    }

                                },

                                onDownloadClick = {

                                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.trackDownload(work.id)

                                        onDownloadWork(work)

                                    }

                                },

                                onRemixWork = {

                                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.trackRemix(work.id)

                                        onRemixWork(work)

                                    }

                                },

                                onRemixClick = {

                                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.trackRemix(work.id)

                                        onRemixWork(work)

                                    }

                                },

                                onDeleteWork = { onDeleteWork(work.id) },

                                onArchiveWork = { workId -> discoverViewModel?.archiveWork(workId) },

                                onEditWork = { workId, title, desc -> onEditWork(workId, title, desc) },

                                onNavigateToOriginal = { authorId, postId -> onAuthorClick(authorId, postId) },

                                onReportClick = { workId ->

                                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.reportWork(workId, "Flagged from feed options")

                                    }

                                },

                                onMentionClick = { mention ->

                                    searchQuery = mention.removePrefix("@")

                                    isSearchExpanded = true

                                },

                                onTagClick = { tag ->

                                    searchQuery = tag

                                    isSearchExpanded = true

                                },

                                onShareClick = {

                                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.trackShare(work.id)

                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {

                                            type = "text/plain"

                                            putExtra(Intent.EXTRA_TEXT, "Check out '${work.title}' by @${work.authorUsername} on Oscellion: https://oscellion.vercel.app/post/${work.id}")

                                        }

                                        context.startActivity(Intent.createChooser(shareIntent, "Share Post"))

                                    }

                                },

                                onSaveClick = {

                                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                        onRequireLogin()

                                    } else {

                                        discoverViewModel?.toggleSave(work.id)

                                    }

                                },

                                onFlashVideoClick = onFlashVideoClick,

                                onUseAudioClick = { onCreateFlash() },

                                onUpdateVisibility = { hideLikes, hideShares, hideRemixes, hideDownloads, hideSaves ->

                                    discoverViewModel?.updateCounterVisibility(

                                        postId = work.id,

                                        hideLikesCount = hideLikes,

                                        hideSharesCount = hideShares,

                                        hideRemixesCount = hideRemixes,

                                        hideDownloadsCount = hideDownloads,

                                        hideSavesCount = hideSaves

                                    )

                                }

                            )

                            }

                        }



                        // End Point Stretch Loader / All Caught Up indicator

                        if (isLoadingMore) {

                            item(key = "end_stretch_loader") {

                                SkeletonPost()

                            }

                        } else {

                            item(key = "end_of_feed") {

                                EndOfFeedIndicator()

                            }

                        }

                    }

                }

            }

            }



        // Story Viewer Overlay

        if (showStoryViewer && (stories.isNotEmpty() || myStories.isNotEmpty()) && storyViewModel != null) {

            StoryViewerScreen(

                storyGroups = stories,

                initialGroupIndex = storyViewerInitialIndex,

                currentUserId = currentUserId,

                storyViewModel = storyViewModel,

                likedStoryIds = likedStoryIds,

                myStories = myStories,

                currentUserProfile = myProfile,

                onClose = { showStoryViewer = false },

                onAuthorClick = { userId ->

                    onAuthorClick(userId, null)

                    showStoryViewer = false

                },

                onReplySend = { authorId, text, storyId, thumbUrl ->

                    if (authorId.isNotBlank() && authorId != currentUserId) {

                        val roomId = if (currentUserId < authorId) "${currentUserId}_${authorId}" else "${authorId}_${currentUserId}"

                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {

                            com.chroma.studio.data.ChatRepository.getInstance().sendMessage(

                                roomId = roomId,

                                text = text,

                                storyId = storyId,

                                storyThumbnailUrl = thumbUrl

                            )

                        }

                    }

                }

            )

        }



        // Story Creation Options Bottom Sheet

        if (showLiveStudioSheet) {

            LiveStudioSheet(

                onDismiss = { showLiveStudioSheet = false },

                onRequireLogin = onRequireLogin

            )

        }

        if (showStoryCreationSheet) {

            StoryCreationBottomSheet(

                onDismissRequest = { showStoryCreationSheet = false },

                onChooseFromGallery = {

                    showStoryCreationSheet = false

                    showStoryGalleryPicker = true

                },

                onTextStory = {

                    showStoryCreationSheet = false

                    onNavigateToCreateStory?.invoke(null)

                }

            )

        }



        // Unified In-App Oscellion Gallery for Stories

        if (showStoryGalleryPicker) {

            com.chroma.studio.chat.ui.components.CustomGalleryPickerModal(

                title = "Choose Story Photo",

                maxSelection = 1,

                allowedMediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,

                showCaptionInput = false,

                showAlbumsTab = true,

                lockMediaFilter = true,

                singleTapImmediate = true,

                onDismiss = { showStoryGalleryPicker = false },

                onLaunchCamera = {

                    showStoryGalleryPicker = false

                    showStoryCamera = true

                },

                onRequestMediaPermission = {},

                onSendMedia = { uris, _ ->

                    showStoryGalleryPicker = false

                    val pickedUri = uris.firstOrNull()

                    if (pickedUri != null) {

                        onNavigateToCreateStory?.invoke(pickedUri)

                    }

                }

            )

        }



        // Professional In-App Camera for Stories

        if (showStoryCamera) {

            com.chroma.studio.chat.ui.components.IosCameraScreen(

                onDismiss = { showStoryCamera = false },

                onPhotoCaptured = { uri, _ ->

                    showStoryCamera = false

                    onNavigateToCreateStory?.invoke(uri)

                },

                onVideoCaptured = { uri, _ ->

                    showStoryCamera = false

                    pendingUploadStoryUri = uri

                    showShareStoryAudienceSheet = true

                }

            )

        }



        // Instagram-style Audience Selector for Story

        if (showShareStoryAudienceSheet && pendingUploadStoryUri != null) {

            val onlyFriends by (storyViewModel?.onlyFriendsIds ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()

            ShareStoryAudienceSheet(

                onDismissRequest = {

                    showShareStoryAudienceSheet = false

                },

                onSharePublic = {

                    showShareStoryAudienceSheet = false

                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet

                    pendingUploadStoryUri = null

                    editingStoryImageUri = null

                    storyViewModel?.uploadStory(context, uri, audienceType = "public")

                    com.chroma.studio.ui.components.ToastManager.showToast("Sharing your story... 🌟")

                },

                onShareOnlyFriends = {

                    showShareStoryAudienceSheet = false

                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet

                    pendingUploadStoryUri = null

                    editingStoryImageUri = null

                    storyViewModel?.uploadStory(context, uri, audienceType = "only_friends", customAudienceIds = onlyFriends)

                    com.chroma.studio.ui.components.ToastManager.showToast("Shared with Only Friend! ⭐")

                },

                onSharePublicWithHighlight = { saveAsHighlight, highlightTitle ->

                    showShareStoryAudienceSheet = false

                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet

                    pendingUploadStoryUri = null

                    editingStoryImageUri = null

                    storyViewModel?.uploadStory(

                        context = context,

                        uri = uri,

                        audienceType = "public",

                        isHighlight = saveAsHighlight,

                        highlightTitle = highlightTitle

                    )

                    if (saveAsHighlight) {

                        com.chroma.studio.ui.components.ToastManager.showToast("Story saved as Highlight! Lives forever ✨")

                    } else {

                        com.chroma.studio.ui.components.ToastManager.showToast("Sharing your story... 🌟")

                    }

                },

                onShareOnlyFriendsWithHighlight = { saveAsHighlight, highlightTitle ->

                    showShareStoryAudienceSheet = false

                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet

                    pendingUploadStoryUri = null

                    editingStoryImageUri = null

                    storyViewModel?.uploadStory(

                        context = context,

                        uri = uri,

                        audienceType = "only_friends",

                        customAudienceIds = onlyFriends,

                        isHighlight = saveAsHighlight,

                        highlightTitle = highlightTitle

                    )

                    if (saveAsHighlight) {

                        com.chroma.studio.ui.components.ToastManager.showToast("Shared & saved to Highlights! ⭐✨")

                    } else {

                        com.chroma.studio.ui.components.ToastManager.showToast("Shared with Only Friend! ⭐")

                    }

                },

                onEditOnlyFriends = {

                    showOnlyFriendsManagementSheet = true

                },

                onlyFriendsCount = onlyFriends.size

            )

        }



        // Only Friend List Management Sheet

        if (showOnlyFriendsManagementSheet && storyViewModel != null) {

            OnlyFriendsManagementSheet(

                storyViewModel = storyViewModel,

                onDismissRequest = { showOnlyFriendsManagementSheet = false }

            )

        }



        // Community Standards & Guidelines Bottom Sheet

        if (showCommunityGuidelines) {

            CommunityGuidelinesSheet(

                onDismiss = { showCommunityGuidelines = false }

            )

        }



        // RECTANGULAR TOAST NOTIFICATION (No capsule, no glow)

        AnimatedVisibility(

            visible = toastMessage != null,

            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),

            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 2 }),

            modifier = Modifier

                .align(Alignment.BottomCenter)

                .fillMaxWidth()

                .padding(16.dp)

        ) {

            Row(

                modifier = Modifier

                    .fillMaxWidth()

                    .background(if (colors.isDark) Color(0xFF1E293B) else Color(0xFF0F172A), RectangleShape)

                    .padding(horizontal = 14.dp, vertical = 10.dp),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.SpaceBetween

            ) {

                Text(

                    text = toastMessage.orEmpty(),

                    color = Color.White,

                    fontSize = 12.sp,

                    fontWeight = FontWeight.Medium

                )

                Icon(

                    imageVector = Lucide.Check,

                    contentDescription = null,

                    tint = Color(0xFF60A5FA),

                    modifier = Modifier.size(16.dp)

                )

            }

        }

    }

}



@Composable

fun TrendingCard(

    work: DiscoverPost,

    rankIndex: Int = 0,

    repository: WorkRepository,

    onClick: () -> Unit = {}

) {

    val colors = LocalOscellionColors.current

    var layers by remember(work.jsonUrl) { mutableStateOf<List<GradientLayer>?>(LayerCache.get(work.jsonUrl)) }

    val cachedAuthor = postAuthorProfileCache[work.creatorId]
    val authorAvatar = cachedAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: work.authorAvatarUrl
    val authorUsername = cachedAuthor?.username?.takeIf { it.isNotBlank() } ?: work.authorUsername.ifBlank { "creator" }
    val authorDisplayName = cachedAuthor?.displayName?.takeIf { it.isNotBlank() } ?: work.authorDisplayName.ifBlank { authorUsername }
    val authorVerified = cachedAuthor?.verified ?: work.authorVerified



    LaunchedEffect(work.jsonUrl) {

        if (layers == null && work.jsonUrl.isNotBlank()) {

            layers = withContext(Dispatchers.IO) {

                val parsed = repository.deserializeLayers(work.jsonUrl)

                LayerCache.put(work.jsonUrl, parsed)

                parsed

            }

        }

    }



    val cardShape = RoundedCornerShape(14.dp)



    Box(

        modifier = Modifier

            .width(96.dp)

            .height(138.dp)

            .clip(cardShape)

            .background(if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7))

            .border(

                width = 0.5.dp,

                color = if (colors.isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f),

                shape = cardShape

            )

            .clickable { onClick() }

    ) {

        val isVideo = isVideoPost(work)



        if (isVideo) {

            val thumb = work.thumbnailUrl?.takeIf { it.isNotBlank() } ?: work.imageUrl

            if (!thumb.isNullOrBlank()) {

                AsyncImage(

                    model = ImageRequest.Builder(LocalContext.current).data(thumb).crossfade(true).build(),

                    contentDescription = work.title,

                    modifier = Modifier.fillMaxSize(),

                    contentScale = ContentScale.Crop

                )

            }

        } else if (work.postType == "image" && work.imageUrl != null) {

            AsyncImage(

                model = ImageRequest.Builder(LocalContext.current).data(work.imageUrl).crossfade(true).build(),

                contentDescription = work.title,

                modifier = Modifier.fillMaxSize(),

                contentScale = ContentScale.Crop

            )

        } else if (layers != null && layers!!.isNotEmpty()) {

            CanvasPreview(

                layers = layers!!,

                shape = "full",

                borderColor = Color.Transparent,

                isStatic = true,

                timeMillisOverride = 5000L,

                modifier = Modifier.fillMaxSize()

            )

        } else if (!work.imageUrl.isNullOrBlank()) {

            AsyncImage(

                model = ImageRequest.Builder(LocalContext.current).data(work.imageUrl).crossfade(true).build(),

                contentDescription = work.title,

                modifier = Modifier.fillMaxSize(),

                contentScale = ContentScale.Crop

            )

        }



        // Top specular hairline highlight

        Box(

            modifier = Modifier

                .align(Alignment.TopCenter)

                .fillMaxWidth()

                .height(0.75.dp)

                .background(

                    Brush.horizontalGradient(

                        listOf(

                            Color.Transparent,

                            Color.White.copy(alpha = 0.45f),

                            Color.Transparent

                        )

                    )

                )

        )



        // Top Rank Badge

        Row(

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(2.5.dp),

            modifier = Modifier

                .align(Alignment.TopStart)

                .padding(5.5.dp)

                .clip(RoundedCornerShape(5.dp))

                .background(Color.Black.copy(alpha = 0.55f))

                .padding(horizontal = 4.5.dp, vertical = 2.dp)

        ) {

            Icon(

                imageVector = Lucide.Flame,

                contentDescription = null,

                tint = Color(0xFFFF9500),

                modifier = Modifier.size(9.dp)

            )

            Text(

                text = "#${rankIndex + 1}",

                fontSize = 8.5.sp,

                fontWeight = FontWeight.Bold,

                color = Color.White

            )

        }



        if (isVideo) {

            Box(

                modifier = Modifier

                    .align(Alignment.TopEnd)

                    .padding(5.5.dp)

                    .size(16.dp)

                    .clip(CircleShape)

                    .background(Color.Black.copy(alpha = 0.55f)),

                contentAlignment = Alignment.Center

            ) {

                Icon(

                    imageVector = Lucide.Play,

                    contentDescription = "Video",

                    tint = Color.White,

                    modifier = Modifier.size(8.dp)

                )

            }

        }



        // Bottom Scrim & Compact Metrics

        Box(

            modifier = Modifier

                .fillMaxWidth()

                .fillMaxHeight(0.62f)

                .align(Alignment.BottomCenter)

                .background(

                    Brush.verticalGradient(

                        colors = listOf(

                            Color.Transparent,

                            Color.Black.copy(alpha = 0.45f),

                            Color.Black.copy(alpha = 0.88f)

                        )

                    )

                )

        )



        Column(

            modifier = Modifier

                .align(Alignment.BottomStart)

                .padding(horizontal = 6.dp, vertical = 5.dp),

            verticalArrangement = Arrangement.spacedBy(2.dp)

        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IosAvatarView(
                    name = authorDisplayName,
                    avatarUrl = authorAvatar,
                    size = 15.dp
                )
                Text(
                    text = "@$authorUsername",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (authorVerified) {
                    ScallopedVerifiedBadge(
                        size = 9.5.dp,
                        tone = work.authorVerifiedTone
                    )
                }
            }

            Text(

                text = work.title.ifEmpty { "Masterwork" },

                color = Color.White,

                fontSize = 9.5.sp,

                lineHeight = 11.sp,

                fontWeight = FontWeight.SemiBold,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )



            Row(

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(6.dp)

            ) {

                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(2.dp)

                ) {

                    Icon(

                        imageVector = ChromaIcons.HeartFilled,

                        contentDescription = null,

                        tint = Color(0xFFFF2D55),

                        modifier = Modifier.size(9.dp)

                    )

                    Text(

                        text = "${work.likesCount}",

                        color = Color.White,

                        fontSize = 8.5.sp,

                        fontWeight = FontWeight.Bold

                    )

                }



                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(2.dp)

                ) {

                    Icon(

                        imageVector = Lucide.MessageCircle,

                        contentDescription = null,

                        tint = Color(0xFF38BDF8),

                        modifier = Modifier.size(9.dp)

                    )

                    Text(

                        text = "${work.effectiveCommentsCount}",

                        color = Color.White.copy(alpha = 0.95f),

                        fontSize = 8.5.sp,

                        fontWeight = FontWeight.Bold

                    )

                }

            }

        }

    }

}



/**

 * Clean Cupertino Category Tabs for Community Feed.

 * Features an animated Hr Line underline indicator beneath the selected category tab,

 * and a subtle full-width HorizontalDivider. Strictly free of pills or capsule shapes.

 */

@Composable

fun CommunityFeedTabBar(

    selectedTab: CommunityFeedTab,

    selectedSort: CommunitySortOrder,

    savedCount: Int,

    trendingCount: Int,

    onSelectTab: (CommunityFeedTab) -> Unit,

    onSelectSort: (CommunitySortOrder) -> Unit

) {

    val colors = LocalOscellionColors.current

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    var showSortMenu by remember { mutableStateOf(false) }



    val tabs = remember {

        listOf(

            CommunityFeedTab.ALL to "For You",

            CommunityFeedTab.TRENDING to "Trending",

            CommunityFeedTab.FLASH to "Flash",

            CommunityFeedTab.FOLLOWING to "Following",

            CommunityFeedTab.SAVED to "Saved"

        )

    }



    val isDark = colors.isDark

    val barBg = if (isDark) Color(0xFF000000) else Color.White

    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)

    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val activeBlue = Color(0xFF0381FE)



    Column(

        modifier = Modifier

            .fillMaxWidth()

            .background(barBg)

    ) {

        Row(

            modifier = Modifier

                .fillMaxWidth()

                .height(44.dp)

                .padding(horizontal = 4.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            // Scrollable Category Tabs

            Row(

                modifier = Modifier

                    .weight(1f)

                    .horizontalScroll(rememberScrollState())

                    .padding(horizontal = 10.dp),

                horizontalArrangement = Arrangement.spacedBy(18.dp),

                verticalAlignment = Alignment.CenterVertically

            ) {

                tabs.forEach { (tab, label) ->

                    val isSelected = selectedTab == tab

                    val tabColor = if (isSelected) activeBlue else textMuted



                    Column(

                        horizontalAlignment = Alignment.CenterHorizontally,

                        modifier = Modifier

                            .clip(RoundedCornerShape(8.dp))

                            .clickable(

                                interactionSource = remember { MutableInteractionSource() },

                                indication = null

                            ) {

                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)

                                com.chroma.studio.chat.sound.SoundManager.playReaction()

                                onSelectTab(tab)

                            }

                            .padding(vertical = 4.dp, horizontal = 2.dp)

                    ) {

                        Row(

                            verticalAlignment = Alignment.CenterVertically,

                            horizontalArrangement = Arrangement.spacedBy(5.dp)

                        ) {

                            Icon(

                                imageVector = tab.icon,

                                contentDescription = label,

                                tint = tabColor,

                                modifier = Modifier.size(14.dp)

                            )

                            Text(

                                text = label,

                                color = if (isSelected) textPrimary else textMuted,

                                fontSize = 13.sp,

                                lineHeight = 15.sp,

                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium

                            )

                            if (tab == CommunityFeedTab.SAVED && savedCount > 0) {

                                Text(

                                    text = "($savedCount)",

                                    color = activeBlue,

                                    fontSize = 11.sp,

                                    fontWeight = FontWeight.Bold

                                )

                            }

                        }



                        Spacer(Modifier.height(4.dp))



                        val indicatorWidth by animateDpAsState(

                            targetValue = if (isSelected) 26.dp else 0.dp,

                            animationSpec = spring(

                                dampingRatio = Spring.DampingRatioMediumBouncy,

                                stiffness = Spring.StiffnessMediumLow

                            ),

                            label = "tabIndicatorWidth"

                        )

                        Box(

                            modifier = Modifier

                                .width(indicatorWidth)

                                .height(2.5.dp)

                                .clip(RoundedCornerShape(2.dp))

                                .background(if (isSelected) activeBlue else Color.Transparent)

                        )

                    }

                }

            }



            // Hairline separator between tabs and sort button

            Box(

                modifier = Modifier

                    .height(20.dp)

                    .width(0.5.dp)

                    .background(colors.glassBorder)

            )



            // Quick Sort Dropdown Action

            Box(

                modifier = Modifier.padding(start = 4.dp, end = 8.dp)

            ) {

                Row(

                    modifier = Modifier

                        .clip(RoundedCornerShape(8.dp))

                        .clickable(

                            interactionSource = remember { MutableInteractionSource() },

                            indication = null

                        ) {

                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)

                            showSortMenu = true

                        }

                        .padding(horizontal = 6.dp, vertical = 6.dp),

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(4.dp)

                ) {

                    Icon(

                        imageVector = Lucide.ArrowUpDown,

                        contentDescription = "Sort Feed",

                        tint = if (selectedSort != CommunitySortOrder.FOR_YOU) activeBlue else textMuted,

                        modifier = Modifier.size(13.dp)

                    )

                    Text(

                        text = when (selectedSort) {

                            CommunitySortOrder.FOR_YOU -> "For You"

                            CommunitySortOrder.LATEST -> "Latest"

                            CommunitySortOrder.TOP_LIKED -> "Liked"

                            CommunitySortOrder.MOST_REMIXED -> "Remixed"

                        },

                        fontSize = 11.5.sp,

                        lineHeight = 14.sp,

                        fontWeight = FontWeight.SemiBold,

                        color = if (selectedSort != CommunitySortOrder.FOR_YOU) activeBlue else textMuted

                    )

                }



                DropdownMenu(

                    expanded = showSortMenu,

                    onDismissRequest = { showSortMenu = false },

                    modifier = Modifier

                        .shadow(16.dp, RoundedCornerShape(14.dp), ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.08f))

                        .clip(RoundedCornerShape(14.dp))

                        .background(if (isDark) Color(0xFF1C1C1E) else Color.White)

                ) {

                    CommunitySortOrder.values().forEach { sort ->

                        val isSortSelected = selectedSort == sort

                        DropdownMenuItem(

                            text = {

                                Text(

                                    sort.label,

                                    fontSize = 13.sp,

                                    fontWeight = if (isSortSelected) FontWeight.Bold else FontWeight.Normal,

                                    color = if (isSortSelected) activeBlue else textPrimary

                                )

                            },

                            leadingIcon = {

                                Icon(

                                    imageVector = if (isSortSelected) sort.activeIcon else sort.icon,

                                    contentDescription = sort.label,

                                    tint = if (isSortSelected) activeBlue else textMuted,

                                    modifier = Modifier.size(16.dp)

                                )

                            },

                            trailingIcon = if (isSortSelected) {

                                {

                                    Icon(

                                        imageVector = Lucide.Check,

                                        contentDescription = "Selected",

                                        tint = activeBlue,

                                        modifier = Modifier.size(16.dp)

                                    )

                                }

                            } else null,

                            onClick = {

                                onSelectSort(sort)

                                showSortMenu = false

                            }

                        )

                    }

                }

            }

        }



        HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

    }

}



/**

 * Trending Masterworks Spotlight Showcase Reel.

 */

@Composable

fun CommunityTrendingSpotlightReel(

    trendingWorks: List<DiscoverPost>,

    repository: WorkRepository,

    onWorkClick: (DiscoverPost) -> Unit

) {

    val colors = LocalOscellionColors.current

    if (trendingWorks.isEmpty()) return



    Column(

        modifier = Modifier

            .fillMaxWidth()

            .background(if (colors.isDark) Color(0xFF141416) else Color.White)

            .padding(top = 6.dp, bottom = 4.dp)

    ) {

        Row(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 14.dp, vertical = 2.dp),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.SpaceBetween

        ) {

            Row(

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(5.dp)

            ) {

                Box(

                    modifier = Modifier

                        .size(18.dp)

                        .clip(RoundedCornerShape(5.dp))

                        .background(Color(0xFFFF9500).copy(alpha = 0.15f)),

                    contentAlignment = Alignment.Center

                ) {

                    Icon(

                        imageVector = Lucide.Flame,

                        contentDescription = null,

                        tint = Color(0xFFFF9500),

                        modifier = Modifier.size(11.dp)

                    )

                }

                Text(

                    text = "TRENDING",

                    fontSize = 11.sp,

                    lineHeight = 13.sp,

                    fontWeight = FontWeight.Bold,

                    color = colors.textMain,

                    letterSpacing = 0.5.sp

                )

            }



            Text(

                text = "${trendingWorks.size} ${if (trendingWorks.size == 1) "drop" else "drops"}",

                fontSize = 10.5.sp,

                lineHeight = 12.sp,

                fontWeight = FontWeight.SemiBold,

                color = colors.textMuted

            )

        }



        Spacer(Modifier.height(5.dp))



        LazyRow(

            contentPadding = PaddingValues(horizontal = 14.dp),

            horizontalArrangement = Arrangement.spacedBy(7.dp)

        ) {

            itemsIndexed(trendingWorks, key = { _, work -> "trend_${work.id}" }) { index, work ->

                TrendingCard(

                    work = work,

                    rankIndex = index,

                    repository = repository,

                    onClick = { onWorkClick(work) }

                )

            }

        }



        Spacer(Modifier.height(6.dp))

        HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

    }

}



@Composable

fun CommunityGuidelinesSheet(

    onDismiss: () -> Unit

) {

    val colors = LocalOscellionColors.current

    ModalBottomSheet(

        onDismissRequest = onDismiss,

        containerColor = colors.bg.copy(alpha = 0.98f),

        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),

        dragHandle = {

            Box(

                modifier = Modifier

                    .padding(vertical = 12.dp)

                    .width(38.dp)

                    .height(4.dp)

                    .clip(RoundedCornerShape(2.dp))

                    .background(Color.Gray.copy(alpha = 0.4f))

            )

        },

        windowInsets = WindowInsets(0.dp)

    ) {

        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 20.dp)

                .navigationBarsPadding()

                .padding(bottom = 20.dp)

        ) {

            Row(

                modifier = Modifier.fillMaxWidth(),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.SpaceBetween

            ) {

                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(10.dp)

                ) {

                    Box(

                        modifier = Modifier

                            .size(36.dp)

                            .clip(RoundedCornerShape(10.dp))

                            .background(Color(0xFF0381FE).copy(alpha = 0.12f)),

                        contentAlignment = Alignment.Center

                    ) {

                        Icon(

                            imageVector = Lucide.ShieldCheck,

                            contentDescription = null,

                            tint = Color(0xFF0381FE),

                            modifier = Modifier.size(20.dp)

                        )

                    }

                    Column {

                        Text(

                            text = "COMMUNITY STANDARDS",

                            fontSize = 11.sp,

                            fontWeight = FontWeight.Bold,

                            color = Color(0xFF0381FE),

                            letterSpacing = 0.5.sp

                        )

                        Text(

                            text = "Chroma Studio Creator Code",

                            fontSize = 15.sp,

                            fontWeight = FontWeight.Bold,

                            color = colors.textMain

                        )

                    }

                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {

                    Icon(Lucide.X, contentDescription = "Close", tint = colors.textMuted, modifier = Modifier.size(18.dp))

                }

            }



            Spacer(Modifier.height(14.dp))

            HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

            Spacer(Modifier.height(14.dp))



            val guidelines = listOf(

                Triple(

                    Lucide.Sparkles,

                    "Creative Attribution",

                    "Remixed works preserve automated lineage back to original shaders."

                ),

                Triple(

                    Lucide.Shield,

                    "Visual Safety",

                    "Real-time safety compliance across all video and art drops."

                ),

                Triple(

                    Lucide.Palette,

                    "Shader & Asset Rights",

                    "Creators retain ownership of color schemes and motion parameters."

                ),

                Triple(

                    Lucide.HeartHandshake,

                    "Constructive Community",

                    "Built on mutual respect for visual directors and artists."

                )

            )



            guidelines.forEachIndexed { index, (icon, title, desc) ->

                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(vertical = 7.dp),

                    horizontalArrangement = Arrangement.spacedBy(10.dp),

                    verticalAlignment = Alignment.Top

                ) {

                    Icon(

                        imageVector = icon,

                        contentDescription = null,

                        tint = Color(0xFF0381FE),

                        modifier = Modifier.size(16.dp).padding(top = 1.dp)

                    )

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = title,

                            fontSize = 13.sp,

                            lineHeight = 15.sp,

                            fontWeight = FontWeight.Bold,

                            color = colors.textMain

                        )

                        Spacer(Modifier.height(1.dp))

                        Text(

                            text = desc,

                            fontSize = 11.5.sp,

                            color = colors.textMuted,

                            lineHeight = 14.sp

                        )

                    }

                }

                if (index < guidelines.size - 1) {

                    HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))

                }

            }



            Spacer(Modifier.height(12.dp))

            HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

            Spacer(Modifier.height(12.dp))



            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .height(46.dp)

                    .clip(RoundedCornerShape(12.dp))

                    .background(Color(0xFF0381FE))

                    .clickable { onDismiss() },

                contentAlignment = Alignment.Center

            ) {

                Text(

                    text = "I Agree to Community Standards",

                    color = Color.White,

                    fontWeight = FontWeight.Bold,

                    fontSize = 13.5.sp

                )

            }

        }

    }

}



object LucideComposeIcons {

    val MoreHorizontal: ImageVector by lazy {

        ImageVector.Builder("MoreHorizontal", 20.dp, 20.dp, 24f, 24f).apply {

            listOf(5f, 12f, 19f).forEach { cx ->

                path(fill = SolidColor(Color(0xFF334155))) {

                    moveTo(cx, 10.2f)

                    arcTo(1.8f, 1.8f, 0f, true, true, cx, 13.8f)

                    arcTo(1.8f, 1.8f, 0f, true, true, cx, 10.2f)

                    close()

                }

            }

        }.build()

    }



    val Download: ImageVector by lazy {

        ImageVector.Builder("Download", 20.dp, 20.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(21f, 15f)

                verticalLineTo(19f)

                arcTo(2f, 2f, 0f, false, true, 19f, 21f)

                horizontalLineTo(5f)

                arcTo(2f, 2f, 0f, false, true, 3f, 19f)

                verticalLineTo(15f)

                moveTo(7f, 10f)

                lineTo(12f, 15f)

                lineTo(17f, 10f)

                moveTo(12f, 15f)

                verticalLineTo(3f)

            }

        }.build()

    }



    fun bookmark(isSaved: Boolean, savedColor: Color = Color(0xFF0381FE), outlineColor: Color = Color(0xFF334155)): ImageVector {

        return if (isSaved) {

            ImageVector.Builder("BookmarkFilled", 20.dp, 20.dp, 24f, 24f).apply {

                path(fill = SolidColor(savedColor)) {

                    moveTo(5.0f, 5.5f)

                    arcTo(2.5f, 2.5f, 0f, false, true, 7.5f, 3.0f)

                    horizontalLineTo(16.5f)

                    arcTo(2.5f, 2.5f, 0f, false, true, 19.0f, 5.5f)

                    verticalLineTo(19.55f)

                    curveTo(19.0f, 20.85f, 17.75f, 21.45f, 16.7f, 20.85f)

                    lineTo(13.35f, 18.25f)

                    quadTo(12.0f, 17.2f, 10.65f, 18.25f)

                    lineTo(7.3f, 20.85f)

                    curveTo(6.25f, 21.45f, 5.0f, 20.85f, 5.0f, 19.55f)

                    close()

                }

            }.build()

        } else {

            ImageVector.Builder("BookmarkOutline", 20.dp, 20.dp, 24f, 24f).apply {

                path(

                    fill = null,

                    stroke = SolidColor(outlineColor),

                    strokeLineWidth = 2f,

                    strokeLineCap = StrokeCap.Round,

                    strokeLineJoin = StrokeJoin.Round

                ) {

                    moveTo(19f, 21f)

                    lineTo(12f, 16f)

                    lineTo(5f, 21f)

                    verticalLineTo(5f)

                    arcTo(2f, 2f, 0f, false, true, 7f, 3f)

                    horizontalLineTo(17f)

                    arcTo(2f, 2f, 0f, false, true, 19f, 5f)

                    close()

                }

            }.build()

        }

    }



    val LayoutGrid: ImageVector by lazy {

        ImageVector.Builder("LayoutGrid", 16.dp, 16.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(3f, 3f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(3f); close()

                moveTo(14f, 3f); horizontalLineTo(21f); verticalLineTo(10f); horizontalLineTo(14f); close()

                moveTo(14f, 14f); horizontalLineTo(21f); verticalLineTo(21f); horizontalLineTo(14f); close()

                moveTo(3f, 14f); horizontalLineTo(10f); verticalLineTo(21f); horizontalLineTo(3f); close()

            }

        }.build()

    }



    val VideoClapper: ImageVector by lazy {

        ImageVector.Builder("VideoClapper", 16.dp, 16.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()

                moveTo(4f, 9f); horizontalLineTo(20f)

                moveTo(9f, 4f); lineTo(7f, 9f)

                moveTo(15f, 4f); lineTo(13f, 9f)

            }

        }.build()

    }



    val Briefcase: ImageVector by lazy {

        ImageVector.Builder("Briefcase", 16.dp, 16.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(3f, 7f); horizontalLineTo(21f); verticalLineTo(20f); horizontalLineTo(3f); close()

                moveTo(8f, 7f); verticalLineTo(4f); horizontalLineTo(16f); verticalLineTo(7f)

            }

        }.build()

    }



    val TrendingUp: ImageVector by lazy {

        ImageVector.Builder("TrendingUp", 14.dp, 14.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFFD97706)),

                strokeLineWidth = 2.2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(22f, 7f)

                lineTo(13.5f, 15.5f)

                lineTo(8.5f, 10.5f)

                lineTo(2f, 17f)

                moveTo(16f, 7f)

                horizontalLineTo(22f)

                verticalLineTo(13f)

            }

        }.build()

    }



    val MessageCircle: ImageVector by lazy {

        ImageVector.Builder("MessageCircle", 16.dp, 16.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(21f, 11.5f)

                arcTo(8.38f, 8.38f, 0f, false, true, 12.5f, 20f)

                lineTo(3f, 21f)

                lineTo(4f, 11.5f)

                arcTo(8.5f, 8.5f, 0f, true, true, 21f, 11.5f)

                close()

            }

        }.build()

    }



    val UserPlus: ImageVector by lazy {

        ImageVector.Builder("UserPlus", 16.dp, 16.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(16f, 21f); verticalLineTo(19f)

                arcTo(4f, 4f, 0f, false, false, 12f, 15f)

                horizontalLineTo(5f)

                arcTo(4f, 4f, 0f, false, false, 1f, 19f)

                verticalLineTo(21f)

                moveTo(8.5f, 3f)

                arcTo(4f, 4f, 0f, true, true, 8.5f, 11f)

                arcTo(4f, 4f, 0f, true, true, 8.5f, 3f)

                moveTo(20f, 8f); verticalLineTo(14f)

                moveTo(23f, 11f); horizontalLineTo(17f)

            }

        }.build()

    }



    val RefreshCw: ImageVector by lazy {

        ImageVector.Builder("RefreshCw", 20.dp, 20.dp, 24f, 24f).apply {

            path(

                stroke = SolidColor(Color(0xFF334155)),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(21f, 2f); verticalLineTo(8f); horizontalLineTo(15f)

                moveTo(3f, 12f)

                arcTo(9f, 9f, 0f, false, true, 18.36f, 5.64f)

                lineTo(21f, 8f)

                moveTo(3f, 22f); verticalLineTo(16f); horizontalLineTo(9f)

                moveTo(21f, 12f)

                arcTo(9f, 9f, 0f, false, true, 5.64f, 18.36f)

                lineTo(3f, 16f)

            }

        }.build()

    }

}



@Composable

fun EndOfFeedIndicator(modifier: Modifier = Modifier) {

    val colors = LocalOscellionColors.current

    Box(

        modifier = modifier

            .fillMaxWidth()

            .padding(vertical = 20.dp, horizontal = 16.dp),

        contentAlignment = Alignment.Center

    ) {

        Row(

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(8.dp)

        ) {

            Canvas(modifier = Modifier.size(16.dp)) {

                val scale = size.minDimension / 24f

                val strokePx = 1.8f * scale



                drawCircle(

                    color = Color(0xFF0381FE),

                    radius = 9f * scale,

                    center = Offset(12f * scale, 12f * scale),

                    style = Stroke(width = strokePx)

                )



                val wavePath = Path().apply {

                    moveTo(4.5f * scale, 12f * scale)

                    cubicTo(7f * scale, 9f * scale, 9.5f * scale, 15f * scale, 12f * scale, 12f * scale)

                    cubicTo(14.5f * scale, 9f * scale, 17f * scale, 15f * scale, 19.5f * scale, 12f * scale)

                }

                drawPath(

                    path = wavePath,

                    color = Color(0xFF0381FE),

                    style = Stroke(width = strokePx, cap = StrokeCap.Round)

                )

            }

            Text(

                text = "You're all caught up",

                fontSize = 12.sp,

                fontWeight = FontWeight.Medium,

                color = colors.textMuted

            )

        }

    }

}



data class CreatorProfileInfo(

    val id: String = "",

    val name: String,

    val username: String,

    val verified: Boolean,

    val avatarColor: Color = Color(0xFF0F172A),

    val avatarUrl: String? = null,

    val initials: String,

    val roleTitle: String,

    val bio: String,

    val followers: String,

    val following: String,

    val totalRemixes: Int,

    val isFollowing: Boolean = false

)



@Composable

private fun CommunityHeadingDropdownRow(

    icon: ImageVector,

    label: String,

    badgeText: String? = null,

    isSelected: Boolean,

    onClick: () -> Unit

) {

    val colors = LocalOscellionColors.current

    val isDark = colors.isDark

    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)

    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val activeBlue = Color(0xFF0381FE)



    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable(onClick = onClick)

            .padding(horizontal = 16.dp, vertical = 8.5.dp),

        verticalAlignment = Alignment.CenterVertically,

        horizontalArrangement = Arrangement.SpaceBetween

    ) {

        Row(

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(12.dp)

        ) {

            Icon(

                imageVector = icon,

                contentDescription = label,

                tint = if (isSelected) activeBlue else textMuted,

                modifier = Modifier.size(17.dp)

            )

            Text(

                text = label,

                color = if (isSelected) activeBlue else textPrimary,

                fontSize = 13.5.sp,

                lineHeight = 16.sp,

                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium

            )

            if (!badgeText.isNullOrEmpty()) {

                Text(

                    text = badgeText,

                    color = activeBlue,

                    fontSize = 11.sp,

                    fontWeight = FontWeight.Bold

                )

            }

        }



        if (isSelected) {

            Icon(

                imageVector = Lucide.Check,

                contentDescription = "Selected",

                tint = activeBlue,

                modifier = Modifier.size(16.dp)

            )

        }

    }

}



@Composable

fun CreatorFeedHeader(

    title: String = "Community",

    subtitle: String = "Fresh creations & stories",

    collapseProgress: Float = 0f,

    selectedFeedTab: CommunityFeedTab = CommunityFeedTab.ALL,

    selectedSortOrder: CommunitySortOrder = CommunitySortOrder.FOR_YOU,

    savedCount: Int = 0,

    onSelectFeedTab: (CommunityFeedTab) -> Unit = {},

    onSelectSortOrder: (CommunitySortOrder) -> Unit = {},

    isSearchExpanded: Boolean,

    searchQuery: String,

    isPlusMenuOpen: Boolean,

    hasUnreadNotifications: Boolean,

    isRefreshing: Boolean = false,

    hasPendingNewDrops: Boolean = false,

    refreshProgress: Float = 0f,

    onTogglePlusMenu: () -> Unit,

    onToggleNotificationDrawer: () -> Unit,

    onRefreshFeed: () -> Unit = {},

    onExpandSearch: () -> Unit,

    onCollapseSearch: () -> Unit,

    onSearchQueryChange: (String) -> Unit,

    createMenuContent: @Composable () -> Unit

) {

    val colors = LocalOscellionColors.current



    val plusRotation by animateFloatAsState(

        targetValue = if (isPlusMenuOpen) 45f else 0f,

        animationSpec = tween(300, easing = FluidCubicBezier),

        label = "plusRotation"

    )



    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")

    val spinningRotation by infiniteTransition.animateFloat(

        initialValue = 0f,

        targetValue = 360f,

        animationSpec = infiniteRepeatable(

            animation = tween(650, easing = LinearEasing),

            repeatMode = RepeatMode.Restart

        ),

        label = "spinningRotation"

    )

    val idleRotation by animateFloatAsState(

        targetValue = 0f,

        animationSpec = tween(300, easing = FluidCubicBezier),

        label = "idleRotation"

    )

    val refreshRotation = if (isRefreshing) spinningRotation else idleRotation



    val headerItemsOffset by animateDpAsState(

        targetValue = if (isSearchExpanded) (-40).dp else 0.dp,

        animationSpec = tween(380, easing = FluidCubicBezier),

        label = "headerItemsOffset"

    )

    val headerItemsAlpha by animateFloatAsState(

        targetValue = if (isSearchExpanded) 0f else 1f,

        animationSpec = tween(240, easing = LinearEasing),

        label = "headerItemsAlpha"

    )



    val density = LocalDensity.current

    val isDark = colors.isDark

    val headerBgColor = colors.bg

    val textPrimary = colors.textMain

    val textMuted = colors.textMuted



    Column(

        modifier = Modifier

            .fillMaxWidth()

            .background(headerBgColor)

            .statusBarsPadding()

    ) {

        // Compact, Tightened Top Action Bar (54dp height)

        BoxWithConstraints(

            modifier = Modifier

                .fillMaxWidth()

                .height(54.dp)

                .padding(horizontal = 14.dp),

            contentAlignment = Alignment.CenterStart

        ) {

            val maxHeaderWidth = maxWidth



            var showFeedMenu by remember { mutableStateOf(false) }

            val chevronRotation by animateFloatAsState(

                targetValue = if (showFeedMenu) 180f else 0f,

                animationSpec = tween(250, easing = FluidCubicBezier),

                label = "chevronRotation"

            )

            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current



            LaunchedEffect(isSearchExpanded) {

                if (isSearchExpanded) {

                    showFeedMenu = false

                }

            }



            // Brand Title & Feed/Sort Switcher: "Community ▾" (Apple-inspired interactive heading)

            val activeBlue = colors.primary

            Box(

                modifier = Modifier

                    .align(Alignment.CenterStart)

                    .widthIn(max = (maxHeaderWidth - 156.dp).coerceAtLeast(100.dp))

                    .offset(x = headerItemsOffset)

                    .alpha(headerItemsAlpha)

            ) {

                Row(

                    modifier = Modifier

                        .clip(RoundedCornerShape(8.dp))

                        .clickable(

                            interactionSource = remember { MutableInteractionSource() },

                            indication = null

                        ) {

                            if (!isSearchExpanded) {

                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)

                                showFeedMenu = !showFeedMenu

                            }

                        }

                        .padding(vertical = 4.dp, horizontal = 2.dp),

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(4.dp)

                ) {

                    Column(verticalArrangement = Arrangement.Center) {

                        Row(

                            verticalAlignment = Alignment.CenterVertically,

                            horizontalArrangement = Arrangement.spacedBy(5.dp)

                        ) {

                            Text(

                                text = title,

                                fontSize = 22.sp,

                                fontWeight = FontWeight.Bold,

                                letterSpacing = (-0.6).sp,

                                color = textPrimary

                            )

                            Icon(

                                imageVector = Lucide.ChevronDown,

                                contentDescription = "Switch feed or sort",

                                tint = if (showFeedMenu) activeBlue else textMuted,

                                modifier = Modifier

                                    .size(17.dp)

                                    .rotate(chevronRotation)

                            )

                        }



                        val activeSubtitle = buildString {

                            if (selectedFeedTab != CommunityFeedTab.ALL) {

                                append(selectedFeedTab.label)

                            }

                            if (selectedSortOrder != CommunitySortOrder.FOR_YOU) {

                                if (isNotEmpty()) append(" • ")

                                append(selectedSortOrder.label)

                            }

                        }

                        if (activeSubtitle.isNotEmpty()) {

                            Text(

                                text = activeSubtitle,

                                fontSize = 11.5.sp,

                                fontWeight = FontWeight.SemiBold,

                                color = activeBlue,

                                lineHeight = 13.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                        }

                    }

                }



                DropdownMenu(

                    expanded = showFeedMenu,

                    onDismissRequest = { showFeedMenu = false },

                    offset = DpOffset(x = 0.dp, y = 8.dp),

                    modifier = Modifier

                        .width(235.dp)

                        .shadow(

                            elevation = 16.dp,

                            shape = RoundedCornerShape(20.dp),

                            ambientColor = Color.Black.copy(alpha = 0.12f),

                            spotColor = Color.Black.copy(alpha = 0.08f)

                        )

                        .clip(RoundedCornerShape(20.dp))

                        .background(if (isDark) Color(0xFF1C1C1E) else Color.White)

                ) {

                    // --- SECTION 1: FEEDS ---

                    Text(

                        text = "FEEDS",

                        fontSize = 11.sp,

                        fontWeight = FontWeight.Bold,

                        color = textMuted,

                        letterSpacing = 0.6.sp,

                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)

                    )



                    val feedTabs = listOf(

                        CommunityFeedTab.ALL to "For You",

                        CommunityFeedTab.TRENDING to "Trending",

                        CommunityFeedTab.FLASH to "Flash",

                        CommunityFeedTab.FOLLOWING to "Following",

                        CommunityFeedTab.SAVED to "Saved"

                    )



                    feedTabs.forEach { (tab, label) ->

                        val isSelected = selectedFeedTab == tab

                        CommunityHeadingDropdownRow(

                            icon = if (isSelected) tab.activeIcon else tab.icon,

                            label = label,

                            badgeText = if (tab == CommunityFeedTab.SAVED && savedCount > 0) "($savedCount)" else null,

                            isSelected = isSelected,

                            onClick = {

                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)

                                com.chroma.studio.chat.sound.SoundManager.playReaction()

                                onSelectFeedTab(tab)

                                showFeedMenu = false

                            }

                        )

                    }



                    HorizontalDivider(

                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),

                        thickness = 0.5.dp,

                        modifier = Modifier.padding(vertical = 6.dp)

                    )



                    // --- SECTION 2: SORT BY ---

                    Text(

                        text = "SORT BY",

                        fontSize = 11.sp,

                        fontWeight = FontWeight.Bold,

                        color = textMuted,

                        letterSpacing = 0.6.sp,

                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)

                    )



                    val sortOrders = listOf(

                        CommunitySortOrder.FOR_YOU to "For You",

                        CommunitySortOrder.LATEST to "Latest Drops",

                        CommunitySortOrder.TOP_LIKED to "Most Liked",

                        CommunitySortOrder.MOST_REMIXED to "Most Remixed"

                    )



                    sortOrders.forEach { (sort, sortLabel) ->

                        val isSelected = selectedSortOrder == sort

                        CommunityHeadingDropdownRow(

                            icon = sort.icon,

                            label = sortLabel,

                            isSelected = isSelected,

                            onClick = {

                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)

                                com.chroma.studio.chat.sound.SoundManager.playReaction()

                                onSelectSortOrder(sort)

                                showFeedMenu = false

                            }

                        )

                    }



                    Spacer(Modifier.height(6.dp))

                }

            }



            // 2. RIGHT ACTION ICONS: [+] [Heart/Notif] [Refresh]

            Row(

                modifier = Modifier

                    .align(Alignment.CenterEnd)

                    .padding(end = 40.dp)

                    .alpha(headerItemsAlpha),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(4.dp)

            ) {

                Box {

                    Box(

                        modifier = Modifier

                            .size(36.dp)

                            .clip(CircleShape)

                            .background(if (isPlusMenuOpen) colors.glassBgHover else Color.Transparent)

                            .clickable(enabled = !isSearchExpanded, onClick = onTogglePlusMenu),

                        contentAlignment = Alignment.Center

                    ) {

                        Icon(

                            imageVector = Lucide.Plus,

                            contentDescription = "Create Content",

                            tint = colors.textMain,

                            modifier = Modifier

                                .size(20.dp)

                                .rotate(plusRotation)

                        )

                    }



                    createMenuContent()

                }



                // 2. NOTIFICATIONS / HEART BUTTON
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(enabled = !isSearchExpanded, onClick = onToggleNotificationDrawer),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(modifier = Modifier.size(20.dp)) {
                            Icon(
                                imageVector = ChromaIcons.HeartFilled,
                                contentDescription = "Notifications",
                                tint = colors.textMain,
                                modifier = Modifier.fillMaxSize()
                            )

                            androidx.compose.animation.AnimatedVisibility(
                                visible = hasUnreadNotifications,
                                enter = scaleIn(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                                exit = scaleOut(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 1.5.dp, y = (-1.5).dp)
                                        .size(8.5.dp)
                                        .background(headerBgColor, CircleShape)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF3B30))
                                )
                            }
                        }
                    }
                }

                // 3. REFRESH FEED BUTTON
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(enabled = !isSearchExpanded, onClick = onRefreshFeed),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(modifier = Modifier.size(18.dp)) {
                            Icon(
                                imageVector = LucideComposeIcons.RefreshCw,
                                contentDescription = "Refresh Feed",
                                tint = if (isRefreshing) colors.primary else colors.textMain,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(refreshRotation)
                            )

                            androidx.compose.animation.AnimatedVisibility(
                                visible = hasPendingNewDrops && !isRefreshing,
                                enter = scaleIn(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                                exit = scaleOut(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 1.5.dp, y = (-1.5).dp)
                                        .size(8.5.dp)
                                        .background(headerBgColor, CircleShape)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0381FE))
                                )
                            }
                        }
                    }
                }

            }



            // 3. SEARCH ICON & SMOOTH EXPANDING SEARCH BAR

            val searchBarWidth by animateDpAsState(

                targetValue = if (isSearchExpanded) maxHeaderWidth else 36.dp,

                animationSpec = tween(380, easing = FluidCubicBezier),

                label = "searchBarWidth"

            )

            val searchBgColor by animateColorAsState(

                targetValue = if (isSearchExpanded) {

                    if (colors.isDark) Color(0xFF141416) else Color(0xFFF1F5F9)

                } else {

                    Color.Transparent

                },

                animationSpec = tween(300),

                label = "searchBgColor"

            )

            val searchBorderColor by animateColorAsState(

                targetValue = if (isSearchExpanded) colors.glassBorder else Color.Transparent,

                animationSpec = tween(300),

                label = "searchBorderColor"

            )



            val searchShape = if (isSearchExpanded) RoundedCornerShape(12.dp) else CircleShape

            Box(

                modifier = Modifier

                    .align(Alignment.CenterEnd)

                    .width(searchBarWidth)

                    .height(36.dp)

                    .clip(searchShape)

                    .background(searchBgColor)

            ) {

                Row(

                    modifier = Modifier.fillMaxSize(),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Box(

                        modifier = Modifier

                            .size(36.dp)

                            .clip(CircleShape)

                            .clickable {

                                if (!isSearchExpanded) onExpandSearch()

                            },

                        contentAlignment = Alignment.Center

                    ) {

                        Icon(

                            imageVector = Lucide.Search,

                            contentDescription = "Search",

                            tint = if (isSearchExpanded) colors.primary else colors.textMain,

                            modifier = Modifier.size(19.dp)

                        )

                    }



                    if (isSearchExpanded) {

                        val focusRequester = remember { FocusRequester() }

                        val keyboardController = LocalSoftwareKeyboardController.current



                        LaunchedEffect(Unit) {

                            delay(160)

                            focusRequester.requestFocus()

                        }



                        BasicTextField(

                            value = searchQuery,

                            onValueChange = onSearchQueryChange,

                            singleLine = true,

                            textStyle = TextStyle(

                                color = colors.textMain,

                                fontSize = 13.sp,

                                fontWeight = FontWeight.Normal

                            ),

                            cursorBrush = SolidColor(colors.primary),

                            keyboardOptions = KeyboardOptions(

                                imeAction = ImeAction.Search

                            ),

                            keyboardActions = KeyboardActions(

                                onSearch = {

                                    keyboardController?.hide()

                                }

                            ),

                            modifier = Modifier

                                .weight(1f)

                                .focusRequester(focusRequester)

                                .padding(horizontal = 4.dp),

                            decorationBox = { innerTextField ->

                                if (searchQuery.isEmpty()) {

                                    Text(

                                        text = "Search creations, @creators, #tags...",

                                        color = colors.textMuted.copy(alpha = 0.7f),

                                        fontSize = 13.sp,

                                        maxLines = 1

                                    )

                                }

                                innerTextField()

                            }

                        )



                        Box(

                            modifier = Modifier

                                .size(36.dp)

                                .clip(CircleShape)

                                .clickable {

                                    if (searchQuery.isNotEmpty()) {

                                        onSearchQueryChange("")

                                    } else {

                                        keyboardController?.hide()

                                        onCollapseSearch()

                                    }

                                },

                            contentAlignment = Alignment.Center

                        ) {

                            Icon(

                                imageVector = Lucide.X,

                                contentDescription = if (searchQuery.isNotEmpty()) "Clear Search" else "Close Search",

                                tint = colors.textMuted,

                                modifier = Modifier.size(16.dp)

                            )

                        }

                    }

                }

            }

        }



        if (isRefreshing || refreshProgress > 0f) {

            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .height(2.5.dp)

                    .background(if (colors.isDark) Color(0xFF1E1E24) else Color(0xFFF1F5F9))

            ) {

                Box(

                    modifier = Modifier

                        .fillMaxHeight()

                        .fillMaxWidth(refreshProgress.coerceIn(0f, 1f))

                        .background(colors.primary)

                )

            }

        }



        // ── Samsung One UI / Apple HIG Header Divider ──

        // Strictly hidden in the Expanded state (collapseProgress <= 0.8f) for a clean, seamless surface;

        // only appears when collapsed to separate the pinned compact action bar from scrolling feed items.

        if (collapseProgress > 0.80f || isSearchExpanded) {

            val dividerAlpha = if (isSearchExpanded) 1f else ((collapseProgress - 0.80f) / 0.20f).coerceIn(0f, 1f)

            HorizontalDivider(

                thickness = 0.5.dp,

                color = colors.glassBorder.copy(alpha = dividerAlpha)

            )

        }

    }

}



@Composable

fun PlusCreatePopoverMenu(

    expanded: Boolean,

    onDismissRequest: () -> Unit,

    onSelectOption: (title: String) -> Unit

) {

    val colors = LocalOscellionColors.current

    DropdownMenu(

        expanded = expanded,

        onDismissRequest = onDismissRequest,

        offset = DpOffset(x = 0.dp, y = 8.dp),

        modifier = Modifier

            .width(168.dp)

            .shadow(

                elevation = 20.dp,

                shape = RoundedCornerShape(16.dp),

                ambientColor = Color.Black.copy(alpha = 0.16f),

                spotColor = Color.Black.copy(alpha = 0.10f)

            )

            .clip(RoundedCornerShape(16.dp))

            .background(if (colors.isDark) Color(0xFF1C1C1E) else Color.White)

    ) {

        val menuItems = listOf(

            Pair("Post", Lucide.Images),

            Pair("Flash", Lucide.Video),

            Pair("Story", Lucide.CirclePlus),

            Pair("Work", Lucide.Palette),

            Pair("Live Studio", Lucide.Radio)

        )



        menuItems.forEachIndexed { index, (title, icon) ->

            DropdownMenuItem(

                text = {

                    Text(

                        text = title,

                        fontSize = 14.sp,

                        fontWeight = FontWeight.SemiBold,

                        color = colors.textMain

                    )

                },

                leadingIcon = {

                    Icon(

                        imageVector = icon,

                        contentDescription = title,

                        tint = colors.textMain,

                        modifier = Modifier.size(19.dp)

                    )

                },

                onClick = {

                    onSelectOption(title)

                },

                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)

            )

            if (index < menuItems.lastIndex) {

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.4f))

            }

        }

    }

}



@Composable

fun rememberLucideHeartHandshakeIcon(

    isRemixed: Boolean,

    strokeColor: Color = if (isRemixed) Color(0xFF0381FE) else LocalOscellionColors.current.textMain,

    heartFillColor: Color? = if (isRemixed) Color(0xFF0381FE).copy(alpha = 0.15f) else null

): ImageVector {

    val heartFillBrush = heartFillColor?.let { SolidColor(it) }



    return remember(isRemixed, strokeColor, heartFillColor) {

        ImageVector.Builder(

            name = if (isRemixed) "LucideHeartHandshakeFilled" else "LucideHeartHandshakeOutline",

            defaultWidth = 22.dp,

            defaultHeight = 22.dp,

            viewportWidth = 24f,

            viewportHeight = 24f

        ).apply {

            path(

                fill = heartFillBrush,

                stroke = SolidColor(strokeColor),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(19f, 14f)

                curveTo(20.49f, 12.54f, 22f, 10.79f, 22f, 8.5f)

                arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.5f, 3f)

                curveTo(14.74f, 3f, 13.5f, 3.5f, 12f, 5f)

                curveTo(10.5f, 3.5f, 9.26f, 3f, 7.5f, 3f)

                arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 2f, 8.5f)

                curveTo(2f, 10.8f, 3.5f, 12.55f, 5f, 14f)

                lineTo(12f, 21f)

                close()

            }

            path(

                fill = null,

                stroke = SolidColor(strokeColor),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(12f, 5f)

                lineTo(9.04f, 7.96f)

                arcTo(2.17f, 2.17f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.04f, 11.04f)

                curveTo(9.86f, 11.86f, 11.17f, 11.89f, 12.04f, 11.11f)

                lineTo(14.11f, 9.21f)

                arcTo(2.82f, 2.82f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.9f, 9.21f)

                lineTo(20.86f, 11.87f)

            }

            path(

                fill = null,

                stroke = SolidColor(strokeColor),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(18f, 15f)

                lineTo(16f, 13f)

            }

            path(

                fill = null,

                stroke = SolidColor(strokeColor),

                strokeLineWidth = 2f,

                strokeLineCap = StrokeCap.Round,

                strokeLineJoin = StrokeJoin.Round

            ) {

                moveTo(15f, 18f)

                lineTo(13f, 16f)

            }

        }.build()

    }

}



@Composable

fun ScallopedVerifiedBadge(

    modifier: Modifier = Modifier.size(15.dp),

    size: Dp = 15.dp,

    tone: String? = null,

    badgeColor: Color? = null,

    userId: String? = null

) {

    VerifiedBadge(

        modifier = modifier,

        size = size,

        tone = tone,

        badgeColor = badgeColor,

        userId = userId

    )

}



fun parseAspectRatio(ratioStr: String?, postType: String = ""): Float {

    val clean = ratioStr?.trim()?.lowercase()

    if (clean.isNullOrBlank() || clean == "original" || clean == "rounded" || clean == "full") {

        return when (postType.lowercase()) {

            "video", "flash" -> 9f / 16f

            "image" -> 1f

            else -> 4f / 3f

        }

    }

    return when {

        clean == "1:1" || clean == "1/1" || clean == "square" -> 1f / 1f

        clean == "4:5" || clean == "4/5" || clean == "portrait" -> 4f / 5f

        clean == "3:4" || clean == "3/4" -> 3f / 4f

        clean == "4:3" || clean == "4/3" -> 4f / 3f

        clean == "5:4" || clean == "5/4" -> 5f / 4f

        clean == "16:9" || clean == "16/9" -> 16f / 9f

        clean == "9:16" || clean == "9/16" -> 9f / 16f

        clean == "21:9" || clean == "21/9" || clean == "cinematic" -> 21f / 9f

        else -> if (postType.lowercase() == "image") 1f else 4f / 3f

    }

}



class FeedPostModalState(

    val isOwner: Boolean

) {

    var showMenu by mutableStateOf(false)

    var showDeleteConfirm by mutableStateOf(false)

    var showBlockConfirm by mutableStateOf(false)

    var showEditModal by mutableStateOf(false)

    var showVisibilitySettings by mutableStateOf(false)

    var showAboutDialog by mutableStateOf(false)

    var showAnalyticsModal by mutableStateOf(false)

    var showCreatorProfileModal by mutableStateOf(false)

    var showOriginalPostModal by mutableStateOf(false)

}



@Composable

private fun FeedPostHeader(

    displayName: String,

    avatarUrl: String,

    username: String,

    timestamp: Long,

    verified: Boolean,

    verifiedTone: String? = null,

    authorId: String? = null,

    isRemixPost: Boolean,

    remixedFromAuthorUsername: String?,

    isOwner: Boolean,

    isFollowingCreator: Boolean,

    isOnline: Boolean = false,

    acceptedCollaborators: List<com.chroma.studio.model.CollabParticipant> = emptyList(),

    onAvatarClick: () -> Unit,

    onCollabClick: () -> Unit = onAvatarClick,

    onRemixTagClick: () -> Unit,

    onToggleFollowCreator: (() -> Unit)?,

    onOptionsClick: () -> Unit

) {

    val colors = LocalOscellionColors.current

    // Clean fallbacks so displayName or @username are NEVER blank ("@ • 1h ago")

    val safeDisplayName = displayName.trim().ifBlank {

        username.trim().removePrefix("@").ifBlank { "Chroma Creator" }

    }

    val safeUsername = username.trim().removePrefix("@").ifBlank {

        safeDisplayName.lowercase().replace(" ", "_")

    }

    val firstCollab = acceptedCollaborators.firstOrNull()

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .padding(horizontal = 12.dp, vertical = 5.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        if (firstCollab != null) {
            com.chroma.studio.ui.components.CollabStackedAvatars(
                primaryName = safeDisplayName,
                primaryAvatarUrl = avatarUrl,
                secondaryName = firstCollab.displayName.ifBlank { firstCollab.username },
                secondaryAvatarUrl = firstCollab.avatarUrl,
                cutoutRingColor = if (colors.isDark) Color(0xFF000000) else Color.White,
                size = 30.dp,
                onClick = onCollabClick
            )
        } else {
            IosAvatarView(

                name = safeDisplayName,

                avatarUrl = avatarUrl,

                size = 34.dp,

                isOnline = isOnline,

                modifier = Modifier.clickable { onAvatarClick() }

            )
        }

        Spacer(Modifier.width(8.dp))

        Column(

            modifier = Modifier

                .weight(1f)

                .clickable { if (acceptedCollaborators.isNotEmpty()) onCollabClick() else onAvatarClick() },

            verticalArrangement = Arrangement.Center

        ) {

            if (acceptedCollaborators.isNotEmpty()) {
                com.chroma.studio.ui.components.CollabCoAuthorTitleRow(
                    primaryLabel = safeUsername,
                    primaryVerified = verified,
                    primaryVerifiedTone = verifiedTone,
                    acceptedCollaborators = acceptedCollaborators,
                    textColor = colors.textMain,
                    mutedColor = Color(0xFF8E8E93),
                    fontSize = 13.sp,
                    onPrimaryClick = onAvatarClick,
                    onCollaboratorClick = onCollabClick,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(3.dp)

                ) {

                    Text(

                        text = safeDisplayName,

                        color = colors.textMain,

                        fontSize = 13.sp,

                        lineHeight = 15.sp,

                        fontWeight = FontWeight.Bold,

                        maxLines = 1,

                        overflow = TextOverflow.Ellipsis

                    )

                    if (verified) {

                        ScallopedVerifiedBadge(
                            size = 13.dp,
                            tone = verifiedTone,
                            userId = authorId
                        )

                    }

                }
            }



            Row(

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(3.dp)

            ) {

                Text(

                    text = "@$safeUsername",

                    color = Color(0xFF8E8E93),

                    fontSize = 11.sp,

                    lineHeight = 13.sp,

                    fontWeight = FontWeight.Medium,

                    maxLines = 1,

                    overflow = TextOverflow.Ellipsis,

                    modifier = Modifier.weight(1f, fill = false)

                )

                Text(

                    text = "•",

                    color = Color(0xFF8E8E93),

                    fontSize = 9.sp,

                    lineHeight = 11.sp

                )

                Text(

                    text = getTimeAgo(timestamp),

                    color = Color(0xFF8E8E93),

                    fontSize = 11.sp,

                    lineHeight = 13.sp,

                    fontWeight = FontWeight.Medium

                )



                if (isRemixPost && !remixedFromAuthorUsername.isNullOrEmpty()) {

                    Text(

                        text = "•",

                        color = Color(0xFF8E8E93),

                        fontSize = 9.sp,

                        lineHeight = 11.sp

                    )

                    Row(

                        verticalAlignment = Alignment.CenterVertically,

                        horizontalArrangement = Arrangement.spacedBy(2.dp),

                        modifier = Modifier

                            .clip(RoundedCornerShape(4.dp))

                            .background(Color(0xFF0381FE).copy(alpha = 0.12f))

                            .clickable { onRemixTagClick() }

                            .padding(horizontal = 4.dp, vertical = 1.dp)

                    ) {

                        Icon(

                            imageVector = Lucide.Sparkles,

                            contentDescription = "Remix",

                            tint = Color(0xFF0381FE),

                            modifier = Modifier.size(9.dp)

                        )

                        Text(

                            text = "Remix",

                            color = Color(0xFF0381FE),

                            fontSize = 10.sp,

                            lineHeight = 12.sp,

                            fontWeight = FontWeight.SemiBold,

                            maxLines = 1

                        )

                    }

                }



                if (!isOwner && !isFollowingCreator) {

                    Text(

                        text = "•",

                        color = Color(0xFF8E8E93),

                        fontSize = 9.sp,

                        lineHeight = 11.sp

                    )

                    Text(

                        text = "Follow",

                        color = Color(0xFF0381FE),

                        fontSize = 11.sp,

                        lineHeight = 13.sp,

                        fontWeight = FontWeight.SemiBold,

                        modifier = Modifier.clickable {

                            onToggleFollowCreator?.invoke()

                        }

                    )

                }

            }

        }



        Spacer(Modifier.width(6.dp))



        Box(

            modifier = Modifier

                .size(28.dp)

                .clip(RoundedCornerShape(6.dp))

                .clickable { onOptionsClick() },

            contentAlignment = Alignment.Center

        ) {

            Icon(

                imageVector = LucideComposeIcons.MoreHorizontal,

                contentDescription = "Options",

                tint = Color(0xFF8E8E93),

                modifier = Modifier.size(16.dp)

            )

        }

    }

}



@Composable

private fun FeedPostActionRow(

    work: DiscoverPost,

    isLiked: Boolean,

    isSaved: Boolean,

    currentUserId: String?,

    onRequireLogin: () -> Unit,

    onLikeClick: () -> Unit,

    localCommentsCountDelta: Int = 0,

    onCommentClick: (() -> Unit)? = null,

    onRemixClick: () -> Unit,

    onRemixWork: ((DiscoverPost) -> Unit)?,

    onDownloadClick: () -> Unit,

    onSaveClick: (() -> Unit)?,

    onShareClick: (() -> Unit)?

) {

    val context = androidx.compose.ui.platform.LocalContext.current

    val colors = LocalOscellionColors.current



    val effectiveLiked = isLiked
    val likeHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var heartBounceTrigger by remember(work.id) { mutableIntStateOf(0) }
    val heartScale = remember(work.id) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(heartBounceTrigger) {
        if (heartBounceTrigger > 0) {
            heartScale.snapTo(0.80f)
            heartScale.animateTo(
                targetValue = 1.24f,
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.42f, stiffness = 700f)
            )
            heartScale.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 500f)
            )
        }
    }



    var locallyRemixed by remember(work.id) {

        mutableStateOf(currentUserId != null && work.remixedBy.contains(currentUserId))

    }

    var localRemixCountDelta by remember(work.id) { mutableIntStateOf(0) }

    LaunchedEffect(work.remixedBy) {

        if (currentUserId != null && work.remixedBy.contains(currentUserId)) {

            locallyRemixed = true

            localRemixCountDelta = 0

        }

    }



    var locallyDownloaded by remember(work.id) {

        mutableStateOf(currentUserId != null && work.downloadedBy.contains(currentUserId))

    }

    var localDownloadCountDelta by remember(work.id) { mutableIntStateOf(0) }

    LaunchedEffect(work.downloadedBy) {

        if (currentUserId != null && work.downloadedBy.contains(currentUserId)) {

            locallyDownloaded = true

            localDownloadCountDelta = 0

        }

    }



    var locallySaved by remember(work.id) { mutableStateOf(isSaved) }

    var localSaveCountDelta by remember(work.id) { mutableIntStateOf(0) }

    LaunchedEffect(isSaved) {

        locallySaved = isSaved

        localSaveCountDelta = 0

    }



    var locallyShared by remember(work.id) {

        mutableStateOf(currentUserId != null && work.sharedBy.contains(currentUserId))

    }

    var localShareCountDelta by remember(work.id) { mutableIntStateOf(0) }

    LaunchedEffect(work.sharedBy) {

        if (currentUserId != null && work.sharedBy.contains(currentUserId)) {

            locallyShared = true

            localShareCountDelta = 0

        }

    }



    Row(

        modifier = Modifier

            .fillMaxWidth()

            .padding(horizontal = 12.dp, vertical = 2.dp),

        horizontalArrangement = Arrangement.SpaceBetween,

        verticalAlignment = Alignment.CenterVertically

    ) {

        Row(

            horizontalArrangement = Arrangement.spacedBy(12.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            val rawBaseLikes = maxOf(0, maxOf(work.likesCount, work.likedBy.size))
            val workSaysLiked = !currentUserId.isNullOrBlank() && work.likedBy.contains(currentUserId)
            val displayLikesCount = when {
                effectiveLiked && !workSaysLiked -> rawBaseLikes + 1
                !effectiveLiked && workSaysLiked -> maxOf(0, rawBaseLikes - 1)
                else -> rawBaseLikes
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                        if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                            onRequireLogin()
                        } else {
                            likeHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            if (!effectiveLiked) {
                                heartBounceTrigger++
                            }
                            onLikeClick()
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (effectiveLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                    contentDescription = if (effectiveLiked) "Unlike" else "Like",
                    tint = if (effectiveLiked) Color(0xFFFF2D55) else colors.textMain,
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        }
                )
                if (!work.hideLikesCount && displayLikesCount > 0) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$displayLikesCount",
                        color = if (effectiveLiked) Color(0xFFFF2D55) else colors.textMain,
                        fontSize = 12.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }



            // 2. Comments (YouTube-Grade Comment Sheet)

            if (!work.turnOffComments) {

                val displayCommentsCount = (work.effectiveCommentsCount + localCommentsCountDelta).coerceAtLeast(0)

                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    modifier = Modifier

                        .height(30.dp)

                        .clip(RoundedCornerShape(6.dp))

                        .clickable {

                            val uid = FirebaseAuth.getInstance().currentUser?.uid

                            if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                                onRequireLogin()

                            } else {

                                onCommentClick?.invoke()

                            }

                        }

                        .padding(horizontal = 3.dp, vertical = 4.dp)

                ) {

                    Icon(

                        imageVector = Lucide.MessageCircle,

                        contentDescription = "Comments",

                        tint = colors.textMain,

                        modifier = Modifier.size(20.dp)

                    )

                    if (displayCommentsCount > 0) {

                        Spacer(Modifier.width(4.dp))

                        Text(

                            text = "$displayCommentsCount",

                            color = colors.textMain,

                            fontSize = 12.sp,

                            lineHeight = 14.sp,

                            fontWeight = FontWeight.SemiBold

                        )

                    }

                }

            }



            if (!work.turnOffRemix) {

                val alreadyRemixed = currentUserId != null && work.remixedBy.contains(currentUserId)

                val effectiveRemixed = locallyRemixed || alreadyRemixed

                val displayRemixCount = (work.remixCount + localRemixCountDelta).coerceAtLeast(0)



                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    modifier = Modifier

                        .height(30.dp)

                        .clip(RoundedCornerShape(6.dp))

                        .clickable {

                            val uid = FirebaseAuth.getInstance().currentUser?.uid

                            if (uid.isNullOrBlank()) {

                                onRequireLogin()

                            } else {

                                if (!locallyRemixed && (currentUserId == null || !work.remixedBy.contains(currentUserId))) {

                                    locallyRemixed = true

                                    localRemixCountDelta = 1

                                }

                                if (onRemixWork != null) onRemixWork(work)

                                else onRemixClick()

                            }

                        }

                        .padding(horizontal = 3.dp, vertical = 4.dp)

                ) {

                    Icon(

                        imageVector = if (effectiveRemixed) {

                            ChromaIcons.HeartHandshakeFilled

                        } else {

                            rememberLucideHeartHandshakeIcon(

                                isRemixed = displayRemixCount > 0,

                                strokeColor = colors.textMain,

                                heartFillColor = null

                            )

                        },

                        contentDescription = "Remix",

                        tint = if (effectiveRemixed) Color(0xFF0381FE) else Color.Unspecified,

                        modifier = Modifier.size(20.dp)

                    )

                    if (!work.hideRemixesCount && displayRemixCount > 0) {

                        Spacer(Modifier.width(4.dp))

                        Text(

                            text = "$displayRemixCount",

                            color = if (effectiveRemixed) Color(0xFF0381FE) else colors.textMain.copy(alpha = 0.85f),

                            fontSize = 12.sp,

                            lineHeight = 14.sp,

                            fontWeight = FontWeight.SemiBold

                        )

                    }

                }

            }



            val alreadyDownloaded = currentUserId != null && work.downloadedBy.contains(currentUserId)

            val effectiveDownloaded = locallyDownloaded || alreadyDownloaded

            val displayDownloadCount = (work.downloadCount + localDownloadCountDelta).coerceAtLeast(0)

            if (work.allowDownload || work.creatorId == currentUserId) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                                onRequireLogin()
                            } else {
                                if (!locallyDownloaded && (currentUserId == null || !work.downloadedBy.contains(currentUserId))) {
                                    locallyDownloaded = true
                                    localDownloadCountDelta = 1
                                }
                                onDownloadClick()
                            }
                        }
                        .padding(horizontal = 3.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (effectiveDownloaded) LucideFilled.Download else LucideComposeIcons.Download,
                        contentDescription = "Save to Studio",
                        tint = if (effectiveDownloaded) Color(0xFF0381FE) else colors.textMain,
                        modifier = Modifier.size(20.dp)
                    )
                    if (!work.hideDownloadsCount && displayDownloadCount > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$displayDownloadCount",
                            color = if (effectiveDownloaded) Color(0xFF0381FE) else colors.textMain.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

        }



        Row(

            horizontalArrangement = Arrangement.spacedBy(12.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            val effectiveSaved = locallySaved

            val displaySaveCount = (work.saveCount + localSaveCountDelta).coerceAtLeast(0)



            Row(

                verticalAlignment = Alignment.CenterVertically,

                modifier = Modifier

                    .height(30.dp)

                    .clip(RoundedCornerShape(6.dp))

                    .clickable {

                        val uid = FirebaseAuth.getInstance().currentUser?.uid

                        if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                            onRequireLogin()

                        } else {

                            val nextSaved = !locallySaved

                            locallySaved = nextSaved

                            localSaveCountDelta = if (nextSaved) {

                                if (!isSaved) 1 else 0

                            } else {

                                if (isSaved) -1 else 0

                            }

                            onSaveClick?.invoke()

                        }

                    }

                    .padding(horizontal = 3.dp, vertical = 4.dp)

            ) {

                Icon(

                    imageVector = if (effectiveSaved) ChromaIcons.BookmarkFilled else Lucide.Bookmark,

                    contentDescription = "Bookmark",

                    tint = if (effectiveSaved) Color(0xFF0381FE) else colors.textMain,

                    modifier = Modifier.size(20.dp)

                )

                if (!work.hideSavesCount && displaySaveCount > 0) {

                    Spacer(Modifier.width(4.dp))

                    Text(

                        text = "$displaySaveCount",

                        color = if (effectiveSaved) Color(0xFF0381FE) else colors.textMain.copy(alpha = 0.85f),

                        fontSize = 12.sp,

                        lineHeight = 14.sp,

                        fontWeight = FontWeight.SemiBold

                    )

                }

            }



            val alreadyShared = currentUserId != null && work.sharedBy.contains(currentUserId)

            val effectiveShared = locallyShared || alreadyShared

            val displayShareCount = (work.shareCount + localShareCountDelta).coerceAtLeast(0)



            Row(

                verticalAlignment = Alignment.CenterVertically,

                modifier = Modifier

                    .height(30.dp)

                    .clip(RoundedCornerShape(6.dp))

                    .clickable {

                        val uid = FirebaseAuth.getInstance().currentUser?.uid

                        if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                            onRequireLogin()

                        } else {

                            if (!locallyShared && (currentUserId == null || !work.sharedBy.contains(currentUserId))) {

                                locallyShared = true

                                localShareCountDelta = 1

                            }

                            onShareClick?.invoke()

                        }

                    }

                    .padding(horizontal = 3.dp, vertical = 4.dp)

            ) {

                Icon(

                    imageVector = Lucide.Share2,

                    contentDescription = "Share",

                    tint = if (effectiveShared) Color(0xFF0381FE) else colors.textMain,

                    modifier = Modifier.size(20.dp)

                )

                if (!work.hideSharesCount && displayShareCount > 0) {

                    Spacer(Modifier.width(4.dp))

                    Text(

                        text = "$displayShareCount",

                        color = if (effectiveShared) Color(0xFF0381FE) else colors.textMain.copy(alpha = 0.85f),

                        fontSize = 12.sp,

                        lineHeight = 14.sp,

                        fontWeight = FontWeight.SemiBold

                    )

                }

            }

        }

    }

}



@Composable

private fun FeedPostMetadata(

    work: DiscoverPost,

    onTagClick: ((String) -> Unit)?,

    onMentionClick: ((String) -> Unit)?,

    onAuthorClick: ((String) -> Unit)? = null,

    onMusicClick: (() -> Unit)? = null,

    externalIsMusicPlaying: Boolean? = null,

    onToggleExternalMusicPlayPause: (() -> Unit)? = null

) {

    val colors = LocalOscellionColors.current

    var isTitleExpanded by remember { mutableStateOf(false) }

    var isDescriptionExpanded by remember { mutableStateOf(false) }



    var likerProfiles by remember(work.id, work.likedBy) { mutableStateOf<List<UserProfile>>(emptyList()) }



    LaunchedEffect(work.id, work.likedBy) {

        if (!work.hideLikesCount && work.likedBy.isNotEmpty()) {

            try {

                likerProfiles = DiscoverRepository.getInstance().getProfilesByIds(work.likedBy, limit = 8)

            } catch (_: Exception) {}

        }

    }



    Column(

        modifier = Modifier

            .fillMaxWidth()

            .padding(horizontal = 14.dp)

            .padding(bottom = 6.dp),

        verticalArrangement = Arrangement.spacedBy(2.dp)

    ) {

        if (!work.hideLikesCount && (work.likesCount > 0 || likerProfiles.isNotEmpty())) {

            val connectedLikers = remember(likerProfiles) {

                likerProfiles.map { it.toConnectedUser() }

            }

            if (connectedLikers.isNotEmpty()) {

                ConnectedUsersAvatarGroup(

                    users = connectedLikers,

                    totalCount = work.likesCount.coerceAtLeast(connectedLikers.size),

                    maxVisible = 3,

                    avatarSize = 18.dp,

                    overlapOffset = 5.dp,

                    prefixText = "Liked by",

                    suffixText = "",

                    showTextSummary = true,

                    onUserClick = { clickedUid ->

                        onAuthorClick?.invoke(clickedUid)

                    }

                )

            }

        }



        // Compact Title (Short 55-char threshold, tight line height)

        if (work.title.isNotBlank()) {

            val needsTitleExpand = work.title.length > 55

            val shortTitle = if (needsTitleExpand) work.title.take(55).trim() else work.title



            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .animateContentSize(animationSpec = tween(320, easing = FluidCubicBezier))

                    .clickable(

                        interactionSource = remember { MutableInteractionSource() },

                        indication = null

                    ) {

                        if (needsTitleExpand) isTitleExpanded = !isTitleExpanded

                    }

            ) {

                Text(

                    text = buildAnnotatedString {

                        if (!needsTitleExpand || isTitleExpanded) {

                            append(work.title)

                        } else {

                            append(shortTitle)

                            withStyle(

                                SpanStyle(

                                    color = Color(0xFF0381FE),

                                    fontWeight = FontWeight.Bold

                                )

                            ) {

                                append("...")

                            }

                        }

                    },

                    fontSize = 13.sp,

                    fontWeight = FontWeight.Bold,

                    color = colors.textMain,

                    lineHeight = 15.5.sp,

                    maxLines = if (isTitleExpanded) 3 else 1,

                    overflow = TextOverflow.Ellipsis

                )

            }

        }



        // Compact Description (Short 60-char threshold, tight 14.5sp line height)

        if (work.description.isNotBlank()) {

            val needsDescExpand = work.description.length > 60

            val shortDesc = if (needsDescExpand) work.description.take(60).trim() else work.description



            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .animateContentSize(animationSpec = tween(320, easing = FluidCubicBezier))

                    .clickable(

                        interactionSource = remember { MutableInteractionSource() },

                        indication = null

                    ) {

                        if (needsDescExpand) isDescriptionExpanded = !isDescriptionExpanded

                    }

            ) {

                Text(

                    text = buildAnnotatedString {

                        if (!needsDescExpand || isDescriptionExpanded) {

                            append(work.description)

                            if (needsDescExpand) {

                                withStyle(

                                    SpanStyle(

                                        color = Color(0xFF0381FE),

                                        fontSize = 11.sp,

                                        fontWeight = FontWeight.Medium

                                    )

                                ) {

                                    append(" less")

                                }

                            }

                        } else {

                            append(shortDesc)

                            withStyle(

                                SpanStyle(

                                    color = Color(0xFF0381FE),

                                    fontWeight = FontWeight.SemiBold,

                                    fontSize = 11.sp

                                )

                            ) {

                                append(" ...more")

                            }

                        }

                    },

                    fontSize = 11.5.sp,

                    color = colors.textMain.copy(alpha = 0.85f),

                    lineHeight = 14.5.sp,

                    maxLines = if (isDescriptionExpanded) 4 else 1,

                    overflow = TextOverflow.Ellipsis

                )

            }

        }



        if (!work.remixedFromAuthorUsername.isNullOrEmpty()) {

            val quoteShape = RoundedCornerShape(8.dp)

            Row(

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(top = 2.dp)

                    .clip(quoteShape)

                    .background(if (colors.isDark) Color(0xFF1E1E22) else Color(0xFFF4F4F7))

                    .border(

                        0.5.dp,

                        if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),

                        quoteShape

                    )

                    .clickable {

                        if (!work.remixedFromAuthorId.isNullOrEmpty()) {

                            onAuthorClick?.invoke(work.remixedFromAuthorId)

                        }

                    }

                    .padding(horizontal = 8.dp, vertical = 4.dp),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(6.dp)

            ) {

                Icon(

                    imageVector = Lucide.HeartHandshake,

                    contentDescription = "Remix",

                    tint = Color(0xFF0381FE),

                    modifier = Modifier.size(12.dp)

                )



                Row(

                    modifier = Modifier.weight(1f),

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(3.dp)

                ) {

                    Text(

                        text = "Remixed from",

                        fontSize = 10.5.sp,

                        lineHeight = 12.sp,

                        color = colors.textMuted

                    )

                    Text(

                        text = "@${work.remixedFromAuthorUsername}",

                        fontSize = 11.sp,

                        lineHeight = 12.sp,

                        fontWeight = FontWeight.Bold,

                        color = Color(0xFF0381FE),

                        maxLines = 1,

                        overflow = TextOverflow.Ellipsis

                    )

                    if (work.remixedFromAuthorVerified) {

                        VerifiedBadge(
                            size = 10.dp,
                            userId = work.remixedFromAuthorId
                        )

                    }

                }



                Icon(

                    imageVector = Lucide.ChevronRight,

                    contentDescription = null,

                    tint = colors.textMuted,

                    modifier = Modifier.size(12.dp)

                )

            }

        }

        if (!work.musicTrackId.isNullOrBlank() || !work.musicTitle.isNullOrBlank()) {
            val musicTitle = work.musicTitle?.takeIf { it.isNotBlank() } ?: "Soundtrack"
            val musicArtist = work.musicArtist?.takeIf { it.isNotBlank() } ?: "Chroma Music"
            val streamUrl = com.chroma.studio.data.normalizeMusicStreamUrl(work.musicAudioUrl)
            val context = androidx.compose.ui.platform.LocalContext.current
            val usesExternalPlayer = onToggleExternalMusicPlayPause != null
            var localIsPreviewPlaying by remember(work.id, streamUrl) { mutableStateOf(false) }
            val feedMusicPlayer = remember(work.id, streamUrl, usesExternalPlayer) {
                if (usesExternalPlayer || streamUrl.isBlank()) null
                else androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
                    repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
                    volume = 1f
                }
            }
            DisposableEffect(feedMusicPlayer) {
                val p = feedMusicPlayer
                val listener = if (p != null) {
                    object : androidx.media3.common.Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            localIsPreviewPlaying = playing
                        }
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            localIsPreviewPlaying = false
                        }
                    }
                } else null
                if (p != null && listener != null) p.addListener(listener)
                onDispose {
                    if (p != null) {
                        if (listener != null) p.removeListener(listener)
                        try {
                            p.stop()
                            p.release()
                        } catch (_: Throwable) {}
                    }
                }
            }
            val isPreviewPlaying = externalIsMusicPlaying ?: localIsPreviewPlaying
            val pillShape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(pillShape)
                        .background(if (colors.isDark) Color(0xFF1D1D24) else Color(0xFFF3F4F6))
                        .border(
                            0.5.dp,
                            if (colors.isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f),
                            pillShape
                        )
                        .clickable { onMusicClick?.invoke() }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Music,
                        contentDescription = "Audio",
                        tint = Color(0xFFFA2D48),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "$musicTitle · $musicArtist",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(11.dp)
                    )
                }

                if (streamUrl.isNotBlank() && (usesExternalPlayer || feedMusicPlayer != null)) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPreviewPlaying) Color(0xFFFA2D48)
                                else if (colors.isDark) Color(0xFF1D1D24) else Color(0xFFF3F4F6)
                            )
                            .border(
                                0.5.dp,
                                if (colors.isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f),
                                CircleShape
                            )
                            .clickable {
                                if (onToggleExternalMusicPlayPause != null) {
                                    onToggleExternalMusicPlayPause()
                                } else {
                                    val p = feedMusicPlayer ?: return@clickable
                                    if (localIsPreviewPlaying) {
                                        p.pause()
                                    } else {
                                        try {
                                            if (p.currentMediaItem?.localConfiguration?.uri?.toString() != streamUrl) {
                                                p.setMediaItem(androidx.media3.common.MediaItem.fromUri(streamUrl))
                                                p.prepare()
                                            }
                                            p.seekTo((work.musicStartSec * 1000L).coerceAtLeast(0L))
                                            p.playWhenReady = true
                                            p.play()
                                        } catch (_: Throwable) {}
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Lucide.Pause else Lucide.Play,
                            contentDescription = if (isPreviewPlaying) "Pause soundtrack" else "Play soundtrack",
                            tint = if (isPreviewPlaying) Color.White else colors.textMain,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }



        val trendingLabel = work.trendingTag ?: if (work.tags.any { it.contains("trend", ignoreCase = true) }) "Trending" else null

        val hasTagsOrMentions = work.tags.isNotEmpty() || work.mentions.isNotEmpty() || trendingLabel != null

        if (hasTagsOrMentions) {

            FlowRow(

                modifier = Modifier.fillMaxWidth().padding(top = 1.dp),

                horizontalArrangement = Arrangement.spacedBy(8.dp),

                verticalArrangement = Arrangement.spacedBy(1.dp)

            ) {

                if (trendingLabel != null) {

                    Row(

                        verticalAlignment = Alignment.CenterVertically,

                        modifier = Modifier.clickable(

                            interactionSource = remember { MutableInteractionSource() },

                            indication = null

                        ) {

                            val target = work.tags.firstOrNull() ?: trendingLabel

                            onTagClick?.invoke(target)

                        }

                    ) {

                        Icon(

                            imageVector = LucideComposeIcons.TrendingUp,

                            contentDescription = null,

                            tint = if (colors.isDark) Color(0xFFF59E0B) else Color(0xFFB45309),

                            modifier = Modifier.size(12.dp)

                        )

                        Spacer(Modifier.width(2.5.dp))

                        Text(

                            text = trendingLabel,

                            color = if (colors.isDark) Color(0xFFF59E0B) else Color(0xFFB45309),

                            fontSize = 10.5.sp,

                            lineHeight = 12.sp,

                            fontWeight = FontWeight.Bold

                        )

                    }

                }



                work.tags.take(4).forEach { rawTag ->

                    val cleanTag = if (rawTag.startsWith("#")) rawTag else "#$rawTag"

                    Text(

                        text = cleanTag,

                        color = Color(0xFF0381FE),

                        fontSize = 11.sp,

                        lineHeight = 13.sp,

                        fontWeight = FontWeight.Medium,

                        modifier = Modifier.clickable(

                            interactionSource = remember { MutableInteractionSource() },

                            indication = null

                        ) {

                            onTagClick?.invoke(cleanTag)

                        }

                    )

                }



                work.mentions.take(2).forEach { rawMention ->

                    val handle = if (rawMention.startsWith("@")) rawMention else "@$rawMention"

                    Text(

                        text = handle,

                        color = if (colors.isDark) Color(0xFFA1A1AA) else Color(0xFF334155),

                        fontSize = 11.sp,

                        lineHeight = 13.sp,

                        fontWeight = FontWeight.Medium,

                        modifier = Modifier.clickable(

                            interactionSource = remember { MutableInteractionSource() },

                            indication = null

                        ) {

                            onMentionClick?.invoke(handle)

                        }

                    )

                }

            }

        }

    }

}



@Composable

private fun FeedPostModals(

    work: DiscoverPost,

    isOwner: Boolean,

    modalState: FeedPostModalState,

    resolvedDisplayName: String,

    resolvedAvatarUrl: String,

    resolvedVerified: Boolean,

    isFollowingCreator: Boolean,

    onToggleFollowCreator: (() -> Unit)?,

    onAuthorClick: (String) -> Unit,

    onReportClick: ((String) -> Unit)?,

    onArchiveWork: ((String) -> Unit)?,

    onDeleteWork: (String) -> Unit,

    onEditWork: (String, String, String) -> Unit,

    onShowGuidelines: (() -> Unit)?,

    onShowToast: ((String) -> Unit)?,

    onNavigateToOriginal: (String, String) -> Unit,

    onRemixWork: ((DiscoverPost) -> Unit)?,

    onUpdateVisibility: ((hideLikes: Boolean, hideShares: Boolean, hideRemixes: Boolean, hideDownloads: Boolean, hideSaves: Boolean) -> Unit)?,

    isAcceptedCollaborator: Boolean = false,

    onStopSharing: () -> Unit = {},

    onManageCollaborators: () -> Unit = {}

) {

    if (modalState.showMenu) {

        PostOptionsDrawerSheet(

            work = work,

            isOwner = isOwner,

            isAcceptedCollaborator = isAcceptedCollaborator,

            onStopSharing = {
                modalState.showMenu = false
                onStopSharing()
            },

            onManageCollaborators = {
                modalState.showMenu = false
                if (isOwner) onManageCollaborators()
            },

            onDismiss = { modalState.showMenu = false },

            onInterested = { modalState.showMenu = false },

            onNotInterested = { modalState.showMenu = false },

            onViewProfile = {

                modalState.showMenu = false

                modalState.showCreatorProfileModal = true

            },

            onAboutPost = {

                modalState.showMenu = false

                modalState.showAboutDialog = true

            },

            onReport = {

                modalState.showMenu = false

                onReportClick?.invoke(work.id)

            },

            onBlockUser = {

                modalState.showMenu = false

                modalState.showBlockConfirm = true

            },

            onCounterPrivacy = {

                modalState.showMenu = false

                if (isOwner) modalState.showVisibilitySettings = true

            },

            onEditPost = {

                modalState.showMenu = false

                if (isOwner) modalState.showEditModal = true

            },

            onViewAnalytics = {

                modalState.showMenu = false

                if (isOwner) modalState.showAnalyticsModal = true

            },

            onArchive = {

                modalState.showMenu = false

                if (isOwner) onArchiveWork?.invoke(work.id)

            },

            onDeletePost = {

                modalState.showMenu = false

                if (isOwner) modalState.showDeleteConfirm = true

            },

            onOpenGuidelines = {

                modalState.showMenu = false

                onShowGuidelines?.invoke()

            },

            onShowToast = onShowToast

        )

    }



    if (modalState.showOriginalPostModal) {

        OriginalPostInspectorSheet(

            work = work,

            onDismiss = { modalState.showOriginalPostModal = false },

            onNavigateToOriginal = onNavigateToOriginal,

            onRemixWork = onRemixWork

        )

    }



    if (modalState.showVisibilitySettings) {

        PostCountersSettingsSheet(

            work = work,

            onDismiss = { modalState.showVisibilitySettings = false },

            onSave = { hideLikes, hideShares, hideRemixes, hideDownloads, hideSaves ->

                onUpdateVisibility?.invoke(hideLikes, hideShares, hideRemixes, hideDownloads, hideSaves)

            }

        )

    }



    if (modalState.showAboutDialog) {

        AppleDialog(

            title = "About this Post",

            message = "Author: $resolvedDisplayName (@${work.authorUsername})\n" +

                      "Status: ${if (resolvedVerified) "Verified Creator ✓" else "Standard Account"}\n" +

                      "Format: ${work.postType.replaceFirstChar { it.uppercase() }} (${work.aspectRatio})\n" +

                      "Published: ${getTimeAgo(work.timestamp)}\n" +

                      "Post ID: ${work.id}",

            primaryButtonText = "Done",

            onPrimaryClick = { modalState.showAboutDialog = false },

            onDismiss = { modalState.showAboutDialog = false }

        )

    }



    if (modalState.showAnalyticsModal) {

        OwnerAnalyticsModal(

            work = work,

            onDismiss = { modalState.showAnalyticsModal = false }

        )

    }



    if (modalState.showEditModal) {

        EditPostModal(

            work = work,

            onDismiss = { modalState.showEditModal = false },

            onSaveEdits = { _, title, desc ->

                modalState.showEditModal = false

                if (isOwner) {

                    onEditWork(work.id, title, desc)

                }

            }

        )

    }



    if (modalState.showCreatorProfileModal) {

        val totalCreatorRemixes = maxOf(work.remixCount, 1)

        val profileInfo = CreatorProfileInfo(

            id = work.creatorId,

            name = resolvedDisplayName,

            username = work.authorUsername,

            verified = resolvedVerified,

            avatarUrl = resolvedAvatarUrl.takeIf { it.isNotBlank() },

            initials = (if (resolvedDisplayName.isNotBlank()) resolvedDisplayName else work.authorUsername).take(2).uppercase(),

            roleTitle = if (work.postType.equals("video", ignoreCase = true) || work.aspectRatio == "9:16") "Motion Director" else "Visual Creator",

            bio = "Creating procedural shaders and visual studies on ChromaStudio.",

            followers = "${(work.likesCount * 3 + 1200) / 1000}.${((work.likesCount * 3) % 1000) / 100}K",

            following = "342",

            totalRemixes = totalCreatorRemixes,

            isFollowing = isFollowingCreator

        )

        CreatorProfileModal(

            profile = profileInfo,

            creatorPosts = listOf(work),

            onToggleFollow = {

                onToggleFollowCreator?.invoke()

            },

            onViewFullProfile = {

                onAuthorClick(work.creatorId)

            },

            onDismiss = { modalState.showCreatorProfileModal = false }

        )

    }



    if (modalState.showBlockConfirm) {
        val blockScope = rememberCoroutineScope()
        AppleDialog(

            title = "Block @${work.authorUsername}?",

            message = "They won't be able to message you or interact with your creations. You can unblock them at any time in Settings.",

            primaryButtonText = "Block User",

            primaryIsDestructive = true,

            onPrimaryClick = {
                modalState.showBlockConfirm = false
                val myUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                val targetUid = work.creatorId
                if (!myUid.isNullOrBlank() && targetUid.isNotBlank() && myUid != targetUid) {
                    blockScope.launch(Dispatchers.IO) {
                        try {
                            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("users")
                                .document(myUid)
                                .update("blockedUserIds", com.google.firebase.firestore.FieldValue.arrayUnion(targetUid))
                                .await()
                            if (com.chroma.studio.data.mutation.OptimisticFollowManager.isFollowing(targetUid)) {
                                com.chroma.studio.data.DiscoverRepository.getInstance().setFollow(myUid, targetUid, false)
                                com.chroma.studio.data.mutation.OptimisticFollowManager.removeFollowing(targetUid, myUid)
                            }
                            withContext(Dispatchers.Main) {
                                ToastManager.showToast("@${work.authorUsername} has been blocked")
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                ToastManager.showToast("Failed to block user")
                            }
                        }
                    }
                }
            },

            secondaryButtonText = "Cancel",

            onSecondaryClick = { modalState.showBlockConfirm = false },

            onDismiss = { modalState.showBlockConfirm = false }

        )

    }



    if (modalState.showDeleteConfirm) {

        AppleDialog(

            title = "Delete Post?",

            message = "Are you sure you want to delete this post? This action cannot be undone.",

            primaryButtonText = "Delete",

            primaryIsDestructive = true,

            onPrimaryClick = {

                modalState.showDeleteConfirm = false

                if (isOwner) {

                    onDeleteWork(work.id)

                }

            },

            secondaryButtonText = "Cancel",

            onSecondaryClick = { modalState.showDeleteConfirm = false },

            onDismiss = { modalState.showDeleteConfirm = false }

        )

    }

}



private data class CachedAuthorProfile(val avatarUrl: String, val username: String, val displayName: String, val verified: Boolean)

private val postAuthorProfileCache = java.util.concurrent.ConcurrentHashMap<String, CachedAuthorProfile>()



@Composable

fun FeedPostCard(

    work: DiscoverPost,

    isLiked: Boolean,

    isSaved: Boolean = false,

    isFollowingCreator: Boolean = false,

    isInViewport: Boolean = false,

    isFeedMuted: Boolean = true,

    onToggleFeedMute: (() -> Unit)? = null,

    onToggleFollowCreator: (() -> Unit)? = null,

    onShowGuidelines: (() -> Unit)? = null,

    onShowToast: ((String) -> Unit)? = null,

    repository: WorkRepository,

    onRequireLogin: () -> Unit = {},

    onLikeClick: () -> Unit = {},

    onForceLike: (() -> Unit)? = null,

    onAuthorClick: (String) -> Unit = {},

    onDownloadClick: () -> Unit = {},

    onRemixClick: () -> Unit = {},

    onRemixWork: ((DiscoverPost) -> Unit)? = null,

    onDeleteWork: (String) -> Unit,

    onArchiveWork: ((String) -> Unit)? = null,

    onEditWork: (String, String, String) -> Unit,

    onNavigateToOriginal: (String, String) -> Unit,

    onShareClick: (() -> Unit)? = null,

    onSaveClick: (() -> Unit)? = null,

    onReportClick: ((String) -> Unit)? = null,

    onMentionClick: ((String) -> Unit)? = null,

    onTagClick: ((String) -> Unit)? = null,

    onFlashVideoClick: ((String) -> Unit)? = null,

    onUseAudioClick: (() -> Unit)? = null,

    onUpdateVisibility: ((hideLikes: Boolean, hideShares: Boolean, hideRemixes: Boolean, hideDownloads: Boolean, hideSaves: Boolean) -> Unit)? = null

) {

    val context = androidx.compose.ui.platform.LocalContext.current

    val colors = LocalOscellionColors.current

    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    val isOwner = !currentUserId.isNullOrBlank() && currentUserId == work.creatorId



    val modalState = remember(work.id, isOwner) { FeedPostModalState(isOwner) }



    val doubleTapLikeState = rememberDoubleTapLikeState()

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val mediaSlides = remember(work.id, work.imageUrls, work.workUrls, work.imageUrl, work.jsonUrl) {

        resolvePostMediaSlides(work)

    }

    val pagerState = rememberPagerState {

        mediaSlides.size.coerceAtLeast(1)

    }



    var resolvedAvatarUrl by remember(work.id) { mutableStateOf(work.authorAvatarUrl) }

    var resolvedDisplayName by remember(work.id) { mutableStateOf(if (work.authorDisplayName.isNotBlank()) work.authorDisplayName else work.authorUsername) }

    var resolvedUsername by remember(work.id) { mutableStateOf(work.authorUsername) }

    var resolvedVerified by remember(work.id) { mutableStateOf(work.authorVerified) }

    var showCommentsSheet by remember(work.id) { mutableStateOf(false) }

    var localCommentCountDelta by remember(work.id) { mutableIntStateOf(0) }

    // Always sync latest original profile avatar, name, username & verified badge from users/{creatorId}
    LaunchedEffect(work.creatorId, work.authorAvatarUrl, work.authorVerified) {
        if (work.creatorId.isNotBlank()) {
            val cached = postAuthorProfileCache[work.creatorId]
            if (cached != null) {
                if (cached.avatarUrl.isNotBlank()) resolvedAvatarUrl = cached.avatarUrl
                if (cached.username.isNotBlank()) resolvedUsername = cached.username
                if (cached.displayName.isNotBlank()) resolvedDisplayName = cached.displayName
                resolvedVerified = cached.verified
                return@LaunchedEffect
            }
            try {
                val doc = FirebaseFirestore.getInstance().collection("users").document(work.creatorId).get().await()
                val authUser = FirebaseAuth.getInstance().currentUser
                val isCurrentAuthUser = authUser != null && authUser.uid == work.creatorId

                val fetchedAvatar = doc.getString("avatarUrl")
                    ?.takeIf { it.isNotBlank() }
                    ?: if (isCurrentAuthUser) authUser?.photoUrl?.toString().orEmpty() else ""

                val emailPrefix = if (isCurrentAuthUser) authUser?.email?.substringBefore("@").orEmpty() else ""
                val fetchedUsername = doc.getString("username")
                    ?.takeIf { it.isNotBlank() }
                    ?: emailPrefix

                val fetchedDisplay = doc.getString("displayName")
                    ?.takeIf { it.isNotBlank() }
                    ?: if (isCurrentAuthUser) authUser?.displayName.orEmpty() else ""

                val isVerified = doc.getBoolean("verified") ?: resolvedVerified

                if (fetchedAvatar.isNotBlank()) {
                    resolvedAvatarUrl = fetchedAvatar
                }
                if (fetchedUsername.isNotBlank()) {
                    resolvedUsername = fetchedUsername
                }
                if (fetchedDisplay.isNotBlank()) {
                    resolvedDisplayName = fetchedDisplay
                } else if (resolvedDisplayName.isBlank()) {
                    resolvedDisplayName = fetchedUsername.ifBlank { "Chroma Creator" }
                }
                resolvedVerified = isVerified
                postAuthorProfileCache[work.creatorId] = CachedAuthorProfile(
                    resolvedAvatarUrl,
                    resolvedUsername,
                    resolvedDisplayName,
                    resolvedVerified
                )
            } catch (_: Exception) {}
        }
    }



    val isRemixPost = !work.remixedFromAuthorUsername.isNullOrEmpty()

    val creatorPresence = com.chroma.studio.data.OnlineStatusManager.rememberUserPresence(work.creatorId)
    val isCreatorOnline = creatorPresence.online

    val cardScope = rememberCoroutineScope()
    val discoverRepo = remember { com.chroma.studio.data.DiscoverRepository.getInstance() }
    var localCollabs by remember(work.id, work.collaborators) { mutableStateOf(work.collaborators) }
    var localPendingCollabIds by remember(work.id, work.pendingCollaboratorIds) { mutableStateOf(work.pendingCollaboratorIds) }
    var localAcceptedCollabIds by remember(work.id, work.collaboratorIds) { mutableStateOf(work.collaboratorIds) }
    var isRespondingCollab by remember(work.id) { mutableStateOf(false) }
    var showCollabSheet by remember(work.id) { mutableStateOf(false) }
    var showAudioDetailModal by remember(work.id) { mutableStateOf(false) }
    var showStopSharingConfirm by remember(work.id) { mutableStateOf(false) }
    var showManageCollabPicker by remember(work.id) { mutableStateOf(false) }

    val acceptedCollaborators = remember(localCollabs, localAcceptedCollabIds) {
        com.chroma.studio.model.resolveAcceptedCollaborators(localCollabs, localAcceptedCollabIds)
    }
    val isPendingInvitee = !currentUserId.isNullOrBlank() && localPendingCollabIds.contains(currentUserId)
    val isAcceptedCollaborator = !currentUserId.isNullOrBlank() && localAcceptedCollabIds.contains(currentUserId)

    // Instagram-style Photo / Work Post Background Music Autoplay & Clip Looping
    val hasVideoSlide = remember(work, mediaSlides) {
        isVideoPost(work) || mediaSlides.any { it is PostMediaSlide.VideoSlide }
    }
    val postMusicStreamUrl = remember(work.musicAudioUrl) {
        com.chroma.studio.data.normalizeMusicStreamUrl(work.musicAudioUrl)
    }
    val hasPhotoMusic = !hasVideoSlide && postMusicStreamUrl.isNotBlank()
    val clipStartMs = remember(work.musicStartSec) { (work.musicStartSec * 1000L).coerceAtLeast(0L) }
    val clipEndMs = remember(work.musicStartSec, work.musicDurationSec) {
        if (work.musicDurationSec > 0) clipStartMs + (work.musicDurationSec * 1000L) else 0L
    }
    var isPhotoMusicPlaying by remember(work.id, postMusicStreamUrl) { mutableStateOf(false) }
    var userPausedPhotoMusic by remember(work.id, postMusicStreamUrl) { mutableStateOf(false) }
    var manualPhotoMusicRequested by remember(work.id, postMusicStreamUrl) { mutableStateOf(false) }
    val photoMusicPlayer = remember(work.id, postMusicStreamUrl, hasPhotoMusic) {
        if (!hasPhotoMusic) null
        else androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            volume = if (isFeedMuted) 0f else 1f
        }
    }
    val photoLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var isAppResumed by remember { mutableStateOf(true) }

    DisposableEffect(photoLifecycleOwner, photoMusicPlayer) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    isAppResumed = false
                    try {
                        photoMusicPlayer?.playWhenReady = false
                        photoMusicPlayer?.pause()
                    } catch (_: Throwable) {}
                }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    isAppResumed = true
                }
                else -> {}
            }
        }
        photoLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            photoLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(photoMusicPlayer) {
        val p = photoMusicPlayer
        val listener = if (p != null) {
            object : androidx.media3.common.Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPhotoMusicPlaying = playing
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    isPhotoMusicPlaying = false
                }
            }
        } else null
        if (p != null && listener != null) p.addListener(listener)
        onDispose {
            if (p != null) {
                if (listener != null) p.removeListener(listener)
                try {
                    p.stop()
                    p.release()
                } catch (_: Throwable) {}
            }
        }
    }

    LaunchedEffect(isInViewport) {
        if (!isInViewport) {
            userPausedPhotoMusic = false
            manualPhotoMusicRequested = false
        }
    }

    LaunchedEffect(isFeedMuted, manualPhotoMusicRequested, photoMusicPlayer) {
        val p = photoMusicPlayer ?: return@LaunchedEffect
        p.volume = if (isFeedMuted && !manualPhotoMusicRequested) 0f else 1f
    }

    LaunchedEffect(
        photoMusicPlayer,
        isInViewport,
        manualPhotoMusicRequested,
        userPausedPhotoMusic,
        showAudioDetailModal,
        modalState.showMenu,
        isAppResumed,
        postMusicStreamUrl
    ) {
        val p = photoMusicPlayer ?: return@LaunchedEffect
        val shouldPlay = (isInViewport || manualPhotoMusicRequested) &&
            !userPausedPhotoMusic &&
            !showAudioDetailModal &&
            !modalState.showMenu &&
            isAppResumed
        if (shouldPlay) {
            if (isInViewport && !manualPhotoMusicRequested) {
                kotlinx.coroutines.delay(150L)
            }
            if (!isAppResumed || showAudioDetailModal || modalState.showMenu || userPausedPhotoMusic) {
                return@LaunchedEffect
            }
            try {
                if (p.currentMediaItem?.localConfiguration?.uri?.toString() != postMusicStreamUrl) {
                    p.setMediaItem(androidx.media3.common.MediaItem.fromUri(postMusicStreamUrl), clipStartMs)
                    p.prepare()
                } else if (p.playbackState == androidx.media3.common.Player.STATE_IDLE ||
                    p.playbackState == androidx.media3.common.Player.STATE_ENDED
                ) {
                    p.prepare()
                    p.seekTo(clipStartMs)
                } else if (clipEndMs > clipStartMs && (p.currentPosition < clipStartMs || p.currentPosition >= clipEndMs)) {
                    p.seekTo(clipStartMs)
                }
                p.volume = if (isFeedMuted && !manualPhotoMusicRequested) 0f else 1f
                p.playWhenReady = true
                p.play()
            } catch (_: Throwable) {}
        } else {
            try {
                p.playWhenReady = false
                p.pause()
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(isPhotoMusicPlaying, clipStartMs, clipEndMs, photoMusicPlayer) {
        val p = photoMusicPlayer ?: return@LaunchedEffect
        if (!isPhotoMusicPlaying || clipEndMs <= clipStartMs) return@LaunchedEffect
        while (isPhotoMusicPlaying) {
            kotlinx.coroutines.delay(200L)
            val pos = p.currentPosition
            if (pos >= clipEndMs || pos < clipStartMs - 400L) {
                try {
                    p.seekTo(clipStartMs)
                } catch (_: Throwable) {}
            }
        }
    }

    val handleTogglePhotoMusicMute: () -> Unit = {
        userPausedPhotoMusic = false
        onToggleFeedMute?.invoke()
    }

    val handleTogglePhotoMusicPlayPause: () -> Unit = {
        val p = photoMusicPlayer
        if (p != null) {
            if (isPhotoMusicPlaying) {
                userPausedPhotoMusic = true
                manualPhotoMusicRequested = false
                try {
                    p.playWhenReady = false
                    p.pause()
                } catch (_: Throwable) {}
            } else {
                userPausedPhotoMusic = false
                manualPhotoMusicRequested = true
                if (isFeedMuted) {
                    onToggleFeedMute?.invoke()
                }
                p.volume = 1f
                try {
                    if (p.currentMediaItem?.localConfiguration?.uri?.toString() != postMusicStreamUrl) {
                        p.setMediaItem(androidx.media3.common.MediaItem.fromUri(postMusicStreamUrl), clipStartMs)
                        p.prepare()
                    } else {
                        p.seekTo(clipStartMs)
                    }
                    p.playWhenReady = true
                    p.play()
                } catch (_: Throwable) {}
            }
        }
    }

    val postCardBg = if (colors.isDark) Color(0xFF000000) else Color.White

    Column(

        modifier = Modifier

            .fillMaxWidth()

            .background(postCardBg)

            .padding(top = 2.dp)

    ) {

        if (isPendingInvitee && currentUserId != null) {
            com.chroma.studio.ui.components.PendingCollabReviewStrip(
                creatorHandle = resolvedUsername,
                isProcessing = isRespondingCollab,
                onAccept = {
                    isRespondingCollab = true
                    cardScope.launch {
                        val ok = discoverRepo.respondToCollabInvite(work.id, accept = true)
                        if (ok) {
                            val nextState = com.chroma.studio.model.applyCollabInviteResponse(
                                participants = localCollabs,
                                pendingIds = localPendingCollabIds,
                                acceptedIds = localAcceptedCollabIds,
                                responderUid = currentUserId,
                                accept = true
                            )
                            localCollabs = nextState.collaborators
                            localPendingCollabIds = nextState.pendingCollaboratorIds
                            localAcceptedCollabIds = nextState.collaboratorIds
                            onShowToast?.invoke("Joined collaboration!")
                        } else {
                            onShowToast?.invoke("Could not accept invite")
                        }
                        isRespondingCollab = false
                    }
                },
                onDecline = {
                    isRespondingCollab = true
                    cardScope.launch {
                        val ok = discoverRepo.respondToCollabInvite(work.id, accept = false)
                        if (ok) {
                            val nextState = com.chroma.studio.model.applyCollabInviteResponse(
                                participants = localCollabs,
                                pendingIds = localPendingCollabIds,
                                acceptedIds = localAcceptedCollabIds,
                                responderUid = currentUserId,
                                accept = false
                            )
                            localCollabs = nextState.collaborators
                            localPendingCollabIds = nextState.pendingCollaboratorIds
                            localAcceptedCollabIds = nextState.collaboratorIds
                            onShowToast?.invoke("Invite declined")
                        }
                        isRespondingCollab = false
                    }
                }
            )
        }

        // 1. POST HEADER

        FeedPostHeader(

            displayName = resolvedDisplayName,

            avatarUrl = resolvedAvatarUrl,

            username = resolvedUsername,

            timestamp = work.timestamp,

            verified = resolvedVerified,

            verifiedTone = work.authorVerifiedTone,

            authorId = work.creatorId,

            isRemixPost = isRemixPost,

            remixedFromAuthorUsername = work.remixedFromAuthorUsername,

            isOwner = isOwner,

            isFollowingCreator = isFollowingCreator,

            isOnline = isCreatorOnline,

            acceptedCollaborators = acceptedCollaborators,

            onAvatarClick = { modalState.showCreatorProfileModal = true },

            onCollabClick = { showCollabSheet = true },

            onRemixTagClick = { modalState.showOriginalPostModal = true },

            onToggleFollowCreator = onToggleFollowCreator,

            onOptionsClick = { modalState.showMenu = true }

        )



        // 2. MEDIA VIEWPORT: Strictly WITHOUT corner radius (RectangleShape)

        val parsedRatio = parseAspectRatio(work.aspectRatio, work.postType)

        val isVertical = parsedRatio <= 9f / 16f || work.aspectRatio.trim() == "9:16" || (isVideoPost(work) && parsedRatio < 0.75f)



        if (isVertical) {

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {

                val cardWidthDp = maxWidth

                val clampedHeightDp = minOf(cardWidthDp * (1f / parsedRatio.coerceAtLeast(0.5f)), 540.dp)

                PostMediaCarousel(

                    work = work,

                    slides = mediaSlides,

                    pagerState = pagerState,

                    repository = repository,

                    colors = colors,

                    doubleTapLikeState = doubleTapLikeState,

                    onVideoClick = if (isVideoPost(work) || mediaSlides.any { it is PostMediaSlide.VideoSlide }) { { onFlashVideoClick?.invoke(work.id) } } else null,

                    isInViewport = isInViewport,

                    isFeedMuted = isFeedMuted,

                    onToggleFeedMute = onToggleFeedMute,

                    hasAttachedMusic = hasPhotoMusic,

                    onToggleMusicMute = handleTogglePhotoMusicMute,

                    onDoubleTap = { offset ->

                        val uid = FirebaseAuth.getInstance().currentUser?.uid

                        if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                            onRequireLogin()

                        } else {

                            if (onForceLike != null) {

                                onForceLike()

                            } else if (!isLiked) {

                                onLikeClick()

                            }

                        }

                        doubleTapLikeState.trigger(offset)

                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)

                    },

                    modifier = Modifier

                        .fillMaxWidth()

                        .height(clampedHeightDp)

                )

            }

        } else {

            PostMediaCarousel(

                work = work,

                slides = mediaSlides,

                pagerState = pagerState,

                repository = repository,

                colors = colors,

                doubleTapLikeState = doubleTapLikeState,

                onVideoClick = if (isVideoPost(work) || mediaSlides.any { it is PostMediaSlide.VideoSlide }) { { onFlashVideoClick?.invoke(work.id) } } else null,

                isInViewport = isInViewport,

                isFeedMuted = isFeedMuted,

                onToggleFeedMute = onToggleFeedMute,

                hasAttachedMusic = hasPhotoMusic,

                onToggleMusicMute = handleTogglePhotoMusicMute,

                onDoubleTap = { offset ->

                    val uid = FirebaseAuth.getInstance().currentUser?.uid

                    if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {

                        onRequireLogin()

                    } else {

                        if (onForceLike != null) {

                            onForceLike()

                        } else if (!isLiked) {

                            onLikeClick()

                        }

                    }

                    doubleTapLikeState.trigger(offset)

                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)

                },

                modifier = Modifier

                    .fillMaxWidth()

                    .aspectRatio(parsedRatio)

            )

        }



        // 3. ACTION BUTTONS ROW

        FeedPostActionRow(

            work = work,

            isLiked = isLiked,

            isSaved = isSaved,

            currentUserId = currentUserId,

            onRequireLogin = onRequireLogin,

            onLikeClick = onLikeClick,

            localCommentsCountDelta = localCommentCountDelta,

            onCommentClick = { showCommentsSheet = true },

            onRemixClick = onRemixClick,

            onRemixWork = onRemixWork,

            onDownloadClick = onDownloadClick,

            onSaveClick = onSaveClick,

            onShareClick = onShareClick

        )



        // 4. METADATA: Title, Description, Tags, Mentions

        FeedPostMetadata(

            work = work,

            onTagClick = onTagClick,

            onMentionClick = onMentionClick,

            onAuthorClick = onAuthorClick,

            onMusicClick = { showAudioDetailModal = true },

            externalIsMusicPlaying = if (hasPhotoMusic) isPhotoMusicPlaying else null,

            onToggleExternalMusicPlayPause = if (hasPhotoMusic) handleTogglePhotoMusicPlayPause else null

        )



        Spacer(Modifier.height(4.dp))

        HorizontalDivider(

            thickness = 0.5.dp,

            color = if (colors.isDark) Color(0xFF24242A) else Color(0xFFE5E5EA)

        )

    }



    // MODALS & DIALOGS

    FeedPostModals(

        work = work,

        isOwner = isOwner,

        modalState = modalState,

        resolvedDisplayName = resolvedDisplayName.ifBlank { resolvedUsername.ifBlank { "Chroma Creator" } },

        resolvedAvatarUrl = resolvedAvatarUrl,

        resolvedVerified = resolvedVerified,

        isFollowingCreator = isFollowingCreator,

        onToggleFollowCreator = onToggleFollowCreator,

        onAuthorClick = onAuthorClick,

        onReportClick = onReportClick,

        onArchiveWork = onArchiveWork,

        onDeleteWork = onDeleteWork,

        onEditWork = onEditWork,

        onShowGuidelines = onShowGuidelines,

        onShowToast = onShowToast,

        onNavigateToOriginal = onNavigateToOriginal,

        onRemixWork = onRemixWork,

        onUpdateVisibility = onUpdateVisibility,

        isAcceptedCollaborator = isAcceptedCollaborator,

        onStopSharing = { showStopSharingConfirm = true },

        onManageCollaborators = { showManageCollabPicker = true }

    )

    if (showCollabSheet) {
        com.chroma.studio.ui.components.CollaboratorsDetailSheet(
            creatorUid = work.creatorId,
            creatorDisplayName = resolvedDisplayName.ifBlank { resolvedUsername },
            creatorUsername = resolvedUsername,
            creatorAvatarUrl = resolvedAvatarUrl,
            creatorVerified = resolvedVerified,
            creatorVerifiedTone = work.authorVerifiedTone,
            collaborators = acceptedCollaborators,
            isCurrentUserCollaborator = isAcceptedCollaborator,
            onStopSharing = { showStopSharingConfirm = true },
            onAuthorClick = onAuthorClick,
            onDismiss = { showCollabSheet = false }
        )
    }

    if (showStopSharingConfirm && currentUserId != null) {
        com.chroma.studio.ui.components.IosAlertDialog(
            title = "Stop Sharing Post?",
            message = "This removes you as a collaborator and removes the post from your profile. It will stay on @${resolvedUsername}'s profile.",
            confirmText = "Stop Sharing",
            isDestructive = true,
            onConfirm = {
                showStopSharingConfirm = false
                cardScope.launch {
                    val ok = discoverRepo.leaveCollab(work.id)
                    if (ok) {
                        val nextState = com.chroma.studio.model.removeCollabParticipant(
                            participants = localCollabs,
                            pendingIds = localPendingCollabIds,
                            acceptedIds = localAcceptedCollabIds,
                            targetUid = currentUserId
                        )
                        localCollabs = nextState.collaborators
                        localAcceptedCollabIds = nextState.collaboratorIds
                        onShowToast?.invoke("Removed from your profile")
                    } else {
                        onShowToast?.invoke("Could not update collaboration")
                    }
                }
            },
            onDismiss = { showStopSharingConfirm = false }
        )
    }

    if (showManageCollabPicker && isOwner && currentUserId != null) {
        com.chroma.studio.ui.components.CollabPickerModalSheet(
            currentUserUid = currentUserId,
            initialSelection = localCollabs,
            repository = discoverRepo,
            onDone = { picked ->
                showManageCollabPicker = false
                val pickedUids = picked.map { it.uid }.toSet()
                val existingUids = localCollabs.map { it.uid }.toSet()
                val added = picked.filter { it.uid !in existingUids }
                val removed = localCollabs.filter { it.uid !in pickedUids }.map { it.uid }
                if (added.isNotEmpty() || removed.isNotEmpty()) {
                    cardScope.launch {
                        val ok = discoverRepo.updateCollaboratorsAsCreator(
                            postId = work.id,
                            addedCollaborators = added,
                            removedUids = removed
                        )
                        if (ok) {
                            val refreshed = discoverRepo.fetchPostById(work.id)
                            if (refreshed != null) {
                                localCollabs = refreshed.collaborators
                                localPendingCollabIds = refreshed.pendingCollaboratorIds
                                localAcceptedCollabIds = refreshed.collaboratorIds
                            }
                            onShowToast?.invoke("Collaborators updated")
                        } else {
                            onShowToast?.invoke("Failed to update collaborators")
                        }
                    }
                }
            },
            onDismiss = { showManageCollabPicker = false }
        )
    }



    if (showCommentsSheet) {

        val previewThumb = work.thumbnailUrl?.takeIf { it.isNotBlank() }

            ?: work.imageUrl?.takeIf { it.isNotBlank() }

            ?: work.imageUrls.firstOrNull().orEmpty()

        com.chroma.studio.ui.components.YouTubeCommentsSheet(

            targetId = work.id,

            targetCommentCount = (work.effectiveCommentsCount + localCommentCountDelta).coerceAtLeast(0),

            creatorId = work.creatorId,

            creatorUsername = resolvedUsername,

            creatorAvatarUrl = resolvedAvatarUrl,

            creatorVerified = resolvedVerified,

            postCaption = work.description.ifBlank { work.title },

            postThumbnailUrl = previewThumb,

            turnOffComments = work.turnOffComments,

            onDismiss = { showCommentsSheet = false },

            onCommentCountChanged = { delta ->

                localCommentCountDelta += delta

            },

            onRequireLogin = onRequireLogin

        )

    }

    if (showAudioDetailModal && !work.musicTrackId.isNullOrBlank()) {
        com.chroma.studio.ui.components.AudioDetailModal(
            trackId = work.musicTrackId,
            fallbackTitle = work.musicTitle,
            fallbackArtist = work.musicArtist,
            fallbackCoverUrl = work.musicCoverUrl,
            fallbackAudioUrl = work.musicAudioUrl,
            onDismiss = { showAudioDetailModal = false },
            onUseAudio = { track ->
                showAudioDetailModal = false
                if (currentUserId != null) {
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
                    if (onUseAudioClick != null) {
                        onUseAudioClick()
                    } else {
                        ToastManager.showToast("Audio selected: ${track.title} — tap Flash or Post to record")
                    }
                } else {
                    onRequireLogin()
                }
            },
            onFlashClick = { clickedFlash ->
                showAudioDetailModal = false
                onFlashVideoClick?.invoke(clickedFlash.id)
            },
            onPostClick = { clickedPost ->
                showAudioDetailModal = false
                if (!clickedPost.creatorId.isBlank()) {
                    onAuthorClick(clickedPost.creatorId)
                }
            }
        )
    }

}



@Composable

fun OwnerAnalyticsModal(

    work: DiscoverPost,

    onDismiss: () -> Unit

) {

    val colors = LocalOscellionColors.current

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

    val totalReach = remember(work.id) {

        work.likesCount * 3 + work.downloadCount * 4 + work.shareCount * 6 + work.remixCount * 8 + 380

    }



    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.cardSurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .imePadding()
        ) {

            Column(modifier = Modifier.padding(18.dp)) {

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.SpaceBetween,

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column {

                        Text(

                            text = "OWNER TELEMETRY & ANALYTICS",

                            fontSize = 10.5.sp,

                            fontWeight = FontWeight.Bold,

                            color = Color(0xFF0381FE),

                            letterSpacing = 0.5.sp

                        )

                        Text(

                            text = "${work.title.ifBlank { "Artwork" }} (${work.aspectRatio})",

                            fontSize = 13.5.sp,

                            fontWeight = FontWeight.Bold,

                            color = colors.textMain,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                    }

                    IconButton(

                        onClick = onDismiss,

                        modifier = Modifier.size(28.dp)

                    ) {

                        Icon(

                            imageVector = Lucide.X,

                            contentDescription = "Close Analytics",

                            tint = colors.textMain,

                            modifier = Modifier.size(15.dp)

                        )

                    }

                }



                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

                Spacer(modifier = Modifier.height(12.dp))



                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(8.dp)

                ) {

                    Column(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(14.dp))

                            .background(if (colors.isDark) Color(0xFF252528) else Color(0xFFF8FAFC), RoundedCornerShape(14.dp))

                            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))

                            .padding(10.dp)

                    ) {

                        Text("TOTAL REACH", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E8E93))

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(numberFormat.format(totalReach), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.textMain)

                        Text("+18.4% vs avg", fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.SemiBold)

                    }

                    Column(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(14.dp))

                            .background(if (colors.isDark) Color(0xFF1E3A8A).copy(alpha = 0.25f) else Color(0xFFEFF6FF), RoundedCornerShape(14.dp))

                            .border(1.dp, Color(0xFF0381FE).copy(alpha = 0.4f), RoundedCornerShape(14.dp))

                            .padding(10.dp)

                    ) {

                        Text("REMIX FORKS", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0381FE))

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(numberFormat.format(work.remixCount), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0381FE))

                        Text("High lineage velocity", fontSize = 10.sp, color = Color(0xFF8E8E93))

                    }

                }



                Spacer(modifier = Modifier.height(8.dp))



                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(8.dp)

                ) {

                    Column(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(14.dp))

                            .background(if (colors.isDark) Color(0xFF252528) else Color(0xFFF8FAFC), RoundedCornerShape(14.dp))

                            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))

                            .padding(10.dp)

                    ) {

                        Text("LIKES & REACTIONS", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E8E93))

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(numberFormat.format(work.likesCount), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE11D48))

                        Text("Double-tap rate 64%", fontSize = 10.sp, color = Color(0xFF8E8E93))

                    }

                    Column(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(14.dp))

                            .background(if (colors.isDark) Color(0xFF252528) else Color(0xFFF8FAFC), RoundedCornerShape(14.dp))

                            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))

                            .padding(10.dp)

                    ) {

                        Text("ASSET DOWNLOADS", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E8E93))

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(numberFormat.format(work.downloadCount), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.textMain)

                        Text("4K source & stems", fontSize = 10.sp, color = Color(0xFF8E8E93))

                    }

                }



                Spacer(modifier = Modifier.height(14.dp))

                Box(

                    modifier = Modifier

                        .fillMaxWidth()

                        .clip(RoundedCornerShape(10.dp))

                        .background(if (colors.isDark) Color.White else Color(0xFF0F172A))

                        .clickable { onDismiss() }

                        .padding(vertical = 11.dp),

                    contentAlignment = Alignment.Center

                ) {

                    Text(

                        "Close Telemetry",

                        fontSize = 13.sp,

                        fontWeight = FontWeight.SemiBold,

                        color = if (colors.isDark) Color.Black else Color.White

                    )

                }

            }

        }

    }

}



@Composable

fun EditPostModal(

    work: DiscoverPost,

    onDismiss: () -> Unit,

    onSaveEdits: (ratio: String, title: String, desc: String) -> Unit

) {

    val colors = LocalOscellionColors.current

    var selectedRatio by remember { mutableStateOf(work.aspectRatio.ifBlank { "4:3" }) }

    var titleText by remember { mutableStateOf(work.title) }

    var descText by remember { mutableStateOf(work.description) }

    val ratios = listOf("1:1", "4:3", "5:4", "16:9", "9:16")



    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.cardSurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
        ) {

            Column(modifier = Modifier.padding(18.dp)) {

                Text("Edit Post & Frame Ratio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textMain)

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

                Spacer(modifier = Modifier.height(10.dp))



                Text("Aspect Ratio", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)

                Spacer(modifier = Modifier.height(6.dp))

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(6.dp)

                ) {

                    ratios.forEach { ratio ->

                        val isSelected = selectedRatio == ratio

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) colors.primary else colors.inputBg)
                                .clickable { selectedRatio = ratio }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {

                            Text(

                                text = ratio,

                                fontSize = 11.5.sp,

                                fontWeight = FontWeight.SemiBold,

                                color = if (isSelected) Color.White else colors.textMain

                            )

                        }

                    }

                }



                Spacer(modifier = Modifier.height(10.dp))

                Text("Title", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)

                Spacer(modifier = Modifier.height(4.dp))

                BasicTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = colors.textMain),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.inputBg, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("Description", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)

                Spacer(modifier = Modifier.height(4.dp))

                BasicTextField(
                    value = descText,
                    onValueChange = { descText = it },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = colors.textMain),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.inputBg, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.inputBg)
                            .clickable { onDismiss() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        Text("Cancel", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)

                    }

                    Box(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(10.dp))

                            .background(Color(0xFF0381FE))

                            .clickable { onSaveEdits(selectedRatio, titleText, descText) }

                            .padding(vertical = 10.dp),

                        contentAlignment = Alignment.Center

                    ) {

                        Text("Save Changes", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)

                    }

                }

            }

        }

    }

}



@Composable

fun CreatorProfileModal(

    profile: CreatorProfileInfo,

    creatorPosts: List<DiscoverPost>,

    onToggleFollow: () -> Unit,

    onViewFullProfile: () -> Unit,

    onDismiss: () -> Unit

) {

    val colors = LocalOscellionColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.cardSurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
        ) {

            Column(modifier = Modifier.padding(18.dp)) {

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.SpaceBetween,

                    verticalAlignment = Alignment.Top

                ) {

                    Row(verticalAlignment = Alignment.CenterVertically) {

                        if (!profile.avatarUrl.isNullOrBlank()) {

                            IosAvatarView(

                                name = profile.name,

                                avatarUrl = profile.avatarUrl,

                                size = 48.dp

                            )

                        } else {

                            Box(

                                modifier = Modifier

                                    .size(48.dp)

                                    .clip(CircleShape)

                                    .background(profile.avatarColor)

                                    .border(1.5.dp, colors.glassBorder, CircleShape),

                                contentAlignment = Alignment.Center

                            ) {

                                Text(profile.initials, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)

                            }

                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {

                                Text(profile.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textMain)

                                if (profile.verified) ScallopedVerifiedBadge()

                            }

                            Text("@${profile.username.removePrefix("@")}", fontSize = 11.5.sp, color = Color(0xFF8E8E93))

                            Text(profile.roleTitle, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF0381FE))

                        }

                    }

                    IconButton(

                        onClick = onDismiss,

                        modifier = Modifier.size(28.dp)

                    ) {

                        Icon(Lucide.X, contentDescription = "Close Profile", tint = colors.textMain, modifier = Modifier.size(18.dp))

                    }

                }



                Spacer(modifier = Modifier.height(10.dp))

                Text(profile.bio, fontSize = 11.5.sp, color = colors.textMain.copy(alpha = 0.8f), lineHeight = 16.sp)

                Spacer(modifier = Modifier.height(12.dp))



                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .clip(RoundedCornerShape(14.dp))

                        .background(if (colors.isDark) Color(0xFF252528) else Color(0xFFF8FAFC), RoundedCornerShape(14.dp))

                        .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))

                        .padding(vertical = 8.dp),

                    horizontalArrangement = Arrangement.SpaceEvenly

                ) {

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {

                        Text(profile.followers, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textMain)

                        Text("Followers", fontSize = 10.sp, color = Color(0xFF8E8E93))

                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {

                        Text(profile.following, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textMain)

                        Text("Following", fontSize = 10.sp, color = Color(0xFF8E8E93))

                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {

                        Text("${profile.totalRemixes}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0381FE))

                        Text("Remixes", fontSize = 10.sp, color = Color(0xFF8E8E93))

                    }

                }



                Spacer(modifier = Modifier.height(12.dp))

                Text("PUBLISHED STUDIO WORKS (${creatorPosts.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E8E93))

                Spacer(modifier = Modifier.height(6.dp))

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(6.dp)

                ) {

                    val previewItems = creatorPosts.take(3)

                    if (previewItems.isEmpty()) {

                        Box(

                            modifier = Modifier

                                .fillMaxWidth()

                                .height(64.dp)

                                .clip(RoundedCornerShape(12.dp))

                                .background(if (colors.isDark) Color(0xFF252528) else Color(0xFFF8FAFC), RoundedCornerShape(12.dp))

                                .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp)),

                            contentAlignment = Alignment.Center

                        ) {

                            Text("No public works yet", fontSize = 11.sp, color = Color(0xFF8E8E93))

                        }

                    } else {

                        previewItems.forEach { workItem ->

                            Box(

                                modifier = Modifier

                                    .weight(1f)

                                    .height(64.dp)

                                    .clip(RoundedCornerShape(12.dp))

                                    .background(

                                        Brush.linearGradient(

                                            listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))

                                        ),

                                        RoundedCornerShape(12.dp)

                                    )

                                    .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))

                                    .padding(6.dp)

                            ) {

                                if (!workItem.imageUrl.isNullOrBlank()) {

                                    AsyncImage(

                                        model = workItem.imageUrl,

                                        contentDescription = null,

                                        modifier = Modifier.fillMaxSize(),

                                        contentScale = ContentScale.Crop

                                    )

                                }

                                Box(

                                    modifier = Modifier

                                        .align(Alignment.BottomStart)

                                        .background(Color.Black.copy(alpha = 0.6f))

                                        .padding(horizontal = 4.dp, vertical = 2.dp)

                                ) {

                                    Text(

                                        text = workItem.aspectRatio.ifBlank { "4:3" },

                                        fontSize = 9.sp,

                                        fontWeight = FontWeight.Bold,

                                        color = Color.White

                                    )

                                }

                            }

                        }

                    }

                }



                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {

                    Box(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(10.dp))

                            .background(if (profile.isFollowing) colors.glassBgHover else colors.primary)

                            .border(0.5.dp, if (profile.isFollowing) colors.glassBorder else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))

                            .clickable { onToggleFollow() }

                            .padding(vertical = 10.dp),

                        contentAlignment = Alignment.Center

                    ) {

                        Text(

                            text = if (profile.isFollowing) "Following" else "Follow",

                            fontSize = 12.5.sp,

                            fontWeight = FontWeight.SemiBold,

                            color = if (profile.isFollowing) colors.textMain else Color.White

                        )

                    }



                    Box(

                        modifier = Modifier

                            .weight(1f)

                            .clip(RoundedCornerShape(10.dp))

                            .background(colors.glassBgHover)

                            .border(0.5.dp, colors.glassBorder, RoundedCornerShape(10.dp))

                            .clickable {

                                onDismiss()

                                onViewFullProfile()

                            }

                            .padding(vertical = 10.dp),

                        contentAlignment = Alignment.Center

                    ) {

                        Text(

                            text = "View Full Profile",

                            fontSize = 12.5.sp,

                            fontWeight = FontWeight.SemiBold,

                            color = colors.textMain

                        )

                    }

                }

            }

        }

    }

}



@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun PostOptionsDrawerSheet(

    work: DiscoverPost,

    isOwner: Boolean,

    onDismiss: () -> Unit,

    onInterested: () -> Unit,

    onNotInterested: () -> Unit,

    onViewProfile: () -> Unit,

    onAboutPost: () -> Unit,

    onReport: () -> Unit,

    onBlockUser: () -> Unit,

    onCounterPrivacy: () -> Unit,

    onEditPost: () -> Unit,

    onViewAnalytics: () -> Unit,

    onArchive: () -> Unit,

    onDeletePost: () -> Unit,

    onOpenGuidelines: (() -> Unit)? = null,

    onShowToast: ((String) -> Unit)? = null,

    isAcceptedCollaborator: Boolean = false,

    onStopSharing: () -> Unit = {},

    onManageCollaborators: () -> Unit = {}

) {

    val colors = LocalOscellionColors.current

    val clipboardManager = LocalClipboardManager.current



    ModalBottomSheet(

        onDismissRequest = onDismiss,

        containerColor = colors.bg.copy(alpha = 0.98f),

        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),

        dragHandle = {

            Box(

                modifier = Modifier

                    .padding(vertical = 12.dp)

                    .width(38.dp)

                    .height(4.dp)

                    .clip(RoundedCornerShape(2.dp))

                    .background(Color.Gray.copy(alpha = 0.4f))

            )

        },

        windowInsets = WindowInsets(0.dp)

    ) {

        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 20.dp)

                .navigationBarsPadding()

                .padding(bottom = 16.dp)

        ) {

            Row(

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(bottom = 12.dp),

                horizontalArrangement = Arrangement.SpaceBetween,

                verticalAlignment = Alignment.CenterVertically

            ) {

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IosAvatarView(
                        name = work.authorDisplayName.ifBlank { work.authorUsername.ifBlank { "Creator" } },
                        avatarUrl = work.authorAvatarUrl,
                        size = 36.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isOwner) "Manage Post" else work.authorDisplayName.ifBlank { work.authorUsername.ifBlank { "Creator" } },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (work.authorVerified) {
                                ScallopedVerifiedBadge(
                                    size = 14.dp,
                                    tone = work.authorVerifiedTone
                                )
                            }
                        }

                        Spacer(Modifier.height(1.dp))

                        Text(
                            text = if (isOwner) "@${work.authorUsername.ifBlank { "creator" }} · Your post" else "@${work.authorUsername.ifBlank { "creator" }}",
                            fontSize = 11.5.sp,
                            color = if (isOwner) Color(0xFF0381FE) else Color(0xFF8E8E93),
                            fontWeight = if (isOwner) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }



                // Top Corner "X" Close Button

                Box(

                    modifier = Modifier

                        .size(30.dp)

                        .clip(CircleShape)

                        .background(if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))

                        .clickable { onDismiss() },

                    contentAlignment = Alignment.Center

                ) {

                    Icon(

                        imageVector = Lucide.X,

                        contentDescription = "Close",

                        tint = colors.textMuted,

                        modifier = Modifier.size(16.dp)

                    )

                }

            }



            HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)



            if (!isOwner) {

                DrawerActionItem(

                    icon = Lucide.Copy,

                    title = "Copy Post Link",

                    subtitle = "Share link to this artwork with other creators",

                    onClick = {

                        clipboardManager.setText(AnnotatedString("https://oscellion.vercel.app/post/${work.id}"))

                        onShowToast?.invoke("Post link copied to clipboard")

                        onDismiss()

                    }

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = ChromaIcons.HeartFilled,

                    title = "Interested",

                    subtitle = "Show more creations like this in your feed",

                    onClick = onInterested

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.X,

                    title = "Not Interested",

                    subtitle = "Show fewer creations like this in your feed",

                    onClick = onNotInterested

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.User,

                    title = "View Profile",

                    subtitle = "See creator works, Flash videos & bio",

                    onClick = onViewProfile

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Info,

                    title = "About this post",

                    subtitle = "Creation date, format ratio & verification details",

                    onClick = onAboutPost

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.ShieldCheck,

                    title = "Community Standards & Guidelines",

                    subtitle = "Remix rights, procedural shader licensing & safety code",

                    onClick = {

                        onDismiss()

                        onOpenGuidelines?.invoke()

                    }

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Flag,

                    title = "Report",

                    subtitle = "Flag this post for review",

                    tint = Color(0xFFFF9500),

                    onClick = onReport

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Ban,

                    title = "Block this user",

                    subtitle = "Restrict this profile from interacting with you",

                    tint = Color(0xFFFF3B30),

                    onClick = onBlockUser

                )

                if (isAcceptedCollaborator) {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))
                    DrawerActionItem(
                        icon = Lucide.UserMinus,
                        title = "Stop sharing",
                        subtitle = "Remove this collaboration post from your profile",
                        tint = Color(0xFFFF3B30),
                        onClick = onStopSharing
                    )
                }

            } else {

                DrawerActionItem(

                    icon = Lucide.Copy,

                    title = "Copy Post Link",

                    subtitle = "Share link to this artwork with other creators",

                    onClick = {

                        clipboardManager.setText(AnnotatedString("https://oscellion.vercel.app/post/${work.id}"))

                        onShowToast?.invoke("Post link copied to clipboard")

                        onDismiss()

                    }

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Lock,

                    title = "Counter Privacy",

                    subtitle = "Control visibility of Like, Remix & Download counts",

                    onClick = onCounterPrivacy

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Pencil,

                    title = "Edit Post",

                    subtitle = "Update title, description, or tags",

                    onClick = onEditPost

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))

                DrawerActionItem(

                    icon = Lucide.Users,

                    title = "Manage Collaborators",

                    subtitle = "Invite or remove co-authors for this post",

                    onClick = onManageCollaborators

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Flame,

                    title = "View analytics",

                    subtitle = "Reach, remixes, downloads & saves breakdown",

                    onClick = onViewAnalytics

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Info,

                    title = "About this post",

                    subtitle = "Creation date, format ratio & verification details",

                    onClick = onAboutPost

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.ShieldCheck,

                    title = "Community Standards & Guidelines",

                    subtitle = "Remix rights, procedural shader licensing & safety code",

                    onClick = {

                        onDismiss()

                        onOpenGuidelines?.invoke()

                    }

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Archive,

                    title = "Archive",

                    subtitle = "Hide post from public feed while keeping stats",

                    onClick = onArchive

                )

                HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder.copy(alpha = 0.5f))



                DrawerActionItem(

                    icon = Lucide.Trash2,

                    title = "Delete Post",

                    subtitle = "Permanently remove this post",

                    tint = Color(0xFFFF3B30),

                    onClick = onDeletePost

                )

            }





        }

    }

}



@Composable

private fun DrawerActionItem(

    icon: ImageVector,

    title: String,

    subtitle: String,

    tint: Color = LocalOscellionColors.current.textMain,

    onClick: () -> Unit

) {

    val colors = LocalOscellionColors.current

    val effectiveTint = if (tint != colors.textMain) tint else colors.primary

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clip(RoundedCornerShape(10.dp))

            .clickable { onClick() }

            .padding(horizontal = 8.dp, vertical = 7.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        Box(

            modifier = Modifier.size(24.dp),

            contentAlignment = Alignment.Center

        ) {

            Icon(

                imageVector = icon,

                contentDescription = title,

                tint = effectiveTint,

                modifier = Modifier.size(18.dp)

            )

        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                fontSize = 13.5.sp,

                lineHeight = 17.sp,

                fontWeight = FontWeight.SemiBold,

                color = if (tint != colors.textMain) tint else colors.textMain

            )

            Spacer(Modifier.height(2.5.dp))

            Text(

                text = subtitle,

                fontSize = 11.sp,

                lineHeight = 14.sp,

                color = colors.textMuted,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )

        }

    }

}



@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun OriginalPostInspectorSheet(

    work: DiscoverPost,

    onDismiss: () -> Unit,

    onNavigateToOriginal: (String, String) -> Unit,

    onRemixWork: ((DiscoverPost) -> Unit)?

) {

    val colors = LocalOscellionColors.current

    val origAuthorId = work.remixedFromAuthorId ?: ""

    val origPostId = work.remixedFromPostId ?: ""

    val origUsername = work.remixedFromAuthorUsername ?: "creator"

    val origDisplayName = work.remixedFromAuthorDisplayName?.takeIf { it.isNotBlank() } ?: origUsername

    val origAvatarUrl = work.remixedFromAuthorAvatar ?: ""

    val origVerified = work.remixedFromAuthorVerified



    ModalBottomSheet(

        onDismissRequest = onDismiss,

        containerColor = colors.bg.copy(alpha = 0.98f),

        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),

        dragHandle = {

            Box(

                modifier = Modifier

                    .padding(vertical = 12.dp)

                    .width(38.dp)

                    .height(4.dp)

                    .clip(RoundedCornerShape(2.dp))

                    .background(Color.Gray.copy(alpha = 0.4f))

            )

        },

        windowInsets = WindowInsets(0.dp)

    ) {

        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 20.dp)

                .navigationBarsPadding()

                .padding(bottom = 16.dp)

        ) {

            Row(

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(bottom = 12.dp),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.SpaceBetween

            ) {

                Row(

                    verticalAlignment = Alignment.CenterVertically,

                    horizontalArrangement = Arrangement.spacedBy(8.dp)

                ) {

                    Box(

                        modifier = Modifier.size(24.dp),

                        contentAlignment = Alignment.Center

                    ) {

                        Icon(

                            imageVector = rememberLucideHeartHandshakeIcon(

                                isRemixed = true,

                                strokeColor = Color(0xFF0381FE),

                                heartFillColor = Color(0xFF0381FE).copy(alpha = 0.2f)

                            ),

                            contentDescription = null,

                            tint = Color.Unspecified,

                            modifier = Modifier.size(20.dp)

                        )

                    }

                    Column {

                        Text(

                            "REMIX LINEAGE",

                            fontSize = 11.sp,

                            fontWeight = FontWeight.Bold,

                            color = Color(0xFF0381FE),

                            letterSpacing = 0.6.sp

                        )

                        Text(

                            "Original Master Artwork",

                            fontSize = 12.sp,

                            fontWeight = FontWeight.Medium,

                            color = Color(0xFF8E8E93)

                        )

                    }

                }



                IconButton(

                    onClick = onDismiss,

                    modifier = Modifier.size(30.dp)

                ) {

                    Icon(Lucide.X, contentDescription = "Close", tint = Color(0xFF8E8E93), modifier = Modifier.size(18.dp))

                }

            }



            HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)



            Spacer(Modifier.height(14.dp))



            Row(

                modifier = Modifier

                    .fillMaxWidth()

                    .clip(RoundedCornerShape(14.dp))

                    .background(colors.glassBgHover)

                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(14.dp))

                    .clickable {

                        onDismiss()

                        if (origAuthorId.isNotBlank()) {

                            onNavigateToOriginal(origAuthorId, origPostId)

                        }

                    }

                    .padding(14.dp),

                verticalAlignment = Alignment.CenterVertically

            ) {

                IosAvatarView(

                    name = origDisplayName,

                    avatarUrl = origAvatarUrl,

                    size = 44.dp

                )



                Spacer(Modifier.width(12.dp))



                Column(modifier = Modifier.weight(1f)) {

                    Row(

                        verticalAlignment = Alignment.CenterVertically,

                        horizontalArrangement = Arrangement.spacedBy(4.dp)

                    ) {

                        Text(

                            text = origDisplayName,

                            fontSize = 14.sp,

                            fontWeight = FontWeight.Bold,

                            color = colors.textMain,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        if (origVerified) {

                            ScallopedVerifiedBadge(
                                size = 14.dp,
                                userId = origAuthorId
                            )

                        }

                    }

                    Text(

                        text = "@$origUsername",

                        fontSize = 12.sp,

                        fontWeight = FontWeight.Medium,

                        color = Color(0xFF0381FE)

                    )

                }



                Icon(

                    Lucide.ChevronRight,

                    contentDescription = null,

                    tint = Color(0xFF8E8E93),

                    modifier = Modifier.size(18.dp)

                )

            }



            Spacer(Modifier.height(14.dp))



            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .clip(RoundedCornerShape(12.dp))

                    .background(Color(0xFF0381FE).copy(alpha = 0.08f))

                    .border(0.5.dp, Color(0xFF0381FE).copy(alpha = 0.20f), RoundedCornerShape(12.dp))

                    .padding(12.dp)

            ) {

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {

                    Text(

                        text = "Seed Composition & Vectors",

                        fontSize = 12.sp,

                        fontWeight = FontWeight.Bold,

                        color = Color(0xFF0381FE)

                    )

                    Text(

                        text = "This creation was remixed by @${work.authorUsername.ifBlank { "creator" }} using the procedural layer assets and shader parameters from @$origUsername's master artwork.",

                        fontSize = 12.sp,

                        color = colors.textMain.copy(alpha = 0.85f),

                        lineHeight = 16.sp

                    )

                }

            }



            Spacer(Modifier.height(18.dp))



            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .clip(RoundedCornerShape(10.dp))

                    .background(Color(0xFF0381FE))

                    .clickable {

                        onDismiss()

                        if (origAuthorId.isNotBlank()) {

                            onNavigateToOriginal(origAuthorId, origPostId)

                        }

                    }

                    .padding(vertical = 12.dp),

                contentAlignment = Alignment.Center

            ) {

                Text("View Original Master Work", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)

            }



            Spacer(Modifier.height(8.dp))



            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .clip(RoundedCornerShape(10.dp))

                    .background(colors.glassBgHover)

                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(10.dp))

                    .clickable {

                        onDismiss()

                        onRemixWork?.invoke(work)

                    }

                    .padding(vertical = 11.dp),

                contentAlignment = Alignment.Center

            ) {

                Text("Create New Remix", color = colors.textMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

            }

        }

    }

}



@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

@Composable

fun PostCountersSettingsSheet(

    work: DiscoverPost,

    onDismiss: () -> Unit,

    onSave: (hideLikes: Boolean, hideShares: Boolean, hideRemixes: Boolean, hideDownloads: Boolean, hideSaves: Boolean) -> Unit

) {

    val colors = LocalOscellionColors.current

    var hideLikes by remember(work.id) { mutableStateOf(work.hideLikesCount) }

    var hideShares by remember(work.id) { mutableStateOf(work.hideSharesCount) }

    var hideRemixes by remember(work.id) { mutableStateOf(work.hideRemixesCount) }

    var hideDownloads by remember(work.id) { mutableStateOf(work.hideDownloadsCount) }

    var hideSaves by remember(work.id) { mutableStateOf(work.hideSavesCount) }



    LiquidGlassBottomSheet(

        onDismissRequest = onDismiss

    ) {

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 22.dp, vertical = 10.dp)

                .navigationBarsPadding()

        ) {

            Text(

                "Post Counter Privacy",

                fontSize = 20.sp,

                fontWeight = FontWeight.Bold,

                color = colors.textMain

            )

            Text(

                "Control visibility of public engagement metrics",

                fontSize = 12.sp,

                color = colors.textMuted,

                modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)

            )



            HorizontalDivider(thickness = 0.5.dp, color = colors.glassBorder)

            Spacer(Modifier.height(8.dp))



            Column(modifier = Modifier.fillMaxWidth()) {

                CounterToggleRow(

                    title = "Show Likes Count",

                    subtitle = "Others will only see \"Liked by...\"",

                    checked = !hideLikes,

                    onCheckedChange = { hideLikes = !it }

                )

                HorizontalDivider(color = colors.glassBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                CounterToggleRow(

                    title = "Show Shares Count",

                    subtitle = "Keeps outbound share counts private",

                    checked = !hideShares,

                    onCheckedChange = { hideShares = !it }

                )

                HorizontalDivider(color = colors.glassBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                CounterToggleRow(

                    title = "Show Remixes Count",

                    subtitle = "Disables public fork count display",

                    checked = !hideRemixes,

                    onCheckedChange = { hideRemixes = !it }

                )

                HorizontalDivider(color = colors.glassBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                CounterToggleRow(

                    title = "Show Downloads Count",

                    subtitle = "Keeps download metric private",

                    checked = !hideDownloads,

                    onCheckedChange = { hideDownloads = !it }

                )

                HorizontalDivider(color = colors.glassBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                CounterToggleRow(

                    title = "Show Saves / Bookmarks Count",

                    subtitle = "Only you can see save metrics",

                    checked = !hideSaves,

                    onCheckedChange = { hideSaves = !it }

                )

            }



            Spacer(Modifier.height(20.dp))

            Box(

                modifier = Modifier

                    .fillMaxWidth()

                    .clip(RoundedCornerShape(10.dp))

                    .background(Color(0xFF0381FE))

                    .clickable {

                        onSave(hideLikes, hideShares, hideRemixes, hideDownloads, hideSaves)

                        onDismiss()

                    }

                    .padding(vertical = 12.dp),

                contentAlignment = Alignment.Center

            ) {

                Text(

                    "Apply Settings",

                    color = Color.White,

                    fontWeight = FontWeight.Bold,

                    fontSize = 14.sp

                )

            }

            Spacer(Modifier.height(16.dp))

        }

    }

}



@Composable

private fun CounterToggleRow(

    title: String,

    subtitle: String? = null,

    checked: Boolean,

    onCheckedChange: (Boolean) -> Unit

) {

    val colors = LocalOscellionColors.current

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable { onCheckedChange(!checked) }

            .padding(vertical = 8.dp),

        verticalAlignment = Alignment.CenterVertically,

        horizontalArrangement = Arrangement.SpaceBetween

    ) {

        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {

            Text(title, color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

            if (!subtitle.isNullOrBlank()) {

                Text(subtitle, color = colors.textMuted, fontSize = 11.5.sp, lineHeight = 14.sp)

            }

        }

        AppleSwitch(

            checked = checked,

            onCheckedChange = onCheckedChange,

            activeTrackColor = Color(0xFF0381FE),

            inactiveTrackColor = if (colors.isDark) Color(0xFF38383A) else Color(0xFFE5E5EA)

        )

    }

}



@Composable

fun SkeletonPost(

    modifier: Modifier = Modifier,

    shimmerBrush: Brush? = null

) {

    val colors = LocalOscellionColors.current

    val isDark = colors.isDark



    val brush = shimmerBrush ?: run {

        val transition = rememberInfiniteTransition(label = "skeleton_shimmer")

        val shimmerTranslate by transition.animateFloat(

            initialValue = -300f,

            targetValue = 1400f,

            animationSpec = infiniteRepeatable(

                animation = tween(durationMillis = 1250, easing = LinearEasing),

                repeatMode = RepeatMode.Restart

            ),

            label = "skeleton_shimmer_translate"

        )

        val shimmerColors = if (isDark) {

            listOf(Color(0xFF1E2028), Color(0xFF2F323D), Color(0xFF1E2028))

        } else {

            listOf(Color(0xFFE5E9F0), Color(0xFFF4F7FB), Color(0xFFE5E9F0))

        }

        Brush.linearGradient(

            colors = shimmerColors,

            start = Offset(shimmerTranslate, 0f),

            end = Offset(shimmerTranslate + 350f, 180f)

        )

    }



    val cardBg = if (isDark) Color(0xFF16161A) else Color.White



    Column(

        modifier = modifier

            .fillMaxWidth()

            .background(cardBg)

            .padding(top = 4.dp)

    ) {

        // 1. Post Header: Avatar + Name & Timestamp + Options dot

        Row(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 14.dp, vertical = 10.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            Box(

                modifier = Modifier

                    .size(40.dp)

                    .clip(CircleShape)

                    .background(brush)

            )

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {

                Box(

                    modifier = Modifier

                        .width(125.dp)

                        .height(13.dp)

                        .clip(RoundedCornerShape(6.dp))

                        .background(brush)

                )

                Spacer(Modifier.height(6.dp))

                Box(

                    modifier = Modifier

                        .width(80.dp)

                        .height(10.dp)

                        .clip(RoundedCornerShape(5.dp))

                        .background(brush)

                )

            }

            Box(

                modifier = Modifier

                    .size(width = 24.dp, height = 12.dp)

                    .clip(RoundedCornerShape(6.dp))

                    .background(brush)

            )

        }



        // 2. Media Viewport (4:3 aspect ratio matching feed posts)

        Box(

            modifier = Modifier

                .fillMaxWidth()

                .aspectRatio(4f / 3f)

                .background(brush)

        )



        // 3. Action Buttons Row (Heart, Comment, Remix, Share, Save)

        Row(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 14.dp, vertical = 10.dp),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.SpaceBetween

        ) {

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {

                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(brush))

                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(brush))

                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(brush))

                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(brush))

            }

            Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(brush))

        }



        // 4. Metadata: Likes & Caption

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = 14.dp)

                .padding(bottom = 12.dp)

        ) {

            Box(

                modifier = Modifier

                    .width(90.dp)

                    .height(11.dp)

                    .clip(RoundedCornerShape(5.dp))

                    .background(brush)

            )

            Spacer(Modifier.height(8.dp))

            Box(

                modifier = Modifier

                    .fillMaxWidth(0.85f)

                    .height(12.dp)

                    .clip(RoundedCornerShape(6.dp))

                    .background(brush)

            )

            Spacer(Modifier.height(6.dp))

            Box(

                modifier = Modifier

                    .fillMaxWidth(0.55f)

                    .height(12.dp)

                    .clip(RoundedCornerShape(6.dp))

                    .background(brush)

            )

        }



        // Divider

        HorizontalDivider(

            modifier = Modifier.fillMaxWidth(),

            thickness = 0.5.dp,

            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

        )

    }

}



@Composable

fun CommunityUploadProgressBanner(

    task: FlashUploadTask,

    onRetry: () -> Unit,

    onViewDrafts: () -> Unit,

    onDismiss: () -> Unit,

    modifier: Modifier = Modifier

) {

    val colors = LocalOscellionColors.current



    Surface(

        modifier = modifier

            .fillMaxWidth()

            .padding(horizontal = 16.dp, vertical = 6.dp),

        shape = RoundedCornerShape(10.dp),

        color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC),

        border = BorderStroke(

            width = 1.dp,

            color = when (task.status) {

                UploadStatus.FAILED -> Color(0xFFEF4444).copy(alpha = 0.45f)

                UploadStatus.SUCCESS -> Color(0xFF10B981).copy(alpha = 0.45f)

                else -> if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)

            }

        )

    ) {

        Column(

            modifier = Modifier

                .fillMaxWidth()

                .padding(12.dp)

        ) {

            Row(

                modifier = Modifier.fillMaxWidth(),

                verticalAlignment = Alignment.CenterVertically

            ) {

                Box(

                    modifier = Modifier

                        .size(44.dp)

                        .clip(RoundedCornerShape(8.dp))

                        .background(if (colors.isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0))

                        .border(1.dp, if (colors.isDark) Color.White.copy(alpha = 0.1f) else Color(0xFFCBD5E1), RoundedCornerShape(8.dp)),

                    contentAlignment = Alignment.Center

                ) {

                    if (task.thumbnailBitmap != null) {

                        Image(

                            bitmap = task.thumbnailBitmap.asImageBitmap(),

                            contentDescription = "Upload Thumbnail",

                            modifier = Modifier.fillMaxSize(),

                            contentScale = ContentScale.Crop

                        )

                    } else {

                        Icon(

                            imageVector = Lucide.Video,

                            contentDescription = null,

                            tint = colors.textMuted,

                            modifier = Modifier.size(20.dp)

                        )

                    }



                    when (task.status) {

                        UploadStatus.SUCCESS -> {

                            Box(

                                modifier = Modifier

                                    .fillMaxSize()

                                    .background(Color.Black.copy(alpha = 0.35f)),

                                contentAlignment = Alignment.Center

                            ) {

                                Icon(

                                    imageVector = Lucide.Check,

                                    contentDescription = null,

                                    tint = Color(0xFF10B981),

                                    modifier = Modifier.size(22.dp)

                                )

                            }

                        }

                        UploadStatus.FAILED -> {

                            Box(

                                modifier = Modifier

                                    .fillMaxSize()

                                    .background(Color(0xFFEF4444).copy(alpha = 0.25f)),

                                contentAlignment = Alignment.Center

                            ) {

                                Icon(

                                    imageVector = Lucide.Info,

                                    contentDescription = null,

                                    tint = Color(0xFFEF4444),

                                    modifier = Modifier.size(22.dp)

                                )

                            }

                        }

                        else -> {}

                    }

                }



                Spacer(Modifier.width(12.dp))



                Column(

                    modifier = Modifier.weight(1f),

                    verticalArrangement = Arrangement.spacedBy(4.dp)

                ) {

                    when (task.status) {

                        UploadStatus.UPLOADING -> {

                            Row(

                                modifier = Modifier.fillMaxWidth(),

                                horizontalArrangement = Arrangement.SpaceBetween,

                                verticalAlignment = Alignment.CenterVertically

                            ) {

                                Text(

                                    text = if (task.title.isNotBlank()) task.title else "Posting video…",

                                    color = colors.textMain,

                                    fontSize = 13.sp,

                                    fontWeight = FontWeight.SemiBold,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis,

                                    modifier = Modifier.weight(1f, fill = false)

                                )

                                Spacer(Modifier.width(8.dp))

                                Text(

                                    text = "${(task.progress * 100).toInt()}%",

                                    color = Color(0xFF0381FE),

                                    fontSize = 12.sp,

                                    fontWeight = FontWeight.Bold

                                )

                            }



                            LiquidGlassProgressBar(

                                progress = task.progress,

                                modifier = Modifier

                                    .fillMaxWidth()

                                    .height(4.dp),

                                height = 4.dp

                            )



                            Text(

                                text = task.statusText,

                                color = colors.textMuted,

                                fontSize = 11.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                        }



                        UploadStatus.SUCCESS -> {

                            Text(

                                text = "Posted! 🎉",

                                color = if (colors.isDark) Color(0xFF34D399) else Color(0xFF059669),

                                fontSize = 13.5.sp,

                                fontWeight = FontWeight.Bold

                            )

                            Text(

                                text = "Your video is now live in the Community feed",

                                color = colors.textMuted,

                                fontSize = 11.sp

                            )

                        }



                        UploadStatus.FAILED -> {

                            Row(

                                modifier = Modifier.fillMaxWidth(),

                                horizontalArrangement = Arrangement.SpaceBetween,

                                verticalAlignment = Alignment.CenterVertically

                            ) {

                                Text(

                                    text = "Uploading failed",

                                    color = Color(0xFFEF4444),

                                    fontSize = 13.sp,

                                    fontWeight = FontWeight.Bold

                                )

                                Icon(

                                    imageVector = Lucide.X,

                                    contentDescription = "Dismiss",

                                    tint = colors.textMuted,

                                    modifier = Modifier

                                        .size(16.dp)

                                        .clickable { onDismiss() }

                                )

                            }

                            Text(

                                text = "Uploading failed because of \"${task.errorMessage ?: "Unknown error"}\"",

                                color = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),

                                fontSize = 11.5.sp,

                                lineHeight = 15.sp,

                                maxLines = 2,

                                overflow = TextOverflow.Ellipsis

                            )

                        }



                        UploadStatus.IDLE -> {}

                    }

                }

            }



            if (task.status == UploadStatus.FAILED) {

                HorizontalDivider(

                    color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0),

                    thickness = 0.5.dp,

                    modifier = Modifier.padding(vertical = 10.dp)

                )



                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(8.dp)

                ) {

                    Button(

                        onClick = onRetry,

                        modifier = Modifier

                            .weight(1f)

                            .height(36.dp),

                        shape = RoundedCornerShape(8.dp),

                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0381FE)),

                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)

                    ) {

                        Icon(

                            imageVector = Lucide.RotateCw,

                            contentDescription = null,

                            tint = Color.White,

                            modifier = Modifier.size(13.dp)

                        )

                        Spacer(Modifier.width(6.dp))

                        Text(

                            text = "Re-Upload",

                            color = Color.White,

                            fontSize = 12.sp,

                            fontWeight = FontWeight.SemiBold

                        )

                    }



                    OutlinedButton(

                        onClick = onViewDrafts,

                        modifier = Modifier

                            .weight(1f)

                            .height(36.dp),

                        shape = RoundedCornerShape(8.dp),

                        border = BorderStroke(1.dp, if (colors.isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1)),

                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textMain),

                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)

                    ) {

                        Icon(

                            imageVector = Lucide.FileText,

                            contentDescription = null,

                            tint = colors.textMain,

                            modifier = Modifier.size(13.dp)

                        )

                        Spacer(Modifier.width(6.dp))

                        Text(

                            text = "View Saved Drafts",

                            color = colors.textMain,

                            fontSize = 12.sp,

                            fontWeight = FontWeight.SemiBold

                        )

                    }

                }

            }

        }

    }

}