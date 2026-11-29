package com.chroma.studio.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.roundToInt

/**
 * Shared lifecycle observer so story auto-advance timers pause whenever the viewer leaves the foreground.
 */
@Composable
fun rememberStoryLifecycleResumed(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE -> isLifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isLifecycleResumed
}

/**
 * Shared timing configuration and pure helpers for story auto-advance timers.
 */
object StoryAutoAdvanceDefaults {
    const val DEFAULT_MEDIA_DURATION_MS = 5_000L
    const val BASE_TEXT_ONLY_DURATION_MS = 5_000L
    const val MIN_DURATION_MS = 5_000L
    const val MAX_DURATION_MS = 12_000L
    const val BASE_WORDS_INCLUDED = 8
    const val MS_PER_WORD = 220L
    const val INTERACTIVE_WIDGET_BONUS_MS = 2_000L
    const val MIN_ANIMATION_STEP_MS = 16
    const val COMPLETION_EPSILON = 0.999f
}

/**
 * Counts whitespace-delimited words in [text] for reading-time estimation.
 */
fun countStoryWords(text: String): Int {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
}

/**
 * Returns true if the story embeds interactive widgets (polls, quizzes, sliders, questions, links, or countdowns).
 */
fun hasInteractiveStoryWidgets(textFormatJson: String, hasInlinePoll: Boolean = false): Boolean {
    if (hasInlinePoll) return true
    if (textFormatJson.isBlank() || textFormatJson == "{}") return false
    if (!textFormatJson.contains("\"widgets\"", ignoreCase = true)) return false
    return textFormatJson.contains("\"poll\"", ignoreCase = true) ||
        textFormatJson.contains("\"quiz\"", ignoreCase = true) ||
        textFormatJson.contains("\"slider\"", ignoreCase = true) ||
        textFormatJson.contains("\"question\"", ignoreCase = true) ||
        textFormatJson.contains("\"link\"", ignoreCase = true) ||
        textFormatJson.contains("\"countdown\"", ignoreCase = true)
}

/**
 * Computes an adaptive auto-advance duration (5s–12s) based on story media, word count, and interactive widgets.
 */
fun computeStoryAutoAdvanceDurationMs(
    hasVisualMedia: Boolean,
    textContent: String,
    hasInteractiveWidgets: Boolean = false,
    explicitDurationMs: Long? = null
): Long {
    if (explicitDurationMs != null && explicitDurationMs > 0L) {
        return explicitDurationMs.coerceIn(
            StoryAutoAdvanceDefaults.MIN_DURATION_MS,
            StoryAutoAdvanceDefaults.MAX_DURATION_MS
        )
    }
    val wordCount = countStoryWords(textContent)
    val extraWords = (wordCount - StoryAutoAdvanceDefaults.BASE_WORDS_INCLUDED).coerceAtLeast(0)
    val readingExtensionMs = extraWords * StoryAutoAdvanceDefaults.MS_PER_WORD
    val widgetBonusMs = if (hasInteractiveWidgets) StoryAutoAdvanceDefaults.INTERACTIVE_WIDGET_BONUS_MS else 0L
    val baseMs = if (hasVisualMedia) {
        StoryAutoAdvanceDefaults.DEFAULT_MEDIA_DURATION_MS
    } else {
        StoryAutoAdvanceDefaults.BASE_TEXT_ONLY_DURATION_MS
    }
    return (baseMs + readingExtensionMs + widgetBonusMs).coerceIn(
        StoryAutoAdvanceDefaults.MIN_DURATION_MS,
        StoryAutoAdvanceDefaults.MAX_DURATION_MS
    )
}

/**
 * Advances normalized story progress in [0f, 1f] using real elapsed frame milliseconds without losing state on pause/resume.
 */
fun advanceStoryProgress(
    currentProgress: Float,
    deltaMs: Long,
    totalDurationMs: Long
): Float {
    val safeProgress = currentProgress.coerceIn(0f, 1f)
    if (deltaMs <= 0L || totalDurationMs <= 0L) return safeProgress
    val step = deltaMs.toFloat() / totalDurationMs.toFloat()
    return (safeProgress + step).coerceIn(0f, 1f)
}

