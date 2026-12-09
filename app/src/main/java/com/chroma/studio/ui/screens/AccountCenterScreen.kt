package com.chroma.studio.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.BuildConfig
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.chat.ui.components.OneUiGradientStyle
import com.chroma.studio.data.AppUpdateCheckerLogic
import com.chroma.studio.data.AppUpdateInstallStage
import com.chroma.studio.data.AppUpdateManager
import com.chroma.studio.data.AppUpdateRelease
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.*
import com.chroma.studio.ui.components.ChromaOneUiHeaderBackdrop
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.GsonBuilder
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AccountCenterScreen(
    onNavigateToProfileIdentity: (UserProfile) -> Unit,
    onNavigateToSecurity: (UserProfile) -> Unit,
    onNavigateToPrivacy: (UserProfile) -> Unit,
    onNavigateToNotifications: (UserProfile) -> Unit,
    onNavigateToCallAudio: (() -> Unit)? = null,
    onNavigateToArchives: (UserProfile) -> Unit,
    onNavigateToActivityHistory: (UserProfile) -> Unit,
    onNavigateToAppearance: (() -> Unit)? = null,
    onNavigateToPrivacyTerms: () -> Unit = {},
    onNavigateToSwitchLab: (() -> Unit)? = null,
    onNavigateToUpgradeToPro: () -> Unit = {},
    onNavigateToCreatorInsights: (() -> Unit)? = null,
    onNavigateToReportsAppeals: (() -> Unit)? = null,
    onSwitchAccountSelected: ((com.chroma.studio.data.SavedAccount) -> Unit)? = null,
    onAddAccountClick: (() -> Unit)? = null,
    onReplayAppTour: (() -> Unit)? = null,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isExportingData by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showScheduleUpdateSheet by remember { mutableStateOf(false) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }
    val isDebugBuild = remember(context) {
        (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    val availableUpdateRelease by AppUpdateManager.availableRelease.collectAsState()
    val isCheckingUpdate by AppUpdateManager.isChecking.collectAsState()
    val updateInstallStage by AppUpdateManager.installStage.collectAsState()
    val lastCheckedAtMs by AppUpdateManager.lastCheckedAtMs.collectAsState()
    val scheduledInstallAtMs by AppUpdateManager.scheduledInstallAtMs.collectAsState()

    val unknownSourcesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        AppUpdateManager.onUnknownSourcesPermissionReturned(context)
    }

    LaunchedEffect(Unit) {
        AppUpdateManager.startObserving(context)
    }

    // One UI Theme Synchronization
    val prefs = remember { context.getSharedPreferences("chat_ui_preferences", Context.MODE_PRIVATE) }
    var gradientStyle by remember {
        val savedName = prefs.getString("one_ui_gradient_style", OneUiGradientStyle.GALAXY_AI.name)
        mutableStateOf(
            try {
                OneUiGradientStyle.valueOf(savedName ?: "GALAXY_AI")
            } catch (_: Exception) {
                OneUiGradientStyle.GALAXY_AI
            }
        )
    }

    fun cycleGradientStyle() {
        val styles = OneUiGradientStyle.entries
        val next = styles[(styles.indexOf(gradientStyle) + 1) % styles.size]
        gradientStyle = next
        prefs.edit().putString("one_ui_gradient_style", next.name).apply()
        SoundManager.playReaction()
    }

    // One UI Collapsing Engine with Magnetic Auto-Snap
    val expandedHeightDp: Dp = 240.dp
    val maxCollapsePx = remember(density) { with(density) { expandedHeightDp.toPx() } }
    var collapseOffsetPx by remember(maxCollapsePx) { mutableFloatStateOf(maxCollapsePx) }
    var snapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val collapseProgress = remember(collapseOffsetPx, maxCollapsePx) {
        if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
    }

    val largeTitleAlpha = (1f - (collapseProgress / 0.45f)).coerceIn(0f, 1f)
    val subtitleAlpha = (1f - (collapseProgress / 0.35f)).coerceIn(0f, 1f)
    val badgeAlpha = (1f - (collapseProgress / 0.30f)).coerceIn(0f, 1f)
    val compactTitleAlpha = ((collapseProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val gradientAlpha = if (gradientStyle == OneUiGradientStyle.SOLID) 0f else (1f - (collapseProgress / 0.85f)).coerceIn(0f, 1f)

    fun animateSnapTo(targetFraction: Float) {
        val targetPx = (targetFraction.coerceIn(0f, 1f)) * maxCollapsePx
        snapJob?.cancel()
        snapJob = coroutineScope.launch {
            animate(
                initialValue = collapseOffsetPx,
                targetValue = targetPx,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ ->
                collapseOffsetPx = value
            }
        }
    }

    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.Drag && snapJob?.isActive == true) {
                    snapJob?.cancel()
                }
                val deltaY = available.y
                if (deltaY < 0f && collapseOffsetPx < maxCollapsePx) {
                    val newOffset = (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                    val consumedY = -(newOffset - collapseOffsetPx)
                    collapseOffsetPx = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.Drag && snapJob?.isActive == true) {
                    snapJob?.cancel()
                }
                val deltaY = available.y
                if (deltaY > 0f && collapseOffsetPx > 0f) {
                    val newOffset = (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                    val consumedY = -(newOffset - collapseOffsetPx)
                    collapseOffsetPx = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val progress = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx)
                if (available.y < -300f && progress < 0.99f && progress > 0.05f) {
                    snapJob?.cancel()
                    snapJob = coroutineScope.launch {
                        animate(
                            initialValue = collapseOffsetPx,
                            targetValue = maxCollapsePx,
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { value, _ ->
                            collapseOffsetPx = value
                        }
                    }
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val progress = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx)
                if (progress > 0.01f && progress < 0.99f) {
                    val targetPx = when {
                        available.y < -300f -> maxCollapsePx
                        available.y > 300f -> 0f
                        progress >= 0.5f -> maxCollapsePx
                        else -> 0f
                    }
                    snapJob?.cancel()
                    snapJob = coroutineScope.launch {
                        animate(
                            initialValue = collapseOffsetPx,
                            targetValue = targetPx,
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { value, _ ->
                            collapseOffsetPx = value
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val screenBgColor = if (!isDark) Color(0xFFF2F4F7) else Color(0xFF000000)
    val cardBgColor = if (!isDark) Color(0xFFFFFFFF) else Color(0xFF17171A)
    val cardBorderColor = if (!isDark) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.07f)
    val dividerColor = if (!isDark) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.08f)
    val textDark = if (!isDark) Color(0xFF0A0A0C) else Color(0xFFF2F2F7)
    val textMuted = if (!isDark) Color(0xFF71717A) else Color(0xFF8E8E93)
    val activeAccent = if (gradientStyle == OneUiGradientStyle.SOLID) Color(0xFF0381FE) else gradientStyle.primaryColor

    val currentExpandedHeightDp = with(density) {
        (maxCollapsePx - collapseOffsetPx).coerceAtLeast(0f).toDp()
    }

    val savedAccount = remember { com.chroma.studio.data.SavedAccountManager.getSavedAccounts(context).firstOrNull() }
    val effectiveUid = currentUserId ?: savedAccount?.uid

    LaunchedEffect(effectiveUid) {
        if (effectiveUid != null) {
            try {
                profile = com.chroma.studio.data.DiscoverRepository.getInstance().getUserProfile(effectiveUid)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            if (profile == null) {
                val authUser = FirebaseAuth.getInstance().currentUser
                profile = UserProfile(
                    uid = effectiveUid,
                    displayName = authUser?.displayName?.takeIf { it.isNotBlank() } ?: savedAccount?.displayName.orEmpty(),
                    username = savedAccount?.username.orEmpty(),
                    avatarUrl = savedAccount?.avatarUrl.orEmpty()
                )
            }
        }
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBgColor)
            .nestedScroll(nestedScrollConnection)
    ) {
        // 1. Exact Chroma Studio System Gradient Backdrop
        ChromaOneUiHeaderBackdrop(
            expandedHeightDp = expandedHeightDp,
            collapseProgress = collapseProgress,
            gradientAlpha = gradientAlpha,
            isDark = isDark,
            screenBgColor = screenBgColor
        )

        Column(modifier = Modifier.fillMaxSize()) {
            val toolbarBgAlpha = (collapseProgress * 0.94f).coerceIn(0f, 0.94f)

            // Top Status Bar Spacer
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(screenBgColor.copy(alpha = toolbarBgAlpha))
            )

            // 2. Expanded Viewing Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(currentExpandedHeightDp),
                contentAlignment = Alignment.Center
            ) {
                if (largeTitleAlpha > 0.01f) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                alpha = largeTitleAlpha
                                translationY = -collapseProgress * with(density) { 20.dp.toPx() }
                                val scale = 1f - (collapseProgress * 0.05f)
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        // Badge Pill
                        // Large One UI Title
                        Text(
                            text = "Settings",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.6).sp,
                            color = textDark,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Dynamic Subtitle
                        Text(
                            text = profile?.displayName?.ifBlank { "Preferences & Account" } ?: "Preferences & Account",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
                        )
                    }
                }
            }

            // 3. Sticky Compact One UI Toolbar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBgColor.copy(alpha = toolbarBgAlpha))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Back Chevron + Compact Title
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    SoundManager.playReaction()
                                    onBack()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.ArrowLeft,
                                contentDescription = "Back",
                                tint = textDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = "Settings",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                alpha = compactTitleAlpha
                                translationY = (1f - compactTitleAlpha) * with(density) { 4.dp.toPx() }
                            }
                        )
                    }

                    // Right: Theme cycle pill + Done
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (!isDark) Color.Black.copy(0.06f) else Color.White.copy(0.10f))
                                .clickable { cycleGradientStyle() }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (gradientStyle == OneUiGradientStyle.SOLID) Color(0xFF0055FF)
                                            else gradientStyle.orbColor
                                        )
                                )
                                Text(
                                    text = gradientStyle.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textDark
                                )
                            }
                        }

                        Text(
                            text = "Done",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    SoundManager.playReaction()
                                    onBack()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }

                if (collapseProgress > 0.85f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(dividerColor)
                    )
                }
            }

            // 4. Content Area
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    OscellionLoadingSpinner(color = activeAccent)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // One UI Squircle Search Bar
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (!isDark) Color(0xFFE9E9EE) else Color(0xFF1E1E22))
                                .border(1.dp, cardBorderColor, RoundedCornerShape(22.dp))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Lucide.Search,
                                    contentDescription = null,
                                    tint = textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search settings...",
                                            color = textMuted,
                                            fontSize = 14.5.sp,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = textDark,
                                            fontSize = 14.5.sp,
                                            fontFamily = InterFontFamily
                                        ),
                                        cursorBrush = SolidColor(activeAccent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Lucide.X,
                                        contentDescription = "Clear",
                                        tint = textMuted,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { searchQuery = "" }
                                    )
                                }
                            }
                        }
                    }

                    // Profile Card (One UI 26.dp Squircle)
                    item {
                        val userEmail = FirebaseAuth.getInstance().currentUser?.email
                        OneUiSettingsProfileCard(
                            displayName = profile?.displayName?.ifBlank { "Oscellion Creator" } ?: "Oscellion Creator",
                            handleOrEmail = if (!profile?.username.isNullOrBlank()) "@${profile?.username}" else (userEmail ?: "Oscellion Account"),
                            avatarUrl = profile?.avatarUrl,
                            accentColor = activeAccent,
                            cardBgColor = cardBgColor,
                            cardBorderColor = cardBorderColor,
                            textDark = textDark,
                            textMuted = textMuted,
                            onClick = {
                                val p = profile
                                if (p != null) {
                                    onNavigateToProfileIdentity(p)
                                } else {
                                    ToastManager.showToast("Please sign in to customize your profile identity")
                                }
                            }
                        )
                    }

                    // Section 1: Core Preferences & Account (filtered by searchQuery)
                    item {
                        val q = searchQuery.trim().lowercase()
                        fun matchesSearch(vararg terms: String): Boolean =
                            q.isEmpty() || terms.any { it.lowercase().contains(q) }
                        fun withProfile(action: (UserProfile) -> Unit) {
                            val p = profile
                            if (p != null) {
                                action(p)
                            } else if (isLoading) {
                                ToastManager.showToast("Loading profile... please try again in a moment")
                            } else {
                                ToastManager.showToast("Please sign in to edit profile settings")
                            }
                        }

                        val showProfileRow = matchesSearch("Profile", "Identity", "Name", "avatar", "bio", "handles")
                        val showSecurityRow = matchesSearch("Security", "Access", "Password", "Delete Account", "logins", "biometric")
                        val showPrivacyRow = matchesSearch("Privacy", "Interaction", "visibility", "mentions", "blocking", "blocked")
                        val showNotifRow = matchesSearch("Notifications", "Alerts", "Push", "tones", "vibration")
                        val showCallAudioRow = onNavigateToCallAudio != null && matchesSearch("Callertune", "Ringtone", "Call", "Music", "Audio", "Tune")
                        val showArchivesRow = matchesSearch("Archived", "Creatives", "restore")
                        val showActivityRow = matchesSearch("Activity", "Liked", "saved", "shared", "history")
                        val showAppearanceRow = matchesSearch("Appearance", "Themes", "Dark mode", "chat bubbles", "accent", "wallpaper")
                        val showSwitchLabRow = isDebugBuild && onNavigateToSwitchLab != null && matchesSearch("Switch", "Toggle", "Lab", "Spring", "Physics")

                        if (showProfileRow || showSecurityRow || showPrivacyRow || showNotifRow || showCallAudioRow || showArchivesRow || showActivityRow || showAppearanceRow || showSwitchLabRow) {
                            OneUiSettingsCardGroup(
                                title = "Core Preferences & Privacy",
                                cardBgColor = cardBgColor,
                                cardBorderColor = cardBorderColor,
                                dividerColor = dividerColor,
                                textMuted = textMuted
                            ) {
                                var renderedAny = false
                                @Composable
                                fun maybeDivider() {
                                    if (renderedAny) HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                                    renderedAny = true
                                }

                                if (showProfileRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Profile & Identity",
                                        subtitle = "Name, avatar, bio, and social handles",
                                        icon = LucideFilled.User,
                                        iconTint = Color(0xFF0381FE),
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { withProfile(onNavigateToProfileIdentity) }
                                    )
                                }
                                if (showSecurityRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Security & Access",
                                        subtitle = "Password, biometric lock, and account deletion",
                                        icon = LucideFilled.ShieldCheck,
                                        iconTint = Color(0xFF0381FE),
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { withProfile(onNavigateToSecurity) }
                                    )
                                }
                                if (showPrivacyRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Privacy & Interaction",
                                        subtitle = "Account visibility, mentions, and blocked accounts",
                                        icon = LucideFilled.Lock,
                                        iconTint = Color(0xFF0381FE),
                                        valueText = if (profile?.isPrivateAccount == true) "Private" else "Public",
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { withProfile(onNavigateToPrivacy) }
                                    )
                                }
                                if (showNotifRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Notifications & Alerts",
                                        subtitle = "Push notifications, tones, and vibration",
                                        icon = LucideFilled.Bell,
                                        iconTint = Color(0xFF0381FE),
                                        valueText = if (profile?.pushNotificationsEnabled == true) "On" else "Off",
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { withProfile(onNavigateToNotifications) }
                                    )
                                }
                                if (showCallAudioRow && onNavigateToCallAudio != null) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Callertune & Ringtone",
                                        subtitle = "Online CallerTune & local device ringtone (app only)",
                                        icon = Lucide.Music,
                                        iconTint = Color(0xFFEC4899),
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = onNavigateToCallAudio
                                    )
                                }
                                if (showArchivesRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Archived Creatives",
                                        subtitle = "View and restore your archived creations",
                                        icon = LucideFilled.Archive,
                                        iconTint = Color(0xFF0381FE),
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { withProfile(onNavigateToArchives) }
                                    )
                                }
                                if (showActivityRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Your Activity",
                                        subtitle = "Liked, saved, and shared posts history",
                                        icon = LucideFilled.History,
                                        iconTint = Color(0xFF0381FE),
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { withProfile(onNavigateToActivityHistory) }
                                    )
                                }
                                if (showAppearanceRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Appearance & Themes",
                                        subtitle = "Dark mode, chat bubbles, and accent styling",
                                        icon = LucideFilled.Palette,
                                        iconTint = Color(0xFF0381FE),
                                        valueText = if (isDark) "Dark" else "Light",
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { onNavigateToAppearance?.invoke() }
                                    )
                                }
                                if (showSwitchLabRow) {
                                    maybeDivider()
                                    OneUiSettingsRow(
                                        title = "Toggle Switch Lab",
                                        subtitle = "Spring physics solver & live telemetry",
                                        icon = LucideFilled.Sliders,
                                        iconTint = Color(0xFF0055FF),
                                        valueText = "Lab",
                                        textDark = textDark,
                                        textMuted = textMuted,
                                        onClick = { onNavigateToSwitchLab.invoke() }
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Data & Account
                    item {
                        OneUiSettingsCardGroup(
                            title = "Data & Account",
                            cardBgColor = cardBgColor,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            textMuted = textMuted
                        ) {
                            OneUiSettingsRow(
                                title = if (profile?.verified == true) "Oscellion Pro & Verified Badge" else "Upgrade to Pro",
                                subtitle = if (profile?.verified == true) {
                                    "Manage Pro pass, custom badge color & status"
                                } else {
                                    "Apply for Verified Badge, Luxury colors & track progress"
                                },
                                icon = Lucide.Sparkles,
                                iconTint = Color(0xFF8B5CF6),
                                textDark = textDark,
                                textMuted = textMuted,
                                onClick = onNavigateToUpgradeToPro
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                            OneUiSettingsRow(
                                title = "Download My Information",
                                subtitle = if (isExportingData) "Preparing full archive..." else "Export profile, works, flashes, stories & drafts",
                                icon = LucideFilled.Download,
                                iconTint = Color(0xFF0055FF),
                                textDark = textDark,
                                textMuted = textMuted,
                                onClick = {
                                    val p = profile ?: return@OneUiSettingsRow
                                    if (isExportingData) return@OneUiSettingsRow
                                    isExportingData = true
                                    coroutineScope.launch {
                                        try {
                                            val shareUri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                val works = try { com.chroma.studio.data.DiscoverRepository.getInstance().getWorksByUser(p.uid) } catch (_: Exception) { emptyList() }
                                                val flashes = try { com.chroma.studio.data.FlashRepository().getFlashesByUser(p.uid) } catch (_: Exception) { emptyList() }
                                                val stories = try { com.chroma.studio.data.StoryRepository().fetchUserStoryArchive(p.uid) } catch (_: Exception) { emptyList() }
                                                val localProjects = try { com.chroma.studio.data.WorkRepository(context).loadActiveWorks() } catch (_: Exception) { emptyList() }
                                                val localDrafts = try { com.chroma.studio.data.DraftPostRepository(context).draftsFlow.value } catch (_: Exception) { emptyList() }
                                                val bundle = mapOf(
                                                    "exportedAt" to System.currentTimeMillis(),
                                                    "profile" to p,
                                                    "publishedWorks" to works,
                                                    "publishedFlashes" to flashes,
                                                    "storyArchive" to stories,
                                                    "localStudioProjects" to localProjects.map { mapOf("id" to it.id, "name" to it.name, "description" to it.description, "createdAt" to it.createdAt) },
                                                    "savedDrafts" to localDrafts
                                                )
                                                val json = GsonBuilder().setPrettyPrinting().create().toJson(bundle)
                                                val exportDir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
                                                val safeHandle = p.username.ifBlank { p.uid.take(8) }.replace(Regex("[^A-Za-z0-9_-]"), "")
                                                val outFile = java.io.File(exportDir, "oscellion_data_export_$safeHandle.json")
                                                outFile.writeText(json)
                                                androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", outFile)
                                            }
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_SUBJECT, "My Oscellion Complete Data Archive")
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Download My Information"))
                                        } catch (e: Exception) {
                                            ToastManager.showToast("Export failed: ${e.localizedMessage ?: "Try again"}")
                                        } finally {
                                            isExportingData = false
                                        }
                                    }
                                }
                            )

                            if (onReplayAppTour != null) {
                                HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                                OneUiSettingsRow(
                                    title = "Interactive App Tour",
                                    subtitle = "Pointed walkthrough of Studio, Explore, Community & Profile",
                                    icon = Lucide.Compass,
                                    iconTint = Color(0xFF0A84FF),
                                    textDark = textDark,
                                    textMuted = textMuted,
                                    onClick = { onReplayAppTour.invoke() }
                                )
                            }

                            if (onNavigateToCreatorInsights != null) {
                                HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                                OneUiSettingsRow(
                                    title = "Creator Insights & Views",
                                    subtitle = "Flash views, watch retention & remix analytics",
                                    icon = Lucide.ChartColumn,
                                    iconTint = Color(0xFF0A84FF),
                                    textDark = textDark,
                                    textMuted = textMuted,
                                    onClick = { onNavigateToCreatorInsights.invoke() }
                                )
                            }

                            if (onNavigateToReportsAppeals != null) {
                                HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                                OneUiSettingsRow(
                                    title = "Safety, Reports & Appeals",
                                    subtitle = "Track submitted reports and moderation notices",
                                    icon = Lucide.ShieldCheck,
                                    iconTint = Color(0xFF10B981),
                                    textDark = textDark,
                                    textMuted = textMuted,
                                    onClick = { onNavigateToReportsAppeals.invoke() }
                                )
                            }

                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                            OneUiSettingsRow(
                                title = "Switch Account",
                                subtitle = "Switch between saved creator accounts on this device",
                                icon = Lucide.Users,
                                iconTint = Color(0xFF6366F1),
                                textDark = textDark,
                                textMuted = textMuted,
                                onClick = { showAccountSwitcherSheet = true }
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                            OneUiSettingsRow(
                                title = "Privacy Policy and Terms",
                                subtitle = "Legal agreements, terms, and data safety",
                                icon = LucideFilled.FileText,
                                iconTint = Color(0xFF0055FF),
                                textDark = textDark,
                                textMuted = textMuted,
                                onClick = onNavigateToPrivacyTerms
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                            OneUiSettingsRow(
                                title = "Sign Out",
                                subtitle = "Log out from this device",
                                icon = LucideFilled.LogOut,
                                iconTint = Color(0xFFEF4444),
                                isDestructive = true,
                                textDark = textDark,
                                textMuted = textMuted,
                                onClick = { showSignOutConfirm = true }
                            )
                        }
                    }

                    // Section 3: Software Updates (Placed at the very end of Settings; Direct/APK flavor only)
                    if (com.chroma.studio.BuildConfig.ENABLE_SELF_OTA) {
                        item {
                        val q = searchQuery.trim().lowercase()
                        val showUpdatesSection = q.isEmpty() || listOf(
                            "update", "updates", "software", "version", "download",
                            "install", "schedule", "upgrade", "check"
                        ).any { it.contains(q) || q.contains(it) }

                        if (showUpdatesSection) {
                            SettingsSoftwareUpdatesSection(
                                release = availableUpdateRelease,
                                installStage = updateInstallStage,
                                isChecking = isCheckingUpdate,
                                lastCheckedAtMs = lastCheckedAtMs,
                                scheduledInstallAtMs = scheduledInstallAtMs,
                                activeAccent = activeAccent,
                                isDark = isDark,
                                cardBgColor = cardBgColor,
                                cardBorderColor = cardBorderColor,
                                dividerColor = dividerColor,
                                textDark = textDark,
                                textMuted = textMuted,
                                onCheckNow = {
                                    AppUpdateManager.checkForUpdates(
                                        context = context,
                                        forceCheck = true,
                                        openSheetOnResult = false
                                    )
                                },
                                onDownload = { rel ->
                                    AppUpdateManager.startInAppDownload(context, rel)
                                },
                                onCancelDownload = {
                                    AppUpdateManager.cancelDownload()
                                },
                                onInstallNow = { apkPath ->
                                    AppUpdateManager.commitInAppPackageInstall(context, apkPath)
                                },
                                onInstallLater = { rel ->
                                    AppUpdateManager.installLater(context, rel)
                                },
                                onOpenScheduleSheet = {
                                    showScheduleUpdateSheet = true
                                },
                                onCancelSchedule = {
                                    AppUpdateManager.cancelScheduledInstall(context)
                                    ToastManager.showToast("Scheduled install cancelled")
                                },
                                onAllowInstallPermission = {
                                    unknownSourcesSettingsLauncher.launch(
                                        AppUpdateManager.buildUnknownSourcesPermissionIntent(context)
                                    )
                                }
                            )
                        }
                        }
                    }

                    item {
                        Spacer(Modifier.height(32.dp))
                    }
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
                showSignOutConfirm = false
                onLogout()
            },
            dismissText = "Cancel",
            onDismiss = { showSignOutConfirm = false },
            isDestructive = true
        )
    }

    if (showScheduleUpdateSheet && availableUpdateRelease != null) {
        val targetRelease = availableUpdateRelease!!
        ScheduleUpdateBottomSheet(
            release = targetRelease,
            isApkCached = AppUpdateManager.isCachedApkReady(context, targetRelease),
            scheduledInstallAtMs = scheduledInstallAtMs,
            isDarkMode = isDark,
            onDismiss = { showScheduleUpdateSheet = false },
            onConfirmSchedule = { triggerAtMs ->
                showScheduleUpdateSheet = false
                AppUpdateManager.scheduleUpdateInstall(
                    context = context,
                    release = targetRelease,
                    triggerAtMs = triggerAtMs,
                    downloadNowIfMissing = true
                )
            },
            onCancelExistingSchedule = {
                AppUpdateManager.cancelScheduledInstall(context)
                showScheduleUpdateSheet = false
                ToastManager.showToast("Scheduled install cancelled")
            }
        )
    }

    if (showAccountSwitcherSheet) {
        AccountSwitcherSheet(
            activeUid = effectiveUid,
            onDismiss = { showAccountSwitcherSheet = false },
            onSwitchAccount = { acct ->
                com.chroma.studio.data.SavedAccountManager.saveAccount(context, acct)
                onSwitchAccountSelected?.invoke(acct) ?: onLogout()
            },
            onAddAccount = {
                onAddAccountClick?.invoke() ?: onLogout()
            }
        )
    }
}

