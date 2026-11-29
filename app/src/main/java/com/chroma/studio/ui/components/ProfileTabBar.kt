package com.chroma.studio.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Canvas as NativeCanvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.math.tan

// =============================================================================
// Public Tab Model & Theme Design Tokens
// =============================================================================

/**
 * The five profile navigation tabs matching the exact icon set and order.
 */
enum class ProfileTab(val contentDescription: String) {
    ALL_POSTS("All Posts"),
    POSTS("Posts"),
    FLASH("Flash"),
    REMIXES("Remixes"),
    SAVED("Saved")
}

/**
 * Color & opacity tokens matching the Light White and Neutral Charcoal Dark surfaces.
 */
data class ProfileTabBarTokens(
    val pageBackground: Color,
    val railLine: Color,
    val iconInactive: Color,
    val arcDomeOpacity: Float,
    val arcBeamOpacity: Float,
    val arcFloorOpacity: Float,
    val useScreenBlend: Boolean,
    val toggleBackground: Color,
    val toggleBorder: Color,
    val toggleIcon: Color
) {
    companion object {
        val Light = ProfileTabBarTokens(
            pageBackground = Color(0xFFFFFFFF),
            railLine = Color(0xFF0F172A).copy(alpha = 0.08f),
            iconInactive = Color(0xFF94A3B8),
            arcDomeOpacity = 0.88f,
            arcBeamOpacity = 0.96f,
            arcFloorOpacity = 0.82f,
            useScreenBlend = false,
            toggleBackground = Color(0xFFF8FAFC),
            toggleBorder = Color(0xFF0F172A).copy(alpha = 0.09f),
            toggleIcon = Color(0xFF475569)
        )

        val Dark = ProfileTabBarTokens(
            pageBackground = Color(0xFF0B0C0F),
            railLine = Color(0xFFFFFFFF).copy(alpha = 0.09f),
            iconInactive = Color(0xFF64748B),
            arcDomeOpacity = 1.0f,
            arcBeamOpacity = 1.0f,
            arcFloorOpacity = 0.95f,
            useScreenBlend = true,
            toggleBackground = Color(0xFF171920),
            toggleBorder = Color(0xFFFFFFFF).copy(alpha = 0.10f),
            toggleIcon = Color(0xFFCBD5E1)
        )
    }
}

// =============================================================================
// Exact Motion Curves (1:1 Match to CSS Cubic-Bezier Timings)
// =============================================================================

private val SmoothDecelEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
private val ClayPopEasing = CubicBezierEasing(0.22f, 1.18f, 0.36f, 1.0f)
private val BreathEasing = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)

// =============================================================================
// Main Reusable Profile Tab Bar Composable
// =============================================================================

/**
 * Pixel-accurate Profile Tab Navigation Bar with:
 * - Transparent outer container & 1dp bottom hairline track
 * - Gliding glowing bottom underline pill with momentum elongation & top specular filament
 * - Volumetric parabolic arc light beam + dual caustic waves + breathing ambient dome
 * - True group-level SCREEN blending on dark surfaces & elliptical objectBoundingBox gradients
 * - Directional kinetic beam skew & compression during tab transitions
 * - Dual-state icons: outlined inactive -> airbrushed blue clay + tiny top-left/bottom-right
 *   glass corner borders + internal bottom-up arc light reflection & under-bounce glow
 * - Zero per-frame shader/paint allocations for locked 60â€“120Hz fluidity
 * - Responsive compact sizing for screens <= 420dp wide, TalkBack semantics & hardware key nav
 *
 * @param selectedIndex Currently active tab index (0..tabs.lastIndex).
 * @param onTabSelected Callback invoked when the user selects a tab.
 * @param modifier Modifier applied to the outer container.
 * @param isDarkTheme Switches between Light White and Neutral Charcoal Dark lighting tokens.
 * @param tabs Ordered list of tabs (defaults to the 5 profile tabs).
 * @param enableHaptics Triggers subtle tactile feedback when switching tabs.
 * @param tokens Custom visual tokens (defaults to Light/Dark presets matching [isDarkTheme]).
 */
