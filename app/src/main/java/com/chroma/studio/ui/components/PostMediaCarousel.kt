@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.chroma.studio.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.graphicsLayer
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.VolumeX
import com.composables.icons.lucide.Film
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.data.WorkRepository
import com.chroma.studio.data.WorkspaceCodec
import com.chroma.studio.model.AnimStatus
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.GradientLayer
import com.chroma.studio.model.LayerType
import com.chroma.studio.model.ParsedWorkspaceWork
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.ui.theme.OscellionPalette
import com.chroma.studio.ui.screens.GradientFlashPlayPauseIcon
import com.chroma.studio.ui.screens.LayerCache
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Zap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Type-safe media slide descriptor for community posts supporting multi-image and multi-work feeds.
 */
sealed class PostMediaSlide {
    data class ImageSlide(val url: String) : PostMediaSlide()
    data class WorkSlide(val jsonUrl: String) : PostMediaSlide()
    data class VideoSlide(val videoUrl: String, val thumbnailUrl: String? = null) : PostMediaSlide()
}

fun isVideoMediaUrl(url: String): Boolean {
    val lower = url.lowercase().substringBefore('?')
    return lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm") ||
           lower.endsWith(".m4v") || lower.endsWith(".3gp") || lower.contains("/video/upload/") ||
           lower.contains("flash_video") || lower.contains("video_upload")
}

fun isVideoPost(work: DiscoverPost): Boolean {
    if (work.postType.equals("video", ignoreCase = true) ||
        work.postType.equals("flash", ignoreCase = true) ||
        !work.videoUrl.isNullOrBlank()) {
        return true
    }
    if (work.imageUrls.any { isVideoMediaUrl(it) }) return true
    if (!work.imageUrl.isNullOrBlank() && work.imageUrl.split(",").any { isVideoMediaUrl(it.trim()) }) return true
    return false
}

fun extractVideoUrlFromPost(work: DiscoverPost): String? {
    if (!work.videoUrl.isNullOrBlank()) return work.videoUrl.trim()
    if (work.imageUrls.isNotEmpty()) {
        val match = work.imageUrls.firstOrNull { isVideoMediaUrl(it) }
        if (!match.isNullOrBlank()) return match.trim()
    }
    if (!work.imageUrl.isNullOrBlank()) {
        val match = work.imageUrl.split(",").map { it.trim() }.firstOrNull { isVideoMediaUrl(it) }
        if (!match.isNullOrBlank()) return match
        if (work.postType.equals("video", ignoreCase = true) || work.postType.equals("flash", ignoreCase = true)) {
            return work.imageUrl.trim()
        }
    }
    return null
}

/**
 * Resolves all media slides for a [DiscoverPost].
 * Supports:
 * 1. Single and multi-video Flash posts
 * 2. Mixed video and image carousels
 * 3. Multi-image array (`imageUrls`)
 * 4. Multi-work array (`workUrls`)
 * 5. Comma-separated media fallbacks
 */
