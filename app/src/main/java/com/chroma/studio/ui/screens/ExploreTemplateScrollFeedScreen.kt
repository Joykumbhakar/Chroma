@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.chroma.studio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.StoryTemplateRecord
import com.chroma.studio.model.VideoTemplateRecord
import com.chroma.studio.ui.components.FlatDoubleTapHeartOverlay
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.components.discoverGradientForKey
import com.chroma.studio.ui.components.formatCompactMetric
import com.chroma.studio.ui.components.formatRelativeTimeLabel
import com.chroma.studio.ui.components.rememberDoubleTapLikeState
import com.chroma.studio.ui.theme.ChromaIcons
import com.composables.icons.lucide.Bookmark
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

sealed interface ExploreTemplateScrollItem {
    val id: String
    val kindKey: String
    val creatorId: String
    val authorUsername: String
    val authorDisplayName: String
    val authorAvatarUrl: String
    val authorVerified: Boolean
    val authorVerifiedTone: String?
    val title: String
    val description: String
    val previewImageUrl: String
    val previewVideoUrl: String
    val overlayImageUrl: String
    val likesCount: Int
    val likedBy: List<String>
    val savedBy: List<String>
    val timestamp: Long

    data class VideoTemplate(val record: VideoTemplateRecord) : ExploreTemplateScrollItem {
        override val id: String get() = record.id
        override val kindKey: String get() = "video"
        override val creatorId: String get() = record.creatorId
        override val authorUsername: String get() = record.authorUsername
        override val authorDisplayName: String get() = record.authorDisplayName
        override val authorAvatarUrl: String get() = record.authorAvatarUrl
        override val authorVerified: Boolean get() = record.authorVerified
        override val authorVerifiedTone: String? get() = record.authorVerifiedTone
        override val title: String get() = record.title
        override val description: String get() = record.description
        override val previewImageUrl: String get() = record.previewImageUrl
        override val previewVideoUrl: String get() = record.previewVideoUrl
        override val overlayImageUrl: String get() = ""
        override val likesCount: Int get() = record.likesCount
        override val likedBy: List<String> get() = record.likedBy
        override val savedBy: List<String> get() = record.savedBy
        override val timestamp: Long get() = record.timestamp
    }

    data class StoryTemplate(val record: StoryTemplateRecord) : ExploreTemplateScrollItem {
        override val id: String get() = record.id
        override val kindKey: String get() = "story"
        override val creatorId: String get() = record.creatorId
        override val authorUsername: String get() = record.authorUsername
        override val authorDisplayName: String get() = record.authorDisplayName
        override val authorAvatarUrl: String get() = record.authorAvatarUrl
        override val authorVerified: Boolean get() = record.authorVerified
        override val authorVerifiedTone: String? get() = record.authorVerifiedTone
        override val title: String get() = record.title
        override val description: String get() = record.prompt
        override val previewImageUrl: String get() = record.previewImageUrl
        override val previewVideoUrl: String get() = ""
        override val overlayImageUrl: String get() = record.overlayPngUrl
        override val likesCount: Int get() = record.likesCount
        override val likedBy: List<String> get() = record.likedBy
        override val savedBy: List<String> get() = record.savedBy
        override val timestamp: Long get() = record.timestamp
    }
}

private object TemplateAppleTokens {
    val BackgroundBlack = Color(0xFF000000)
    val LabelSecondary = Color(0xFFAEAEB2)
    val LabelTertiary = Color(0xFF98989D)

    val SystemPinkLike = Color(0xFFFF375F)
    val SystemBlueSaved = Color(0xFF409CFF)
    val SystemCyanLink = Color(0xFF70D7FF)

    val BlueCtaTop = Color(0xFF1E96FF)
    val BlueCtaMid = Color(0xFF007AFF)
    val BlueCtaBottom = Color(0xFF0062E3)
    val BlueCtaSpecularTop = Color(0x6BFFFFFF)
    val BlueCtaSpecularBottom = Color(0x47003080)

