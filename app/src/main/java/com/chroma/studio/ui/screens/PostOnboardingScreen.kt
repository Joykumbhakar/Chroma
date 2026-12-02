package com.chroma.studio.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.mutation.OptimisticFollowManager
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.AppleSwitch
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.ui.components.OneUiGlassCard
import com.chroma.studio.ui.components.OneUiIconBadge
import com.chroma.studio.ui.components.OverrideSystemBars
import com.chroma.studio.ui.components.SystemBarLayer
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth

/**
 * Post-Onboarding Personalization Wizard unified to the exact visual system shared
 * by [UserProfileScreen] and [LoginScreen]:
 * - Screen ground (#080808 dark / #FAFAFA light)
 * - 26dp OneUiGlassCard (#17171A dark / #FFFFFF light) with doubleEdgeGlassBorder
 * - Expanding pill progress bar matching LoginScreen's signup header
 * - Signature UserProfile LiquidWaveBannerCanvas + overlapping avatar live preview
 * - Borderless One UI gradient CupertinoPrimaryButton CTA & hairline dividers
 */
@OptIn(ExperimentalAnimationApi::class, ExperimentalLayoutApi::class)
@Composable
fun PostOnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleDarkMode: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    // Wizard Step State (0: Studio Identity, 1: Privacy & Presence, 2: Creative Network)
    var currentStep by remember { mutableIntStateOf(0) }
    val totalSteps = 3

    // Accent Options
    val accentColors = remember {
        listOf(
            StudioAccentOption(Color(0xFF0381FE), "One UI Blue", "Signature Studio", "Crisp, focused & adaptive"),
            StudioAccentOption(Color(0xFF0064FA), "Oscellion Cobalt", "Profile Identity", "Clean depth & high contrast"),
            StudioAccentOption(Color(0xFF10B981), "Emerald Pulse", "Natural Balance", "Fresh, calm & organic"),
            StudioAccentOption(Color(0xFF6366F1), "Indigo Flow", "Ambient Depth", "Creative & atmospheric"),
            StudioAccentOption(Color(0xFFF59E0B), "Amber Glow", "Cinema Gold", "Warm, luminous & bold")
        )
    }
    var selectedAccentIndex by remember {
        mutableIntStateOf(prefs.getInt("selected_accent_index", 0).coerceIn(0, accentColors.lastIndex))
    }
    val activeAccent = accentColors[selectedAccentIndex].color

    // Theme Mode State
    var isDarkMode by remember { mutableStateOf(prefs.getBoolean("is_dark_mode", colors.isDark)) }

    // Exact LoginScreen palette tokens
    val screenBg = if (isDarkMode) Color(0xFF080808) else Color(0xFFFAFAFA)
    val cardBg = if (isDarkMode) Color(0xFF17171A) else Color(0xFFFFFFFF)
    val cardDivider = if (isDarkMode) Color(0x14FFFFFF) else Color(0x0A000000)
    val textPrimary = if (isDarkMode) Color(0xFFFAFAFA) else Color(0xFF000000)
    val textMuted = if (isDarkMode) Color(0xFF8E8E93) else Color(0xFF71717A)
    val linkTint = if (isDarkMode) Color(0xFF3E91FF) else Color(0xFF0072DE)

    // Privacy & Presence States
    var isPresenceEnabled by remember { mutableStateOf(prefs.getBoolean("show_online_status", true)) }
    var isReadReceiptsEnabled by remember { mutableStateOf(prefs.getBoolean("read_receipts_enabled", true)) }
    var isTypingBroadcastEnabled by remember { mutableStateOf(prefs.getBoolean("typing_indicator_enabled", true)) }
    var isNotificationsEnabled by remember { mutableStateOf(prefs.getBoolean("push_notifications_dm", true)) }

    // Topics of Interest
    val creativeTopics = remember {
        listOf(
            "Color Grading",
            "Motion Graphics",
            "Sound Design",
            "Cinematic Flashes",
            "3D & VFX",
            "Typography",
            "Analog 35mm",
            "Generative Art",
            "Portrait Lighting",
            "Spatial Audio"
        )
    }
    val selectedTopics = remember { mutableStateListOf("Color Grading", "Cinematic Flashes", "Motion Graphics") }

    // Active Signed-In User & Suggested Creators
    val savedAccount = remember { SavedAccountManager.getActiveAccount(context) }
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid ?: savedAccount?.uid }
    var currentUserProfile by remember { mutableStateOf<UserProfile?>(null) }

    val discoverRepo = remember { DiscoverRepository() }
    var featuredCreators by remember { mutableStateOf<List<FeaturedCreatorItem>>(emptyList()) }
    val followedCreatorIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(currentUid) {
        if (!currentUid.isNullOrBlank()) {
            try {
                currentUserProfile = discoverRepo.getUserProfile(currentUid)
            } catch (_: Exception) {
            }
        }
        try {
            val users = discoverRepo.getSuggestedCreators(8)
            featuredCreators = if (users.isNotEmpty()) {
                users.map { u ->
                    FeaturedCreatorItem(
                        id = u.uid,
                        name = u.displayName.ifBlank { u.username.ifBlank { "Visual Creator" } },
                        handle = if (u.username.isNotBlank()) "@${u.username}" else "@creator",
                        tagline = if (u.bio.isNotBlank()) u.bio else "Digital Artist & Visual Storyteller",
                        avatarUrl = u.avatarUrl,
                        verified = u.verified,
                        verifiedTone = u.verifiedTone
                    )
                }
            } else {
                defaultCuratedCreators
            }
        } catch (_: Exception) {
            featuredCreators = defaultCuratedCreators
        }
    }

    fun savePreferencesAndFinish() {
        SoundManager.playReaction()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: savedAccount?.uid
        if (!uid.isNullOrBlank() && followedCreatorIds.isNotEmpty()) {
            for (cId in followedCreatorIds) {
                OptimisticFollowManager.toggleFollow(
                    currentUserId = uid,
                    targetUserId = cId,
                    baseFollowing = false
                )
            }
        }
        prefs.edit().apply {
            putBoolean("show_online_status", isPresenceEnabled)
            putBoolean("read_receipts_enabled", isReadReceiptsEnabled)
            putBoolean("typing_indicator_enabled", isTypingBroadcastEnabled)
            putBoolean("push_notifications_dm", isNotificationsEnabled)
            putBoolean("push_notifications_drops", isNotificationsEnabled)
            putInt("selected_accent_index", selectedAccentIndex)
            putInt("studio_accent_color", activeAccent.toArgb())
            putBoolean("is_dark_mode", isDarkMode)
            putStringSet("post_onboarding_topics", selectedTopics.toSet())
            putBoolean("has_completed_post_onboarding", true)
            apply()
        }
        onFinish()
    }

    BackHandler(enabled = currentStep > 0) {
        SoundManager.playReaction()
        currentStep--
    }

    OverrideSystemBars(
        lightStatusBars = !isDarkMode,
        lightNavigationBars = !isDarkMode,
        layer = SystemBarLayer.SCREEN
    )

    Scaffold(
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            // Exact LoginScreen signup top bar pattern: ChevronLeft | Animated Pill Dots | Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentStep > 0) {
                    IconButton(
                        onClick = {
                            SoundManager.playReaction()
                            currentStep--
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = "Back",
                            tint = textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(38.dp))
                }

                // Expanding pill indicator dots (matching LoginScreen.kt)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until totalSteps) {
                        val isActive = i <= currentStep
                        Box(
                            modifier = Modifier
                                .width(if (i == currentStep) 20.dp else 6.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (isActive) activeAccent else textMuted.copy(alpha = 0.25f)
                                )
                                .animateContentSize()
                                .clickable(enabled = i < currentStep) {
                                    SoundManager.playReaction()
                                    currentStep = i
                                }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) { savePreferencesAndFinish() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Skip",
                        color = linkTint,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        fontFamily = InterFontFamily
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding()
        ) {
            val screenHeight = maxHeight
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally(tween(300)) { it / 2 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260)) { -it / 2 } + fadeOut(tween(200)))
                        } else {
                            (slideInHorizontally(tween(300)) { -it / 2 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260)) { it / 2 } + fadeOut(tween(200)))
                        }
                    },
                    label = "PostOnboardingSteps",
                    modifier = Modifier.fillMaxWidth()
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = screenHeight - 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (step) {
                            // ════════════════════════════════════════════════════════
                            // STEP 1 — Studio Identity & Live User Profile Preview
                            // ════════════════════════════════════════════════════════
                            0 -> {
                                StudioIdentityStepContent(
                                    profile = currentUserProfile,
                                    fallbackName = savedAccount?.displayName?.ifBlank { savedAccount.username } ?: "Creator",
                                    fallbackHandle = savedAccount?.username ?: "creator",
                                    fallbackAvatar = savedAccount?.avatarUrl.orEmpty(),
                                    accentColors = accentColors,
                                    selectedAccentIndex = selectedAccentIndex,
                                    activeAccent = activeAccent,
                                    isDarkMode = isDarkMode,
                                    cardBg = cardBg,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted,
                                    onSelectAccent = { index ->
                                        SoundManager.playReaction()
                                        selectedAccentIndex = index
                                    },
                                    onToggleDarkMode = { dark ->
                                        SoundManager.playReaction()
                                        isDarkMode = dark
                                        onToggleDarkMode?.invoke(dark)
                                        prefs.edit().putBoolean("is_dark_mode", dark).apply()
                                    }
                                )
                            }

                            // ════════════════════════════════════════════════════════
                            // STEP 2 — Privacy & Real-Time Presence
                            // ════════════════════════════════════════════════════════
                            1 -> {
                                PrivacyPresenceStepContent(
                                    activeAccent = activeAccent,
                                    isDarkMode = isDarkMode,
                                    cardBg = cardBg,
                                    cardDivider = cardDivider,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted,
                                    isPresenceEnabled = isPresenceEnabled,
                                    onPresenceChange = {
                                        SoundManager.playReaction()
                                        isPresenceEnabled = it
                                    },
                                    isReadReceiptsEnabled = isReadReceiptsEnabled,
                                    onReadReceiptsChange = {
                                        SoundManager.playReaction()
                                        isReadReceiptsEnabled = it
                                    },
                                    isTypingBroadcastEnabled = isTypingBroadcastEnabled,
                                    onTypingChange = {
                                        SoundManager.playReaction()
                                        isTypingBroadcastEnabled = it
                                    },
                                    isNotificationsEnabled = isNotificationsEnabled,
                                    onNotificationsChange = {
                                        SoundManager.playReaction()
                                        isNotificationsEnabled = it
                                    }
                                )
                            }

                            // ════════════════════════════════════════════════════════
                            // STEP 3 — Creative Network & Disciplines
                            // ════════════════════════════════════════════════════════
                            2 -> {
                                CreativeNetworkStepContent(
                                    activeAccent = activeAccent,
                                    isDarkMode = isDarkMode,
                                    cardBg = cardBg,
                                    cardDivider = cardDivider,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted,
                                    topics = creativeTopics,
                                    selectedTopics = selectedTopics,
                                    onToggleTopic = { topic ->
                                        SoundManager.playReaction()
                                        if (topic in selectedTopics) selectedTopics.remove(topic)
                                        else selectedTopics.add(topic)
                                    },
                                    creators = featuredCreators,
                                    followedIds = followedCreatorIds,
                                    onToggleFollow = { creatorId ->
                                        SoundManager.playReaction()
                                        if (creatorId in followedCreatorIds) followedCreatorIds.remove(creatorId)
                                        else followedCreatorIds.add(creatorId)
                                    }
                                )
                            }
                        }

                        // Bottom CTA Zone (exact LoginScreen borderless CupertinoPrimaryButton placement)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CupertinoPrimaryButton(
                                onClick = {
                                    SoundManager.playReaction()
                                    if (step < totalSteps - 1) {
                                        currentStep++
                                    } else {
                                        savePreferencesAndFinish()
                                    }
                                },
                                text = when (step) {
                                    0 -> "Continue to Privacy"
                                    1 -> "Continue to Network"
                                    else -> "Launch Studio Workspace"
                                }
                            )

                            if (step > 0) {
                                CupertinoSecondaryButton(
                                    onClick = {
                                        SoundManager.playReaction()
                                        currentStep--
                                    }
                                ) {
                                    Text(
                                        text = "Back",
                                        color = textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.2).sp,
                                        fontFamily = InterFontFamily
                                    )
                                }
                            } else {
                                Text(
                                    text = "You can adjust theme, privacy, and follows anytime in Settings.",
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = (-0.2).sp,
                                    color = textMuted.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center,
                                    fontFamily = InterFontFamily,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// STEP 1: STUDIO IDENTITY (USER PROFILE MINI CARD + THEME + ACCENT)
// ============================================================================

@Composable
private fun StudioIdentityStepContent(
    profile: UserProfile?,
    fallbackName: String,
    fallbackHandle: String,
    fallbackAvatar: String,
    accentColors: List<StudioAccentOption>,
    selectedAccentIndex: Int,
    activeAccent: Color,
    isDarkMode: Boolean,
    cardBg: Color,
    textPrimary: Color,
    textMuted: Color,
    onSelectAccent: (Int) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val displayName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val username = profile?.username?.ifBlank { fallbackHandle } ?: fallbackHandle
    val avatarUrl = profile?.avatarUrl?.ifBlank { fallbackAvatar } ?: fallbackAvatar
    val inkMutedProfile = OscellionProfilePalette.inkMuted(isDarkMode)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Spacer(Modifier.height(12.dp))

        StepHeroHeader(
            title = "Personalize Studio",
            subtitle = "Set your workspace theme, accent highlight, and live profile canvas.",
            textPrimary = textPrimary,
            textMuted = textMuted
        )

        Spacer(Modifier.height(22.dp))

        // Live Profile & Appearance Card (fusing UserProfile LiquidWave + LoginScreen 26dp OneUiGlassCard)
        OneUiGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            backgroundColor = cardBg,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Signature UserProfile LiquidWaveBannerCanvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                ) {
                    LiquidWaveBannerCanvas(
                        isDark = isDarkMode,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(OscellionProfilePalette.topIconBg(isDarkMode))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isDarkMode) "AMOLED DARK" else "CRISP LIGHT",
                            color = OscellionProfilePalette.inkPrimary(isDarkMode),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            fontFamily = InterFontFamily
                        )
                    }
                }

                // Overlapping Profile Sheet Seam (UserProfileScreen motif)
                val seamShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp)
                        .background(cardBg, seamShape)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(y = (-20).dp)
                                    .size(56.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(cardBg)
                                    .padding(3.dp)
                            ) {
                                IosAvatarView(
                                    name = displayName,
                                    avatarUrl = avatarUrl,
                                    size = 50.dp,
                                    gender = profile?.gender
                                )
                            }

                            Column(modifier = Modifier.offset(y = (-4).dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        color = textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.4).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontFamily = InterFontFamily
                                    )
                                    if (profile?.verified == true) {
                                        VerifiedBadge(
                                            size = 15.dp,
                                            tone = profile.verifiedTone,
                                            userId = profile.uid
                                        )
                                    }
                                }
                                Text(
                                    text = "@$username",
                                    color = inkMutedProfile,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Borderless Accent Preview Pill (respecting Zero-Border-Pill Rule)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(activeAccent)
                                .padding(horizontal = 13.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Preview",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = InterFontFamily
                            )
                        }
                    }

                    // Theme Mode Switcher inside Focus Card (exact LoginScreen option tiles)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeTile(
                            title = "Dark Mode",
                            icon = Lucide.Moon,
                            isSelected = isDarkMode,
                            activeAccent = activeAccent,
                            isDarkMode = isDarkMode,
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            onClick = { onToggleDarkMode(true) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeTile(
                            title = "Light Mode",
                            icon = Lucide.Sun,
                            isSelected = !isDarkMode,
                            activeAccent = activeAccent,
                            isDarkMode = isDarkMode,
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            onClick = { onToggleDarkMode(false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Studio Accent Selector Card (matching LoginScreen gender/option card geometry)
        OneUiGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            backgroundColor = cardBg,
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = "Studio Accent",
                color = textMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                fontFamily = InterFontFamily,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                accentColors.forEachIndexed { index, option ->
                    val isSelected = index == selectedAccentIndex
                    val rowBg = if (isSelected) {
                        option.color.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
                    } else {
                        if (isDarkMode) Color(0x10FFFFFF) else Color(0x06000000)
                    }

                    Surface(
                        onClick = { onSelectAccent(index) },
                        shape = RoundedCornerShape(14.dp),
                        color = rowBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(option.color, option.color.copy(alpha = 0.78f))
                                        )
                                    )
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    color = if (isSelected) option.color else textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    letterSpacing = (-0.2).sp,
                                    fontFamily = InterFontFamily
                                )
                                Text(
                                    text = "${option.subtitle} · ${option.mood}",
                                    color = textMuted,
                                    fontSize = 11.5.sp,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = "Selected",
                                    tint = option.color,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeTile(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    activeAccent: Color,
    isDarkMode: Boolean,
    textPrimary: Color,
    textMuted: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            activeAccent.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
        } else {
            if (isDarkMode) Color(0x10FFFFFF) else Color(0x06000000)
        },
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) activeAccent else textMuted,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                color = if (isSelected) activeAccent else textPrimary,
                fontSize = 13.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = (-0.2).sp,
                fontFamily = InterFontFamily
            )
        }
    }
}