fun resolvePostMediaSlides(work: DiscoverPost): List<PostMediaSlide> {
    val slides = mutableListOf<PostMediaSlide>()

    // 0. Explicit Video post (postType = "video" or "flash", or explicit videoUrl)
    val isExplicitVideo = work.postType.equals("video", ignoreCase = true) ||
                          work.postType.equals("flash", ignoreCase = true) ||
                          !work.videoUrl.isNullOrBlank()

    if (isExplicitVideo && !work.videoUrl.isNullOrBlank()) {
        slides.add(PostMediaSlide.VideoSlide(work.videoUrl.trim(), work.thumbnailUrl))
        return slides
    }

    // 1. Array of images/videos (supports multi-video or mixed media carousels from editor)
    if (work.imageUrls.isNotEmpty()) {
        work.imageUrls.forEach { url ->
            val trimmed = url.trim()
            if (trimmed.isNotBlank()) {
                if (isVideoMediaUrl(trimmed)) {
                    slides.add(PostMediaSlide.VideoSlide(trimmed, work.thumbnailUrl))
                } else {
                    slides.add(PostMediaSlide.ImageSlide(trimmed))
                }
            }
        }
    }

    // 2. Array of work JSON URLs
    if (work.workUrls.isNotEmpty()) {
        work.workUrls.forEach { jsonUrl ->
            if (jsonUrl.isNotBlank()) slides.add(PostMediaSlide.WorkSlide(jsonUrl.trim()))
        }
    }

    // 3. Comma-separated imageUrl string fallback
    if (slides.isEmpty() && !work.imageUrl.isNullOrBlank()) {
        if (work.imageUrl.contains(",")) {
            work.imageUrl.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { url ->
                    if (isVideoMediaUrl(url)) {
                        slides.add(PostMediaSlide.VideoSlide(url, work.thumbnailUrl))
                    } else {
                        slides.add(PostMediaSlide.ImageSlide(url))
                    }
                }
        }
    }

    // 4. Comma-separated jsonUrl string fallback
    if (slides.isEmpty() && work.jsonUrl.isNotBlank() && work.jsonUrl.contains(",")) {
        work.jsonUrl.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { slides.add(PostMediaSlide.WorkSlide(it)) }
    }

    // 5. Single media fallback
    if (slides.isEmpty()) {
        if (!work.videoUrl.isNullOrBlank()) {
            slides.add(PostMediaSlide.VideoSlide(work.videoUrl.trim(), work.thumbnailUrl))
        } else if (!work.imageUrl.isNullOrBlank()) {
            val url = work.imageUrl.trim()
            if (isVideoMediaUrl(url)) {
                slides.add(PostMediaSlide.VideoSlide(url, work.thumbnailUrl))
            } else {
                slides.add(PostMediaSlide.ImageSlide(url))
            }
        } else if (work.jsonUrl.isNotBlank()) {
            slides.add(PostMediaSlide.WorkSlide(work.jsonUrl.trim()))
        }
    }

    return slides
}

internal data class PostScrollDotFrame(
    val index: Int,
    val widthDp: Float,
    val heightDp: Float,
    val activeFraction: Float,
    val visibilityAlpha: Float,
    val gapAfterDp: Float
)

/**
 * Computes per-dot liquid morphing geometry and sliding-window visibility for a continuous
 * pager offset in `[0f, totalDots - 1]`.
 */
internal fun computePostScrollDotFrames(
    totalDots: Int,
    continuousPage: Float,
    maxVisibleDots: Int = 5
): List<PostScrollDotFrame> {
    if (totalDots <= 1) return emptyList()
    val clampedPage = continuousPage.coerceIn(0f, (totalDots - 1).toFloat())
    val hasSlidingWindow = totalDots > maxVisibleDots
    val halfWindow = (maxVisibleDots - 1) / 2f
    val windowCenter = if (hasSlidingWindow) {
        clampedPage.coerceIn(halfWindow, (totalDots - 1 - halfWindow).coerceAtLeast(halfWindow))
    } else {
        (totalDots - 1) / 2f
    }

    val raw = (0 until totalDots).map { index ->
        val distFromPage = kotlin.math.abs(index - clampedPage)
        val activeFraction = (1f - distFromPage).coerceIn(0f, 1f)

        val (edgeScale, visibilityAlpha) = if (!hasSlidingWindow) {
            1f to 1f
        } else {
            val distFromCenter = kotlin.math.abs(index - windowCenter)
            when {
                distFromCenter <= (halfWindow - 0.75f) -> 1f to 1f
                distFromCenter <= (halfWindow + 0.25f) -> {
                    val t = ((distFromCenter - (halfWindow - 0.75f)) / 1.0f).coerceIn(0f, 1f)
                    val scale = 1f + (0.62f - 1f) * t
                    val alpha = 1f + (0.68f - 1f) * t
                    scale to alpha
                }
                distFromCenter <= (halfWindow + 0.85f) -> {
                    val t = ((distFromCenter - (halfWindow + 0.25f)) / 0.60f).coerceIn(0f, 1f)
                    val scale = 0.62f * (1f - t)
                    val alpha = 0.68f * (1f - t)
                    scale to alpha
                }
                else -> 0f to 0f
            }
        }

        val effectiveScale = edgeScale + (1f - edgeScale) * activeFraction
        val baseSize = 6f * effectiveScale
        val widthDp = baseSize + (18f - baseSize) * activeFraction
        val heightDp = baseSize

        PostScrollDotFrame(
            index = index,
            widthDp = widthDp,
            heightDp = heightDp,
            activeFraction = activeFraction,
            visibilityAlpha = visibilityAlpha,
            gapAfterDp = 0f
        )
    }

    // Apply trailing gap only before still-visible dots so off-window collapsed dots add 0 width
    return raw.mapIndexed { idx, frame ->
        val nextVisible = raw.drop(idx + 1).any { it.visibilityAlpha > 0.02f }
        val nextAlpha = if (idx + 1 < raw.size) minOf(frame.visibilityAlpha, raw[idx + 1].visibilityAlpha) else 0f
        val gap = if (nextVisible && frame.visibilityAlpha > 0.02f) 5f * nextAlpha.coerceIn(0f, 1f) else 0f
        frame.copy(gapAfterDp = gap)
    }
}

