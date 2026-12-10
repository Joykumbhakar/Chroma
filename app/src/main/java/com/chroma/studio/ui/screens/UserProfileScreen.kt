@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.chroma.studio.ui.screens
import android.graphics.Bitmap
import com.chroma.studio.model.Story
import com.chroma.studio.model.UserStoryGroup
import com.chroma.studio.ui.components.OneUiSettingsGroup
import com.chroma.studio.ui.components.OneUiSettingsNavRow
import com.chroma.studio.ui.components.OneUiIconBadge
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.components.ProfileCropTarget
import com.chroma.studio.ui.components.ProfileMediaEditorModal
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.isSystemInDarkTheme
import com.chroma.studio.ui.components.StoryCreationBottomSheet
import com.chroma.studio.ui.components.ShareStoryAudienceSheet
import com.chroma.studio.ui.components.OnlyFriendsManagementSheet

import com.chroma.studio.ui.components.ChromaPillButton
import com.chroma.studio.ui.components.IosDropdownMenu
import com.chroma.studio.ui.components.IosDropdownMenuItem
import com.chroma.studio.ui.components.ProfileEmptyState
import com.chroma.studio.ui.components.ProfileEmptyStateType
import com.chroma.studio.ui.components.ApplePhotosGraphic
import com.chroma.studio.ui.components.AppleLockGraphic
import com.chroma.studio.ui.components.rememberAppleGraphicAnimationState
import com.chroma.studio.ui.components.AiWaveSphereVector
// Apple HIG 3D Empty States
import com.chroma.studio.ui.components.ChromaPillVariant
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.chroma.studio.ui.components.IosAvatarView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.R
import com.chroma.studio.data.WorkRepository
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.*
import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.viewmodel.DiscoverViewModel
import com.chroma.studio.viewmodel.StoryViewModel
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Suppress("DEPRECATION")
private val ScreenTightPlatformStyle = PlatformTextStyle(includeFontPadding = false)

private val ScreenLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

private val ScreenTightTextStyle = TextStyle(
    platformStyle = ScreenTightPlatformStyle,
    lineHeightStyle = ScreenLineHeightStyle
)

private fun getProfileRoleIcon(role: String?): ImageVector {
    if (role.isNullOrBlank()) return AiWaveSphereVector
    return when (role.trim().lowercase()) {
        "developer" -> Lucide.Terminal
        "designer" -> Lucide.Palette
        "web designer" -> Lucide.Monitor
        "frontend developer" -> Lucide.LayoutTemplate
        "android developer" -> Lucide.Smartphone
        "ios developer" -> Lucide.Smartphone
        "content creator" -> Lucide.Video
        "doctor" -> Lucide.Activity
        "engineer" -> Lucide.Wrench
        "advocate" -> Lucide.BookOpen
        "ca" -> Lucide.Briefcase
        else -> AiWaveSphereVector
    }
}

internal fun isFieldVisible(key: String, visibility: Map<String, String>?, isCurrentUser: Boolean, isFollowing: Boolean): Boolean {
    if (isCurrentUser) return true
    val defaultLevel = when (key) {
        "dob", "gender", "location" -> "private"
        else -> "public"
    }
    val level = visibility?.get(key) ?: defaultLevel
    return when (level) {
        "private" -> false
        "followers" -> isFollowing
        "public" -> true
        else -> false
    }
}