// ============================================================================
// STEP 2: PRIVACY & PRESENCE
// ============================================================================

@Composable
private fun PrivacyPresenceStepContent(
    activeAccent: Color,
    isDarkMode: Boolean,
    cardBg: Color,
    cardDivider: Color,
    textPrimary: Color,
    textMuted: Color,
    isPresenceEnabled: Boolean,
    onPresenceChange: (Boolean) -> Unit,
    isReadReceiptsEnabled: Boolean,
    onReadReceiptsChange: (Boolean) -> Unit,
    isTypingBroadcastEnabled: Boolean,
    onTypingChange: (Boolean) -> Unit,
    isNotificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Spacer(Modifier.height(12.dp))

        StepHeroHeader(
            title = "Privacy & Presence",
            subtitle = "Manage live activity visibility, chat receipts, and notifications.",
            textPrimary = textPrimary,
            textMuted = textMuted
        )

        Spacer(Modifier.height(22.dp))

        OneUiGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            backgroundColor = cardBg,
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            ProfileStyleSwitchRow(
                title = "Live Creative Presence",
                subtitle = "Show collaborators when you are online in Studio",
                icon = Lucide.Globe,
                activeAccent = activeAccent,
                textPrimary = textPrimary,
                textMuted = textMuted,
                checked = isPresenceEnabled,
                onCheckedChange = onPresenceChange
            )

            HorizontalDivider(
                color = cardDivider,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 68.dp, end = 16.dp)
            )

            ProfileStyleSwitchRow(
                title = "Read & Delivery Receipts",
                subtitle = "Show sent, delivered, and seen status in direct chats",
                icon = Lucide.CheckCheck,
                activeAccent = activeAccent,
                textPrimary = textPrimary,
                textMuted = textMuted,
                checked = isReadReceiptsEnabled,
                onCheckedChange = onReadReceiptsChange
            )

            HorizontalDivider(
                color = cardDivider,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 68.dp, end = 16.dp)
            )

            ProfileStyleSwitchRow(
                title = "Voice & Typing Broadcast",
                subtitle = "Share live voice waveform & typing activity",
                icon = Lucide.Mic,
                activeAccent = activeAccent,
                textPrimary = textPrimary,
                textMuted = textMuted,
                checked = isTypingBroadcastEnabled,
                onCheckedChange = onTypingChange
            )

            HorizontalDivider(
                color = cardDivider,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 68.dp, end = 16.dp)
            )

            ProfileStyleSwitchRow(
                title = "Push Notifications",
                subtitle = "Instant alerts for mentions, messages, and drops",
                icon = Lucide.Bell,
                activeAccent = activeAccent,
                textPrimary = textPrimary,
                textMuted = textMuted,
                checked = isNotificationsEnabled,
                onCheckedChange = onNotificationsChange
            )
        }

        Spacer(Modifier.height(14.dp))

        // Security Assurances Card (matching LoginScreen subtle info box style inside OneUiGlassCard)
        OneUiGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            backgroundColor = cardBg,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OneUiIconBadge(
                    icon = Lucide.ShieldCheck,
                    iconColor = Color(0xFF10B981)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hardware Keystore & Enclave",
                        color = textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        fontFamily = InterFontFamily
                    )
                    Text(
                        text = "Direct chats use client-side AES-GCM encryption; local drafts stay isolated on-device.",
                        color = textMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontFamily = InterFontFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStyleSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    activeAccent: Color,
    textPrimary: Color,
    textMuted: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OneUiIconBadge(
                icon = icon,
                iconColor = activeAccent
            )
            Column {
                Text(
                    text = title,
                    color = textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    fontFamily = InterFontFamily
                )
                Text(
                    text = subtitle,
                    color = textMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontFamily = InterFontFamily
                )
            }
        }

        AppleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeTrackColor = activeAccent
        )
    }
}