    val LiquidSheetTop = Color(0xDB2C2C30)
    val LiquidSheetBottom = Color(0xF01C1C1E)
    val LiquidToastTop = Color(0xD1303034)
    val LiquidToastBottom = Color(0xE01C1C1E)
    val GroupedCardFill = Color(0x12FFFFFF)
    val HairlineBorder = Color(0x42FFFFFF)
    val HairlineDivider = Color(0x17FFFFFF)
}

@Composable
fun ExploreTemplateScrollFeedScreen(
    items: List<ExploreTemplateScrollItem>,
    initialTemplateId: String,
    storyFirst: Boolean,
    onClose: () -> Unit,
    onToggleLike: (item: ExploreTemplateScrollItem, forceLike: Boolean) -> Unit,
    onToggleSave: (item: ExploreTemplateScrollItem) -> Unit,
    onUseTemplate: (item: ExploreTemplateScrollItem) -> Unit,
    onNavigateToProfile: (userId: String) -> Unit,
    onDeleteTemplate: ((item: ExploreTemplateScrollItem) -> Unit)? = null,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentUserId = remember { FirebaseAuth.getInstance().currentUser?.uid }
    val initialIndex = remember(initialTemplateId, storyFirst) {
        items.indexOfFirst { it.id == initialTemplateId }.coerceAtLeast(0)
    }

    var activeInfoTemplate by remember { mutableStateOf<ExploreTemplateScrollItem?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastSequence by remember { mutableLongStateOf(0L) }

    BackHandler {
        if (activeInfoTemplate != null) {
            activeInfoTemplate = null
        } else {
            onClose()
        }
    }

    LaunchedEffect(toastSequence) {
        if (toastMessage != null) {
            delay(2200L)
            toastMessage = null
        }
    }

    fun showPillToast(message: String) {
        toastMessage = message
        toastSequence++
    }

    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TemplateAppleTokens.BackgroundBlack),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No templates available",
                color = TemplateAppleTokens.LabelSecondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TemplateAppleTokens.BackgroundBlack)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { page ->
                items.getOrNull(page)?.let { "${it.kindKey}_${it.id}" } ?: page
            }
        ) { page ->
            val item = items[page]
            val isActivePage = pagerState.settledPage == page
            TemplateFeedSlide(
                item = item,
                isActivePage = isActivePage,
                currentUserId = currentUserId,
                onBack = onClose,
                onLike = { forceLike ->
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid.isNullOrBlank() || SavedAccountManager.isGuest(context)) {
                        onRequireLogin()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        SoundManager.playReaction()
                        onToggleLike(item, forceLike)
                    }
                },
                onSave = {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid.isNullOrBlank() || SavedAccountManager.isGuest(context)) {
                        onRequireLogin()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val currentlySaved = item.savedBy.contains(uid)
                        showPillToast(if (!currentlySaved) "Saved to Templates" else "Removed from Saved")
                        onToggleSave(item)
                    }
                },
                onShowInfo = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeInfoTemplate = item
                },
                onCreatorClick = {
                    if (item.creatorId.isNotBlank()) {
                        onNavigateToProfile(item.creatorId)
                    }
                },
                onUseTemplate = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onUseTemplate(item)
                }
            )
        }

        // Apple Liquid Glass Info Sheet (Creator + Timestamp, plus Creator-only Delete)
        TemplateInfoBottomSheet(
            item = activeInfoTemplate,
            currentUserId = currentUserId,
            onDismiss = { activeInfoTemplate = null },
            onCreatorClick = { userId ->
                activeInfoTemplate = null
                onNavigateToProfile(userId)
            },
            onDeleteTemplate = onDeleteTemplate?.let { delCb ->
                { target ->
                    activeInfoTemplate = null
                    delCb(target)
                }
            }
        )

        // Non-blocking Apple Dynamic Pill Toast inside the dialog window
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(tween(220)) + slideInVertically(
                initialOffsetY = { -it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(180)) + slideOutVertically(
                targetOffsetY = { -it / 2 },
                animationSpec = tween(180)
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp)
        ) {
            toastMessage?.let { msg ->
                TemplateApplePillToast(message = msg)
            }
        }
    }
}