/**
 * Computes the remaining animation duration in milliseconds from [currentProgress] in [0f, 1f].
 */
fun computeRemainingStoryDurationMs(
    currentProgress: Float,
    totalDurationMs: Long
): Int {
    val safeTotal = totalDurationMs.coerceAtLeast(1L)
    val remainingFraction = (1f - currentProgress.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    if (remainingFraction <= 0f || isStoryProgressComplete(currentProgress)) return 0
    return (safeTotal * remainingFraction)
        .roundToInt()
        .coerceAtLeast(StoryAutoAdvanceDefaults.MIN_ANIMATION_STEP_MS)
}

/**
 * Returns true once [progress] has reached the auto-advance completion threshold.
 */
fun isStoryProgressComplete(progress: Float): Boolean =
    progress >= StoryAutoAdvanceDefaults.COMPLETION_EPSILON

/**
 * Computes whether story auto-advance playback should pause right now.
 */
fun shouldPauseStoryAutoAdvance(
    isAutoSkipEnabled: Boolean,
    isManualPaused: Boolean,
    isMediaLoading: Boolean,
    isScrollInProgress: Boolean,
    hasBlockingOverlay: Boolean,
    isReplying: Boolean,
    isUploadingOrFailed: Boolean,
    isLifecycleResumed: Boolean
): Boolean = !isAutoSkipEnabled ||
    isManualPaused ||
    isMediaLoading ||
    isScrollInProgress ||
    hasBlockingOverlay ||
    isReplying ||
    isUploadingOrFailed ||
    !isLifecycleResumed

/**
 * Resolves the initial flattened page index to open inside the story viewer.
 *
 * When opening a friend's active 24h story ring without an explicit [initialStoryId],
 * automatically skips previously viewed slides (`currentUserId !in viewedBy`) and lands
 * on the first unseen slide (falling back to the group's first slide if all were viewed).
 */
fun findStartingStoryPageIndex(
    allFlatStories: List<FlatStoryItem>,
    targetGroupIndex: Int,
    initialStoryId: String?,
    currentUserId: String,
    isHighlightViewer: Boolean
): Int {
    if (allFlatStories.isEmpty()) return 0
    if (!initialStoryId.isNullOrBlank()) {
        val exactIdx = allFlatStories.indexOfFirst { it.story.id == initialStoryId }
        if (exactIdx >= 0) return exactIdx
    }
    val safeGroupIdx = targetGroupIndex.coerceAtLeast(0)
    val groupIndices = allFlatStories.indices.filter { allFlatStories[it].groupIndex == safeGroupIdx }
    if (groupIndices.isEmpty()) return 0

    if (!isHighlightViewer && currentUserId.isNotBlank()) {
        val firstItem = allFlatStories[groupIndices.first()]
        val isOwnGroup = firstItem.group.userId == currentUserId
        if (!isOwnGroup) {
            val firstUnseen = groupIndices.firstOrNull { idx ->
                val story = allFlatStories[idx].story
                currentUserId !in story.viewedBy
            }
            if (firstUnseen != null) return firstUnseen
        }
    }
    return groupIndices.first()
}

/**
 * Returns the first flattened page index belonging to the next creator story group after [currentGroupIndex],
 * or null if the current group is already the last group in the queue.
 */
fun findNextStoryGroupStartPage(
    allFlatStories: List<FlatStoryItem>,
    currentGroupIndex: Int
): Int? {
    val nextGroupIdx = currentGroupIndex + 1
    val idx = allFlatStories.indexOfFirst { it.groupIndex == nextGroupIdx }
    return if (idx >= 0) idx else null
}

/**
 * Returns the first flattened page index belonging to the previous creator story group before [currentGroupIndex],
 * or null if already on the first group.
 */
fun findPreviousStoryGroupStartPage(
    allFlatStories: List<FlatStoryItem>,
    currentGroupIndex: Int
): Int? {
    if (currentGroupIndex <= 0) return null
    val prevGroupIdx = currentGroupIndex - 1
    val idx = allFlatStories.indexOfFirst { it.groupIndex == prevGroupIdx }
    return if (idx >= 0) idx else null
}

/**
 * Pure frame geometry for the shared-origin zoom + circle-to-fullscreen morph when opening/closing stories
 * from a profile avatar.
 */
data class StoryMorphFrame(
    val scale: Float,
    val translationX: Float,
    val translationY: Float,
    val clipWidthPx: Float,
    val clipHeightPx: Float,
    val cornerRadiusPx: Float,
    val backdropAlpha: Float,
    val contentAlpha: Float,
    val avatarOverlayAlpha: Float
)

/**
 * Computes exact GPU transform & rounded-clip geometry interpolating between [originBounds] (t = 0)
 * and the full-bleed story container [containerWidth] x [containerHeight] (t = 1).
 */
fun computeStoryMorphFrame(
    morphFraction: Float,
    containerWidth: Float,
    containerHeight: Float,
    originBounds: androidx.compose.ui.geometry.Rect?,
    dragOffsetY: Float = 0f
): StoryMorphFrame {
    val w = containerWidth.coerceAtLeast(1f)
    val h = containerHeight.coerceAtLeast(1f)
    val t = morphFraction.coerceIn(0f, 1f)
    val safeDragY = dragOffsetY.coerceAtLeast(0f)
    val dragDismissProgress = (safeDragY / (h * 0.45f)).coerceIn(0f, 1f)

    if (originBounds == null || originBounds.width <= 0f || originBounds.height <= 0f) {
        val baseScale = (0.90f + 0.10f * t) * (1f - dragDismissProgress * 0.22f)
        val cornerPx = ((1f - t) * 48f + dragDismissProgress * 72f).coerceAtLeast(0f)
        val alpha = (t * (1f - dragDismissProgress * 0.65f)).coerceIn(0f, 1f)
        return StoryMorphFrame(
            scale = baseScale,
            translationX = 0f,
            translationY = safeDragY,
            clipWidthPx = w,
            clipHeightPx = h,
            cornerRadiusPx = cornerPx,
            backdropAlpha = alpha,
            contentAlpha = (0.15f + 0.85f * t).coerceIn(0f, 1f),
            avatarOverlayAlpha = 0f
        )
    }

    val originDiameter = minOf(originBounds.width, originBounds.height).coerceAtLeast(24f)
    val startScale = (originDiameter / w).coerceIn(0.05f, 1f)
    val morphScale = startScale + (1f - startScale) * t
    val dragScale = 1f - dragDismissProgress * 0.25f
    val finalScale = morphScale * dragScale

    val centerDeltaX = originBounds.center.x - (w * 0.5f)
    val centerDeltaY = originBounds.center.y - (h * 0.5f)
    val tx = centerDeltaX * (1f - t)
    val ty = centerDeltaY * (1f - t) + safeDragY * t

    // Interpolate unscaled clip box from W x W (perfect circle) to W x H (fullscreen)
    val clipHeight = w + (h - w) * t
    val baseCorner = (w * 0.5f) * (1f - t)
    val corner = maxOf(baseCorner, dragDismissProgress * 72f)

    val backdrop = (t * 1.15f).coerceIn(0f, 1f) * (1f - dragDismissProgress * 0.7f)
    val contentAlpha = ((t - 0.08f) / 0.36f).coerceIn(0f, 1f)
    val avatarOverlayAlpha = (1f - (t / 0.38f)).coerceIn(0f, 1f)

    return StoryMorphFrame(
        scale = finalScale,
        translationX = tx,
        translationY = ty,
        clipWidthPx = w,
        clipHeightPx = clipHeight,
        cornerRadiusPx = corner,
        backdropAlpha = backdrop.coerceIn(0f, 1f),
        contentAlpha = contentAlpha,
        avatarOverlayAlpha = avatarOverlayAlpha
    )
}