// ============================================================================
// STEP 3: CREATIVE NETWORK (TOPICS + FEATURED CREATORS)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreativeNetworkStepContent(
    activeAccent: Color,
    isDarkMode: Boolean,
    cardBg: Color,
    cardDivider: Color,
    textPrimary: Color,
    textMuted: Color,
    topics: List<String>,
    selectedTopics: List<String>,
    onToggleTopic: (String) -> Unit,
    creators: List<FeaturedCreatorItem>,
    followedIds: List<String>,
    onToggleFollow: (String) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Spacer(Modifier.height(12.dp))

        StepHeroHeader(
            title = "Creative Network",
            subtitle = "Choose topics you love and follow creators to shape your feed.",
            textPrimary = textPrimary,
            textMuted = textMuted
        )

        Spacer(Modifier.height(22.dp))

        // Topics FlowRow (exact LoginScreen SIGNUP_INTERESTS chip style inside 26dp OneUiGlassCard)
        OneUiGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            backgroundColor = cardBg,
            contentPadding = PaddingValues(18.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topics.forEach { topic ->
                    val isSelected = topic in selectedTopics
                    Surface(
                        onClick = { onToggleTopic(topic) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            activeAccent.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
                        } else {
                            if (isDarkMode) Color(0x10FFFFFF) else Color(0x06000000)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = null,
                                    tint = activeAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = topic,
                                color = if (isSelected) activeAccent else textPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = (-0.2).sp,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Suggested Creators Card (fusing LoginSavedAccountCard + UserProfile Follow pill)
        OneUiGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            backgroundColor = cardBg,
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            Text(
                text = "Suggested Creators",
                color = textMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                fontFamily = InterFontFamily,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            creators.forEachIndexed { index, creator ->
                val isFollowed = creator.id in followedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosAvatarView(
                        name = creator.name,
                        avatarUrl = creator.avatarUrl,
                        size = 44.dp
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = creator.name,
                                color = textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.3).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = InterFontFamily,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (creator.verified) {
                                VerifiedBadge(
                                    size = 14.dp,
                                    tone = creator.verifiedTone,
                                    userId = creator.id
                                )
                            }
                        }
                        Text(
                            text = "${creator.handle} · ${creator.tagline}",
                            color = textMuted,
                            fontSize = 12.sp,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = InterFontFamily
                        )
                    }

                    // Borderless Follow Pill (matching UserProfileScreen)
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFollowed) OscellionProfilePalette.softPill(isDarkMode) else activeAccent
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onToggleFollow(creator.id) }
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isFollowed) {
                                Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = null,
                                    tint = textPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = if (isFollowed) "Following" else "Follow",
                                color = if (isFollowed) textPrimary else Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }

                if (index < creators.lastIndex) {
                    HorizontalDivider(
                        color = cardDivider,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// SHARED CENTERED TYPOGRAPHIC HERO (MATCHING LOGINSCREEN)
// ============================================================================

@Composable
private fun StepHeroHeader(
    title: String,
    subtitle: String,
    textPrimary: Color,
    textMuted: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary,
            letterSpacing = (-0.6).sp,
            textAlign = TextAlign.Center,
            fontFamily = InterFontFamily
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = textMuted,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.2).sp,
            lineHeight = 18.sp,
            fontFamily = InterFontFamily,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

// ============================================================================
// DATA MODELS & DEFAULT CREATORS
// ============================================================================

private data class StudioAccentOption(
    val color: Color,
    val title: String,
    val subtitle: String,
    val mood: String
)

data class FeaturedCreatorItem(
    val id: String,
    val name: String,
    val handle: String,
    val tagline: String,
    val avatarUrl: String,
    val featuredReelTitle: String = "4K Cinematic Flash",
    val reelDuration: String = "0:30",
    val verified: Boolean = false,
    val verifiedTone: String? = null
)

private val defaultCuratedCreators = listOf(
    FeaturedCreatorItem(
        id = "creator_elena",
        name = "Elena Rostova",
        handle = "@elena_color",
        tagline = "Cinema Colorist • DaVinci & ARRI 35mm LUTs",
        avatarUrl = "",
        featuredReelTitle = "Teal & Orange ARRI 35mm LUT",
        reelDuration = "0:45"
    ),
    FeaturedCreatorItem(
        id = "creator_marcus",
        name = "Marcus Vance",
        handle = "@marcusvfx",
        tagline = "3D Lighting & Procedural Motion",
        avatarUrl = "",
        featuredReelTitle = "Procedural Kinetic Spark FX",
        reelDuration = "0:30"
    ),
    FeaturedCreatorItem(
        id = "creator_aria",
        name = "Aria Tanaka",
        handle = "@ariatimeline",
        tagline = "Visual Storyteller & Editorial Director",
        avatarUrl = "",
        featuredReelTitle = "Tokyo Neon Night Editorial",
        reelDuration = "0:52"
    ),
    FeaturedCreatorItem(
        id = "creator_devon",
        name = "Devon Reed",
        handle = "@devonaudio",
        tagline = "Cinematic Soundscapes & Spatial Foley",
        avatarUrl = "",
        featuredReelTitle = "Dolby Atmos Spatial Foley Mix",
        reelDuration = "1:14"
    )
)
