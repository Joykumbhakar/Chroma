package com.chroma.studio

import com.chroma.studio.data.toChatRoomSafe
import androidx.compose.runtime.Composable
import com.chroma.studio.ui.components.OscellionLoadingSpinner

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import com.chroma.studio.ui.components.setupUnifiedEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.chroma.studio.ui.components.LocalTourAnchorRegistry
import com.chroma.studio.ui.components.OverlayTourGuideHost
import com.chroma.studio.ui.components.OverlayTourStep
import com.chroma.studio.ui.components.TourAnchorRegistry
import com.chroma.studio.ui.components.tourAnchor
import androidx.compose.runtime.remember
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.tasks.await
import androidx.compose.runtime.rememberCoroutineScope
import android.widget.Toast
import com.chroma.studio.model.ChromaWork
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashMediaType
import com.chroma.studio.ui.components.isVideoPost
import com.chroma.studio.ui.components.extractVideoUrlFromPost
import com.chroma.studio.ui.screens.HomeScreen
import com.chroma.studio.ui.screens.FlashFeedScreen
import com.chroma.studio.ui.screens.FlashPickerScreen
import com.chroma.studio.ui.screens.PostStudioScreen
import com.chroma.studio.ui.theme.OscellionTheme
import com.chroma.studio.viewmodel.HomeViewModel
import com.chroma.studio.viewmodel.FlashViewModel