@Composable
fun UserProfileScreen(
    userId: String,
    initialPostId: String? = null,
    repository: WorkRepository,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel,
    storyViewModel: com.chroma.studio.viewmodel.StoryViewModel? = null,
    discoverViewModel: com.chroma.studio.viewmodel.DiscoverViewModel? = null,
    showBackButton: Boolean = true,
    onRequireLogin: () -> Unit,
    onLogout: (() -> Unit)? = null,
    onDownloadWork: (DiscoverPost) -> Unit,
    onRemixWork: (DiscoverPost) -> Unit,
    onNavigateToOriginal: (String, String) -> Unit,
    onNavigateToUserList: ((String, String) -> Unit)? = null,
    onNavigateToChat: ((String) -> Unit)? = null,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToUpgradeToPro: () -> Unit = {},
    onNavigateToCreateStory: ((android.net.Uri?) -> Unit)? = null,
    onOpenQrScanner: (() -> Unit)? = null,
    onOpenFlashVideo: ((String) -> Unit)? = null,
    onStoryViewerChange: ((Boolean) -> Unit)? = null,
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val discoverVm = discoverViewModel ?: viewModel<DiscoverViewModel>()
    val storyVm = storyViewModel ?: viewModel<StoryViewModel>()
    val allStoryGroups by storyVm.storyGroups.collectAsState()
    val myStories by storyVm.myStories.collectAsState()
    val likedStoryIds by storyVm.likedStoryIds.collectAsState()
    val isUploadingStory by storyVm.isUploading.collectAsState()
    val failedStoryUpload by storyVm.failedStoryUpload.collectAsState()
    var showStoryViewer by remember { mutableStateOf(false) }
    var showStoryCreationSheet by remember { mutableStateOf(false) }
    var showStoryGalleryPicker by remember { mutableStateOf(false) }
    var showStoryCamera by remember { mutableStateOf(false) }
    var editingStoryImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUploadStoryUri by remember { mutableStateOf<Uri?>(null) }
    var showShareStoryAudienceSheet by remember { mutableStateOf(false) }
    var showOnlyFriendsManagementSheet by remember { mutableStateOf(false) }
    var storyViewerInitialIndex by remember { mutableIntStateOf(0) }
    var showAvatarOverlay by remember { mutableStateOf(false) }
    var showAvatarActionSheet by remember { mutableStateOf(false) }
    var highlightStoriesViewerGroup by remember { mutableStateOf<UserStoryGroup?>(null) }
    var activeHighlightTitle by remember { mutableStateOf<String?>(null) }

    val shouldHideBottomNav = showStoryViewer || showStoryCreationSheet || showStoryGalleryPicker || showStoryCamera || (editingStoryImageUri != null) || showShareStoryAudienceSheet || showOnlyFriendsManagementSheet || showAvatarOverlay || showAvatarActionSheet
    LaunchedEffect(shouldHideBottomNav) {
        onStoryViewerChange?.invoke(shouldHideBottomNav)
    }

    var works by remember { mutableStateOf<List<DiscoverPost>>(emptyList()) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isFollowing by remember { mutableStateOf(false) }
    var isFollowRequested by remember { mutableStateOf(false) }
    val globalFollowingIds by com.chroma.studio.data.mutation.OptimisticFollowManager.followingUserIds.collectAsState()
    val followerDeltas by com.chroma.studio.data.mutation.OptimisticFollowManager.followerCountDeltas.collectAsState()
    val isFollowingEffective = globalFollowingIds.contains(userId) || com.chroma.studio.data.mutation.FollowingLocalStorageManager.isFollowing(userId)
    val effectiveFollowerCount = maxOf(0, (profile?.followersCount ?: 0) + (followerDeltas[userId] ?: 0))
    val effectiveProfile = profile?.copy(followersCount = effectiveFollowerCount)
    var mutualFollowers by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    val likedWorkIds by discoverVm.likedWorkIds.collectAsState()
    val savedWorkIds by discoverVm.savedWorkIds.collectAsState()

    val context = LocalContext.current
    val authUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
    val currentUserId = authUid
        ?: com.chroma.studio.data.SavedAccountManager.getActiveAccount(context)?.uid
    val isCurrentUser = !authUid.isNullOrBlank() && authUid == userId
    val scope = rememberCoroutineScope()
    val storyMediaPicker = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Choose Story Photo",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        storyVm.uploadStory(context, uri)
    }

    var isWorksLoading by remember { mutableStateOf(true) }
    var userFlashes by remember { mutableStateOf<List<FlashVideo>>(emptyList()) }
    var isFlashesLoading by remember { mutableStateOf(true) }
    var flashToDelete by remember { mutableStateOf<FlashVideo?>(null) }

    var showShareCardModal by remember { mutableStateOf(false) }
    var showSettingsBottomSheet by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    var showBannerLibrarySheet by remember { mutableStateOf(false) }
    var showOtherUserOptionsSheet by remember { mutableStateOf(false) }
    var showBlockConfirmDialog by remember { mutableStateOf(false) }
    var isBlockedByViewer by remember { mutableStateOf(false) }
    var showReportUserSheet by remember { mutableStateOf(false) }
    var selectedReportReason by remember { mutableStateOf("Spam, Scam, or Fraud") }
    var isMutedStories by remember { mutableStateOf(false) }
    var savedWorks by remember { mutableStateOf<List<DiscoverPost>>(emptyList()) }
    var isSavedLoading by remember { mutableStateOf(false) }
    var isUploadingBanner by remember { mutableStateOf(false) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var suggestedCreators by remember(userId) { mutableStateOf<List<UserProfile>>(emptyList()) }
    var dismissedSuggestionIds by remember(userId, currentUserId) {
        mutableStateOf(
            com.chroma.studio.data.DismissedSuggestionsStore.load(context, currentUserId.orEmpty())
        )
    }
    var requestedCreatorIds by remember(userId, currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
    var showAllSuggestedSheet by remember(userId) { mutableStateOf(false) }

    var pendingEditorUri by remember { mutableStateOf<Uri?>(null) }
    var pendingEditorTarget by remember { mutableStateOf(ProfileCropTarget.AVATAR) }

    val bannerGalleryLauncher = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Choose Cover Banner",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        pendingEditorUri = uri
        pendingEditorTarget = ProfileCropTarget.BANNER
    }

    val avatarGalleryLauncher = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Choose Profile Photo",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        pendingEditorUri = uri
        pendingEditorTarget = ProfileCropTarget.AVATAR
    }


    LaunchedEffect(userId, currentUserId) {
        if (!isCurrentUser && !currentUserId.isNullOrBlank() && userId.isNotBlank()) {
            try {
                val myDoc = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users").document(currentUserId).get().await()
                val blockedIds = (myDoc.get("blockedUserIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                isBlockedByViewer = blockedIds.contains(userId)
            } catch (_: Exception) {}
        } else {
            isBlockedByViewer = false
        }
    }

    LaunchedEffect(userId) {
        launch {
            isWorksLoading = true
            works = discoverVm.repository.getWorksByUser(userId)
            isWorksLoading = false
        }

        launch {
            isFlashesLoading = true
            val flashRepo = com.chroma.studio.data.FlashRepository()
            userFlashes = flashRepo.getFlashesByUser(userId)
            isFlashesLoading = false
        }

        launch {
            storyVm.loadUserStories(userId)
        }

        if (isCurrentUser && currentUserId != null) {
            launch {
                isSavedLoading = true
                try {
                    savedWorks = discoverVm.repository.getSavedWorks(currentUserId)
                } catch (_: Exception) {}
                isSavedLoading = false
            }
        }

        if (currentUserId != null && currentUserId != userId) {
            launch {
                val serverFollowing = discoverVm.repository.checkIsFollowing(currentUserId, userId)
                isFollowing = serverFollowing
                if (serverFollowing) {
                    com.chroma.studio.data.mutation.OptimisticFollowManager.seedFollowing(setOf(userId), currentUserId)
                } else if (!com.chroma.studio.data.mutation.OptimisticFollowManager.hasPendingMutation(userId, currentUserId)) {
                    com.chroma.studio.data.mutation.OptimisticFollowManager.removeFollowing(userId, currentUserId)
                }
            }
            launch {
                isFollowRequested = discoverVm.repository.checkHasFollowRequest(currentUserId, userId)
            }
            launch {
                mutualFollowers = discoverVm.repository.getMutualFollowers(currentUserId, userId)
            }
        }

        try {
            discoverVm.repository.getUserProfileFlow(userId).collect { newProfile ->
                profile = newProfile
                isLoading = false
            }
        } catch (_: Exception) {
            isLoading = false
        }
    }

    val isRestricted = profile?.isPrivateAccount == true && !isCurrentUser && !isFollowingEffective

    LaunchedEffect(userId, isRestricted, currentUserId) {
        if (isRestricted && !isBlockedByViewer) {
            try {
                suggestedCreators = discoverVm.repository.getSuggestedCreatorsForProfile(
                    targetProfileUid = userId,
                    viewerUid = currentUserId,
                    mutualFollowers = mutualFollowers,
                    followingIds = globalFollowingIds,
                    dismissedIds = dismissedSuggestionIds
                )
            } catch (_: Exception) {}
        } else {
            suggestedCreators = emptyList()
        }
    }

    val visibleSuggestions = remember(suggestedCreators, dismissedSuggestionIds) {
        suggestedCreators.filter { it.uid !in dismissedSuggestionIds }.distinctBy { it.uid }
    }
    val mutualSuggestionIds = remember(mutualFollowers) {
        mutualFollowers.mapTo(HashSet()) { it.uid }
    }
    val handleToggleSuggestedFollow: (UserProfile) -> Unit = { creator ->
        val viewer = currentUserId
        if (viewer.isNullOrBlank()) {
            onRequireLogin()
        } else {
            val creatorIsFollowed = globalFollowingIds.contains(creator.uid) ||
                com.chroma.studio.data.mutation.FollowingLocalStorageManager.isFollowing(creator.uid)
            if (creator.isPrivateAccount && !creatorIsFollowed) {
                val nextRequest = !requestedCreatorIds.contains(creator.uid)
                requestedCreatorIds = if (nextRequest) {
                    requestedCreatorIds + creator.uid
                } else {
                    requestedCreatorIds - creator.uid
                }
                scope.launch { discoverVm.repository.setFollow(viewer, creator.uid, nextRequest) }
            } else {
                discoverVm.toggleFollow(creator.uid, viewer, baseFollowing = creatorIsFollowed)
            }
        }
    }
    val handleDismissSuggested: (String) -> Unit = { targetUid ->
        dismissedSuggestionIds = dismissedSuggestionIds + targetUid
        com.chroma.studio.data.DismissedSuggestionsStore.dismiss(context, currentUserId.orEmpty(), targetUid)
    }

    if (isLoading) {
        SkeletonUserProfile(showBackButton = showBackButton, onBack = onBack)
        return
    }

    if (profile == null) {
        UserProfileErrorState(
            showBackButton = showBackButton,
            onBack = onBack,
            onRetry = {
                isLoading = true
                scope.launch {
                    try {
                        discoverVm.repository.getUserProfileFlow(userId).collect { newProfile ->
                            profile = newProfile
                            isLoading = false
                        }
                    } catch (_: Exception) {
                        isLoading = false
                    }
                }
            }
        )
        return
    }

    val refreshProfile: () -> Unit = {
        scope.launch {
            isRefreshing = true
            launch {
                isWorksLoading = true
                works = discoverVm.repository.getWorksByUser(userId)
                isWorksLoading = false
            }
            launch {
                isFlashesLoading = true
                val flashRepo = com.chroma.studio.data.FlashRepository()
                userFlashes = flashRepo.getFlashesByUser(userId)
                isFlashesLoading = false
            }
            launch {
                storyVm.loadUserStories(userId)
            }
            if (isCurrentUser && currentUserId != null) {
                launch {
                    isSavedLoading = true
                    try {
                        savedWorks = discoverVm.repository.getSavedWorks(currentUserId)
                    } catch (_: Exception) {}
                    isSavedLoading = false
                }
            }
            delay(650)
            isRefreshing = false
            ToastManager.showToast("Profile refreshed")
        }
    }

    var isBioExpanded by remember { mutableStateOf(false) }
    var hasBioOverflow by remember { mutableStateOf(false) }
    var selectedPostIndex by remember { mutableStateOf<Int?>(null) }

    val gridState = rememberLazyGridState()

    val normalWorks = remember(works) { works.filter { it.remixedFromPostId == null && it.postType == "work" } }
    val imagePosts = remember(works) { works.filter { it.postType == "image" } }
    val flashPosts = remember(userFlashes, works) {
        val merged = LinkedHashMap<String, FlashVideo>()
        userFlashes.filter { !it.isArchived && !it.isTakedown }.forEachIndexed { idx, fv ->
            val key = fv.id.ifBlank { "flash_raw_$idx" }
            merged[key] = if (fv.id.isBlank()) fv.copy(id = key) else fv
        }
        works.filter {
            !it.isArchived && !it.isTakedown && (isVideoPost(it) || it.postType == "video")
        }.forEach { w ->
            if (!merged.containsKey(w.id)) {
                val base = com.chroma.studio.ui.screens.convertDiscoverPostToFlashVideo(w)
                merged[w.id] = if (base.videoUrl.isBlank()) {
                    base.copy(videoUrl = extractVideoUrlFromPost(w).orEmpty())
                } else {
                    base
                }
            }
        }
        merged.values.sortedWith(
            compareByDescending<FlashVideo> { it.isPinnedToProfile }
                .thenByDescending { if (it.isPinnedToProfile) it.pinnedAt else it.timestamp }
        )
    }
    val flashDiscoverPosts = remember(flashPosts, works) {
        val worksById = works.associateBy { it.id }
        flashPosts.map { fv ->
            worksById[fv.id] ?: discoverVm.repository.mapFlashToDiscoverPost(fv, fv.id)
        }
    }
    val remixWorks = remember(works) {
        works.filter { it.remixedFromPostId != null }
            .sortedWith(
                compareByDescending<DiscoverPost> { it.isPinnedToProfile }
                    .thenByDescending { if (it.isPinnedToProfile) it.pinnedAt else it.timestamp }
            )
    }
    val allCombinedWorks = remember(works, flashDiscoverPosts) {
        (works + flashDiscoverPosts)
            .distinctBy { it.id }
            .filter { !it.isArchived && !it.isTakedown }
            .sortedWith(
                compareByDescending<DiscoverPost> { it.isPinnedToProfile }
                    .thenByDescending { if (it.isPinnedToProfile) it.pinnedAt else it.timestamp }
            )
    }
    val photoAndArtPosts = remember(normalWorks, imagePosts) {
        (imagePosts + normalWorks)
            .distinctBy { it.id }
            .filter { !it.isArchived && !it.isTakedown }
            .sortedWith(
                compareByDescending<DiscoverPost> { it.isPinnedToProfile }
                    .thenByDescending { if (it.isPinnedToProfile) it.pinnedAt else it.timestamp }
            )
    }

    LaunchedEffect(isWorksLoading, initialPostId, works, flashDiscoverPosts) {
        if (!isWorksLoading && !initialPostId.isNullOrBlank()) {
            val nIdx = normalWorks.indexOfFirst { it.id == initialPostId }
            if (nIdx >= 0) {
                selectedTabIndex = 0
                selectedPostIndex = nIdx
            } else {
                val pIdx = imagePosts.indexOfFirst { it.id == initialPostId }
                if (pIdx >= 0) {
                    selectedTabIndex = 1
                    selectedPostIndex = pIdx
                } else {
                    val fIdx = flashDiscoverPosts.indexOfFirst { it.id == initialPostId }
                    if (fIdx >= 0) {
                        selectedTabIndex = 2
                        selectedPostIndex = fIdx
                    } else {
                        val rIdx = remixWorks.indexOfFirst { it.id == initialPostId }
                        if (rIdx >= 0) {
                            selectedTabIndex = 3
                            selectedPostIndex = rIdx
                        } else {
                            val allIdx = works.indexOfFirst { it.id == initialPostId }
                            if (allIdx >= 0) {
                                selectedTabIndex = 0
                                selectedPostIndex = allIdx
                            }
                        }
                    }
                }
            }
        }
    }
    val profileTabIcons = if (isCurrentUser) listOf(Lucide.LayoutGrid, Lucide.Image, Lucide.Zap, Lucide.HeartHandshake, Lucide.Bookmark) else listOf(Lucide.LayoutGrid, Lucide.Image, Lucide.Zap, Lucide.HeartHandshake)

    val scrollProgress by remember {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else (gridState.firstVisibleItemScrollOffset.toFloat() / 140f).coerceIn(0f, 1f)
        }
    }
    val isScrolled by remember {
        derivedStateOf { scrollProgress > 0.45f }
    }

    val filteredStories = remember(allStoryGroups, userId) { allStoryGroups.filter { it.userId == userId && it.stories.isNotEmpty() } }
    val effectiveMyStories = remember(isCurrentUser, myStories, filteredStories) {
        if (isCurrentUser) {
            if (myStories.isNotEmpty()) myStories else filteredStories.flatMap { it.stories }
        } else {
            filteredStories.flatMap { it.stories }
        }
    }
    val storyCount = remember(isCurrentUser, effectiveMyStories, filteredStories) {
        if (isCurrentUser) {
            if (effectiveMyStories.isNotEmpty()) effectiveMyStories.size else filteredStories.sumOf { it.stories.size }
        } else {
            filteredStories.sumOf { it.stories.size }
        }
    }
    val hasActiveStories = remember(storyCount) { storyCount > 0 }
    val hasOnlyFriendStory = remember(isCurrentUser, effectiveMyStories, filteredStories) {
        if (isCurrentUser) {
            effectiveMyStories.any { it.audienceType == "only_friends" }
        } else {
            filteredStories.any { group -> group.stories.any { it.audienceType == "only_friends" } }
        }
    }

    val viewerGroups = remember(allStoryGroups, filteredStories) {
        if (filteredStories.isNotEmpty() && !allStoryGroups.any { it.userId == userId }) {
            filteredStories + allStoryGroups
        } else if (allStoryGroups.isNotEmpty()) {
            allStoryGroups
        } else {
            filteredStories
        }
    }

    var profileAvatarBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var storyViewerOriginBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    val launchStoryViewer = {
        storyViewerOriginBounds = profileAvatarBounds
        if (isCurrentUser) {
            storyViewerInitialIndex = -1
            showStoryViewer = true
        } else {
            val groupIdx = viewerGroups.indexOfFirst { it.userId == userId }
            storyViewerInitialIndex = if (groupIdx >= 0) groupIdx else 0
            showStoryViewer = true
        }
    }

    val bannerExpandAnim = remember { Animatable(0f) }
    var websiteSheetUrl by remember { mutableStateOf<String?>(null) }
    var websiteSheetCta by remember { mutableStateOf("Open") }

    val bannerNestedScroll = remember(gridState, scope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && bannerExpandAnim.value > 0f) {
                    val next = (bannerExpandAnim.value + available.y / 380f).coerceAtLeast(0f)
                    val deltaConsumed = (next - bannerExpandAnim.value) * 380f
                    scope.launch { bannerExpandAnim.snapTo(next) }
                    return Offset(0f, deltaConsumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.Drag && atTop && available.y > 0f && consumed.y == 0f) {
                    val next = (bannerExpandAnim.value + available.y / 380f).coerceIn(0f, 1.35f)
                    scope.launch { bannerExpandAnim.snapTo(next) }
                    return available
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (bannerExpandAnim.value > 0f) {
                    val target = if (bannerExpandAnim.value > 0.36f) 1f else 0f
                    scope.launch {
                        bannerExpandAnim.animateTo(
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
                        )
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OscellionProfilePalette.sheetBg(colors.isDark))
    ) {
        val tabsCount = profileTabIcons.size
        // Unified 3-Column Grid for entire screen + horizontal swipe to switch tabs
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(bannerNestedScroll)
                .pointerInput(tabsCount, selectedTabIndex) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var switched = false
                        var prevPos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dx = change.position.x - prevPos.x
                            val dy = change.position.y - prevPos.y
                            prevPos = change.position
                            totalDx += dx
                            totalDy += dy
                            if (!switched && abs(totalDx) > 96f && abs(totalDx) > abs(totalDy) * 1.6f && abs(totalDx) > slop) {
                                val nextIdx = if (totalDx < 0f) {
                                    (selectedTabIndex + 1).coerceAtMost(tabsCount - 1)
                                } else {
                                    (selectedTabIndex - 1).coerceAtLeast(0)
                                }
                                if (nextIdx != selectedTabIndex) {
                                    com.chroma.studio.chat.sound.SoundManager.playReaction()
                                    selectedTabIndex = nextIdx
                                }
                                switched = true
                                change.consume()
                            }
                        }
                    }
                },
            contentPadding = PaddingValues(bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Header Content spans all 3 columns
            item(span = { GridItemSpan(maxLineSpan) }) {
                val isMyStoryUploading = isCurrentUser && (isUploadingStory || effectiveMyStories.any { it.isUploading })
                val isMyStoryFailed = isCurrentUser && (failedStoryUpload != null || effectiveMyStories.any { it.isFailed })
                UserProfileHeroSection(
                    profile = effectiveProfile,
                    hasActiveStories = hasActiveStories,
                    worksCount = works.size + flashPosts.size,
                    isRestricted = isRestricted,
                    userId = userId,
                    isUploading = isMyStoryUploading,
                    isUploadFailed = isMyStoryFailed,
                    isOnlyFriendStory = hasOnlyFriendStory,
                    bannerProgress = bannerExpandAnim.value,
                    isStorySeen = false,
                    isCurrentUser = isCurrentUser,
                    showBackButton = showBackButton,
                    onBack = onBack,
                    onQrClick = { showShareCardModal = true },
                    onScanQrClick = onOpenQrScanner,
                    onEditBannerClick = { showBannerLibrarySheet = true },
                    onSettingsClick = { showSettingsBottomSheet = true },
                    onMoreClick = { showOtherUserOptionsSheet = true },
                    onBannerTap = {
                        scope.launch {
                            val target = if (bannerExpandAnim.value > 0.5f) 0f else 1f
                            bannerExpandAnim.animateTo(
                                targetValue = target,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f)
                            )
                        }
                    },
                    onPostsClick = {
                        selectedTabIndex = 0
                        scope.launch { gridState.animateScrollToItem(0) }
                    },
                    onAvatarClick = {
                        if (hasActiveStories || isMyStoryUploading || isMyStoryFailed) {
                            launchStoryViewer()
                        } else {
                            showAvatarOverlay = true
                        }
                    },
                    onAvatarLongClick = {
                        showAvatarActionSheet = true
                    },
                    onAvatarBoundsChanged = { bounds ->
                        profileAvatarBounds = bounds
                    },
                    onNavigateToUserList = onNavigateToUserList,
                    currentUserId = currentUserId,
                    onNavigateToProfile = { targetUid -> onNavigateToOriginal(targetUid, "") },
                    onRequireLogin = onRequireLogin
                )
            }

            if (!isCurrentUser && isBlockedByViewer) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val bannerBg = if (colors.isDark) Color(0xFF1F171A) else Color(0xFFFEF2F2)
                    val bannerBorder = Color(0xFFEF4444).copy(alpha = 0.25f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bannerBg)
                            .border(1.dp, bannerBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Lucide.Ban, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "You blocked this account",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMain
                            )
                            Text(
                                text = "Unblock to message or follow again.",
                                fontSize = 11.5.sp,
                                color = colors.textMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0A84FF),
                            modifier = Modifier.clickable {
                                isBlockedByViewer = false
                                scope.launch {
                                    val ok = com.chroma.studio.data.SafetyBlockManager.unblockUser(userId)
                                    if (ok) {
                                        ToastManager.showToast("Unblocked @${profile?.username ?: "user"}")
                                    } else {
                                        isBlockedByViewer = true
                                        ToastManager.showToast("Failed to unblock user")
                                    }
                                }
                            }
                        ) {
                            Text(
                                text = "Unblock",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                UserProfileBioDetailsSection(
                    profile = effectiveProfile,
                    isCurrentUser = isCurrentUser,
                    isFollowing = isFollowingEffective,
                    mutualFollowers = mutualFollowers,
                    userId = userId,
                    onShowShareCard = { showShareCardModal = true },
                    onNavigateToUserList = onNavigateToUserList,
                    onNavigateToProfile = { targetUid -> onNavigateToOriginal(targetUid, "") },
                    onOpenWebsiteSheet = { url, cta ->
                        websiteSheetUrl = url
                        websiteSheetCta = cta
                    }
                )
            }
            item(key = "profile_actions_tabs", span = { GridItemSpan(maxLineSpan) }) {
                UserProfileActionsStoriesSection(
                    isCurrentUser = isCurrentUser,
                    isFollowing = isFollowingEffective,
                    userId = userId,
                    currentUserId = currentUserId,
                    profile = effectiveProfile,
                    filteredStories = filteredStories,
                    hasMyStory = isCurrentUser && (myStories.isNotEmpty() || filteredStories.isNotEmpty()),
                    profileTabIcons = profileTabIcons,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = { selectedTabIndex = it },
                    onToggleFollow = {
                        if (currentUserId == null) onRequireLogin()
                        else {
                            val isPrivate = profile?.isPrivateAccount == true
                            if (isPrivate && !isFollowingEffective) {
                                if (isFollowRequested) {
                                    isFollowRequested = false
                                    scope.launch { discoverVm.repository.setFollow(currentUserId, userId, false) }
                                } else {
                                    isFollowRequested = true
                                    scope.launch { discoverVm.repository.setFollow(currentUserId, userId, true) }
                                }
                            } else {
                                discoverVm.toggleFollow(userId, currentUserId, baseFollowing = isFollowingEffective)
                            }
                        }
                    },
                    onNavigateToEditProfile = onNavigateToEditProfile,
                    onShowShareCard = { showShareCardModal = true },
                    onNavigateToChat = onNavigateToChat,
                    onMyStoryClick = {
                        if (myStories.isNotEmpty() || filteredStories.isNotEmpty()) {
                            storyViewerInitialIndex = if (isCurrentUser) -1 else 0
                            showStoryViewer = true
                        } else {
                            showStoryCreationSheet = true
                        }
                    },
                    onAddStoryClick = {
                        showStoryCreationSheet = true
                    },
                    onStoryClick = { groupIdx ->
                        val targetGroup = filteredStories.getOrNull(groupIdx)
                        val fullIdx = if (targetGroup != null) allStoryGroups.indexOfFirst { it.userId == targetGroup.userId } else groupIdx
                        storyViewerInitialIndex = if (fullIdx >= 0) fullIdx else 0
                        showStoryViewer = true
                    },
                    storyVm = storyVm,
                    isFollowRequested = isFollowRequested,
                    onHighlightClick = { hl ->
                        val launchViewer: (List<Story>) -> Unit = { stories ->
                            val permanentStories = if (stories.isNotEmpty()) stories else {
                                listOf(
                                    Story(
                                        id = hl.id,
                                        userId = userId,
                                        mediaUrl = hl.coverUrl ?: "",
                                        textContent = hl.title,
                                        isHighlight = true,
                                        highlightTitle = hl.title
                                    )
                                )
                            }
                            activeHighlightTitle = hl.title
                            highlightStoriesViewerGroup = UserStoryGroup(
                                userId = userId,
                                userProfile = effectiveProfile ?: UserProfile(uid = userId),
                                stories = permanentStories
                            )
                            storyViewerInitialIndex = 0
                            showStoryViewer = true
                        }

                        if (hl.storyIds.isNotEmpty()) {
                            storyVm.fetchStoriesForHighlight(
                                com.chroma.studio.model.StoryHighlight(
                                    id = hl.id,
                                    userId = userId,
                                    title = hl.title,
                                    coverUrl = hl.coverUrl ?: "",
                                    storyIds = hl.storyIds
                                )
                            ) { stories ->
                                if (stories.isNotEmpty()) {
                                    launchViewer(stories)
                                } else {
                                    storyVm.loadHighlightStories(userId, hl.title, launchViewer)
                                }
                            }
                        } else {
                            storyVm.loadHighlightStories(userId, hl.title, launchViewer)
                        }
                    }
                )
            }

        // Tab Content Items rendered directly into LazyVerticalGrid
        if (isRestricted) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "private_account_gate") {
                val lockGraphicState = rememberAppleGraphicAnimationState()
                AppleEmptyTabState(
                    graphic = {
                        AppleLockGraphic(
                            modifier = Modifier.size(150.dp),
                            state = lockGraphicState,
                            enableClickToAnimate = true
                        )
                    },
                    title = "This Account is Private",
                    subtitle = "Follow this account to see their works, posts, and videos."
                )
            }
            if (!isBlockedByViewer && visibleSuggestions.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "private_suggested_carousel") {
                    PrivateSuggestedCreatorsSection(
                        suggestions = visibleSuggestions,
                        mutualIds = mutualSuggestionIds,
                        followingIds = globalFollowingIds,
                        requestedIds = requestedCreatorIds,
                        onOpenProfile = { targetUid -> onNavigateToOriginal(targetUid, "") },
                        onToggleFollow = handleToggleSuggestedFollow,
                        onDismissSuggestion = handleDismissSuggested,
                        onSeeAll = { showAllSuggestedSheet = true }
                    )
                }
            }
        } else {
            when (selectedTabIndex) {
                0 -> {
                    // All Content Tab (Works + Photos + Flashes unified stream)
                    if (isWorksLoading && isFlashesLoading) {
                        items(6) {
                            Box(modifier = Modifier.aspectRatio(1f).clip(RectangleShape).shimmerEffect())
                        }
                    } else if (allCombinedWorks.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp, bottom = 120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileEmptyState(
                                    type = ProfileEmptyStateType.ALL_POSTS,
                                    darkTheme = colors.isDark
                                )
                            }
                        }
                    } else {
                        items(allCombinedWorks.size, key = { allCombinedWorks[it].id }) { index ->
                            val work = allCombinedWorks[index]
                            ProfileWorkCard(
                                work = work,
                                isLiked = likedWorkIds.contains(work.id),
                                repository = repository,
                                onTogglePin = if (isCurrentUser) {
                                    {
                                        val nextPin = !work.isPinnedToProfile
                                        val coll = if (isVideoPost(work) || work.postType == "video") "flash_videos" else "community_works"
                                        scope.launch {
                                            val res = discoverVm.repository.setPinnedToProfile(coll, work.id, nextPin)
                                            if (res.isSuccess) {
                                                works = works.map {
                                                    if (it.id == work.id) it.copy(isPinnedToProfile = nextPin, pinnedAt = if (nextPin) System.currentTimeMillis() else 0L) else it
                                                }
                                                userFlashes = userFlashes.map {
                                                    if (it.id == work.id) it.copy(isPinnedToProfile = nextPin, pinnedAt = if (nextPin) System.currentTimeMillis() else 0L) else it
                                                }
                                                ToastManager.showToast(if (nextPin) "Pinned to top of profile" else "Unpinned from profile")
                                            } else {
                                                ToastManager.showToast(res.exceptionOrNull()?.message ?: "Could not update pin")
                                            }
                                        }
                                    }
                                } else null,
                                onClick = { selectedPostIndex = index }
                            )
                        }
                    }
                }
                1 -> {
                    // Posts Tab (Photos & Studio Works)
                    if (isWorksLoading) {
                        items(6) {
                            Box(modifier = Modifier.aspectRatio(1f).clip(RectangleShape).shimmerEffect())
                        }
                    } else if (photoAndArtPosts.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp, bottom = 120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileEmptyState(
                                    type = ProfileEmptyStateType.POSTS,
                                    darkTheme = colors.isDark
                                )
                            }
                        }
                    } else {
                        items(photoAndArtPosts.size, key = { photoAndArtPosts[it].id }) { index ->
                            val work = photoAndArtPosts[index]
                            ProfileWorkCard(
                                work = work,
                                isLiked = likedWorkIds.contains(work.id),
                                repository = repository,
                                onTogglePin = if (isCurrentUser) {
                                    {
                                        val nextPin = !work.isPinnedToProfile
                                        scope.launch {
                                            val res = discoverVm.repository.setPinnedToProfile("community_works", work.id, nextPin)
                                            if (res.isSuccess) {
                                                works = works.map {
                                                    if (it.id == work.id) it.copy(isPinnedToProfile = nextPin, pinnedAt = if (nextPin) System.currentTimeMillis() else 0L) else it
                                                }
                                                ToastManager.showToast(if (nextPin) "Pinned to top of profile" else "Unpinned from profile")
                                            } else {
                                                ToastManager.showToast(res.exceptionOrNull()?.message ?: "Could not update pin")
                                            }
                                        }
                                    }
                                } else null,
                                onClick = { selectedPostIndex = index }
                            )
                        }
                    }
                }
                2 -> {
                    // Flash Videos Tab
                    if (isFlashesLoading && isWorksLoading && flashPosts.isEmpty()) {
                        items(6) {
                            Box(modifier = Modifier.aspectRatio(9f / 16f).clip(RectangleShape).shimmerEffect())
                        }
                    } else if (flashPosts.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp, bottom = 120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileEmptyState(
                                    type = ProfileEmptyStateType.FLASH,
                                    darkTheme = colors.isDark
                                )
                            }
                        }
                    } else {
                        items(
                            count = flashPosts.size,
                            key = { index ->
                                val id = flashPosts[index].id
                                if (id.isNotBlank()) id else "flash_$index"
                            }
                        ) { index ->
                            val flash = flashPosts[index]
                            ProfileFlashCard(
                                flash = flash,
                                isOwner = isCurrentUser,
                                onClick = { selectedPostIndex = index },
                                onTogglePinClick = if (isCurrentUser) {
                                    {
                                        val nextPin = !flash.isPinnedToProfile
                                        scope.launch {
                                            val res = discoverVm.repository.setPinnedToProfile("flash_videos", flash.id, nextPin)
                                            if (res.isSuccess) {
                                                userFlashes = userFlashes.map {
                                                    if (it.id == flash.id) it.copy(isPinnedToProfile = nextPin, pinnedAt = if (nextPin) System.currentTimeMillis() else 0L) else it
                                                }
                                                works = works.map {
                                                    if (it.id == flash.id) it.copy(isPinnedToProfile = nextPin, pinnedAt = if (nextPin) System.currentTimeMillis() else 0L) else it
                                                }
                                                ToastManager.showToast(if (nextPin) "Pinned to top of profile" else "Unpinned from profile")
                                            } else {
                                                ToastManager.showToast(res.exceptionOrNull()?.message ?: "Could not update pin")
                                            }
                                        }
                                    }
                                } else null,
                                onDeleteClick = { flashToDelete = flash }
                            )
                        }
                    }
                }
                3 -> {
                    // Remixes Tab
                    if (isWorksLoading) {
                        items(6) {
                            Box(modifier = Modifier.aspectRatio(1f).clip(RectangleShape).shimmerEffect())
                        }
                    } else if (remixWorks.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp, bottom = 120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileEmptyState(
                                    type = ProfileEmptyStateType.REMIXES,
                                    darkTheme = colors.isDark
                                )
                            }
                        }
                    } else {
                        items(remixWorks.size, key = { remixWorks[it].id }) { index ->
                            val work = remixWorks[index]
                            ProfileWorkCard(
                                work = work,
                                isLiked = likedWorkIds.contains(work.id),
                                repository = repository,
                                onClick = { selectedPostIndex = index }
                            )
                        }
                    }
                }
                4 -> {
                    // Saved / Bookmarks Tab (Only visible to account owner)
                    if (isSavedLoading) {
                        items(6) {
                            Box(modifier = Modifier.aspectRatio(1f).clip(RectangleShape).shimmerEffect())
                        }
                    } else if (savedWorks.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp, bottom = 120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileEmptyState(
                                    type = ProfileEmptyStateType.SAVED,
                                    darkTheme = colors.isDark
                                )
                            }
                        }
                    } else {
                        items(savedWorks.size, key = { savedWorks[it].id }) { index ->
                            val work = savedWorks[index]
                            ProfileWorkCard(
                                work = work,
                                isLiked = likedWorkIds.contains(work.id),
                                repository = repository,
                                showSavedBadge = true,
                                onClick = { selectedPostIndex = index }
                            )
                        }
                    }
                }
            }
        }
    }

    // Morphing Sticky Compact Header + Docked Sticky 5-Tab Bar
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val stickyDensity = androidx.compose.ui.platform.LocalDensity.current
    val stickyHeaderBottomPx = with(stickyDensity) { (statusBarTop + 56.dp).toPx() }
    val tabsBarHeightPx = with(stickyDensity) { 60.dp.toPx() }
    val showCompactHeader by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 92
        }
    }
    val showStickyTabs by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val actionsItem = layoutInfo.visibleItemsInfo.find { it.key == "profile_actions_tabs" }
            if (actionsItem != null) {
                (actionsItem.offset.y + actionsItem.size.height - tabsBarHeightPx) <= stickyHeaderBottomPx
            } else {
                gridState.firstVisibleItemIndex >= 2
            }
        }
    }
    val stickyTabLabels = remember(isCurrentUser, profileTabIcons.size) {
        if (isCurrentUser || profileTabIcons.size >= 5) {
            listOf("All", "Posts", "Flash", "Remixes", "Saved")
        } else {
            listOf("All", "Posts", "Flash", "Remixes")
        }
    }

    AnimatedVisibility(
        visible = showCompactHeader,
        enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { -it }),
        exit = fadeOut(tween(150)) + slideOutVertically(targetOffsetY = { -it }),
        modifier = Modifier.align(Alignment.TopCenter)
    ) {
        Surface(
            color = OscellionProfilePalette.sheetBg(colors.isDark).copy(alpha = 0.94f),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val topIconBg = if (colors.isDark) Color(0xFF182030) else Color(0xFFF4F7FD)
                    val topIconRim = OscellionProfilePalette.hairline(colors.isDark)
                    val actionIconTint = OscellionProfilePalette.inkPrimary(colors.isDark)

                    // Left: Back/Top button + 32dp Avatar + Name + Verified + @username (tap identity to scroll top)
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showBackButton) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(topIconBg)
                                    .clickable {
                                        com.chroma.studio.chat.sound.SoundManager.playReaction()
                                        onBack()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Lucide.ChevronLeft,
                                    contentDescription = "Back",
                                    tint = actionIconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    scope.launch { gridState.animateScrollToItem(0) }
                                }
                        ) {
                            val compactAvatar = profile?.avatarUrl.orEmpty().trim()
                            val compactPreset = remember(compactAvatar) { getAvatarPresetDrawableRes(compactAvatar) }
                            val compactCustom = compactAvatar.isNotBlank() && !compactAvatar.contains("default_avatar") && compactPreset == null
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, if (colors.isDark) Color(0xFF283247) else Color(0xFFDCE5F4), CircleShape)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    compactPreset != null -> Image(
                                        painter = painterResource(id = compactPreset),
                                        contentDescription = profile?.displayName ?: "Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    compactCustom -> AsyncImage(
                                        model = compactAvatar,
                                        contentDescription = profile?.displayName ?: "Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    else -> MacOsDefaultAvatarCanvas(modifier = Modifier.fillMaxSize())
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = profile?.displayName ?: "",
                                        color = actionIconTint,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        fontFamily = InterFontFamily,
                                        lineHeight = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = ScreenTightTextStyle,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (profile?.verified == true) {
                                        VerifiedBadge(
                                            size = 14.dp,
                                            tone = profile?.verifiedTone,
                                            userId = profile?.uid ?: userId,
                                            showGlow = false
                                        )
                                    }
                                }
                                Text(
                                    text = "@${profile?.username ?: ""}",
                                    color = OscellionProfilePalette.inkMuted(colors.isDark),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = InterFontFamily,
                                    lineHeight = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = ScreenTightTextStyle
                                )
                            }
                        }
                    }

                    // Right: Compact Follow/Edit pill + 3-dot more menu trigger
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        var showCompactOwnerMenu by remember { mutableStateOf(false) }
                        if (isCurrentUser) {
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(CircleShape)
                                    .background(topIconBg)
                                    .clickable {
                                        com.chroma.studio.chat.sound.SoundManager.playReaction()
                                        onNavigateToEditProfile()
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Edit",
                                    color = actionIconTint,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = ScreenTightTextStyle
                                )
                            }
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            com.chroma.studio.chat.sound.SoundManager.playReaction()
                                            showCompactOwnerMenu = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Lucide.EllipsisVertical,
                                        contentDescription = "More Options",
                                        tint = actionIconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                ProfileOwnerOverflowDropdownMenu(
                                    expanded = showCompactOwnerMenu,
                                    onDismissRequest = { showCompactOwnerMenu = false },
                                    onScanQrClick = onOpenQrScanner,
                                    onQrClick = { showShareCardModal = true },
                                    onSettingsClick = { showSettingsBottomSheet = true }
                                )
                            }
                        } else {
                            if (isFollowingEffective || isFollowRequested) {
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .background(topIconBg)
                                        .clickable {
                                            if (currentUserId == null) onRequireLogin()
                                            else {
                                                val isPrivate = profile?.isPrivateAccount == true
                                                if (isPrivate && !isFollowingEffective) {
                                                    isFollowRequested = false
                                                    scope.launch { discoverVm.repository.setFollow(currentUserId, userId, false) }
                                                } else {
                                                    discoverVm.toggleFollow(userId, currentUserId, baseFollowing = isFollowingEffective)
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isFollowingEffective) "Following" else "Requested",
                                        color = actionIconTint,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = ScreenTightTextStyle
                                    )
                                }
                            } else {
                                OscellionPrimaryGradientButton(
                                    onClick = {
                                        if (currentUserId == null) onRequireLogin()
                                        else {
                                            val isPrivate = profile?.isPrivateAccount == true
                                            if (isPrivate) {
                                                isFollowRequested = true
                                                scope.launch { discoverVm.repository.setFollow(currentUserId, userId, true) }
                                            } else {
                                                discoverVm.toggleFollow(userId, currentUserId, baseFollowing = false)
                                            }
                                        }
                                    },
                                    height = 32.dp
                                ) {
                                    Text(
                                        text = "Follow",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        style = ScreenTightTextStyle
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        com.chroma.studio.chat.sound.SoundManager.playReaction()
                                        showOtherUserOptionsSheet = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Lucide.EllipsisVertical,
                                    contentDescription = "More Options",
                                    tint = actionIconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (showStickyTabs) {
                    OscellionProfileTabsBar(
                        tabs = stickyTabLabels,
                        selectedIndex = selectedTabIndex,
                        isDark = colors.isDark,
                        onSelectTab = {
                            com.chroma.studio.chat.sound.SoundManager.playReaction()
                            selectedTabIndex = it
                        }
                    )
                } else {
                    HorizontalDivider(thickness = 1.dp, color = OscellionProfilePalette.hairline(colors.isDark))
                }
            }
        }
    }

    // Floating Draggable 50x50 Vinyl Music Player
    if (selectedPostIndex == null && !showStoryViewer && !showAvatarOverlay) {
        FloatingDraggableProfileMusicPlayer(
            profile = effectiveProfile,
            works = works,
            flashes = flashPosts,
            context = context,
            isDark = colors.isDark,
            isOwnProfile = isCurrentUser,
            onProfileMusicUpdated = { updated ->
                profile = if (updated == null) {
                    profile?.copy(
                        musicTrackId = null,
                        musicTitle = null,
                        musicArtist = null,
                        musicAlbum = null,
                        musicCoverUrl = null,
                        musicAudioUrl = null,
                        musicStartSec = 0,
                        musicDurationSec = 0,
                        musicShowLyrics = true
                    )
                } else {
                    profile?.copy(
                        musicTrackId = updated.trackId,
                        musicTitle = updated.title,
                        musicArtist = updated.artist,
                        musicAlbum = updated.album,
                        musicCoverUrl = updated.coverUrl,
                        musicAudioUrl = updated.audioUrl,
                        musicStartSec = updated.startSec,
                        musicDurationSec = updated.durationSec,
                        musicShowLyrics = updated.showLyricsSticker
                    )
                }
            }
        )
    }

    // Clean Website URL Bottom Slider (displays only complete URL + single CTA button)
    OscellionBottomSlider(
        visible = websiteSheetUrl != null,
        isDark = colors.isDark,
        onDismiss = { websiteSheetUrl = null }
    ) {
        val targetUrl = websiteSheetUrl ?: ""
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = targetUrl,
                color = OscellionProfilePalette.inkPrimary(colors.isDark),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 20.sp,
                style = ScreenTightTextStyle
            )

            OscellionPrimaryGradientButton(
                onClick = {
                    val openTarget = targetUrl
                    websiteSheetUrl = null
                    try {
                        com.chroma.studio.ui.components.InAppBrowserManager.openUrl(openTarget)
                    } catch (_: Exception) {
                        ToastManager.showToast("Could not open link")
                    }
                },
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = websiteSheetCta,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = ScreenTightTextStyle
                )
            }
        }
    }

    // Floating Wheel Spinner for Pull-To-Refresh / Syncing State
    androidx.compose.animation.AnimatedVisibility(
        visible = isRefreshing,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 52.dp)
    ) {
        Box(
            modifier = Modifier
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(if (colors.isDark) Color(0xFF1E222A) else Color.White)
                .padding(8.dp)
        ) {
            OscellionWheelSpinner(size = 20.dp, strokeWidth = 2.2.dp, color = Color(0xFF0A84FF))
        }
    }

    // Intercept back button when fullscreen post viewer is open
    androidx.activity.compose.BackHandler(enabled = selectedPostIndex != null) {
        selectedPostIndex = null
    }

    // Full Screen Feed Overlay
    AnimatedVisibility(
        visible = selectedPostIndex != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        if (selectedPostIndex != null) {
            val activeList = remember(selectedTabIndex, allCombinedWorks, photoAndArtPosts, flashDiscoverPosts, remixWorks, savedWorks, works) {
                when (selectedTabIndex) {
                    0 -> allCombinedWorks
                    1 -> photoAndArtPosts
                    2 -> flashDiscoverPosts
                    3 -> remixWorks
                    4 -> savedWorks
                    else -> works
                }
            }

            val safeIndex = (selectedPostIndex ?: 0).coerceIn(0, (activeList.size - 1).coerceAtLeast(0))
            val feedListState = rememberLazyListState(initialFirstVisibleItemIndex = safeIndex)
            var isProfileFeedMuted by remember { mutableStateOf(false) }
            val activePlayingPostId by remember(feedListState, activeList) {
                derivedStateOf {
                    val layoutInfo = feedListState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    if (visibleItems.isEmpty()) return@derivedStateOf null
                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                    val closest = visibleItems.minByOrNull { item ->
                        val itemCenter = item.offset + item.size / 2
                        kotlin.math.abs(itemCenter - viewportCenter)
                    }
                    closest?.let { activeList.getOrNull(it.index)?.id }
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
                LazyColumn(
                    state = feedListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = statusBarTop + 56.dp, bottom = 24.dp)
                ) {
                    items(activeList) { work ->
                        FeedPostCard(
                            work = work,
                            isLiked = likedWorkIds.contains(work.id),
                            isSaved = savedWorkIds.contains(work.id),
                            isInViewport = (activePlayingPostId == work.id),
                            isFeedMuted = isProfileFeedMuted,
                            onToggleFeedMute = { isProfileFeedMuted = !isProfileFeedMuted },
                            onFlashVideoClick = onOpenFlashVideo,
                            repository = repository,
                            onRequireLogin = onRequireLogin,
                            onLikeClick = {
                                if (currentUserId != null) {
                                    val willBeLiked = !likedWorkIds.contains(work.id)
                                    discoverVm.toggleLike(work.id, currentUserId)
                                    works = works.map {
                                        if (it.id == work.id) {
                                            val wasLikedInPost = it.likedBy.contains(currentUserId)
                                            val newLikedBy = if (willBeLiked) (it.likedBy + currentUserId).distinct() else (it.likedBy - currentUserId)
                                            val baseLikes = maxOf(it.likesCount, it.likedBy.size)
                                            val nextCount = when {
                                                willBeLiked && !wasLikedInPost -> maxOf(baseLikes + 1, newLikedBy.size)
                                                !willBeLiked && wasLikedInPost -> maxOf(0, baseLikes - 1)
                                                else -> maxOf(baseLikes, newLikedBy.size)
                                            }
                                            it.copy(
                                                likesCount = nextCount,
                                                likedBy = newLikedBy
                                            )
                                        } else it
                                    }
                                } else {
                                    onRequireLogin()
                                }
                            },
                            onForceLike = {
                                if (currentUserId != null) {
                                    discoverVm.toggleLike(work.id, currentUserId, forceLike = true)
                                    works = works.map {
                                        if (it.id == work.id && !it.likedBy.contains(currentUserId)) {
                                            val newLikedBy = (it.likedBy + currentUserId).distinct()
                                            val baseLikes = maxOf(it.likesCount, it.likedBy.size)
                                            it.copy(
                                                likesCount = maxOf(baseLikes + 1, newLikedBy.size),
                                                likedBy = newLikedBy
                                            )
                                        } else it
                                    }
                                } else {
                                    onRequireLogin()
                                }
                            },
                            onAuthorClick = { _ -> },
                            onDownloadClick = {
                                if (currentUserId != null) {
                                    discoverVm.trackDownload(work.id)
                                    onDownloadWork(work)
                                } else onRequireLogin()
                            },
                            onRemixWork = {
                                if (currentUserId != null) {
                                    discoverVm.trackRemix(work.id)
                                    onRemixWork(work)
                                } else onRequireLogin()
                            },
                            onRemixClick = {
                                if (currentUserId != null) {
                                    discoverVm.trackRemix(work.id)
                                    onRemixWork(work)
                                } else onRequireLogin()
                            },
                            onSaveClick = {
                                if (currentUserId != null) {
                                    discoverVm.toggleSave(work.id)
                                    if (selectedTabIndex == 4) {
                                        savedWorks = savedWorks.filter { it.id != work.id }
                                    }
                                } else onRequireLogin()
                            },
                            onShareClick = {
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, "Check out '${work.title}' by @${work.authorUsername} on Oscellion: https://oscellion.vercel.app/post/${work.id}")
                                }
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Post"))
                                if (currentUserId != null) {
                                    discoverVm.trackShare(work.id)
                                }
                            },
                            onArchiveWork = { workId -> discoverVm.archiveWork(workId) },
                            onDeleteWork = { workId ->
                                discoverVm.deleteWork(workId)
                                works = works.filter { it.id != workId }
                                userFlashes = userFlashes.filter { it.id != workId }
                                selectedPostIndex = null
                            },
                            onEditWork = { workId, title, desc -> discoverVm.updateWork(workId, title, desc) },
                            onNavigateToOriginal = onNavigateToOriginal
                        )
                    }
                }

                IconButton(
                    onClick = { selectedPostIndex = null },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = statusBarTop + 8.dp, start = 8.dp)
                ) {
                    Icon(Lucide.ArrowLeft, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }

    // Profile Media Crop & Transform Editor Modal
    if (pendingEditorUri != null) {
        ProfileMediaEditorModal(
            imageUri = pendingEditorUri!!,
            target = pendingEditorTarget,
            onDismiss = { pendingEditorUri = null },
            onCropSuccess = { croppedUri ->
                val targetMode = pendingEditorTarget
                pendingEditorUri = null
                if (targetMode == ProfileCropTarget.AVATAR) {
                    scope.launch {
                        try {
                            isUploadingAvatar = true
                            val uid = currentUserId
                            if (uid != null) {
                                val url = com.chroma.studio.data.SupabaseMediaStorage.uploadAvatarFromUri(context, uid, croppedUri)
                                if (url != null) {
                                    val saveRes = com.chroma.studio.data.DiscoverRepository.getInstance()
                                        .updateUserFieldsSafe(uid, mapOf("avatarUrl" to url))
                                    if (saveRes.isSuccess) {
                                        val updated = profile?.copy(avatarUrl = url)
                                        if (updated != null) {
                                            profile = updated
                                            com.chroma.studio.data.SavedAccountManager.saveFromProfile(context, updated)
                                        }
                                        ToastManager.showToast("Avatar updated successfully")
                                    } else {
                                        ToastManager.showToast("Error updating avatar: ${saveRes.exceptionOrNull()?.message ?: "Failed"}")
                                    }
                                } else {
                                    ToastManager.showToast("Failed to upload avatar")
                                }
                            }
                        } catch (e: Exception) {
                            ToastManager.showToast("Error updating avatar: ${e.message ?: "Failed"}")
                        } finally {
                            isUploadingAvatar = false
                        }
                    }
                } else {
                    scope.launch {
                        try {
                            isUploadingBanner = true
                            val uid = currentUserId
                            if (uid != null) {
                                val url = com.chroma.studio.data.SupabaseMediaStorage.uploadBannerFromUri(context, uid, croppedUri)
                                if (url != null) {
                                    val saveRes = com.chroma.studio.data.DiscoverRepository.getInstance()
                                        .updateUserFieldsSafe(uid, mapOf("bannerUrl" to url))
                                    if (saveRes.isSuccess) {
                                        val updated = profile?.copy(bannerUrl = url)
                                        if (updated != null) {
                                            profile = updated
                                            com.chroma.studio.data.SavedAccountManager.saveFromProfile(context, updated)
                                        }
                                        ToastManager.showToast("Banner updated successfully")
                                    } else {
                                        ToastManager.showToast("Error updating banner: ${saveRes.exceptionOrNull()?.message ?: "Failed"}")
                                    }
                                } else {
                                    ToastManager.showToast("Failed to upload banner image")
                                }
                            }
                        } catch (e: Exception) {
                            ToastManager.showToast("Error updating banner: ${e.message ?: "Failed"}")
                        } finally {
                            isUploadingBanner = false
                            showBannerLibrarySheet = false
                        }
                    }
                }
            }
        )
    }

    // Avatar Fullscreen Preview Overlay
    AnimatedVisibility(
        visible = showAvatarOverlay,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable { showAvatarOverlay = false },
            contentAlignment = Alignment.Center
        ) {
            val cleanAvatar = profile?.avatarUrl.orEmpty().trim()
            val presetRes = remember(cleanAvatar) { getAvatarPresetDrawableRes(cleanAvatar) }
            val isCustomPhoto = cleanAvatar.isNotBlank() && !cleanAvatar.contains("default_avatar") && presetRes == null

            if (presetRes != null) {
                Image(
                    painter = painterResource(id = presetRes),
                    contentDescription = "Full Avatar",
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(1f)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else if (isCustomPhoto) {
                AsyncImage(
                    model = cleanAvatar,
                    contentDescription = "Full Avatar",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentScale = ContentScale.Fit
                )
            } else {
                IosAvatarView(
                    name = profile?.displayName ?: profile?.username ?: "",
                    avatarUrl = "",
                    size = 280.dp,
                    gender = profile?.gender,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .aspectRatio(1f)
                )
            }

            IconButton(
                onClick = { showAvatarOverlay = false },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = statusBarTop + 8.dp, start = 8.dp)
            ) {
                Icon(Lucide.ArrowLeft, contentDescription = "Close", tint = Color.White)
            }

            if (isCurrentUser) {
                ChromaPillButton(
                    onClick = {
                        showAvatarOverlay = false
                        avatarGalleryLauncher.launch("image/*")
                    },
                    variant = ChromaPillVariant.Blue,
                    enabled = !isUploadingAvatar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 54.dp)
                ) {
                    Icon(Lucide.Camera, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isUploadingAvatar) "Updating..." else "Change Avatar Photo",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    // Story Viewer Overlay (Supports standard 24h stories & saved highlights independently)
    val activeHighlightGroup = highlightStoriesViewerGroup
    if (showStoryViewer && (activeHighlightGroup != null || allStoryGroups.isNotEmpty() || filteredStories.isNotEmpty() || (isCurrentUser && (myStories.isNotEmpty() || effectiveMyStories.isNotEmpty())))) {
        val currentViewerGroups = if (activeHighlightGroup != null) listOf(activeHighlightGroup) else viewerGroups
        StoryViewerScreen(
            storyGroups = currentViewerGroups,
            initialGroupIndex = storyViewerInitialIndex,
            currentUserId = currentUserId ?: "",
            storyViewModel = storyVm,
            likedStoryIds = likedStoryIds,
            myStories = if (activeHighlightGroup != null) emptyList() else effectiveMyStories,
            currentUserProfile = if (isCurrentUser) profile else null,
            isHighlightViewer = activeHighlightGroup != null,
            activeHighlightTitle = activeHighlightTitle,
            originBoundsInWindow = if (activeHighlightGroup == null) storyViewerOriginBounds else null,
            onClose = {
                showStoryViewer = false
                highlightStoriesViewerGroup = null
                activeHighlightTitle = null
                storyViewerOriginBounds = null
            },
            onAuthorClick = { clickedUid ->
                showStoryViewer = false
                highlightStoriesViewerGroup = null
                activeHighlightTitle = null
                storyViewerOriginBounds = null
                if (clickedUid != userId && clickedUid.isNotBlank()) {
                    onNavigateToOriginal(clickedUid, "")
                }
            },
            onReplySend = { authorId, text, storyId, thumbUrl ->
                val myUid = currentUserId ?: ""
                if (authorId.isNotBlank() && authorId != myUid && myUid.isNotBlank()) {
                    scope.launch(Dispatchers.IO) {
                        val chatRepo = com.chroma.studio.data.ChatRepository.getInstance()
                        val roomId = chatRepo.getOrCreateChatRoom(authorId)?.id
                            ?: if (myUid < authorId) "${myUid}_${authorId}" else "${authorId}_${myUid}"
                        chatRepo.sendMessage(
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

    // Avatar Action Sheet (Choose: "View Story" or "View Profile Photo")
    if (showAvatarActionSheet) {
        ProfileAvatarActionBottomSheet(
            profile = profile,
            hasActiveStories = hasActiveStories,
            storyCount = storyCount,
            isCurrentUser = isCurrentUser,
            isOnlyFriendStory = hasOnlyFriendStory,
            onViewStory = {
                showAvatarActionSheet = false
                launchStoryViewer()
            },
            onViewProfilePhoto = {
                showAvatarActionSheet = false
                showAvatarOverlay = true
            },
            onChangePhoto = if (isCurrentUser) {
                {
                    showAvatarActionSheet = false
                    avatarGalleryLauncher.launch("image/*")
                }
            } else null,
            onDismissRequest = { showAvatarActionSheet = false }
        )
    }

    // Story Creation Options Bottom Sheet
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
        val onlyFriends by storyVm.onlyFriendsIds.collectAsState()
        ShareStoryAudienceSheet(
            onDismissRequest = {
                showShareStoryAudienceSheet = false
            },
            onSharePublic = {
                showShareStoryAudienceSheet = false
                val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                pendingUploadStoryUri = null
                editingStoryImageUri = null
                storyVm.uploadStory(context, uri, audienceType = "public")
                com.chroma.studio.ui.components.ToastManager.showToast("Sharing your story... 🌟")
            },
            onShareOnlyFriends = {
                showShareStoryAudienceSheet = false
                val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                pendingUploadStoryUri = null
                editingStoryImageUri = null
                storyVm.uploadStory(context, uri, audienceType = "only_friends", customAudienceIds = onlyFriends)
                com.chroma.studio.ui.components.ToastManager.showToast("Shared with Only Friend! ⭐")
            },
            onSharePublicWithHighlight = { saveAsHighlight, highlightTitle ->
                showShareStoryAudienceSheet = false
                val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                pendingUploadStoryUri = null
                editingStoryImageUri = null
                storyVm.uploadStory(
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
                storyVm.uploadStory(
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
    if (showOnlyFriendsManagementSheet) {
        OnlyFriendsManagementSheet(
            storyViewModel = storyVm,
            onDismissRequest = { showOnlyFriendsManagementSheet = false }
        )
    }

    androidx.activity.compose.BackHandler(enabled = showStoryCamera) {
        showStoryCamera = false
    }
    androidx.activity.compose.BackHandler(enabled = editingStoryImageUri != null) {
        editingStoryImageUri = null
    }
    androidx.activity.compose.BackHandler(enabled = showStoryGalleryPicker) {
        showStoryGalleryPicker = false
    }
    androidx.activity.compose.BackHandler(enabled = showStoryCreationSheet) {
        showStoryCreationSheet = false
    }
    androidx.activity.compose.BackHandler(enabled = showStoryViewer) {
        showStoryViewer = false
    }

    // Apple ID / NameDrop Share Card Bottom Sheet
    if (showShareCardModal && profile != null) {
        AppleProfileCardSheet(
            profile = profile!!,
            userId = userId,
            worksCount = works.size,
            onDismiss = { showShareCardModal = false },
            onScanQrClick = onOpenQrScanner
        )
    }

    UserProfileSettingsAndSignOutSheets(
        profile = profile,
        storyVm = storyVm,
        showSettingsBottomSheet = showSettingsBottomSheet,
        onDismissSettingsSheet = { showSettingsBottomSheet = false },
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToEditProfile = onNavigateToEditProfile,
        onNavigateToUpgradeToPro = onNavigateToUpgradeToPro,
        onShowShareCardModal = { showShareCardModal = true },
        onShowOnlyFriendsSheet = { showOnlyFriendsManagementSheet = true },
        onSelectSavedTab = { selectedTabIndex = 4 },
        showSignOutConfirm = showSignOutConfirm,
        onShowSignOutConfirm = { showSignOutConfirm = it },
        onLogout = onLogout,
        onRequireLogin = onRequireLogin
    )

    UserProfileModalsAndSheets(
        userId = userId,
        currentUserId = currentUserId,
        profile = profile,
        works = works,
        isUploadingBanner = isUploadingBanner,
        showOtherUserOptionsSheet = showOtherUserOptionsSheet,
        onDismissOtherUserOptions = { showOtherUserOptionsSheet = false },
        onShowShareCardModal = { showShareCardModal = true },
        onOpenQrScanner = onOpenQrScanner,
        onNavigateToChat = onNavigateToChat,
        isMutedStories = isMutedStories,
        onToggleMuteStories = {
            isMutedStories = !isMutedStories
            ToastManager.showToast(if (isMutedStories) "Stories from @${profile?.username ?: ""} muted" else "Stories unmuted")
        },
        showBlockConfirmDialog = showBlockConfirmDialog,
        onShowBlockConfirmDialog = { showBlockConfirmDialog = it },
        onUserBlocked = {
            isBlockedByViewer = true
            isFollowing = false
            com.chroma.studio.data.mutation.OptimisticFollowManager.removeFollowing(userId, currentUserId)
        },
        showReportUserSheet = showReportUserSheet,
        onShowReportUserSheet = { showReportUserSheet = it },
        selectedReportReason = selectedReportReason,
        onSelectReportReason = { selectedReportReason = it },
        showBannerLibrarySheet = showBannerLibrarySheet,
        onDismissBannerLibrary = { showBannerLibrarySheet = false },
        onUploadBannerFromDevice = { bannerGalleryLauncher.launch("image/*") },
        onBannerUrlUpdated = { newUrl -> profile = profile?.copy(bannerUrl = newUrl) },
        onSelectWorkForBannerCrop = { uri ->
            pendingEditorUri = uri
            pendingEditorTarget = ProfileCropTarget.BANNER
        }
    )

    if (showAllSuggestedSheet) {
        SuggestedCreatorsSeeAllSheet(
            suggestions = visibleSuggestions,
            mutualIds = mutualSuggestionIds,
            followingIds = globalFollowingIds,
            requestedIds = requestedCreatorIds,
            onOpenProfile = { targetUid -> onNavigateToOriginal(targetUid, "") },
            onToggleFollow = handleToggleSuggestedFollow,
            onDismissSuggestion = handleDismissSuggested,
            onDismissSheet = { showAllSuggestedSheet = false }
        )
    }

    // Delete Flash Video Dialog
    if (flashToDelete != null) {
        val f = flashToDelete!!
        IosAlertDialog(
            title = "Delete Flash Video?",
            message = "Are you sure you want to permanently delete this Flash video? This action cannot be undone.",
            confirmText = "Delete",
            onConfirm = {
                val targetId = f.id
                flashToDelete = null
                userFlashes = userFlashes.filter { it.id != targetId }
                works = works.filter { it.id != targetId }
                discoverVm.deleteWork(targetId)
            },
            dismissText = "Cancel",
            onDismiss = { flashToDelete = null },
            isDestructive = true
        )
    }
}
}

@Composable
private fun UserProfileSettingsAndSignOutSheets(
    profile: UserProfile?,
    storyVm: StoryViewModel,
    showSettingsBottomSheet: Boolean,
    onDismissSettingsSheet: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToUpgradeToPro: () -> Unit,
    onShowShareCardModal: () -> Unit,
    onShowOnlyFriendsSheet: () -> Unit,
    onSelectSavedTab: () -> Unit,
    showSignOutConfirm: Boolean,
    onShowSignOutConfirm: (Boolean) -> Unit,
    onLogout: (() -> Unit)?,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalOscellionColors.current

    if (showSettingsBottomSheet) {
        val isDark = colors.isDark
        ModalBottomSheet(
            onDismissRequest = onDismissSettingsSheet,
            containerColor = if (isDark) Color(0xFF0F1117) else Color(0xFFF2F4F7),
            dragHandle = { BottomSheetDefaults.DragHandle() },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            windowInsets = WindowInsets(0.dp)
        ) {
            ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Options & Settings",
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily
                    )
                    IconButton(
                        onClick = onDismissSettingsSheet,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Lucide.X, contentDescription = "Close", tint = if (isDark) Color.White else Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                    }
                }

                OneUiSettingsGroup(title = "Account & Identity") {
                    OneUiSettingsNavRow(
                        title = "Account Settings",
                        subtitle = "Manage privacy, security & alerts",
                        icon = Lucide.UserCog,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            onNavigateToSettings()
                        }
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                    OneUiSettingsNavRow(
                        title = "Edit Identity & Avatar",
                        subtitle = "Change name, avatars, and bio",
                        icon = Lucide.UserCheck,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            onNavigateToEditProfile()
                        }
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                    OneUiSettingsNavRow(
                        title = "Profile Pass Card",
                        subtitle = "Share your scannable digital card",
                        icon = Lucide.QrCode,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            onShowShareCardModal()
                        }
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                    OneUiSettingsNavRow(
                        title = "Only Friend List",
                        subtitle = "Manage close friends (${storyVm.onlyFriendsIds.collectAsState().value.size})",
                        icon = Lucide.Star,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            onShowOnlyFriendsSheet()
                        }
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                    OneUiSettingsNavRow(
                        title = "Saved Collection",
                        subtitle = "View bookmarked creations",
                        icon = Lucide.Bookmark,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            onSelectSavedTab()
                        }
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                    OneUiSettingsNavRow(
                        title = if (profile?.verified == true) "Oscellion Pro & Verified Badge" else "Upgrade to Pro",
                        subtitle = if (profile?.verified == true) "View Pro status or upgrade badge color" else "Get verified badge, Luxury colors & live status",
                        icon = Lucide.Sparkles,
                        iconColor = Color(0xFF8B5CF6),
                        onClick = {
                            onDismissSettingsSheet()
                            onNavigateToUpgradeToPro()
                        }
                    )
                }

                OneUiSettingsGroup(title = "Share & Connect") {
                    OneUiSettingsNavRow(
                        title = "Share Profile",
                        subtitle = "Share your profile link with others",
                        icon = Lucide.Share2,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Check out my profile on Oscellion: https://oscellion.vercel.app/u/${profile?.username ?: ""}")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Profile"))
                        }
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                    OneUiSettingsNavRow(
                        title = "Copy Profile Link",
                        subtitle = "oscellion.vercel.app/u/${profile?.username ?: ""}",
                        icon = Lucide.Copy,
                        iconColor = Color(0xFF0055FF),
                        onClick = {
                            onDismissSettingsSheet()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("profile_link", "https://oscellion.vercel.app/u/${profile?.username ?: ""}"))
                            ToastManager.showToast("Profile link copied")
                        }
                    )
                }

                OneUiSettingsGroup(title = "Session") {
                    OneUiSettingsNavRow(
                        title = "Sign Out",
                        subtitle = "Log out from this device",
                        icon = Lucide.LogOut,
                        iconColor = Color(0xFFEF4444),
                        isDestructive = true,
                        showChevron = false,
                        onClick = {
                            onDismissSettingsSheet()
                            onShowSignOutConfirm(true)
                        }
                    )
                }
            }
        }
    }

    if (showSignOutConfirm) {
        IosAlertDialog(
            title = "Sign Out?",
            message = "Are you sure you want to log out from this device?",
            confirmText = "Sign Out",
            onConfirm = {
                onShowSignOutConfirm(false)
                if (onLogout != null) {
                    onLogout()
                } else {
                    com.chroma.studio.chat.data.ChatLocalCacheManager.clearAllOnLogout(context)
                    onRequireLogin()
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                        } catch (_: Exception) {}
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { onShowSignOutConfirm(false) },
            isDestructive = true
        )
    }
}

@Composable
private fun UserProfileModalsAndSheets(
    userId: String,
    currentUserId: String?,
    profile: UserProfile?,
    works: List<DiscoverPost>,
    isUploadingBanner: Boolean,
    showOtherUserOptionsSheet: Boolean,
    onDismissOtherUserOptions: () -> Unit,
    onShowShareCardModal: () -> Unit,
    onOpenQrScanner: (() -> Unit)?,
    onNavigateToChat: ((String) -> Unit)?,
    isMutedStories: Boolean,
    onToggleMuteStories: () -> Unit,
    showBlockConfirmDialog: Boolean,
    onShowBlockConfirmDialog: (Boolean) -> Unit,
    onUserBlocked: () -> Unit,
    showReportUserSheet: Boolean,
    onShowReportUserSheet: (Boolean) -> Unit,
    selectedReportReason: String,
    onSelectReportReason: (String) -> Unit,
    showBannerLibrarySheet: Boolean,
    onDismissBannerLibrary: () -> Unit,
    onUploadBannerFromDevice: () -> Unit,
    onBannerUrlUpdated: (String) -> Unit,
    onSelectWorkForBannerCrop: (Uri) -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (showOtherUserOptionsSheet) {
        val isDark = colors.isDark
        val rowDivider = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        val rowText = if (isDark) Color(0xFFF5F5F7) else Color(0xFF111113)
        val mutedIcon = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)
        ModalBottomSheet(
            onDismissRequest = onDismissOtherUserOptions,
            containerColor = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF48484A) else Color(0xFFC7C7CC))
                )
            },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            windowInsets = WindowInsets(0.dp)
        ) {
            ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                ProfileOptionSheetRow(
                    title = "Profile Pass Card QR",
                    icon = Lucide.QrCode,
                    iconTint = Color(0xFF0064FA),
                    textColor = rowText,
                    onClick = {
                        onDismissOtherUserOptions()
                        onShowShareCardModal()
                    }
                )
                HorizontalDivider(color = rowDivider, thickness = 0.75.dp)

                if (onOpenQrScanner != null) {
                    ProfileOptionSheetRow(
                        title = "Scan QR Code",
                        icon = Lucide.ScanLine,
                        iconTint = Color(0xFF0064FA),
                        textColor = rowText,
                        onClick = {
                            onDismissOtherUserOptions()
                            onOpenQrScanner()
                        }
                    )
                    HorizontalDivider(color = rowDivider, thickness = 0.75.dp)
                }

                ProfileOptionSheetRow(
                    title = "Copy Profile URL",
                    icon = Lucide.Copy,
                    iconTint = mutedIcon,
                    textColor = rowText,
                    onClick = {
                        onDismissOtherUserOptions()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("profile_link", "https://oscellion.vercel.app/u/${profile?.username ?: ""}"))
                        ToastManager.showToast("Profile link copied!")
                    }
                )
                HorizontalDivider(color = rowDivider, thickness = 0.75.dp)

                ProfileOptionSheetRow(
                    title = "Direct Message",
                    icon = Lucide.MessageCircle,
                    iconTint = mutedIcon,
                    textColor = rowText,
                    onClick = {
                        onDismissOtherUserOptions()
                        onNavigateToChat?.invoke(userId)
                    }
                )
                HorizontalDivider(color = rowDivider, thickness = 0.75.dp)

                ProfileOptionSheetRow(
                    title = if (isMutedStories) "Unmute Stories" else "Mute Stories",
                    icon = if (isMutedStories) Lucide.Bell else Lucide.BellOff,
                    iconTint = mutedIcon,
                    textColor = rowText,
                    onClick = {
                        onDismissOtherUserOptions()
                        onToggleMuteStories()
                    }
                )
                HorizontalDivider(color = rowDivider, thickness = 0.75.dp)

                val restrictedSet by com.chroma.studio.data.SafetyBlockManager.restrictedUserIds.collectAsState()
                val isRestrictedUser = userId in restrictedSet
                ProfileOptionSheetRow(
                    title = if (isRestrictedUser) "Unrestrict Account" else "Restrict Account",
                    icon = Lucide.ShieldAlert,
                    iconTint = mutedIcon,
                    textColor = rowText,
                    onClick = {
                        onDismissOtherUserOptions()
                        scope.launch {
                            val ok = com.chroma.studio.data.SafetyBlockManager.setUserRestricted(userId, !isRestrictedUser)
                            if (ok) {
                                ToastManager.showToast(if (!isRestrictedUser) "Account restricted" else "Restriction removed")
                            }
                        }
                    }
                )
                HorizontalDivider(color = rowDivider, thickness = 0.75.dp)

                ProfileOptionSheetRow(
                    title = "Report Account",
                    icon = Lucide.Flag,
                    iconTint = Color(0xFFDC2626),
                    textColor = Color(0xFFDC2626),
                    onClick = {
                        onDismissOtherUserOptions()
                        onShowReportUserSheet(true)
                    }
                )
                HorizontalDivider(color = rowDivider, thickness = 0.75.dp)

                ProfileOptionSheetRow(
                    title = "Block User",
                    icon = Lucide.Ban,
                    iconTint = Color(0xFFDC2626),
                    textColor = Color(0xFFDC2626),
                    onClick = {
                        onDismissOtherUserOptions()
                        onShowBlockConfirmDialog(true)
                    }
                )
            }
        }
    }

    if (showBlockConfirmDialog) {
        IosAlertDialog(
            title = "Block @${profile?.username ?: "User"}?",
            message = "They will not be able to message you or view your profile and posts. They will not be notified that you blocked them.",
            confirmText = "Block",
            onConfirm = {
                onShowBlockConfirmDialog(false)
                val uid = currentUserId ?: return@IosAlertDialog
                scope.launch {
                    val ok = com.chroma.studio.data.SafetyBlockManager.blockUser(userId)
                    if (ok) {
                        try {
                            com.chroma.studio.data.DiscoverRepository.getInstance().setFollow(uid, userId, false)
                            com.chroma.studio.data.mutation.OptimisticFollowManager.removeFollowing(userId, uid)
                        } catch (_: Exception) {}
                        ToastManager.showToast("@${profile?.username ?: ""} has been blocked")
                        onUserBlocked()
                    } else {
                        ToastManager.showToast("Failed to block user")
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { onShowBlockConfirmDialog(false) },
            isDestructive = true
        )
    }

    if (showReportUserSheet) {
        val isDark = colors.isDark
        ModalBottomSheet(
            onDismissRequest = { onShowReportUserSheet(false) },
            containerColor = if (isDark) Color(0xFF0F1117) else Color(0xFFF2F2F7),
            dragHandle = { BottomSheetDefaults.DragHandle() },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            windowInsets = WindowInsets(0.dp)
        ) {
            ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Report @${profile?.username ?: ""}",
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = InterFontFamily
                        )
                        Text(
                            "Why are you reporting this account?",
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontSize = 12.sp,
                            fontFamily = InterFontFamily
                        )
                    }
                    IconButton(
                        onClick = { onShowReportUserSheet(false) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Lucide.X, contentDescription = "Close", tint = if (isDark) Color.White else Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                    }
                }

                val reportReasons = listOf(
                    "Spam, Scam, or Fraud",
                    "Harassment, Bullying, or Hate Speech",
                    "Inappropriate or Sensitive Media",
                    "Impersonation or False Identity",
                    "Violence or Dangerous Activity"
                )

                OneUiSettingsGroup(title = "Report Reason") {
                    reportReasons.forEachIndexed { idx, reason ->
                        val isSelected = selectedReportReason == reason
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectReportReason(reason) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reason,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                fontFamily = InterFontFamily
                            )
                            com.chroma.studio.ui.components.AppleRadioControl(
                                selected = isSelected,
                                onClick = { onSelectReportReason(reason) },
                                accentColor = Color(0xFF0A84FF)
                            )
                        }
                        if (idx < reportReasons.lastIndex) {
                            HorizontalDivider(color = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0), thickness = 0.5.dp)
                        }
                    }
                }

                com.chroma.studio.ui.components.ApplePrimaryButton(
                    text = "Submit Report",
                    onClick = {
                        onShowReportUserSheet(false)
                        val uid = currentUserId ?: "anonymous"
                        scope.launch {
                            try {
                                FirebaseFirestore.getInstance().collection("reports").add(
                                    mapOf(
                                        "reporterId" to uid,
                                        "reportedUserId" to userId,
                                        "reportedUsername" to (profile?.username ?: ""),
                                        "reason" to selectedReportReason,
                                        "type" to "user_profile",
                                        "timestamp" to System.currentTimeMillis()
                                    )
                                ).await()
                                ToastManager.showToast("Report submitted. Thank you for keeping Oscellion safe.")
                            } catch (_: Exception) {
                                ToastManager.showToast("Failed to submit report")
                            }
                        }
                    },
                    isDestructive = true,
                    height = 48.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showBannerLibrarySheet) {
        val isDark = colors.isDark
        val sheetSurface = OscellionProfilePalette.sheetBg(isDark)
        val inkMain = OscellionProfilePalette.inkPrimary(isDark)
        val inkSub = OscellionProfilePalette.subInk(isDark)
        val pillTrack = OscellionProfilePalette.softPill(isDark)
        val pillCard = OscellionProfilePalette.pillSurface(isDark)
        ModalBottomSheet(
            onDismissRequest = { if (!isUploadingBanner) onDismissBannerLibrary() },
            containerColor = sheetSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF3A4458) else Color(0xFFCBD5E1))
                )
            },
            windowInsets = WindowInsets(0.dp)
        ) {
            ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
            var libraryTab by remember { mutableIntStateOf(0) }
            var showResetBannerConfirm by remember { mutableStateOf(false) }
            val myWorksWithImages = remember(works) { works.filter { !it.imageUrl.isNullOrBlank() } }
            val wavePresets = remember { AllBannerPresets.filter { it.id.startsWith("preset:wave_") } }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(top = 4.dp, bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Profile Banner",
                            color = inkMain,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp,
                            fontFamily = InterFontFamily,
                            style = ScreenTightTextStyle
                        )
                        Text(
                            text = "Choose a signature wave, published work, or upload from device",
                            color = inkSub,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            fontFamily = InterFontFamily
                        )
                    }
                    if (isUploadingBanner) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OscellionLoadingSpinner(modifier = Modifier.size(22.dp))
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(pillTrack)
                                .clickable {
                                    com.chroma.studio.chat.sound.SoundManager.playReaction()
                                    onDismissBannerLibrary()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close",
                                tint = inkMain,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OscellionPrimaryGradientButton(
                        onClick = {
                            com.chroma.studio.chat.sound.SoundManager.playReaction()
                            onUploadBannerFromDevice()
                        },
                        modifier = Modifier.weight(1f),
                        height = 42.dp,
                        enabled = !isUploadingBanner
                    ) {
                        Icon(
                            imageVector = Lucide.Upload,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Upload from Device",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            fontFamily = InterFontFamily,
                            style = ScreenTightTextStyle
                        )
                    }

                    if (!profile?.bannerUrl.isNullOrBlank()) {
                        val resetTint = if (isDark) Color(0xFFFF453A) else Color(0xFFFF3B30)
                        val resetBg = resetTint.copy(alpha = if (isDark) 0.16f else 0.10f)
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(resetBg)
                                .clickable(enabled = !isUploadingBanner) {
                                    com.chroma.studio.chat.sound.SoundManager.playReaction()
                                    showResetBannerConfirm = true
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Trash2,
                                contentDescription = "Reset Banner",
                                tint = resetTint,
                                modifier = Modifier.size(14.5.dp)
                            )
                            Text(
                                text = "Reset",
                                color = resetTint,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                fontFamily = InterFontFamily,
                                style = ScreenTightTextStyle
                            )
                        }
                    }
                }

                if (showResetBannerConfirm) {
                    IosAlertDialog(
                        title = "Remove Profile Banner?",
                        message = "Are you sure you want to remove your current profile banner?",
                        confirmText = "Remove",
                        isDestructive = true,
                        onConfirm = {
                            showResetBannerConfirm = false
                            val uid = currentUserId ?: return@IosAlertDialog
                            scope.launch {
                                try {
                                    val saveRes = com.chroma.studio.data.DiscoverRepository.getInstance()
                                        .updateUserFieldsSafe(uid, mapOf("bannerUrl" to ""))
                                    if (saveRes.isSuccess) {
                                        onBannerUrlUpdated("")
                                        ToastManager.showToast("Banner removed")
                                    } else {
                                        ToastManager.showToast("Failed to remove banner: ${saveRes.exceptionOrNull()?.message ?: "Error"}")
                                    }
                                } catch (e: Exception) {
                                    ToastManager.showToast("Failed to remove banner")
                                }
                                onDismissBannerLibrary()
                            }
                        },
                        dismissText = "Cancel",
                        onDismiss = { showResetBannerConfirm = false }
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Apple-style elevated segmented switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillTrack)
                        .padding(3.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Waves (${wavePresets.size})", "Works (${myWorksWithImages.size})").forEachIndexed { index, title ->
                        val isSelected = libraryTab == index
                        val segmentBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                if (isDark) Color(0xFF252E42) else Color.White
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(180),
                            label = "bannerTabBg"
                        )
                        val segmentShadow = if (isSelected && !isDark) 2.dp else 0.dp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(
                                    elevation = segmentShadow,
                                    shape = RoundedCornerShape(10.5.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.08f),
                                    spotColor = Color.Black.copy(alpha = 0.08f)
                                )
                                .clip(RoundedCornerShape(10.5.dp))
                                .background(segmentBg)
                                .clickable {
                                    com.chroma.studio.chat.sound.SoundManager.playReaction()
                                    libraryTab = index
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (isSelected) inkMain else inkSub,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontFamily = InterFontFamily,
                                style = ScreenTightTextStyle
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                when (libraryTab) {
                    0 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 390.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(wavePresets, key = { it.id }) { preset ->
                                val isSelected = profile?.bannerUrl == preset.id
                                BannerLibraryGridCard(
                                    label = preset.name,
                                    isSelected = isSelected,
                                    surfaceColor = pillCard,
                                    textColor = inkMain,
                                    onClick = {
                                        val uid = currentUserId ?: return@BannerLibraryGridCard
                                        scope.launch {
                                            try {
                                                val saveRes = com.chroma.studio.data.DiscoverRepository.getInstance()
                                                    .updateUserFieldsSafe(uid, mapOf("bannerUrl" to preset.id))
                                                if (saveRes.isSuccess) {
                                                    onBannerUrlUpdated(preset.id)
                                                    ToastManager.showToast("Banner set to ${preset.name}")
                                                } else {
                                                    ToastManager.showToast("Failed to update banner: ${saveRes.exceptionOrNull()?.message ?: "Error"}")
                                                }
                                            } catch (e: Exception) {
                                                ToastManager.showToast("Failed to update banner")
                                            }
                                            onDismissBannerLibrary()
                                        }
                                    }
                                ) {
                                    Image(
                                        painter = painterResource(id = preset.drawableRes),
                                        contentDescription = preset.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        if (myWorksWithImages.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val photosState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        ApplePhotosGraphic(
                                            modifier = Modifier.size(90.dp),
                                            state = photosState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Image Works",
                                    subtitle = "Publish a work with an image to set it as banner."
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 390.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(myWorksWithImages, key = { it.id }) { work ->
                                    val isSelected = profile?.bannerUrl == work.imageUrl
                                    BannerLibraryGridCard(
                                        label = work.title.ifBlank { "Creation" },
                                        isSelected = isSelected,
                                        surfaceColor = pillCard,
                                        textColor = inkMain,
                                        onClick = {
                                            val workImg = work.imageUrl ?: return@BannerLibraryGridCard
                                            onSelectWorkForBannerCrop(Uri.parse(workImg))
                                        }
                                    ) {
                                        AsyncImage(
                                            model = work.imageUrl,
                                            contentDescription = work.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerLibraryGridCard(
    label: String,
    isSelected: Boolean,
    surfaceColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    artwork: @Composable BoxScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    val selectedRingModifier = if (isSelected) {
        Modifier.border(2.dp, OscellionProfilePalette.BlueAccent, cardShape)
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .clip(cardShape)
            .background(surfaceColor)
            .then(selectedRingModifier)
            .clickable {
                com.chroma.studio.chat.sound.SoundManager.playReaction()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
        ) {
            artwork()
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(OscellionProfilePalette.BlueAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) OscellionProfilePalette.BlueAccent else textColor,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontFamily = InterFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = ScreenTightTextStyle
            )
        }
    }
}

@Composable
fun AppleDetailTile(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    iconGradient: List<Color>,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .clip(RoundedCornerShape(9999.dp))
            .background(colors.bg.copy(alpha = 0.5f))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(iconGradient))
                .border(0.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = label.uppercase(),
                color = Color(0xFF8E8E93),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
            Text(
                text = value,
                color = colors.textMain,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppleHorizontalDetailChip(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    iconGradient: List<Color>,
    value: String
) {
    val colors = LocalOscellionColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(colors.bg.copy(alpha = 0.5f))
            .border(0.5.dp, colors.glassBorder.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.linearGradient(iconGradient))
                .border(0.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
        Text(
            text = value,
            color = colors.textMain,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AppleDetailRow(
    icon: ImageVector,
    iconGradient: List<Color>,
    title: String,
    value: String
) {
    val colors = LocalOscellionColors.current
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
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.linearGradient(iconGradient))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(15.dp))
            }
            Text(title, color = colors.textMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Text(value, color = colors.textMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AppleSettingSheetItem(
    icon: ImageVector,
    iconGradient: List<Color>,
    title: String,
    subtitle: String,
    titleColor: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(iconGradient))
                .border(0.75.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = titleColor ?: colors.textMain,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                subtitle,
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
    }
}



@Composable
fun AppleEmptyTabState(
    graphic: (@Composable () -> Unit)? = null,
    icon: ImageVector? = null,
    title: String,
    subtitle: String
) {
    val colors = LocalOscellionColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 24.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (graphic != null) {
            graphic()
        } else if (icon != null) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(36.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = colors.textMain,
            fontSize = 17.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
            style = ScreenTightTextStyle
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = colors.textMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp,
            style = ScreenTightTextStyle
        )
    }
}

@Composable
fun ProfileFlashCard(
    flash: FlashVideo,
    isOwner: Boolean,
    onClick: () -> Unit = {},
    onTogglePinClick: (() -> Unit)? = null,
    onDeleteClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    var showMenu by remember { mutableStateOf(false) }
    val posterUrl = remember(flash.thumbnailUrl, flash.videoUrl) {
        when {
            flash.thumbnailUrl.isNotBlank() -> flash.thumbnailUrl
            flash.videoUrl.contains("/video/upload/") -> {
                val baseNoQuery = flash.videoUrl.substringBefore("?")
                val dotIdx = baseNoQuery.lastIndexOf('.')
                val asJpg = if (dotIdx > baseNoQuery.lastIndexOf('/')) {
                    baseNoQuery.substring(0, dotIdx) + ".jpg"
                } else {
                    "$baseNoQuery.jpg"
                }
                asJpg.replace("/video/upload/", "/video/upload/so_0/")
            }
            else -> ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(RectangleShape)
            .background(if (colors.isDark) colors.glassBgHover else Color(0xFFEEF3FB))
            .clickable(onClick = onClick)
    ) {
        if (posterUrl.isNotBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = flash.caption,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Play,
                    contentDescription = null,
                    tint = colors.textMuted.copy(alpha = 0.8f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (flash.isPinnedToProfile) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xD90A84FF))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Star,
                        contentDescription = "Pinned",
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = "Pinned",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (flash.collaboratorIds.isNotEmpty()) {
                Icon(
                    imageVector = Lucide.Users,
                    contentDescription = "Collaboration",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Top Flash Duration Pill (⚡ 0:24) & Owner Menu
        val flashDurationLabel = remember(flash.duration) {
            if (flash.duration > 0L) {
                val totalSec = (flash.duration / 1000L).coerceAtLeast(1L)
                "%d:%02d".format(totalSec / 60L, totalSec % 60L)
            } else {
                "Flash"
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xB8070B18))
                    .padding(horizontal = 6.dp, vertical = 2.5.dp)
            ) {
                Icon(
                    imageVector = Lucide.Zap,
                    contentDescription = "Flash",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = flashDurationLabel,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    style = ScreenTightTextStyle.copy(fontFeatureSettings = "tnum")
                )
            }

            if (isOwner) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0x99070B18))
                            .clickable { showMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.EllipsisVertical,
                            contentDescription = "Options",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    IosDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        minWidth = 176.dp,
                        maxWidth = 216.dp
                    ) {
                        if (onTogglePinClick != null) {
                            IosDropdownMenuItem(
                                text = if (flash.isPinnedToProfile) "Unpin from Profile" else "Pin to Profile",
                                icon = Lucide.Star,
                                onClick = {
                                    showMenu = false
                                    onTogglePinClick()
                                }
                            )
                        }
                        IosDropdownMenuItem(
                            text = "Delete Flash",
                            icon = Lucide.Trash2,
                            isDestructive = true,
                            onClick = {
                                showMenu = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(ChromaIcons.HeartFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = formatCount(maxOf(flash.likesCount, flash.likedBy.size)),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ProfileOptionSheetRow(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            color = textColor,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ProfileWorkCard(
    work: DiscoverPost,
    isLiked: Boolean,
    repository: WorkRepository,
    showSavedBadge: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var workspaceDoc by remember(work.jsonUrl) {
        mutableStateOf<com.chroma.studio.model.ParsedWorkspaceWork?>(LayerCache.getWorkspace(work.jsonUrl))
    }

    LaunchedEffect(work.jsonUrl) {
        if (workspaceDoc == null) {
            workspaceDoc = withContext(Dispatchers.IO) {
                repository.deserializeWorkspace(work.jsonUrl).also { LayerCache.putWorkspace(work.jsonUrl, it) }
            }
        }
    }

    val isFlashTile = isVideoPost(work) || work.postType == "video"
    val isRemixTile = work.remixedFromPostId != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RectangleShape)
            .background(Color(0xFFEEF3FB))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onTogglePin
            )
    ) {
        val previewImage = work.thumbnailUrl?.takeIf { it.isNotBlank() } ?: work.imageUrl?.takeIf { it.isNotBlank() }
        if (previewImage != null && (work.postType == "image" || isFlashTile || workspaceDoc?.layers.isNullOrEmpty())) {
            AsyncImage(
                model = previewImage,
                contentDescription = work.title,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RectangleShape),
                contentScale = ContentScale.Crop
            )
        } else if (workspaceDoc != null && workspaceDoc!!.layers.isNotEmpty()) {
            val doc = workspaceDoc!!
            val fx = doc.fx
            CanvasPreview(
                layers = doc.layers,
                shape = "full",
                borderColor = Color.Transparent,
                colorBlindMode = fx.colorBlindMode,
                postFxMode = fx.postFxMode,
                animStyle = fx.animStyle,
                animSpeed = fx.animSpeed,
                animAmount = fx.animAmount,
                textContent = fx.textContent,
                isStatic = true,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RectangleShape)
            )
        }

        when {
            showSavedBadge -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xE60064FA)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ChromaIcons.BookmarkFilled,
                        contentDescription = "Saved",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            isFlashTile -> {
                val durText = work.musicDurationSec.takeIf { it > 0 }?.let { sec ->
                    "%d:%02d".format(sec / 60, sec % 60)
                } ?: "Flash"
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xB3070B18))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Zap,
                        contentDescription = "Flash",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = durText,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        style = ScreenTightTextStyle.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
            isRemixTile -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xA6070B18)),
                    contentAlignment = Alignment.Center
                ) {
                    RemixHeartHandshakeVectorIcon(
                        tint = Color.White,
                        modifier = Modifier.size(13.5.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (work.isPinnedToProfile) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xD90A84FF))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Star,
                        contentDescription = "Pinned",
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = "Pinned",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (work.collaboratorIds.isNotEmpty()) {
                Icon(
                    imageVector = Lucide.Users,
                    contentDescription = "Collaboration",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

/**
 * Sleek Apple / Material 3 style smooth rotating wheel progress spinner
 */
@Composable
fun OscellionWheelSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    strokeWidth: Dp = 2.5.dp,
    color: Color = Color(0xFF0A84FF),
    trackColor: Color = color.copy(alpha = 0.15f)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wheelSpinner")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    CircularProgressIndicator(
        modifier = modifier
            .size(size)
            .rotate(rotation),
        color = color,
        strokeWidth = strokeWidth,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round
    )
}

/**
 * Centered sub-tab loading state with wheel spinner
 */
@Composable
fun ProfileTabLoadingState(
    message: String = "Loading creations...",
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OscellionWheelSpinner(size = 28.dp, strokeWidth = 2.5.dp, color = Color(0xFF0A84FF))
            Text(
                text = message,
                color = colors.textMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Modern Error State when Profile fails to load or offline
 */
@Composable
fun UserProfileErrorState(
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = "Back",
                            tint = colors.textMain,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        },
        containerColor = colors.bg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Lucide.WifiOff,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(36.dp)
                )

                Text(
                    text = "Profile Unavailable",
                    color = colors.textMain,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    style = ScreenTightTextStyle
                )

                Text(
                    text = "We couldn't load this profile. Please check your network connection and try again.",
                    color = colors.textMuted,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    style = ScreenTightTextStyle
                )

                Spacer(Modifier.height(4.dp))

                val retryInteraction = remember { MutableInteractionSource() }
                val isRetryPressed by retryInteraction.collectIsPressedAsState()
                val retryScale by animateFloatAsState(
                    targetValue = if (isRetryPressed) 0.95f else 1f,
                    label = "retryScale"
                )

                Box(
                    modifier = Modifier
                        .scale(retryScale)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A84FF))
                        .clickable(
                            interactionSource = retryInteraction,
                            indication = null,
                            onClick = onRetry
                        )
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Try Again",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Photorealistic Full Skeleton Screen mirroring our exact Profile Layout
 */
@Composable
fun SkeletonUserProfile(
    showBackButton: Boolean = false,
    onBack: () -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Cinematic Banner Skeleton (height 145dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .shimmerEffect()
            )

            // 2. Overlapping Avatar & Stats Card Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-45).dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Avatar Skeleton (86dp circle with theme background separation mask)
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(colors.bg)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .shimmerEffect()
                    )

                    // Stats Card Skeleton (elevated card matching our layout)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 14.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF14171E).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.90f))
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .shimmerEffect()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(11.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .shimmerEffect()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Details Section Skeleton
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-37).dp)
                    .padding(horizontal = 16.dp)
            ) {
                // Name & @username row with QR pass button placeholder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .width(150.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .shimmerEffect()
                        )
                        Box(
                            modifier = Modifier
                                .width(95.dp)
                                .height(13.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .shimmerEffect()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .shimmerEffect()
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Metadata Pills Skeleton (Role, Location, Year)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .shimmerEffect()
                    )
                    Box(
                        modifier = Modifier
                            .width(115.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .shimmerEffect()
                    )
                    Box(
                        modifier = Modifier
                            .width(76.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .shimmerEffect()
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Website Link Pill Skeleton
                Box(
                    modifier = Modifier
                        .width(165.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .shimmerEffect()
                )

                Spacer(Modifier.height(8.dp))

                // Status Line Skeleton
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .shimmerEffect()
                    )
                    Box(
                        modifier = Modifier
                            .width(190.dp)
                            .height(13.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .shimmerEffect()
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Action Buttons Skeleton (Edit Profile, Share Card)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .shimmerEffect()
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .shimmerEffect()
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Highlights / Stories Skeleton (5 circles with label lines)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    repeat(5) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .shimmerEffect()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Tab Switcher Skeleton
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .shimmerEffect()
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Grid / Content Items Skeleton (3x3 grid of square tiles)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RectangleShape)
                                        .shimmerEffect()
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(100.dp))
            }
        }

        // Top Header Bar Skeleton (overlay on top of banner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackButton) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Spacer(Modifier.size(36.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }
        }
    }
}

@Composable
fun SkeletonBanner() {
    Box(modifier = Modifier.fillMaxSize().shimmerEffect())
}

@Composable
fun SkeletonWorkCard() {
    Box(modifier = Modifier.fillMaxSize().shimmerEffect())
}

fun Modifier.shimmerEffect(): Modifier = composed {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark

    val widthPx = if (size.width > 0) size.width.toFloat() else 1000f

    val startOffsetX by transition.animateFloat(
        initialValue = -widthPx * 1.5f,
        targetValue = widthPx * 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_anim"
    )

    val baseColor = if (isDark) Color(0xFF1E222A) else Color(0xFFE8EDF3)
    val highlightColor = if (isDark) Color(0xFF2C323E) else Color(0xFFF7F9FC)

    background(
        brush = Brush.linearGradient(
            colors = listOf(
                baseColor,
                highlightColor,
                baseColor
            ),
            start = Offset(startOffsetX, 0f),
            end = Offset(startOffsetX + widthPx * 0.75f, if (size.height > 0) size.height.toFloat() else 300f)
        )
    ).onGloballyPositioned { size = it.size }
}