@Composable
fun ProfileTabBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    tabs: List<ProfileTab> = ProfileTab.entries,
    enableHaptics: Boolean = true,
    tokens: ProfileTabBarTokens = if (isDarkTheme) ProfileTabBarTokens.Dark else ProfileTabBarTokens.Light
) {
    if (tabs.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val haptics = LocalHapticFeedback.current

    val selectTab: (Int) -> Unit = { targetIndex ->
        val clamped = ((targetIndex % tabs.size) + tabs.size) % tabs.size
        if (clamped != safeSelectedIndex) {
            if (enableHaptics) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onTabSelected(clamped)
        }
    }

    // Shared 4.4s breathing phase driving both the ambient arc dome and icon reflection pulse
    val infiniteTransition = rememberInfiniteTransition(label = "arc_breathing")
    val breathProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = BreathEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_progress"
    )

    // Smoothly transition theme-dependent opacities & colors
    val railColor by animateColorAsState(
        targetValue = tokens.railLine,
        animationSpec = tween(380, easing = SmoothDecelEasing),
        label = "rail_color"
    )
    val inactiveIconColor by animateColorAsState(
        targetValue = tokens.iconInactive,
        animationSpec = tween(350, easing = SmoothDecelEasing),
        label = "inactive_icon_color"
    )
    val arcDomeOpacity by animateFloatAsState(
        targetValue = tokens.arcDomeOpacity,
        animationSpec = tween(360, easing = SmoothDecelEasing),
        label = "arc_dome_opacity"
    )
    val arcBeamBaseOpacity by animateFloatAsState(
        targetValue = tokens.arcBeamOpacity,
        animationSpec = tween(360, easing = SmoothDecelEasing),
        label = "arc_beam_base_opacity"
    )
    val arcFloorOpacity by animateFloatAsState(
        targetValue = tokens.arcFloorOpacity,
        animationSpec = tween(360, easing = SmoothDecelEasing),
        label = "arc_floor_opacity"
    )

    // Track directional kinetic glide state (skew + beam sweep + underline elongation)
    var previousIndex by remember { mutableIntStateOf(safeSelectedIndex) }
    var glideDirection by remember { mutableIntStateOf(0) }
    var isGliding by remember { mutableStateOf(false) }

    LaunchedEffect(safeSelectedIndex) {
        if (safeSelectedIndex != previousIndex) {
            glideDirection = (safeSelectedIndex - previousIndex).sign
            previousIndex = safeSelectedIndex
            isGliding = true
            delay(230L)
            isGliding = false
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
    ) {
        val isCompact = maxWidth <= 420.dp
        val shellHeight: Dp = if (isCompact) 48.dp else 54.dp
        val tabBottomPadding: Dp = if (isCompact) 7.dp else 8.dp
        val iconSize: Dp = if (isCompact) 24.dp else 26.dp
        val rigWidth: Dp = 120.dp
        val beamWidth: Dp = if (isCompact) 104.dp else 116.dp
        val beamHeight: Dp = if (isCompact) 48.dp else 54.dp
        val domeWidth: Dp = if (isCompact) 76.dp else 86.dp
        val domeHeight: Dp = if (isCompact) 32.dp else 38.dp
        val underlineRestWidth: Dp = if (isCompact) 34.dp else 40.dp
        val underlineGlideWidth: Dp = if (isCompact) 46.dp else 54.dp

        val density = LocalDensity.current
        val shellWidthPx = with(density) { maxWidth.toPx() }
        val horizontalListPaddingPx = with(density) { 8.dp.toPx() }
        val rigWidthPx = with(density) { rigWidth.toPx() }

        // Compute exact pixel-centered X position for the gliding rig beneath the active tab
        val innerListWidthPx = (shellWidthPx - horizontalListPaddingPx * 2f).coerceAtLeast(1f)
        val tabWidthPx = innerListWidthPx / tabs.size
        val targetCenterX = horizontalListPaddingPx + (safeSelectedIndex + 0.5f) * tabWidthPx
        val targetRigOffsetX = targetCenterX - rigWidthPx / 2f

        val rigOffsetX = remember { Animatable(targetRigOffsetX) }
        var hasPositionedOnce by remember { mutableStateOf(false) }
        var lastAnimatedTab by remember { mutableIntStateOf(safeSelectedIndex) }

        LaunchedEffect(targetRigOffsetX, safeSelectedIndex) {
            if (!hasPositionedOnce) {
                rigOffsetX.snapTo(targetRigOffsetX)
                hasPositionedOnce = true
                lastAnimatedTab = safeSelectedIndex
            } else if (safeSelectedIndex != lastAnimatedTab) {
                lastAnimatedTab = safeSelectedIndex
                launch {
                    rigOffsetX.animateTo(
                        targetValue = targetRigOffsetX,
                        animationSpec = tween(durationMillis = 580, easing = SmoothDecelEasing)
                    )
                }
            } else {
                // Instant lock-in on orientation/viewport resize (matches resize handler)
                rigOffsetX.snapTo(targetRigOffsetX)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(shellHeight)
        ) {
            // 1. Hairline bottom track beneath the gliding underline
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(railColor)
            )

            // 2. Gliding Bottom Underline + Smooth Cinematic Arc Light Rig
            CinematicArcIndicatorRig(
                offsetXPx = rigOffsetX.value,
                rigWidth = rigWidth,
                rigHeight = shellHeight,
                beamWidth = beamWidth,
                beamHeight = beamHeight,
                domeWidth = domeWidth,
                domeHeight = domeHeight,
                underlineWidth = if (isGliding) underlineGlideWidth else underlineRestWidth,
                isGliding = isGliding,
                glideDirection = glideDirection,
                breathProgress = breathProgress,
                domeOpacity = arcDomeOpacity,
                beamBaseOpacity = arcBeamBaseOpacity,
                useScreenBlend = tokens.useScreenBlend
            )

            // 3. Five Equal-Width Interactive Tabs
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup()
                    .padding(horizontal = 8.dp)
            ) {
                tabs.forEachIndexed { index, tab ->
                    ProfileNavTabItem(
                        tab = tab,
                        isActive = index == safeSelectedIndex,
                        iconSize = iconSize,
                        bottomPadding = tabBottomPadding,
                        inactiveColor = inactiveIconColor,
                        floorBounceOpacity = arcFloorOpacity,
                        breathProgress = breathProgress,
                        onClick = { selectTab(index) },
                        onStepSelection = { delta -> selectTab(safeSelectedIndex + delta) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

// =============================================================================
// Gliding Underline + Cinematic Arc Light Rig
// =============================================================================

@Composable
private fun CinematicArcIndicatorRig(
    offsetXPx: Float,
    rigWidth: Dp,
    rigHeight: Dp,
    beamWidth: Dp,
    beamHeight: Dp,
    domeWidth: Dp,
    domeHeight: Dp,
    underlineWidth: Dp,
    isGliding: Boolean,
    glideDirection: Int,
    breathProgress: Float,
    domeOpacity: Float,
    beamBaseOpacity: Float,
    useScreenBlend: Boolean
) {
    // Directional beam skew (-7deg moving right, +7deg moving left, 0deg settled)
    val targetSkewDeg = if (isGliding) {
        when {
            glideDirection > 0 -> -7f
            glideDirection < 0 -> 7f
            else -> 0f
        }
    } else {
        0f
    }

    val animatedSkewDeg by animateFloatAsState(
        targetValue = targetSkewDeg,
        animationSpec = tween(durationMillis = 420, easing = SmoothDecelEasing),
        label = "beam_skew"
    )
    val beamScaleX by animateFloatAsState(
        targetValue = if (isGliding) 1.16f else 1.0f,
        animationSpec = tween(durationMillis = 420, easing = SmoothDecelEasing),
        label = "beam_scale_x"
    )
    val beamScaleY by animateFloatAsState(
        targetValue = if (isGliding) 0.84f else 1.0f,
        animationSpec = tween(durationMillis = 420, easing = SmoothDecelEasing),
        label = "beam_scale_y"
    )
    val beamOpacity by animateFloatAsState(
        targetValue = if (isGliding) beamBaseOpacity * 0.78f else beamBaseOpacity,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "beam_opacity"
    )
    val animatedUnderlineWidth by animateDpAsState(
        targetValue = underlineWidth,
        animationSpec = tween(durationMillis = 360, easing = SmoothDecelEasing),
        label = "underline_width"
    )

    // Breathing scale for the soft ambient dome: (0.98, 0.96) <-> (1.04, 1.05)
    val domeScaleX = 0.98f + (1.04f - 0.98f) * breathProgress
    val domeScaleY = 0.96f + (1.05f - 0.96f) * breathProgress

    // Pre-allocated native drawing primitives for zero-GC 120Hz animation frames
    val density = LocalDensity.current
    val rigCache = remember(density) { ArcRigPaintCache(density.density) }

    Box(
        modifier = Modifier
            .width(rigWidth)
            .height(rigHeight)
            .graphicsLayer {
                translationX = offsetXPx
                clip = false
            }
    ) {
        // Layer A: Secondary Soft Ambient Arc Dome Rising Smoothly from Underline
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(domeWidth)
                .height(domeHeight)
                .graphicsLayer {
                    scaleX = domeScaleX
                    scaleY = domeScaleY
                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                    alpha = domeOpacity
                    clip = false
                }
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                // Update cached half-ellipse dome clip & exact CSS (ellipse 60% 88% at 50% 100%)
                rigCache.updateDomeGeometry(size.width, size.height)
                native.drawPath(rigCache.domePath, rigCache.domePaint)
            }
        }

        // Layer B: Curved Volumetric SVG Arc Light Beam + Caustic Waves
        // Note: alpha is applied via saveLayer (not graphicsLayer) so PorterDuff.Mode.SCREEN
        // composites the entire volumetric beam group directly against the parent backdrop.
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-1).dp)
                .width(beamWidth)
                .height(beamHeight)
                .graphicsLayer { clip = false }
        ) {
            if (size.width <= 0f || size.height <= 0f || beamOpacity <= 0.005f) return@Canvas
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas

                // Generous padded offscreen layer bounds prevent clipping during blur + Â±7Â° skew
                rigCache.beamLayerBounds.set(
                    -size.width * 0.35f,
                    -size.height * 0.35f,
                    size.width * 1.35f,
                    size.height * 1.25f
                )
                rigCache.beamLayerPaint.alpha = (beamOpacity.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                rigCache.beamLayerPaint.xfermode = if (useScreenBlend) rigCache.screenXfermode else null

                val layerSaveCount = native.saveLayer(rigCache.beamLayerBounds, rigCache.beamLayerPaint)

                // Exact CSS transform-origin (50%, 100%) skewX + scale
                val pivotX = size.width * 0.5f
                val pivotY = size.height
                native.translate(pivotX, pivotY)
                val skewFactor = tan(Math.toRadians(animatedSkewDeg.toDouble())).toFloat()
                native.skew(skewFactor, 0f)
                native.scale(beamScaleX, beamScaleY)
                native.translate(-pivotX, -pivotY)

                // Map exact 138x88 SVG viewBox with preserveAspectRatio="none"
                native.scale(size.width / 138f, size.height / 88f)

                // 1. Wide Cinematic Parabolic Light Cone (exact objectBoundingBox elliptical fade)
                native.drawPath(ProfileTabVectorGeometry.arcWideCone, rigCache.wideConePaint)

                // 2. Focused Core Arc Dome Reaching Active Icon Underside
                native.drawPath(ProfileTabVectorGeometry.arcCoreCone, rigCache.coreConePaint)

                // 3. Upper Curved Caustic Light Wave (blurred, strokeWidth = 2.4, opacity = 0.90)
                native.drawPath(ProfileTabVectorGeometry.arcUpperWave, rigCache.upperWavePaint)

                // 4. Lower Curved Caustic Light Wave (crisp, strokeWidth = 1.6, opacity = 0.72)
                native.drawPath(ProfileTabVectorGeometry.arcLowerWave, rigCache.lowerWavePaint)

                native.restoreToCount(layerSaveCount)
            }
        }

        // Layer C: Glowing Bottom Underline Pill + Dual Box Glows + Specular Filament
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(animatedUnderlineWidth)
                .height(3.5.dp)
                .graphicsLayer { clip = false }
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                rigCache.updateUnderlineGeometry(size.width, size.height)

                // Shadow 1: 0 0 12px 1px rgba(37, 99, 235, 0.55)
                native.drawRoundRect(
                    rigCache.glow1Rect,
                    size.height,
                    size.height,
                    rigCache.glow1Paint
                )

                // Shadow 2: 0 -3px 16px 2px rgba(96, 165, 250, 0.48)
                native.drawRoundRect(
                    rigCache.glow2Rect,
                    size.height,
                    size.height,
                    rigCache.glow2Paint
                )

                // Main Glowing Underline Pill (999px top corners, 1dp bottom corners)
                native.drawPath(rigCache.pillPath, rigCache.pillPaint)

                // Top Specular Hot-Spot Filament (left 18% to right 18%, height 1.5dp)
                native.drawRoundRect(
                    rigCache.filamentRect,
                    rigCache.filamentHeightPx,
                    rigCache.filamentHeightPx,
                    rigCache.filamentPaint
                )
            }
        }
    }
}

/**
 * Reusable native Paint, Shader, Path, and RectF cache for [CinematicArcIndicatorRig].
 * Eliminates all per-frame heap allocations during 60â€“120Hz gliding and breathing animations.
 */
private class ArcRigPaintCache(private val density: Float) {
    private val dp: (Float) -> Float = { it * density }