/**
 * Animated Apple HIG & Instagram style liquid-glass scroll dots pagination indicator.
 * - Active dot continuously morphs up to an 18dp glowing capsule synced 1:1 with pager swipe fraction.
 * - When `currentPageOffsetFraction` is omitted, smoothly animates between discrete pages via spring physics.
 * - For carousels exceeding 5 slides, glides smoothly across a sliding window with tapered edge dots.
 * - Dots have generous hit targets with subtle haptic feedback for direct slide jumping.
 */
@Composable
fun PostScrollDotsIndicator(
    totalDots: Int,
    selectedIndex: Int,
    isDark: Boolean,
    onDotClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    currentPageOffsetFraction: Float? = null
) {
    if (totalDots <= 1) return

    val haptic = LocalHapticFeedback.current
    val fallbackContinuousPage by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "scrollDotPage"
    )
    val continuousPage = if (currentPageOffsetFraction != null) {
        (selectedIndex + currentPageOffsetFraction).coerceIn(0f, (totalDots - 1).toFloat())
    } else {
        fallbackContinuousPage
    }

    val dotFrames = computePostScrollDotFrames(
        totalDots = totalDots,
        continuousPage = continuousPage
    )

    val inactiveBaseColor = if (isDark) {
        Color.White.copy(alpha = 0.42f)
    } else {
        Color.Black.copy(alpha = 0.24f)
    }
    val activeStartColor = Color(0xFF5EB1FF)
    val activeEndColor = Color(0xFF0381FE)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        dotFrames.forEach { frame ->
            if (frame.visibilityAlpha > 0.01f && frame.widthDp > 0.25f) {
                key(frame.index) {
                    val t = frame.activeFraction
                    val dotStart = lerp(inactiveBaseColor, activeStartColor, t)
                    val dotEnd = lerp(inactiveBaseColor, activeEndColor, t)
                    val dotBrush = Brush.horizontalGradient(listOf(dotStart, dotEnd))

                    Box(
                        modifier = Modifier
                            .height(16.dp)
                            .widthIn(min = frame.widthDp.dp)
                            .alpha(frame.visibilityAlpha)
                            .clickable(
                                interactionSource = remember(frame.index) { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDotClick(frame.index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = frame.widthDp.dp, height = frame.heightDp.dp)
                                .clip(CircleShape)
                                .background(dotBrush)
                                .then(
                                    if (t > 0.35f) {
                                        Modifier.border(
                                            width = 0.5.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.45f * t),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                    if (frame.gapAfterDp > 0.05f) {
                        Spacer(modifier = Modifier.width(frame.gapAfterDp.dp))
                    }
                }
            }
        }
    }
}

/**
 * Dedicated renderer for a work JSON slide with LRU caching.
 */
@Composable
fun PostWorkSlideView(
    jsonUrl: String,
    repository: WorkRepository,
    isInViewport: Boolean = true,
    colors: OscellionPalette = LocalOscellionColors.current,
    modifier: Modifier = Modifier
) {
    var workspaceDoc by remember(jsonUrl) {
        mutableStateOf<ParsedWorkspaceWork?>(LayerCache.getWorkspace(jsonUrl))
    }

    LaunchedEffect(jsonUrl) {
        if (workspaceDoc == null && jsonUrl.isNotBlank()) {
            workspaceDoc = withContext(Dispatchers.IO) {
                val parsed = repository.deserializeWorkspace(jsonUrl)
                LayerCache.putWorkspace(jsonUrl, parsed)
                parsed
            }
        }
    }

    val resolved = workspaceDoc
    if (resolved != null && resolved.layers.isNotEmpty()) {
        val liveFx = remember(resolved) {
            WorkspaceCodec.resolveLiveFeedFx(resolved.layers, resolved.fx)
        }
        val canTouchReact = remember(resolved, liveFx) {
            liveFx.mouseReactivity || resolved.layers.any {
                it.type == LayerType.BLOB ||
                    it.type == LayerType.LIQUID ||
                    it.type == LayerType.MESH ||
                    it.type == LayerType.RADIAL
            }
        }
        var targetReactOffset by remember(jsonUrl) { mutableStateOf(Offset.Zero) }
        val smoothReactOffset by animateOffsetAsState(
            targetValue = targetReactOffset,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "workReactOffset"
        )
        var cardSize by remember { mutableStateOf(IntSize.Zero) }

        val stageShape = when (liveFx.canvasShape) {
            "circle", "text" -> liveFx.canvasShape
            else -> "full"
        }
        val shouldPlayMotion = isInViewport && liveFx.animStatus == AnimStatus.PLAYING

        Box(
            modifier = modifier
                .onSizeChanged { cardSize = it }
                .then(
                    if (canTouchReact && isInViewport) {
                        Modifier.pointerInput(jsonUrl, isInViewport, canTouchReact) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                if (cardSize.width > 0 && cardSize.height > 0) {
                                    val nx = (down.position.x / cardSize.width).coerceIn(0f, 1f)
                                    val ny = (down.position.y / cardSize.height).coerceIn(0f, 1f)
                                    targetReactOffset = Offset((nx - 0.5f) * -72f, (ny - 0.5f) * -72f)
                                }
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pos = event.changes.firstOrNull()?.position
                                    if (pos != null && cardSize.width > 0 && cardSize.height > 0) {
                                        val nx = (pos.x / cardSize.width).coerceIn(0f, 1f)
                                        val ny = (pos.y / cardSize.height).coerceIn(0f, 1f)
                                        targetReactOffset = Offset((nx - 0.5f) * -72f, (ny - 0.5f) * -72f)
                                    }
                                } while (event.changes.any { it.pressed })
                                targetReactOffset = Offset.Zero
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            CanvasPreview(
                layers = resolved.layers,
                shape = stageShape,
                borderColor = Color.Transparent,
                colorBlindMode = liveFx.colorBlindMode,
                postFxMode = liveFx.postFxMode,
                animStatus = liveFx.animStatus,
                animStyle = liveFx.animStyle,
                animSpeed = liveFx.animSpeed,
                animAmount = liveFx.animAmount,
                reactOffset = smoothReactOffset,
                textContent = liveFx.textContent,
                isStatic = !shouldPlayMotion,
                timeMillisOverride = if (liveFx.animStatus == AnimStatus.PAUSED) 5000L else null,
                modifier = if (stageShape == "full") {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth(0.88f)
                        .padding(16.dp)
                }
            )
        }
    } else {
        Box(
            modifier = modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
                            if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            AiWaveSphereIcon(modifier = Modifier.size(44.dp))
        }
    }
}

/**
 * Resolves the true displayed width/height aspect ratio of a decoded video frame,
 * accounting for pixel aspect ratio and any unapplied rotation metadata (`90°`/`270°`).
 */
internal fun resolveVideoDisplayAspectRatio(
    width: Int,
    height: Int,
    pixelWidthHeightRatio: Float = 1f,
    unappliedRotationDegrees: Int = 0,
    fallbackRatio: Float = 9f / 16f
): Float {
    if (width <= 0 || height <= 0) return fallbackRatio.coerceIn(0.25f, 4f)
    val safePar = if (pixelWidthHeightRatio.isFinite() && pixelWidthHeightRatio > 0f) {
        pixelWidthHeightRatio
    } else {
        1f
    }
    val rawRatio = (width.toFloat() / height.toFloat()) * safePar
    val normalizedRotation = ((unappliedRotationDegrees % 360) + 360) % 360
    val orientedRatio = if (normalizedRotation == 90 || normalizedRotation == 270) {
        if (rawRatio > 0f) 1f / rawRatio else fallbackRatio
    } else {
        rawRatio
    }
    return if (orientedRatio.isFinite() && orientedRatio > 0f) {
        orientedRatio.coerceIn(0.25f, 4f)
    } else {
        fallbackRatio.coerceIn(0.25f, 4f)
    }
}

/**
 * Computes whether a fitted video box inside a container of [containerAspectRatio]
 * should match the container's height (`true` -> `fillMaxHeight().aspectRatio(videoAspectRatio)`)
 * or width (`false` -> `fillMaxWidth().aspectRatio(videoAspectRatio)`).
 */
internal fun shouldMatchVideoHeightInContainer(
    containerAspectRatio: Float,
    videoAspectRatio: Float
): Boolean = containerAspectRatio > videoAspectRatio

/**
 * Renders a video slide for community feed posts inline without stretching in either
 * vertical (portrait) or horizontal (landscape) containers.
 */
@Composable
fun PostVideoSlideView(
    videoUrl: String,
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    defaultAspectRatio: Float = 9f / 16f,
    onDoubleTap: ((Offset) -> Unit)? = null,
    onVideoClick: (() -> Unit)? = null,
    isActivePage: Boolean = true,
    isInViewport: Boolean = false,
    isMuted: Boolean = true,
    onToggleMute: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isPlaying by remember { mutableStateOf(false) }
    var isPlayerReady by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var videoAspectRatio by remember(videoUrl, defaultAspectRatio) {
        mutableFloatStateOf(defaultAspectRatio.coerceIn(0.25f, 4f))
    }
    var hasDetectedVideoSize by remember(videoUrl) { mutableStateOf(false) }
    var localMuted by remember { mutableStateOf(isMuted) }
    val effectiveMuted = if (onToggleMute != null) isMuted else localMuted
    var userPaused by remember(videoUrl) { mutableStateOf(false) }
    var showPlayPauseOverlay by remember(videoUrl) { mutableStateOf(false) }
    var overlayShowsPauseIcon by remember(videoUrl) { mutableStateOf(false) }
    var currentProgress by remember { mutableFloatStateOf(0f) }

    val playPauseScale by animateFloatAsState(
        targetValue = if (showPlayPauseOverlay) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "communityFlashPlayPauseScale"
    )
    val playPauseAlpha by animateFloatAsState(
        targetValue = if (showPlayPauseOverlay) 1f else 0f,
        animationSpec = tween(260),
        label = "communityFlashPlayPauseAlpha"
    )

    LaunchedEffect(showPlayPauseOverlay) {
        if (showPlayPauseOverlay) {
            delay(550)
            showPlayPauseOverlay = false
        }
    }

    val player = remember(videoUrl) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context)
            .setLoadControl(com.chroma.studio.utils.DevicePerformanceManager.createOptimizedLoadControl(context))
            .build().apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(videoUrl))
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            playWhenReady = false
            volume = 0f
            prepare()
            addListener(object : androidx.media3.common.Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        videoAspectRatio = resolveVideoDisplayAspectRatio(
                            width = videoSize.width,
                            height = videoSize.height,
                            pixelWidthHeightRatio = videoSize.pixelWidthHeightRatio,
                            unappliedRotationDegrees = videoSize.unappliedRotationDegrees,
                            fallbackRatio = defaultAspectRatio
                        )
                        hasDetectedVideoSize = true
                    }
                }
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        androidx.media3.common.Player.STATE_READY -> {
                            isPlayerReady = true
                            isBuffering = false
                        }
                        androidx.media3.common.Player.STATE_BUFFERING -> {
                            isBuffering = true
                        }
                        else -> {
                            isBuffering = false
                        }
                    }
                }
            })
        }
    }

    // Reset manual user pause when post leaves viewport
    LaunchedEffect(isInViewport) {
        if (!isInViewport) {
            userPaused = false
        }
    }

    // Viewport auto-play / pause controller
    LaunchedEffect(isInViewport, isActivePage, userPaused) {
        if (isInViewport && isActivePage && !userPaused) {
            // Settling debounce: 150ms delay avoids hardware decoder thrashing during rapid fling
            kotlinx.coroutines.delay(150L)
            if (isInViewport && isActivePage && !userPaused) {
                if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.playWhenReady = true
                player.play()
            }
        } else {
            // Immediate halt when leaving viewport, changing page, or user-paused
            player.pause()
            player.playWhenReady = false
        }
    }

    // Sync volume with mute state
    LaunchedEffect(effectiveMuted) {
        player.volume = if (effectiveMuted) 0f else 1f
    }

    // Smooth progress updates while playing
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val dur = player.duration
            if (dur > 0L) {
                currentProgress = (player.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            kotlinx.coroutines.delay(120L)
        }
    }

    // Player release lifecycle
    DisposableEffect(player) {
        onDispose {
            player.stop()
            player.release()
        }
    }

    // Lifecycle observer: pause on background without prematurely destroying player
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                player.pause()
                player.playWhenReady = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(videoUrl) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        onDoubleTap?.invoke(offset)
                    },
                    onTap = {
                        val nextPaused = !userPaused && isPlaying
                        userPaused = nextPaused
                        overlayShowsPauseIcon = nextPaused
                        if (nextPaused) {
                            player.pause()
                            player.playWhenReady = false
                        } else {
                            if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) {
                                player.seekTo(0L)
                            }
                            player.playWhenReady = true
                            player.play()
                        }
                        showPlayPauseOverlay = true
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Video player surface (strict aspect-ratio fit in both vertical and horizontal layouts)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else videoAspectRatio
            val fitModifier = if (hasDetectedVideoSize) {
                if (shouldMatchVideoHeightInContainer(containerRatio, videoAspectRatio)) {
                    Modifier.fillMaxHeight().aspectRatio(videoAspectRatio)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(videoAspectRatio)
                }
            } else {
                Modifier.fillMaxSize()
            }

            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    val aspectFrame = androidx.media3.ui.AspectRatioFrameLayout(ctx).apply {
                        resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setAspectRatio(videoAspectRatio)
                    }
                    val tv = android.view.TextureView(ctx)
                    aspectFrame.addView(
                        tv,
                        android.widget.FrameLayout.LayoutParams(
                            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    )
                    aspectFrame.tag = tv
                    player.setVideoTextureView(tv)
                    aspectFrame
                },
                update = { view ->
                    val aspectFrame = view as androidx.media3.ui.AspectRatioFrameLayout
                    if (hasDetectedVideoSize) {
                        aspectFrame.setAspectRatio(videoAspectRatio)
                    }
                    val tv = aspectFrame.tag as? android.view.TextureView
                    if (tv != null) {
                        player.setVideoTextureView(tv)
                    }
                },
                onRelease = { view ->
                    val aspectFrame = view as? androidx.media3.ui.AspectRatioFrameLayout
                    val tv = aspectFrame?.tag as? android.view.TextureView
                    if (tv != null) {
                        player.clearVideoTextureView(tv)
                    }
                },
                modifier = fitModifier
            )
        }

        // Thumbnail poster while buffering / not yet ready (Fit prevents pre-playback stretching)
        if (!isPlayerReady && !thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(thumbnailUrl).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Center Gradient Filled Circle Play / Pause Animated Feedback (matching Flash Feed)
        val isPausedState = userPaused || (!isPlaying && !(isBuffering && isInViewport))
        val showCenterControl = showPlayPauseOverlay || isPausedState
        val centerAlpha by animateFloatAsState(
            targetValue = if (showPlayPauseOverlay) playPauseAlpha else if (isPausedState) 0.94f else 0f,
            animationSpec = tween(220),
            label = "communityCenterPlayPauseAlpha"
        )
        val centerScale by animateFloatAsState(
            targetValue = if (showPlayPauseOverlay) playPauseScale else if (isPausedState) 1f else 0.72f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "communityCenterPlayPauseScale"
        )
        if (showCenterControl && centerAlpha > 0.01f) {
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

        // Buffering indicator
        if (isBuffering && isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                color = Color.White.copy(alpha = 0.85f),
                strokeWidth = 3.dp
            )
        }

        // Floating "Watch Flash" pill in bottom-left corner
        if (onVideoClick != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 10.dp, start = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onVideoClick() }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Lucide.Play,
                    contentDescription = "Watch Flash",
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "Watch Flash",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Floating Audio Mute/Unmute toggle button in bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 10.dp, end = 10.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (onToggleMute != null) {
                        onToggleMute()
                    } else {
                        localMuted = !localMuted
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (effectiveMuted) Lucide.VolumeX else Lucide.Volume2,
                contentDescription = if (effectiveMuted) "Unmute" else "Mute",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        // Bottom slim video progress bar
        if (isPlayerReady) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(currentProgress)
                        .background(Color.White.copy(alpha = 0.9f))
                )
            }
        }
    }
}