import android.content.Context
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.*
import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.components.LucideFilled
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@androidx.compose.material3.ExperimentalMaterial3Api
@androidx.compose.foundation.ExperimentalFoundationApi
class HomeActivity : FragmentActivity() {

@Composable
private fun AuthenticatedRoute(
    navController: androidx.navigation.NavController,
    featureName: String = "this feature",
    content: @Composable () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isGuest = androidx.compose.runtime.remember(context) { com.chroma.studio.data.SavedAccountManager.isGuest(context) }
    if (isGuest) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            com.chroma.studio.ui.components.ToastManager.showToast("Sign in or create an account to access $featureName")
            navController.navigate("login") {
                popUpTo("main") { inclusive = false }
            }
        }
    } else {
        content()
    }
}


    private val vm: HomeViewModel by viewModels()
    private val flashVm: FlashViewModel by viewModels()
    private val commentVm: com.chroma.studio.viewmodel.FlashCommentViewModel by viewModels()
    private val discoverVm: com.chroma.studio.viewmodel.DiscoverViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle response if needed
    }

    private fun askNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun startChatNotificationListener() {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: return
        com.chroma.studio.ChatStateManager.setCurrentUserId(currentUser.uid)
        com.chroma.studio.services.ChromaMessagingService.syncTokenForCurrentUser()
        com.chroma.studio.data.SafetyBlockManager.startObserving(currentUser.uid)
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.chroma.studio.data.SupabaseChatRepository().ensurePublicKeySynced()
        }
    }

    fun enterPictureInPicture(aspectRatioNumerator: Int = 9, aspectRatioDenominator: Int = 16) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            try {
                val params = android.app.PictureInPictureParams.Builder()
                    .setAspectRatio(android.util.Rational(aspectRatioNumerator, aspectRatioDenominator))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Throwable) {}
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        // Immediately dismiss the system placeholder so the primary cinematic reveal animation runs seamlessly from cold start
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.remove()
        }
        super.onCreate(savedInstanceState)
        com.chroma.studio.chat.sound.SoundManager.init(this)
        askNotificationPermission()
        startChatNotificationListener()
        com.chroma.studio.ChromaMessagingService.syncTokenForCurrentUser()
        com.chroma.studio.security.applock.AppLockerManager.startUsageWatcherIfNeeded(applicationContext)

        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val isFirstLaunch = prefs.getBoolean("is_first_launch", true)
        val hasAcceptedTerms = prefs.getBoolean("has_accepted_terms", false)

        val isSystemDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val isDarkModePref = if (prefs.contains("is_dark_mode")) prefs.getBoolean("is_dark_mode", false) else isSystemDark
        setupUnifiedEdgeToEdge(isDark = isDarkModePref)
        val viewModePref = prefs.getString("view_mode", "GRID") ?: "GRID"
        val initialViewMode = try { com.chroma.studio.ui.screens.ViewMode.valueOf(viewModePref) } catch(e: Exception) { com.chroma.studio.ui.screens.ViewMode.GRID }
        vm.updateDarkMode(isDarkModePref)
        com.chroma.studio.chat.data.SettingsManager.getInstance(this).isDarkMode = isDarkModePref

        setContent {
            val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
            LaunchedEffect(systemInDark) {
                if (!prefs.contains("is_dark_mode")) {
                    vm.updateDarkMode(systemInDark)
                    com.chroma.studio.chat.data.SettingsManager.getInstance(this@HomeActivity).isDarkMode = systemInDark
                }
            }

            OscellionTheme(darkTheme = vm.isDarkMode) {
            com.chroma.studio.ui.components.OscellionBackground {
                val tourAnchorRegistry = remember { TourAnchorRegistry() }
                var isOverlayTourActive by remember { mutableStateOf(false) }
                var overlayTourStepIndex by remember { mutableIntStateOf(0) }
                CompositionLocalProvider(LocalTourAnchorRegistry provides tourAnchorRegistry) {


                // Refresh works list every time this screen is shown
                LaunchedEffect(Unit) { vm.refresh() }

                val navController = rememberNavController()

                LaunchedEffect(navController) {
                    com.chroma.studio.ChatStateManager.onNavigateToRoom = { roomId ->
                        try {
                            val activeRoute = navController.currentBackStackEntry?.destination?.route
                            if (activeRoute == "chat/{roomId}" || activeRoute?.startsWith("chat/") == true) {
                                navController.popBackStack()
                            }
                            navController.navigate("chat/$roomId")
                        } catch (e: Exception) {
                            android.util.Log.e("HomeActivity", "Failed to navigate from Dynamic Island", e)
                        }
                    }
                    val initialRoomId = intent.getStringExtra("room_id") ?: intent.getStringExtra("roomId")
                    val initialNotifType = intent.getStringExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_NOTIFICATION_TYPE)
                    val initialTargetId = intent.getStringExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_TARGET_ID)
                    val initialSenderId = intent.getStringExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_SENDER_ID)
                        ?: intent.getStringExtra("sender_id")
                    val isFromNotif = intent.getBooleanExtra("from_notification", false)
                    val isCallBack = intent.getBooleanExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_CALL_BACK, false)
                    val isCallBackVideo = intent.getBooleanExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_CALL_IS_VIDEO, false)
                    if ((isFromNotif || isCallBack) && (!initialRoomId.isNullOrBlank() || !initialSenderId.isNullOrBlank())) {
                        com.chroma.studio.ChatNotificationBuilder.cancelForRoom(
                            context = this@HomeActivity,
                            roomId = initialRoomId.orEmpty(),
                            senderId = initialSenderId.orEmpty()
                        )
                    }
                    if (!initialRoomId.isNullOrBlank()) {
                        if (isCallBack) {
                            com.chroma.studio.ChatStateManager.requestNotificationCallBack(
                                roomId = initialRoomId,
                                peerId = initialSenderId.orEmpty(),
                                isVideo = isCallBackVideo
                            )
                        }
                        try {
                            navController.navigate("chat/$initialRoomId")
                        } catch (e: Exception) {
                            android.util.Log.e("HomeActivity", "Failed to navigate to initial room", e)
                        }
                    } else if (isCallBack && !initialSenderId.isNullOrBlank()) {
                        val meUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                        val derivedRoomId = if (meUid.isNotBlank() && meUid < initialSenderId) "${meUid}_${initialSenderId}"
                        else if (meUid.isNotBlank()) "${initialSenderId}_${meUid}"
                        else initialSenderId
                        com.chroma.studio.ChatStateManager.requestNotificationCallBack(
                            roomId = derivedRoomId,
                            peerId = initialSenderId,
                            isVideo = isCallBackVideo
                        )
                        try {
                            navController.navigate("chat/$derivedRoomId")
                        } catch (e: Exception) {
                            android.util.Log.e("HomeActivity", "Failed to navigate to call back room", e)
                        }
                    } else if (!initialNotifType.isNullOrBlank() && !initialNotifType.equals("MESSAGE", ignoreCase = true)) {
                        try {
                            val tType = initialNotifType.uppercase()
                            val cleanTarget = initialTargetId.orEmpty().trim()
                            when {
                                tType == "FOLLOW" || tType == "FOLLOW_REQUEST" -> {
                                    if (!initialSenderId.isNullOrBlank()) {
                                        navController.navigate("userProfile/$initialSenderId")
                                    } else {
                                        navController.navigate("notifications_feed")
                                    }
                                }
                                tType == "SYSTEM_DROP" -> {
                                    if (com.chroma.studio.BuildConfig.ENABLE_SELF_OTA) {
                                        com.chroma.studio.data.AppUpdateManager.openUpdateSheet(this@HomeActivity)
                                    } else {
                                        navController.navigate("notifications_feed")
                                    }
                                }
                                cleanTarget.startsWith("flash:") || tType == "REMIX" -> {
                                    val fid = cleanTarget.removePrefix("flash:")
                                    if (fid.isNotBlank()) {
                                        navController.navigate("flash_feed?videoId=${android.net.Uri.encode(fid)}")
                                    } else {
                                        navController.navigate("notifications_feed")
                                    }
                                }
                                tType == "STORY_REPLY" || cleanTarget.startsWith("story:") -> {
                                    if (!initialSenderId.isNullOrBlank()) {
                                        navController.navigate("userProfile/$initialSenderId")
                                    } else {
                                        navController.navigate("notifications_feed")
                                    }
                                }
                                cleanTarget.isNotBlank() && tType in listOf("LIKE", "COMMENT", "REPLY", "MENTION", "PROJECT_COLLAB") -> {
                                    val pid = cleanTarget.removePrefix("work:").removePrefix("post:")
                                    navController.navigate("post_detail/${android.net.Uri.encode(pid)}")
                                }
                                else -> navController.navigate("notifications_feed")
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("HomeActivity", "Failed to navigate from activity notification", e)
                        }
                    }
                }
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route?.substringBefore("/")
                val fullRoute = navBackStackEntry?.destination?.route ?: ""

                val isMain = currentRoute == "main"
                val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = 0, pageCount = { 5 })
                val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
                var loadedTabs by remember { mutableStateOf(setOf(0)) }

                val chatVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.ChatViewModel>()
                val storyVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.StoryViewModel>()

                LaunchedEffect(Unit) {
                    chatVm.initializeCallManager(this@HomeActivity)
                    com.chroma.studio.ui.components.DynamicIslandManager.syncAlertsEnabled(this@HomeActivity)
                    com.chroma.studio.data.AppUpdateManager.startObserving(this@HomeActivity)
                    if (intent?.getBooleanExtra(com.chroma.studio.data.AppUpdateManager.EXTRA_OPEN_APP_UPDATE, false) == true) {
                        com.chroma.studio.data.AppUpdateManager.openUpdateSheet(this@HomeActivity)
                    }
                }

                val handleLogout: () -> Unit = {
                    // Optimistic instant UI transition directly to Login screen (never blank)
                    prefs.edit().putBoolean("is_first_launch", true).apply()
                    com.chroma.studio.ui.components.OscellionLuxuryBrandController.resetForLogout(this@HomeActivity)
                    com.chroma.studio.data.SavedAccountManager.clearAllAccounts(this@HomeActivity)
                    com.chroma.studio.data.DiscoverRepository.getInstance().clearProfileCache()
                    com.chroma.studio.data.mutation.OptimisticFollowManager.reset()
                    com.chroma.studio.data.SafetyBlockManager.reset()
                    chatVm.resetForLogout()
                    storyVm.resetForLogout()
                    coroutineScope.launch {
                        pagerState.scrollToPage(0)
                    }
                    loadedTabs = setOf(0)
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                    lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                        } catch (e: Exception) {
                            android.util.Log.e("HomeActivity", "Error signing out", e)
                        }
                    }
                }
                val handleSwitchAccount: () -> Unit = {
                    // Preserve SavedAccountManager entries while signing out FirebaseAuth for account swap
                    prefs.edit().putBoolean("is_first_launch", true).apply()
                    com.chroma.studio.ui.components.OscellionLuxuryBrandController.resetForLogout(this@HomeActivity)
                    com.chroma.studio.data.DiscoverRepository.getInstance().clearProfileCache()
                    com.chroma.studio.data.mutation.OptimisticFollowManager.reset()
                    com.chroma.studio.data.SafetyBlockManager.reset()
                    chatVm.resetForLogout()
                    storyVm.resetForLogout()
                    coroutineScope.launch {
                        pagerState.scrollToPage(0)
                    }
                    loadedTabs = setOf(0)
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                    lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                        } catch (e: Exception) {
                            android.util.Log.e("HomeActivity", "Error signing out for switch", e)
                        }
                    }
                }
                var isInsideChatTab by remember { mutableStateOf(false) }
                var isHomeDrawerOpen by remember { mutableStateOf(false) }
                var isDiscoverStoryViewerActive by remember { mutableStateOf(false) }
                var isProfileStoryViewerActive by remember { mutableStateOf(false) }
                val hideBottomNavRoutes = setOf(
                    "chat", "group_info", "create_group",
                    "story_editor", "create_text_status", "story_viewer", "story",
                    "settings", "profile_identity", "security", "privacy",
                    "notifications", "notifications_settings", "call_audio_settings", "notifications_feed", "archives",
                    "activity_history", "trash", "appearance_settings", "switch_lab", "upgrade_to_pro",
                    "creator_insights", "reports_appeals",
                    "backgrounds",
                    "flash_feed", "flash_picker", "flash_remix_camera", "flash_video_editor", "flash_photo_editor", "flash_post",
                    "create_post", "publish_work", "post_detail", "post_details", "creator_studio",
                    "drafts_list", "image_editor",
                    "terms_agreement", "privacy_terms", "login", "post_onboarding", "tutorial_onboarding"
                )
                val isChatTabActive = isMain && pagerState.currentPage == 3
                val shouldHideOnChatTab = isChatTabActive && isInsideChatTab
                val isRouteHidingBottomNav = currentRoute == null ||
                    hideBottomNavRoutes.contains(currentRoute) ||
                    currentRoute.startsWith("creator_studio") ||
                    fullRoute.startsWith("creator_studio") ||
                    currentRoute.startsWith("create_post") ||
                    fullRoute.startsWith("create_post") ||
                    currentRoute.startsWith("image_editor") ||
                    fullRoute.startsWith("image_editor") ||
                    currentRoute.startsWith("chat") ||
                    fullRoute.startsWith("chat") ||
                    currentRoute.startsWith("story") ||
                    fullRoute.startsWith("story") ||
                    currentRoute.startsWith("group_info") ||
                    fullRoute.startsWith("group_info") ||
                    currentRoute.startsWith("settings") ||
                    fullRoute.startsWith("settings") ||
                    currentRoute.startsWith("appearance") ||
                    fullRoute.startsWith("appearance") ||
                    currentRoute.startsWith("profile_identity") ||
                    fullRoute.startsWith("profile_identity") ||
                    currentRoute.startsWith("security") ||
                    fullRoute.startsWith("security") ||
                    currentRoute.startsWith("privacy") ||
                    fullRoute.startsWith("privacy") ||
                    currentRoute.startsWith("notifications") ||
                    fullRoute.startsWith("notifications") ||
                    currentRoute.startsWith("archives") ||
                    fullRoute.startsWith("archives") ||
                    currentRoute.startsWith("activity_history") ||
                    fullRoute.startsWith("activity_history") ||
                    currentRoute.startsWith("trash") ||
                    fullRoute.startsWith("trash") ||
                    currentRoute.startsWith("backgrounds") ||
                    fullRoute.startsWith("backgrounds") ||
                    currentRoute.startsWith("flash") ||
                    fullRoute.startsWith("flash") ||
                    currentRoute.startsWith("create_") ||
                    fullRoute.startsWith("create_") ||
                    currentRoute.startsWith("publish_work") ||
                    fullRoute.startsWith("publish_work") ||
                    currentRoute.startsWith("post_detail") ||
                    fullRoute.startsWith("post_detail") ||
                    currentRoute.startsWith("login") ||
                    fullRoute.startsWith("login") ||
                    currentRoute.startsWith("terms") ||
                    fullRoute.startsWith("terms") ||
                    currentRoute.startsWith("upgrade_to_pro") ||
                    fullRoute.startsWith("upgrade_to_pro")

                val isBottomOptionsVisible by com.chroma.studio.ChatStateManager.isBottomOptionsVisible.collectAsState()

                val showBottomNav = (
                    (isMain && !shouldHideOnChatTab && !isHomeDrawerOpen && !isDiscoverStoryViewerActive && !isProfileStoryViewerActive) ||
                    (currentRoute == "userProfile" && !isRouteHidingBottomNav && !isProfileStoryViewerActive) ||
                    (currentRoute == "user_list" && !isRouteHidingBottomNav)
                ) && !isRouteHidingBottomNav && !isBottomOptionsVisible
                val hazeState = remember { dev.chrisbanes.haze.HazeState() }

                // Dynamically mark pages as loaded when currentPage or targetPage changes (avoid frame thrashing during swipes)
                androidx.compose.runtime.LaunchedEffect(pagerState) {
                    androidx.compose.runtime.snapshotFlow {
                        val cur = pagerState.currentPage
                        val tgt = pagerState.targetPage
                        setOf(cur, tgt)
                    }.collect { needed ->
                        if (!loadedTabs.containsAll(needed)) {
                            loadedTabs = loadedTabs + needed
                        }
                    }
                }

                val tabTransitionAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
                val tabTransitionScale = remember { androidx.compose.animation.core.Animatable(1f) }

                val navigateToTab: (Int) -> Unit = { targetIndex ->
                    if (targetIndex in 0..4) {
                        if (currentRoute != "main") {
                            navController.popBackStack("main", inclusive = false)
                        }
                        val currentIndex = pagerState.currentPage
                        if (currentIndex != targetIndex) {
                            loadedTabs = loadedTabs + targetIndex
                            val distance = kotlin.math.abs(targetIndex - currentIndex)
                            coroutineScope.launch {
                                if (distance <= 1) {
                                    // Adjacent tab: high-fidelity 280ms fluid slide
                                    pagerState.animateScrollToPage(
                                        page = targetIndex,
                                        animationSpec = androidx.compose.animation.core.tween(
                                            durationMillis = 280,
                                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                                        )
                                    )
                                } else {
                                    // Non-adjacent jump: sleek crossfade + subtle morph scale (avoids scrolling intermediate heavy tabs)
                                    tabTransitionAlpha.animateTo(
                                        targetValue = 0.65f,
                                        animationSpec = androidx.compose.animation.core.tween(durationMillis = 75, easing = androidx.compose.animation.core.LinearEasing)
                                    )
                                    pagerState.scrollToPage(targetIndex)
                                    kotlinx.coroutines.joinAll(
                                        launch {
                                            tabTransitionAlpha.animateTo(
                                                targetValue = 1f,
                                                animationSpec = androidx.compose.animation.core.tween(durationMillis = 150, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                            )
                                        },
                                        launch {
                                            tabTransitionScale.snapTo(0.985f)
                                            tabTransitionScale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Flash editor pass-through state ────────────────────────
                var flashPickerVideoUri by remember { mutableStateOf<Uri?>(null) }
                var storyInitialPhotoUri by remember { mutableStateOf<Uri?>(null) }
                var flashPickerPhotoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
                var flashImportedMediaUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
                var flashTrimStart by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
                var flashTrimEnd by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
                var activePostDraftId by remember { mutableStateOf<String?>(null) }
                var flashOpenAtDetails by remember { mutableStateOf(false) }
                var flashFilterName by remember { mutableStateOf("None") }
                var flashBrightness by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                var flashContrast by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
                var flashSaturation by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
                var flashHue by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                var flashThumbnail by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
                var flashMediaType by remember { mutableStateOf(FlashMediaType.VIDEO) }
                var flashDurationPerSlide by remember { androidx.compose.runtime.mutableLongStateOf(3000L) }
                var flashRemixPostId by remember { mutableStateOf<String?>(null) }
                var flashRemixAuthorUsername by remember { mutableStateOf<String?>(null) }
                var flashInitialCaption by remember { mutableStateOf("") }
                var pendingFlashRemixSource by remember { mutableStateOf<com.chroma.studio.model.FlashVideo?>(null) }
                var remixEntryTargetVideo by remember { mutableStateOf<com.chroma.studio.model.FlashVideo?>(null) }
                var viewRemixesTargetVideo by remember { mutableStateOf<com.chroma.studio.model.FlashVideo?>(null) }
                var preparedFlashRemixAudio by remember { mutableStateOf<com.chroma.studio.utils.VideoProcessor.FlashRemixAudioPrepared?>(null) }
                var isPreparingRemixAudio by remember { mutableStateOf(false) }
                var remixPrepJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                var remixTargetPost by remember { mutableStateOf<DiscoverPost?>(null) }
                var incomingSharedData by remember { mutableStateOf<com.chroma.studio.model.SharedIncomingData?>(null) }
                var sharedAudioInitialUri by remember { mutableStateOf<Uri?>(null) }
                var storyInitialText by remember { mutableStateOf("") }
                var showDeviceMusicTrimmer by remember { mutableStateOf(false) }
                val pendingShareFlowData by com.chroma.studio.AppIntentManager.pendingShareFlow.collectAsState()

                androidx.compose.runtime.DisposableEffect(Unit) {
                    com.chroma.studio.AppIntentManager.onWidgetAction = { action ->
                        when {
                            action == com.chroma.studio.widget.OscellionQuickActionsWidgetProvider.ACTION_CREATE_POST -> {
                                navController.navigate("create_post")
                            }
                            action == com.chroma.studio.widget.OscellionQuickActionsWidgetProvider.ACTION_VIDEO_EDITOR -> {
                                navController.navigate("create_post/flash")
                            }
                            action == com.chroma.studio.widget.OscellionQuickActionsWidgetProvider.ACTION_MUSIC_PLAYER -> {
                                showDeviceMusicTrimmer = true
                            }
                            action == com.chroma.studio.widget.OscellionQuickActionsWidgetProvider.ACTION_CHAT -> {
                                navigateToTab(3)
                            }
                            action == com.chroma.studio.widget.OscellionQuickActionsWidgetProvider.ACTION_SWITCH_LAB -> {
                                navController.navigate("switch_lab")
                            }
                            action.startsWith("deeplink_user:") -> {
                                val handleOrUid = action.removePrefix("deeplink_user:").trim()
                                if (handleOrUid.isNotBlank()) {
                                    discoverVm.viewModelScope.launch {
                                        val resolvedUid = try {
                                            val byUsername = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                .collection("usernames").document(handleOrUid.lowercase()).get().await()
                                                .getString("uid")
                                            byUsername?.takeIf { it.isNotBlank() } ?: handleOrUid
                                        } catch (_: Exception) { handleOrUid }
                                        navController.navigate("userProfile/$resolvedUid") {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }
                            action.startsWith("deeplink_post:") -> {
                                val postId = action.removePrefix("deeplink_post:").trim()
                                if (postId.isNotBlank()) {
                                    navController.navigate("post_detail/${android.net.Uri.encode(postId)}") {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navigateToTab(0)
                                }
                            }
                            action.startsWith("deeplink_flash:") -> {
                                val flashId = action.removePrefix("deeplink_flash:").trim()
                                if (flashId.isNotBlank()) {
                                    navController.navigate("flash_feed?videoId=${android.net.Uri.encode(flashId)}") {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navigateToTab(2)
                                }
                            }
                            action.startsWith("deeplink_chat:") -> {
                                val roomId = action.removePrefix("deeplink_chat:").trim()
                                if (roomId.isNotBlank()) navController.navigate("chat/$roomId")
                            }
                            action.startsWith("deeplink_join_group:") -> {
                                val code = action.removePrefix("deeplink_join_group:").trim()
                                if (code.isNotBlank()) {
                                    chatVm.joinGroupByInviteCode(code) { joinedRoomId ->
                                        if (!joinedRoomId.isNullOrBlank()) {
                                            com.chroma.studio.ui.components.ToastManager.showToast("Joined group")
                                            navController.navigate("chat/$joinedRoomId")
                                        } else {
                                            com.chroma.studio.ui.components.ToastManager.showToast("Group invite link is invalid or private")
                                        }
                                    }
                                }
                            }
                            action.startsWith("deeplink_story:") -> {
                                val storyId = action.removePrefix("deeplink_story:").trim()
                                if (storyId.isNotBlank()) {
                                    discoverVm.viewModelScope.launch {
                                        val authorId = try {
                                            val doc = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                .collection("stories").document(storyId).get().await()
                                            doc.getString("userId")?.takeIf { it.isNotBlank() }
                                                ?: doc.getString("creatorId")
                                        } catch (_: Exception) { null }
                                        if (!authorId.isNullOrBlank()) {
                                            navController.navigate("userProfile/$authorId") {
                                                launchSingleTop = true
                                            }
                                        } else {
                                            navigateToTab(0)
                                        }
                                    }
                                }
                            }
                            action == "deeplink_notifications" -> {
                                navController.navigate("notifications_feed")
                            }
                            action.startsWith("deeplink_tag:") -> {
                                val tag = action.removePrefix("deeplink_tag:").trim()
                                if (tag.isNotBlank()) navController.navigate("hashtag/${android.net.Uri.encode(tag)}")
                            }
                            action.startsWith("deeplink_audio:") -> {
                                val trackId = action.removePrefix("deeplink_audio:").trim()
                                if (trackId.isNotBlank()) navController.navigate("audio_detail/${android.net.Uri.encode(trackId)}")
                            }
                            action == "deeplink_app_update" -> {
                                com.chroma.studio.data.AppUpdateManager.openUpdateSheet(this@HomeActivity)
                            }
                            action == "deeplink_home" -> {
                                navigateToTab(0)
                            }
                        }
                    }

                    com.chroma.studio.AppIntentManager.consumePendingWidgetAction()?.let { pending ->
                        com.chroma.studio.AppIntentManager.onWidgetAction?.invoke(pending)
                    }

                    onDispose {
                        com.chroma.studio.AppIntentManager.onWidgetAction = null
                    }
                }

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.chroma.studio.data.IncomingShareParser.pruneStaleSharedImports(applicationContext.cacheDir)
                    }
                    handleIncomingIntent(intent)
                }

                val onRemixCommunityPost: (DiscoverPost) -> Unit = { work ->
                    val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                    val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    if (isGuest || currentUid.isNullOrBlank()) {
                        com.chroma.studio.ui.components.ToastManager.showToast("Sign in or create an account to remix works")
                        navController.navigate("login")
                    } else {
                        remixTargetPost = work
                    }
                }

                val legacyOnRemixCommunityPost: (DiscoverPost) -> Unit = { work ->
                    val videoUrl = extractVideoUrlFromPost(work)
                    val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    if (!currentUid.isNullOrBlank()) {
                        coroutineScope.launch {
                            val repo = com.chroma.studio.data.DiscoverRepository()
                            repo.incrementRemixCount(work.id, currentUid)
                        }
                    }

                    if (!videoUrl.isNullOrBlank()) {
                        coroutineScope.launch {
                            val steps = listOf(15, 35, 60, 85, 100)
                            for (pct in steps) {
                                if (pct < 100) {
                                    com.chroma.studio.ui.components.ToastManager.showToast("Downloading video asset... $pct%")
                                    kotlinx.coroutines.delay(200)
                                } else {
                                    com.chroma.studio.ui.components.ToastManager.showToast("Opening Flash Editor...")
                                }
                            }
                            if (videoUrl.startsWith("http://") || videoUrl.startsWith("https://")) {
                                flashVm.downloadVideoForRemix(
                                    context = this@HomeActivity,
                                    videoUrl = videoUrl,
                                    onProgress = { },
                                    onComplete = { downloadedUri ->
                                        val finalUri = downloadedUri ?: Uri.parse(videoUrl)
                                        flashPickerVideoUri = finalUri
                                        flashMediaType = FlashMediaType.VIDEO
                                        flashRemixPostId = work.id
                                        flashRemixAuthorUsername = work.authorUsername
                                        flashImportedMediaUris = listOf(finalUri)
                                        navController.navigate("flash_video_editor")
                                    }
                                )
                            } else {
                                val finalUri = Uri.parse(videoUrl)
                                flashPickerVideoUri = finalUri
                                flashMediaType = FlashMediaType.VIDEO
                                flashRemixPostId = work.id
                                flashRemixAuthorUsername = work.authorUsername
                                flashImportedMediaUris = listOf(finalUri)
                                navController.navigate("flash_video_editor")
                            }
                        }
                    } else {
                        coroutineScope.launch {
                            val steps = listOf(10, 25, 50, 75, 90, 100)
                            for (pct in steps) {
                                if (pct < 100) {
                                    com.chroma.studio.ui.components.ToastManager.showToast("Downloading... $pct%")
                                    kotlinx.coroutines.delay(300)
                                } else {
                                    com.chroma.studio.ui.components.ToastManager.showToast("Download complete! Opening workspace...")
                                }
                            }
                            val remixId = java.util.UUID.randomUUID().toString()
                            vm.repository.save(
                                ChromaWork(
                                    id = remixId,
                                    name = work.title,
                                    description = work.description,
                                    layersJson = work.jsonUrl,
                                    canvasShape = "rounded",
                                    lastModifiedAt = System.currentTimeMillis()
                                )
                            )
                            val intent = Intent(this@HomeActivity, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_WORK_ID, remixId)
                                putExtra(MainActivity.EXTRA_WORK_NAME, work.title)
                                putExtra(MainActivity.EXTRA_WORK_DESCRIPTION, work.description)
                                putExtra(MainActivity.EXTRA_LAYERS_JSON, work.jsonUrl)
                                putExtra(MainActivity.EXTRA_CANVAS_SHAPE, "rounded")
                            }
                            com.chroma.studio.security.SecurityPinManager.markInternalNavigation()
                            startActivity(intent)
                        }
                    }
                }

                val onDownloadCommunityPost: (DiscoverPost) -> Unit = { work ->
                    val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                    if (isGuest) {
                        com.chroma.studio.ui.components.ToastManager.showToast("Sign in or create an account to download works")
                        navController.navigate("login")
                    } else {
                        val videoUrl = extractVideoUrlFromPost(work)
                        coroutineScope.launch {
                            val repo = com.chroma.studio.data.DiscoverRepository()
                            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid?.let { repo.incrementDownloadCount(work.id, it) }
                        }
                        if (!videoUrl.isNullOrBlank()) {
                            try {
                                val downloadUri = Uri.parse(videoUrl)
                                if (videoUrl.startsWith("http://") || videoUrl.startsWith("https://")) {
                                    val request = android.app.DownloadManager.Request(downloadUri).apply {
                                        setTitle(work.title.ifBlank { "Flash Video" })
                                        setDescription("Downloading video from @${work.authorUsername}...")
                                        setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_MOVIES, "Chroma_${System.currentTimeMillis()}.mp4")
                                        setAllowedOverMetered(true)
                                        setAllowedOverRoaming(true)
                                    }
                                    val manager = getSystemService(Context.DOWNLOAD_SERVICE) as? android.app.DownloadManager
                                    manager?.enqueue(request)
                                    com.chroma.studio.ui.components.ToastManager.showToast("Downloading video to Movies...")
                                } else {
                                    com.chroma.studio.ui.components.ToastManager.showToast("Video saved to library!")
                                }
                            } catch (e: Exception) {
                                com.chroma.studio.ui.components.ToastManager.showToast("Video saved to library!")
                            }
                        } else {
                            vm.repository.save(
                                ChromaWork(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = work.title,
                                    description = "Downloaded from @${work.authorUsername}",
                                    layersJson = work.jsonUrl,
                                    canvasShape = "rounded",
                                    lastModifiedAt = System.currentTimeMillis()
                                )
                            )
                            com.chroma.studio.ui.components.ToastManager.showToast("Saved to library!")
                        }
                    }
                }

                // ── Old home bottom sheet state ────────────────────────────
                var showOldHomeSheet by remember { mutableStateOf(false) }

                // Keep ChatStateManager surface visibility strictly synced to actual visible chat thread + resumed lifecycle
                val activeSurfaceLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
                var isHomeResumed by remember {
                    mutableStateOf(activeSurfaceLifecycle.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
                }
                val currentActiveChatRoomId by chatVm.activeRoomId.collectAsState()
                val isChatSurfaceVisibleState by com.chroma.studio.ChatStateManager.isChatSurfaceVisible.collectAsState()
                androidx.compose.runtime.DisposableEffect(activeSurfaceLifecycle) {
                    val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        when (event) {
                            androidx.lifecycle.Lifecycle.Event.ON_RESUME -> isHomeResumed = true
                            androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                            androidx.lifecycle.Lifecycle.Event.ON_STOP -> isHomeResumed = false
                            else -> Unit
                        }
                    }
                    activeSurfaceLifecycle.lifecycle.addObserver(obs)
                    onDispose { activeSurfaceLifecycle.lifecycle.removeObserver(obs) }
                }
                androidx.compose.runtime.LaunchedEffect(
                    currentRoute,
                    fullRoute,
                    pagerState.currentPage,
                    currentActiveChatRoomId,
                    isInsideChatTab,
                    isHomeResumed,
                    com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId
                ) {
                    val effectiveRoomId = currentActiveChatRoomId
                        ?: com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId
                    com.chroma.studio.ChatStateManager.setChatSurfaceVisible(
                        com.chroma.studio.ChatStateManager.isChatSurfaceActiveForRoute(
                            currentRoute = currentRoute,
                            fullRoute = fullRoute,
                            pagerPage = pagerState.currentPage,
                            activeRoomId = effectiveRoomId,
                            isInsideChatTab = isInsideChatTab,
                            isHomeResumed = isHomeResumed
                        )
                    )
                }

                // ── In-App Dynamic Island Notification HUD ──────────────────
                val currentAuthUidState = com.chroma.studio.ChatStateManager.currentUserId.collectAsState()
                val currentAuthUid = currentAuthUidState.value
                val activeUidKey = currentAuthUid

                // Keep Home call host status synced so background/auxiliary Activities (e.g. MainActivity Editor)
                // trigger OS incoming call notifications instead of assuming HomeActivity can show the in-app overlay.
                LaunchedEffect(activeUidKey, isHomeResumed) {
                    val uid = activeUidKey
                    com.chroma.studio.ChatStateManager.setHomeCallHostActive(isHomeResumed && !uid.isNullOrBlank())
                    if (!uid.isNullOrBlank()) {
                        chatVm.initializeCallManager(this@HomeActivity)
                        chatVm.callManager?.startListeningForIncomingCalls(uid)
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            try {
                                val secPrefs = getSharedPreferences("oscellion_security_prefs", android.content.Context.MODE_PRIVATE)
                                val deviceId = secPrefs.getString("device_install_id", null)?.takeIf { it.isNotBlank() }
                                    ?: java.util.UUID.randomUUID().toString().also {
                                        secPrefs.edit().putString("device_install_id", it).apply()
                                    }
                                val deviceName = listOf(android.os.Build.MANUFACTURER, android.os.Build.MODEL)
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(" ")
                                    .ifBlank { "Android Device" }
                                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                val devicesCol = db.collection("users").document(uid).collection("trusted_devices")
                                val existingSnap = devicesCol.get().await()
                                val knownDevice = existingSnap.documents.any { it.id == deviceId }
                                if (!knownDevice && existingSnap.size() > 0) {
                                    val userSnap = db.collection("users").document(uid).get().await()
                                    val alertsEnabled = userSnap.getBoolean("unrecognizedLoginsEnabled") ?: false
                                    if (alertsEnabled) {
                                        val alertId = "login_${deviceId.take(8)}_${System.currentTimeMillis()}"
                                        db.collection("users").document(uid).collection("notifications").document(alertId)
                                            .set(
                                                mapOf(
                                                    "id" to alertId,
                                                    "type" to com.chroma.studio.model.NotificationActionType.SYSTEM_DROP.name,
                                                    "actorUid" to "security_system",
                                                    "actorName" to "Oscellion Security",
                                                    "actorHandle" to "@security",
                                                    "isVerified" to true,
                                                    "actionText" to "New device login detected",
                                                    "detailText" to "Signed in from $deviceName. Review in Settings → Security if this wasn't you.",
                                                    "timestamp" to System.currentTimeMillis(),
                                                    "isRead" to false
                                                )
                                            ).await()
                                    }
                                }
                                devicesCol.document(deviceId).set(
                                    mapOf(
                                        "deviceId" to deviceId,
                                        "deviceName" to deviceName,
                                        "osVersion" to "Android ${android.os.Build.VERSION.RELEASE}",
                                        "lastSeenMs" to System.currentTimeMillis()
                                    ),
                                    com.google.firebase.firestore.SetOptions.merge()
                                ).await()
                                try {
                                    val rtcDoc = db.collection("app_config").document("webrtc").get().await()
                                    if (rtcDoc.exists()) {
                                        val turnUrls = (rtcDoc.get("turnUrls") as? List<*>)
                                            ?.mapNotNull { it as? String }
                                            ?.filter { it.isNotBlank() }
                                            ?.joinToString(",")
                                            ?: rtcDoc.getString("turnUrl").orEmpty()
                                        val turnUser = rtcDoc.getString("turnUsername").orEmpty()
                                        val turnCred = rtcDoc.getString("turnCredential").orEmpty()
                                        getSharedPreferences("oscellion_webrtc_prefs", android.content.Context.MODE_PRIVATE).edit()
                                            .putString("turn_urls", turnUrls)
                                            .putString("turn_username", turnUser)
                                            .putString("turn_credential", turnCred)
                                            .apply()
                                    }
                                } catch (_: Exception) {}
                            } catch (_: Exception) {}
                        }
                    }
                }

                LaunchedEffect(activeUidKey) {
                    val uidToListen = activeUidKey
                    if (uidToListen != null) {
                        var isInitialSnapshot = true
                        data class RoomAlertWatermark(
                            val lastMessageId: String?,
                            val lastMessageTime: Long,
                            val lastUnreadCount: Int
                        )
                        val roomWatermarks = java.util.concurrent.ConcurrentHashMap<String, RoomAlertWatermark>()
                        val registration = com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("chats")
                            .whereArrayContains("participants", uidToListen)
                            .addSnapshotListener { snapshot, e ->
                                if (e != null || snapshot == null) {
                                    return@addSnapshotListener
                                }
                                if (isInitialSnapshot) {
                                    isInitialSnapshot = false
                                    snapshot.documents.forEach { doc ->
                                        val r = doc.toChatRoomSafe() ?: return@forEach
                                        val u = r.unreadCount[uidToListen] ?: 0
                                        roomWatermarks[doc.id] = RoomAlertWatermark(r.lastMessageId, r.lastMessageTime, u)
                                    }
                                    return@addSnapshotListener
                                }
                                snapshot.documentChanges.forEach { change ->
                                    if (change.type == com.google.firebase.firestore.DocumentChange.Type.MODIFIED ||
                                        change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED
                                    ) {
                                        // Ignore local latency-compensated optimistic writes (e.g., own markAsDelivered/markAsRead)
                                        if (change.document.metadata.hasPendingWrites()) return@forEach

                                        val room = change.document.toChatRoomSafe() ?: return@forEach
                                        val unread = room.unreadCount[uidToListen] ?: 0
                                        val prevWatermark = roomWatermarks[room.id]
                                        val alreadyReadLocally = !room.lastMessageId.isNullOrBlank() &&
                                            com.chroma.studio.chat.data.ChatLocalCacheManager.isMessageIdKnownRead(
                                                this@HomeActivity, room.id, room.lastMessageId, uidToListen
                                            )
                                        val isNewIncomingMessage = unread > 0 &&
                                            !room.lastMessageIsRead &&
                                            !alreadyReadLocally &&
                                            room.lastMessage.isNotBlank() &&
                                            !room.lastSender.isNullOrBlank() &&
                                            room.lastSender != uidToListen &&
                                            (
                                                prevWatermark == null ||
                                                    (!room.lastMessageId.isNullOrBlank() && room.lastMessageId != prevWatermark.lastMessageId) ||
                                                    room.lastMessageTime > prevWatermark.lastMessageTime ||
                                                    unread > prevWatermark.lastUnreadCount
                                            )

                                        // Always advance watermark cleanly so follow-up delivery/read updates never re-trigger
                                        roomWatermarks[room.id] = RoomAlertWatermark(
                                            lastMessageId = room.lastMessageId ?: prevWatermark?.lastMessageId,
                                            lastMessageTime = maxOf(room.lastMessageTime, prevWatermark?.lastMessageTime ?: 0L),
                                            lastUnreadCount = unread
                                        )

                                        if (!isNewIncomingMessage) return@forEach

                                        // Suppress alerts for muted rooms or quiet/DM-disabled settings
                                        if (room.id in chatVm.mutedChatIds.value) return@forEach
                                        val notifPrefs = getSharedPreferences("oscellion_notif_prefs", android.content.Context.MODE_PRIVATE)
                                        val quietMode = notifPrefs.getBoolean("quiet_mode_enabled", false)
                                        val masterPush = notifPrefs.getBoolean("push_notifications_enabled", true)
                                        val dmPush = notifPrefs.getBoolean("push_notifications_dm", true)
                                        if (quietMode || !masterPush || !dmPush) return@forEach

                                        val currentBackStack = navController.currentBackStackEntry
                                        val activeDestRoute = currentBackStack?.destination?.route
                                        val routeRoomId = currentBackStack?.arguments?.getString("roomId")
                                        val senderId: String = room.lastSender.orEmpty()
                                        val matchesActiveRoom = com.chroma.studio.ChatStateManager.doRoomIdsMatch(routeRoomId, room.id) ||
                                            com.chroma.studio.ChatStateManager.doRoomIdsMatch(chatVm.activeRoomId.value, room.id) ||
                                            com.chroma.studio.ChatStateManager.doRoomIdsMatch(com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId, room.id)
                                        val isViewingInChatRoute = (activeDestRoute == "chat/{roomId}" || activeDestRoute?.startsWith("chat/") == true) && matchesActiveRoom
                                        val isViewingInChatTab = (activeDestRoute == "main" || activeDestRoute == null) &&
                                            pagerState.currentPage == 3 &&
                                            matchesActiveRoom
                                        val isUserViewingThisRoom = com.chroma.studio.ChatStateManager.isChatScreenVisible(room.id) ||
                                            com.chroma.studio.ChatStateManager.isChatActive(recipientId = senderId, roomId = room.id) ||
                                            isViewingInChatRoute ||
                                            isViewingInChatTab

                                        if (isUserViewingThisRoom) {
                                            com.chroma.studio.ChatNotificationBuilder.cancelForRoom(
                                                context = this@HomeActivity,
                                                roomId = room.id,
                                                senderId = senderId,
                                                latestReadMessageId = room.lastMessageId,
                                                latestReadMessageTs = room.lastMessageTime
                                            )
                                        } else {
                                            val secPrefs = getSharedPreferences("chroma_chat_security_prefs", android.content.Context.MODE_PRIVATE)
                                            val lockedIds = secPrefs.getStringSet("locked_chat_ids", emptySet()) ?: emptySet()
                                            val hiddenIds = secPrefs.getStringSet("hidden_chat_ids", emptySet()) ?: emptySet()
                                            val isLocked = (room.id in lockedIds || room.id in hiddenIds) ||
                                                (senderId.isNotBlank() && (senderId in lockedIds || senderId in hiddenIds))
                                            val senderProfile: com.chroma.studio.model.UserProfile? = if (senderId.isNotBlank()) chatVm.getUserProfile(senderId) else null
                                            val rawSenderName = senderProfile?.displayName?.ifBlank { null } ?: if (room.isGroup) (room.name ?: "Group") else "New Message"
                                            val senderName = if (isLocked) "Locked Chat" else if (room.isGroup && !room.name.isNullOrBlank()) "$rawSenderName in ${room.name}" else rawSenderName
                                            val messageBody = if (isLocked) "New message" else room.lastMessage
                                            val avatarUrl = if (isLocked) "" else (senderProfile?.avatarUrl ?: "")
                                            val messageId = room.lastMessageId.orEmpty()
                                            val isAppForeground = com.chroma.studio.ChatStateManager.isAppInForeground.value
                                            if (isAppForeground) {
                                                com.chroma.studio.ChatStateManager.emitInAppEvent(
                                                    roomId = room.id,
                                                    senderId = senderId,
                                                    senderName = senderName,
                                                    messageText = messageBody,
                                                    avatarUrl = avatarUrl,
                                                    isVerified = !isLocked && senderProfile?.verified == true,
                                                    messageId = messageId,
                                                    timestamp = room.lastMessageTime
                                                )
                                            } else {
                                                val eventKey = com.chroma.studio.ChatInAppEvent(
                                                    roomId = room.id,
                                                    senderId = senderId,
                                                    senderName = senderName,
                                                    messageText = messageBody,
                                                    timestamp = room.lastMessageTime,
                                                    messageId = messageId
                                                ).canonicalKey()
                                                if (com.chroma.studio.ChatStateManager.markAndCheckEventNotDuplicate(eventKey)) {
                                                    com.chroma.studio.ChatNotificationBuilder.showHeadsUpNotification(
                                                        context = this@HomeActivity,
                                                        roomId = room.id,
                                                        senderId = senderId,
                                                        senderName = if (isLocked) "Locked Chat" else rawSenderName,
                                                        messageText = messageBody,
                                                        avatarUrl = avatarUrl,
                                                        isLocked = isLocked,
                                                        groupName = if (!isLocked && room.isGroup) room.name.orEmpty() else "",
                                                        messageId = messageId,
                                                        messageTimestampMs = room.lastMessageTime
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        try {
                            kotlinx.coroutines.awaitCancellation()
                        } finally {
                            registration.remove()
                        }
                    }
                }

                // Real-time activity notifications listener (Likes, Comments, Replies, Follows, Remixes, Story Reactions)

                LaunchedEffect(activeUidKey) {
                    val uidToListen = activeUidKey ?: return@LaunchedEffect
                    var isInitialNotifSnapshot = true
                    val notifRegistration = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uidToListen)
                        .collection("notifications")
                        .whereEqualTo("isRead", false)
                        .addSnapshotListener { snapshot, e ->
                            if (e != null || snapshot == null) return@addSnapshotListener
                            if (isInitialNotifSnapshot) {
                                isInitialNotifSnapshot = false
                                return@addSnapshotListener
                            }
                            snapshot.documentChanges.forEach { change ->
                                if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                                    val doc = change.document
                                    val notifId = doc.id
                                    val typeStr = doc.getString("type") ?: "LIKE"
                                    val type = runCatching {
                                        com.chroma.studio.model.NotificationActionType.valueOf(typeStr)
                                    }.getOrDefault(com.chroma.studio.model.NotificationActionType.LIKE)

                                    val actorUid = doc.getString("actorUid") ?: ""
                                    if (actorUid == uidToListen) return@forEach // Skip self actions

                                    val actorName = doc.getString("actorName")?.ifBlank { null } ?: "Someone"
                                    val actorAvatar = doc.getString("actorAvatarUrl") ?: ""
                                    val actorVerified = doc.getBoolean("isVerified") ?: false
                                    val actionText = doc.getString("actionText") ?: ""
                                    val detailText = doc.getString("detailText") ?: ""
                                    val targetId = doc.getString("targetId") ?: ""
                                    val targetPreviewUrl = doc.getString("targetPreviewUrl") ?: ""

                                    val isAppForeground = com.chroma.studio.ChatStateManager.isAppInForeground.value
                                    if (!isAppForeground) return@forEach
                                    if (!com.chroma.studio.services.ChromaMessagingService.isActivityCategoryAllowed(this@HomeActivity, type.name)) {
                                        return@forEach
                                    }

                                    // Play notification tone only if Dynamic Island overlay is suppressed (otherwise IosDynamicIslandHost chimes once)
                                    if (com.chroma.studio.ui.components.DynamicIslandManager.isSuppressed &&
                                        com.chroma.studio.services.ChromaMessagingService.isNotifSoundEnabled(this@HomeActivity)
                                    ) {
                                        com.chroma.studio.chat.sound.SoundManager.playNotification(this@HomeActivity)
                                    }

                                    fun markRead() {
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            com.chroma.studio.data.NotificationDispatcher.updateNotificationRead(uidToListen, notifId, true)
                                        }
                                    }

                                    val viewActorProfile: (() -> Unit)? = if (actorUid.isNotBlank()) ({
                                        markRead()
                                        navController.navigate("userProfile/$actorUid")
                                    }) else null

                                    fun sendDmReply(text: String) {
                                        if (actorUid.isBlank()) return
                                        markRead()
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            try {
                                                val repo = com.chroma.studio.data.SupabaseChatRepository()
                                                val room = repo.getOrCreateChatRoom(actorUid)
                                                if (room != null) {
                                                    repo.sendMessage(room.id, text)
                                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                        com.chroma.studio.ui.components.ToastManager.showToast("Reply sent to $actorName")
                                                    }
                                                }
                                            } catch (_: Throwable) {}
                                        }
                                    }

                                    fun sendCommentReply(text: String) {
                                        if (targetId.isBlank()) {
                                            sendDmReply(text)
                                            return
                                        }
                                        markRead()
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            try {
                                                com.chroma.studio.data.FlashRepository().addComment(
                                                    videoId = targetId,
                                                    text = text
                                                )
                                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                    com.chroma.studio.ui.components.ToastManager.showToast("Reply posted")
                                                }
                                            } catch (_: Throwable) {
                                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                    com.chroma.studio.ui.components.ToastManager.showToast("Failed to post reply")
                                                }
                                            }
                                        }
                                    }

                                    when (type) {
                                        com.chroma.studio.model.NotificationActionType.LIKE,
                                        com.chroma.studio.model.NotificationActionType.LIKE_COMMENT -> {
                                            com.chroma.studio.ui.components.DynamicIslandManager.showLike(
                                                userName = actorName,
                                                userAvatar = actorAvatar,
                                                targetTitle = if (actionText.isNotBlank()) actionText else "your post",
                                                targetThumbnail = targetPreviewUrl,
                                                isVerified = actorVerified,
                                                onViewProfile = viewActorProfile,
                                                onMarkAsRead = null,
                                                onClick = {
                                                    markRead()
                                                    if (targetId.isNotBlank()) {
                                                        navController.navigate("userProfile/$uidToListen?postId=$targetId")
                                                    } else {
                                                        navController.navigate("notifications_feed")
                                                    }
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.COMMENT,
                                        com.chroma.studio.model.NotificationActionType.REPLY -> {
                                            com.chroma.studio.ui.components.DynamicIslandManager.showComment(
                                                userName = actorName,
                                                userAvatar = actorAvatar,
                                                commentText = detailText.ifBlank { actionText },
                                                targetTitle = "your post",
                                                targetThumbnail = targetPreviewUrl,
                                                isVerified = actorVerified,
                                                isMention = false,
                                                onReply = if (targetId.isNotBlank() || actorUid.isNotBlank()) ({ text -> sendCommentReply(text) }) else null,
                                                onViewProfile = viewActorProfile,
                                                onMarkAsRead = null,
                                                onClick = {
                                                    markRead()
                                                    if (targetId.isNotBlank()) {
                                                        navController.navigate("userProfile/$uidToListen?postId=$targetId")
                                                    } else {
                                                        navController.navigate("notifications_feed")
                                                    }
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.FOLLOW,
                                        com.chroma.studio.model.NotificationActionType.FOLLOW_REQUEST -> {
                                            val isReq = (type == com.chroma.studio.model.NotificationActionType.FOLLOW_REQUEST)
                                            com.chroma.studio.ui.components.DynamicIslandManager.showFollow(
                                                userId = actorUid,
                                                userName = actorName,
                                                userAvatar = actorAvatar,
                                                isVerified = actorVerified,
                                                isFollowRequest = isReq,
                                                onAccept = if (isReq && actorUid.isNotBlank()) ({
                                                    markRead()
                                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                                        try {
                                                            val ok = com.chroma.studio.data.DiscoverRepository.getInstance().approveFollowRequest(actorUid, uidToListen)
                                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                                com.chroma.studio.ui.components.ToastManager.showToast(
                                                                    if (ok) "Approved $actorName" else "Could not approve request"
                                                                )
                                                            }
                                                        } catch (_: Throwable) {}
                                                    }
                                                }) else null,
                                                onDecline = if (isReq && actorUid.isNotBlank()) ({
                                                    markRead()
                                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                                        try {
                                                            com.chroma.studio.data.DiscoverRepository.getInstance().rejectFollowRequest(actorUid, uidToListen)
                                                            com.chroma.studio.data.NotificationDispatcher.deleteNotification(uidToListen, notifId)
                                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                                com.chroma.studio.ui.components.ToastManager.showToast("Request declined")
                                                            }
                                                        } catch (_: Throwable) {}
                                                    }
                                                }) else null,
                                                onFollowBack = if (!isReq && actorUid.isNotBlank()) ({
                                                    markRead()
                                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                                        try {
                                                            val ok = com.chroma.studio.data.DiscoverRepository.getInstance().setFollow(uidToListen, actorUid, true)
                                                            if (ok) {
                                                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                                    com.chroma.studio.ui.components.ToastManager.showToast("Following $actorName")
                                                                }
                                                            }
                                                        } catch (_: Throwable) {}
                                                    }
                                                }) else null,
                                                onMarkAsRead = null,
                                                onClick = {
                                                    markRead()
                                                    if (actorUid.isNotBlank()) {
                                                        navController.navigate("userProfile/$actorUid")
                                                    } else {
                                                        navController.navigate("notifications_feed")
                                                    }
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.REMIX -> {
                                            com.chroma.studio.ui.components.DynamicIslandManager.showRemix(
                                                userName = actorName,
                                                userAvatar = actorAvatar,
                                                workTitle = actionText.ifBlank { "Artwork" },
                                                isRemix = true,
                                                isVerified = actorVerified,
                                                workThumbnail = targetPreviewUrl,
                                                onViewProfile = viewActorProfile,
                                                onMarkAsRead = null,
                                                onClick = {
                                                    markRead()
                                                    if (targetId.isNotBlank()) {
                                                        navController.navigate("userProfile/$uidToListen?postId=$targetId")
                                                    } else {
                                                        navController.navigate("notifications_feed")
                                                    }
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.STORY_LIKE,
                                        com.chroma.studio.model.NotificationActionType.STORY_REACTION,
                                        com.chroma.studio.model.NotificationActionType.STORY_REPLY -> {
                                            val isStoryReply = (type == com.chroma.studio.model.NotificationActionType.STORY_REPLY)
                                            val emoji = if (!isStoryReply && detailText.isNotBlank()) detailText else if (type == com.chroma.studio.model.NotificationActionType.STORY_LIKE) "❤️" else "🔥"
                                            com.chroma.studio.ui.components.DynamicIslandManager.showStoryReaction(
                                                userName = actorName,
                                                userAvatar = actorAvatar,
                                                reactionEmoji = emoji,
                                                storyThumbnail = targetPreviewUrl,
                                                isVerified = actorVerified,
                                                replyText = if (isStoryReply) detailText else "",
                                                onReply = if (isStoryReply && actorUid.isNotBlank()) ({ text -> sendDmReply(text) }) else null,
                                                onViewProfile = viewActorProfile,
                                                onMarkAsRead = null,
                                                onClick = {
                                                    markRead()
                                                    navController.navigate("notifications_feed")
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.MENTION -> {
                                            com.chroma.studio.ui.components.DynamicIslandManager.showComment(
                                                userName = actorName,
                                                userAvatar = actorAvatar,
                                                commentText = "mentioned you: $detailText",
                                                targetTitle = "in a post",
                                                targetThumbnail = targetPreviewUrl,
                                                isVerified = actorVerified,
                                                isMention = true,
                                                onReply = if (targetId.isNotBlank() || actorUid.isNotBlank()) ({ text -> sendCommentReply(text) }) else null,
                                                onViewProfile = viewActorProfile,
                                                onMarkAsRead = null,
                                                onClick = {
                                                    markRead()
                                                    if (targetId.isNotBlank()) {
                                                        navController.navigate("userProfile/$uidToListen?postId=$targetId")
                                                    } else {
                                                        navController.navigate("notifications_feed")
                                                    }
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.SYSTEM_DROP,
                                        com.chroma.studio.model.NotificationActionType.PROJECT_EXPORT,
                                        com.chroma.studio.model.NotificationActionType.PROJECT_COLLAB -> {
                                            val isAppUpdateDrop =
                                                type == com.chroma.studio.model.NotificationActionType.SYSTEM_DROP &&
                                                    (targetId == "app_update" || targetId.contains("/download"))
                                            com.chroma.studio.ui.components.DynamicIslandManager.showStatus(
                                                title = actorName.ifBlank { "Chroma Studio" },
                                                message = actionText.ifBlank { detailText },
                                                icon = if (isAppUpdateDrop) com.composables.icons.lucide.Lucide.Rocket else com.composables.icons.lucide.Lucide.Info,
                                                actionLabel = if (isAppUpdateDrop) "Update" else "View",
                                                secondaryActionLabel = null,
                                                onSecondaryAction = null,
                                                onAction = {
                                                    markRead()
                                                    if (isAppUpdateDrop) {
                                                        com.chroma.studio.data.AppUpdateManager.openUpdateSheet(this@HomeActivity)
                                                    } else {
                                                        navController.navigate("notifications_feed")
                                                    }
                                                }
                                            )
                                        }

                                        com.chroma.studio.model.NotificationActionType.MESSAGE -> {
                                            // Handled by chat room listener
                                        }
                                    }
                                }
                            }
                        }
                    try {
                        kotlinx.coroutines.awaitCancellation()
                    } finally {
                        notifRegistration.remove()
                    }
                }



                    androidx.compose.material3.Scaffold(
                        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        bottomBar = {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showBottomNav,
                                enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }) + androidx.compose.animation.fadeIn(),
                                exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }) + androidx.compose.animation.fadeOut()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 24.dp)
                                        .navigationBarsPadding(),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    val bgColor = if (vm.isDarkMode) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.5f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f)
                                    val iconTint = if (vm.isDarkMode) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black
                                    val mutedTint = iconTint.copy(alpha = 0.4f)
                                    val primaryTint = if (vm.isDarkMode) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black

                                    val items = listOf(
                                        Triple(Lucide.House, com.chroma.studio.ui.components.MainNavFilledIcons.Home, "Home"),
                                        Triple(Lucide.Search, com.chroma.studio.ui.components.MainNavFilledIcons.Search, "Explore"),
                                        Triple(Lucide.Globe, com.chroma.studio.ui.components.MainNavFilledIcons.Globe, "Community"),
                                        Triple(Lucide.MessageCircle, com.chroma.studio.ui.components.MainNavFilledIcons.MessageCircle, "Messages"),
                                        Triple(Lucide.User, com.chroma.studio.ui.components.MainNavFilledIcons.User, "Profile")
                                    )
                                    val navRecentChats by chatVm.recentChats.collectAsState()
                                    val chatSecurityPrefsNav = remember(this@HomeActivity) {
                                        getSharedPreferences("chroma_chat_security_prefs", android.content.Context.MODE_PRIVATE)
                                    }
                                    var hiddenNavChatIds by remember {
                                        mutableStateOf(chatSecurityPrefsNav.getStringSet("hidden_chat_ids", emptySet())?.toSet() ?: emptySet())
                                    }
                                    androidx.compose.runtime.DisposableEffect(chatSecurityPrefsNav) {
                                        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefsChanged, key ->
                                            if (key == "hidden_chat_ids") {
                                                hiddenNavChatIds = prefsChanged.getStringSet("hidden_chat_ids", emptySet())?.toSet() ?: emptySet()
                                            }
                                        }
                                        chatSecurityPrefsNav.registerOnSharedPreferenceChangeListener(listener)
                                        onDispose { chatSecurityPrefsNav.unregisterOnSharedPreferenceChangeListener(listener) }
                                    }
                                    val navUid = currentAuthUid ?: com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                    val messagesTabUnreadCount = remember(navRecentChats, hiddenNavChatIds, navUid, currentActiveChatRoomId, isChatSurfaceVisibleState) {
                                        if (navUid.isNullOrBlank()) 0
                                        else navRecentChats
                                            .filter { it.id !in hiddenNavChatIds && !(isChatSurfaceVisibleState && it.id == currentActiveChatRoomId) }
                                            .sumOf { (it.unreadCount[navUid] ?: 0).coerceAtLeast(0) }
                                    }

                                    val tabPositions = remember { Array(5) { androidx.compose.runtime.mutableStateOf(0f to 0f) } } // Array of (xOffset, width) states
                                    val density = androidx.compose.ui.platform.LocalDensity.current

                                    val activeTabX by animateFloatAsState(
                                        targetValue = tabPositions.getOrNull(pagerState.currentPage)?.value?.first ?: 0f,
                                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                        label = "activeTabX"
                                    )
                                    val activeTabWidth by animateFloatAsState(
                                        targetValue = tabPositions.getOrNull(pagerState.currentPage)?.value?.second ?: 0f,
                                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                        label = "activeTabWidth"
                                    )

                                    val navShape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
                                    val glossyBorderBrush = if (vm.isDarkMode) {
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            colors = listOf(
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f),
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.02f),
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)
                                            )
                                        )
                                    } else {
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            colors = listOf(
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f),
                                                androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.04f),
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f)
                                            )
                                        )
                                    }

                                    // ─── Pill drag state ────────────────────────────────────────────
                                    var isDraggingPill by remember { androidx.compose.runtime.mutableStateOf(false) }
                                    var pillDragOffsetX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                                    // Captured at drag start so pointerInput closure never goes stale
                                    var dragStartTabX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                                    var dragStartTabWidth by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                                    // rememberUpdatedState ensures onDragEnd always sees latest tab positions
                                    val updatedTabPositions by androidx.compose.runtime.rememberUpdatedState(tabPositions)
                                    val navBarWidthPx = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                                    val pillScale by animateFloatAsState(
                                        targetValue = if (isDraggingPill) 1.10f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                        label = "pillScale"
                                    )
                                    val pillDisplayX = if (isDraggingPill) dragStartTabX + pillDragOffsetX else activeTabX

                                    val useRealtimeBlur = remember { com.chroma.studio.utils.DevicePerformanceManager.shouldUseRealtimeBlur(this@HomeActivity) }
                                    val resolvedNavBg = if (useRealtimeBlur) bgColor else bgColor.copy(alpha = maxOf(bgColor.alpha, 0.94f))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .shadow(
                                                elevation = if (useRealtimeBlur) 16.dp else 8.dp,
                                                shape = navShape,
                                                spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.1f)
                                            )
                                            .then(
                                                if (useRealtimeBlur) {
                                                    Modifier.hazeChild(
                                                        state = hazeState,
                                                        shape = navShape,
                                                        style = dev.chrisbanes.haze.HazeDefaults.style(
                                                            blurRadius = 16.dp,
                                                            noiseFactor = 0f
                                                        )
                                                    )
                                                } else Modifier
                                            )
                                            .background(color = resolvedNavBg, shape = navShape)
                                            .drawWithContent {
                                                drawContent()
                                                val strokeWidth = 1.5.dp.toPx()
                                                drawRoundRect(
                                                    brush = glossyBorderBrush,
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(32.dp.toPx()),
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth),
                                                    size = size
                                                )
                                            }
                                            .onGloballyPositioned { navBarWidthPx.floatValue = it.size.width.toFloat() }
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        // Sliding Indicator (visual only, no touch handling)
                                        if (activeTabWidth > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .offset { androidx.compose.ui.unit.IntOffset(kotlin.math.round(pillDisplayX).toInt(), 0) }
                                                    .width(with(density) { activeTabWidth.toDp() })
                                                    .fillMaxHeight()
                                                    .padding(vertical = if (isDraggingPill) 6.dp else 10.dp)
                                                    .graphicsLayer {
                                                        scaleX = pillScale
                                                        scaleY = pillScale
                                                    }
                                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                                                    .background(
                                                        if (vm.isDarkMode)
                                                            androidx.compose.ui.graphics.Color.White.copy(alpha = if (isDraggingPill) 0.18f else 0.1f)
                                                        else
                                                            androidx.compose.ui.graphics.Color.Black.copy(alpha = if (isDraggingPill) 0.10f else 0.05f)
                                                    )
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                        ) {
                                            // CORNER tabs: fixed when not active, weighted when active
                                            // MIDDLE tabs: always weighted (absorb the expansion)
                                            val cornerFixedWidth = 52.dp

                                            items.forEachIndexed { index, (inactiveIcon, activeIcon, label) ->
                                                val isSelected = pagerState.currentPage == index
                                                val isCorner = index == 0 || index == 4

                                                // Determine modifier: corner tabs switch between fixed and weighted
                                                // Middle tabs are always weighted
                                                val tabModifier = when {
                                                    isCorner && isSelected ->
                                                        // Active corner: expand with weight, pushes middle tabs
                                                        Modifier
                                                            .weight(1.8f)
                                                            .fillMaxHeight()
                                                            .onGloballyPositioned { coordinates ->
                                                                tabPositions[index].value = coordinates.positionInParent().x to coordinates.size.width.toFloat()
                                                            }
                                                    isCorner && !isSelected ->
                                                        // Inactive corner: fixed width, never moves
                                                        Modifier
                                                            .width(cornerFixedWidth)
                                                            .fillMaxHeight()
                                                            .onGloballyPositioned { coordinates ->
                                                                tabPositions[index].value = coordinates.positionInParent().x to coordinates.size.width.toFloat()
                                                            }
                                                    else ->
                                                        // Middle tabs: always weighted, flex to give/take space
                                                        Modifier
                                                            .weight(if (isSelected) 1.8f else 1f)
                                                            .fillMaxHeight()
                                                            .onGloballyPositioned { coordinates ->
                                                                tabPositions[index].value = coordinates.positionInParent().x to coordinates.size.width.toFloat()
                                                            }
                                                }

                                                Box(
                                                    modifier = tabModifier
                                                        .tourAnchor(tourAnchorRegistry, "nav_tab_$index")
                                                        .clickable(
                                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                                                            if (index >= 3 && isGuest) {
                                                                com.chroma.studio.ui.components.ToastManager.showToast(
                                                                    if (index == 3) "Sign in or create an account to access Messages & Chat"
                                                                    else "Sign in or create an account to access Profile"
                                                                )
                                                                navController.navigate("login")
                                                                return@clickable
                                                            }
                                                            navigateToTab(index)
                                                        },
                                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                                            if (isSelected) {
                                                                androidx.compose.foundation.Image(
                                                                    imageVector = activeIcon,
                                                                    contentDescription = label,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            } else {
                                                                Icon(
                                                                    inactiveIcon,
                                                                    contentDescription = label,
                                                                    tint = mutedTint,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                            if (index == 3 && messagesTabUnreadCount > 0) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(androidx.compose.ui.Alignment.TopEnd)
                                                                        .offset(x = 7.dp, y = (-4).dp)
                                                                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                                                        .background(androidx.compose.ui.graphics.Color(0xFFFF3B30))
                                                                        .padding(horizontal = 4.dp),
                                                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                                                ) {
                                                                    Text(
                                                                        text = if (messagesTabUnreadCount > 99) "99+" else messagesTabUnreadCount.toString(),
                                                                        color = androidx.compose.ui.graphics.Color.White,
                                                                        fontSize = 9.5.sp,
                                                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                                        lineHeight = 10.sp,
                                                                        maxLines = 1
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        androidx.compose.animation.AnimatedVisibility(
                                                            visible = isSelected,
                                                            enter = androidx.compose.animation.expandHorizontally() + androidx.compose.animation.fadeIn(),
                                                            exit = androidx.compose.animation.shrinkHorizontally() + androidx.compose.animation.fadeOut()
                                                        ) {
                                                            Row {
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text(
                                                                    text = label,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                                    color = primaryTint,
                                                                    maxLines = 1,
                                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Clip
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Transparent gesture overlay — drawn LAST so it sits on top of
                                        // the Row's clickable items and correctly wins touch dispatch
                                        if (activeTabWidth > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = with(density) { pillDisplayX.toDp() })
                                                    .width(with(density) { activeTabWidth.toDp() })
                                                    .fillMaxHeight()
                                                    .pointerInput(Unit) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { _ ->
                                                                dragStartTabX = activeTabX
                                                                dragStartTabWidth = activeTabWidth
                                                                isDraggingPill = true
                                                                pillDragOffsetX = 0f
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                val maxOffset = navBarWidthPx.floatValue - dragStartTabWidth - dragStartTabX
                                                                val minOffset = -dragStartTabX
                                                                pillDragOffsetX = (pillDragOffsetX + dragAmount.x)
                                                                    .coerceIn(minOffset, maxOffset)
                                                            },
                                                            onDragEnd = {
                                                                val pillCenter = dragStartTabX + pillDragOffsetX + dragStartTabWidth / 2f
                                                                val closest = updatedTabPositions.mapIndexed { i, state ->
                                                                    i to kotlin.math.abs((state.value.first + state.value.second / 2f) - pillCenter)
                                                                }.minByOrNull { it.second }?.first ?: pagerState.currentPage
                                                                isDraggingPill = false
                                                                pillDragOffsetX = 0f
                                                                val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                                                                if (closest >= 3 && isGuest) {
                                                                    com.chroma.studio.ui.components.ToastManager.showToast(
                                                                        if (closest == 3) "Sign in or create an account to access Messages & Chat"
                                                                        else "Sign in or create an account to access Profile"
                                                                    )
                                                                    navController.navigate("login")
                                                                    return@detectDragGesturesAfterLongPress
                                                                }
                                                                navigateToTab(closest)
                                                            },
                                                            onDragCancel = {
                                                                isDraggingPill = false
                                                                pillDragOffsetX = 0f
                                                            }
                                                        )
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                    val activeUser = auth.currentUser
                    if (activeUser != null) {
                        androidx.compose.runtime.LaunchedEffect(activeUser.uid) {
                            try {
                                val repo = com.chroma.studio.data.DiscoverRepository.getInstance()
                                val initialProf = repo.getUserProfile(activeUser.uid)
                                if (initialProf != null) {
                                    com.chroma.studio.data.SavedAccountManager.saveFromProfile(this@HomeActivity, initialProf, activeUser.email)
                                    com.chroma.studio.ui.components.OscellionLuxuryBrandController.updateForProfileIfCurrentUser(
                                        this@HomeActivity,
                                        initialProf,
                                        activeUser.uid
                                    )
                                }
                                repo.getUserProfileFlow(activeUser.uid).collect { liveProf ->
                                    if (liveProf != null) {
                                        com.chroma.studio.ui.components.OscellionLuxuryBrandController.updateForProfileIfCurrentUser(
                                            this@HomeActivity,
                                            liveProf,
                                            activeUser.uid
                                        )
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                    } else {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            com.chroma.studio.ui.components.OscellionLuxuryBrandController.resetForLogout(this@HomeActivity)
                        }
                    }

                    val hasLocalAccount = remember { com.chroma.studio.data.SavedAccountManager.getSavedAccounts(this@HomeActivity).isNotEmpty() }
                    val hasSeenTutorial = prefs.getBoolean("has_seen_tutorial", false)
                    val targetDestination = when {
                        !hasSeenTutorial -> "tutorial_onboarding"
                        !hasAcceptedTerms -> "terms_agreement"
                        isFirstLaunch || (auth.currentUser == null && !hasLocalAccount) -> "login"
                        !prefs.getBoolean("has_completed_post_onboarding", false) -> "post_onboarding"
                        else -> "main"
                    }
                    val useNavBlur = remember { com.chroma.studio.utils.DevicePerformanceManager.shouldUseRealtimeBlur(this@HomeActivity) }
                    val navHostModifier = if (showBottomNav && useNavBlur) androidx.compose.ui.Modifier.haze(state = hazeState) else androidx.compose.ui.Modifier
                    NavHost(navController, startDestination = targetDestination, modifier = navHostModifier) {
                        composable("tutorial_onboarding") {
                            com.chroma.studio.ui.onboarding.TutorialOnboardingScreen(
                                onFinish = {
                                    prefs.edit().putBoolean("has_seen_tutorial", true).apply()
                                    val nextDestination = when {
                                        !hasAcceptedTerms -> "terms_agreement"
                                        isFirstLaunch || (auth.currentUser == null && !hasLocalAccount) -> "login"
                                        !prefs.getBoolean("has_completed_post_onboarding", false) -> "post_onboarding"
                                        else -> "main"
                                    }
                                    navController.navigate(nextDestination) {
                                        popUpTo("tutorial_onboarding") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("terms_agreement") {
                            com.chroma.studio.ui.screens.PrivacyPolicyTermsScreen(
                                isFirstLaunch = !hasAcceptedTerms,
                                onAccept = {
                                    prefs.edit().putBoolean("has_accepted_terms", true).apply()
                                    if (auth.currentUser == null) {
                                        navController.navigate("login") {
                                            popUpTo("terms_agreement") { inclusive = true }
                                        }
                                    } else if (!prefs.getBoolean("has_completed_post_onboarding", false)) {
                                        navController.navigate("post_onboarding") {
                                            popUpTo("terms_agreement") { inclusive = true }
                                        }
                                    } else {
                                        navController.navigate("main") {
                                            popUpTo("terms_agreement") { inclusive = true }
                                        }
                                    }
                                },
                                onDecline = {
                                    finish()
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("privacy_terms") {
                            com.chroma.studio.ui.screens.PrivacyPolicyTermsScreen(
                                isFirstLaunch = false,
                                onAccept = { navController.popBackStack() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("login") {
                            com.chroma.studio.ui.onboarding.OscellionOnboardingScreen(
                                onLoginSuccess = {
                                    prefs.edit().putBoolean("is_first_launch", false).apply()
                                    prefs.edit().putBoolean("has_accepted_terms", true).apply()
                                    prefs.edit().putBoolean("has_completed_post_onboarding", true).apply()
                                    val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                    if (currentUid != null) {
                                        chatVm.reloadForUser(currentUid)
                                        storyVm.loadStories()
                                        com.chroma.studio.ChatStateManager.setCurrentUserId(currentUid)
                                        com.chroma.studio.services.ChromaMessagingService.syncTokenForCurrentUser()
                                    }
                                    Toast.makeText(this@HomeActivity, "Welcome to Chroma Studio", Toast.LENGTH_SHORT).show()
                                    coroutineScope.launch {
                                        pagerState.scrollToPage(0)
                                    }
                                    loadedTabs = setOf(0)
                                    navController.navigate("main") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onCancel = {
                                    if (navController.previousBackStackEntry != null) {
                                        navController.popBackStack()
                                    } else {
                                        finish()
                                    }
                                }
                            )
                        }

                        composable("post_onboarding") {
                            com.chroma.studio.ui.screens.PostOnboardingScreen(
                                onFinish = {
                                    prefs.edit().putBoolean("has_completed_post_onboarding", true).apply()
                                    Toast.makeText(this@HomeActivity, "Workspace ready", Toast.LENGTH_SHORT).show()
                                    navController.navigate("main") {
                                        popUpTo("post_onboarding") { inclusive = true }
                                    }
                                },
                                onToggleDarkMode = { isDark ->
                                    vm.updateDarkMode(isDark)
                                }
                            )
                        }

                        composable(
                    route = "main",
                    exitTransition = {
                        if (targetState.destination.route?.startsWith("chat/") == true) {
                            slideOutOfContainer(androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Left, androidx.compose.animation.core.tween(350))
                        } else {
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route?.startsWith("chat/") == true) {
                            slideIntoContainer(androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Right, androidx.compose.animation.core.tween(350))
                        } else {
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300))
                        }
                    }
                ) {
                            val discoverVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.DiscoverViewModel>()
                            androidx.activity.compose.BackHandler(enabled = pagerState.currentPage != 0) {
                                navigateToTab(0)
                            }
                        androidx.compose.foundation.pager.HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !isHomeDrawerOpen,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = tabTransitionAlpha.value
                                    scaleX = tabTransitionScale.value
                                    scaleY = tabTransitionScale.value
                                },
                            key = { it }
                        ) { page ->
                            if (page in loadedTabs) {
                                when (page) {
                                0 -> {
                                    // ── Home Studio Screen ──────────────────────────────────────────
                                    HomeScreen(
                                        works = vm.works,
                                        selectedWorkIds = vm.selectedWorkIds,
                                        selectionMode = vm.selectionMode,
                                        isLoading = vm.isLoadingWorks,
                                        isDarkMode = vm.isDarkMode,
                                        isVerified = vm.isCurrentUserVerified,
                                        initialViewMode = initialViewMode,
                                        showHeader = true,
                                        onToggleDarkMode = {
                                            val newDark = !vm.isDarkMode
                                            vm.updateDarkMode(newDark)
                                            prefs.edit().putBoolean("is_dark_mode", newDark).apply()
                                            com.chroma.studio.chat.data.SettingsManager.getInstance(this@HomeActivity).isDarkMode = newDark
                                        },
                                        onViewModeChanged = { newMode ->
                                            prefs.edit().putString("view_mode", newMode.name).apply()
                                        },
                                        onNewWork = {
                                            com.chroma.studio.security.SecurityPinManager.markInternalNavigation()
                                            startActivity(Intent(this@HomeActivity, MainActivity::class.java))
                                        },
                                        onNavigateToCreatePost = {
                                            navController.navigate("create_post")
                                        },
                                        onNavigateToImageEditor = { uri ->
                                            navController.navigate("image_editor?uri=${android.net.Uri.encode(uri.toString())}")
                                        },
                                        onNavigateToFlashPicker = {
                                            flashRemixPostId = null
                                            flashRemixAuthorUsername = null
                                            flashPickerVideoUri = null
                                            flashImportedMediaUris = emptyList()
                                            navController.navigate("create_post/flash")
                                        },
                                        onNavigateToCreateTextStatus = {
                                            navController.navigate("create_text_status")
                                        },
                                        onOpenWork = { work ->
                                            val intent = Intent(this@HomeActivity, MainActivity::class.java).apply {
                                                putExtra(MainActivity.EXTRA_WORK_ID, work.id)
                                                putExtra(MainActivity.EXTRA_WORK_NAME, work.name)
                                                putExtra(MainActivity.EXTRA_WORK_DESCRIPTION, work.description)
                                                putExtra(MainActivity.EXTRA_LAYERS_JSON, work.layersJson)
                                                putExtra(MainActivity.EXTRA_CANVAS_SHAPE, work.canvasShape)
                                            }
                                            com.chroma.studio.security.SecurityPinManager.markInternalNavigation()
                                            startActivity(intent)
                                        },
                                        onRenameWork = { id, name, desc -> vm.rename(id, name, desc) },
                                        onDuplicateWork = { work ->
                                            vm.duplicate(work)
                                            com.chroma.studio.ui.components.ToastManager.showToast(message = "Work duplicated")
                                        },
                                        onShareToDiscover = { workId ->
                                            navController.navigate("publish_work/$workId")
                                        },
                                        onToggleSelection = { id -> vm.toggleSelection(id) },
                                        onUpdateSelection = { newSelection -> vm.updateSelection(newSelection) },
                                        onClearSelection = { vm.clearSelection() },
                                        onDeleteSelected = {
                                            vm.softDeleteSelected()
                                            com.chroma.studio.ui.components.ToastManager.showToast(
                                                message = "Items moved to trash",
                                                actionLabel = "View",
                                                onAction = { navController.navigate("trash") }
                                            )
                                        },
                                        onSoftDelete = { id ->
                                            vm.softDelete(id)
                                            com.chroma.studio.ui.components.ToastManager.showToast(
                                                message = "Moved to trash",
                                                actionLabel = "View",
                                                onAction = { navController.navigate("trash") }
                                            )
                                        },
                                        onEditHomeBackground = {
                                            val intent = Intent(this@HomeActivity, MainActivity::class.java).apply {
                                                putExtra(MainActivity.EXTRA_IS_HOME_BACKGROUND, true)
                                                if (vm.customHomeBgLayersJson != null) {
                                                    putExtra(MainActivity.EXTRA_LAYERS_JSON, vm.customHomeBgLayersJson)
                                                    putExtra(MainActivity.EXTRA_CANVAS_SHAPE, vm.customHomeBgShape)
                                                }
                                            }
                                            com.chroma.studio.security.SecurityPinManager.markInternalNavigation()
                                            startActivity(intent)
                                        },
                                        customHomeBgLayersJson = vm.customHomeBgLayersJson,
                                        customHomeBgShape = vm.customHomeBgShape,
                                        onNavigateToSettings = { navController.navigate("settings") },
                                        onNavigateToBackgrounds = { navController.navigate("backgrounds") },
                                        onNavigateToDrafts = { navController.navigate("drafts_list") },
                                        onNavigateToImageStory = {
                                            storyInitialPhotoUri = null
                                            navController.navigate("story_editor")
                                        },
                                        onNavigateToFlashDrafts = { navController.navigate("flash_projects_hub") },
                                        onNavigateToProfile = { navigateToTab(4) },
                                        onNavigateToUpgradeToPro = { navController.navigate("upgrade_to_pro") },
                                        onNavigateToDiscover = { navigateToTab(2) },
                                        isActiveTab = isMain && pagerState.currentPage == 0 && !isDiscoverStoryViewerActive && !isProfileStoryViewerActive,
                                        onDrawerOpenChange = { isOpen -> isHomeDrawerOpen = isOpen },
                                        onNavigateToTrash = { navController.navigate("trash") },
                                        onRequireLogin = { navController.navigate("login") },
                                        onSetAsBackground = { work ->
                                            prefs.edit()
                                                .putString("custom_home_background_layers", work.layersJson)
                                                .putString("custom_home_background_shape", work.canvasShape)
                                                .apply()
                                            vm.refresh()
                                            com.chroma.studio.ui.components.ToastManager.showToast(message = "Home background updated")
                                        },
                                        onResetHomeBackground = {
                                            prefs.edit()
                                                .remove("custom_home_background_layers")
                                                .remove("custom_home_background_shape")
                                                .apply()
                                            vm.refresh()
                                            com.chroma.studio.ui.components.ToastManager.showToast(message = "Home background reset to default")
                                        },
                                        onSetAsLiveWallpaper = { work ->
                                            vm.repository.setLiveWallpaperId(work.id)
                                            val liveWallpaperIntent = Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                                                putExtra(
                                                    android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                                    android.content.ComponentName(this@HomeActivity, ChromaWallpaperService::class.java)
                                                )
                                            }
                                            try {
                                                startActivity(liveWallpaperIntent)
                                            } catch (e: android.content.ActivityNotFoundException) {
                                                try {
                                                    startActivity(Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                                                } catch (e2: android.content.ActivityNotFoundException) {
                                                    com.chroma.studio.ui.components.ToastManager.showToast("Live wallpaper is not supported on this device")
                                                }
                                            }
                                        },
                                        repository = vm.repository
                                    )
                                }
                                1 -> {
                        com.chroma.studio.ui.screens.SearchScreen(
                            repository = vm.repository,
                            discoverViewModel = discoverVm,
                            flashViewModel = flashVm,
                            onNavigateToProfile = { userId ->
                                navController.navigate("userProfile/$userId")
                            },
                            onNavigateToPost = { creatorId, postId ->
                                navController.navigate("userProfile/$creatorId?postId=$postId")
                            },
                            onRemixWork = onRemixCommunityPost,
                            onOpenQrScanner = { navController.navigate("qr_scanner") },
                            onOpenVideoTemplateEditor = { navController.navigate("flash_video_editor") },
                            onOpenStoryTemplateEditor = {
                                storyInitialPhotoUri = null
                                navController.navigate("story_editor")
                            },
                            onOpenMusicPlayer = { showDeviceMusicTrimmer = true },
                            onCreatePostWithAudio = { navController.navigate("create_post") },
                            onCreateFlashWithAudio = {
                                flashRemixPostId = null
                                flashRemixAuthorUsername = null
                                flashPickerVideoUri = null
                                flashImportedMediaUris = emptyList()
                                navController.navigate("create_post/flash")
                            },
                            onRemixRequested = { uri: android.net.Uri, postId: String, authorUsername: String ->
                                com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                flashImportedMediaUris = listOf(uri)
                                flashPickerVideoUri = uri
                                flashMediaType = FlashMediaType.VIDEO
                                flashRemixPostId = postId
                                flashRemixAuthorUsername = authorUsername
                                navController.navigate("flash_video_editor")
                            },
                            onRemixVideo = { video ->
                                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                                if (uid.isNullOrBlank() || isGuest) {
                                    navController.navigate("login")
                                } else {
                                    remixEntryTargetVideo = video
                                }
                            },
                            onRequireLogin = { navController.navigate("login") },
                            onBack = {
                                navigateToTab(0)
                            }
                        )
                                }
                                2 -> {
                        val works by discoverVm.works.collectAsState()
                        val isLoading by discoverVm.isLoading.collectAsState()
                        val isRefreshing by discoverVm.isRefreshing.collectAsState()
                        val likedWorkIds by discoverVm.likedWorkIds.collectAsState()
                        val savedWorkIds by discoverVm.savedWorkIds.collectAsState()
                        val isLoadingMore by discoverVm.isLoadingMore.collectAsState()

                        LaunchedEffect(Unit) {
                            discoverVm.loadWorks()
                        }

                        com.chroma.studio.ui.screens.DiscoverScreen(
                            works = works,
                            isLoading = isLoading,
                            isLoadingMore = isLoadingMore,
                            isRefreshing = isRefreshing,
                            likedWorkIds = likedWorkIds,
                            savedWorkIds = savedWorkIds,
                            repository = vm.repository,
                            discoverViewModel = discoverVm,
                            chatViewModel = chatVm,
                            storyViewModel = storyVm,
                            isScreenVisible = isMain && pagerState.currentPage == 2 && !isDiscoverStoryViewerActive,
                            onRefresh = { discoverVm.loadWorks(isRefresh = true) },
                            onLoadMore = { discoverVm.loadMoreWorks() },
                            onRequireLogin = { navController.navigate("login") },
                            onToggleLike = { workId, userId -> discoverVm.toggleLike(workId, userId) },
                            onAuthorClick = { creatorId, postId ->
                                if (postId != null) {
                                    navController.navigate("userProfile/$creatorId?postId=$postId")
                                } else {
                                    navController.navigate("userProfile/$creatorId")
                                }
                            },
                            onDownloadWork = onDownloadCommunityPost,
                            onRemixWork = onRemixCommunityPost,
                             onDeleteWork = { workId -> discoverVm.deleteWork(workId) },
                             onEditWork = { workId, newTitle, newDesc -> discoverVm.updateWork(workId, newTitle, newDesc) },
                             onCreatePost = { navController.navigate("create_post") },
                             onCreateFlash = {
                                 flashRemixPostId = null
                                 flashRemixAuthorUsername = null
                                 flashPickerVideoUri = null
                                 flashImportedMediaUris = emptyList()
                                 navController.navigate("create_post/flash")
                             },
                             onPublishWork = { navController.navigate("creator_studio/work") },
                             onNavigateToNotifications = { navController.navigate("notifications_feed") },
                             onStoryViewerChange = { isDiscoverStoryViewerActive = it },
                             onNavigateToCreateStory = { maybeUri ->
                                 storyInitialPhotoUri = maybeUri
                                 if (maybeUri != null) {
                                     navController.navigate("story_editor")
                                 } else {
                                     navController.navigate("create_text_status")
                                 }
                             },
                             onNavigateToDrafts = { navController.navigate("drafts_list") },
                             onFlashVideoClick = { videoId ->
                                 val post = works.firstOrNull { it.id == videoId }
                                 if (post != null) {
                                     flashVm.ensureFlashInFeed(videoId, post)
                                 }
                                 navController.navigate("flash_feed?videoId=$videoId")
                             }
                        )
                                }
                                3 -> {
                                    val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                                    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                                    if (isGuest || auth.currentUser == null) {
                                        androidx.compose.runtime.LaunchedEffect(Unit) {
                                            pagerState.scrollToPage(0)
                                            com.chroma.studio.ui.components.ToastManager.showToast("Sign in or create an account to access Messages & Chat")
                                            navController.navigate("login")
                                        }
                                    } else {
                                        androidx.compose.runtime.LaunchedEffect(auth.currentUser?.uid) {
                                            auth.currentUser?.uid?.let { uid ->
                                                chatVm.reloadForUser(uid)
                                            }
                                        }
                                        com.chroma.studio.chat.ChatScreen(
                                            chatViewModel = chatVm,
                                            storyViewModel = storyVm,
                                            onAppearanceToggle = {
                                                val newDark = !vm.isDarkMode
                                                vm.updateDarkMode(newDark)
                                                prefs.edit().putBoolean("is_dark_mode", newDark).apply()
                                                com.chroma.studio.chat.data.SettingsManager.getInstance(this@HomeActivity).isDarkMode = newDark
                                            },
                                            onNavigateToUserProfile = { uid ->
                                                navController.navigate("userProfile/$uid")
                                            },
                                            onNavigateToCreateStory = { maybeUri ->
                                                storyInitialPhotoUri = maybeUri
                                                if (maybeUri != null) {
                                                    navController.navigate("story_editor")
                                                } else {
                                                    navController.navigate("create_text_status")
                                                }
                                            },
                                            onInsideChatChange = { inside ->
                                                isInsideChatTab = inside
                                            },
                                            onNavigateToFlashFeed = { videoId ->
                                                navController.navigate("flash_feed?videoId=$videoId")
                                            }
                                        )
                                    }
                                }
                                4 -> {
                                    val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                                    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                                    val activeSaved = com.chroma.studio.data.SavedAccountManager.getActiveAccount(this@HomeActivity)
                                    val activeUid = activeUidKey ?: auth.currentUser?.uid ?: activeSaved?.uid
                                    if (isGuest || activeUid == null || com.chroma.studio.data.SavedAccountManager.isGuestUid(activeUid)) {
                                        com.chroma.studio.ui.screens.GuestProfilePlaceholderScreen(
                                            onSignInClick = { navController.navigate("login") },
                                            onExploreStudioClick = {
                                                navigateToTab(0)
                                            }
                                        )
                                    } else {
                                        com.chroma.studio.ui.screens.UserProfileScreen(
                                            userId = activeUid,
                                            repository = vm.repository,
                                            chatViewModel = chatVm,
                                            storyViewModel = storyVm,
                                            showBackButton = false,
                                            onRequireLogin = { navController.navigate("login") },
                                            onLogout = handleLogout,
                                            onNavigateToChat = { otherUserId ->
                                                chatVm.startChat(otherUserId) { roomId ->
                                                    navController.navigate("chat/$roomId") {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            },
                                            onNavigateToEditProfile = { navController.navigate("profile_identity") },
                                            onNavigateToSettings = { navController.navigate("settings") },
                                            onNavigateToUpgradeToPro = { navController.navigate("upgrade_to_pro") },
                                            onDownloadWork = onDownloadCommunityPost,
                                            onNavigateToUserList = { targetUserId, type ->
                                                navController.navigate("user_list/$targetUserId/$type")
                                            },
                                            onRemixWork = onRemixCommunityPost,
                                            onNavigateToOriginal = { authorId, origPostId ->
                                                if (origPostId.isNotBlank()) {
                                                    navController.navigate("userProfile/$authorId?postId=$origPostId")
                                                } else {
                                                    navController.navigate("userProfile/$authorId")
                                                }
                                            },
                                            onNavigateToCreateStory = { maybeUri ->
                                                storyInitialPhotoUri = maybeUri
                                                if (maybeUri != null) {
                                                    navController.navigate("story_editor")
                                                } else {
                                                    navController.navigate("create_text_status")
                                                }
                                            },
                                            onStoryViewerChange = { isProfileStoryViewerActive = it },
                                            onOpenQrScanner = { navController.navigate("qr_scanner") },
                                            onOpenFlashVideo = { videoId ->
                                                navController.navigate("flash_feed?videoId=${android.net.Uri.encode(videoId)}")
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                            }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            if (vm.isDarkMode) androidx.compose.ui.graphics.Color(0xFF0F0F11)
                                            else androidx.compose.ui.graphics.Color(0xFFF8F9FA)
                                        )
                                )
                            }
                        }
                    }

                    composable("create_post") {
                        AuthenticatedRoute(navController, "Post Creation") {
                            val importedUris = flashImportedMediaUris.ifEmpty {
                                flashPickerPhotoUris.ifEmpty {
                                    listOfNotNull(flashPickerVideoUri)
                                }
                            }
                            val importedUri = importedUris.firstOrNull()
                            com.chroma.studio.ui.screens.PostCreationFlowScreen(
                                initialPostType = com.chroma.studio.ui.screens.PostType.PHOTO,
                                initialMediaUri = importedUri,
                                initialMediaUris = importedUris,
                                initialTrimStartMs = flashTrimStart,
                                initialTrimEndMs = flashTrimEnd,
                                initialDraftId = activePostDraftId,
                                openAtDetails = flashOpenAtDetails,
                                initialCaption = flashInitialCaption,
                                flashViewModel = flashVm,
                                discoverViewModel = discoverVm,
                                onNavigateToDrafts = { navController.navigate("drafts_list") },
                                onFinish = {
                                    flashImportedMediaUris = emptyList()
                                    flashPickerPhotoUris = emptyList()
                                    flashPickerVideoUri = null
                                    flashTrimStart = 0L
                                    flashTrimEnd = 0L
                                    activePostDraftId = null
                                    flashOpenAtDetails = false
                                    flashInitialCaption = ""
                                    navController.popBackStack()
                                    discoverVm.loadWorks(isRefresh = true)
                                    navigateToTab(2)
                                },
                                onClose = {
                                    com.chroma.studio.data.PendingEditedTemplateRecipeStore.clear()
                                    flashImportedMediaUris = emptyList()
                                    flashPickerPhotoUris = emptyList()
                                    flashPickerVideoUri = null
                                    flashTrimStart = 0L
                                    flashTrimEnd = 0L
                                    activePostDraftId = null
                                    flashInitialCaption = ""
                                    flashOpenAtDetails = false
                                    if (!navController.popBackStack()) {
                                        navController.navigate("main") { popUpTo(0) { inclusive = true } }
                                    }
                                }
                            )
                        }
                    }

                    composable(
                        route = "create_post/{mode}?draftId={draftId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("mode") {
                                type = androidx.navigation.NavType.StringType
                                defaultValue = "photo"
                            },
                            androidx.navigation.navArgument("draftId") {
                                type = androidx.navigation.NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        AuthenticatedRoute(navController, "Post Creation") {
                            val modeStr = backStackEntry.arguments?.getString("mode") ?: "photo"
                            val routeDraftId = backStackEntry.arguments?.getString("draftId") ?: activePostDraftId
                            val postType = when (modeStr.lowercase()) {
                                "flash", "video" -> com.chroma.studio.ui.screens.PostType.FLASH
                                "work", "project" -> com.chroma.studio.ui.screens.PostType.WORK
                                "story" -> com.chroma.studio.ui.screens.PostType.STORY
                                else -> com.chroma.studio.ui.screens.PostType.PHOTO
                            }
                            val importedUris = flashImportedMediaUris.ifEmpty {
                                flashPickerPhotoUris.ifEmpty {
                                    listOfNotNull(flashPickerVideoUri)
                                }
                            }
                            val importedUri = importedUris.firstOrNull()
                            com.chroma.studio.ui.screens.PostCreationFlowScreen(
                                initialPostType = postType,
                                initialMediaUri = importedUri,
                                initialMediaUris = importedUris,
                                initialTrimStartMs = flashTrimStart,
                                initialTrimEndMs = flashTrimEnd,
                                initialDraftId = routeDraftId,
                                openAtDetails = flashOpenAtDetails || (routeDraftId != null),
                                remixedFromPostId = if (postType == com.chroma.studio.ui.screens.PostType.FLASH) flashRemixPostId else null,
                                remixedFromAuthorUsername = if (postType == com.chroma.studio.ui.screens.PostType.FLASH) flashRemixAuthorUsername else null,
                                initialCaption = flashInitialCaption,
                                flashViewModel = flashVm,
                                discoverViewModel = discoverVm,
                                onNavigateToDrafts = { navController.navigate("drafts_list") },
                                onFinish = {
                                    flashImportedMediaUris = emptyList()
                                    flashPickerPhotoUris = emptyList()
                                    flashPickerVideoUri = null
                                    flashTrimStart = 0L
                                    flashTrimEnd = 0L
                                    activePostDraftId = null
                                    flashOpenAtDetails = false
                                    flashRemixPostId = null
                                    flashRemixAuthorUsername = null
                                    flashInitialCaption = ""
                                    com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                    navController.popBackStack()
                                    discoverVm.loadWorks(isRefresh = true)
                                    navigateToTab(2)
                                },
                                onClose = {
                                    com.chroma.studio.data.PendingEditedTemplateRecipeStore.clear()
                                    com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                    flashImportedMediaUris = emptyList()
                                    flashPickerPhotoUris = emptyList()
                                    flashPickerVideoUri = null
                                    flashTrimStart = 0L
                                    flashTrimEnd = 0L
                                    activePostDraftId = null
                                    flashOpenAtDetails = false
                                    flashRemixPostId = null
                                    flashRemixAuthorUsername = null
                                    flashInitialCaption = ""
                                    if (!navController.popBackStack()) {
                                        navController.navigate("main") { popUpTo(0) { inclusive = true } }
                                    }
                                }
                            )
                        }
                    }

                    composable(
                        route = "creator_studio/{mode}?draftId={draftId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("mode") {
                                type = androidx.navigation.NavType.StringType
                                defaultValue = "post"
                            },
                            androidx.navigation.navArgument("draftId") {
                                type = androidx.navigation.NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        AuthenticatedRoute(navController, "Creator Studio") {
                            val modeStr = backStackEntry.arguments?.getString("mode") ?: "post"
                            val routeDraftId = backStackEntry.arguments?.getString("draftId") ?: activePostDraftId
                            val postType = when (modeStr.lowercase()) {
                                "flash", "video" -> com.chroma.studio.ui.screens.PostType.FLASH
                                "work", "project" -> com.chroma.studio.ui.screens.PostType.WORK
                                "story" -> com.chroma.studio.ui.screens.PostType.STORY
                                else -> com.chroma.studio.ui.screens.PostType.PHOTO
                            }
                            val importedUris = flashImportedMediaUris.ifEmpty {
                                flashPickerPhotoUris.ifEmpty {
                                    listOfNotNull(flashPickerVideoUri)
                                }
                            }
                            val importedUri = importedUris.firstOrNull()
                            com.chroma.studio.ui.screens.PostCreationFlowScreen(
                                initialPostType = postType,
                                initialMediaUri = importedUri,
                                initialMediaUris = importedUris,
                                initialTrimStartMs = flashTrimStart,
                                initialTrimEndMs = flashTrimEnd,
                                initialDraftId = routeDraftId,
                                openAtDetails = flashOpenAtDetails || (routeDraftId != null),
                                flashViewModel = flashVm,
                                discoverViewModel = discoverVm,
                                onNavigateToDrafts = { navController.navigate("drafts_list") },
                                onFinish = {
                                    flashImportedMediaUris = emptyList()
                                    flashPickerPhotoUris = emptyList()
                                    flashPickerVideoUri = null
                                    flashTrimStart = 0L
                                    flashTrimEnd = 0L
                                    activePostDraftId = null
                                    flashOpenAtDetails = false
                                    navController.popBackStack()
                                    discoverVm.loadWorks(isRefresh = true)
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(2)
                                    }
                                },
                                onClose = {
                                    com.chroma.studio.data.PendingEditedTemplateRecipeStore.clear()
                                    flashImportedMediaUris = emptyList()
                                    flashPickerPhotoUris = emptyList()
                                    flashPickerVideoUri = null
                                    flashTrimStart = 0L
                                    flashTrimEnd = 0L
                                    activePostDraftId = null
                                    flashOpenAtDetails = false
                                    if (!navController.popBackStack()) {
                                        navController.navigate("main") { popUpTo(0) { inclusive = true } }
                                    }
                                }
                            )
                        }
                    }

                    composable("flash_projects_hub") {
                        AuthenticatedRoute(navController, "Flash Video Hub") {
                            com.chroma.studio.ui.screens.FlashProjectsHubScreen(
                                onBack = { navController.popBackStack() },
                                onImportMedia = { uris ->
                                    flashImportedMediaUris = uris
                                    flashPickerVideoUri = uris.firstOrNull()
                                    navController.navigate("flash_video_editor")
                                },
                                onOpenDraft = { draft ->
                                    activePostDraftId = draft.id
                                    flashPickerVideoUri = draft.videoUri?.let { Uri.parse(it) }
                                    flashTrimStart = draft.flashTrimStartMs
                                    flashTrimEnd = draft.flashTrimEndMs
                                    navController.navigate("flash_video_editor?draftId=${draft.id}")
                                },
                                onOpenSavedVideo = { videoUri ->
                                    flashPickerVideoUri = videoUri
                                    navController.navigate("flash_video_editor")
                                }
                            )
                        }
                    }

                    composable("drafts_list") {
                        AuthenticatedRoute(navController, "Drafts") {
                            com.chroma.studio.ui.screens.DraftsListScreen(
                                workRepository = vm.repository,
                                onOpenDraft = { draft ->
                                    activePostDraftId = draft.id
                                    if (draft.mode.equals("flash", ignoreCase = true) || draft.videoUri != null) {
                                        flashPickerVideoUri = draft.videoUri?.let { Uri.parse(it) }
                                        flashTrimStart = draft.flashTrimStartMs
                                        flashTrimEnd = draft.flashTrimEndMs
                                        navController.navigate("create_post/flash?draftId=${draft.id}")
                                    } else {
                                        navController.navigate("creator_studio/${draft.mode}?draftId=${draft.id}")
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = "flash_feed?videoId={videoId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("videoId") {
                                type = androidx.navigation.NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val initialVideoId = backStackEntry.arguments?.getString("videoId")
                        FlashFeedScreen(
                            flashVm = flashVm,
                            commentVm = commentVm,
                            chatViewModel = chatVm,
                            initialVideoId = initialVideoId,
                            onNavigateToOldHome = { navController.popBackStack() },
                            onOpenVideoTemplateEditor = { navController.navigate("flash_video_editor") },
                            onNavigateToProfile = { userId ->
                                navController.navigate("userProfile/$userId")
                            },
                            onNavigateToFlashPicker = {
                                flashRemixPostId = null
                                flashRemixAuthorUsername = null
                                flashPickerVideoUri = null
                                flashImportedMediaUris = emptyList()
                                navController.navigate("create_post/flash")
                            },
                            onRemixRequested = { uri: android.net.Uri, postId: String, authorUsername: String ->
                                com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                flashImportedMediaUris = listOf(uri)
                                flashPickerVideoUri = uri
                                flashMediaType = FlashMediaType.VIDEO
                                flashRemixPostId = postId
                                flashRemixAuthorUsername = authorUsername
                                navController.navigate("flash_video_editor")
                            },
                            onRemixVideo = { video ->
                                val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                                if (currentUid.isNullOrBlank() || isGuest) {
                                    navController.navigate("login")
                                } else {
                                    remixEntryTargetVideo = video
                                }
                            },
                            onNavigateToPost = { postId ->
                                navController.navigate("post_detail/${android.net.Uri.encode(postId)}")
                            },
                            onRequireLogin = { navController.navigate("login") },
                            onHashtagClick = { tag ->
                                navController.navigate("hashtag/${android.net.Uri.encode(tag.removePrefix("#"))}")
                            },
                            onMentionClick = { username ->
                                discoverVm.viewModelScope.launch {
                                    val resolvedUid = runCatching {
                                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                            .collection("usernames").document(username.lowercase()).get().await()
                                            .getString("uid")
                                    }.getOrNull()
                                    if (!resolvedUid.isNullOrBlank()) {
                                        navController.navigate("userProfile/$resolvedUid")
                                    }
                                }
                            },
                            onViewInsights = {
                                navController.navigate("creator_insights")
                            }
                        )
                    }

                    composable(
                        route = "publish_work/{workId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("workId") { type = androidx.navigation.NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val workId = backStackEntry.arguments?.getString("workId") ?: return@composable
                        AuthenticatedRoute(navController, "Publish Work") {
                            com.chroma.studio.ui.screens.PostCreationFlowScreen(
                                initialPostType = com.chroma.studio.ui.screens.PostType.WORK,
                                initialWorkId = workId,
                                flashViewModel = flashVm,
                                discoverViewModel = discoverVm,
                                onNavigateToDrafts = { navController.navigate("drafts_list") },
                                onFinish = {
                                    navController.navigate("main") {
                                        popUpTo("main") { inclusive = false }
                                    }
                                    discoverVm.loadWorks(isRefresh = true)
                                    navigateToTab(2)
                                },
                                onClose = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = "post_details/{imageUri}/{template}/{aspectRatio}",
                        arguments = listOf(
                            androidx.navigation.navArgument("imageUri") { type = androidx.navigation.NavType.StringType },
                            androidx.navigation.navArgument("template") { type = androidx.navigation.NavType.StringType },
                            androidx.navigation.navArgument("aspectRatio") { type = androidx.navigation.NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val encodedUri = backStackEntry.arguments?.getString("imageUri") ?: return@composable
                        val encodedTemplate = backStackEntry.arguments?.getString("template") ?: "None"
                        val encodedRatio = backStackEntry.arguments?.getString("aspectRatio") ?: "4:5"
                        val imageUri = android.net.Uri.parse(java.net.URLDecoder.decode(encodedUri, "UTF-8"))
                        val template = java.net.URLDecoder.decode(encodedTemplate, "UTF-8")
                        val aspectRatio = java.net.URLDecoder.decode(encodedRatio, "UTF-8")
                        com.chroma.studio.ui.screens.PostDetailsScreen(
                            imageUri = imageUri,
                            selectedTemplate = template,
                            aspectRatio = aspectRatio,
                            onBack = { navController.popBackStack() },
                            onPostSuccess = {
                                navController.navigate("main") {
                                    popUpTo("main") { inclusive = false }
                                }
                                navigateToTab(2)
                            }
                        )
                    }

                    composable("backgrounds") {

                        com.chroma.studio.ui.screens.BackgroundsScreen(
                            works = vm.works,
                            repository = vm.repository,
                            isCustomBackgroundActive = vm.customHomeBgLayersJson != null,
                            currentCustomBgLayersJson = vm.customHomeBgLayersJson,
                            onBack = { navController.popBackStack() },
                            onSetAsBackground = { work ->
                                prefs.edit()
                                    .putString("custom_home_background_layers", work.layersJson)
                                    .putString("custom_home_background_shape", work.canvasShape)
                                    .apply()
                                vm.refresh()
                                com.chroma.studio.ui.components.ToastManager.showToast(message = "Home background updated")
                                navController.popBackStack()
                            },
                            onResetToDefault = {
                                prefs.edit()
                                    .remove("custom_home_background_layers")
                                    .remove("custom_home_background_shape")
                                    .apply()
                                vm.refresh()
                                com.chroma.studio.ui.components.ToastManager.showToast(message = "Home background reset to default")
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("appearance_settings") {
                        val settingsManager = remember { com.chroma.studio.chat.data.SettingsManager.getInstance(this@HomeActivity) }
                        var currentBubbleStyle by remember { mutableStateOf<com.chroma.studio.chat.data.BubbleStyleType>(settingsManager.bubbleStyle) }
                        var currentGlobeStyle by remember { mutableStateOf<com.chroma.studio.chat.data.VoiceGlobeStyleType>(settingsManager.globeStyle) }
                        var currentAccentColor by remember { mutableStateOf<com.chroma.studio.chat.data.AccentColorType>(settingsManager.accentColor) }
                        var currentCustomCorners by remember { mutableStateOf<com.chroma.studio.chat.data.CustomCornerConfig>(settingsManager.customCorners) }
                        var currentAnimationStyle by remember { mutableStateOf<com.chroma.studio.chat.data.BubbleAnimationStyle>(settingsManager.animationStyle) }
                        var isWallpaperGalleryOpen by remember { mutableStateOf(false) }

                        com.chroma.studio.chat.ui.theme.ChatAppTheme(darkTheme = vm.isDarkMode) {
                            com.chroma.studio.chat.ui.components.AppearanceSettingsScreen(
                                currentBubbleStyle = currentBubbleStyle,
                                currentGlobeStyle = currentGlobeStyle,
                                accentColor = currentAccentColor,
                                currentCustomCorners = currentCustomCorners,
                                onUpdateCustomCorners = {
                                    currentCustomCorners = it
                                    settingsManager.customCorners = it
                                },
                                currentAnimationStyle = currentAnimationStyle,
                                onSelectAnimationStyle = {
                                    currentAnimationStyle = it
                                    settingsManager.animationStyle = it
                                },
                                onSelectBubbleStyle = {
                                    currentBubbleStyle = it
                                    settingsManager.bubbleStyle = it
                                },
                                onSelectGlobeStyle = {
                                    currentGlobeStyle = it
                                    settingsManager.globeStyle = it
                                },
                                onToggleAppearance = {
                                    val newDark = !vm.isDarkMode
                                    vm.updateDarkMode(newDark)
                                    prefs.edit().putBoolean("is_dark_mode", newDark).apply()
                                    settingsManager.isDarkMode = newDark
                                },
                                onAccentCycle = {
                                    val values = com.chroma.studio.chat.data.AccentColorType.entries
                                    val next = values[(values.indexOf(currentAccentColor) + 1) % values.size]
                                    currentAccentColor = next
                                    settingsManager.accentColor = next
                                },
                                onSelectAccent = { picked ->
                                    currentAccentColor = picked
                                    settingsManager.accentColor = picked
                                },
                                onOpenWallpaperPicker = {
                                    isWallpaperGalleryOpen = true
                                },
                                onClose = { navController.popBackStack() }
                            )

                            if (isWallpaperGalleryOpen) {
                                com.chroma.studio.chat.ui.components.ChatWallpaperGalleryModal(
                                    currentWallpaper = settingsManager.wallpaperType,
                                    currentDimmingAlpha = settingsManager.wallpaperDimming,
                                    currentCustomUri = settingsManager.customWallpaperUri,
                                    settingsManager = settingsManager,
                                    onSelectWallpaper = { pickedType, dim, customUri ->
                                        settingsManager.wallpaperType = pickedType
                                        settingsManager.wallpaperDimming = dim
                                        settingsManager.customWallpaperUri = customUri
                                        isWallpaperGalleryOpen = false
                                    },
                                    onClose = { isWallpaperGalleryOpen = false }
                                )
                            }
                        }
                    }

                    composable("settings") {
                        AuthenticatedRoute(navController, "Settings & Preferences") {
                            com.chroma.studio.ui.screens.AccountCenterScreen(
                                onNavigateToProfileIdentity = { navController.navigate("profile_identity") },
                                onNavigateToSecurity = { navController.navigate("security") },
                                onNavigateToPrivacy = { navController.navigate("privacy") },
                                onNavigateToNotifications = { navController.navigate("notifications") },
                                onNavigateToCallAudio = { navController.navigate("call_audio_settings") },
                                onNavigateToArchives = { navController.navigate("archives") },
                                onNavigateToActivityHistory = { navController.navigate("activity_history") },
                                onNavigateToAppearance = { navController.navigate("appearance_settings") },
                                onNavigateToPrivacyTerms = { navController.navigate("privacy_terms") },
                                onNavigateToSwitchLab = { navController.navigate("switch_lab") },
                                onNavigateToUpgradeToPro = { navController.navigate("upgrade_to_pro") },
                                onNavigateToCreatorInsights = { navController.navigate("creator_insights") },
                                onNavigateToReportsAppeals = { navController.navigate("reports_appeals") },
                                onSwitchAccountSelected = { handleSwitchAccount() },
                                onAddAccountClick = { handleSwitchAccount() },
                                onReplayAppTour = {
                                    navController.popBackStack("main", inclusive = false)
                                    coroutineScope.launch { pagerState.scrollToPage(0) }
                                    overlayTourStepIndex = 0
                                    isOverlayTourActive = true
                                },
                                onBack = { navController.popBackStack() },
                                onLogout = handleLogout
                            )
                        }
                    }

                    composable("upgrade_to_pro") {
                        AuthenticatedRoute(navController, "Oscellion Pro") {
                            com.chroma.studio.ui.screens.UpgradeToProScreen(
                                onBack = { navController.popBackStack() },
                                onNavigateToProfile = {
                                    navController.popBackStack()
                                    navigateToTab(4)
                                }
                            )
                        }
                    }

                    composable("switch_lab") {
                        com.chroma.studio.ui.components.SpringToggleShowcaseScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("creator_insights") {
                        AuthenticatedRoute(navController, "Creator Insights") {
                            com.chroma.studio.ui.screens.CreatorInsightsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenFlash = { fid ->
                                    navController.navigate("flash_feed?videoId=${android.net.Uri.encode(fid)}")
                                },
                                onOpenPost = { pid ->
                                    navController.navigate("post_detail/${android.net.Uri.encode(pid)}")
                                }
                            )
                        }
                    }

                    composable("reports_appeals") {
                        AuthenticatedRoute(navController, "Safety & Reports") {
                            com.chroma.studio.ui.screens.ReportsHistoryAndAppealsScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = "hashtag/{tag}",
                        arguments = listOf(androidx.navigation.navArgument("tag") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val rawTag = android.net.Uri.decode(backStackEntry.arguments?.getString("tag").orEmpty())
                        com.chroma.studio.ui.screens.HashtagFeedScreen(
                            rawTag = rawTag,
                            onBack = { navController.popBackStack() },
                            onOpenFlash = { fid -> navController.navigate("flash_feed?videoId=${android.net.Uri.encode(fid)}") },
                            onOpenPost = { pid -> navController.navigate("post_detail/${android.net.Uri.encode(pid)}") },
                            onCreateWithTag = { tag ->
                                flashInitialCaption = "#$tag "
                                navController.navigate("create_post/flash")
                            }
                        )
                    }

                    composable(
                        route = "audio_detail/{trackId}",
                        arguments = listOf(androidx.navigation.navArgument("trackId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val trackId = android.net.Uri.decode(backStackEntry.arguments?.getString("trackId").orEmpty())
                        com.chroma.studio.ui.components.AudioDetailModal(
                            trackId = trackId,
                            onDismiss = { navController.popBackStack() },
                            onUseAudio = { track ->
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
                                navController.popBackStack()
                                navController.navigate("create_post/flash")
                            },
                            onFlashClick = { clicked ->
                                navController.popBackStack()
                                navController.navigate("flash_feed?videoId=${android.net.Uri.encode(clicked.id)}")
                            },
                            onPostClick = { clicked ->
                                navController.popBackStack()
                                navController.navigate("post_detail/${android.net.Uri.encode(clicked.id)}")
                            }
                        )
                    }

                    composable("profile_identity") {
                        AuthenticatedRoute(navController, "Profile Identity") {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val activeSaved = com.chroma.studio.data.SavedAccountManager.getSavedAccounts(this@HomeActivity).firstOrNull()
                            val activeUid = auth.currentUser?.uid ?: activeSaved?.uid
                            if (activeUid != null) {
                                var profile by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.chroma.studio.model.UserProfile?>(null) }
                                var works by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<com.chroma.studio.model.DiscoverPost>>(emptyList()) }
                                val discoverVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.DiscoverViewModel>()

                                androidx.compose.runtime.LaunchedEffect(activeUid) {
                                    val fetched = discoverVm.repository.getUserProfile(activeUid)
                                    profile = fetched ?: com.chroma.studio.model.UserProfile(
                                        uid = activeUid,
                                        username = activeSaved?.username ?: "creator",
                                        displayName = activeSaved?.displayName ?: "Studio Creator"
                                    )
                                    works = discoverVm.repository.getWorksByUser(activeUid)
                                }

                                if (profile != null) {
                                    com.chroma.studio.ui.screens.ProfileIdentityScreen(
                                        profile = profile!!,
                                        works = works,
                                        onSave = { updatedProfile ->
                                            val res = discoverVm.updateUserProfile(updatedProfile)
                                            if (res.isSuccess) {
                                                profile = updatedProfile
                                                com.chroma.studio.data.SavedAccountManager.saveFromProfile(this@HomeActivity, updatedProfile)
                                                com.chroma.studio.ui.components.OscellionLuxuryBrandController.updateForProfileIfCurrentUser(
                                                    this@HomeActivity,
                                                    updatedProfile
                                                )
                                            }
                                            res
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                        OscellionLoadingSpinner()
                                    }
                                }
                            } else {
                                androidx.compose.foundation.layout.Column(
                                    modifier = androidx.compose.ui.Modifier.fillMaxSize().padding(24.dp),
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Sign in to edit Profile & Identity",
                                        fontSize = 17.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                    )
                                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(12.dp))
                                    androidx.compose.material3.Button(onClick = { navController.navigate("login") }) {
                                        Text("Sign In")
                                    }
                                }
                            }
                        }
                    }

                    composable("security") {
                        AuthenticatedRoute(navController, "Security") {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val activeSaved = com.chroma.studio.data.SavedAccountManager.getSavedAccounts(this@HomeActivity).firstOrNull()
                            val activeUid = auth.currentUser?.uid ?: activeSaved?.uid
                            if (activeUid != null) {
                                var profile by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.chroma.studio.model.UserProfile?>(null) }
                                val discoverVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.DiscoverViewModel>()

                                androidx.compose.runtime.LaunchedEffect(activeUid) {
                                    val fetched = discoverVm.repository.getUserProfile(activeUid)
                                    profile = fetched ?: com.chroma.studio.model.UserProfile(
                                        uid = activeUid,
                                        username = activeSaved?.username ?: "creator",
                                        displayName = activeSaved?.displayName ?: "Studio Creator"
                                    )
                                }
                                if (profile != null) {
                                    com.chroma.studio.ui.screens.SecurityScreen(
                                        profile = profile!!,
                                        onSave = { updatedProfile ->
                                            discoverVm.viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                val res = discoverVm.repository.updateUserFieldsSafe(
                                                    updatedProfile.uid,
                                                    mapOf("unrecognizedLoginsEnabled" to updatedProfile.unrecognizedLoginsEnabled)
                                                )
                                                if (res.isFailure) {
                                                    android.util.Log.e("HomeActivity", "Failed to update profile", res.exceptionOrNull())
                                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                        com.chroma.studio.ui.components.ToastManager.showToast(
                                                            res.exceptionOrNull()?.localizedMessage ?: "Failed to update security settings"
                                                        )
                                                    }
                                                }
                                            }
                                            navController.popBackStack()
                                        },
                                        onBack = { navController.popBackStack() },
                                        onAccountDeleted = handleLogout
                                    )
                                }
                            }
                        }
                    }

                    composable("privacy") {
                        AuthenticatedRoute(navController, "Privacy") {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val activeSaved = com.chroma.studio.data.SavedAccountManager.getSavedAccounts(this@HomeActivity).firstOrNull()
                            val activeUid = auth.currentUser?.uid ?: activeSaved?.uid
                            if (activeUid != null) {
                                var profile by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.chroma.studio.model.UserProfile?>(null) }
                                val discoverVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.DiscoverViewModel>()

                                androidx.compose.runtime.LaunchedEffect(activeUid) {
                                    val fetched = discoverVm.repository.getUserProfile(activeUid)
                                    profile = fetched ?: com.chroma.studio.model.UserProfile(
                                        uid = activeUid,
                                        username = activeSaved?.username ?: "creator",
                                        displayName = activeSaved?.displayName ?: "Studio Creator"
                                    )
                                }
                                if (profile != null) {
                                    com.chroma.studio.ui.screens.PrivacyScreen(
                                        profile = profile!!,
                                        onSave = { updatedProfile ->
                                            discoverVm.viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                val res = discoverVm.repository.updateUserFieldsSafe(
                                                    updatedProfile.uid,
                                                    mapOf(
                                                        "privateAccount" to updatedProfile.isPrivateAccount,
                                                        "isPrivateAccount" to updatedProfile.isPrivateAccount,
                                                        "allowTagging" to updatedProfile.allowTagging,
                                                        "showOnlineStatus" to updatedProfile.showOnlineStatus,
                                                        "sendReadReceipts" to updatedProfile.sendReadReceipts,
                                                        "showTypingIndicators" to updatedProfile.showTypingIndicators
                                                    )
                                                )
                                                // Propagate authorIsPrivate across user's recent works, flashes, and stories
                                                try {
                                                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                    listOf("community_works" to "creatorId", "flash_videos" to "creatorId", "stories" to "userId").forEach { (colName, field) ->
                                                        val snap = db.collection(colName).whereEqualTo(field, updatedProfile.uid).limit(100).get().await()
                                                        snap.documents.chunked(200).forEach { chunk ->
                                                            val b = db.batch()
                                                            chunk.forEach { doc -> b.update(doc.reference, "authorIsPrivate", updatedProfile.isPrivateAccount) }
                                                            b.commit().await()
                                                        }
                                                    }
                                                } catch (_: Exception) {}
                                                if (res.isFailure) {
                                                    android.util.Log.e("HomeActivity", "Failed to update profile", res.exceptionOrNull())
                                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                        com.chroma.studio.ui.components.ToastManager.showToast(
                                                            res.exceptionOrNull()?.localizedMessage ?: "Failed to update privacy settings"
                                                        )
                                                    }
                                                }
                                            }
                                            navController.popBackStack()
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    composable("notifications_feed") {
                        AuthenticatedRoute(navController, "Notifications") {
                            com.chroma.studio.ui.screens.NotificationsFeedScreen(
                                onBack = { navController.popBackStack() },
                                onNavigateToSettings = { navController.navigate("notifications") },
                                onNavigateToProfile = { userId -> navController.navigate("userProfile/$userId") },
                                onNavigateToChat = { roomId -> navController.navigate("chat/$roomId") },
                                onNavigateToPost = { postId, authorId ->
                                    if (!authorId.isNullOrBlank()) navController.navigate("userProfile/$authorId?postId=$postId")
                                    else navController.navigate("flash_feed")
                                },
                                onNavigateToProject = { draftId ->
                                    if (!draftId.isNullOrBlank()) navController.navigate("flash_video_editor?draftId=$draftId")
                                    else navController.navigate("flash_projects_hub")
                                }
                            )
                        }
                    }

                    composable("notifications") {
                        AuthenticatedRoute(navController, "Notifications Settings") {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val currentUser = auth.currentUser
                            if (currentUser != null) {
                                var profile by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.chroma.studio.model.UserProfile?>(null) }
                                val discoverVm = androidx.lifecycle.viewmodel.compose.viewModel<com.chroma.studio.viewmodel.DiscoverViewModel>()

                                androidx.compose.runtime.LaunchedEffect(currentUser.uid) {
                                    profile = discoverVm.repository.getUserProfile(currentUser.uid)
                                }
                                if (profile != null) {
                                    com.chroma.studio.ui.screens.NotificationsSettingsScreen(
                                        profile = profile!!,
                                        onSave = { updatedProfile ->
                                            discoverVm.viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                val notifPrefs = getSharedPreferences("oscellion_notif_prefs", android.content.Context.MODE_PRIVATE)
                                                val res = discoverVm.repository.updateUserFieldsSafe(
                                                    updatedProfile.uid,
                                                    mapOf(
                                                        "pushNotificationsEnabled" to updatedProfile.pushNotificationsEnabled,
                                                        "emailNotificationsEnabled" to updatedProfile.emailNotificationsEnabled,
                                                        "quietModeEnabled" to updatedProfile.quietModeEnabled,
                                                        "notifLikes" to notifPrefs.getBoolean("notif_likes", true),
                                                        "notifComments" to notifPrefs.getBoolean("notif_comments", true),
                                                        "notifFollows" to notifPrefs.getBoolean("notif_follows", true),
                                                        "notifMentions" to notifPrefs.getBoolean("notif_mentions", true),
                                                        "notifRemixes" to notifPrefs.getBoolean("notif_remixes", true),
                                                        "notifDrops" to notifPrefs.getBoolean("notif_drops", true),
                                                        "notifProjectCollab" to notifPrefs.getBoolean("notif_project_collab", true)
                                                    )
                                                )
                                                if (res.isFailure) {
                                                    android.util.Log.e("HomeActivity", "Failed to update profile", res.exceptionOrNull())
                                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                        com.chroma.studio.ui.components.ToastManager.showToast(
                                                            res.exceptionOrNull()?.localizedMessage ?: "Failed to update notification settings"
                                                        )
                                                    }
                                                }
                                            }
                                            navController.popBackStack()
                                        },
                                        onBack = { navController.popBackStack() },
                                        onOpenCallAudioSettings = { navController.navigate("call_audio_settings") }
                                    )
                                }
                            }
                        }
                    }

                    composable("call_audio_settings") {
                        AuthenticatedRoute(navController, "Callertune & Ringtone") {
                            com.chroma.studio.ui.screens.CallAudioSettingsScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable("archives") {
                        AuthenticatedRoute(navController, "Archives") {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val currentUser = auth.currentUser
                            if (currentUser != null) {
                                com.chroma.studio.ui.screens.ArchivesScreen(
                                    userId = currentUser.uid,
                                    discoverVm = this@HomeActivity.discoverVm,
                                    repository = vm.repository,
                                    onBack = { navController.popBackStack() },
                                    onRequireLogin = { navController.navigate("login") },
                                    onOpenProfile = { uid -> navController.navigate("userProfile/$uid") },
                                    onOpenPost = { postId -> navController.navigate("post_detail/${android.net.Uri.encode(postId)}") },
                                    onOpenFlash = { flashId -> navController.navigate("flash_feed?videoId=${android.net.Uri.encode(flashId)}") },
                                    onDownloadWork = onDownloadCommunityPost,
                                    onRemixWork = onRemixCommunityPost
                                )
                            }
                        }
                    }

                    composable("activity_history") {
                        AuthenticatedRoute(navController, "Activity History") {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val currentUser = auth.currentUser
                            if (currentUser != null) {
                                com.chroma.studio.ui.screens.ActivityHistoryScreen(
                                    userId = currentUser.uid,
                                    discoverVm = this@HomeActivity.discoverVm,
                                    repository = vm.repository,
                                    onBack = { navController.popBackStack() },
                                    onRequireLogin = { navController.navigate("login") },
                                    onNavigateToUser = { targetUserId -> navController.navigate("userProfile/$targetUserId") },
                                    onNavigateToPost = { postId, authorId ->
                                        if (!authorId.isNullOrBlank()) {
                                            navController.navigate("userProfile/$authorId?postId=$postId")
                                        } else {
                                            navController.navigate("flash_feed")
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // ── Flash Upload Flow Routes ──────────────────────────────────────
                    composable("flash_remix_camera") {
                        AuthenticatedRoute(navController, "Flash Remix Camera") {
                            val sourceVideo = pendingFlashRemixSource
                            val preparedAudio = preparedFlashRemixAudio
                            val remixCfg = com.chroma.studio.data.FlashRemixHandoffStore.peek()
                            if (sourceVideo == null || (preparedAudio == null && remixCfg == null)) {
                                androidx.compose.runtime.LaunchedEffect(Unit) { navController.popBackStack() }
                                return@AuthenticatedRoute
                            }
                            com.chroma.studio.chat.ui.components.IosCameraScreen(
                                initialMode = com.chroma.studio.chat.ui.components.IosCameraMode.VIDEO,
                                lockToVideoMode = true,
                                presetAudioUri = if (remixCfg?.mode?.isVisualComposite == true) null else preparedAudio?.localAudioUri,
                                presetAudioLabel = preparedAudio?.label ?: remixCfg?.sourceMusicLabel,
                                presetAudioStartMs = preparedAudio?.startMs ?: 0L,
                                presetAudioDurationMs = preparedAudio?.durationMs ?: 0L,
                                muxPresetAudioIntoOutput = remixCfg == null || !remixCfg.mode.isVisualComposite,
                                remixConfig = remixCfg,
                                onUpdateRemixConfig = { updated ->
                                    com.chroma.studio.data.FlashRemixHandoffStore.set(updated)
                                },
                                initialCaption = "",
                                autoDismissOnCapture = false,
                                onDismiss = {
                                    preparedFlashRemixAudio = null
                                    pendingFlashRemixSource = null
                                    flashRemixPostId = null
                                    flashRemixAuthorUsername = null
                                    com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                    navController.popBackStack()
                                },
                                onPhotoCaptured = { _, _ -> },
                                onVideoCaptured = { capturedUri, enteredCaption ->
                                    val activeCfg = com.chroma.studio.data.FlashRemixHandoffStore.peek()
                                    flashPickerVideoUri = capturedUri
                                    flashMediaType = FlashMediaType.VIDEO
                                    flashImportedMediaUris = listOf(capturedUri)
                                    flashRemixPostId = sourceVideo.id
                                    flashRemixAuthorUsername = sourceVideo.authorUsername
                                    flashInitialCaption = enteredCaption.orEmpty()
                                    if (activeCfg != null && activeCfg.mode.isVisualComposite) {
                                        com.chroma.studio.data.PendingMusicHandoff.set(null)
                                        preparedFlashRemixAudio = null
                                        pendingFlashRemixSource = null
                                        navController.navigate("flash_video_editor") {
                                            popUpTo("flash_remix_camera") { inclusive = true }
                                        }
                                    } else {
                                        com.chroma.studio.data.FlashRemixHandoffStore.set(
                                            com.chroma.studio.model.FlashRemixConfig(
                                                sourcePostId = sourceVideo.id,
                                                sourceVideoUrl = sourceVideo.videoUrl,
                                                sourceLocalVideoUri = "",
                                                sourceDurationMs = sourceVideo.duration,
                                                sourceHasAudio = true,
                                                sourceAuthorId = sourceVideo.creatorId,
                                                sourceAuthorUsername = sourceVideo.authorUsername.ifBlank { sourceVideo.authorDisplayName },
                                                sourceAuthorDisplayName = sourceVideo.authorDisplayName,
                                                sourceAuthorAvatar = sourceVideo.authorAvatarUrl.takeIf { it.isNotBlank() },
                                                sourceThumbnailUrl = sourceVideo.thumbnailUrl,
                                                sourceMusicLabel = preparedAudio?.label.orEmpty(),
                                                mode = com.chroma.studio.model.FlashRemixMode.AUDIO_ONLY
                                            )
                                        )
                                        com.chroma.studio.data.PendingMusicHandoff.set(preparedAudio?.attachedMusic)
                                        preparedFlashRemixAudio = null
                                        pendingFlashRemixSource = null
                                        navController.navigate("create_post/flash") {
                                            popUpTo("flash_remix_camera") { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    composable("flash_picker") {
                        AuthenticatedRoute(navController, "Flash Video") {
                            androidx.compose.runtime.LaunchedEffect(Unit) {
                                navController.navigate("create_post/flash") {
                                    popUpTo("flash_picker") { inclusive = true }
                                }
                            }
                        }
                    }

                    composable(
                        route = "flash_video_editor?draftId={draftId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("draftId") {
                                type = androidx.navigation.NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val draftId = backStackEntry.arguments?.getString("draftId")
                        val draft = draftId?.let { com.chroma.studio.data.DraftPostRepository(this@HomeActivity).getDraftById(it) }
                        val flashDraft = draftId?.let { id -> flashVm.drafts.value.find { it.id == id } }
                        // Latch template handoff & initial URIs to this backStackEntry so consuming VideoTemplateHandoffStore
                        // inside FinalCutProVideoEditorScreen does not wipe peek() on the next recomposition and blank out the route.
                        val latchedTemplate = androidx.compose.runtime.remember(backStackEntry.id) {
                            com.chroma.studio.data.VideoTemplateHandoffStore.peek()
                        }
                        val latchedRemixConfig = androidx.compose.runtime.remember(backStackEntry.id) {
                            com.chroma.studio.data.FlashRemixHandoffStore.peekForEntry(backStackEntry.id)
                        }
                        val toLoadUris = androidx.compose.runtime.remember(backStackEntry.id, draftId, latchedTemplate) {
                            when {
                                latchedTemplate != null && latchedTemplate.selections.isNotEmpty() ->
                                    latchedTemplate.selections.map { Uri.parse(it.uriString) }
                                flashImportedMediaUris.isNotEmpty() -> flashImportedMediaUris
                                else -> {
                                    val singleUri = draft?.videoUri?.let { Uri.parse(it) }
                                        ?: flashDraft?.localUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                                        ?: flashPickerVideoUri
                                    if (singleUri != null) listOf(singleUri) else emptyList()
                                }
                            }
                        }
                        val uri = toLoadUris.firstOrNull()
                        if (uri == null) {
                            androidx.compose.runtime.LaunchedEffect(Unit) {
                                navController.navigate("flash_projects_hub") {
                                    popUpTo("flash_video_editor?draftId={draftId}") { inclusive = true }
                                }
                            }
                            return@composable
                        }

                        // Unified Single Video Editor for ALL video editing (single & multi-clip)
                        com.chroma.studio.ui.screens.FinalCutProVideoEditorScreen(
                            initialUri = uri,
                            initialUris = toLoadUris,
                            draftId = draftId,
                            initialTemplateHandoff = latchedTemplate,
                            initialRemixConfig = if (latchedTemplate != null) null else latchedRemixConfig,
                            remixedFromAuthorUsername = if (latchedTemplate != null) null else (latchedRemixConfig?.sourceAuthorUsername ?: flashRemixAuthorUsername),
                            onDone = { startMs, endMs, clips ->
                                com.chroma.studio.data.VideoTemplateHandoffStore.clear()
                                flashImportedMediaUris = emptyList()
                                flashTrimStart = startMs
                                flashTrimEnd = endMs
                                flashPickerVideoUri = clips.firstOrNull() ?: uri
                                activePostDraftId = draftId ?: activePostDraftId
                                flashOpenAtDetails = true
                                flashFilterName = "None"
                                flashBrightness = 0f
                                flashContrast = 1f
                                flashSaturation = 1f
                                flashHue = 0f
                                flashThumbnail = null
                                val targetRoute = if (!activePostDraftId.isNullOrBlank()) {
                                    "create_post/flash?draftId=$activePostDraftId"
                                } else {
                                    "create_post/flash"
                                }
                                navController.navigate(targetRoute) {
                                    popUpTo("flash_video_editor?draftId={draftId}") { inclusive = true }
                                }
                            },
                            onBack = {
                                com.chroma.studio.data.VideoTemplateHandoffStore.clear()
                                com.chroma.studio.data.ActiveRestrictedTemplateSessionStore.clear()
                                com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                flashRemixPostId = null
                                flashRemixAuthorUsername = null
                                flashImportedMediaUris = emptyList()
                                flashPickerVideoUri = null
                                if (!navController.popBackStack()) {
                                    navController.navigate("main") { popUpTo(0) { inclusive = true } }
                                }
                            }
                        )
                    }

                    composable("flash_photo_editor") {
                        val uris = flashPickerPhotoUris.takeIf { it.isNotEmpty() }
                            ?: flashImportedMediaUris.takeIf { it.isNotEmpty() }
                        if (uris == null) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { navController.popBackStack() }
                            return@composable
                        }
                        val photoUri = uris.first()
                        PostStudioScreen(
                            initialPhotoUri = photoUri,
                            initialPhotoUris = uris,
                            exportButtonLabel = "Done",
                            onExportSuccess = { savedUri ->
                                flashPickerPhotoUris = listOf(savedUri)
                                flashImportedMediaUris = listOf(savedUri)
                                navController.popBackStack()
                            },
                            onExportAllSuccess = { allSaved ->
                                flashPickerPhotoUris = allSaved
                                flashImportedMediaUris = allSaved
                                navController.popBackStack()
                            },
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(
                        route = "image_editor?uri={uri}",
                        arguments = listOf(
                            androidx.navigation.navArgument("uri") {
                                type = androidx.navigation.NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val uriStr = backStackEntry.arguments?.getString("uri")
                        val photoUri = uriStr?.let { Uri.parse(Uri.decode(it)) }
                            ?: flashPickerPhotoUris.firstOrNull()
                            ?: flashImportedMediaUris.firstOrNull()
                        if (photoUri == null) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { navController.popBackStack() }
                            return@composable
                        }

                        PostStudioScreen(
                            initialPhotoUri = photoUri,
                            exportButtonLabel = "Done",
                            onExportSuccess = { savedUri ->
                                flashPickerPhotoUris = listOf(savedUri)
                                flashImportedMediaUris = listOf(savedUri)
                                navController.popBackStack()
                            },
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("flash_post") {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            navController.navigate("create_post/flash") {
                                popUpTo("flash_post") { inclusive = true }
                            }
                        }
                    }

                    composable("trash") {
                        com.chroma.studio.ui.screens.TrashScreen(
                            deletedWorks = vm.deletedWorks,
                            selectedWorkIds = vm.trashSelectedWorkIds,
                            selectionMode = vm.trashSelectionMode,
                            onToggleSelection = { id -> vm.toggleTrashSelection(id) },
                            onSelectAll = { vm.selectAllTrash() },
                            onClearSelection = { vm.clearTrashSelection() },
                            onDeleteSelected = { vm.permanentDeleteTrashSelected() },
                            onRestoreSelected = { vm.restoreTrashSelected() },
                            onEmptyTrash = { vm.emptyTrash() },
                            repository = vm.repository,
                            onRestore = { id -> vm.restore(id) },
                            onPermanentDelete = { id -> vm.permanentDelete(id) },
                            onBack = { navController.popBackStack() },
                            onRefresh = { vm.refresh() }
                        )
                    }
                    composable(
                        route = "userProfile/{userId}?postId={postId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("userId") { type = androidx.navigation.NavType.StringType },
                            androidx.navigation.navArgument("postId") { type = androidx.navigation.NavType.StringType; nullable = true }
                        )
                    ) { backStackEntry ->
                        val userId = backStackEntry.arguments?.getString("userId") ?: return@composable
                        val postId = backStackEntry.arguments?.getString("postId")

                        com.chroma.studio.ui.screens.UserProfileScreen(
                            userId = userId,
                            initialPostId = postId,
                            repository = vm.repository,
                            chatViewModel = chatVm,
                            storyViewModel = storyVm,
                            discoverViewModel = this@HomeActivity.discoverVm,
                            onRequireLogin = { navController.navigate("login") },
                            onLogout = handleLogout,
                            onNavigateToChat = { otherUserId ->
                                chatVm.startChat(otherUserId) { roomId ->
                                    navController.navigate("chat/$roomId") {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onNavigateToEditProfile = { navController.navigate("profile_identity") },
                            onNavigateToSettings = { navController.navigate("settings") },
                            onNavigateToUpgradeToPro = { navController.navigate("upgrade_to_pro") },
                            onDownloadWork = onDownloadCommunityPost,
                            onNavigateToUserList = { targetUserId, type ->
                                navController.navigate("user_list/$targetUserId/$type")
                            },
                            onRemixWork = onRemixCommunityPost,
                            onNavigateToOriginal = { authorId, origPostId ->
                                if (!origPostId.isNullOrBlank()) {
                                    navController.navigate("userProfile/$authorId?postId=$origPostId")
                                } else {
                                    navController.navigate("userProfile/$authorId")
                                }
                            },
                            onNavigateToCreateStory = { maybeUri ->
                                storyInitialPhotoUri = maybeUri
                                if (maybeUri != null) {
                                    navController.navigate("story_editor")
                                } else {
                                    navController.navigate("create_text_status")
                                }
                            },
                            onStoryViewerChange = { isProfileStoryViewerActive = it },
                            onOpenQrScanner = { navController.navigate("qr_scanner") },
                            onOpenFlashVideo = { videoId ->
                                navController.navigate("flash_feed?videoId=${android.net.Uri.encode(videoId)}")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = "post_detail/{postId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("postId") {
                                type = androidx.navigation.NavType.StringType
                            }
                        )
                    ) { backStackEntry ->
                        val rawPostId = backStackEntry.arguments?.getString("postId") ?: return@composable
                        val postId = android.net.Uri.decode(rawPostId)
                        com.chroma.studio.ui.screens.PostDetailDeepLinkScreen(
                            postId = postId,
                            repository = vm.repository,
                            discoverViewModel = this@HomeActivity.discoverVm,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navigateToTab(0)
                                }
                            },
                            onAuthorClick = { uid ->
                                navController.navigate("userProfile/$uid")
                            },
                            onDownloadWork = onDownloadCommunityPost,
                            onRemixWork = onRemixCommunityPost,
                            onNavigateToOriginal = { authorId, origPostId ->
                                if (origPostId.isNotBlank()) {
                                    navController.navigate("post_detail/${android.net.Uri.encode(origPostId)}")
                                } else {
                                    navController.navigate("userProfile/$authorId")
                                }
                            },
                            onOpenFlashReel = { flashId ->
                                navController.navigate("flash_feed?videoId=${android.net.Uri.encode(flashId)}") {
                                    launchSingleTop = true
                                }
                            },
                            onRequireLogin = { navController.navigate("login") }
                        )
                    }
                    composable(
                        route = "user_profile/{userId}",
                        arguments = listOf(androidx.navigation.navArgument("userId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val userId = backStackEntry.arguments?.getString("userId") ?: return@composable
                        androidx.compose.runtime.LaunchedEffect(userId) {
                            navController.navigate("userProfile/$userId") {
                                popUpTo("user_profile/{userId}") { inclusive = true }
                            }
                        }
                    }
                    composable(
                        route = "chat/{roomId}",
                        arguments = listOf(androidx.navigation.navArgument("roomId") { type = androidx.navigation.NavType.StringType }),
                        enterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(350)) },
                        exitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(350)) },
                        popEnterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(350)) },
                        popExitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(350)) }
                    ) { backStackEntry ->
                        AuthenticatedRoute(navController, "Chat & Messages") {
                            val roomId = backStackEntry.arguments?.getString("roomId") ?: return@AuthenticatedRoute
                            val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                            androidx.compose.runtime.LaunchedEffect(currentUid) {
                                if (currentUid != null) {
                                    chatVm.reloadForUser(currentUid)
                                }
                            }
                            com.chroma.studio.chat.ChatScreen(
                                roomId = roomId,
                                initialRoomId = roomId,
                                chatViewModel = chatVm,
                                storyViewModel = storyVm,
                                onBack = { navController.popBackStack() },
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToUserProfile = { userId -> navController.navigate("userProfile/$userId") },
                                onNavigateToGroupInfo = { rId -> navController.navigate("group_info/$rId") },
                                onInsideChatChange = { isInsideChatTab = it },
                                onNavigateToFlashFeed = { videoId ->
                                    navController.navigate("flash_feed?videoId=$videoId")
                                }
                            )
                        }
                    }

                    composable(
                        route = "group_info/{roomId}",
                        arguments = listOf(androidx.navigation.navArgument("roomId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        AuthenticatedRoute(navController, "Group Info") {
                            val roomId = backStackEntry.arguments?.getString("roomId") ?: return@AuthenticatedRoute
                            com.chroma.studio.ui.screens.GroupInfoScreen(
                                chatViewModel = chatVm,
                                roomId = roomId,
                                onBack = { navController.popBackStack() },
                                onNavigateToProfile = { userId -> navController.navigate("userProfile/$userId") }
                            )
                        }
                    }

                    composable("create_group") {
                        AuthenticatedRoute(navController, "Create Group") {
                            com.chroma.studio.ui.screens.CreateGroupScreen(
                                chatViewModel = chatVm,
                                onBack = { navController.popBackStack() },
                                onGroupCreated = { roomId ->
                                    navController.popBackStack()
                                    navController.navigate("chat/$roomId")
                                }
                            )
                        }
                    }

                    composable(
                        route = "user_list/{userId}/{type}",
                        arguments = listOf(
                            androidx.navigation.navArgument("userId") { type = androidx.navigation.NavType.StringType },
                            androidx.navigation.navArgument("type") { type = androidx.navigation.NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val userId = backStackEntry.arguments?.getString("userId") ?: return@composable
                        val type = backStackEntry.arguments?.getString("type") ?: "followers"
                        com.chroma.studio.ui.screens.UserListScreen(
                            userId = userId,
                            type = type,
                            discoverVm = this@HomeActivity.discoverVm,
                            onNavigateToUser = { uid -> navController.navigate("userProfile/$uid") },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("qr_scanner") {
                        com.chroma.studio.ui.screens.QrProfileScannerScreen(
                            onNavigateToProfile = { targetUid ->
                                navController.navigate("userProfile/$targetUid") {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToChat = { targetUid ->
                                chatVm.startChat(targetUid) { roomId ->
                                    navController.navigate("chat/$roomId") {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("story_editor") {
                        AuthenticatedRoute(navController, "Story Editor") {
                            val onlyFriends: List<String> by storyVm.onlyFriendsIds.collectAsState()
                            val activityContext = androidx.compose.ui.platform.LocalContext.current
                            com.chroma.studio.ui.storystudio.StoryStudioScreen(
                                initialPhotoUri = storyInitialPhotoUri,
                                onNavigateBack = {
                                    storyInitialPhotoUri = null
                                    navController.popBackStack()
                                },
                                onPublishStory = { renderedSlides, audience ->
                                    val isCloseFriends = audience == com.chroma.studio.ui.storystudio.StoryAudience.CLOSE_FRIENDS
                                    val audienceType = if (isCloseFriends) "only_friends" else "public"
                                    val customIds = if (isCloseFriends) onlyFriends else emptyList()
                                    storyVm.uploadStorySlides(
                                        context = activityContext,
                                        slides = renderedSlides,
                                        audienceType = audienceType,
                                        customAudienceIds = customIds
                                    )
                                    storyInitialPhotoUri = null
                                    navController.popBackStack()
                                    com.chroma.studio.ui.components.ToastManager.showToast(
                                        if (isCloseFriends) "Sharing with Close Friends..." else "Sharing your story..."
                                    )
                                }
                            )
                        }
                    }

                    composable("create_text_status") {
                        AuthenticatedRoute(navController, "Story Status") {
                            com.chroma.studio.ui.screens.StoryEditorScreen(
                                storyViewModel = storyVm,
                                initialBackgroundUri = storyInitialPhotoUri,
                                initialText = storyInitialText,
                                onNavigateBack = {
                                    storyInitialPhotoUri = null
                                    storyInitialText = ""
                                    navController.popBackStack()
                                },
                                onStoryPosted = {
                                    storyInitialPhotoUri = null
                                    storyInitialText = ""
                                    navController.popBackStack()
                                    com.chroma.studio.ui.components.ToastManager.showToast("Story published! 🌟")
                                }
                            )
                        }
                    }
                }
            }
            remixEntryTargetVideo?.let { targetVideo ->
                com.chroma.studio.ui.components.FlashRemixEntrySheet(
                    sourceVideo = targetVideo,
                    onStartVisualRemix = { remixCfg, _ ->
                        remixEntryTargetVideo = null
                        com.chroma.studio.data.FlashRemixHandoffStore.set(remixCfg)
                        pendingFlashRemixSource = targetVideo
                        flashRemixPostId = targetVideo.id
                        flashRemixAuthorUsername = targetVideo.authorUsername
                        navController.navigate("flash_remix_camera")
                    },
                    onStartAudioRemix = {
                        remixEntryTargetVideo = null
                        com.chroma.studio.data.FlashRemixHandoffStore.clear()
                        if (!isPreparingRemixAudio) {
                            remixPrepJob?.cancel()
                            pendingFlashRemixSource = targetVideo
                            isPreparingRemixAudio = true
                            remixPrepJob = coroutineScope.launch {
                                val prepared = com.chroma.studio.utils.VideoProcessor.prepareFlashRemixAudio(
                                    context = this@HomeActivity,
                                    video = targetVideo
                                )
                                isPreparingRemixAudio = false
                                if (prepared != null) {
                                    preparedFlashRemixAudio = prepared
                                    navController.navigate("flash_remix_camera")
                                } else {
                                    pendingFlashRemixSource = null
                                    com.chroma.studio.ui.components.ToastManager.showToast(
                                        "This Flash video has no audio track to remix"
                                    )
                                }
                            }
                        }
                    },
                    onViewExistingRemixes = {
                        remixEntryTargetVideo = null
                        viewRemixesTargetVideo = targetVideo
                    },
                    onDismiss = { remixEntryTargetVideo = null }
                )
            }
            viewRemixesTargetVideo?.let { sourceForGrid ->
                com.chroma.studio.ui.components.FlashRemixesSheet(
                    sourceVideo = sourceForGrid,
                    onSelectRemix = { rmx ->
                        viewRemixesTargetVideo = null
                        flashVm.addOptimisticFlash(rmx)
                        navController.navigate("flash_feed?videoId=${android.net.Uri.encode(rmx.id)}")
                    },
                    onRemixNow = {
                        viewRemixesTargetVideo = null
                        remixEntryTargetVideo = sourceForGrid
                    },
                    onDismiss = { viewRemixesTargetVideo = null }
                )
            }
            if (isPreparingRemixAudio) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.65f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                        color = androidx.compose.ui.graphics.Color(0xFF16161C),
                        border = androidx.compose.foundation.BorderStroke(
                            0.75.dp,
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = androidx.compose.ui.graphics.Color(0xFF0A84FF),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Preparing original audio…",
                                color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 14.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = {
                                    remixPrepJob?.cancel()
                                    remixPrepJob = null
                                    isPreparingRemixAudio = false
                                    pendingFlashRemixSource = null
                                }
                            ) {
                                Text(
                                    text = "Cancel",
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
            remixTargetPost?.let { targetPost ->
                com.chroma.studio.ui.components.RemixQuoteRepostSheet(
                    post = targetPost,
                    onDismiss = { remixTargetPost = null },
                    onRepostSuccess = { remixedPost ->
                        remixTargetPost = null
                        discoverVm.addOptimisticPost(remixedPost)
                        if (remixedPost.postType == "video" || !remixedPost.videoUrl.isNullOrBlank()) {
                            flashVm.ensureFlashInFeed(remixedPost.id, remixedPost)
                        }
                        com.chroma.studio.ui.components.ToastManager.showToast("Remix reposted to community!")
                    }
                )
            }
            com.chroma.studio.ui.components.ChromaToastHost()
            com.chroma.studio.ui.components.IosDynamicIslandHost(isNotchMode = false)
            com.chroma.studio.ui.components.ChromaInAppBrowserHost()

            // ── Global WebRTC Incoming & Active Apple Call Routing ──
            // • On a Chat route/tab -> full-screen AppleIncomingCallScreen
            // • On other screens/tabs -> compact Dynamic Island pop-up notification (tap to expand)
            val rtcIncomingCall by chatVm.incomingCall.collectAsState()
            val rtcActiveCall by chatVm.activeCall.collectAsState()
            val rtcCallState by chatVm.callState.collectAsState()
            val rtcIsCaller by chatVm.isCaller.collectAsState()
            val chatProfiles by chatVm.userProfiles.collectAsState()

            var pendingAnswerCall by remember { mutableStateOf<com.chroma.studio.webrtc.CallModel?>(null) }
            var expandedIncomingCallId by remember { mutableStateOf<String?>(null) }
            var appleActiveCallSession by remember { mutableStateOf<com.chroma.studio.webrtc.CallModel?>(null) }

            val isUserOnChatScreen =
                currentRoute == "chat" ||
                fullRoute == "chat/{roomId}" ||
                fullRoute.startsWith("chat/") ||
                fullRoute.startsWith("group_info") ||
                ((currentRoute == "main" || currentRoute == null) && pagerState.currentPage == 3)

            val callPowerMgr = remember {
                getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            }
            val callKeyguardMgr = remember {
                getSystemService(android.content.Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            }
            val isCallScreenInteractive = callPowerMgr?.isInteractive ?: true
            val isCallDeviceLocked = callKeyguardMgr?.isKeyguardLocked ?: false

            val presentationMode = com.chroma.studio.webrtc.resolveIncomingCallPresentation(
                isAppForeground = isHomeResumed,
                isScreenInteractive = isCallScreenInteractive,
                isDeviceLocked = isCallDeviceLocked,
                isOnChatScreen = isUserOnChatScreen
            )

            fun proceedAnswerIncomingCall(call: com.chroma.studio.webrtc.CallModel) {
                try {
                    com.chroma.studio.webrtc.CallRingtoneController.stop(call.id)
                    com.chroma.studio.ui.components.DynamicIslandManager.dismissIncomingCall(call.id)
                    appleActiveCallSession = call
                    expandedIncomingCallId = null
                    chatVm.initializeCallManager(this@HomeActivity)
                    chatVm.answerCall(call)
                } catch (e: Throwable) {
                    android.util.Log.e("HomeActivity", "Error answering incoming call", e)
                    com.chroma.studio.ui.components.ToastManager.showToast("Unable to answer call: ${e.message}")
                }
            }

            val incomingCallPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val call = pendingAnswerCall ?: return@rememberLauncherForActivityResult
                pendingAnswerCall = null
                val audioGranted = perms[android.Manifest.permission.RECORD_AUDIO] == true
                val cameraGranted = !call.isVideo || perms[android.Manifest.permission.CAMERA] == true
                if (audioGranted && cameraGranted) {
                    proceedAnswerIncomingCall(call)
                } else {
                    com.chroma.studio.ui.components.ToastManager.showToast(
                        if (call.isVideo) "Camera and microphone permissions are required to answer video calls"
                        else "Microphone permission is required to answer audio calls"
                    )
                }
            }

            fun requestAndAnswerIncomingCall(call: com.chroma.studio.webrtc.CallModel) {
                val hasAudio = androidx.core.content.ContextCompat.checkSelfPermission(
                    this@HomeActivity,
                    android.Manifest.permission.RECORD_AUDIO
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasCamera = !call.isVideo || androidx.core.content.ContextCompat.checkSelfPermission(
                    this@HomeActivity,
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasAudio && hasCamera) {
                    proceedAnswerIncomingCall(call)
                } else {
                    pendingAnswerCall = call
                    val needed = if (call.isVideo) {
                        arrayOf(android.Manifest.permission.RECORD_AUDIO, android.Manifest.permission.CAMERA)
                    } else {
                        arrayOf(android.Manifest.permission.RECORD_AUDIO)
                    }
                    incomingCallPermissionLauncher.launch(needed)
                }
            }

            // Ringtone + Dynamic Island pop-up coordination while an incoming call is ringing in-app
            LaunchedEffect(rtcIncomingCall?.id, presentationMode, expandedIncomingCallId, isHomeResumed) {
                val incoming = rtcIncomingCall
                if (incoming == null) {
                    expandedIncomingCallId = null
                    com.chroma.studio.webrtc.CallRingtoneController.stop()
                    com.chroma.studio.ui.components.DynamicIslandManager.dismissIncomingCall()
                    return@LaunchedEffect
                }
                val profile = chatProfiles[incoming.callerId]
                val callerVerified = profile?.verified == true
                val callerHandle = profile?.username?.takeIf { it.isNotBlank() }?.let {
                    if (it.startsWith("@")) it else "@$it"
                }.orEmpty()
                if (isHomeResumed) {
                    com.chroma.studio.webrtc.CallRingtoneController.start(this@HomeActivity, incoming.id)
                } else {
                    // Hand off seamlessly to system CallStyle/FullScreen notification if user left HomeActivity while ringing
                    com.chroma.studio.ui.components.DynamicIslandManager.dismissIncomingCall(incoming.id)
                    if (!com.chroma.studio.webrtc.IncomingCallNotificationManager.isNotificationActiveForCall(incoming.id) &&
                        !com.chroma.studio.webrtc.IncomingCallActivity.isShowingForCall(incoming.id)
                    ) {
                        com.chroma.studio.webrtc.CallRingtoneController.stop(incoming.id)
                        com.chroma.studio.webrtc.IncomingCallNotificationManager.showIncomingCallNotification(
                            context = this@HomeActivity,
                            call = incoming,
                            callerHandle = callerHandle,
                            isVerified = callerVerified
                        )
                    }
                    return@LaunchedEffect
                }
                if (presentationMode == com.chroma.studio.webrtc.CallPresentationMode.POPUP_NOTIFICATION &&
                    expandedIncomingCallId != incoming.id
                ) {
                    com.chroma.studio.ui.components.DynamicIslandManager.showIncomingCall(
                        callId = incoming.id,
                        roomId = incoming.roomId,
                        callerName = incoming.callerName.ifBlank { profile?.displayName ?: "Oscellion User" },
                        callerAvatar = incoming.callerAvatar.ifBlank { profile?.avatarUrl.orEmpty() },
                        isVideo = incoming.isVideo,
                        isVerified = callerVerified,
                        onAccept = { requestAndAnswerIncomingCall(incoming) },
                        onDecline = {
                            expandedIncomingCallId = null
                            com.chroma.studio.ui.components.DynamicIslandManager.dismissIncomingCall(incoming.id)
                            chatVm.rejectCall(incoming)
                        },
                        onExpand = {
                            expandedIncomingCallId = incoming.id
                            com.chroma.studio.ui.components.DynamicIslandManager.dismissIncomingCall(incoming.id)
                        }
                    )
                } else {
                    com.chroma.studio.ui.components.DynamicIslandManager.dismissIncomingCall(incoming.id)
                }
            }

            // Clear active Apple call screen once WebRTC transitions back to ENDED/IDLE
            LaunchedEffect(rtcCallState, rtcIncomingCall) {
                if (rtcIncomingCall == null &&
                    (rtcCallState == com.chroma.studio.webrtc.CallState.ENDED ||
                        rtcCallState == com.chroma.studio.webrtc.CallState.IDLE)
                ) {
                    appleActiveCallSession = null
                }
            }

            val showFullScreenIncoming = rtcIncomingCall != null &&
                (presentationMode == com.chroma.studio.webrtc.CallPresentationMode.FULL_SCREEN ||
                    expandedIncomingCallId == rtcIncomingCall?.id)

            val activeSession = appleActiveCallSession
            val showFullScreenActive = !showFullScreenIncoming &&
                rtcActiveCall != null &&
                (rtcCallState == com.chroma.studio.webrtc.CallState.ACTIVE ||
                    rtcCallState == com.chroma.studio.webrtc.CallState.CALLING)

            val displayedCallModel = if (showFullScreenIncoming) rtcIncomingCall else if (showFullScreenActive) (rtcActiveCall ?: activeSession) else null
            val isExternalCallActivityOwningCall = displayedCallModel?.id?.let {
                com.chroma.studio.webrtc.IncomingCallActivity.isShowingForCall(it)
            } == true

            androidx.compose.animation.AnimatedVisibility(
                visible = displayedCallModel != null && !isExternalCallActivityOwningCall,
                enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(250)) + androidx.compose.animation.slideInVertically { -it },
                exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)) + androidx.compose.animation.slideOutVertically { -it }
            ) {
                val callForOverlay = displayedCallModel
                if (callForOverlay != null) {
                    val peerUid = if (rtcIsCaller && showFullScreenActive) callForOverlay.calleeId else callForOverlay.callerId
                    val peerProfile = chatProfiles[peerUid]
                    val handle = peerProfile?.username?.takeIf { it.isNotBlank() }?.let {
                        if (it.startsWith("@")) it else "@$it"
                    } ?: ""
                    val currentUidForCall = remember {
                        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    }
                    val conferenceCandidates = remember(chatProfiles, peerUid, currentUidForCall) {
                        chatProfiles.values
                            .filter {
                                it.uid != peerUid &&
                                    it.uid != currentUidForCall &&
                                    it.displayName.isNotBlank()
                            }
                            .map { it.displayName }
                            .distinct()
                            .take(8)
                    }
                    com.chroma.studio.webrtc.IncomingCallOverlay(
                        call = callForOverlay,
                        callManager = chatVm.callManager,
                        callerHandle = handle,
                        isVerified = peerProfile?.verified == true,
                        initialStatus = if (showFullScreenActive) {
                            com.chroma.studio.webrtc.CallStatus.ACTIVE
                        } else {
                            com.chroma.studio.webrtc.CallStatus.INCOMING
                        },
                        conferenceCandidates = conferenceCandidates,
                        canAnswerWithoutPrompt = {
                            val hasAudio = androidx.core.content.ContextCompat.checkSelfPermission(
                                this@HomeActivity,
                                android.Manifest.permission.RECORD_AUDIO
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            val hasCamera = !callForOverlay.isVideo || androidx.core.content.ContextCompat.checkSelfPermission(
                                this@HomeActivity,
                                android.Manifest.permission.CAMERA
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            hasAudio && hasCamera
                        },
                        onAccept = {
                            requestAndAnswerIncomingCall(callForOverlay)
                        },
                        onDecline = {
                            expandedIncomingCallId = null
                            com.chroma.studio.webrtc.CallRingtoneController.stop(callForOverlay.id)
                            chatVm.rejectCall(callForOverlay)
                        },
                        onEndActiveCall = { reason ->
                            appleActiveCallSession = null
                            expandedIncomingCallId = null
                            chatVm.endCall(reason)
                        },
                        onQuickMessageReply = { replyText ->
                            val rId = callForOverlay.roomId
                            if (rId.isNotBlank()) {
                                com.chroma.studio.webrtc.CallHistoryLogger.sendQuickReply(rId, replyText)
                            }
                        },
                        onRemindLater = { option ->
                            com.chroma.studio.webrtc.IncomingCallNotificationManager.scheduleCallReminder(
                                context = this@HomeActivity,
                                call = callForOverlay,
                                option = option
                            )
                        }
                    )
                }
            }

            // ── Device Music Trimmer Modal ──
            if (showDeviceMusicTrimmer) {
                com.chroma.studio.ui.components.DeviceMusicTrimmerModal(
                    videoDurationSec = 60f,
                    allowBackgroundPlayback = true,
                    initialSharedAudioUri = sharedAudioInitialUri,
                    onAudioSelected = { uri, name, dur, start, end ->
                        showDeviceMusicTrimmer = false
                        sharedAudioInitialUri = null
                        val startSec = start.toInt().coerceAtLeast(0)
                        val clipSec = (end - start).toInt().coerceIn(5, 60)
                        val totalSec = dur.toInt().coerceAtLeast(clipSec)
                        com.chroma.studio.data.PendingMusicHandoff.set(
                            com.chroma.studio.data.AttachedMusicSelection(
                                trackId = "device_${uri.toString().hashCode()}",
                                title = name.ifBlank { "Device Audio" },
                                artist = "Device Audio",
                                album = "",
                                coverUrl = "",
                                audioUrl = uri.toString(),
                                startSec = startSec,
                                durationSec = clipSec,
                                totalTrackSec = totalSec,
                                showLyricsSticker = false
                            )
                        )
                        com.chroma.studio.ui.components.ToastManager.showToast(
                            "Audio trimmed: $name (${clipSec}s) — choose a video or photo"
                        )
                        if (flashPickerVideoUri != null || flashImportedMediaUris.isNotEmpty()) {
                            navController.navigate("flash_video_editor")
                        } else {
                            navController.navigate("create_post")
                        }
                    },
                    onDismiss = {
                        showDeviceMusicTrimmer = false
                        sharedAudioInitialUri = null
                    }
                )
            }

            // ── In-App App Update Sheet Modal & Self-Installer ──
            val pendingUpdateRelease by com.chroma.studio.data.AppUpdateManager.availableRelease.collectAsState()
            val showAppUpdateSheet by com.chroma.studio.data.AppUpdateManager.isUpdateSheetVisible.collectAsState()
            val updateInstallStage by com.chroma.studio.data.AppUpdateManager.installStage.collectAsState()
            val scheduledUpdateInstallAtMs by com.chroma.studio.data.AppUpdateManager.scheduledInstallAtMs.collectAsState()

            val unknownSourcesLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
            ) {
                com.chroma.studio.data.AppUpdateManager.onUnknownSourcesPermissionReturned(this@HomeActivity)
            }

            val activeRelease = pendingUpdateRelease
            if (showAppUpdateSheet && activeRelease != null) {
                val forceRequired = com.chroma.studio.data.AppUpdateCheckerLogic.isForceUpdateRequired(
                    release = activeRelease,
                    currentVersionCode = com.chroma.studio.BuildConfig.VERSION_CODE
                )
                com.chroma.studio.ui.components.AppUpdateModalSheet(
                    release = activeRelease,
                    stage = updateInstallStage,
                    isForceRequired = forceRequired,
                    onDownloadClick = {
                        com.chroma.studio.data.AppUpdateManager.startInAppDownload(
                            context = this@HomeActivity,
                            release = activeRelease
                        )
                    },
                    onCancelDownload = {
                        com.chroma.studio.data.AppUpdateManager.cancelDownload()
                    },
                    onRequestPermissionClick = {
                        unknownSourcesLauncher.launch(
                            com.chroma.studio.data.AppUpdateManager.buildUnknownSourcesPermissionIntent(this@HomeActivity)
                        )
                    },
                    onConfirmInstallClick = { apkPath ->
                        com.chroma.studio.data.AppUpdateManager.commitInAppPackageInstall(
                            context = this@HomeActivity,
                            apkPath = apkPath
                        )
                    },
                    onDismissLater = {
                        com.chroma.studio.data.AppUpdateManager.dismissForVersion(
                            context = this@HomeActivity,
                            versionCode = activeRelease.latestVersionCode
                        )
                    },
                    isDarkMode = vm.isDarkMode,
                    onInstallLaterClick = {
                        com.chroma.studio.data.AppUpdateManager.installLater(
                            context = this@HomeActivity,
                            release = activeRelease
                        )
                    },
                    onScheduleInstallClick = { triggerAtMs ->
                        com.chroma.studio.data.AppUpdateManager.scheduleUpdateInstall(
                            context = this@HomeActivity,
                            release = activeRelease,
                            triggerAtMs = triggerAtMs,
                            downloadNowIfMissing = true
                        )
                    },
                    scheduledInstallAtMs = scheduledUpdateInstallAtMs
                )
            }

            // ── Primary Cinematic Oscellion Logo Reveal Splash Screen ──
            var showComposeSplash by remember { mutableStateOf(true) }

            // ── Android 14+ Full-Screen Lock Screen Incoming Call Permission Prompt ──
            var showFullScreenCallPermissionPrompt by remember {
                mutableStateOf(
                    !isFirstLaunch &&
                        hasAcceptedTerms &&
                        com.chroma.studio.webrtc.CallPermissionHelper.shouldShowFullScreenCallPermissionBanner(this@HomeActivity)
                )
            }
            if (showFullScreenCallPermissionPrompt && !showComposeSplash) {
                com.chroma.studio.ui.components.AppleDialog(
                    title = "Turn On Full-Screen Calls on Lock Screen",
                    message = "Android 14 and later requires permission so incoming audio and video calls appear full screen on your Lock Screen.",
                    primaryButtonText = "Allow",
                    onPrimaryClick = {
                        showFullScreenCallPermissionPrompt = false
                        com.chroma.studio.webrtc.CallPermissionHelper.openFullScreenIntentSettings(this@HomeActivity)
                    },
                    secondaryButtonText = "Not Now",
                    onSecondaryClick = {
                        com.chroma.studio.webrtc.CallPermissionHelper.dismissFullScreenCallPermissionBanner(this@HomeActivity)
                        showFullScreenCallPermissionPrompt = false
                    },
                    onDismiss = {
                        com.chroma.studio.webrtc.CallPermissionHelper.dismissFullScreenCallPermissionBanner(this@HomeActivity)
                        showFullScreenCallPermissionPrompt = false
                    }
                )
            }

            // ── App-Wide Biometric Passkey Lock Enforcement (Settings -> Security) ──
            val appSecurityPrefs = remember {
                getSharedPreferences("chroma_chat_security_prefs", Context.MODE_PRIVATE)
            }
            var isAppBiometricLockEnabled by remember {
                mutableStateOf(appSecurityPrefs.getBoolean("biometric_passkey_lock", false))
            }
            var isAppBiometricUnlocked by remember {
                mutableStateOf(!isAppBiometricLockEnabled)
            }
            var appBiometricLockGeneration by remember { mutableStateOf(0) }

            androidx.compose.runtime.DisposableEffect(appSecurityPrefs) {
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
                    if (key == "biometric_passkey_lock") {
                        val enabled = sp.getBoolean("biometric_passkey_lock", false)
                        isAppBiometricLockEnabled = enabled
                        // User verified identity to toggle in SecurityScreen; keep current session unlocked
                        isAppBiometricUnlocked = true
                    }
                }
                appSecurityPrefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { appSecurityPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }

            // Support immediate manual lock ("Lock App Now" button)
            LaunchedEffect(Unit) {
                com.chroma.studio.security.SecurityPinManager.lockTrigger.collect {
                    if (isAppBiometricLockEnabled) {
                        isAppBiometricUnlocked = false
                        appBiometricLockGeneration++
                    }
                }
            }

            // Hide private in-app notification banners whenever lock overlay is active
            androidx.compose.runtime.DisposableEffect(isAppBiometricLockEnabled, isAppBiometricUnlocked) {
                com.chroma.studio.ui.components.DynamicIslandManager.isSuppressed =
                    isAppBiometricLockEnabled && !isAppBiometricUnlocked
                onDispose {
                    com.chroma.studio.ui.components.DynamicIslandManager.isSuppressed = false
                }
            }

            val homeLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(homeLifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    when (event) {
                        androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                            if (isAppBiometricLockEnabled &&
                                isAppBiometricUnlocked &&
                                !com.chroma.studio.chat.util.BiometricHelper.isPromptShowing
                            ) {
                                com.chroma.studio.security.SecurityPinManager.markAppBackgrounded()
                            }
                        }
                        androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                            if (isAppBiometricLockEnabled &&
                                isAppBiometricUnlocked &&
                                !com.chroma.studio.chat.util.BiometricHelper.isPromptShowing &&
                                com.chroma.studio.security.SecurityPinManager.shouldLockOnForegroundReturn(this@HomeActivity)
                            ) {
                                isAppBiometricUnlocked = false
                                appBiometricLockGeneration++
                            }
                        }
                        else -> {}
                    }
                }
                homeLifecycleOwner.lifecycle.addObserver(observer)
                onDispose { homeLifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val overlayTourSteps = remember {
                listOf(
                    OverlayTourStep(
                        id = "studio_canvas",
                        anchorId = "home_new_work_btn",
                        title = "Studio Canvas",
                        purpose = "Design interactive gradients, layered artworks, and local projects.",
                        howToUse = "Tap New gradient to open the live canvas editor anytime.",
                        icon = Lucide.Plus,
                        tabIndex = 0,
                        spotlightCornerRadiusDp = 24f,
                        spotlightPaddingDp = 8f
                    ),
                    OverlayTourStep(
                        id = "studio_drawer",
                        anchorId = "home_menu_btn",
                        title = "Quick Menu",
                        purpose = "Jump straight to Drafts, Posts, Flashes, Stories, Trash & Settings.",
                        howToUse = "Tap Menu to switch creation tools or open your vaults.",
                        icon = Lucide.Menu,
                        tabIndex = 0,
                        spotlightCornerRadiusDp = 20f,
                        spotlightPaddingDp = 8f
                    ),
                    OverlayTourStep(
                        id = "explore_tab",
                        anchorId = "nav_tab_1",
                        title = "Explore & Search",
                        purpose = "Discover featured artworks, #tags, and creators across Oscellion.",
                        howToUse = "Search handles or tags and switch media filter chips.",
                        icon = Lucide.Search,
                        tabIndex = 1,
                        spotlightCornerRadiusDp = 22f,
                        spotlightPaddingDp = 6f
                    ),
                    OverlayTourStep(
                        id = "community_tab",
                        anchorId = "nav_tab_2",
                        title = "Community & Stories",
                        purpose = "Watch 24h creator Stories, Flash reels, and remixable Works.",
                        howToUse = "Double-tap any post to like, save favorites, or remix edits.",
                        icon = Lucide.Globe,
                        tabIndex = 2,
                        spotlightCornerRadiusDp = 22f,
                        spotlightPaddingDp = 6f
                    ),
                    OverlayTourStep(
                        id = "messages_tab",
                        anchorId = "nav_tab_3",
                        title = "Messages & Calls",
                        purpose = "Send encrypted chats, reply to stories, and launch voice or video calls.",
                        howToUse = "Swipe any message to reply or long-press for quick reactions.",
                        icon = Lucide.MessageCircle,
                        tabIndex = 3,
                        spotlightCornerRadiusDp = 22f,
                        spotlightPaddingDp = 6f
                    ),
                    OverlayTourStep(
                        id = "profile_tab",
                        anchorId = "nav_tab_4",
                        title = "Profile & Preferences",
                        purpose = "Showcase your portfolio, story Highlights, archives, and Pro badge.",
                        howToUse = "Open Profile then tap Settings to manage security or theme.",
                        icon = Lucide.User,
                        tabIndex = 4,
                        spotlightCornerRadiusDp = 22f,
                        spotlightPaddingDp = 6f
                    )
                )
            }

            LaunchedEffect(isMain, showBottomNav, showComposeSplash, isAppBiometricLockEnabled, isAppBiometricUnlocked) {
                if (
                    isMain &&
                    showBottomNav &&
                    !showComposeSplash &&
                    (!isAppBiometricLockEnabled || isAppBiometricUnlocked) &&
                    !prefs.getBoolean("has_seen_overlay_tour_v1", false) &&
                    !isOverlayTourActive
                ) {
                    kotlinx.coroutines.delay(450)
                    overlayTourStepIndex = 0
                    isOverlayTourActive = true
                }
            }

            OverlayTourGuideHost(
                visible = isOverlayTourActive && isMain && showBottomNav && !showComposeSplash,
                steps = overlayTourSteps,
                currentStepIndex = overlayTourStepIndex,
                registry = tourAnchorRegistry,
                onStepChange = { nextIndex ->
                    overlayTourStepIndex = nextIndex
                    val targetTab = overlayTourSteps.getOrNull(nextIndex)?.tabIndex
                    val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                    if (targetTab != null && (targetTab < 3 || !isGuest)) {
                        navigateToTab(targetTab)
                    }
                },
                onDismiss = {
                    isOverlayTourActive = false
                    prefs.edit().putBoolean("has_seen_overlay_tour_v1", true).apply()
                    val isGuest = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                    if (!isGuest || pagerState.currentPage >= 3) {
                        navigateToTab(0)
                    }
                }
            )

            // ── Gate & Dispatch Incoming Share Sheet after Splash, Biometric Unlock & Auth ──
            androidx.compose.runtime.LaunchedEffect(
                pendingShareFlowData,
                incomingSharedData,
                showComposeSplash,
                isAppBiometricLockEnabled,
                isAppBiometricUnlocked,
                currentRoute
            ) {
                val unlocked = !isAppBiometricLockEnabled || isAppBiometricUnlocked
                val pending = pendingShareFlowData
                if (
                    !showComposeSplash &&
                    unlocked &&
                    pending != null &&
                    (incomingSharedData == null || pending.id != incomingSharedData?.id)
                ) {
                    val isGuestUser = com.chroma.studio.data.SavedAccountManager.isGuest(this@HomeActivity)
                    val signedInUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    if (isGuestUser || signedInUid.isNullOrBlank()) {
                        if (currentRoute != "login") {
                            com.chroma.studio.ui.components.ToastManager.showToast(
                                "Sign in or create an account to share into Oscellion"
                            )
                            navController.navigate("login")
                        }
                    } else {
                        com.chroma.studio.AppIntentManager.consumePendingIncomingShare(pending.id)?.let { consumed ->
                            incomingSharedData = consumed
                        }
                    }
                }
            }

            incomingSharedData?.let { shared ->
                val shareRecentChats by chatVm.recentChats.collectAsState()
                val shareUserProfiles by chatVm.userProfiles.collectAsState()
                val currentChatUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

                com.chroma.studio.ui.components.OscellionIncomingShareSheet(
                    sharedData = shared,
                    recentChats = shareRecentChats,
                    userProfiles = shareUserProfiles,
                    currentUserId = currentChatUid,
                    onSendToChats = { roomIds, caption, viewOnce ->
                        com.chroma.studio.AppIntentManager.markShareConsumed(shared.id)
                        incomingSharedData = null
                        chatVm.sendSharedContentToRooms(
                            context = this@HomeActivity,
                            roomIds = roomIds,
                            sharedData = shared,
                            caption = caption,
                            viewOnce = viewOnce
                        ) { singleRoomId ->
                            if (!singleRoomId.isNullOrBlank()) {
                                navigateToTab(3)
                                navController.navigate("chat/$singleRoomId") {
                                    launchSingleTop = true
                                }
                            } else {
                                navigateToTab(3)
                                val count = roomIds.size
                                com.chroma.studio.ui.components.ToastManager.showToast(
                                    "Sending to $count chat${if (count == 1) "" else "s"}..."
                                )
                            }
                        }
                    },
                    onSelectAction = { action ->
                        com.chroma.studio.AppIntentManager.markShareConsumed(shared.id)
                        when (action) {
                            com.chroma.studio.ui.components.SharedTargetAction.STORY_EDITOR -> {
                                val firstImage = shared.items.firstOrNull {
                                    it.kind == com.chroma.studio.model.SharedItemKind.IMAGE
                                }?.uri ?: shared.resolvedUris.firstOrNull()
                                if (shared.hasImages && firstImage != null) {
                                    storyInitialPhotoUri = firstImage
                                    incomingSharedData = null
                                    navController.navigate("story_editor")
                                } else {
                                    storyInitialPhotoUri = null
                                    storyInitialText = shared.text.orEmpty()
                                    incomingSharedData = null
                                    navController.navigate("create_text_status")
                                }
                            }
                            com.chroma.studio.ui.components.SharedTargetAction.POST_CREATION -> {
                                val postUris = shared.items
                                    .filter {
                                        it.kind == com.chroma.studio.model.SharedItemKind.IMAGE ||
                                            it.kind == com.chroma.studio.model.SharedItemKind.VIDEO
                                    }
                                    .map { it.uri }
                                    .ifEmpty { shared.resolvedUris }
                                flashImportedMediaUris = postUris
                                flashPickerPhotoUris = if (shared.hasImages) postUris else emptyList()
                                flashPickerVideoUri = shared.items.firstOrNull {
                                    it.kind == com.chroma.studio.model.SharedItemKind.VIDEO
                                }?.uri ?: if (shared.hasVideos) postUris.firstOrNull() else null
                                flashInitialCaption = shared.text.orEmpty()
                                incomingSharedData = null
                                if (shared.hasVideos && !shared.hasImages) {
                                    navController.navigate("create_post/flash")
                                } else {
                                    navController.navigate("create_post")
                                }
                            }
                            com.chroma.studio.ui.components.SharedTargetAction.VIDEO_EDITOR -> {
                                val videoUris = shared.items
                                    .filter {
                                        it.kind == com.chroma.studio.model.SharedItemKind.VIDEO ||
                                            it.kind == com.chroma.studio.model.SharedItemKind.IMAGE
                                    }
                                    .map { it.uri }
                                    .ifEmpty { shared.resolvedUris }
                                flashPickerVideoUri = shared.items.firstOrNull {
                                    it.kind == com.chroma.studio.model.SharedItemKind.VIDEO
                                }?.uri ?: videoUris.firstOrNull()
                                flashImportedMediaUris = videoUris
                                flashInitialCaption = shared.text.orEmpty()
                                incomingSharedData = null
                                navController.navigate("flash_video_editor")
                            }
                            com.chroma.studio.ui.components.SharedTargetAction.AUDIO_STUDIO -> {
                                sharedAudioInitialUri = shared.items.firstOrNull {
                                    it.kind == com.chroma.studio.model.SharedItemKind.AUDIO
                                }?.uri ?: shared.resolvedUris.firstOrNull()
                                incomingSharedData = null
                                showDeviceMusicTrimmer = true
                            }
                            com.chroma.studio.ui.components.SharedTargetAction.CHAT_MESSAGE -> {
                                incomingSharedData = null
                                navigateToTab(3)
                            }
                        }
                    },
                    onDismiss = {
                        com.chroma.studio.AppIntentManager.markShareConsumed(shared.id)
                        incomingSharedData = null
                    }
                )
            }

            if (isAppBiometricLockEnabled && !isAppBiometricUnlocked) {
                androidx.compose.runtime.key(appBiometricLockGeneration) {
                    com.chroma.studio.ui.components.OscellionLockScreen(
                        titleText = "Unlock the app",
                        onUnlockSuccess = {
                            isAppBiometricUnlocked = true
                        }
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showComposeSplash,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(450))
            ) {
                com.chroma.studio.ui.screens.OscellionSplashScreen(
                    onSplashFinished = { showComposeSplash = false }
                )
            }
        }
        } // End CompositionLocalProvider(LocalTourAnchorRegistry)
        } // End OscellionBackground
    }
}

    override fun onResume() {
        super.onResume()
        // Refresh when returning from editor (user may have saved a new/updated work)
        vm.refresh()
        com.chroma.studio.security.applock.AppLockerManager.startUsageWatcherIfNeeded(applicationContext)
        com.chroma.studio.data.AppUpdateManager.startObserving(applicationContext)
        com.chroma.studio.data.AppUpdateManager.onUnknownSourcesPermissionReturned(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val roomId = intent.getStringExtra("room_id") ?: intent.getStringExtra("roomId")
        val senderId = intent.getStringExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_SENDER_ID)
            ?: intent.getStringExtra("sender_id")
        val isFromNotif = intent.getBooleanExtra("from_notification", false)
        val isCallBack = intent.getBooleanExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_CALL_BACK, false)
        val isCallBackVideo = intent.getBooleanExtra(com.chroma.studio.ChatNotificationBuilder.EXTRA_CALL_IS_VIDEO, false)
        if ((isFromNotif || isCallBack) && (!roomId.isNullOrBlank() || !senderId.isNullOrBlank())) {
            com.chroma.studio.ChatNotificationBuilder.cancelForRoom(
                context = applicationContext,
                roomId = roomId.orEmpty(),
                senderId = senderId.orEmpty()
            )
        }
        val targetRoomId = when {
            !roomId.isNullOrBlank() -> roomId
            isCallBack && !senderId.isNullOrBlank() -> {
                val meUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                if (meUid.isNotBlank() && meUid < senderId) "${meUid}_${senderId}"
                else if (meUid.isNotBlank()) "${senderId}_${meUid}"
                else senderId
            }
            else -> null
        }
        if (!targetRoomId.isNullOrBlank()) {
            if (isCallBack) {
                com.chroma.studio.ChatStateManager.requestNotificationCallBack(
                    roomId = targetRoomId,
                    peerId = senderId.orEmpty(),
                    isVideo = isCallBackVideo
                )
            }
            com.chroma.studio.ChatStateManager.onNavigateToRoom?.invoke(targetRoomId)
        }
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        com.chroma.studio.ChatStateManager.onNavigateToRoom = null
        com.chroma.studio.AppIntentManager.onIncomingShare = null
        com.chroma.studio.AppIntentManager.onWidgetAction = null
    }

    private fun parseUriToDeepLinkAction(uri: android.net.Uri): String? {
        val host = (uri.host ?: "").lowercase()
        val segments = (uri.pathSegments ?: emptyList()).map { it.trim() }.filter { it.isNotEmpty() }
        val firstPath = segments.firstOrNull()?.lowercase()
        val queryId = uri.getQueryParameter("postId")
            ?: uri.getQueryParameter("id")
            ?: uri.getQueryParameter("v")

        val customRouteAction = when (host) {
            "u", "user", "profile" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_user:$it" }
            "post", "work" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_post:$it" }
            "flash", "reel" -> "deeplink_flash:${(segments.firstOrNull() ?: queryId).orEmpty()}"
            "chat" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_chat:$it" }
            "join" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_join_group:$it" }
            "story" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_story:$it" }
            "tag", "hashtag" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_tag:$it" }
            "audio", "music" -> (segments.firstOrNull() ?: queryId)?.let { "deeplink_audio:$it" }
            "notifications" -> "deeplink_notifications"
            "update", "download" -> "deeplink_app_update"
            "home" -> "deeplink_home"
            else -> null
        }
        if (!customRouteAction.isNullOrBlank()) return customRouteAction

        val isWebHost = host == "oscellion.vercel.app" ||
            host == "www.oscellion.vercel.app" ||
            host == "chromamelt.web.app" ||
            host == "chromamelt.firebaseapp.com"
        if (isWebHost) {
            if (!firstPath.isNullOrBlank()) {
                return when (firstPath) {
                    "u", "user", "profile" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_user:$it" }
                    "post", "work" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_post:$it" }
                    "flash", "reel" -> "deeplink_flash:${(segments.getOrNull(1) ?: queryId).orEmpty()}"
                    "chat" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_chat:$it" }
                    "join" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_join_group:$it" }
                    "story" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_story:$it" }
                    "tag", "hashtag" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_tag:$it" }
                    "audio", "music" -> (segments.getOrNull(1) ?: queryId)?.let { "deeplink_audio:$it" }
                    "notifications" -> "deeplink_notifications"
                    "update", "download" -> "deeplink_app_update"
                    else -> "deeplink_home"
                }
            }
            if (!queryId.isNullOrBlank()) {
                return "deeplink_post:$queryId"
            }
        }
        return null
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        // ShareTargetActivity already staged this share into AppIntentManager.pendingShareFlow
        if (!intent.getStringExtra(ShareTargetActivity.EXTRA_FROM_SHARE_TRAMPOLINE).isNullOrBlank()) {
            return
        }

        val action = intent.action
        if (action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
            if (intent.getBooleanExtra(EXTRA_SHARE_STAGED_BY_HOME, false)) return
            intent.putExtra(EXTRA_SHARE_STAGED_BY_HOME, true)
            lifecycleScope.launch {
                val staged = com.chroma.studio.data.IncomingShareParser.parseAndStageShareIntent(
                    applicationContext,
                    intent
                )
                if (staged != null) {
                    if (staged.rejectedOversizedCount > 0 && !staged.hasUris && !staged.hasText) {
                        com.chroma.studio.ui.components.ToastManager.showToast(
                            "Shared files exceed the 100 MB limit"
                        )
                        return@launch
                    }
                    if (staged.rejectedOversizedCount > 0) {
                        com.chroma.studio.ui.components.ToastManager.showToast(
                            "${staged.rejectedOversizedCount} oversized file(s) (>100 MB) were skipped"
                        )
                    }
                    com.chroma.studio.AppIntentManager.dispatchIncomingShare(staged)
                }
            }
            return
        }

        val widgetAction = intent.getStringExtra(com.chroma.studio.widget.OscellionQuickActionsWidgetProvider.EXTRA_WIDGET_ACTION)
        if (!widgetAction.isNullOrBlank()) {
            com.chroma.studio.AppIntentManager.dispatchWidgetAction(widgetAction)
            return
        }

        if (intent.getBooleanExtra(com.chroma.studio.data.AppUpdateManager.EXTRA_OPEN_APP_UPDATE, false)) {
            com.chroma.studio.data.AppUpdateManager.openUpdateSheet(this)
            return
        }

        // Deep links: https://oscellion.vercel.app/u/{username}, /post/{id}, /work/{id}, /flash/{id}, /reel/{id}, /story/{id}, /chat/{id}
        // and custom schemes: oscellion://u/{username}, oscellion://post/{id}, etc.
        intent.data?.let { uri ->
            val resolved = parseUriToDeepLinkAction(uri)
            if (!resolved.isNullOrBlank()) {
                com.chroma.studio.AppIntentManager.dispatchWidgetAction(resolved)
            } else {
                val host = (uri.host ?: "").lowercase()
                val fallback = host.ifBlank { uri.path?.removePrefix("/") }
                if (!fallback.isNullOrBlank()) {
                    com.chroma.studio.AppIntentManager.dispatchWidgetAction(fallback)
                }
            }
        }
    }

    companion object {
        private const val EXTRA_SHARE_STAGED_BY_HOME = "extra_share_staged_by_home"
    }
}