    // Layer A (Ambient Dome)
    val domePath = Path()
    private val domeRect = RectF()
    private val domeMatrix = Matrix()
    private val domeUnitShader = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(
            argb(0x60A5FA, 0.48f),
            argb(0x2563EB, 0.22f),
            argb(0x2563EB, 0.05f),
            argb(0x2563EB, 0.0f)
        ),
        floatArrayOf(0f, 0.44f, 0.74f, 1f),
        Shader.TileMode.CLAMP
    )
    val domePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter(dp(6f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        shader = domeUnitShader
    }
    private var lastDomeW = -1f
    private var lastDomeH = -1f

    fun updateDomeGeometry(w: Float, h: Float) {
        if (w == lastDomeW && h == lastDomeH) return
        lastDomeW = w
        lastDomeH = h
        domeRect.set(0f, 0f, w, h * 2f)
        domePath.reset()
        domePath.addArc(domeRect, 180f, 180f)
        domePath.close()

        // Exact CSS: radial-gradient(ellipse 60% 88% at 50% 100%, ...)
        domeMatrix.setScale((w * 0.60f).coerceAtLeast(1f), (h * 0.88f).coerceAtLeast(1f))
        domeMatrix.postTranslate(w * 0.50f, h)
        domeUnitShader.setLocalMatrix(domeMatrix)
    }

    // Layer B (Volumetric Beam Group)
    val beamLayerBounds = RectF()
    val screenXfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
    val beamLayerPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val arcSoftBlur = BlurMaskFilter(4.2f * 1.45f, BlurMaskFilter.Blur.NORMAL)

    val wideConePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        maskFilter = arcSoftBlur
        shader = ellipticalObjectRadial(
            bounds = ProfileTabVectorGeometry.arcWideConeBounds,
            cx = 0.50f, cy = 1.00f, r = 0.82f,
            colors = intArrayOf(
                argb(0xDBEAFE, 0.82f),
                argb(0x60A5FA, 0.46f),
                argb(0x2563EB, 0.18f),
                argb(0x1D4ED8, 0.04f),
                argb(0x1D4ED8, 0.0f)
            ),
            stops = floatArrayOf(0f, 0.20f, 0.48f, 0.76f, 1f)
        )
    }

    val coreConePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        maskFilter = arcSoftBlur
        shader = ellipticalObjectRadial(
            bounds = ProfileTabVectorGeometry.arcCoreConeBounds,
            cx = 0.50f, cy = 1.00f, r = 0.60f,
            colors = intArrayOf(
                argb(0xF0F9FF, 0.92f),
                argb(0x93C5FD, 0.44f),
                argb(0x3B82F6, 0.10f),
                argb(0x3B82F6, 0.0f)
            ),
            stops = floatArrayOf(0f, 0.28f, 0.64f, 1f)
        )
    }

    private val waveColors = intArrayOf(
        argb(0x3B82F6, 0.0f),
        argb(0x60A5FA, 0.38f),
        argb(0xE0F2FE, 0.88f),
        argb(0x60A5FA, 0.38f),
        argb(0x3B82F6, 0.0f)
    )
    private val waveStops = floatArrayOf(0f, 0.24f, 0.50f, 0.76f, 1f)

    val upperWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        strokeCap = Paint.Cap.ROUND
        maskFilter = arcSoftBlur
        alpha = (255 * 0.90f).toInt()
        shader = LinearGradient(30f, 57f, 108f, 57f, waveColors, waveStops, Shader.TileMode.CLAMP)
    }

    val lowerWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        strokeCap = Paint.Cap.ROUND
        alpha = (255 * 0.72f).toInt()
        shader = LinearGradient(42f, 67f, 96f, 67f, waveColors, waveStops, Shader.TileMode.CLAMP)
    }

    // Layer C (Underline Pill + Dual Glows + Specular Filament)
    val glow1Rect = RectF()
    val glow2Rect = RectF()
    val pillPath = Path()
    val filamentRect = RectF()
    val filamentHeightPx = dp(1.5f)
    private val pillRect = RectF()
    private val pillRadii = FloatArray(8)
    private val pillMatrix = Matrix()
    private val filamentMatrix = Matrix()

    val glow1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = argb(0x2563EB, 0.55f)
        maskFilter = BlurMaskFilter(dp(10f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val glow2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = argb(0x60A5FA, 0.48f)
        maskFilter = BlurMaskFilter(dp(13f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }

    private val pillUnitShader = LinearGradient(
        0f, 0f, 1f, 0f,
        intArrayOf(
            argb(0x2563EB, 0.14f),
            argb(0x1D4ED8, 1f),
            argb(0x3B82F6, 1f),
            argb(0xDBEAFE, 1f),
            argb(0x3B82F6, 1f),
            argb(0x1D4ED8, 1f),
            argb(0x2563EB, 0.14f)
        ),
        floatArrayOf(0f, 0.14f, 0.34f, 0.50f, 0.66f, 0.86f, 1f),
        Shader.TileMode.CLAMP
    )
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = pillUnitShader }

    private val filamentUnitShader = LinearGradient(
        0f, 0f, 1f, 0f,
        intArrayOf(argb(0xF0F9FF, 0f), argb(0xF0F9FF, 1f), argb(0xF0F9FF, 0f)),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )
    val filamentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = filamentUnitShader }

    private var lastPillW = -1f
    private var lastPillH = -1f

    fun updateUnderlineGeometry(w: Float, h: Float) {
        if (w == lastPillW && h == lastPillH) return
        lastPillW = w
        lastPillH = h

        val bottomRadius = dp(1f)
        val glow1Spread = dp(1f)
        val glow2Spread = dp(2f)
        val glow2OffsetY = -dp(3f)

        glow1Rect.set(-glow1Spread, -glow1Spread, w + glow1Spread, h + glow1Spread)
        glow2Rect.set(-glow2Spread, glow2OffsetY - glow2Spread, w + glow2Spread, glow2OffsetY + h + glow2Spread)

        pillRadii[0] = h; pillRadii[1] = h
        pillRadii[2] = h; pillRadii[3] = h
        pillRadii[4] = bottomRadius; pillRadii[5] = bottomRadius
        pillRadii[6] = bottomRadius; pillRadii[7] = bottomRadius
        pillRect.set(0f, 0f, w, h)
        pillPath.reset()
        pillPath.addRoundRect(pillRect, pillRadii, Path.Direction.CW)

        pillMatrix.setScale(w.coerceAtLeast(1f), 1f)
        pillUnitShader.setLocalMatrix(pillMatrix)

        val filLeft = w * 0.18f
        val filRight = w * 0.82f
        filamentRect.set(filLeft, 0f, filRight, filamentHeightPx)
        filamentMatrix.setScale((filRight - filLeft).coerceAtLeast(1f), 1f)
        filamentMatrix.postTranslate(filLeft, 0f)
        filamentUnitShader.setLocalMatrix(filamentMatrix)
    }
}

// =============================================================================
// Individual Tab Button & Dual-State Icon Crossfade
// =============================================================================

@Composable
private fun ProfileNavTabItem(
    tab: ProfileTab,
    isActive: Boolean,
    iconSize: Dp,
    bottomPadding: Dp,
    inactiveColor: Color,
    floorBounceOpacity: Float,
    breathProgress: Float,
    onClick: () -> Unit,
    onStepSelection: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Tactile press compression (matches :active .icon-stage scale(0.92), 160ms)
    val stagePressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = tween(durationMillis = 160, easing = SmoothDecelEasing),
        label = "press_scale"
    )

    // Inactive Outlined Icon state transitions
    val outlineAlpha by animateFloatAsState(
        targetValue = if (isActive) 0f else 1f,
        animationSpec = tween(durationMillis = 320, easing = SmoothDecelEasing),
        label = "outline_alpha"
    )
    val outlineTranslateY by animateDpAsState(
        targetValue = if (isActive) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 420, easing = SmoothDecelEasing),
        label = "outline_ty"
    )
    val outlineScale by animateFloatAsState(
        targetValue = if (isActive) 0.84f else 1.0f,
        animationSpec = tween(durationMillis = 420, easing = SmoothDecelEasing),
        label = "outline_scale"
    )

    // Active Airbrushed Clay Icon state transitions (with subtle springy overshoot 1.18)
    val activeAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = SmoothDecelEasing),
        label = "active_alpha"
    )
    val activeTranslateY by animateDpAsState(
        targetValue = if (isActive) (-1.5).dp else 4.dp,
        animationSpec = tween(durationMillis = 560, easing = ClayPopEasing),
        label = "active_ty"
    )
    val activeScale by animateFloatAsState(
        targetValue = if (isActive) 1.06f else 0.82f,
        animationSpec = tween(durationMillis = 560, easing = ClayPopEasing),
        label = "active_scale"
    )

    // Internal icon arc-light reflection fade-in (100ms delay, 460ms) * 0.88..1.0 pulse
    val reflectionBaseAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(
            durationMillis = 460,
            delayMillis = if (isActive) 100 else 0,
            easing = SmoothDecelEasing
        ),
        label = "reflection_alpha"
    )
    val reflectionAlpha = reflectionBaseAlpha * (0.88f + 0.12f * breathProgress)

    // Localized luminous arc bounce hugging the active icon's underside
    val underBounceAlpha by animateFloatAsState(
        targetValue = if (isActive) floorBounceOpacity else 0f,
        animationSpec = tween(
            durationMillis = 440,
            delayMillis = if (isActive) 80 else 0,
            easing = SmoothDecelEasing
        ),
        label = "under_bounce_alpha"
    )
    val underBounceScale by animateFloatAsState(
        targetValue = if (isActive) 1.0f else 0.65f,
        animationSpec = tween(durationMillis = 520, easing = SmoothDecelEasing),
        label = "under_bounce_scale"
    )

    // Pre-allocated elliptical under-bounce shader & paint (zero per-frame allocations)
    val density = LocalDensity.current
    val bounceCache = remember(density) { UnderBouncePaintCache(density.density) }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .semantics {
                this.role = Role.Tab
                this.selected = isActive
                this.contentDescription = tab.contentDescription
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionRight -> {
                            onStepSelection(1)
                            true
                        }
                        Key.DirectionLeft -> {
                            onStepSelection(-1)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Zero hover/ripple chrome, identical to HTML
                onClick = onClick
            )
            .padding(bottom = bottomPadding)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = stagePressScale
                    scaleY = stagePressScale
                    clip = false
                }
        ) {
            // 1. Soft localized elliptical underside bounce glow
            if (underBounceAlpha > 0.005f) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 4.dp)
                        .width(32.dp)
                        .height(10.dp)
                        .graphicsLayer {
                            alpha = underBounceAlpha
                            scaleX = underBounceScale
                            scaleY = underBounceScale
                            clip = false
                        }
                ) {
                    if (size.width <= 0f || size.height <= 0f) return@Canvas
                    drawIntoCanvas { canvas ->
                        bounceCache.update(size.width, size.height)
                        canvas.nativeCanvas.drawOval(bounceCache.ovalRect, bounceCache.paint)
                    }
                }
            }

            // 2. Inactive Outlined Icon Layer
            if (outlineAlpha > 0.005f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = outlineAlpha
                            translationY = outlineTranslateY.toPx()
                            scaleX = outlineScale
                            scaleY = outlineScale
                        }
                ) {
                    if (size.width <= 0f || size.height <= 0f) return@Canvas
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        native.save()
                        native.scale(size.width / 24f, size.height / 24f)
                        ProfileTabIconRenderer.drawOutlineIcon(
                            canvas = native,
                            tab = tab,
                            strokeColorArgb = inactiveColor.toArgb()
                        )
                        native.restore()
                    }
                }
            }

            // 3. Active Airbrushed Blue Clay + Tiny Corner Glass + Arc Reflection Layer
            if (activeAlpha > 0.005f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = activeAlpha
                            translationY = activeTranslateY.toPx()
                            scaleX = activeScale
                            scaleY = activeScale
                        }
                ) {
                    if (size.width <= 0f || size.height <= 0f) return@Canvas
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        native.save()
                        native.scale(size.width / 24f, size.height / 24f)
                        ProfileTabIconRenderer.drawActiveClayIcon(
                            canvas = native,
                            tab = tab,
                            reflectionAlpha = reflectionAlpha
                        )
                        native.restore()
                    }
                }
            }
        }
    }
}

/**
 * Reusable elliptical radial glow cache for the localized icon under-bounce.
 */