/**
 * Media viewport for community feed posts supporting single-item, multi-image, and multi-work carousels.
 * Encapsulates gestures, double-tap heart bursts, counter badges, and video overlays.
 */
@Composable
fun PostMediaCarousel(
    work: DiscoverPost,
    slides: List<PostMediaSlide>,
    pagerState: PagerState,
    repository: WorkRepository,
    colors: OscellionPalette = LocalOscellionColors.current,
    doubleTapLikeState: DoubleTapLikeState,
    onDoubleTap: (Offset) -> Unit,
    onVideoClick: (() -> Unit)? = null,
    isInViewport: Boolean = false,
    isFeedMuted: Boolean = true,
    onToggleFeedMute: (() -> Unit)? = null,
    hasAttachedMusic: Boolean = false,
    onToggleMusicMute: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentSlideIsVideo = if (slides.size > 1) {
        slides.getOrNull(pagerState.currentPage) is PostMediaSlide.VideoSlide
    } else {
        slides.firstOrNull() is PostMediaSlide.VideoSlide
    }

    Box(
        modifier = modifier
            .clip(RectangleShape)
            .background(if (colors.isDark) Color(0xFF101012) else Color(0xFFE5E5EA)),
        contentAlignment = Alignment.Center
    ) {
        if (slides.size > 1) {
            // Multi-media carousel via HorizontalPager
            HorizontalPager(
                state = pagerState,
                key = { pageIndex ->
                    slides.getOrNull(pageIndex)?.let { slide ->
                        when (slide) {
                            is PostMediaSlide.ImageSlide -> slide.url
                            is PostMediaSlide.VideoSlide -> slide.videoUrl
                            is PostMediaSlide.WorkSlide -> slide.jsonUrl
                        }
                    } ?: pageIndex
                },
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val slide = slides.getOrNull(pageIndex)
                val isVideoSlide = slide is PostMediaSlide.VideoSlide
                val isActive = (pagerState.currentPage == pageIndex)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (!isVideoSlide) {
                                Modifier.pointerInput(pageIndex, hasAttachedMusic) {
                                    detectTapGestures(
                                        onDoubleTap = onDoubleTap,
                                        onTap = if (hasAttachedMusic) {
                                            { (onToggleMusicMute ?: onToggleFeedMute)?.invoke() }
                                        } else null
                                    )
                                }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (slide) {
                        is PostMediaSlide.ImageSlide -> {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(slide.url).crossfade(true).build(),
                                contentDescription = "${work.title} - ${pageIndex + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        is PostMediaSlide.WorkSlide -> {
                            PostWorkSlideView(
                                jsonUrl = slide.jsonUrl,
                                repository = repository,
                                isInViewport = isInViewport && isActive,
                                colors = colors,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is PostMediaSlide.VideoSlide -> {
                            PostVideoSlideView(
                                videoUrl = slide.videoUrl,
                                thumbnailUrl = slide.thumbnailUrl,
                                onDoubleTap = onDoubleTap,
                                onVideoClick = onVideoClick,
                                isActivePage = isActive,
                                isInViewport = isInViewport && isActive,
                                isMuted = isFeedMuted,
                                onToggleMute = onToggleFeedMute,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)),
                                contentAlignment = Alignment.Center
                            ) {
                                AiWaveSphereIcon(modifier = Modifier.size(44.dp))
                            }
                        }
                    }
                }
            }

            // Top-right frosted liquid-glass slide counter pill (e.g. "1/3", "2/3")
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF161820).copy(alpha = 0.62f),
                                Color(0xFF0A0B0F).copy(alpha = 0.72f)
                            )
                        )
                    )
                    .border(
                        width = 0.6.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1}/${slides.size}",
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        } else {
            // Single slide: Direct rendering without pager overhead
            val singleSlide = slides.firstOrNull()
            val isVideoSlide = singleSlide is PostMediaSlide.VideoSlide
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!isVideoSlide) {
                            Modifier.pointerInput(work.id, hasAttachedMusic) {
                                detectTapGestures(
                                    onDoubleTap = onDoubleTap,
                                    onTap = if (hasAttachedMusic) {
                                        { (onToggleMusicMute ?: onToggleFeedMute)?.invoke() }
                                    } else null
                                )
                            }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    singleSlide is PostMediaSlide.VideoSlide -> {
                        PostVideoSlideView(
                            videoUrl = singleSlide.videoUrl,
                            thumbnailUrl = singleSlide.thumbnailUrl,
                            onDoubleTap = onDoubleTap,
                            onVideoClick = onVideoClick,
                            isActivePage = true,
                            isInViewport = isInViewport,
                            isMuted = isFeedMuted,
                            onToggleMute = onToggleFeedMute,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    singleSlide is PostMediaSlide.ImageSlide -> {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(singleSlide.url).crossfade(true).build(),
                            contentDescription = work.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    singleSlide is PostMediaSlide.WorkSlide -> {
                        PostWorkSlideView(
                            jsonUrl = singleSlide.jsonUrl,
                            repository = repository,
                            isInViewport = isInViewport,
                            colors = colors,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    work.postType == "image" && !work.imageUrl.isNullOrBlank() -> {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(work.imageUrl).crossfade(true).build(),
                            contentDescription = work.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    work.jsonUrl.isNotBlank() -> {
                        PostWorkSlideView(
                            jsonUrl = work.jsonUrl,
                            repository = repository,
                            isInViewport = isInViewport,
                            colors = colors,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    !work.imageUrl.isNullOrBlank() -> {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(work.imageUrl).crossfade(true).build(),
                            contentDescription = work.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
                                            if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AiWaveSphereIcon(modifier = Modifier.size(44.dp))
                        }
                    }
                }
            }
        }

        // Flash Video Controls & Duration Badge (matches creator_feed_mobile_app_ui.html)
        if (slides.isEmpty() && (work.postType == "video" || work.postType == "flash")) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Lucide.Play,
                    contentDescription = "Play Flash Video",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.90f))
                        .border(0.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Lucide.Zap,
                            contentDescription = null,
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (work.aspectRatio == "16:9") "2:14" else "0:28",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }
        }

        // Centered Frosted Liquid-Glass Scroll Dots Pill for Multi-Slide Posts
        if (slides.size > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF161820).copy(alpha = 0.58f),
                                Color(0xFF0A0B0F).copy(alpha = 0.70f)
                            )
                        )
                    )
                    .border(
                        width = 0.6.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                PostScrollDotsIndicator(
                    totalDots = slides.size,
                    selectedIndex = pagerState.currentPage,
                    currentPageOffsetFraction = pagerState.currentPageOffsetFraction,
                    isDark = true,
                    onDotClick = { targetIndex ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetIndex)
                        }
                    }
                )
            }
        }

        // Instagram-style Audio Mute/Unmute toggle button for Photo / Work posts with attached music
        if (hasAttachedMusic && !currentSlideIsVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 10.dp, end = 10.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        (onToggleMusicMute ?: onToggleFeedMute)?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFeedMuted) Lucide.VolumeX else Lucide.Volume2,
                    contentDescription = if (isFeedMuted) "Unmute soundtrack" else "Mute soundtrack",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Double Tap Heart Reaction Overlay (shared across single and multi-page slides)
        FlatDoubleTapHeartOverlay(
            state = doubleTapLikeState,
            modifier = Modifier.fillMaxSize()
        )
    }
}