// ── Software Updates Section inside Settings ──────────────────────────────────
@Composable
private fun SettingsSoftwareUpdatesSection(
    release: AppUpdateRelease?,
    installStage: AppUpdateInstallStage,
    isChecking: Boolean,
    lastCheckedAtMs: Long,
    scheduledInstallAtMs: Long?,
    activeAccent: Color,
    isDark: Boolean,
    cardBgColor: Color,
    cardBorderColor: Color,
    dividerColor: Color,
    textDark: Color,
    textMuted: Color,
    onCheckNow: () -> Unit,
    onDownload: (AppUpdateRelease) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: (String) -> Unit,
    onInstallLater: (AppUpdateRelease) -> Unit,
    onOpenScheduleSheet: () -> Unit,
    onCancelSchedule: () -> Unit,
    onAllowInstallPermission: () -> Unit
) {
    val context = LocalContext.current
    val nowMs = remember(lastCheckedAtMs, scheduledInstallAtMs, release) { System.currentTimeMillis() }
    val cachedApkPath = remember(release, installStage) {
        release?.let { AppUpdateManager.getCachedApkPathForRelease(context, it) }
    }
    val downloadingState = installStage as? AppUpdateInstallStage.Downloading
    val installingState = installStage as? AppUpdateInstallStage.Installing
    val permissionState = installStage as? AppUpdateInstallStage.PermissionRequired
    val errorState = installStage as? AppUpdateInstallStage.Error
    var showReleaseNotes by remember { mutableStateOf(false) }

    OneUiSettingsCardGroup(
        title = "Software Updates",
        cardBgColor = cardBgColor,
        cardBorderColor = cardBorderColor,
        dividerColor = dividerColor,
        textMuted = textMuted
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Row: icon badge, single-line title + status subtitle, trailing status pill
            val badgeTint = if (release != null) activeAccent else Color(0xFF10B981)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OneUiIconBadge(
                    icon = if (release != null) Lucide.Rocket else Lucide.ShieldCheck,
                    iconColor = badgeTint
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (release != null) {
                            "v${release.latestVersion} Available"
                        } else {
                            "Oscellion v${BuildConfig.VERSION_NAME}"
                        },
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textDark,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isChecking -> "Checking release channel…"
                            release != null && cachedApkPath != null ->
                                "Verified (${release.sizeLabel.ifBlank { "APK" }}) • Ready to install"
                            release != null ->
                                "v${BuildConfig.VERSION_NAME} → v${release.latestVersion} • ${release.sizeLabel.ifBlank { "APK" }}"
                            else ->
                                "Latest installed • ${AppUpdateCheckerLogic.formatRelativeCheckTime(lastCheckedAtMs, nowMs)}"
                        },
                        fontSize = 12.sp,
                        color = textMuted,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeTint.copy(alpha = 0.13f))
                        .border(1.dp, badgeTint.copy(alpha = 0.24f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                color = badgeTint,
                                strokeWidth = 1.6.dp,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                        Text(
                            text = when {
                                isChecking -> "CHECKING"
                                cachedApkPath != null -> "READY"
                                release != null -> "NEW"
                                else -> "UP TO DATE"
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            color = badgeTint,
                            fontFamily = InterFontFamily
                        )
                    }
                }
            }

            if (release == null) {
                // Up to date Check CTA (custom HIG tactile capsule without hairline border)
                HigPressable(
                    onClick = {
                        if (!isChecking) {
                            SoundManager.playReaction()
                            onCheckNow()
                        }
                    },
                    enabled = !isChecking,
                    pressedScale = 0.96f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                if (isChecking) {
                                    if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF1F4FA)
                                } else {
                                    if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFEEF2F8)
                                }
                            )
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val contentTint = if (isChecking) textMuted else textDark
                        if (isChecking) {
                            CircularProgressIndicator(
                                color = activeAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(Lucide.RefreshCw, contentDescription = null, tint = contentTint, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isChecking) "Checking for Updates…" else "Check for Updates",
                            color = contentTint,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = InterFontFamily
                        )
                    }
                }
            } else {
                // Summary & Expandable Release Highlights
                if (release.summary.isNotBlank() || release.highlights.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF6F8FC))
                            .clickable(enabled = release.highlights.isNotEmpty()) {
                                showReleaseNotes = !showReleaseNotes
                            }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (release.summary.isNotBlank()) {
                            Text(
                                text = release.summary,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = textDark.copy(alpha = 0.9f),
                                fontFamily = InterFontFamily
                            )
                        }
                        if (release.highlights.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showReleaseNotes) "Hide release notes" else "View ${release.highlights.size} release highlights",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeAccent,
                                    fontFamily = InterFontFamily
                                )
                                Icon(
                                    imageVector = if (showReleaseNotes) Lucide.ChevronUp else Lucide.ChevronDown,
                                    contentDescription = null,
                                    tint = activeAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            AnimatedVisibility(visible = showReleaseNotes) {
                                Column(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    release.highlights.forEach { item ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 6.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(activeAccent)
                                            )
                                            Text(
                                                text = item,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = textMuted,
                                                fontFamily = InterFontFamily
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Scheduled Status Banner
                if (scheduledInstallAtMs != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeAccent.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Lucide.CalendarClock, null, tint = activeAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Scheduled: ${AppUpdateCheckerLogic.formatScheduledTimeLabel(scheduledInstallAtMs, nowMs)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = activeAccent,
                                fontFamily = InterFontFamily
                            )
                        }
                        Text(
                            text = "Cancel",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFEF4444),
                            fontFamily = InterFontFamily,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCancelSchedule() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Download / Install Progress or Permission / Error States
                if (downloadingState != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { downloadingState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = activeAccent,
                            trackColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val downloaded = AppUpdateCheckerLogic.formatBytesMb(downloadingState.bytesDownloaded)
                            val total = if (downloadingState.totalBytes > 0L) {
                                AppUpdateCheckerLogic.formatBytesMb(downloadingState.totalBytes)
                            } else release.sizeLabel
                            Text(
                                text = "$downloaded / $total (${(downloadingState.progress * 100).toInt()}%)",
                                fontSize = 11.5.sp,
                                color = textMuted,
                                fontFamily = InterFontFamily
                            )
                            Text(
                                text = "Cancel",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEF4444),
                                fontFamily = InterFontFamily,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCancelDownload() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else if (installingState != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeAccent.copy(alpha = 0.12f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = activeAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = installingState.statusText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textDark,
                            fontFamily = InterFontFamily
                        )
                    }
                } else {
                    if (permissionState != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFFF9F0A).copy(alpha = 0.14f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Allow app installs to update directly in Oscellion",
                                fontSize = 12.sp,
                                color = textDark,
                                fontFamily = InterFontFamily,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "Allow",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF9F0A),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onAllowInstallPermission() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (errorState != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Lucide.ShieldAlert, null, tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                            Text(
                                text = errorState.message,
                                fontSize = 12.sp,
                                color = Color(0xFFEF4444),
                                fontFamily = InterFontFamily
                            )
                        }
                    }

                    // Primary Action Pill: Install Now (when cached) OR Download (when remote)
                    val targetApkPath = cachedApkPath ?: errorState?.downloadedApkPath
                    val pillColor = if (!targetApkPath.isNullOrBlank() && permissionState == null) {
                        Color(0xFF10B981)
                    } else {
                        activeAccent
                    }
                    HigPressable(
                        onClick = {
                            SoundManager.playReaction()
                            if (permissionState != null) {
                                onAllowInstallPermission()
                            } else if (!targetApkPath.isNullOrBlank()) {
                                onInstallNow(targetApkPath)
                            } else {
                                onDownload(release)
                            }
                        },
                        pressedScale = 0.96f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(pillColor, pillColor.copy(alpha = 0.88f))
                                    )
                                ),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    permissionState != null -> Lucide.ShieldCheck
                                    !targetApkPath.isNullOrBlank() -> Lucide.PackageCheck
                                    else -> Lucide.Download
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    permissionState != null -> "Allow Permission & Install"
                                    !targetApkPath.isNullOrBlank() -> "Install v${release.latestVersion} Now"
                                    errorState != null -> "Retry Download v${release.latestVersion}"
                                    else -> "Download v${release.latestVersion}"
                                },
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = InterFontFamily
                            )
                        }
                    }

                    // Secondary Actions: Install Later | Schedule Install
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE9EDF5))
                                .clickable {
                                    SoundManager.playReaction()
                                    onInstallLater(release)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Install Later",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textDark,
                                fontFamily = InterFontFamily
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(activeAccent.copy(alpha = if (isDark) 0.20f else 0.12f))
                                .clickable {
                                    SoundManager.playReaction()
                                    onOpenScheduleSheet()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.CalendarClock,
                                    contentDescription = null,
                                    tint = activeAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (scheduledInstallAtMs != null) "Reschedule" else "Schedule",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeAccent,
                                    fontFamily = InterFontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── One UI Profile Card ───────────────────────────────────────────────────────
@Composable
private fun OneUiSettingsProfileCard(
    displayName: String,
    handleOrEmail: String,
    avatarUrl: String?,
    accentColor: Color,
    cardBgColor: Color,
    cardBorderColor: Color,
    textDark: Color,
    textMuted: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cardBgColor)
            .border(1.dp, cardBorderColor, RoundedCornerShape(26.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = displayName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textDark,
                    fontFamily = InterFontFamily
                )
                Text(
                    text = handleOrEmail,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = textMuted,
                    fontFamily = InterFontFamily
                )
            }

            IosAvatarView(
                name = displayName,
                avatarUrl = avatarUrl ?: "",
                size = 58.dp
            )
        }
    }
}

// ── One UI Settings Card Group Container ──────────────────────────────────────
@Composable
private fun OneUiSettingsCardGroup(
    title: String,
    cardBgColor: Color,
    cardBorderColor: Color,
    dividerColor: Color,
    textMuted: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textMuted,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 14.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(cardBgColor)
                .border(1.dp, cardBorderColor, RoundedCornerShape(26.dp)),
            content = content
        )
    }
}

// ── One UI Settings Row Item ──────────────────────────────────────────────────
@Composable
private fun OneUiSettingsRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    valueText: String? = null,
    isDestructive: Boolean = false,
    textDark: Color,
    textMuted: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                SoundManager.playReaction()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            OneUiIconBadge(
                icon = icon,
                iconColor = iconTint
            )

            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDestructive) Color(0xFFEF4444) else textDark,
                    fontFamily = InterFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = textMuted,
                    fontFamily = InterFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 8.dp)
        ) {
            if (valueText != null) {
                Text(
                    text = valueText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textMuted,
                    fontFamily = InterFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 110.dp)
                )
            }
            if (!isDestructive) {
                Icon(
                    imageVector = Lucide.ChevronRight,
                    contentDescription = null,
                    tint = textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