private class UnderBouncePaintCache(density: Float) {
    val ovalRect = RectF()
    private val matrix = Matrix()
    private val unitShader = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(
            argb(0x93C5FD, 0.82f),
            argb(0x3B82F6, 0.34f),
            argb(0x2563EB, 0.0f)
        ),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter((4f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        shader = unitShader
    }
    private var lastW = -1f
    private var lastH = -1f

    fun update(w: Float, h: Float) {
        if (w == lastW && h == lastH) return
        lastW = w
        lastH = h
        ovalRect.set(0f, 0f, w, h)
        // True elliptical CSS radial-gradient(ellipse at 50% 50%, ...)
        matrix.setScale((w * 0.55f).coerceAtLeast(1f), (h * 0.55f).coerceAtLeast(1f))
        matrix.postTranslate(w * 0.5f, h * 0.5f)
        unitShader.setLocalMatrix(matrix)
    }
}

// =============================================================================
// Exact 24x24 & 138x88 Vector Geometry Cache (Zero Per-Frame Path Allocations)
// =============================================================================

private object ProfileTabVectorGeometry {

    // Full 24x24 canvas bounding box
    val fullBox24 = RectF(0f, 0f, 24f, 24f)

    // --- Cinematic Arc Light Beam Paths (138x88 viewBox) ---
    val arcWideCone: Path = Path().apply {
        moveTo(40f, 88f)
        cubicTo(40f, 58f, 20f, 32f, 12f, 8f)
        lineTo(126f, 8f)
        cubicTo(118f, 32f, 98f, 58f, 98f, 88f)
        close()
    }
    val arcWideConeBounds: RectF = boundsOf(arcWideCone)

    val arcCoreCone: Path = Path().apply {
        moveTo(46f, 88f)
        cubicTo(48f, 60f, 36f, 38f, 28f, 18f)
        lineTo(110f, 18f)
        cubicTo(102f, 38f, 90f, 60f, 92f, 88f)
        close()
    }
    val arcCoreConeBounds: RectF = boundsOf(arcCoreCone)

    val arcUpperWave: Path = Path().apply {
        moveTo(30f, 78f)
        quadTo(69f, 36f, 108f, 78f)
    }

    val arcLowerWave: Path = Path().apply {
        moveTo(42f, 82f)
        quadTo(69f, 52f, 96f, 82f)
    }

    // --- 1. ALL POSTS (4 Rounded 8.1x8.1 Tiles, rx = 2.35) ---
    val gridRectTL = RectF(2.6f, 2.6f, 10.7f, 10.7f)
    val gridRectTR = RectF(13.3f, 2.6f, 21.4f, 10.7f)
    val gridRectBL = RectF(2.6f, 13.3f, 10.7f, 21.4f)
    val gridRectBR = RectF(13.3f, 13.3f, 21.4f, 21.4f)

    val gridGlassTL = RectF(3.0f, 3.0f, 10.3f, 10.3f)
    val gridGlassTR = RectF(13.7f, 3.0f, 21.0f, 10.3f)
    val gridGlassBL = RectF(3.0f, 13.7f, 10.3f, 21.0f)
    val gridGlassBR = RectF(13.7f, 13.7f, 21.0f, 21.0f)

    val gridArcRimBL = RectF(2.9f, 13.6f, 10.4f, 21.1f)
    val gridArcRimBR = RectF(13.6f, 13.6f, 21.1f, 21.1f)

    val gridClipTL = roundedRectPath(gridRectTL, 2.35f)
    val gridClipTR = roundedRectPath(gridRectTR, 2.35f)
    val gridClipBL = roundedRectPath(gridRectBL, 2.35f)
    val gridClipBR = roundedRectPath(gridRectBR, 2.35f)

    // --- 2. POSTS (18.8x18.8 Frame + Sun + Mountain) ---
    val postsFrameRect = RectF(2.6f, 2.6f, 21.4f, 21.4f)
    val postsGlassRect = RectF(3.1f, 3.1f, 20.9f, 20.9f)
    val postsArcRimRect = RectF(2.95f, 2.95f, 21.05f, 21.05f)
    val postsClip = roundedRectPath(postsFrameRect, 3.8f)

    val postsSunBounds = RectF(6.55f, 6.55f, 10.65f, 10.65f)
    val postsSunClip = Path().apply { addCircle(8.6f, 8.6f, 2.05f, Path.Direction.CW) }

    val postsMountainOutline: Path = Path().apply {
        moveTo(21.4f, 15.2f)
        lineTo(18.1f, 11.9f)
        arcToSvg(18.1f, 11.9f, 2.4f, 2.4f, largeArc = false, sweep = false, x2 = 14.7f, y2 = 11.9f)
        lineTo(6.2f, 21.4f)
    }

    val postsMountainClosed: Path = Path(postsMountainOutline).apply {
        lineTo(21.4f, 21.4f)
        close()
    }
    val postsMountainBounds: RectF = boundsOf(postsMountainClosed)

    val postsMountainSlope: Path = Path().apply {
        moveTo(16.2f, 11.4f)
        lineTo(21.4f, 15.2f)
        lineTo(21.4f, 21.4f)
        lineTo(14.2f, 21.4f)
        close()
    }
    val postsMountainSlopeBounds: RectF = boundsOf(postsMountainSlope)

    // --- 3. FLASH (Rounded 6-Vertex Lightning Bolt) ---
    val flashPath: Path = Path().apply {
        moveTo(4.8f, 14.7f)
        quadTo(3.2f, 14.7f, 4.25f, 13.49f)
        lineTo(13.32f, 3.06f)
        quadTo(14.5f, 1.7f, 14.2f, 3.47f)
        lineTo(13.41f, 8.07f)
        quadTo(13.2f, 9.3f, 14.45f, 9.3f)
        lineTo(19.2f, 9.3f)
        quadTo(20.8f, 9.3f, 19.75f, 10.51f)
        lineTo(10.68f, 20.94f)
        quadTo(9.5f, 22.3f, 9.8f, 20.53f)
        lineTo(10.59f, 15.93f)
        quadTo(10.8f, 14.7f, 9.55f, 14.7f)
        close()
    }
    val flashBounds: RectF = boundsOf(flashPath)

    // --- 4. REMIXES (Sculpted Heart + Handshake Clasp) ---
    val remixesHeartPath: Path = Path().apply {
        moveTo(18.8f, 14.1f)
        rCubicTo(1.46f, -1.43f, 2.9f, -3.15f, 2.9f, -5.4f) // -> (21.7, 8.7)
        arcToSvg(21.7f, 8.7f, 5.35f, 5.35f, largeArc = false, sweep = false, x2 = 16.35f, y2 = 3.35f)
        rCubicTo(-1.72f, 0f, -2.92f, 0.48f, -4.35f, 1.95f)  // -> (12.0, 5.3)
        rCubicTo(-1.43f, -1.47f, -2.63f, -1.95f, -4.35f, -1.95f) // -> (7.65, 3.35)
        arcToSvg(7.65f, 3.35f, 5.35f, 5.35f, largeArc = false, sweep = false, x2 = 2.3f, y2 = 8.7f)
        rCubicTo(0f, 2.25f, 1.44f, 3.97f, 2.9f, 5.4f)       // -> (5.2, 14.1)
        rLineTo(5.85f, 5.85f)                               // -> (11.05, 19.95)
        arcToSvg(11.05f, 19.95f, 1.35f, 1.35f, largeArc = false, sweep = false, x2 = 12.95f, y2 = 19.95f)
        rLineTo(5.85f, -5.85f)
        close()
    }
    val remixesHeartBounds: RectF = boundsOf(remixesHeartPath)

    val remixesHeartCleft: Path = Path().apply {
        moveTo(12f, 5.3f)
        cubicTo(10.4f, 7.3f, 10.6f, 9.8f, 12.6f, 11.4f)
        lineTo(16f, 5.2f)
        close()
    }
    val remixesHeartCleftBounds: RectF = boundsOf(remixesHeartCleft)

    val remixesHandshakeMain: Path = Path().apply {
        moveTo(12f, 5.3f)
        lineTo(9.1f, 8.2f)
        arcToSvg(9.1f, 8.2f, 2.1f, 2.1f, largeArc = false, sweep = false, x2 = 9.1f, y2 = 11.18f)
        rCubicTo(0.8f, 0.8f, 2.08f, 0.82f, 2.92f, 0.06f) // -> (12.02, 11.24)
        rLineTo(2.02f, -1.85f)                           // -> (14.04, 9.39)
        arcToSvg(14.04f, 9.39f, 2.75f, 2.75f, largeArc = false, sweep = true, x2 = 17.74f, y2 = 9.39f)
        rLineTo(2.85f, 2.56f)                            // -> (20.59, 11.95)
    }
    val remixesHandshakeBounds: RectF = boundsOf(remixesHandshakeMain)

    val remixesFinger1: Path = Path().apply {
        moveTo(17.8f, 14.9f)
        rLineTo(-1.95f, -1.95f)
    }

    val remixesFinger2: Path = Path().apply {
        moveTo(14.9f, 17.8f)
        rLineTo(-1.95f, -1.95f)
    }

    // --- 5. SAVED (Rounded Bookmark Ribbon) ---
    val savedPath: Path = Path().apply {
        moveTo(4.5f, 5.8f)
        arcToSvg(4.5f, 5.8f, 3.2f, 3.2f, largeArc = false, sweep = true, x2 = 7.7f, y2 = 2.6f)
        lineTo(16.3f, 2.6f)
        arcToSvg(16.3f, 2.6f, 3.2f, 3.2f, largeArc = false, sweep = true, x2 = 19.5f, y2 = 5.8f)
        lineTo(19.5f, 19.6f)
        quadTo(19.5f, 21.4f, 17.9f, 20.45f)
        lineTo(13.25f, 17.7f)
        quadTo(12f, 16.95f, 10.75f, 17.7f)
        lineTo(6.1f, 20.45f)
        quadTo(4.5f, 21.4f, 4.5f, 19.6f)
        close()
    }
    val savedBounds: RectF = boundsOf(savedPath)
    val savedCrownRect = RectF(4f, 2.2f, 20f, 7.7f)
    val savedOverlapRect = RectF(4f, 7.5f, 20f, 9.7f)

