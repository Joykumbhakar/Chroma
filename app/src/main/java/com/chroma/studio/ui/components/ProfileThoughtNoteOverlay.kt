package com.chroma.studio.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.screens.OscellionProfilePalette
import com.chroma.studio.ui.screens.ProfileTightTextStyle
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Parsed layout representation of the user's Profile Status inside the Thought Note bubble.
 */
@Immutable
data class ProfileThoughtNoteContent(
    val emoji: String,
    val primaryText: String,
    val subtitleText: String,
    val isMusic: Boolean,
    val isEmojiOnly: Boolean,
    val isEmpty: Boolean
)

/**
 * Parses legacy/current Profile Status fields (`statusEmoji`, `statusText`) into Thought Note
 * display fields, automatically detecting music/listening status lines and "Song - Artist" pairs.
 */
fun parseProfileThoughtNoteContent(
    statusEmoji: String?,
    statusText: String?
): ProfileThoughtNoteContent {
    val cleanEmoji = statusEmoji.orEmpty().trim()
    val cleanText = statusText.orEmpty().trim()
    if (cleanEmoji.isEmpty() && cleanText.isEmpty()) {
        return ProfileThoughtNoteContent(
            emoji = "",
            primaryText = "",
            subtitleText = "",
            isMusic = false,
            isEmojiOnly = false,
            isEmpty = true
        )
    }

    val lower = cleanText.lowercase()
    val hasTrackSeparator = cleanText.contains(" - ") || cleanText.contains(" — ") || cleanText.contains(" · ")
    val isMusic = cleanEmoji in setOf("🎧", "🎵", "🎶", "🎼") ||
        lower.contains("listening") ||
        lower.contains("playing") ||
        lower.contains("spotify") ||
        lower.contains("music") ||
        hasTrackSeparator

    val isEmojiOnly = cleanEmoji.isNotEmpty() && cleanText.isEmpty()

    if (isMusic) {
        val separator = when {
            cleanText.contains(" — ") -> " — "
            cleanText.contains(" - ") -> " - "
            cleanText.contains(" · ") -> " · "
            else -> null
        }
        val primary: String
        val subtitle: String
        if (separator != null) {
            val parts = cleanText.split(separator, limit = 2)
            primary = parts.getOrNull(0)?.trim().orEmpty().ifEmpty { cleanText }
            subtitle = parts.getOrNull(1)?.trim().orEmpty()
        } else {
            primary = cleanText.ifEmpty { "Listening Music" }
            subtitle = ""
        }
        return ProfileThoughtNoteContent(
            emoji = cleanEmoji,
            primaryText = primary,
            subtitleText = subtitle,
            isMusic = true,
            isEmojiOnly = false,
            isEmpty = false
        )
    }

    return ProfileThoughtNoteContent(
        emoji = cleanEmoji,
        primaryText = cleanText,
        subtitleText = "",
        isMusic = false,
        isEmojiOnly = isEmojiOnly,
        isEmpty = false
    )
}

/**
 * Pure helper computing the (x, y) pixel offset of the Thought Note bubble so it centers cleanly
 * horizontally over the avatar while hugging the avatar's top crown (accounting for zoom & back-button clearance).
 */
fun computeThoughtBubbleOffsetPx(
    innerWidthPx: Float,
    avatarDxPx: Float,
    avatarSizePx: Float,
    avatarYOffsetPx: Float,
    avatarZoom: Float,
    bubbleWidthPx: Int,
    bubbleHeightPx: Int,
    showBackButton: Boolean,
    bannerEase: Float,
    overlapIntoAvatarPx: Int,
    minCollapsedWithBackPx: Int,
    minScreenEdgeOverflowPx: Int
): Pair<Int, Int> {
    val avatarCenterX = avatarDxPx + avatarSizePx / 2f
    val idealX = (avatarCenterX - bubbleWidthPx / 2f).roundToInt()
    val minLeftX = if (showBackButton) {
        val fraction = (bannerEase * 2f).coerceIn(0f, 1f)
        (minCollapsedWithBackPx + (-minScreenEdgeOverflowPx - minCollapsedWithBackPx) * fraction).roundToInt()
    } else {
        -minScreenEdgeOverflowPx
    }
    val maxRightX = (innerWidthPx - bubbleWidthPx + minScreenEdgeOverflowPx).roundToInt()
    val xPx = idealX.coerceIn(minLeftX, maxOf(minLeftX, maxRightX))

    val avatarExtraTopPx = ((avatarSizePx * (avatarZoom - 1f)) / 2f).roundToInt()
    val avatarVisualTopPx = avatarYOffsetPx.roundToInt() - avatarExtraTopPx
    val yPx = (avatarVisualTopPx + overlapIntoAvatarPx) - bubbleHeightPx
    return xPx to yPx
}

/**
 * Pure helper computing the updated `statusLikedBy` list when a user toggles a note heart reaction.
 */
fun toggleProfileNoteLikeList(
    currentLikedBy: List<String>,
    likerUid: String,
    shouldLike: Boolean
): List<String> {
    if (likerUid.isBlank()) return currentLikedBy
    return if (shouldLike) {
        if (currentLikedBy.contains(likerUid)) currentLikedBy else currentLikedBy + likerUid
    } else {
        currentLikedBy.filterNot { it == likerUid }
    }
}

@Immutable
private data class ThoughtNoteTokens(
    val pageBg: Color,
    val noteBg: Color,
    val noteText: Color,
    val noteSubtext: Color,
    val noteShadow: Color,
    val noteShadowTight: Color,
    val glassEdgeStrong: Color,
    val glassEdgeMid: Color,
    val glassEdgeGlow: Color
)

private val HeartGradStart = Color(0xFFFF6B9D)
private val HeartGradMid = Color(0xFFFF304F)
private val HeartGradEnd = Color(0xFFE61C5D)

private enum class BurstParticleType { HEART, SPARKLE }

private data class NoteBurstParticleSpec(
    val txDp: Float,
    val tyDp: Float,
    val rotDeg: Float,
    val peakScale: Float,
    val sizeDp: Float,
    val delaySec: Float,
    val durationSec: Float,
    val type: BurstParticleType,
    val color: Color
)

private data class NoteHeartBurstEvent(
    val id: Long,
    val originPx: Offset,
    val tiltStartDeg: Float,
    val tiltPeakDeg: Float,
    val tiltMidDeg: Float,
    val tiltEndDeg: Float,
    val driftDp: Float,
    val particles: List<NoteBurstParticleSpec>
)

