package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import kotlin.math.roundToInt

/**
 * Coordinates registry tracking global root bounds for interactive tour targets.
 */
@Stable
class TourAnchorRegistry {
    val anchors = mutableStateMapOf<String, Rect>()

    fun register(id: String, bounds: Rect) {
        if (bounds.width > 0f && bounds.height > 0f) {
            anchors[id] = bounds
        }
    }

    fun get(id: String): Rect? = anchors[id]
}

val LocalTourAnchorRegistry = compositionLocalOf<TourAnchorRegistry?> { null }

/**
 * Registers this composable's global bounds with [TourAnchorRegistry] under [id].
 */
fun Modifier.tourAnchor(
    registry: TourAnchorRegistry?,
    id: String
): Modifier = if (registry == null) {
    this
} else {
    onGloballyPositioned { coordinates ->
        if (coordinates.isAttached) {
            registry.register(id, coordinates.boundsInRoot())
        }
    }
}

/**
 * Convenience overload resolving [LocalTourAnchorRegistry] automatically.
 */
fun Modifier.tourAnchor(id: String): Modifier = composed {
    val registry = LocalTourAnchorRegistry.current
    if (registry == null) {
        this
    } else {
        onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) {
                registry.register(id, coordinates.boundsInRoot())
            }
        }
    }
}

/**
 * Single step in the interactive overlay tour.
 */
data class OverlayTourStep(
    val id: String,
    val anchorId: String,
    val title: String,
    val purpose: String,
    val howToUse: String,
    val icon: ImageVector,
    val tabIndex: Int? = null,
    val spotlightCornerRadiusDp: Float = 18f,
    val spotlightPaddingDp: Float = 8f
)

/**
 * Pure geometry solver for positioning a pointing bubble above or below an anchored target.
 * Kept framework-light for deterministic unit testing.
 */
object TourBubblePlacementMath {
    data class BubblePlacement(
        val cardLeftPx: Float,
        val cardTopPx: Float,
        val pointsDown: Boolean,
        val arrowTipXInCardPx: Float
    )

    fun compute(
        targetLeft: Float,
        targetTop: Float,
        targetRight: Float,
        targetBottom: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        cardWidthPx: Float,
        cardHeightPx: Float,
        horizontalMarginPx: Float,
        topSafeMarginPx: Float,
        bottomSafeMarginPx: Float,
        gapFromTargetPx: Float,
        arrowMarginFromEdgePx: Float
    ): BubblePlacement {
        val targetCenterX = (targetLeft + targetRight) * 0.5f
        val maxLeft = (viewportWidthPx - horizontalMarginPx - cardWidthPx).coerceAtLeast(horizontalMarginPx)
        val cardLeft = (targetCenterX - cardWidthPx * 0.5f).coerceIn(horizontalMarginPx, maxLeft)

        val spaceAbove = targetTop - topSafeMarginPx - gapFromTargetPx
        val spaceBelow = (viewportHeightPx - bottomSafeMarginPx) - targetBottom - gapFromTargetPx
        val fitsAbove = spaceAbove >= cardHeightPx
        val fitsBelow = spaceBelow >= cardHeightPx

        val pointsDown = when {
            fitsAbove -> true
            fitsBelow -> false
            else -> spaceAbove >= spaceBelow
        }

        val rawTop = if (pointsDown) {
            targetTop - gapFromTargetPx - cardHeightPx
        } else {
            targetBottom + gapFromTargetPx
        }
        val maxTop = (viewportHeightPx - bottomSafeMarginPx - cardHeightPx).coerceAtLeast(topSafeMarginPx)
        val cardTop = rawTop.coerceIn(topSafeMarginPx, maxTop)

        val maxArrowX = (cardWidthPx - arrowMarginFromEdgePx).coerceAtLeast(arrowMarginFromEdgePx)
        val arrowTipXInCard = (targetCenterX - cardLeft).coerceIn(arrowMarginFromEdgePx, maxArrowX)

        return BubblePlacement(
            cardLeftPx = cardLeft,
            cardTopPx = cardTop,
            pointsDown = pointsDown,
            arrowTipXInCardPx = arrowTipXInCard
        )
    }
}

/**
 * Geometric bubble shape combining a rounded card with an integrated directional pointer beak.
 */