    // --- Theme Toggle Icons (Moon & Sun, 24x24) ---
    val moonPath: Path = Path().apply {
        moveTo(12f, 3f)
        arcToSvg(12f, 3f, 6f, 6f, largeArc = false, sweep = false, x2 = 21f, y2 = 12f)
        arcToSvg(21f, 12f, 9f, 9f, largeArc = true, sweep = true, x2 = 12f, y2 = 3f)
        close()
    }

    private fun roundedRectPath(rect: RectF, radius: Float): Path = Path().apply {
        addRoundRect(rect, radius, radius, Path.Direction.CW)
    }

    private fun boundsOf(path: Path): RectF = RectF().also { path.computeBounds(it, true) }
}

// =============================================================================
// Pixel-Accurate Airbrushed Clay + Tiny Corner Glass + Arc Reflection Renderer
// =============================================================================

/**
 * Stateless-looking, zero-allocation native renderer for all 5 profile icons.
 * Every 24x24 SVG gradient is precomputed once with exact `objectBoundingBox` elliptical
 * transforms and drawn via reusable Paints for locked 60â€“120Hz animation performance.
 */
private object ProfileTabIconRenderer {

    // Precomputed BlurMaskFilters in 24x24 SVG coordinate units
    private val clayAirbrushBlur = BlurMaskFilter(1.15f * 1.45f, BlurMaskFilter.Blur.NORMAL)
    private val claySoftBlur = BlurMaskFilter(0.60f * 1.45f, BlurMaskFilter.Blur.NORMAL)
    private val tinyGlassBlur = BlurMaskFilter(0.28f * 1.35f, BlurMaskFilter.Blur.NORMAL)

    // Reusable Paints (UI thread only â€” zero per-frame object allocation)
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.85f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val solidStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val shaderStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // --- Precomputed Shared 24x24 Shaders ---
    private val velvetPuffFull = clayVelvetPuff(ProfileTabVectorGeometry.fullBox24)
    private val ambientRimFull = clayAmbientRim(ProfileTabVectorGeometry.fullBox24)
    private val arcBounceFull = arcClayBounce(ProfileTabVectorGeometry.fullBox24)

    // --- Precomputed 1. All Posts Shaders ---
    private val gridBaseTL = clayAirbrushMain(ProfileTabVectorGeometry.gridRectTL)
    private val gridBaseTR = clayAirbrushPastel(ProfileTabVectorGeometry.gridRectTR)
    private val gridBaseBL = clayAirbrushPastel(ProfileTabVectorGeometry.gridRectBL)
    private val gridBaseBR = clayAirbrushRich(ProfileTabVectorGeometry.gridRectBR)

    private val gridPuffTL = clayVelvetPuff(RectF(0f, -0.2f, 9.6f, 9.4f))
    private val gridPuffTR = clayVelvetPuff(RectF(10.7f, -0.2f, 20.3f, 9.4f))
    private val gridPuffBL = clayVelvetPuff(RectF(0f, 10.5f, 9.6f, 20.1f))
    private val gridPuffBR = clayVelvetPuff(RectF(10.7f, 10.5f, 20.3f, 20.1f))

    private val gridRimTL = clayAmbientRim(ProfileTabVectorGeometry.gridRectTL)
    private val gridRimBR = clayAmbientRim(ProfileTabVectorGeometry.gridRectBR)

    private val gridGlassGlowTL = tinyGlassCornersGlow(ProfileTabVectorGeometry.gridGlassTL)
    private val gridGlassTL = tinyGlassCorners(ProfileTabVectorGeometry.gridGlassTL)
    private val gridGlassGlowTR = tinyGlassCornersGlow(ProfileTabVectorGeometry.gridGlassTR)
    private val gridGlassTR = tinyGlassCorners(ProfileTabVectorGeometry.gridGlassTR)
    private val gridGlassGlowBL = tinyGlassCornersGlow(ProfileTabVectorGeometry.gridGlassBL)
    private val gridGlassBL = tinyGlassCorners(ProfileTabVectorGeometry.gridGlassBL)
    private val gridGlassGlowBR = tinyGlassCornersGlow(ProfileTabVectorGeometry.gridGlassBR)
    private val gridGlassBR = tinyGlassCorners(ProfileTabVectorGeometry.gridGlassBR)

    private val gridArcRimBL = arcClayRim(ProfileTabVectorGeometry.gridArcRimBL)
    private val gridArcRimBR = arcClayRim(ProfileTabVectorGeometry.gridArcRimBR)

    // --- Precomputed 2. Posts Shaders ---
    private val postsSkyRich = clayAirbrushRich(ProfileTabVectorGeometry.postsFrameRect)
    private val postsSkyPuff = clayVelvetPuff(ProfileTabVectorGeometry.postsFrameRect)
    private val postsMountainPastel = clayAirbrushPastel(ProfileTabVectorGeometry.postsMountainBounds)
    private val postsMountainSlopeMain = clayAirbrushMain(ProfileTabVectorGeometry.postsMountainSlopeBounds)
    private val postsSunPastel = clayAirbrushPastel(ProfileTabVectorGeometry.postsSunBounds)
    private val postsGlassGlow = tinyGlassCornersGlow(ProfileTabVectorGeometry.postsGlassRect)
    private val postsGlass = tinyGlassCorners(ProfileTabVectorGeometry.postsGlassRect)
    private val postsArcRim = arcClayRim(ProfileTabVectorGeometry.postsArcRimRect)

    // --- Precomputed 3. Flash Shaders ---
    private val flashMain = clayAirbrushMain(ProfileTabVectorGeometry.flashBounds)
    private val flashGlassGlow = tinyGlassCornersGlow(ProfileTabVectorGeometry.flashBounds)
    private val flashGlass = tinyGlassCorners(ProfileTabVectorGeometry.flashBounds)
    private val flashArcRim = arcClayRim(ProfileTabVectorGeometry.flashBounds)

    // --- Precomputed 4. Remixes Shaders ---
    private val remixesHeartMain = clayAirbrushMain(ProfileTabVectorGeometry.remixesHeartBounds)
    private val remixesLobeLeft = clayLobeLeft(ProfileTabVectorGeometry.fullBox24)
    private val remixesLobeRight = clayLobeRight(ProfileTabVectorGeometry.fullBox24)
    private val remixesCleft = clayHeartCleft(ProfileTabVectorGeometry.remixesHeartCleftBounds)
    private val remixesGlassGlow = tinyGlassCornersGlow(ProfileTabVectorGeometry.remixesHeartBounds)
    private val remixesGlass = tinyGlassCorners(ProfileTabVectorGeometry.remixesHeartBounds)
    private val remixesHandshake = handshakeClay(ProfileTabVectorGeometry.remixesHandshakeBounds)
    private val remixesArcRim = arcClayRim(ProfileTabVectorGeometry.remixesHeartBounds)

    // --- Precomputed 5. Saved Shaders ---
    private val savedMain = clayAirbrushMain(ProfileTabVectorGeometry.savedBounds)
    private val savedOverlap = clayOverlapShade(ProfileTabVectorGeometry.savedOverlapRect)
    private val savedCrown = clayAirbrushPastel(ProfileTabVectorGeometry.savedCrownRect)
    private val savedGlassGlow = tinyGlassCornersGlow(ProfileTabVectorGeometry.savedBounds)
    private val savedGlass = tinyGlassCorners(ProfileTabVectorGeometry.savedBounds)
    private val savedArcRim = arcClayRim(ProfileTabVectorGeometry.savedBounds)

    /**
     * Draws the crisp inactive outlined icon (strokeWidth = 1.85, round caps & joins).
     */
    fun drawOutlineIcon(
        canvas: NativeCanvas,
        tab: ProfileTab,
        strokeColorArgb: Int
    ) {
        outlinePaint.color = strokeColorArgb

        when (tab) {
            ProfileTab.ALL_POSTS -> {
                canvas.drawRoundRect(ProfileTabVectorGeometry.gridRectTL, 2.35f, 2.35f, outlinePaint)
                canvas.drawRoundRect(ProfileTabVectorGeometry.gridRectTR, 2.35f, 2.35f, outlinePaint)
                canvas.drawRoundRect(ProfileTabVectorGeometry.gridRectBL, 2.35f, 2.35f, outlinePaint)
                canvas.drawRoundRect(ProfileTabVectorGeometry.gridRectBR, 2.35f, 2.35f, outlinePaint)
            }

            ProfileTab.POSTS -> {
                canvas.drawRoundRect(ProfileTabVectorGeometry.postsFrameRect, 3.8f, 3.8f, outlinePaint)
                canvas.drawCircle(8.6f, 8.6f, 2.05f, outlinePaint)
                canvas.drawPath(ProfileTabVectorGeometry.postsMountainOutline, outlinePaint)
            }

            ProfileTab.FLASH -> {
                canvas.drawPath(ProfileTabVectorGeometry.flashPath, outlinePaint)
            }

            ProfileTab.REMIXES -> {
                canvas.drawPath(ProfileTabVectorGeometry.remixesHeartPath, outlinePaint)
                canvas.drawPath(ProfileTabVectorGeometry.remixesHandshakeMain, outlinePaint)
                canvas.drawPath(ProfileTabVectorGeometry.remixesFinger1, outlinePaint)
                canvas.drawPath(ProfileTabVectorGeometry.remixesFinger2, outlinePaint)
            }

            ProfileTab.SAVED -> {
                canvas.drawPath(ProfileTabVectorGeometry.savedPath, outlinePaint)
            }
        }
    }