@Composable
private fun rememberThoughtNoteTokens(isDark: Boolean, ringBg: Color): ThoughtNoteTokens {
    val targetBg = if (isDark) Color(0xFF262626) else Color(0xFFFFFFFF)
    val targetText = if (isDark) Color(0xFFF5F5F5) else Color(0xFF111111)
    val targetSub = if (isDark) Color(0xFFA3A3A3) else Color(0xFF737373)

    val noteBg by animateColorAsState(targetBg, tween(240), label = "noteBg")
    val noteText by animateColorAsState(targetText, tween(240), label = "noteText")
    val noteSubtext by animateColorAsState(targetSub, tween(240), label = "noteSub")

    return if (isDark) {
        ThoughtNoteTokens(
            pageBg = ringBg,
            noteBg = noteBg,
            noteText = noteText,
            noteSubtext = noteSubtext,
            noteShadow = Color.Black.copy(alpha = 0.52f),
            noteShadowTight = Color.Black.copy(alpha = 0.36f),
            glassEdgeStrong = Color.White.copy(alpha = 0.55f),
            glassEdgeMid = Color.White.copy(alpha = 0.20f),
            glassEdgeGlow = Color.White.copy(alpha = 0.14f)
        )
    } else {
        ThoughtNoteTokens(
            pageBg = ringBg,
            noteBg = noteBg,
            noteText = noteText,
            noteSubtext = noteSubtext,
            noteShadow = Color.Black.copy(alpha = 0.12f),
            noteShadowTight = Color.Black.copy(alpha = 0.05f),
            glassEdgeStrong = Color(154, 170, 194, (0.78f * 255).roundToInt()),
            glassEdgeMid = Color(198, 212, 232, (0.48f * 255).roundToInt()),
            glassEdgeGlow = Color(255, 255, 255, (0.92f * 255).roundToInt())
        )
    }
}

/**
 * Elevated Instagram-style Thought Note bubble anchored onto the profile avatar.
 * Renders the fused thought dots, corner optical glass rim, status emoji/text or listening marquee,
 * double-tap glossy heart burst + radial sparkles + spring recoil bounce, and persistent corner badge.
 * Single tap invokes [onSingleTapNote] (to open Analytics drawer or editor when empty).
 */
@Composable
fun ProfileThoughtNoteBubble(
    note: ProfileThoughtNoteContent,
    isCurrentUser: Boolean,
    isLiked: Boolean,
    likesCount: Int,
    isDark: Boolean,
    surfaceBg: Color,
    onSingleTapNote: () -> Unit,
    onDoubleTapReact: () -> Unit,
    onUnlikeBadgeClick: () -> Unit,
    onLongPressNote: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (note.isEmpty && !isCurrentUser) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val tokens = rememberThoughtNoteTokens(isDark = isDark, ringBg = surfaceBg)

    // Continuous 60/120fps clock for equalizer & marquee animations when music note is displayed
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(note.isMusic, note.primaryText) {
        if (!note.isMusic) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = frameNanos
            elapsedSec += dt
        }
    }

    val activeBursts = remember { mutableStateListOf<NoteHeartBurstEvent>() }
    var nextBurstId by remember { mutableLongStateOf(1L) }
    var bubbleSizePx by remember { mutableStateOf(IntSize.Zero) }
    val bounceProgress = remember { Animatable(1f) }
    val badgePulse = remember { Animatable(1f) }

    val bp = bounceProgress.value
    val bubbleScale = when {
        bp >= 1f -> 1f
        bp < 0.22f -> lerpNoteFloat(1f, 0.92f, easeOutCubic(bp / 0.22f))
        bp < 0.54f -> lerpNoteFloat(0.92f, 1.055f, easeOutCubic((bp - 0.22f) / 0.32f))
        bp < 0.78f -> lerpNoteFloat(1.055f, 0.988f, easeOutCubic((bp - 0.54f) / 0.24f))
        else -> lerpNoteFloat(0.988f, 1f, easeOutCubic((bp - 0.78f) / 0.22f))
    }
    val bubbleTranslateYDp = when {
        bp >= 1f -> 0f
        bp < 0.22f -> 0f
        bp < 0.54f -> lerpNoteFloat(0f, -3f, easeOutCubic((bp - 0.22f) / 0.32f))
        bp < 0.78f -> lerpNoteFloat(-3f, -1f, easeOutCubic((bp - 0.54f) / 0.24f))
        else -> lerpNoteFloat(-1f, 0f, easeOutCubic((bp - 0.78f) / 0.22f))
    }
    val roseGlowStrength = when {
        bp >= 0.78f -> 0f
        bp < 0.22f -> (bp / 0.22f)
        bp < 0.54f -> lerpNoteFloat(1f, 0.85f, (bp - 0.22f) / 0.32f)
        else -> lerpNoteFloat(0.85f, 0f, (bp - 0.54f) / 0.24f)
    }

    Box(
        modifier = modifier
            .zIndex(4f)
            .onSizeChanged { bubbleSizePx = it }
            .graphicsLayer {
                scaleX = bubbleScale
                scaleY = bubbleScale
                translationY = with(density) { bubbleTranslateYDp.dp.toPx() }
            }
            .pointerInput(note.isEmpty, note.primaryText, note.emoji) {
                detectTapGestures(
                    onTap = {
                        SoundManager.playReaction()
                        onSingleTapNote()
                    },
                    onLongPress = {
                        if (onLongPressNote != null) {
                            triggerNoteHaptic(context)
                            SoundManager.playReaction()
                            onLongPressNote()
                        }
                    },
                    onDoubleTap = { tapOffset ->
                        if (note.isEmpty) {
                            SoundManager.playReaction()
                            onSingleTapNote()
                            return@detectTapGestures
                        }
                        val w = bubbleSizePx.width.toFloat().coerceAtLeast(1f)
                        val h = bubbleSizePx.height.toFloat().coerceAtLeast(1f)
                        val minX = with(density) { 28.dp.toPx() }
                        val minY = with(density) { 20.dp.toPx() }
                        val padBottom = with(density) { 18.dp.toPx() }
                        val clamped = Offset(
                            x = tapOffset.x.coerceIn(minX, (w - minX).coerceAtLeast(minX)),
                            y = tapOffset.y.coerceIn(minY, (h - padBottom).coerceAtLeast(minY))
                        )

                        val burstId = nextBurstId++
                        activeBursts.add(createNoteHeartBurstEvent(burstId, clamped))

                        onDoubleTapReact()
                        triggerNoteHaptic(context)
                        SoundManager.playReaction()

                        scope.launch {
                            bounceProgress.snapTo(0f)
                            bounceProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = 520,
                                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                                )
                            )
                        }

                        scope.launch {
                            badgePulse.snapTo(0.72f)
                            badgePulse.animateTo(
                                targetValue = 1.24f,
                                animationSpec = tween(220, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f))
                            )
                            badgePulse.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(200, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f))
                            )
                        }

                        scope.launch {
                            delay(1080L)
                            activeBursts.removeAll { it.id == burstId }
                        }
                    }
                )
            }
            .semantics {
                contentDescription = if (note.isEmpty) {
                    "Add profile note"
                } else {
                    "Profile note. Tap for analytics and likes, double-tap to react with a heart."
                }
            }
    ) {
        val bubbleMinWidth = if (note.isMusic) 114.dp else if (note.isEmpty) 66.dp else if (note.isEmojiOnly) 42.dp else 72.dp
        val bubbleMaxWidth = 136.dp

        Box(
            modifier = Modifier
                .widthIn(min = bubbleMinWidth, max = bubbleMaxWidth)
                .heightIn(min = if (note.isEmpty) 28.dp else 32.dp)
                .drawBehind {
                    drawNoteBubbleBackgroundAndFusedDots(
                        tokens = tokens,
                        roseGlowStrength = roseGlowStrength,
                        glassAlpha = 1f
                    )
                }
                .padding(horizontal = 10.dp, vertical = 5.5.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                note.isEmpty -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Plus,
                            contentDescription = null,
                            tint = tokens.noteSubtext,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Note...",
                            color = tokens.noteSubtext,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = InterFontFamily,
                            maxLines = 1,
                            style = ProfileTightTextStyle
                        )
                    }
                }

                note.isMusic -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            NoteAudioEqualizerBars(
                                elapsedSec = elapsedSec,
                                color = tokens.noteText
                            )
                            NoteSeamlessSongMarquee(
                                text = note.primaryText,
                                elapsedSec = elapsedSec,
                                textColor = tokens.noteText,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (note.subtitleText.isNotEmpty() || note.emoji.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                if (note.emoji.isNotEmpty()) {
                                    Text(
                                        text = note.emoji,
                                        color = tokens.noteText,
                                        fontSize = 12.sp,
                                        lineHeight = 14.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (note.subtitleText.isNotEmpty()) {
                                    Text(
                                        text = note.subtitleText,
                                        color = tokens.noteSubtext,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal,
                                        lineHeight = 12.sp,
                                        fontFamily = InterFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        style = ProfileTightTextStyle,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                        }
                    }
                }

                note.isEmojiOnly -> {
                    Text(
                        text = note.emoji,
                        fontSize = 18.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                    ) {
                        if (note.emoji.isNotEmpty()) {
                            Text(
                                text = note.emoji,
                                fontSize = 13.sp,
                                lineHeight = 15.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = note.primaryText,
                            color = tokens.noteText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 13.5.sp,
                            fontFamily = InterFontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (note.emoji.isNotEmpty()) TextAlign.Start else TextAlign.Center,
                            style = ProfileTightTextStyle
                        )
                    }
                }
            }
        }

        // Persistent Corner Heart / Analytics Count Badge (right = -5dp, bottom = -5dp)
        val showCornerBadge = !note.isEmpty && (isLiked || likesCount > 0)
        val badgeScale by animateFloatAsState(
            targetValue = if (showCornerBadge) 1f else 0.35f,
            animationSpec = spring(
                dampingRatio = 0.56f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "noteBadgeScale"
        )
        val badgeAlpha by animateFloatAsState(
            targetValue = if (showCornerBadge) 1f else 0f,
            animationSpec = tween(220),
            label = "noteBadgeAlpha"
        )

        if (badgeAlpha > 0.01f) {
            val showCountLabel = likesCount > 1 || (!isLiked && likesCount > 0)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 5.dp, y = 5.dp)
                    .zIndex(5f)
                    .height(20.dp)
                    .widthIn(min = 20.dp)
                    .graphicsLayer {
                        val combinedScale = badgeScale * badgePulse.value
                        scaleX = combinedScale
                        scaleY = combinedScale
                        alpha = badgeAlpha
                        shadowElevation = with(density) { 3.5.dp.toPx() }
                        shape = CircleShape
                        clip = false
                    }
                    .clip(CircleShape)
                    .background(tokens.noteBg)
                    .border(1.5.dp, tokens.pageBg, CircleShape)
                    .clickable(
                        enabled = showCornerBadge,
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (isLiked) onUnlikeBadgeClick() else onSingleTapNote()
                        }
                    )
                    .padding(horizontal = if (showCountLabel) 5.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(2.5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(10.5.dp)) {
                    drawGradientNoteHeart(withGloss = false)
                }
                if (showCountLabel) {
                    Text(
                        text = formatNoteLikeBadgeCount(likesCount),
                        color = tokens.noteText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily,
                        style = ProfileTightTextStyle
                    )
                }
            }
        }

        // Ephemeral Double-Tap Particle & Glossy Heart Burst Overlay (unclipped)
        activeBursts.forEach { burst ->
            key(burst.id) {
                NoteHeartReactionBurstOverlay(
                    burst = burst,
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(6f)
                )
            }
        }
    }
}

private fun formatNoteLikeBadgeCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format("%.1fK", count / 1_000f)
    else -> count.toString()
}

/**
 * Bottom drawer (`ModalBottomSheet`) opened when tapping the Thought Note bubble.
 * Shows live analytics: preview of the note, total like count, quick like toggle, Edit/Clear actions
 * for the profile owner, and the list of users who liked the note.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileNoteAnalyticsSheet(
    note: ProfileThoughtNoteContent,
    statusLikedBy: List<String>,
    statusUpdatedAt: Long?,
    isCurrentUser: Boolean,
    isLikedByViewer: Boolean,
    ownerDisplayName: String,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onEditNoteClick: () -> Unit,
    onClearNoteClick: () -> Unit,
    onLikerProfileClick: (String) -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val inkPrimary = OscellionProfilePalette.inkPrimary(isDark)
    val inkMuted = OscellionProfilePalette.inkMuted(isDark)
    val cardBg = if (isDark) Color(0xFF141A26) else Color(0xFFF5F8FD)
    val hairline = OscellionProfilePalette.hairline(isDark)

    var likers by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var isLoadingLikers by remember(statusLikedBy) { mutableStateOf(statusLikedBy.isNotEmpty()) }

    LaunchedEffect(statusLikedBy) {
        if (statusLikedBy.isEmpty()) {
            likers = emptyList()
            isLoadingLikers = false
        } else {
            isLoadingLikers = true
            val fetched = DiscoverRepository.getInstance()
                .getProfilesByIds(statusLikedBy.reversed(), limit = 50)
            val orderMap = statusLikedBy.reversed().withIndex().associate { it.value to it.index }
            likers = fetched.sortedBy { orderMap[it.uid] ?: Int.MAX_VALUE }
            isLoadingLikers = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OscellionProfilePalette.elevatedCard(isDark),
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        windowInsets = WindowInsets(0.dp)
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 22.dp)
        ) {
            // Top header row: bare filled heart + count on left, owner Edit / Remove actions on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            SoundManager.playReaction()
                            onToggleLike()
                        }
                    )
                ) {
                    Canvas(modifier = Modifier.size(19.dp)) {
                        drawGradientNoteHeart(withGloss = false)
                    }
                    Text(
                        text = formatNoteLikeBadgeCount(statusLikedBy.size),
                        color = inkPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily,
                        style = ProfileTightTextStyle
                    )
                }

                if (isCurrentUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                SoundManager.playReaction()
                                onEditNoteClick()
                            },
                            shape = CircleShape,
                            color = cardBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.Pencil,
                                    contentDescription = "Edit Note",
                                    tint = inkPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Edit",
                                    color = inkPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily,
                                    style = ProfileTightTextStyle
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                SoundManager.playReaction()
                                onClearNoteClick()
                            },
                            shape = CircleShape,
                            color = Color(0xFFEF4444).copy(alpha = if (isDark) 0.18f else 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.Trash2,
                                    contentDescription = "Remove Note",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Remove",
                                    color = Color(0xFFEF4444),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily,
                                    style = ProfileTightTextStyle
                                )
                            }
                        }
                    }
                }
            }

            when {
                isLoadingLikers -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = OscellionProfilePalette.BlueAccent
                        )
                    }
                }

                likers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg.copy(alpha = 0.65f))
                            .padding(vertical = 26.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Heart,
                                contentDescription = null,
                                tint = inkMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "No likes yet",
                                color = inkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = InterFontFamily,
                                style = ProfileTightTextStyle
                            )
                            Text(
                                text = "Double-tap the thought note bubble to leave a heart",
                                color = inkMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(bottom = 6.dp)
                    ) {
                        items(likers, key = { it.uid }) { liker ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        SoundManager.playReaction()
                                        onLikerProfileClick(liker.uid)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IosAvatarView(
                                    name = liker.displayName.ifBlank { liker.username },
                                    avatarUrl = liker.avatarUrl,
                                    size = 42.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = liker.displayName.ifBlank { liker.username.ifBlank { "Member" } },
                                            color = inkPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = InterFontFamily,
                                            style = ProfileTightTextStyle,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (liker.verified) {
                                            VerifiedBadge(
                                                size = 15.dp,
                                                tone = liker.verifiedTone,
                                                userId = liker.uid,
                                                showGlow = false
                                            )
                                        }
                                    }
                                    if (liker.username.isNotBlank()) {
                                        Text(
                                            text = "@${liker.username}",
                                            color = inkMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = InterFontFamily,
                                            style = ProfileTightTextStyle
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Lucide.ChevronRight,
                                    contentDescription = null,
                                    tint = inkMuted.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (liker != likers.last()) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = hairline.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(start = 62.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Apple-style editor for adding or editing the user's Profile Thought Note.
 * Includes a live Thought Note bubble preview above the user's avatar, text input with
 * music-note support ("Song - Artist"), emoji picker grid, quick mood presets, and remove action.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileNoteEditorScreen(
    initialEmoji: String,
    initialText: String,
    avatarUrl: String = "",
    displayName: String = "",
    onDismiss: () -> Unit,
    onSave: (emoji: String, text: String) -> Unit,
    canRemove: Boolean = initialEmoji.isNotBlank() || initialText.isNotBlank(),
    onRemove: (() -> Unit)? = null
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val pageBg = OscellionProfilePalette.sheetBg(isDark)
    val cardBg = OscellionProfilePalette.elevatedCard(isDark)
    val subtleSurface = if (isDark) Color(0xFF192233) else Color(0xFFEFF3FA)
    val inkPrimary = OscellionProfilePalette.inkPrimary(isDark)
    val inkMuted = OscellionProfilePalette.inkMuted(isDark)
    val accentBlue = OscellionProfilePalette.BlueAccent

    var tempEmoji by remember(initialEmoji) { mutableStateOf(initialEmoji) }
    var tempText by remember(initialText) { mutableStateOf(initialText) }

    val isEditing = initialEmoji.isNotBlank() || initialText.isNotBlank()
    val hasChanges = tempEmoji.trim() != initialEmoji.trim() || tempText.trim() != initialText.trim()
    val hasContent = tempEmoji.isNotBlank() || tempText.isNotBlank()
    val previewNote = remember(tempEmoji, tempText) {
        parseProfileThoughtNoteContent(tempEmoji, tempText)
    }

    val emojis = remember {
        listOf(
            "✨", "🎨", "🚀", "💡", "☕", "🔥", "🎧", "🎵",
            "🌿", "📸", "⚡", "💻", "🌙", "❤️", "🎬", "🎮"
        )
    }
    val quickPresets = remember {
        listOf(
            "🎧" to "Midnight City - M83",
            "🚀" to "Shipping something new",
            "🎨" to "In the studio",
            "☕" to "Coffee & focus mode",
            "💡" to "Brainstorming ideas",
            "🌙" to "Late night session"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(
            isDark = isDark,
            systemBarColor = pageBg,
            isBottomSheet = false,
            clearPlatformDim = true
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Apple-style Navigation Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(subtleSurface)
                        .clickable {
                            SoundManager.playReaction()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = "Close",
                        tint = inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = if (isEditing) "Edit Status Note" else "New Status Note",
                    color = inkPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = InterFontFamily,
                    style = ProfileTightTextStyle
                )

                val canSubmit = hasContent && (hasChanges || !isEditing)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (canSubmit) accentBlue
                            else subtleSurface
                        )
                        .clickable(enabled = canSubmit) {
                            SoundManager.playReaction()
                            onSave(tempEmoji, tempText)
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEditing) "Save" else "Share",
                        color = if (canSubmit) Color.White else inkMuted.copy(alpha = 0.6f),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                        style = ProfileTightTextStyle
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = OscellionProfilePalette.hairline(isDark)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Live Preview Stage: User Avatar + Real-Time Thought Note Bubble
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .padding(top = 54.dp, bottom = 22.dp, start = 16.dp, end = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.TopCenter) {
                        IosAvatarView(
                            name = displayName.ifBlank { "You" },
                            avatarUrl = avatarUrl,
                            size = 82.dp
                        )
                        Box(
                            modifier = Modifier
                                .offset(y = (-42).dp)
                        ) {
                            ProfileThoughtNoteBubble(
                                note = previewNote,
                                isCurrentUser = true,
                                isLiked = false,
                                likesCount = 0,
                                isDark = isDark,
                                surfaceBg = cardBg,
                                onSingleTapNote = {},
                                onDoubleTapReact = {},
                                onUnlikeBadgeClick = {},
                                onLongPressNote = null
                            )
                        }
                    }
                }

                // Note Text Input Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "YOUR THOUGHT",
                            color = inkMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            fontFamily = InterFontFamily
                        )
                        Text(
                            text = "${tempText.length}/60",
                            color = if (tempText.length >= 55) Color(0xFFEF4444) else inkMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = InterFontFamily
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(subtleSurface)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (tempEmoji.isNotBlank()) {
                            Text(
                                text = tempEmoji,
                                fontSize = 18.sp,
                                modifier = Modifier.clickable { tempEmoji = "" }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BasicTextField(
                                value = tempText,
                                onValueChange = { tempText = it.take(60) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    fontFamily = InterFontFamily,
                                    color = inkPrimary,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(accentBlue),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (tempText.isEmpty()) {
                                        Text(
                                            text = "Share a thought or Song - Artist",
                                            fontSize = 14.5.sp,
                                            fontFamily = InterFontFamily,
                                            color = inkMuted.copy(alpha = 0.75f)
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                        if (tempText.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(inkMuted.copy(alpha = 0.18f))
                                    .clickable { tempText = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = "Clear text",
                                    tint = inkPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Music,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Use \"Song - Artist\" with 🎧 or 🎵 to show a live music note",
                            color = inkMuted,
                            fontSize = 12.sp,
                            fontFamily = InterFontFamily
                        )
                    }
                }

                // Mood Emoji Picker Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MOOD EMOJI",
                            color = inkMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            fontFamily = InterFontFamily
                        )
                        if (tempEmoji.isNotBlank()) {
                            Text(
                                text = "Clear",
                                color = accentBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = InterFontFamily,
                                modifier = Modifier.clickable { tempEmoji = "" }
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        emojis.forEach { em ->
                            val selected = tempEmoji == em
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) accentBlue.copy(alpha = if (isDark) 0.28f else 0.16f)
                                        else subtleSurface
                                    )
                                    .clickable {
                                        SoundManager.playReaction()
                                        tempEmoji = if (selected) "" else em
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = em, fontSize = 21.sp)
                            }
                        }
                    }
                }

                // Quick Suggestions Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "QUICK SUGGESTIONS",
                        color = inkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        fontFamily = InterFontFamily
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPresets.forEach { (presetEmoji, presetText) ->
                            val isSelected = tempEmoji == presetEmoji && tempText == presetText
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) accentBlue.copy(alpha = if (isDark) 0.28f else 0.16f)
                                        else subtleSurface
                                    )
                                    .clickable {
                                        SoundManager.playReaction()
                                        tempEmoji = presetEmoji
                                        tempText = presetText
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = presetEmoji, fontSize = 14.sp)
                                Text(
                                    text = presetText,
                                    color = if (isSelected) accentBlue else inkPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Remove / Hide Status Note Action
                if (canRemove && onRemove != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444).copy(alpha = if (isDark) 0.16f else 0.10f))
                            .clickable {
                                SoundManager.playReaction()
                                onRemove()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Lucide.Trash2,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (initialEmoji.isBlank() && initialText.isBlank()) "Hide Note Bubble" else "Remove Status Note",
                            color = Color(0xFFEF4444),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = InterFontFamily
                        )
                    }
                }
            }
        }
    }
}

private fun formatNoteRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Updated just now"
        diffSec < 3600L -> "Updated ${diffSec / 60L}m ago"
        diffSec < 86400L -> "Updated ${diffSec / 3600L}h ago"
        else -> "Updated ${diffSec / 86400L}d ago"
    }
}

// =========================================================================
// Thought Bubble Surface, Fused Shadow, Dots & Optical Corner Glass Rim
// =========================================================================

private fun DrawScope.drawNoteBubbleBackgroundAndFusedDots(
    tokens: ThoughtNoteTokens,
    roseGlowStrength: Float,
    glassAlpha: Float
) {
    val w = size.width
    val h = size.height
    val cornerR = minOf(18.dp.toPx(), h / 2f)

    // Compact attached bubble & detached thought dot descending cleanly onto the avatar crown
    val bigBubbleCx = 20.dp.toPx().coerceAtMost(w * 0.42f)
    val bigBubbleCy = h - 2.dp.toPx()
    val bigBubbleR = 6.dp.toPx()

    val smallDotCx = (bigBubbleCx + 8.dp.toPx()).coerceAtMost(w * 0.60f)
    val smallDotCy = h + 7.5.dp.toPx()
    val smallDotR = 3.dp.toPx()

    val noteBgArgb = tokens.noteBg.toArgb()

    val mainShadowColor = if (roseGlowStrength > 0.01f) {
        androidx.compose.ui.graphics.lerp(
            tokens.noteShadow,
            Color(0xFFFF3052).copy(alpha = 0.30f),
            roseGlowStrength
        )
    } else {
        tokens.noteShadow
    }
    val mainShadowDy = (6f + 3f * roseGlowStrength).dp.toPx()
    val mainShadowRadius = (14f + 5f * roseGlowStrength).dp.toPx()

    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        val rect = RectF(0f, 0f, w, h)

        val dotShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = noteBgArgb
            setShadowLayer(
                5.dp.toPx(),
                0f,
                2.dp.toPx(),
                tokens.noteShadow.copy(alpha = (tokens.noteShadow.alpha * 1.25f).coerceAtMost(0.55f)).toArgb()
            )
        }
        nc.drawCircle(smallDotCx, smallDotCy, smallDotR, dotShadowPaint)

        val wideShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = noteBgArgb
            setShadowLayer(
                mainShadowRadius,
                0f,
                mainShadowDy,
                mainShadowColor.toArgb()
            )
        }
        nc.drawRoundRect(rect, cornerR, cornerR, wideShadowPaint)
        nc.drawCircle(bigBubbleCx, bigBubbleCy, bigBubbleR, wideShadowPaint)

        val tightShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = noteBgArgb
            setShadowLayer(
                4.dp.toPx(),
                0f,
                1.5.dp.toPx(),
                tokens.noteShadowTight.toArgb()
            )
        }
        nc.drawRoundRect(rect, cornerR, cornerR, tightShadowPaint)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = noteBgArgb
            style = Paint.Style.FILL
        }
        nc.drawRoundRect(rect, cornerR, cornerR, fillPaint)
        nc.drawCircle(bigBubbleCx, bigBubbleCy, bigBubbleR, fillPaint)

        if (glassAlpha > 0.01f) {
            val strongArgb = tokens.glassEdgeStrong.copy(alpha = tokens.glassEdgeStrong.alpha * glassAlpha).toArgb()
            val midArgb = tokens.glassEdgeMid.copy(alpha = tokens.glassEdgeMid.alpha * glassAlpha).toArgb()
            val clearArgb = android.graphics.Color.TRANSPARENT

            val strokeW = 1.25.dp.toPx()
            val halfStroke = strokeW / 2f
            val borderRect = RectF(halfStroke, halfStroke, w - halfStroke, h - halfStroke)
            val borderRadius = (cornerR - halfStroke).coerceAtLeast(1f)

            val rx = 64.dp.toPx()
            val ry = 46.dp.toPx()

            fun createCornerShader(cx: Float, cy: Float): RadialGradient {
                val gradient = RadialGradient(
                    0f,
                    0f,
                    rx,
                    intArrayOf(strongArgb, midArgb, clearArgb),
                    floatArrayOf(0f, 0.46f, 1f),
                    Shader.TileMode.CLAMP
                )
                val matrix = Matrix().apply {
                    setScale(1f, ry / rx)
                    postTranslate(cx, cy)
                }
                gradient.setLocalMatrix(matrix)
                return gradient
            }

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }

            rimPaint.shader = createCornerShader(0f, 0f)
            nc.drawRoundRect(borderRect, borderRadius, borderRadius, rimPaint)

            rimPaint.shader = createCornerShader(w, h)
            nc.drawRoundRect(borderRect, borderRadius, borderRadius, rimPaint)

            val glintInset = 1.75.dp.toPx()
            val glintRect = RectF(glintInset, glintInset, w - glintInset, h - glintInset)
            val glintRadius = (cornerR - glintInset).coerceAtLeast(1f)
            val glowArgb = tokens.glassEdgeGlow.copy(alpha = tokens.glassEdgeGlow.alpha * 0.65f * glassAlpha).toArgb()

            val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.dp.toPx()
            }

            fun createGlintShader(cx: Float, cy: Float): RadialGradient {
                val gradient = RadialGradient(
                    0f,
                    0f,
                    50.dp.toPx(),
                    intArrayOf(glowArgb, clearArgb),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                val matrix = Matrix().apply {
                    setScale(1f, 38f / 50f)
                    postTranslate(cx, cy)
                }
                gradient.setLocalMatrix(matrix)
                return gradient
            }

            glintPaint.shader = createGlintShader(0f, 0f)
            nc.drawRoundRect(glintRect, glintRadius, glintRadius, glintPaint)

            glintPaint.shader = createGlintShader(w, h)
            nc.drawRoundRect(glintRect, glintRadius, glintRadius, glintPaint)
        }
    }
}

// =========================================================================
// Animated Audio Equalizer & Seamless Scrolling Marquee
// =========================================================================

@Composable
private fun NoteAudioEqualizerBars(
    elapsedSec: Float,
    color: Color
) {
    val scale1 = computeNoteEqBarScale(elapsedSec, delaySec = 0f)
    val scale2 = computeNoteEqBarScale(elapsedSec, delaySec = -0.32f)
    val scale3 = computeNoteEqBarScale(elapsedSec, delaySec = -0.64f)

    Row(
        modifier = Modifier.height(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.3.dp)
                .height(7.dp)
                .graphicsLayer { scaleY = scale1 }
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(2.3.dp)
                .height(11.5.dp)
                .graphicsLayer { scaleY = scale2 }
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(2.3.dp)
                .height(8.5.dp)
                .graphicsLayer { scaleY = scale3 }
                .clip(CircleShape)
                .background(color)
        )
    }
}

private fun computeNoteEqBarScale(elapsedSec: Float, delaySec: Float): Float {
    val period = 0.92f
    val shifted = (elapsedSec - delaySec).let { if (it < 0f) it + period * 100f else it }
    val cycleIndex = (shifted / period).toInt()
    val rawT = (shifted % period) / period
    val t = if (cycleIndex % 2 == 1) 1f - rawT else rawT

    return if (t < 0.5f) {
        lerpNoteFloat(0.45f, 1.05f, easeInOutSine(t / 0.5f))
    } else {
        lerpNoteFloat(1.05f, 0.62f, easeInOutSine((t - 0.5f) / 0.5f))
    }
}

@Composable
private fun NoteSeamlessSongMarquee(
    text: String,
    elapsedSec: Float,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val style = remember(textColor) {
        TextStyle(
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.02f * 11.5f).sp,
            fontFamily = InterFontFamily,
            lineHeight = 13.sp
        )
    }

    val measuredLayout = remember(text, style) {
        textMeasurer.measure(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false
        )
    }

    val gapPx = with(density) { 24.dp.toPx() }
    val cyclePx = (measuredLayout.size.width.toFloat() + gapPx).coerceAtLeast(1f)
    val cycleDp = with(density) { cyclePx.toDp().value }
    val durationSec = (cycleDp / 22f).coerceIn(4.8f, 14f)
    val scrollOffsetPx = ((elapsedSec % durationSec) / durationSec) * cyclePx

    Box(
        modifier = modifier
            .height(16.dp)
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.00f to Color.Transparent,
                        0.10f to Color.Black,
                        0.88f to Color.Black,
                        1.00f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = Modifier.offset { IntOffset((-scrollOffsetPx).roundToInt(), 0) }
        )
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = Modifier.offset { IntOffset((cyclePx - scrollOffsetPx).roundToInt(), 0) }
        )
    }
}

// =========================================================================
// Double-Tap Heart Burst, Expanding Ring & Radial Sparkle Overlay
// =========================================================================

private fun createNoteHeartBurstEvent(id: Long, originPx: Offset): NoteHeartBurstEvent {
    val dir = if (Random.nextBoolean()) 1f else -1f
    val tiltStart = (-14f - Random.nextFloat() * 8f) * dir
    val tiltPeak = (8f + Random.nextFloat() * 6f) * dir
    val tiltMid = (-4f - Random.nextFloat() * 3f) * dir
    val tiltEnd = (2f + Random.nextFloat() * 4f) * dir
    val drift = Random.nextFloat() * 16f - 8f

    data class RawSpec(
        val angleDeg: Float,
        val distDp: Float,
        val type: BurstParticleType,
        val sizeDp: Float,
        val color: Color,
        val delaySec: Float
    )

    val specs = listOf(
        RawSpec(-138f, 44f, BurstParticleType.HEART, 12f, HeartGradMid, 0.03f),
        RawSpec(-95f, 50f, BurstParticleType.SPARKLE, 10f, Color(0xFFFF6B9D), 0.01f),
        RawSpec(-42f, 46f, BurstParticleType.HEART, 11f, HeartGradMid, 0.05f),
        RawSpec(16f, 38f, BurstParticleType.SPARKLE, 9f, Color(0xFFFFB3C6), 0.04f),
        RawSpec(162f, 38f, BurstParticleType.SPARKLE, 9f, Color(0xFFFF4D6D), 0.02f),
        RawSpec(-68f, 56f, BurstParticleType.HEART, 9f, HeartGradMid, 0.08f)
    )

    val particles = specs.map { spec ->
        val jitterAngleRad = (spec.angleDeg + (Random.nextFloat() * 18f - 9f)) * (PI.toFloat() / 180f)
        val jitterDist = spec.distDp + (Random.nextFloat() * 10f - 5f)
        NoteBurstParticleSpec(
            txDp = cos(jitterAngleRad) * jitterDist,
            tyDp = sin(jitterAngleRad) * jitterDist,
            rotDeg = Random.nextFloat() * 52f - 26f,
            peakScale = 0.9f + Random.nextFloat() * 0.25f,
            sizeDp = spec.sizeDp,
            delaySec = spec.delaySec,
            durationSec = 0.66f + Random.nextFloat() * 0.16f,
            type = spec.type,
            color = spec.color
        )
    }

    return NoteHeartBurstEvent(
        id = id,
        originPx = originPx,
        tiltStartDeg = tiltStart,
        tiltPeakDeg = tiltPeak,
        tiltMidDeg = tiltMid,
        tiltEndDeg = tiltEnd,
        driftDp = drift,
        particles = particles
    )
}

@Composable
private fun NoteHeartReactionBurstOverlay(
    burst: NoteHeartBurstEvent,
    modifier: Modifier = Modifier
) {
    val timeSec = remember(burst.id) { Animatable(0f) }
    LaunchedEffect(burst.id) {
        timeSec.animateTo(
            targetValue = 1.02f,
            animationSpec = tween(durationMillis = 1020, easing = { it })
        )
    }

    val t = timeSec.value

    Canvas(modifier = modifier) {
        val ox = burst.originPx.x
        val oy = burst.originPx.y

        // 1. Expanding rose shockwave ring (0s .. 0.56s)
        if (t <= 0.56f) {
            val rp = easeOutExpo(t / 0.56f)
            val ringScale = lerpNoteFloat(0.35f, 2.15f, rp)
            val ringAlpha = lerpNoteFloat(0.9f, 0f, rp)
            val ringRadius = (16.dp.toPx()) * ringScale
            val strokeW = lerpNoteFloat(2.5.dp.toPx(), 0.5.dp.toPx(), rp)

            drawCircle(
                color = Color(0xFFFF385C).copy(alpha = 0.72f * ringAlpha),
                radius = ringRadius,
                center = Offset(ox, oy),
                style = Stroke(width = strokeW)
            )
        }

        // 2. Six radial sparkle & mini-heart micro-particles
        burst.particles.forEach { p ->
            val localT = (t - p.delaySec) / p.durationSec
            if (localT in 0f..1f) {
                val eased = easeOutExpo(localT)
                val px: Float
                val py: Float
                val pScale: Float
                val pAlpha: Float
                val pRot: Float

                if (localT < 0.20f) {
                    val seg = easeOutCubic(localT / 0.20f)
                    px = ox + lerpNoteFloat(0f, p.txDp * 0.45f, seg).dp.toPx()
                    py = oy + lerpNoteFloat(0f, p.tyDp * 0.45f, seg).dp.toPx()
                    pScale = lerpNoteFloat(0.2f, p.peakScale, seg)
                    pAlpha = seg
                    pRot = lerpNoteFloat(0f, p.rotDeg * 0.5f, seg)
                } else {
                    val seg = easeOutCubic((localT - 0.20f) / 0.80f)
                    px = ox + lerpNoteFloat(p.txDp * 0.45f, p.txDp, seg).dp.toPx()
                    py = oy + lerpNoteFloat(p.tyDp * 0.45f, p.tyDp - 10f, seg).dp.toPx()
                    pScale = lerpNoteFloat(p.peakScale, 0.25f, seg)
                    pAlpha = if (localT < 0.75f) lerpNoteFloat(1f, 0.9f, (localT - 0.20f) / 0.55f)
                    else lerpNoteFloat(0.9f, 0f, (localT - 0.75f) / 0.25f)
                    pRot = lerpNoteFloat(p.rotDeg * 0.5f, p.rotDeg, eased)
                }

                val half = (p.sizeDp.dp.toPx()) / 2f
                withTransform({
                    translate(left = px, top = py)
                    rotate(degrees = pRot, pivot = Offset.Zero)
                    scale(scaleX = pScale, scaleY = pScale, pivot = Offset.Zero)
                    translate(left = -half, top = -half)
                }) {
                    if (p.type == BurstParticleType.HEART) {
                        drawGradientNoteHeart(
                            sizePx = p.sizeDp.dp.toPx(),
                            alpha = pAlpha,
                            withGloss = false
                        )
                    } else {
                        drawNoteSparkleShape(
                            sizePx = p.sizeDp.dp.toPx(),
                            color = p.color.copy(alpha = pAlpha)
                        )
                    }
                }
            }
        }

        // 3. Glossy gradient hero heart (0s .. 0.96s)
        if (t <= 0.96f) {
            val hp = (t / 0.96f).coerceIn(0f, 1f)
            val heroAlpha: Float
            val heroTxDp: Float
            val heroTyDp: Float
            val heroScale: Float
            val heroRot: Float

            when {
                hp < 0.18f -> {
                    val s = easeOutCubic(hp / 0.18f)
                    heroAlpha = s
                    heroTxDp = lerpNoteFloat(0f, burst.driftDp * 0.2f, s)
                    heroTyDp = lerpNoteFloat(6f, -10f, s)
                    heroScale = lerpNoteFloat(0.25f, 1.26f, s)
                    heroRot = lerpNoteFloat(burst.tiltStartDeg, burst.tiltPeakDeg, s)
                }
                hp < 0.34f -> {
                    val s = easeOutCubic((hp - 0.18f) / 0.16f)
                    heroAlpha = 1f
                    heroTxDp = lerpNoteFloat(burst.driftDp * 0.2f, burst.driftDp * 0.4f, s)
                    heroTyDp = lerpNoteFloat(-10f, -18f, s)
                    heroScale = lerpNoteFloat(1.26f, 0.95f, s)
                    heroRot = lerpNoteFloat(burst.tiltPeakDeg, burst.tiltMidDeg, s)
                }
                hp < 0.50f -> {
                    val s = easeOutCubic((hp - 0.34f) / 0.16f)
                    heroAlpha = 1f
                    heroTxDp = lerpNoteFloat(burst.driftDp * 0.4f, burst.driftDp * 0.6f, s)
                    heroTyDp = lerpNoteFloat(-18f, -26f, s)
                    heroScale = lerpNoteFloat(0.95f, 1.06f, s)
                    heroRot = lerpNoteFloat(burst.tiltMidDeg, burst.tiltEndDeg, s)
                }
                hp < 0.76f -> {
                    val s = easeOutCubic((hp - 0.50f) / 0.26f)
                    heroAlpha = lerpNoteFloat(1f, 0.92f, s)
                    heroTxDp = lerpNoteFloat(burst.driftDp * 0.6f, burst.driftDp * 0.85f, s)
                    heroTyDp = lerpNoteFloat(-26f, -48f, s)
                    heroScale = lerpNoteFloat(1.06f, 0.96f, s)
                    heroRot = burst.tiltEndDeg
                }
                else -> {
                    val s = easeOutCubic((hp - 0.76f) / 0.24f)
                    heroAlpha = lerpNoteFloat(0.92f, 0f, s)
                    heroTxDp = lerpNoteFloat(burst.driftDp * 0.85f, burst.driftDp, s)
                    heroTyDp = lerpNoteFloat(-48f, -68f, s)
                    heroScale = lerpNoteFloat(0.96f, 0.68f, s)
                    heroRot = burst.tiltEndDeg
                }
            }

            val heroSizePx = 42.dp.toPx()
            val heroTxPx = heroTxDp.dp.toPx()
            val heroTyPx = heroTyDp.dp.toPx()
            val halfHero = heroSizePx / 2f

            withTransform({
                translate(left = ox + heroTxPx, top = oy + heroTyPx)
                rotate(degrees = heroRot, pivot = Offset.Zero)
                scale(scaleX = heroScale, scaleY = heroScale, pivot = Offset.Zero)
                translate(left = -halfHero, top = -halfHero)
            }) {
                drawIntoCanvas { canvas ->
                    val shadowPath = buildAndroidNoteHeartPath(heroSizePx / 24f)
                    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.TRANSPARENT
                        setShadowLayer(
                            14.dp.toPx(),
                            0f,
                            6.dp.toPx(),
                            Color(0xFFFF2958).copy(alpha = 0.42f * heroAlpha).toArgb()
                        )
                    }
                    canvas.nativeCanvas.drawPath(shadowPath, shadowPaint)
                }
                drawGradientNoteHeart(
                    sizePx = heroSizePx,
                    alpha = heroAlpha,
                    withGloss = true
                )
            }
        }
    }
}

private fun DrawScope.drawGradientNoteHeart(
    sizePx: Float = size.minDimension,
    alpha: Float = 1f,
    withGloss: Boolean = false
) {
    val s = sizePx / 24f
    val heartPath = Path().apply {
        moveTo(12f * s, 21.35f * s)
        lineTo(10.55f * s, 20.03f * s)
        cubicTo(5.4f * s, 15.36f * s, 2f * s, 12.28f * s, 2f * s, 8.5f * s)
        cubicTo(2f * s, 5.42f * s, 4.42f * s, 3f * s, 7.5f * s, 3f * s)
        cubicTo(9.24f * s, 3f * s, 10.91f * s, 3.81f * s, 12f * s, 5.09f * s)
        cubicTo(13.09f * s, 3.81f * s, 14.76f * s, 3f * s, 16.5f * s, 3f * s)
        cubicTo(19.58f * s, 3f * s, 22f * s, 5.42f * s, 22f * s, 8.5f * s)
        cubicTo(22f * s, 12.28f * s, 18.6f * s, 15.36f * s, 13.45f * s, 20.04f * s)
        lineTo(12f * s, 21.35f * s)
        close()
    }

    drawPath(
        path = heartPath,
        brush = Brush.linearGradient(
            0.00f to HeartGradStart.copy(alpha = alpha),
            0.48f to HeartGradMid.copy(alpha = alpha),
            1.00f to HeartGradEnd.copy(alpha = alpha),
            start = Offset(sizePx * 0.12f, sizePx * 0.08f),
            end = Offset(sizePx * 0.88f, sizePx * 0.92f)
        )
    )

    if (withGloss) {
        val shinePath = Path().apply {
            moveTo(7.6f * s, 5.1f * s)
            cubicTo(5.8f * s, 5.1f * s, 4.4f * s, 6.5f * s, 4.4f * s, 8.3f * s)
            cubicTo(4.4f * s, 9.4f * s, 4.9f * s, 10.4f * s, 5.8f * s, 11.4f * s)
            cubicTo(6.1f * s, 11.7f * s, 6.6f * s, 11.6f * s, 6.7f * s, 11.2f * s)
            cubicTo(7.0f * s, 9.8f * s, 8.0f * s, 8.3f * s, 9.8f * s, 7.7f * s)
            cubicTo(10.2f * s, 7.6f * s, 10.3f * s, 7.0f * s, 10.0f * s, 6.7f * s)
            cubicTo(9.4f * s, 5.8f * s, 8.5f * s, 5.1f * s, 7.6f * s, 5.1f * s)
            close()
        }
        drawPath(
            path = shinePath,
            brush = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.72f * alpha),
                1f to Color.White.copy(alpha = 0f),
                start = Offset(sizePx * 0.20f, sizePx * 0.10f),
                end = Offset(sizePx * 0.65f, sizePx * 0.60f)
            )
        )
    }
}

private fun buildAndroidNoteHeartPath(scale: Float): android.graphics.Path {
    return android.graphics.Path().apply {
        moveTo(12f * scale, 21.35f * scale)
        lineTo(10.55f * scale, 20.03f * scale)
        cubicTo(5.4f * scale, 15.36f * scale, 2f * scale, 12.28f * scale, 2f * scale, 8.5f * scale)
        cubicTo(2f * scale, 5.42f * scale, 4.42f * scale, 3f * scale, 7.5f * scale, 3f * scale)
        cubicTo(9.24f * scale, 3f * scale, 10.91f * scale, 3.81f * scale, 12f * scale, 5.09f * scale)
        cubicTo(13.09f * scale, 3.81f * scale, 14.76f * scale, 3f * scale, 16.5f * scale, 3f * scale)
        cubicTo(19.58f * scale, 3f * scale, 22f * scale, 5.42f * scale, 22f * scale, 8.5f * scale)
        cubicTo(22f * scale, 12.28f * scale, 18.6f * scale, 15.36f * scale, 13.45f * scale, 20.04f * scale)
        lineTo(12f * scale, 21.35f * scale)
        close()
    }
}

private fun DrawScope.drawNoteSparkleShape(sizePx: Float, color: Color) {
    val s = sizePx / 24f
    val sparklePath = Path().apply {
        moveTo(12f * s, 1.5f * s)
        lineTo(14.4f * s, 9.6f * s)
        lineTo(22.5f * s, 12f * s)
        lineTo(14.4f * s, 14.4f * s)
        lineTo(12f * s, 22.5f * s)
        lineTo(9.6f * s, 14.4f * s)
        lineTo(1.5f * s, 12f * s)
        lineTo(9.6f * s, 9.6f * s)
        close()
    }
    drawPath(path = sparklePath, color = color)
}

@Suppress("DEPRECATION")
private fun triggerNoteHaptic(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator?.vibrate(12L)
            }
        }
    } catch (_: Exception) {
        // Ignore if vibrator service is unavailable
    }
}

private fun lerpNoteFloat(start: Float, end: Float, fraction: Float): Float {
    return start + (end - start) * fraction.coerceIn(0f, 1f)
}

private fun easeOutCubic(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    val inv = 1f - clamped
    return 1f - inv * inv * inv
}

private fun easeOutExpo(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return if (clamped >= 1f) 1f else 1f - 2.0.pow((-10.0 * clamped)).toFloat()
}

private fun easeInOutSine(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return (-(cos(PI * clamped) - 1.0) / 2.0).toFloat()
}