class PointingBubbleShape(
    private val cornerRadiusPx: Float,
    private val arrowWidthPx: Float,
    private val arrowHeightPx: Float,
    private val arrowCenterXPx: Float,
    private val pointsDown: Boolean
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val r = cornerRadiusPx.coerceAtMost(minOf(w, h) * 0.25f)
        val halfArrow = arrowWidthPx * 0.5f
        val minTipX = r + halfArrow + 4f
        val maxTipX = (w - r - halfArrow - 4f).coerceAtLeast(minTipX)
        val tipX = arrowCenterXPx.coerceIn(minTipX, maxTipX)

        val bodyTop = if (pointsDown) 0f else arrowHeightPx
        val bodyBottom = if (pointsDown) h - arrowHeightPx else h

        val path = Path().apply {
            if (pointsDown) {
                moveTo(r, bodyTop)
                lineTo(w - r, bodyTop)
                quadraticBezierTo(w, bodyTop, w, bodyTop + r)
                lineTo(w, bodyBottom - r)
                quadraticBezierTo(w, bodyBottom, w - r, bodyBottom)
                // Bottom edge with downward pointer beak
                lineTo(tipX + halfArrow, bodyBottom)
                lineTo(tipX + 2f, h - 1.5f)
                quadraticBezierTo(tipX, h, tipX - 2f, h - 1.5f)
                lineTo(tipX - halfArrow, bodyBottom)
                lineTo(r, bodyBottom)
                quadraticBezierTo(0f, bodyBottom, 0f, bodyBottom - r)
                lineTo(0f, bodyTop + r)
                quadraticBezierTo(0f, bodyTop, r, bodyTop)
            } else {
                // Top edge with upward pointer beak
                moveTo(r, bodyTop)
                lineTo(tipX - halfArrow, bodyTop)
                lineTo(tipX - 2f, 1.5f)
                quadraticBezierTo(tipX, 0f, tipX + 2f, 1.5f)
                lineTo(tipX + halfArrow, bodyTop)
                lineTo(w - r, bodyTop)
                quadraticBezierTo(w, bodyTop, w, bodyTop + r)
                lineTo(w, bodyBottom - r)
                quadraticBezierTo(w, bodyBottom, w - r, bodyBottom)
                lineTo(r, bodyBottom)
                quadraticBezierTo(0f, bodyBottom, 0f, bodyBottom - r)
                lineTo(0f, bodyTop + r)
                quadraticBezierTo(0f, bodyTop, r, bodyTop)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Full-screen interactive spotlight & pointing bubble tour overlay following Apple HIG + Stageshow choreography.
 */
@Composable
fun OverlayTourGuideHost(
    visible: Boolean,
    steps: List<OverlayTourStep>,
    currentStepIndex: Int,
    registry: TourAnchorRegistry,
    onStepChange: (Int) -> Unit,
    onDismiss: (completed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible || steps.isEmpty()) return

    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val colors = LocalOscellionColors.current
    val density = LocalDensity.current

    val rawAnchor = registry.get(step.anchorId)
    val paddingPx = with(density) { step.spotlightPaddingDp.dp.toPx() }
    val cornerRadiusPx = with(density) { step.spotlightCornerRadiusDp.dp.toPx() }

    val pulseTransition = rememberInfiniteTransition(label = "tour_spotlight_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val pointerBobPx by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = with(density) { 4.dp.toPx() },
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pointer_bob"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Consume background taps to protect underlying interactive controls during walkthrough
            }
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }

        val targetRect = remember(rawAnchor, viewportWidthPx, viewportHeightPx, paddingPx) {
            if (rawAnchor != null && rawAnchor.width > 0f && rawAnchor.height > 0f) {
                Rect(
                    left = (rawAnchor.left - paddingPx).coerceAtLeast(4f),
                    top = (rawAnchor.top - paddingPx).coerceAtLeast(4f),
                    right = (rawAnchor.right + paddingPx).coerceAtMost(viewportWidthPx - 4f),
                    bottom = (rawAnchor.bottom + paddingPx).coerceAtMost(viewportHeightPx - 4f)
                )
            } else {
                val fallbackSize = with(density) { 72.dp.toPx() }
                Rect(
                    left = (viewportWidthPx - fallbackSize) * 0.5f,
                    top = viewportHeightPx * 0.65f,
                    right = (viewportWidthPx + fallbackSize) * 0.5f,
                    bottom = viewportHeightPx * 0.65f + fallbackSize
                )
            }
        }

        val animatedRect by animateRectAsState(
            targetValue = targetRect,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "spotlight_rect"
        )

        // Dim scrim with crisp offscreen rounded cutout around the target
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.58f))

            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                blendMode = BlendMode.Clear
            )

            drawRoundRect(
                color = colors.primary.copy(alpha = pulseAlpha),
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        var measuredCardWidthPx by remember {
            mutableIntStateOf(with(density) { 324.dp.toPx() }.roundToInt())
        }
        var measuredCardHeightPx by remember {
            mutableIntStateOf(with(density) { 216.dp.toPx() }.roundToInt())
        }

        val arrowHeightDp = 11.dp
        val arrowWidthDp = 22.dp
        val placement = remember(
            animatedRect,
            viewportWidthPx,
            viewportHeightPx,
            measuredCardWidthPx,
            measuredCardHeightPx
        ) {
            TourBubblePlacementMath.compute(
                targetLeft = animatedRect.left,
                targetTop = animatedRect.top,
                targetRight = animatedRect.right,
                targetBottom = animatedRect.bottom,
                viewportWidthPx = viewportWidthPx,
                viewportHeightPx = viewportHeightPx,
                cardWidthPx = measuredCardWidthPx.toFloat(),
                cardHeightPx = measuredCardHeightPx.toFloat(),
                horizontalMarginPx = with(density) { 16.dp.toPx() },
                topSafeMarginPx = with(density) { 52.dp.toPx() },
                bottomSafeMarginPx = with(density) { 28.dp.toPx() },
                gapFromTargetPx = with(density) { 12.dp.toPx() },
                arrowMarginFromEdgePx = with(density) { 34.dp.toPx() }
            )
        }

        val smoothArrowX by animateFloatAsState(
            targetValue = placement.arrowTipXInCardPx,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "bubble_arrow_x"
        )

        val bobOffsetY = if (placement.pointsDown) -pointerBobPx else pointerBobPx
        val bubbleShape = PointingBubbleShape(
            cornerRadiusPx = with(density) { 20.dp.toPx() },
            arrowWidthPx = with(density) { arrowWidthDp.toPx() },
            arrowHeightPx = with(density) { arrowHeightDp.toPx() },
            arrowCenterXPx = smoothArrowX,
            pointsDown = placement.pointsDown
        )

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(240)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f),
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = placement.cardLeftPx.roundToInt(),
                        y = (placement.cardTopPx + bobOffsetY).roundToInt()
                    )
                }
                .onSizeChanged { size ->
                    if (size.width > 0 && size.height > 0) {
                        measuredCardWidthPx = size.width
                        measuredCardHeightPx = size.height
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 276.dp, max = 336.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = bubbleShape,
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.20f)
                    )
                    .clip(bubbleShape)
                    .background(colors.cardSurfaceElevated)
                    .border(0.75.dp, colors.cardBorderSubtle, bubbleShape)
                    .padding(
                        top = if (placement.pointsDown) 16.dp else 16.dp + arrowHeightDp,
                        bottom = if (placement.pointsDown) 16.dp + arrowHeightDp else 16.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header: Accent icon tile + step counter pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedContent(
                                targetState = step.title,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                label = "tour_title_swap"
                            ) { title ->
                                Text(
                                    text = title,
                                    color = colors.textMain,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        Text(
                            text = "${safeIndex + 1} / ${steps.size}",
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(colors.inputBg)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Concise Purpose & How-to-Use beats
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "tour_copy_swap"
                    ) { current ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TourBeatRow(
                                label = "Purpose",
                                body = current.purpose,
                                accentColor = colors.primary
                            )
                            TourBeatRow(
                                label = "How to use",
                                body = current.howToUse,
                                accentColor = colors.textMuted
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Progress dots + Navigation controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            steps.forEachIndexed { idx, _ ->
                                val isCurrent = idx == safeIndex
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isCurrent) 16.dp else 6.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "tour_dot_w"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) colors.primary
                                            else colors.textMuted.copy(alpha = 0.28f)
                                        )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (safeIndex == 0) {
                                Text(
                                    text = "Skip",
                                    color = colors.textMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onDismiss(false) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.inputBg)
                                        .clickable { onStepChange(safeIndex - 1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Lucide.ChevronLeft,
                                        contentDescription = "Previous step",
                                        tint = colors.textMain,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            val isLast = safeIndex >= steps.lastIndex
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primary)
                                    .clickable {
                                        if (isLast) onDismiss(true)
                                        else onStepChange(safeIndex + 1)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedContent(
                                    targetState = isLast,
                                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                                    label = "tour_cta_label"
                                ) { last ->
                                    Text(
                                        text = if (last) "Done" else "Next",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    imageVector = if (isLast) Lucide.Check else Lucide.ArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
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
private fun TourBeatRow(
    label: String,
    body: String,
    accentColor: Color
) {
    val colors = LocalOscellionColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.inputBg.copy(alpha = 0.72f))
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = accentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = body,
            color = colors.textMain,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}