    /**
     * Draws the active airbrushed blue clay icon with:
     * - Smooth airbrushed radial gradients + velvet puffs + ambient rims
     * - Clipped internal clay depth & highlight shading
     * - Tiny glass borders exclusively on top-left and bottom-right corners
     * - Clipped bottom-up arc light reflection scaled by [reflectionAlpha]
     */
    fun drawActiveClayIcon(
        canvas: NativeCanvas,
        tab: ProfileTab,
        reflectionAlpha: Float
    ) {
        when (tab) {
            ProfileTab.ALL_POSTS -> drawAllPostsClay(canvas, reflectionAlpha)
            ProfileTab.POSTS -> drawPostsClay(canvas, reflectionAlpha)
            ProfileTab.FLASH -> drawFlashClay(canvas, reflectionAlpha)
            ProfileTab.REMIXES -> drawRemixesClay(canvas, reflectionAlpha)
            ProfileTab.SAVED -> drawSavedClay(canvas, reflectionAlpha)
        }
    }

    // -------------------------------------------------------------------------
    // 1. ALL POSTS CLAY
    // -------------------------------------------------------------------------
    private fun drawAllPostsClay(canvas: NativeCanvas, reflectionAlpha: Float) {
        drawGridClayTile(
            canvas = canvas,
            clipPath = ProfileTabVectorGeometry.gridClipTL,
            tileRect = ProfileTabVectorGeometry.gridRectTL,
            glassRect = ProfileTabVectorGeometry.gridGlassTL,
            arcRimRect = null,
            puffCx = 4.8f, puffCy = 4.6f, puffAlpha = 1f,
            baseShader = gridBaseTL,
            puffShader = gridPuffTL,
            ambientRimShader = gridRimTL,
            glassGlowShader = gridGlassGlowTL,
            glassShader = gridGlassTL,
            arcRimShader = null,
            depthColor = 0x1D4ED8, depthWidth = 2.1f, depthAlpha = 0.38f,
            lightColor = 0xF0F9FF, lightWidth = 1.4f, lightAlpha = 0.65f,
            reflectionBounceAlpha = 0.28f * reflectionAlpha,
            reflectionRimAlpha = 0f
        )

        drawGridClayTile(
            canvas = canvas,
            clipPath = ProfileTabVectorGeometry.gridClipTR,
            tileRect = ProfileTabVectorGeometry.gridRectTR,
            glassRect = ProfileTabVectorGeometry.gridGlassTR,
            arcRimRect = null,
            puffCx = 15.5f, puffCy = 4.6f, puffAlpha = 1f,
            baseShader = gridBaseTR,
            puffShader = gridPuffTR,
            ambientRimShader = null,
            glassGlowShader = gridGlassGlowTR,
            glassShader = gridGlassTR,
            arcRimShader = null,
            depthColor = 0x3B82F6, depthWidth = 2.0f, depthAlpha = 0.32f,
            lightColor = 0xFFFFFF, lightWidth = 1.35f, lightAlpha = 0.70f,
            reflectionBounceAlpha = 0.30f * reflectionAlpha,
            reflectionRimAlpha = 0f
        )

        drawGridClayTile(
            canvas = canvas,
            clipPath = ProfileTabVectorGeometry.gridClipBL,
            tileRect = ProfileTabVectorGeometry.gridRectBL,
            glassRect = ProfileTabVectorGeometry.gridGlassBL,
            arcRimRect = ProfileTabVectorGeometry.gridArcRimBL,
            puffCx = 4.8f, puffCy = 15.3f, puffAlpha = 1f,
            baseShader = gridBaseBL,
            puffShader = gridPuffBL,
            ambientRimShader = null,
            glassGlowShader = gridGlassGlowBL,
            glassShader = gridGlassBL,
            arcRimShader = gridArcRimBL,
            depthColor = 0x3B82F6, depthWidth = 2.0f, depthAlpha = 0.32f,
            lightColor = 0xFFFFFF, lightWidth = 1.35f, lightAlpha = 0.70f,
            reflectionBounceAlpha = 0.74f * reflectionAlpha,
            reflectionRimAlpha = reflectionAlpha
        )

        drawGridClayTile(
            canvas = canvas,
            clipPath = ProfileTabVectorGeometry.gridClipBR,
            tileRect = ProfileTabVectorGeometry.gridRectBR,
            glassRect = ProfileTabVectorGeometry.gridGlassBR,
            arcRimRect = ProfileTabVectorGeometry.gridArcRimBR,
            puffCx = 15.5f, puffCy = 15.3f, puffAlpha = 0.82f,
            baseShader = gridBaseBR,
            puffShader = gridPuffBR,
            ambientRimShader = gridRimBR,
            glassGlowShader = gridGlassGlowBR,
            glassShader = gridGlassBR,
            arcRimShader = gridArcRimBR,
            depthColor = 0x1E3A8A, depthWidth = 2.1f, depthAlpha = 0.40f,
            lightColor = 0xDBEAFE, lightWidth = 1.35f, lightAlpha = 0.58f,
            reflectionBounceAlpha = 0.78f * reflectionAlpha,
            reflectionRimAlpha = reflectionAlpha
        )
    }