@Composable
private fun TemplateFeedSlide(
    item: ExploreTemplateScrollItem,
    isActivePage: Boolean,
    currentUserId: String?,
    onBack: () -> Unit,
    onLike: (forceLike: Boolean) -> Unit,
    onSave: () -> Unit,
    onShowInfo: () -> Unit,
    onCreatorClick: () -> Unit,
    onUseTemplate: () -> Unit
) {
    val doubleTapState = rememberDoubleTapLikeState()
    var isTitleExpanded by remember(item.id) { mutableStateOf(false) }

    // Collapse expanded title when scrolling away from this slide
    LaunchedEffect(isActivePage) {
        if (!isActivePage && isTitleExpanded) {
            isTitleExpanded = false
        }
    }

    val isLiked = remember(item.likedBy, currentUserId) {
        currentUserId != null && item.likedBy.contains(currentUserId)
    }
    val isSaved = remember(item.savedBy, currentUserId) {
        currentUserId != null && item.savedBy.contains(currentUserId)
    }

    val creatorName = remember(item.authorDisplayName, item.authorUsername) {
        item.authorDisplayName.ifBlank { item.authorUsername.ifBlank { "Creator" } }
    }
    val creatorHandle = remember(item.authorUsername) {
        val clean = item.authorUsername.trim()
        if (clean.isBlank()) "@creator" else if (clean.startsWith("@")) clean else "@$clean"
    }
    val titleText = remember(item.title, item.description) {
        val rawTitle = item.title.trim()
        val rawDesc = item.description.trim()
        when {
            rawTitle.isBlank() && rawDesc.isBlank() -> "Untitled Template"
            rawTitle.isBlank() -> rawDesc
            rawDesc.isNotBlank() && !rawDesc.equals(rawTitle, ignoreCase = true) -> "$rawTitle — $rawDesc"
            else -> rawTitle
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D))
    ) {
        // 1. Full-bleed Template Media Canvas (Zero top or bottom shadow overlays)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(discoverGradientForKey(item.id)))
                .pointerInput(item.id) {
                    detectTapGestures(
                        onTap = {
                            if (isTitleExpanded) {
                                isTitleExpanded = false
                            }
                        },
                        onDoubleTap = { offset ->
                            doubleTapState.trigger(offset)
                            onLike(true)
                        }
                    )
                }
        ) {
            if (item.previewImageUrl.isNotBlank()) {
                AsyncImage(
                    model = item.previewImageUrl,
                    contentDescription = titleText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (item.previewVideoUrl.isBlank()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.44f,
                        center = Offset(size.width * 0.82f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.18f, size.height * 0.68f)
                    )
                }
                Icon(
                    imageVector = Lucide.Layers,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.26f),
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center)
                )
            }

            // Full-bleed auto-looping video + audio preview when template has a preview video URL
            if (isActivePage && item.previewVideoUrl.isNotBlank()) {
                val slideContext = LocalContext.current
                val player = remember(item.id, item.previewVideoUrl) {
                    ExoPlayer.Builder(slideContext).build().apply {
                        setMediaItem(MediaItem.fromUri(item.previewVideoUrl))
                        repeatMode = Player.REPEAT_MODE_ONE
                        volume = 1f
                        playWhenReady = true
                        prepare()
                    }
                }
                DisposableEffect(player) {
                    onDispose {
                        runCatching {
                            player.stop()
                            player.release()
                        }
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            setKeepContentOnPlayerReset(true)
                            this.player = player
                        }
                    },
                    update = { pv ->
                        if (pv.player !== player) pv.player = player
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (item.overlayImageUrl.isNotBlank()) {
                AsyncImage(
                    model = item.overlayImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 1b. Borderless double-tap heart burst
        FlatDoubleTapHeartOverlay(
            state = doubleTapState,
            modifier = Modifier.align(Alignment.Center),
            heartColor = TemplateAppleTokens.SystemPinkLike
        )

        // Minimal Borderless Back Button at Top-Left (No circle backing, zero top shadow)
        val backInteraction = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 10.dp, top = 8.dp)
                .size(44.dp)
                .semantics { contentDescription = "Back" }
                .clickable(
                    interactionSource = backInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onBack
                )
        ) {
            Icon(
                imageVector = Lucide.ChevronLeft,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        // 2. Right Action Stack: ONLY 1. Like, 2. Save, 3. Info (Borderless Floating Icons, No Circles)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 104.dp)
        ) {
            // 1. Like Button with rolling count animation
            FloatingTemplateActionButton(
                label = formatCompactMetric(item.likesCount.coerceAtLeast(if (isLiked) 1 else 0)),
                contentDescription = if (isLiked) "Unlike template" else "Like template",
                triggerPopKey = isLiked,
                animateLabelTransition = true,
                animateUp = isLiked,
                onClick = { onLike(false) }
            ) {
                Icon(
                    imageVector = if (isLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                    contentDescription = null,
                    tint = if (isLiked) TemplateAppleTokens.SystemPinkLike else Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // 2. Save Button
            FloatingTemplateActionButton(
                label = if (isSaved) "Saved" else "Save",
                contentDescription = if (isSaved) "Remove from saved" else "Save template",
                triggerPopKey = isSaved,
                onClick = onSave
            ) {
                Icon(
                    imageVector = if (isSaved) ChromaIcons.BookmarkFilled else Lucide.Bookmark,
                    contentDescription = null,
                    tint = if (isSaved) TemplateAppleTokens.SystemBlueSaved else Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }

            // 3. Info Button (Strictly Creator & Timestamp)
            FloatingTemplateActionButton(
                label = "Info",
                contentDescription = "Template info",
                triggerPopKey = null,
                onClick = onShowInfo
            ) {
                Icon(
                    imageVector = Lucide.Info,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
        }

        // 3. Bottom Profile + Single-Line Expandable Title + Full-Width Apple Blue Gradient CTA (Zero Shadows)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
        ) {
            // Creator Profile Row: Avatar, Name, Verified Badge (if verified), @username
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 64.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCreatorClick
                    )
            ) {
                IosAvatarView(
                    name = creatorName,
                    avatarUrl = item.authorAvatarUrl,
                    size = 44.dp,
                    modifier = Modifier.border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.30f),
                        shape = CircleShape
                    )
                )

                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = creatorName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.25).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.authorVerified) {
                            VerifiedBadge(
                                size = 16.dp,
                                tone = item.authorVerifiedTone,
                                userId = item.creatorId.takeIf { it.isNotBlank() }
                            )
                        }
                    }

                    Text(
                        text = creatorHandle,
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.12).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Pixel-accurate 1-line collapsed ("Title…read more"), expandable on tap
            ExpandableTemplateTitle(
                title = titleText,
                isExpanded = isTitleExpanded,
                onToggle = { isTitleExpanded = !isTitleExpanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 64.dp)
            )

            // Full-width, fully rounded Apple Blue Gradient Primary CTA
            Spacer(modifier = Modifier.height(2.dp))
            TemplateBlueGradientButton(
                text = "Use This Template",
                onClick = onUseTemplate,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FloatingTemplateActionButton(
    label: String,
    contentDescription: String,
    triggerPopKey: Any?,
    animateLabelTransition: Boolean = false,
    animateUp: Boolean = true,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "templateActionPressScale"
    )

    val popScale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(triggerPopKey) {
        if (initialized && triggerPopKey != null) {
            popScale.snapTo(1f)
            popScale.animateTo(1.22f, animationSpec = tween(120, easing = FastOutSlowInEasing))
            popScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 450f))
        } else {
            initialized = true
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .scale(pressScale * popScale.value)
        ) {
            icon()
        }

        if (animateLabelTransition) {
            AnimatedContent(
                targetState = label,
                transitionSpec = {
                    val direction = if (animateUp) 1 else -1
                    (slideInVertically(tween(180)) { direction * it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(tween(150)) { -direction * it / 2 } + fadeOut(tween(140)))
                },
                label = "templateRollingCount"
            ) { targetLabel ->
                Text(
                    text = targetLabel,
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.12).sp,
                    maxLines = 1
                )
            }
        } else {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.12).sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpandableTemplateTitle(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val textMeasurer = rememberTextMeasurer()

    val bodyStyle = remember {
        TextStyle(
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.15).sp,
            lineHeight = 19.sp
        )
    }
    val actionStyle = remember {
        TextStyle(
            color = TemplateAppleTokens.SystemCyanLink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.15).sp,
            lineHeight = 19.sp
        )
    }

    BoxWithConstraints(
        modifier = modifier.animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        val maxWidthPx = constraints.maxWidth

        val (collapsedPrefix, needsTruncation) = remember(title, maxWidthPx) {
            if (maxWidthPx <= 0) {
                title to false
            } else {
                val fullLayout = textMeasurer.measure(
                    text = title,
                    style = bodyStyle,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = maxWidthPx)
                )
                if (!fullLayout.hasVisualOverflow) {
                    title to false
                } else {
                    val suffixWidth = textMeasurer.measure(
                        text = "\u2026read more",
                        style = actionStyle,
                        maxLines = 1
                    ).size.width
                    val availableForPrefix = (maxWidthPx - suffixWidth - 6).coerceAtLeast(0)
                    val prefixLayout = textMeasurer.measure(
                        text = title,
                        style = bodyStyle,
                        maxLines = 1,
                        constraints = Constraints(maxWidth = availableForPrefix)
                    )
                    val endOffset = prefixLayout.getLineEnd(0, visibleEnd = true).coerceIn(0, title.length)
                    title.substring(0, endOffset).trimEnd() to true
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (needsTruncation) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onToggle
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            if (!isExpanded || !needsTruncation) {
                val collapsedAnnotated = remember(collapsedPrefix, needsTruncation) {
                    buildAnnotatedString {
                        append(collapsedPrefix)
                        if (needsTruncation) {
                            withStyle(
                                SpanStyle(
                                    color = TemplateAppleTokens.SystemCyanLink,
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append("\u2026read more")
                            }
                        }
                    }
                }
                Text(
                    text = collapsedAnnotated,
                    style = bodyStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            } else {
                val expandedAnnotated = remember(title) {
                    buildAnnotatedString {
                        append(title)
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = TemplateAppleTokens.SystemCyanLink,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append("Show less")
                        }
                    }
                }
                Text(
                    text = expandedAnnotated,
                    style = bodyStyle.copy(lineHeight = 19.5.sp)
                )
            }
        }
    }
}

@Composable
private fun TemplateBlueGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "templateCtaScale"
    )
    val pressOverlayAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.12f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "templateCtaPressOverlay"
    )

    val gradientBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to TemplateAppleTokens.BlueCtaTop,
                0.5f to TemplateAppleTokens.BlueCtaMid,
                1.0f to TemplateAppleTokens.BlueCtaBottom
            )
        )
    }

    val borderBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                TemplateAppleTokens.BlueCtaSpecularTop,
                TemplateAppleTokens.BlueCtaSpecularBottom
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .height(52.dp)
            .clip(CircleShape)
            .background(gradientBrush)
            .background(Color.Black.copy(alpha = pressOverlayAlpha))
            .border(width = 0.75.dp, brush = borderBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.28).sp,
            maxLines = 1
        )
    }
}