    private fun drawGridClayTile(
        canvas: NativeCanvas,
        clipPath: Path,
        tileRect: RectF,
        glassRect: RectF,
        arcRimRect: RectF?,
        puffCx: Float,
        puffCy: Float,
        puffAlpha: Float,
        baseShader: Shader,
        puffShader: Shader,
        ambientRimShader: Shader?,
        glassGlowShader: Shader,
        glassShader: Shader,
        arcRimShader: Shader?,
        depthColor: Int,
        depthWidth: Float,
        depthAlpha: Float,
        lightColor: Int,
        lightWidth: Float,
        lightAlpha: Float,
        reflectionBounceAlpha: Float,
        reflectionRimAlpha: Float
    ) {
        canvas.save()
        canvas.clipPath(clipPath)

        canvas.drawRoundRect(tileRect, 2.35f, 2.35f, setFill(baseShader))
        canvas.drawCircle(puffCx, puffCy, 4.8f, setFill(puffShader, alpha = puffAlpha))

        if (ambientRimShader != null) {
            canvas.drawRoundRect(tileRect, 2.35f, 2.35f, setFill(ambientRimShader))
        }

        // Smooth airbrushed internal depth & highlight strokes
        canvas.save()
        canvas.translate(0.8f, 0.9f)
        canvas.drawRoundRect(tileRect, 2.35f, 2.35f, setStroke(argb(depthColor, depthAlpha), depthWidth, clayAirbrushBlur))
        canvas.restore()

        canvas.save()
        canvas.translate(-0.55f, -0.6f)
        canvas.drawRoundRect(tileRect, 2.35f, 2.35f, setStroke(argb(lightColor, lightAlpha), lightWidth, claySoftBlur))
        canvas.restore()

        // Tiny Glass Border on Top-Left & Bottom-Right Corners
        canvas.drawRoundRect(glassRect, 2.0f, 2.0f, setShaderStroke(glassGlowShader, 1.2f, tinyGlassBlur))
        canvas.drawRoundRect(glassRect, 2.0f, 2.0f, setShaderStroke(glassShader, 0.68f, null))

        // Arc Light Reflection
        if (reflectionBounceAlpha > 0.005f) {
            canvas.drawRect(ProfileTabVectorGeometry.fullBox24, setFill(arcBounceFull, alpha = reflectionBounceAlpha))
        }
        if (arcRimRect != null && arcRimShader != null && reflectionRimAlpha > 0.005f) {
            canvas.drawRoundRect(
                arcRimRect, 2.1f, 2.1f,
                setShaderStroke(arcRimShader, 1.1f, tinyGlassBlur, alpha = reflectionRimAlpha)
            )
        }

        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 2. POSTS CLAY
    // -------------------------------------------------------------------------
    private fun drawPostsClay(canvas: NativeCanvas, reflectionAlpha: Float) {
        val frameRect = ProfileTabVectorGeometry.postsFrameRect
        val glassRect = ProfileTabVectorGeometry.postsGlassRect
        val arcRimRect = ProfileTabVectorGeometry.postsArcRimRect

        canvas.save()
        canvas.clipPath(ProfileTabVectorGeometry.postsClip)

        // Rich Blue Clay Sky Backdrop + Velvet Puff
        canvas.drawRoundRect(frameRect, 3.8f, 3.8f, setFill(postsSkyRich))
        canvas.drawRect(frameRect, setFill(postsSkyPuff, alpha = 0.68f))

        // Soft Contact Shadow Cast by Mountain onto Clay Sky
        canvas.save()
        canvas.translate(-0.55f, -0.45f)
        canvas.drawPath(ProfileTabVectorGeometry.postsMountainClosed, setSolidFill(argb(0x1D4ED8, 0.34f), claySoftBlur))
        canvas.restore()

        // Airbrushed Pastel Sky-Blue Clay Mountain
        canvas.save()
        canvas.clipPath(ProfileTabVectorGeometry.postsMountainClosed)
        canvas.drawPath(ProfileTabVectorGeometry.postsMountainClosed, setFill(postsMountainPastel))
        canvas.drawPath(
            ProfileTabVectorGeometry.postsMountainSlope,
            setFill(postsMountainSlopeMain, alpha = 0.46f, blur = claySoftBlur)
        )
        canvas.save()
        canvas.translate(0.8f, 0.9f)
        canvas.drawPath(ProfileTabVectorGeometry.postsMountainClosed, setStroke(argb(0x2563EB, 0.32f), 2.1f, clayAirbrushBlur))
        canvas.restore()
        canvas.save()
        canvas.translate(-0.45f, -0.5f)
        canvas.drawPath(ProfileTabVectorGeometry.postsMountainClosed, setStroke(argb(0xFFFFFF, 0.78f), 1.35f, claySoftBlur))
        canvas.restore()
        canvas.restore()

        // Soft Pastel Clay Sun Orb with Gentle Contact Shadow
        canvas.drawCircle(9.1f, 9.2f, 2.2f, setSolidFill(argb(0x1D4ED8, 0.28f), claySoftBlur))
        canvas.save()
        canvas.clipPath(ProfileTabVectorGeometry.postsSunClip)
        canvas.drawCircle(8.6f, 8.6f, 2.05f, setFill(postsSunPastel))
        canvas.save()
        canvas.translate(0.5f, 0.55f)
        canvas.drawCircle(8.6f, 8.6f, 2.05f, setStroke(argb(0x3B82F6, 0.34f), 1.15f, claySoftBlur))
        canvas.restore()
        canvas.drawCircle(7.9f, 7.85f, 0.85f, setSolidFill(argb(0xFFFFFF, 0.72f), tinyGlassBlur))
        canvas.restore()

        // Plush Airbrushed Outer Cushion Shading
        canvas.save()
        canvas.translate(0.85f, 0.95f)
        canvas.drawRoundRect(frameRect, 3.8f, 3.8f, setStroke(argb(0x1D4ED8, 0.38f), 2.4f, clayAirbrushBlur))
        canvas.restore()

        canvas.save()
        canvas.translate(-0.55f, -0.6f)
        canvas.drawRoundRect(frameRect, 3.8f, 3.8f, setStroke(argb(0xEFF6FF, 0.62f), 1.45f, claySoftBlur))
        canvas.restore()

        // Tiny Glass Border ONLY on Top-Left & Bottom-Right Corners
        canvas.drawRoundRect(glassRect, 3.35f, 3.35f, setShaderStroke(postsGlassGlow, 1.35f, tinyGlassBlur))
        canvas.drawRoundRect(glassRect, 3.35f, 3.35f, setShaderStroke(postsGlass, 0.78f, null))

        // Cinematic Bottom-Up Arc Light Reflection
        if (reflectionAlpha > 0.005f) {
            canvas.drawRect(ProfileTabVectorGeometry.fullBox24, setFill(arcBounceFull, alpha = 0.74f * reflectionAlpha))
            canvas.drawRoundRect(
                arcRimRect, 3.5f, 3.5f,
                setShaderStroke(postsArcRim, 1.2f, tinyGlassBlur, alpha = reflectionAlpha)
            )
        }

        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 3. FLASH CLAY
    // -------------------------------------------------------------------------
    private fun drawFlashClay(canvas: NativeCanvas, reflectionAlpha: Float) {
        val path = ProfileTabVectorGeometry.flashPath
        val full = ProfileTabVectorGeometry.fullBox24

        canvas.save()
        canvas.clipPath(path)

        canvas.drawPath(path, setFill(flashMain))
        canvas.drawRect(full, setFill(velvetPuffFull))
        canvas.drawRect(full, setFill(ambientRimFull))

        canvas.save()
        canvas.translate(0.8f, 0.9f)
        canvas.drawPath(path, setStroke(argb(0x1D4ED8, 0.38f), 2.3f, clayAirbrushBlur))
        canvas.restore()

        canvas.save()
        canvas.translate(-0.55f, -0.6f)
        canvas.drawPath(path, setStroke(argb(0xF0F9FF, 0.70f), 1.45f, claySoftBlur))
        canvas.restore()

        canvas.drawPath(path, setShaderStroke(flashGlassGlow, 1.45f, tinyGlassBlur))
        canvas.drawPath(path, setShaderStroke(flashGlass, 0.88f, null))

        if (reflectionAlpha > 0.005f) {
            canvas.drawRect(full, setFill(arcBounceFull, alpha = 0.76f * reflectionAlpha))
            canvas.drawPath(path, setShaderStroke(flashArcRim, 1.25f, tinyGlassBlur, alpha = reflectionAlpha))
        }

        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 4. REMIXES CLAY (Heart + Soft Sculpted Handshake Clasp)
    // -------------------------------------------------------------------------
    private fun drawRemixesClay(canvas: NativeCanvas, reflectionAlpha: Float) {
        val heartPath = ProfileTabVectorGeometry.remixesHeartPath
        val full = ProfileTabVectorGeometry.fullBox24

        canvas.save()
        canvas.clipPath(heartPath)

        canvas.drawPath(heartPath, setFill(remixesHeartMain))

        // Signature Dual Pillowy Lobe Puffs & Curved Lobe Cleft Overlap
        canvas.drawRect(full, setFill(remixesLobeLeft))
        canvas.drawPath(ProfileTabVectorGeometry.remixesHeartCleft, setFill(remixesCleft, blur = claySoftBlur))
        canvas.drawRect(full, setFill(remixesLobeRight))
        canvas.drawRect(full, setFill(ambientRimFull))

        // Smooth Airbrushed Clay Volume Shading
        canvas.save()
        canvas.translate(0.8f, 0.9f)
        canvas.drawPath(heartPath, setStroke(argb(0x1D4ED8, 0.38f), 2.4f, clayAirbrushBlur))
        canvas.restore()

        canvas.save()
        canvas.translate(-0.55f, -0.6f)
        canvas.drawPath(heartPath, setStroke(argb(0xF0F9FF, 0.68f), 1.45f, claySoftBlur))
        canvas.restore()

        // Tiny Glass Border ONLY on Top-Left & Bottom-Right Corners
        canvas.drawPath(heartPath, setShaderStroke(remixesGlassGlow, 1.45f, tinyGlassBlur))
        canvas.drawPath(heartPath, setShaderStroke(remixesGlass, 0.88f, null))

        // Soft Sculpted Pastel Clay Handshake Clasp + Gentle Contact Shadow
        canvas.save()
        canvas.translate(0.35f, 0.55f)
        val claspShadow = setStroke(argb(0x1D4ED8, 0.36f), 2.35f, claySoftBlur)
        canvas.drawPath(ProfileTabVectorGeometry.remixesHandshakeMain, claspShadow)
        canvas.drawPath(ProfileTabVectorGeometry.remixesFinger1, claspShadow)
        canvas.drawPath(ProfileTabVectorGeometry.remixesFinger2, claspShadow)
        canvas.restore()

        val claspPaint = setShaderStroke(remixesHandshake, 1.7f, null)
        canvas.drawPath(ProfileTabVectorGeometry.remixesHandshakeMain, claspPaint)
        canvas.drawPath(ProfileTabVectorGeometry.remixesFinger1, claspPaint)
        canvas.drawPath(ProfileTabVectorGeometry.remixesFinger2, claspPaint)

        // Cinematic Bottom-Up Arc Light Reflection
        if (reflectionAlpha > 0.005f) {
            canvas.drawRect(full, setFill(arcBounceFull, alpha = 0.74f * reflectionAlpha))
            canvas.drawPath(heartPath, setShaderStroke(remixesArcRim, 1.25f, tinyGlassBlur, alpha = reflectionAlpha))
        }

        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 5. SAVED CLAY (Bookmark Ribbon + Pastel Crown Band)
    // -------------------------------------------------------------------------
    private fun drawSavedClay(canvas: NativeCanvas, reflectionAlpha: Float) {
        val savedPath = ProfileTabVectorGeometry.savedPath
        val full = ProfileTabVectorGeometry.fullBox24

        canvas.save()
        canvas.clipPath(savedPath)

        canvas.drawPath(savedPath, setFill(savedMain))
        canvas.drawRect(full, setFill(velvetPuffFull, alpha = 0.75f))
        canvas.drawRect(full, setFill(ambientRimFull))

        // Overlapping Pastel Blue Clay Crown Band + Soft Airbrushed Contact Shadow
        canvas.drawRect(ProfileTabVectorGeometry.savedOverlapRect, setFill(savedOverlap, blur = claySoftBlur))
        canvas.drawRect(ProfileTabVectorGeometry.savedCrownRect, setFill(savedCrown))

        // Plush Airbrushed Clay Volume Shading
        canvas.save()
        canvas.translate(0.8f, 0.9f)
        canvas.drawPath(savedPath, setStroke(argb(0x1D4ED8, 0.36f), 2.3f, clayAirbrushBlur))
        canvas.restore()

        canvas.save()
        canvas.translate(-0.55f, -0.6f)
        canvas.drawPath(savedPath, setStroke(argb(0xF0F9FF, 0.68f), 1.45f, claySoftBlur))
        canvas.restore()

        // Tiny Glass Border ONLY on Top-Left & Bottom-Right Corners
        canvas.drawPath(savedPath, setShaderStroke(savedGlassGlow, 1.45f, tinyGlassBlur))
        canvas.drawPath(savedPath, setShaderStroke(savedGlass, 0.88f, null))

        // Cinematic Bottom-Up Arc Light Reflection
        if (reflectionAlpha > 0.005f) {
            canvas.drawRect(full, setFill(arcBounceFull, alpha = 0.76f * reflectionAlpha))
            canvas.drawPath(savedPath, setShaderStroke(savedArcRim, 1.25f, tinyGlassBlur, alpha = reflectionAlpha))
        }

        canvas.restore()
    }

    // =========================================================================
    // Reusable Paint Setters (Zero Allocations)
    // =========================================================================

    private fun setFill(shader: Shader, alpha: Float = 1f, blur: BlurMaskFilter? = null): Paint =
        fillPaint.apply {
            this.shader = shader
            this.color = 0xFFFFFFFF.toInt()
            this.alpha = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
            this.maskFilter = blur
        }

    private fun setSolidFill(colorArgb: Int, blur: BlurMaskFilter? = null): Paint =
        fillPaint.apply {
            this.shader = null
            this.color = colorArgb
            this.maskFilter = blur
        }

    private fun setStroke(colorArgb: Int, width: Float, blur: BlurMaskFilter?): Paint =
        solidStrokePaint.apply {
            this.color = colorArgb
            this.strokeWidth = width
            this.maskFilter = blur
        }

    private fun setShaderStroke(
        shader: Shader,
        width: Float,
        blur: BlurMaskFilter?,
        alpha: Float = 1f
    ): Paint =
        shaderStrokePaint.apply {
            this.shader = shader
            this.strokeWidth = width
            this.alpha = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
            this.maskFilter = blur
        }

    // =========================================================================
    // Exact Elliptical ObjectBoundingBox SVG Gradient Builders
    // =========================================================================

    private fun clayAirbrushMain(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.23f, cy = 0.19f, r = 0.86f,
        colors = intArrayOf(
            argb(0xE0F2FE, 1f),
            argb(0x93C5FD, 1f),
            argb(0x4A8BF7, 1f),
            argb(0x2563EB, 1f),
            argb(0x1D4ED8, 1f)
        ),
        stops = floatArrayOf(0f, 0.26f, 0.58f, 0.86f, 1f)
    )

    private fun clayAirbrushPastel(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.23f, cy = 0.19f, r = 0.84f,
        colors = intArrayOf(
            argb(0xF0F9FF, 1f),
            argb(0xDBEAFE, 1f),
            argb(0x93C5FD, 1f),
            argb(0x60A5FA, 1f)
        ),
        stops = floatArrayOf(0f, 0.30f, 0.66f, 1f)
    )

    private fun clayAirbrushRich(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.22f, cy = 0.18f, r = 0.88f,
        colors = intArrayOf(
            argb(0xA5C9FF, 1f),
            argb(0x4A8BF7, 1f),
            argb(0x2563EB, 1f),
            argb(0x1E40AF, 1f)
        ),
        stops = floatArrayOf(0f, 0.32f, 0.68f, 1f)
    )

    private fun clayVelvetPuff(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.24f, cy = 0.20f, r = 0.54f,
        colors = intArrayOf(
            argb(0xF8FCFF, 0.78f),
            argb(0xDBEAFE, 0.28f),
            argb(0x60A5FA, 0.0f)
        ),
        stops = floatArrayOf(0f, 0.46f, 1f)
    )

    private fun clayAmbientRim(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.76f, cy = 0.84f, r = 0.48f,
        colors = intArrayOf(
            argb(0x93C5FD, 0.42f),
            argb(0x60A5FA, 0.14f),
            argb(0x2563EB, 0.0f)
        ),
        stops = floatArrayOf(0f, 0.55f, 1f)
    )

    private fun clayHeartCleft(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.46f, cy = 0.32f, r = 0.36f,
        colors = intArrayOf(
            argb(0x1D4ED8, 0.38f),
            argb(0x2563EB, 0.14f),
            argb(0x3B82F6, 0.0f)
        ),
        stops = floatArrayOf(0f, 0.52f, 1f)
    )

    private fun clayLobeLeft(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.26f, cy = 0.28f, r = 0.42f,
        colors = intArrayOf(
            argb(0xF0F9FF, 0.82f),
            argb(0xBFDBFE, 0.26f),
            argb(0x60A5FA, 0.0f)
        ),
        stops = floatArrayOf(0f, 0.50f, 1f)
    )

    private fun clayLobeRight(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.68f, cy = 0.26f, r = 0.38f,
        colors = intArrayOf(
            argb(0xDBEAFE, 0.60f),
            argb(0x93C5FD, 0.18f),
            argb(0x3B82F6, 0.0f)
        ),
        stops = floatArrayOf(0f, 0.54f, 1f)
    )

    private fun clayOverlapShade(b: RectF): Shader = LinearGradient(
        b.left, b.top, b.left, b.bottom,
        intArrayOf(argb(0x1D4ED8, 0.34f), argb(0x2563EB, 0.0f)),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP
    )

    private fun handshakeClay(b: RectF): Shader = LinearGradient(
        b.left + b.width() * 0.12f,
        b.top + b.height() * 0.08f,
        b.left + b.width() * 0.88f,
        b.top + b.height() * 0.92f,
        intArrayOf(argb(0xFFFFFF, 1f), argb(0xE0F2FE, 1f), argb(0xBAE6FD, 1f)),
        floatArrayOf(0f, 0.46f, 1f),
        Shader.TileMode.CLAMP
    )

    private fun tinyGlassCorners(b: RectF): Shader = LinearGradient(
        b.left, b.top, b.right, b.bottom,
        intArrayOf(
            argb(0xFFFFFF, 1.0f),
            argb(0xF0F9FF, 0.92f),
            argb(0xBAE6FD, 0.24f),
            argb(0x93C5FD, 0.0f),
            argb(0x93C5FD, 0.0f),
            argb(0xBAE6FD, 0.28f),
            argb(0xF0F9FF, 0.88f),
            argb(0xFFFFFF, 0.98f)
        ),
        floatArrayOf(0f, 0.10f, 0.19f, 0.24f, 0.76f, 0.81f, 0.90f, 1f),
        Shader.TileMode.CLAMP
    )

    private fun tinyGlassCornersGlow(b: RectF): Shader = LinearGradient(
        b.left, b.top, b.right, b.bottom,
        intArrayOf(
            argb(0xFFFFFF, 0.72f),
            argb(0xBAE6FD, 0.32f),
            argb(0x60A5FA, 0.0f),
            argb(0x60A5FA, 0.0f),
            argb(0xBAE6FD, 0.32f),
            argb(0xFFFFFF, 0.68f)
        ),
        floatArrayOf(0f, 0.13f, 0.23f, 0.77f, 0.87f, 1f),
        Shader.TileMode.CLAMP
    )

    private fun arcClayBounce(b: RectF): Shader = ellipticalObjectRadial(
        bounds = b, cx = 0.50f, cy = 1.08f, r = 0.78f,
        colors = intArrayOf(
            argb(0xF8FCFF, 0.90f),
            argb(0xBAE6FD, 0.48f),
            argb(0x60A5FA, 0.16f),
            argb(0x3B82F6, 0.0f)
        ),
        stops = floatArrayOf(0f, 0.32f, 0.66f, 1f)
    )

    private fun arcClayRim(b: RectF): Shader = LinearGradient(
        b.centerX(), b.bottom, b.centerX(), b.top + b.height() * 0.44f,
        intArrayOf(
            argb(0xFFFFFF, 0.96f),
            argb(0xBAE6FD, 0.58f),
            argb(0x60A5FA, 0.12f),
            argb(0x3B82F6, 0.0f)
        ),
        floatArrayOf(0f, 0.34f, 0.70f, 1f),
        Shader.TileMode.CLAMP
    )
}

/**
 * Constructs a true SVG `gradientUnits="objectBoundingBox"` radial gradient by mapping
 * unit-space `(cx, cy, r)` elliptically onto [bounds] via a local [Matrix].
 */
private fun ellipticalObjectRadial(
    bounds: RectF,
    cx: Float,
    cy: Float,
    r: Float,
    colors: IntArray,
    stops: FloatArray
): RadialGradient = RadialGradient(
    cx,
    cy,
    r.coerceAtLeast(0.001f),
    colors,
    stops,
    Shader.TileMode.CLAMP
).apply {
    setLocalMatrix(
        Matrix().apply {
            setScale(bounds.width().coerceAtLeast(0.001f), bounds.height().coerceAtLeast(0.001f))
            postTranslate(bounds.left, bounds.top)
        }
    )
}

// =============================================================================
// Exact W3C SVG Elliptical Arc Parameterization Helper (F.6.5 / F.6.6)
// =============================================================================

/**
 * Appends an exact axis-aligned SVG elliptical arc (`A rx ry 0 largeArc sweep x2 y2`)
 * from `(x1, y1)` to `(x2, y2)` onto an Android [Path] with zero approximation error.
 */
private fun Path.arcToSvg(
    x1: Float,
    y1: Float,
    rx: Float,
    ry: Float,
    largeArc: Boolean,
    sweep: Boolean,
    x2: Float,
    y2: Float
) {
    if (x1 == x2 && y1 == y2) return
    var rxAbs = abs(rx.toDouble())
    var ryAbs = abs(ry.toDouble())
    if (rxAbs == 0.0 || ryAbs == 0.0) {
        lineTo(x2, y2)
        return
    }

    val dx2 = (x1 - x2) / 2.0
    val dy2 = (y1 - y2) / 2.0

    // Radii correction (W3C F.6.6)
    val lambda = (dx2 * dx2) / (rxAbs * rxAbs) + (dy2 * dy2) / (ryAbs * ryAbs)
    if (lambda > 1.0) {
        val scale = sqrt(lambda)
        rxAbs *= scale
        ryAbs *= scale
    }

    val rxSq = rxAbs * rxAbs
    val rySq = ryAbs * ryAbs
    val dx2Sq = dx2 * dx2
    val dy2Sq = dy2 * dy2

    val num = (rxSq * rySq - rxSq * dy2Sq - rySq * dx2Sq).coerceAtLeast(0.0)
    val den = (rxSq * dy2Sq + rySq * dx2Sq).coerceAtLeast(1e-12)
    val coef = (if (largeArc == sweep) -1.0 else 1.0) * sqrt(num / den)

    val cx = coef * (rxAbs * dy2 / ryAbs) + (x1 + x2) / 2.0
    val cy = coef * (-ryAbs * dx2 / rxAbs) + (y1 + y2) / 2.0

    val ux = (x1 - cx) / rxAbs
    val uy = (y1 - cy) / ryAbs
    val vx = (x2 - cx) / rxAbs
    val vy = (y2 - cy) / ryAbs

    val startRad = vectorAngle(1.0, 0.0, ux, uy)
    var deltaRad = vectorAngle(ux, uy, vx, vy)

    if (!sweep && deltaRad > 0.0) {
        deltaRad -= 2.0 * PI
    } else if (sweep && deltaRad < 0.0) {
        deltaRad += 2.0 * PI
    }

    val oval = RectF(
        (cx - rxAbs).toFloat(),
        (cy - ryAbs).toFloat(),
        (cx + rxAbs).toFloat(),
        (cy + ryAbs).toFloat()
    )
    arcTo(
        oval,
        Math.toDegrees(startRad).toFloat(),
        Math.toDegrees(deltaRad).toFloat(),
        false
    )
}

private fun vectorAngle(ux: Double, uy: Double, vx: Double, vy: Double): Double {
    val lenU = hypot(ux, uy).coerceAtLeast(1e-12)
    val lenV = hypot(vx, vy).coerceAtLeast(1e-12)
    val dot = ((ux * vx + uy * vy) / (lenU * lenV)).coerceIn(-1.0, 1.0)
    val sign = if (ux * vy - uy * vx < 0.0) -1.0 else 1.0
    return sign * acos(dot)
}

/**
 * Packs a 24-bit RGB hex value and float alpha (0f..1f) into a 32-bit Android ARGB int.
 */
private fun argb(rgbHex: Int, alpha: Float): Int {
    val a = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
    return (a shl 24) or (rgbHex and 0x00FFFFFF)
}