@Composable
private fun TemplateInfoBottomSheet(
    item: ExploreTemplateScrollItem?,
    currentUserId: String? = null,
    onDismiss: () -> Unit,
    onCreatorClick: (userId: String) -> Unit,
    onDeleteTemplate: ((item: ExploreTemplateScrollItem) -> Unit)? = null
) {
    var displayedItem by remember { mutableStateOf(item) }
    if (item != null) {
        displayedItem = item
    }

    val isVisible = item != null
    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(LocalDensity.current) { 92.dp.toPx() }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            dragOffsetY.snapTo(0f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = isVisible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            ),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            displayedItem?.let { current ->
                val creatorName = remember(current.authorDisplayName, current.authorUsername) {
                    current.authorDisplayName.ifBlank { current.authorUsername.ifBlank { "Creator" } }
                }
                val creatorHandle = remember(current.authorUsername) {
                    val clean = current.authorUsername.trim()
                    if (clean.isBlank()) "@creator" else if (clean.startsWith("@")) clean else "@$clean"
                }
                val createdLabel = remember(current.timestamp) {
                    if (current.timestamp <= 0L) {
                        "Unknown date"
                    } else {
                        val exact = SimpleDateFormat("MMMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(current.timestamp))
                        val rel = formatRelativeTimeLabel(current.timestamp)
                        if (rel.isNotBlank()) "$exact ($rel)" else exact
                    }
                }

                val sheetShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
                val sheetBrush = Brush.verticalGradient(
                    colors = listOf(
                        TemplateAppleTokens.LiquidSheetTop,
                        TemplateAppleTokens.LiquidSheetBottom
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                        .clip(sheetShape)
                        .background(sheetBrush)
                        .border(width = 0.6.dp, color = TemplateAppleTokens.HairlineBorder, shape = sheetShape)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dragAmount ->
                                    scope.launch {
                                        val nextOffset = if (dragOffsetY.value + dragAmount < 0f) {
                                            (dragOffsetY.value + dragAmount * 0.14f).coerceAtLeast(-20f)
                                        } else {
                                            dragOffsetY.value + dragAmount
                                        }
                                        dragOffsetY.snapTo(nextOffset)
                                    }
                                },
                                onDragEnd = {
                                    if (dragOffsetY.value > dismissThresholdPx) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragOffsetY.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.72f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragOffsetY.animateTo(0f) }
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp)
                ) {
                    // iOS Grabber Pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.30f))
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Template Info",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .semantics { contentDescription = "Close" }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onDismiss
                                )
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close",
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // iOS Inset Grouped List: STRICTLY ONLY Creator & Creation Date
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(TemplateAppleTokens.GroupedCardFill)
                            .border(
                                width = 0.5.dp,
                                color = Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(22.dp)
                            )
                    ) {
                        // Row 1: Who made this template
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = current.creatorId.isNotBlank()) {
                                    onCreatorClick(current.creatorId)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            IosAvatarView(
                                name = creatorName,
                                avatarUrl = current.authorAvatarUrl,
                                size = 44.dp,
                                modifier = Modifier.border(
                                    width = 0.5.dp,
                                    color = Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Created by",
                                    color = TemplateAppleTokens.LabelTertiary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = creatorName,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.2).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (current.authorVerified) {
                                        VerifiedBadge(
                                            size = 16.dp,
                                            tone = current.authorVerifiedTone,
                                            userId = current.creatorId.takeIf { it.isNotBlank() }
                                        )
                                    }
                                }
                                Text(
                                    text = creatorHandle,
                                    color = TemplateAppleTokens.LabelSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = TemplateAppleTokens.HairlineDivider
                        )

                        // Row 2: When it was made
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Created on",
                                    color = TemplateAppleTokens.LabelTertiary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = createdLabel,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-0.18).sp
                                )
                            }

                            Icon(
                                imageVector = Lucide.Calendar,
                                contentDescription = null,
                                tint = TemplateAppleTokens.SystemBlueSaved,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(20.dp)
                            )
                        }
                    }

                    if (onDeleteTemplate != null && !currentUserId.isNullOrBlank() && currentUserId == current.creatorId) {
                        var confirmDelete by remember(current.id) { mutableStateOf(false) }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (confirmDelete) Color(0xFFFF3B30).copy(alpha = 0.24f)
                                    else Color(0xFFFF3B30).copy(alpha = 0.14f)
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = Color(0xFFFF3B30).copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (!confirmDelete) {
                                        confirmDelete = true
                                    } else {
                                        onDeleteTemplate(current)
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = Lucide.Trash2,
                                contentDescription = null,
                                tint = Color(0xFFFF453A),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (confirmDelete) "Tap Again to Permanently Delete" else "Delete Template",
                                color = Color(0xFFFF453A),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateApplePillToast(message: String) {
    val toastBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                TemplateAppleTokens.LiquidToastTop,
                TemplateAppleTokens.LiquidToastBottom
            )
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(toastBrush)
            .border(width = 0.6.dp, color = TemplateAppleTokens.HairlineBorder, shape = CircleShape)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = Lucide.Check,
            contentDescription = null,
            tint = TemplateAppleTokens.SystemBlueSaved,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = message,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.15).sp
        )
    }
}
