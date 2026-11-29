@file:Suppress("unused")

package com.chroma.studio.ui.onboarding

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.ui.theme.LocalOscellionColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Period
import java.time.Year
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/* ============================================================================
 * 1. APPLE HIG SEMANTIC DESIGN TOKENS (LIGHT & DARK MODE)
 * ============================================================================ */

@Immutable
data class OscellionHigColors(
    val isDark: Boolean,
    val bgGrouped: Color,
    val bgSurface: Color,
    val bgElevated: Color,
    val bgDock: Color,
    val scrim: Color,
    val fillPrimary: Color,
    val fillSecondary: Color,
    val fillTertiary: Color,
    val fillQuaternary: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val separator: Color,
    val borderSubtle: Color,
    val accent: Color,
    val accentTint: Color,
    val accentBorder: Color,
    val green: Color,
    val greenText: Color,
    val greenTint: Color,
    val orange: Color,
    val orangeTint: Color,
    val red: Color,
    val redTint: Color,
    // Clean Subtle Pill Button Gradients
    val primaryBtnGradient: List<Color>,
    val primaryBtnSpecular: Color,
    val primaryBtnShadow: Color,
    val tonalBtnGradient: List<Color>,
    val tonalBtnSpecular: Color,
    val surfaceBtnGradient: List<Color>,
    val surfaceBtnSpecular: Color,
    val dangerBtnGradient: List<Color>,
    val tintChipGradient: List<Color>,
    // Circular Animated Status Icon Gradients
    val warnIconGradient: List<Color>,
    val warnIconHalo: Color,
    val infoIconGradient: List<Color>,
    val infoIconHalo: Color,
    val successIconGradient: List<Color>,
    val successIconHalo: Color
)

private val LightOscellionHigColors = OscellionHigColors(
    isDark = false,
    bgGrouped = Color(0xFFF2F2F7),
    bgSurface = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFFFFFFF),
    bgDock = Color(0xEBFFFFFF),
    scrim = Color(0x5C000000),
    fillPrimary = Color(0x33787880),
    fillSecondary = Color(0x26787880),
    fillTertiary = Color(0x1C767680),
    fillQuaternary = Color(0x12747480),
    labelPrimary = Color(0xFF1D1D1F),
    labelSecondary = Color(0xA83C3C43),
    labelTertiary = Color(0x5C3C3C43),
    separator = Color(0x243C3C43),
    borderSubtle = Color(0x12000000),
    accent = Color(0xFF007AFF),
    accentTint = Color(0x1C007AFF),
    accentBorder = Color(0x6B007AFF),
    green = Color(0xFF34C759),
    greenText = Color(0xFF1A8738),
    greenTint = Color(0x2134C759),
    orange = Color(0xFFFF9500),
    orangeTint = Color(0x24FF9500),
    red = Color(0xFFFF3B30),
    redTint = Color(0x1AFF3B30),
    primaryBtnGradient = listOf(Color(0xFF2594FF), Color(0xFF007AFF), Color(0xFF0064D8)),
    primaryBtnSpecular = Color(0x57FFFFFF),
    primaryBtnShadow = Color(0x38007AFF),
    tonalBtnGradient = listOf(Color(0x14787880), Color(0x26787880)),
    tonalBtnSpecular = Color(0xA6FFFFFF),
    surfaceBtnGradient = listOf(Color(0xFFFFFFFF), Color(0xFFF5F6FA)),
    surfaceBtnSpecular = Color(0xE6FFFFFF),
    dangerBtnGradient = listOf(Color(0xFFFF5147), Color(0xFFFF3B30), Color(0xFFE02B20)),
    tintChipGradient = listOf(Color(0x1A007AFF), Color(0x29007AFF)),
    warnIconGradient = listOf(Color(0xFFFFB547), Color(0xFFFF9500), Color(0xFFE07B00)),
    warnIconHalo = Color(0x2EFF9500),
    infoIconGradient = listOf(Color(0xFF2896FF), Color(0xFF007AFF), Color(0xFF0062D4)),
    infoIconHalo = Color(0x29007AFF),
    successIconGradient = listOf(Color(0xFF4CD970), Color(0xFF34C759), Color(0xFF24A847)),
    successIconHalo = Color(0x2B34C759)
)

private val DarkOscellionHigColors = OscellionHigColors(
    isDark = true,
    bgGrouped = Color(0xFF000000),
    bgSurface = Color(0xFF1C1C1E),
    bgElevated = Color(0xFF2C2C2E),
    bgDock = Color(0xE01C1C1E),
    scrim = Color(0xA3000000),
    fillPrimary = Color(0x5C787880),
    fillSecondary = Color(0x4D787880),
    fillTertiary = Color(0x3D767680),
    fillQuaternary = Color(0x29747480),
    labelPrimary = Color(0xFFF5F5F7),
    labelSecondary = Color(0xA3EBEBF5),
    labelTertiary = Color(0x52EBEBF5),
    separator = Color(0x9E545458),
    borderSubtle = Color(0x1AFFFFFF),
    accent = Color(0xFF0A84FF),
    accentTint = Color(0x330A84FF),
    accentBorder = Color(0x850A84FF),
    green = Color(0xFF30D158),
    greenText = Color(0xFF30D158),
    greenTint = Color(0x2E30D158),
    orange = Color(0xFFFF9F0A),
    orangeTint = Color(0x2EFF9F0A),
    red = Color(0xFFFF453A),
    redTint = Color(0x29FF453A),
    primaryBtnGradient = listOf(Color(0xFF33A0FF), Color(0xFF0A84FF), Color(0xFF006CE0)),
    primaryBtnSpecular = Color(0x47FFFFFF),
    primaryBtnShadow = Color(0x6B000000),
    tonalBtnGradient = listOf(Color(0x428E8E93), Color(0x2E767680)),
    tonalBtnSpecular = Color(0x1CFFFFFF),
    surfaceBtnGradient = listOf(Color(0xFF323236), Color(0xFF232326)),
    surfaceBtnSpecular = Color(0x1AFFFFFF),
    dangerBtnGradient = listOf(Color(0xFFFF5D54), Color(0xFFFF453A), Color(0xFFDC2F25)),
    tintChipGradient = listOf(Color(0x400A84FF), Color(0x290A84FF)),
    warnIconGradient = listOf(Color(0xFFFFBE59), Color(0xFFFF9F0A), Color(0xFFDC7A00)),
    warnIconHalo = Color(0x38FF9F0A),
    infoIconGradient = listOf(Color(0xFF3AA3FF), Color(0xFF0A84FF), Color(0xFF0068D6)),
    infoIconHalo = Color(0x380A84FF),
    successIconGradient = listOf(Color(0xFF4FE073), Color(0xFF30D158), Color(0xFF20A643)),
    successIconHalo = Color(0x3830D158)
)

val LocalOscellionHigColors = compositionLocalOf { LightOscellionHigColors }

@Immutable
data class OscellionHigTypography(
    val largeTitle: TextStyle = TextStyle(
        fontSize = 29.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp
    ),
    val title2: TextStyle = TextStyle(
        fontSize = 22.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    val title3: TextStyle = TextStyle(
        fontSize = 20.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    val headline: TextStyle = TextStyle(
        fontSize = 16.5.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    val body: TextStyle = TextStyle(
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.15).sp
    ),
    val subheadline: TextStyle = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.1).sp
    ),
    val footnote: TextStyle = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    val caption1: TextStyle = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    )
)

val LocalOscellionHigTypography = compositionLocalOf { OscellionHigTypography() }

object OscellionHigTheme {
    val colors: OscellionHigColors
        @Composable
        get() = LocalOscellionHigColors.current

    val typography: OscellionHigTypography
        @Composable
        get() = LocalOscellionHigTypography.current
}

@Composable
fun OscellionHigTheme(
    darkTheme: Boolean = LocalOscellionColors.current.isDark,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkOscellionHigColors else LightOscellionHigColors
    val typography = remember { OscellionHigTypography() }

    CompositionLocalProvider(
        LocalOscellionHigColors provides colors,
        LocalOscellionHigTypography provides typography
    ) {
        content()
    }
}

/* ============================================================================
 * 2. SHARED IDENTITY MODELS & PALETTES
 * ============================================================================ */

enum class BadgeVariant {
    NOTICE,
    IDENTITY,
    VERIFIED
}

@Immutable
data class AvatarPalette(
    val name: String,
    val start: Color,
    val end: Color
)

val MacAvatarPalettes = listOf(
    AvatarPalette("Midnight", Color(0xFF242D3D), Color(0xFF11161F)),
    AvatarPalette("Classic Mac", Color(0xFFE2E5E9), Color(0xFF9BA2AE)),
    AvatarPalette("Space Gray", Color(0xFF7B7B81), Color(0xFF505054)),
    AvatarPalette("Corporate Navy", Color(0xFF1E3A8A), Color(0xFF172554)),
    AvatarPalette("Executive Forest", Color(0xFF166534), Color(0xFF14532D)),
    AvatarPalette("Royal Blue", Color(0xFF2563EB), Color(0xFF1E3A8A)),
    AvatarPalette("Deep Purple", Color(0xFF581C87), Color(0xFF3B0764)),
    AvatarPalette("Teal Pro", Color(0xFF0F766E), Color(0xFF042F2E)),
    AvatarPalette("Gold Standard", Color(0xFFB45309), Color(0xFF78350F))
)

/* ============================================================================
 * 3. TACTILE MECHANICAL WHEEL SOUND ENGINE (SAFE ANDROID TONEGENERATOR)
 * ============================================================================ */

class TactileWheelSoundEngine {
    private var toneGenerator: ToneGenerator? = null
    private var lastTickMs: Long = 0L

    private fun ensureGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_SYSTEM, 22)
            } catch (_: Exception) {
                null
            }
        }
        return toneGenerator
    }

    fun playTick(enabled: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastTickMs < 28L) return
        lastTickMs = now
        try {
            ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 14)
        } catch (_: Exception) {
            // Safely ignore on emulators or restricted audio devices
        }
    }

    fun playConfirm(enabled: Boolean) {
        if (!enabled) return
        try {
            ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 36)
        } catch (_: Exception) {
            // Safely ignore
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            toneGenerator = null
        }
    }
}

/* ============================================================================
 * 4. REUSABLE APPLE HIG COMPONENTS (PILL BUTTONS, BADGES, SHEETS, CONTROLS)
 * ============================================================================ */

@Composable
fun OscellionPillPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val colors = OscellionHigTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !isLoading) 0.982f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PrimaryBtnScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .scale(scale)
            .alpha(if (enabled || isLoading) 1f else 0.42f)
            .shadow(
                elevation = if (enabled && !isLoading) 8.dp else 0.dp,
                shape = CircleShape,
                ambientColor = colors.primaryBtnShadow,
                spotColor = colors.primaryBtnShadow
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(colors.primaryBtnGradient))
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(colors.primaryBtnSpecular, Color.Transparent)
                ),
                shape = CircleShape
            )
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (pressed && enabled && !isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.08f))
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (isLoading) {
                AppleActivityIndicator(
                    color = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                color = Color.White
            )
        }
    }
}

@Composable
fun OscellionPillTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = OscellionHigTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.982f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "TonalBtnScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(Brush.verticalGradient(colors.tonalBtnGradient))
            .border(0.5.dp, colors.tonalBtnSpecular, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            color = colors.accent
        )
    }
}

@Composable
fun OscellionPillSurfaceButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val colors = OscellionHigTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !isLoading) 0.982f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SurfaceBtnScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .scale(scale)
            .alpha(if (enabled || isLoading) 1f else 0.55f)
            .shadow(
                elevation = 3.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(colors.surfaceBtnGradient))
            .border(0.5.dp, colors.separator, CircleShape)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            AppleActivityIndicator(
                color = colors.labelSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            color = colors.labelPrimary
        )
    }
}

@Composable
fun OscellionPillPlainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = OscellionHigTheme.colors.labelSecondary
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
fun OscellionCompactPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val colors = OscellionHigTheme.colors
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(colors.surfaceBtnGradient))
            .border(0.5.dp, colors.separator, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) leadingIcon()
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.labelPrimary
        )
    }
}

/**
 * Native iOS-Style Bottom Sheet Overlay with Spring Vertical Slide & Drag-to-Dismiss
 */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun OscellionBottomSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    horizontalPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OscellionHigTheme.colors
    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) dragOffsetY.snapTo(0f)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInVertically(
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                            initialOffsetY = { it }
                        ),
                        exit = slideOutVertically(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffsetY = { it }
                        )
                    )
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(10.dp)
                    .graphicsLayer { translationY = dragOffsetY.value.coerceAtLeast(0f) }
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color.Black.copy(alpha = 0.24f),
                        spotColor = Color.Black.copy(alpha = 0.24f)
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(colors.bgElevated)
                    .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(30.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(start = horizontalPadding, end = horizontalPadding, top = 10.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive Drag-to-Dismiss Grabber Zone
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                    scope.launch { dragOffsetY.snapTo(next) }
                                },
                                onDragEnd = {
                                    if (dragOffsetY.value > 110f) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragOffsetY.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragOffsetY.animateTo(0f, tween(180)) }
                                }
                            )
                        }
                        .padding(bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(colors.fillPrimary)
                    )
                }

                content()
            }
        }
    }
}

/**
 * Circular Animated Gradient Status Icon (SF-Symbols–Inspired)
 */
@Composable
fun CircularAnimatedGradientBadge(
    variant: BadgeVariant = BadgeVariant.NOTICE,
    replayKey: Int = 0,
    onClick: () -> Unit = {}
) {
    val colors = OscellionHigTheme.colors
    val gradient = when (variant) {
        BadgeVariant.NOTICE -> colors.warnIconGradient
        BadgeVariant.IDENTITY -> colors.infoIconGradient
        BadgeVariant.VERIFIED -> colors.successIconGradient
    }
    val haloColor = when (variant) {
        BadgeVariant.NOTICE -> colors.warnIconHalo
        BadgeVariant.IDENTITY -> colors.infoIconHalo
        BadgeVariant.VERIFIED -> colors.successIconHalo
    }

    val enterScale = remember(replayKey) { Animatable(0.76f) }
    val outlineProgress = remember(replayKey) { Animatable(0f) }
    val innerProgress = remember(replayKey) { Animatable(0f) }
    val dotScale = remember(replayKey) { Animatable(0f) }

    LaunchedEffect(replayKey) {
        launch {
            enterScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(60)
            outlineProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360)
            innerProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        }
        launch {
            delay(500)
            dotScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "BadgeAmbient")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HaloScale"
    )
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HaloAlpha"
    )
    val sheenOffset by infiniteTransition.animateFloat(
        initialValue = -1.6f,
        targetValue = 2.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SheenSweep"
    )

    Box(
        modifier = Modifier
            .size(66.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics { contentDescription = "Account status icon, tap to replay" },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .scale(haloScale)
                .alpha(haloAlpha)
                .clip(CircleShape)
                .background(haloColor)
        )

        Box(
            modifier = Modifier
                .size(56.dp)
                .scale(enterScale.value)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = gradient.last().copy(alpha = 0.35f),
                    spotColor = gradient.last().copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(gradient))
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sheenWidth = size.width * 0.42f
                val startX = sheenOffset * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + sheenWidth, size.height)
                    )
                )

                val scaleF = size.minDimension / 24f * 0.50f
                val ox = (size.width - 24f * scaleF) / 2f
                val oy = (size.height - 24f * scaleF) / 2f
                fun pt(x: Float, y: Float) = Offset(ox + x * scaleF, oy + y * scaleF)

                val shieldPath = Path().apply {
                    val top = pt(12f, 2.5f)
                    moveTo(top.x, top.y)
                    lineTo(pt(19.5f, 5.2f).x, pt(19.5f, 5.2f).y)
                    lineTo(pt(19.5f, 12f).x, pt(19.5f, 12f).y)
                    cubicTo(
                        pt(19.5f, 17.5f).x, pt(19.5f, 17.5f).y,
                        pt(12f, 21.5f).x, pt(12f, 21.5f).y,
                        pt(12f, 21.5f).x, pt(12f, 21.5f).y
                    )
                    cubicTo(
                        pt(12f, 21.5f).x, pt(12f, 21.5f).y,
                        pt(4.5f, 17.5f).x, pt(4.5f, 17.5f).y,
                        pt(4.5f, 12f).x, pt(4.5f, 12f).y
                    )
                    lineTo(pt(4.5f, 5.2f).x, pt(4.5f, 5.2f).y)
                    close()
                }

                val measure = PathMeasure()
                measure.setPath(shieldPath, false)
                val drawnShield = Path()
                measure.getSegment(0f, measure.length * outlineProgress.value, drawnShield, true)

                drawPath(
                    path = drawnShield,
                    color = Color.White,
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                when (variant) {
                    BadgeVariant.NOTICE -> {
                        val stemStart = pt(12f, 8.2f)
                        val stemEnd = pt(12f, 8.2f + 4.4f * innerProgress.value)
                        if (innerProgress.value > 0.01f) {
                            drawLine(
                                color = Color.White,
                                start = stemStart,
                                end = stemEnd,
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        if (dotScale.value > 0.01f) {
                            drawCircle(
                                color = Color.White,
                                radius = (1.35f * scaleF) * dotScale.value,
                                center = pt(12f, 16f)
                            )
                        }
                    }

                    BadgeVariant.IDENTITY -> {
                        if (dotScale.value > 0.01f) {
                            drawCircle(
                                color = Color.White,
                                radius = (1.35f * scaleF) * dotScale.value,
                                center = pt(12f, 8.6f)
                            )
                        }
                        if (innerProgress.value > 0.01f) {
                            drawLine(
                                color = Color.White,
                                start = pt(12f, 11.8f),
                                end = pt(12f, 11.8f + 4.4f * innerProgress.value),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    BadgeVariant.VERIFIED -> {
                        val checkPath = Path().apply {
                            val p1 = pt(8.7f, 12.2f)
                            val p2 = pt(11.0f, 14.5f)
                            val p3 = pt(15.5f, 9.8f)
                            moveTo(p1.x, p1.y)
                            lineTo(p2.x, p2.y)
                            lineTo(p3.x, p3.y)
                        }
                        val cm = PathMeasure()
                        cm.setPath(checkPath, false)
                        val drawnCheck = Path()
                        cm.getSegment(0f, cm.length * innerProgress.value, drawnCheck, true)
                        drawPath(
                            path = drawnCheck,
                            color = Color.White,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OscellionOnboardingTopBar(
    stepIndex: Int?,
    customTrailingLabel: String? = null,
    onBack: (() -> Unit)?
) {
    val colors = OscellionHigTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .width(74.dp)
                    .height(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChevronLeftIcon(tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "Back",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.accent
                )
            }
        } else {
            Spacer(modifier = Modifier.width(74.dp))
        }

        if (stepIndex != null) {
            Row(
                modifier = Modifier.width(96.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (i in 1..3) {
                    val fillFraction by animateFloatAsState(
                        targetValue = if (i <= stepIndex) 1f else 0f,
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                        label = "StepBarFill$i"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(colors.fillSecondary)
                    ) {
                        if (fillFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                        }
                    }
                }
            }
            Text(
                text = customTrailingLabel ?: "$stepIndex of 3",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.labelSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .width(74.dp)
                    .padding(end = 6.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(96.dp))
            Spacer(modifier = Modifier.width(74.dp))
        }
    }
}

@Composable
fun OscellionSectionHeader(
    title: String,
    trailing: String? = null,
    trailingColor: Color = OscellionHigTheme.colors.labelSecondary,
    horizontalPadding: Dp = 14.dp
) {
    val colors = OscellionHigTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = 18.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = colors.labelSecondary
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = trailingColor
            )
        }
    }
}

@Composable
fun OscellionInsetGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OscellionHigTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgSurface)
            .border(0.5.dp, colors.borderSubtle, shape),
        content = content
    )
}

@Composable
fun OscellionHairlineDivider(insetStart: Dp = 16.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = insetStart)
            .height(0.5.dp)
            .background(OscellionHigTheme.colors.separator)
    )
}

@Composable
fun OscellionLabeledInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    val colors = OscellionHigTheme.colors
    val typography = OscellionHigTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.labelPrimary,
            modifier = Modifier.width(68.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = typography.body,
                    color = colors.labelTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                interactionSource = interactionSource,
                textStyle = typography.body.copy(color = colors.labelPrimary),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onNext = { onImeAction() },
                    onDone = { onImeAction() }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (focused && value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.fillPrimary)
                    .clickable { onValueChange("") }
                    .semantics {
                        contentDescription = "Clear $label"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center
            ) {
                CloseCrossIcon(
                    tint = colors.bgSurface,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}

@Composable
fun OscellionBottomDock(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OscellionHigTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bgDock)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(colors.separator)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun OscellionSegmentedControl(
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OscellionHigTheme.colors
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.fillTertiary)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            val activeBg = if (colors.isDark) {
                Brush.verticalGradient(listOf(Color(0xFF424246), Color(0xFF353538)))
            } else {
                Brush.verticalGradient(colors.surfaceBtnGradient)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(
                                    elevation = if (colors.isDark) 4.dp else 2.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = 0.14f),
                                    spotColor = Color.Black.copy(alpha = 0.14f)
                                )
                                .clip(CircleShape)
                                .background(activeBg)
                                .border(
                                    width = 0.5.dp,
                                    color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                    shape = CircleShape
                                )
                        } else {
                            Modifier.clip(CircleShape)
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(option)
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.labelPrimary else colors.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
fun OscellionErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = OscellionHigTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.redTint)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ErrorCircleIcon(
            tint = colors.red,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
        )
        Text(
            text = message,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            color = colors.red
        )
    }
}

/**
 * Compact 12-spoke Apple Activity Indicator matching CSS `.apple-spinner-sm`.
 */
@Composable
fun AppleActivityIndicator(
    color: Color = OscellionHigTheme.colors.labelSecondary,
    modifier: Modifier = Modifier.size(20.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AppleSpinner")
    val activeSpoke by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 960, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AppleSpinnerPhase"
    )

    Canvas(modifier = modifier) {
        val spokeCount = 12
        val cx = size.width / 2f
        val cy = size.height / 2f
        val strokeW = (size.minDimension * 0.10f).coerceAtLeast(1.5f)
        val innerR = size.minDimension * 0.25f
        val outerR = size.minDimension * 0.45f

        for (i in 0 until spokeCount) {
            val angleDeg = i * 30f
            val distanceBehind = ((activeSpoke - i) % spokeCount + spokeCount) % spokeCount
            val alpha = (1f - (distanceBehind / spokeCount) * 0.86f).coerceIn(0.14f, 1f)
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawLine(
                    color = color.copy(alpha = alpha),
                    start = Offset(cx, cy - innerR),
                    end = Offset(cx, cy - outerR),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/* ============================================================================
 * 5. INTERACTIVE DD / MM / YYYY TACTILE WHEEL DATE PICKER SHEET
 * ============================================================================ */

@Composable
fun DobWheelPickerSheetOverlay(
    visible: Boolean,
    initialDate: LocalDate,
    minYear: Int = 1920,
    maxYear: Int = remember { LocalDate.now().year },
    soundEnabled: Boolean,
    soundEngine: TactileWheelSoundEngine,
    onToggleSound: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val colors = OscellionHigTheme.colors

    var draftYear by remember(visible, initialDate) {
        mutableIntStateOf(initialDate.year.coerceIn(minYear, maxYear))
    }
    var draftMonth by remember(visible, initialDate) {
        mutableIntStateOf(initialDate.monthValue.coerceIn(1, 12))
    }
    var draftDay by remember(visible, initialDate) {
        mutableIntStateOf(initialDate.dayOfMonth)
    }

    val maxDaysInDraftMonth = remember(draftMonth, draftYear) {
        try {
            YearMonth.of(draftYear, draftMonth).lengthOfMonth()
        } catch (_: Exception) {
            31
        }
    }

    LaunchedEffect(maxDaysInDraftMonth) {
        if (draftDay > maxDaysInDraftMonth) {
            draftDay = maxDaysInDraftMonth
        }
    }

    val safeDay = draftDay.coerceIn(1, maxDaysInDraftMonth)
    val previewDate = remember(draftYear, draftMonth, safeDay) {
        try {
            LocalDate.of(draftYear, draftMonth, safeDay)
        } catch (_: Exception) {
            LocalDate.of(2007, 8, 21)
        }
    }
    val previewAge = remember(previewDate) {
        try {
            Period.between(previewDate, LocalDate.now()).years.coerceAtLeast(0)
        } catch (_: Exception) {
            19
        }
    }
    val formattedPreview = remember(previewDate) {
        previewDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))
    }
    val leapHint = remember(draftMonth, draftYear) {
        if (draftMonth == 2 && Year.isLeap(draftYear.toLong())) "Leap year (29 days)" else ""
    }

    val dayValues = remember(maxDaysInDraftMonth) {
        (1..maxDaysInDraftMonth).map { it.toString().padStart(2, '0') }
    }
    val monthValues = remember {
        (1..12).map { it.toString().padStart(2, '0') }
    }
    val yearValues = remember(minYear, maxYear) {
        (minYear..maxYear).map { it.toString().padStart(4, '0') }
    }

    OscellionBottomSheetOverlay(
        visible = visible,
        onDismiss = onDismiss,
        horizontalPadding = 16.dp
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // Sheet Header (Title + Sound Toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Select Birthday",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = colors.labelPrimary
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(colors.tonalBtnGradient))
                    .border(0.5.dp, colors.tonalBtnSpecular, CircleShape)
                    .clickable(onClick = onToggleSound),
                contentAlignment = Alignment.Center
            ) {
                SoundGlyphIcon(
                    enabled = soundEnabled,
                    tint = colors.labelSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // DD / MM / YYYY Column Headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DD",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = colors.labelTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(68.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            Text(
                text = "MM",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = colors.labelTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(68.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            Text(
                text = "YYYY",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = colors.labelTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(116.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Three Minimalist 3-Row Tactile Wheels with Subtle Apple Center Selection Band
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(308.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.fillQuaternary)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DobWheelColumn(
                    values = dayValues,
                    selectedIndex = safeDay - 1,
                    loop = true,
                    width = 68.dp,
                    contentLabel = "Day",
                    soundEnabled = soundEnabled,
                    soundEngine = soundEngine,
                    onSelectedIndexChange = { idx -> draftDay = idx + 1 }
                )

                Text(
                    text = "/",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.labelPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(20.dp)
                )

                DobWheelColumn(
                    values = monthValues,
                    selectedIndex = draftMonth - 1,
                    loop = true,
                    width = 68.dp,
                    contentLabel = "Month",
                    soundEnabled = soundEnabled,
                    soundEngine = soundEngine,
                    onSelectedIndexChange = { idx -> draftMonth = idx + 1 }
                )

                Text(
                    text = "/",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.labelPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(20.dp)
                )

                DobWheelColumn(
                    values = yearValues,
                    selectedIndex = (draftYear - minYear).coerceIn(0, yearValues.lastIndex),
                    loop = false,
                    width = 116.dp,
                    contentLabel = "Year",
                    soundEnabled = soundEnabled,
                    soundEngine = soundEngine,
                    onSelectedIndexChange = { idx -> draftYear = minYear + idx }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = formattedPreview,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.labelSecondary
        )
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val eligible = previewAge >= 13
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (eligible) colors.greenTint else colors.redTint)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (eligible) "$previewAge yrs · Verified 13+" else "$previewAge yrs · Must be 13+",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (eligible) colors.greenText else colors.red
                )
            }
            if (leapHint.isNotEmpty()) {
                Text(
                    text = leapHint,
                    fontSize = 11.5.sp,
                    color = colors.labelTertiary
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Drag, hold arrows, or double-tap any number to type",
            fontSize = 11.sp,
            color = colors.labelTertiary
        )

        Spacer(modifier = Modifier.height(16.dp))

        OscellionPillPrimaryButton(
            text = "Done",
            onClick = { onConfirm(previewDate) }
        )
        Spacer(modifier = Modifier.height(4.dp))
        OscellionPillPlainButton(
            text = "Cancel",
            onClick = onDismiss
        )
    }
}

/**
 * Single vertical tactile wheel column replicating the 3-row minimalist clock picker:
 * - Smooth vertical drag with momentum snap
 * - Seamless circular wrap for Day/Month, elastic rubber-band bounds for Year
 * - Up/Down stepper arrows (tap & press-and-hold repeat)
 * - Double-tap center row for inline numeric typing
 * - Haptic + optional ToneGenerator tick feedback on each integer boundary
 */
@Composable
private fun DobWheelColumn(
    values: List<String>,
    selectedIndex: Int,
    loop: Boolean,
    width: Dp,
    contentLabel: String,
    soundEnabled: Boolean,
    soundEngine: TactileWheelSoundEngine,
    onSelectedIndexChange: (Int) -> Unit
) {
    val colors = OscellionHigTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val rowHeightDp = 52.dp
    val rowHeightPx = with(density) { rowHeightDp.toPx() }
    val wheelHeightDp = rowHeightDp * 3

    val pos = remember { Animatable(selectedIndex.toFloat()) }
    var targetStepPos by remember { mutableIntStateOf(selectedIndex) }
    var lastReportedIdx by remember { mutableIntStateOf(selectedIndex) }
    var isEditing by remember { mutableStateOf(false) }
    var editBuffer by remember { mutableStateOf(TextFieldValue("")) }
    val editFocusRequester = remember { FocusRequester() }

    fun normalizeIdx(raw: Int): Int {
        val len = values.size
        if (len == 0) return 0
        return if (loop) ((raw % len) + len) % len else raw.coerceIn(0, len - 1)
    }

    fun emitIndexChangeIfNeeded(currentFloatPos: Float) {
        val idx = normalizeIdx(currentFloatPos.roundToInt())
        if (idx != lastReportedIdx) {
            lastReportedIdx = idx
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            soundEngine.playTick(soundEnabled)
            onSelectedIndexChange(idx)
        }
    }

    // Keep wheel synchronized when parent clamps day (e.g., 31 -> 28 in Feb)
    LaunchedEffect(selectedIndex, values.size) {
        val clamped = selectedIndex.coerceIn(0, (values.size - 1).coerceAtLeast(0))
        if (normalizeIdx(pos.value.roundToInt()) != clamped) {
            lastReportedIdx = clamped
            targetStepPos = clamped
            pos.animateTo(
                targetValue = clamped.toFloat(),
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
    }

    fun stepBy(delta: Int, durationMs: Int = 165) {
        isEditing = false
        scope.launch {
            val base = if (pos.isRunning) targetStepPos else pos.value.roundToInt()
            var target = base + delta
            if (!loop) {
                target = target.coerceIn(0, (values.size - 1).coerceAtLeast(0))
            }
            targetStepPos = target
            pos.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
            ) {
                emitIndexChangeIfNeeded(value)
            }
            if (loop) {
                val normalized = normalizeIdx(pos.value.roundToInt())
                targetStepPos = normalized
                pos.snapTo(normalized.toFloat())
            }
            emitIndexChangeIfNeeded(pos.value)
        }
    }

    fun startInlineEdit() {
        if (values.isEmpty()) return
        val currentText = values[normalizeIdx(pos.value.roundToInt())]
        editBuffer = TextFieldValue(currentText, selection = TextRange(0, currentText.length))
        isEditing = true
    }

    fun commitInlineEdit() {
        if (!isEditing) return
        isEditing = false
        val parsed = editBuffer.text.trim().toIntOrNull()
        if (parsed != null && values.isNotEmpty()) {
            val minVal = values.first().toIntOrNull() ?: 1
            val maxVal = values.last().toIntOrNull() ?: values.size
            val clampedVal = parsed.coerceIn(minVal, maxVal)
            val targetIdx = (clampedVal - minVal).coerceIn(0, values.lastIndex)
            soundEngine.playConfirm(soundEnabled)
            scope.launch {
                targetStepPos = targetIdx
                pos.animateTo(
                    targetValue = targetIdx.toFloat(),
                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                )
                lastReportedIdx = targetIdx
                onSelectedIndexChange(targetIdx)
            }
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            delay(40)
            try {
                editFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Focus safely skipped if sheet dismissed
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        RepeatingWheelArrowButton(
            up = true,
            contentDescription = "Previous $contentLabel",
            onStep = { rapid -> stepBy(-1, if (rapid) 95 else 165) }
        )

        // 3-Row Minimalist Wheel Viewport
        Box(
            modifier = Modifier
                .width(width)
                .height(wheelHeightDp)
                .clip(RoundedCornerShape(14.dp))
                .clipToBounds()
                .pointerInput(values.size, loop, rowHeightPx) {
                    if (isEditing) return@pointerInput
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val offsetFromCenter = tapOffset.y - (size.height / 2f)
                            when {
                                offsetFromCenter < -rowHeightPx * 0.34f -> stepBy(-1, 210)
                                offsetFromCenter > rowHeightPx * 0.34f -> stepBy(1, 210)
                            }
                        },
                        onDoubleTap = { tapOffset ->
                            val offsetFromCenter = tapOffset.y - (size.height / 2f)
                            if (abs(offsetFromCenter) <= rowHeightPx * 0.45f) {
                                startInlineEdit()
                            }
                        }
                    )
                }
                .pointerInput(values.size, loop, rowHeightPx) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            if (isEditing) commitInlineEdit()
                            velocityTracker.resetTracking()
                            scope.launch { pos.stop() }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            var deltaItems = -dragAmount / rowHeightPx
                            if (!loop && values.isNotEmpty()) {
                                val maxIdx = (values.size - 1).toFloat()
                                if (pos.value < 0f || pos.value > maxIdx) {
                                    deltaItems *= 0.28f
                                }
                            }
                            val nextPos = pos.value + deltaItems
                            scope.launch {
                                pos.snapTo(nextPos)
                                emitIndexChangeIfNeeded(nextPos)
                            }
                        },
                        onDragEnd = {
                            val vyPxPerSec = velocityTracker.calculateVelocity().y
                            val itemsPerSec = -vyPxPerSec / rowHeightPx
                            val momentumItems = (itemsPerSec * 0.18f).coerceIn(-12f, 12f)
                            var target = (pos.value + momentumItems).roundToInt()
                            if (!loop && values.isNotEmpty()) {
                                target = target.coerceIn(0, values.size - 1)
                            }
                            val distance = abs(target - pos.value)
                            val durationMs = (180 + distance * 46f).roundToInt().coerceIn(180, 500)
                            targetStepPos = target
                            scope.launch {
                                pos.animateTo(
                                    targetValue = target.toFloat(),
                                    animationSpec = tween(durationMs, easing = FastOutSlowInEasing)
                                ) {
                                    emitIndexChangeIfNeeded(value)
                                }
                                if (loop) {
                                    val normalized = normalizeIdx(pos.value.roundToInt())
                                    targetStepPos = normalized
                                    pos.snapTo(normalized.toFloat())
                                }
                                emitIndexChangeIfNeeded(pos.value)
                            }
                        },
                        onDragCancel = {
                            val target = if (!loop && values.isNotEmpty()) {
                                pos.value.roundToInt().coerceIn(0, values.size - 1)
                            } else {
                                pos.value.roundToInt()
                            }
                            scope.launch {
                                pos.animateTo(target.toFloat(), tween(200))
                                emitIndexChangeIfNeeded(pos.value)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val len = values.size
            if (len > 0) {
                val centerInt = pos.value.roundToInt()
                val delta = pos.value - centerInt

                listOf(-2, -1, 0, 1, 2).forEach { slotOffset ->
                    val logicalIdx = centerInt + slotOffset
                    val outOfBounds = !loop && (logicalIdx < 0 || logicalIdx >= len)
                    val hidingCenterForEdit = isEditing && slotOffset == 0
                    if (!outOfBounds && !hidingCenterForEdit) {
                        val valueIdx = normalizeIdx(logicalIdx)
                        val dist = slotOffset - delta
                        val absDist = abs(dist)
                        val yOffsetPx = (dist * rowHeightPx).roundToInt()
                        val opacity = if (absDist <= 1f) {
                            1f - absDist.pow(0.72f) * 0.84f
                        } else {
                            val edgeT = ((absDist - 1f) / 0.65f).coerceIn(0f, 1f)
                            0.16f * (1f - edgeT)
                        }
                        val itemScale = 1f - absDist.coerceIn(0f, 1f) * 0.04f

                        Text(
                            text = values[valueIdx],
                            fontSize = 31.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.8).sp,
                            color = colors.labelPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(0, yOffsetPx) }
                                .graphicsLayer {
                                    alpha = opacity
                                    scaleX = itemScale
                                    scaleY = itemScale
                                }
                        )
                    }
                }
            }

            if (isEditing) {
                val maxDigits = values.firstOrNull()?.length ?: 2
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bgElevated)
                        .border(1.5.dp, colors.accent, RoundedCornerShape(10.dp))
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = editBuffer,
                        onValueChange = { next ->
                            val digits = next.text.filter { it.isDigit() }.take(maxDigits)
                            editBuffer = next.copy(text = digits)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.8).sp,
                            color = colors.labelPrimary,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { commitInlineEdit() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(editFocusRequester)
                    )
                }
            }
        }

        RepeatingWheelArrowButton(
            up = false,
            contentDescription = "Next $contentLabel",
            onStep = { rapid -> stepBy(1, if (rapid) 95 else 165) }
        )
    }
}

@Composable
private fun RepeatingWheelArrowButton(
    up: Boolean,
    contentDescription: String,
    onStep: (rapid: Boolean) -> Unit
) {
    val colors = OscellionHigTheme.colors
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "WheelArrowScale"
    )

    Box(
        modifier = Modifier
            .size(32.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (pressed) colors.fillQuaternary else Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onStep(false)
                        val repeatJob = scope.launch {
                            delay(380L)
                            while (isActive) {
                                onStep(true)
                                delay(95L)
                            }
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            repeatJob.cancel()
                            pressed = false
                        }
                    }
                )
            }
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        ChevronVerticalIcon(
            up = up,
            tint = if (pressed) colors.labelPrimary else colors.labelTertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}

/* ============================================================================
 * 6. GEOMETRIC MACOS AVATAR, EMBLEM & ZERO-DEPENDENCY VECTOR GLYPHS
 * ============================================================================ */

@Composable
fun MacOSGeometricAvatar(
    palette: AvatarPalette,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val center = Offset(r, r)

        drawCircle(
            brush = Brush.verticalGradient(listOf(palette.start, palette.end)),
            radius = r,
            center = center
        )

        val clipCircle = Path().apply {
            addOval(Rect(0f, 0f, this@Canvas.size.width, this@Canvas.size.height))
        }
        val silhouetteBrush = Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFD5D9E0))
        )

        clipPath(clipCircle) {
            drawCircle(
                brush = silhouetteBrush,
                radius = r * (95f / 256f),
                center = Offset(r, r * (165f / 256f))
            )
            drawCircle(
                brush = silhouetteBrush,
                radius = r * (250f / 256f),
                center = Offset(r, r * (530f / 256f))
            )
        }

        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = r - 0.75.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
fun OscellionAppEmblem(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colors = OscellionHigTheme.colors
    val gradient = if (colors.isDark) {
        listOf(Color(0xFF3A3A3E), Color(0xFF1E1E21))
    } else {
        listOf(Color(0xFF2D2D31), Color(0xFF111113))
    }
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .size(size)
            .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.20f))
            .clip(shape)
            .background(Brush.verticalGradient(gradient))
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.46f)) {
            val stroke = 2.4.dp.toPx()
            val c = Offset(this.size.width * 0.48f, this.size.height * 0.48f)
            val rad = this.size.minDimension * 0.32f
            drawCircle(color = Color.White, radius = rad, center = c, style = Stroke(stroke))
            drawLine(
                color = Color.White,
                start = Offset(c.x + rad * 0.72f, c.y + rad * 0.72f),
                end = Offset(this.size.width * 0.86f, this.size.height * 0.86f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ChevronLeftIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val p = Path().apply {
            moveTo(size.width * 0.65f, size.height * 0.20f)
            lineTo(size.width * 0.35f, size.height * 0.50f)
            lineTo(size.width * 0.65f, size.height * 0.80f)
        }
        drawPath(p, tint, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CloseCrossIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.9.dp.toPx()
        drawLine(
            tint,
            Offset(size.width * 0.2f, size.height * 0.2f),
            Offset(size.width * 0.8f, size.height * 0.8f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            tint,
            Offset(size.width * 0.8f, size.height * 0.2f),
            Offset(size.width * 0.2f, size.height * 0.8f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CameraGlyphIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.5.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.08f, size.height * 0.26f),
            size = Size(size.width * 0.84f, size.height * 0.58f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(sw)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.17f,
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            style = Stroke(sw)
        )
    }
}

@Composable
fun ReplayIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.7.dp.toPx()
        drawArc(
            color = tint,
            startAngle = -50f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
            size = Size(size.width * 0.72f, size.height * 0.72f),
            style = Stroke(sw, cap = StrokeCap.Round)
        )
        val arrow = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.14f)
            lineTo(size.width * 0.16f, size.height * 0.42f)
            lineTo(size.width * 0.44f, size.height * 0.42f)
        }
        drawPath(arrow, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SoundGlyphIcon(enabled: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.7.dp.toPx()
        val speaker = Path().apply {
            moveTo(size.width * 0.12f, size.height * 0.38f)
            lineTo(size.width * 0.30f, size.height * 0.38f)
            lineTo(size.width * 0.50f, size.height * 0.20f)
            lineTo(size.width * 0.50f, size.height * 0.80f)
            lineTo(size.width * 0.30f, size.height * 0.62f)
            lineTo(size.width * 0.12f, size.height * 0.62f)
            close()
        }
        drawPath(speaker, tint, style = Stroke(sw, join = StrokeJoin.Round))

        if (enabled) {
            drawArc(
                tint, -45f, 90f, false,
                topLeft = Offset(size.width * 0.44f, size.height * 0.30f),
                size = Size(size.width * 0.32f, size.height * 0.40f),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
            drawArc(
                tint, -45f, 90f, false,
                topLeft = Offset(size.width * 0.46f, size.height * 0.18f),
                size = Size(size.width * 0.46f, size.height * 0.64f),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        } else {
            drawLine(
                tint,
                Offset(size.width * 0.66f, size.height * 0.36f),
                Offset(size.width * 0.90f, size.height * 0.64f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            drawLine(
                tint,
                Offset(size.width * 0.90f, size.height * 0.36f),
                Offset(size.width * 0.66f, size.height * 0.64f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ThemeSymbolIcon(isDark: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.6.dp.toPx()
        if (isDark) {
            drawCircle(tint, radius = size.minDimension * 0.22f, style = Stroke(sw))
            for (angle in 0 until 360 step 45) {
                rotate(angle.toFloat()) {
                    drawLine(
                        tint,
                        Offset(size.width / 2f, size.height * 0.08f),
                        Offset(size.width / 2f, size.height * 0.18f),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
            }
        } else {
            drawArc(
                color = tint,
                startAngle = 35f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(size.width * 0.16f, size.height * 0.16f),
                size = Size(size.width * 0.68f, size.height * 0.68f),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun VerifiedSealIcon(accentColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = accentColor, radius = size.minDimension * 0.46f)
        val p = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.68f)
            lineTo(size.width * 0.74f, size.height * 0.34f)
        }
        drawPath(p, Color.White, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun GoogleGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.19f
        val inset = sw / 2f
        val arcSize = Size(size.width - sw, size.height - sw)
        val topLeft = Offset(inset, inset)

        drawArc(Color(0xFFEA4335), -145f, 98f, false, topLeft, arcSize, style = Stroke(sw))
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, topLeft, arcSize, style = Stroke(sw))
        drawArc(Color(0xFF34A853), 42f, 103f, false, topLeft, arcSize, style = Stroke(sw))
        drawArc(Color(0xFF4285F4), -8f, 52f, false, topLeft, arcSize, style = Stroke(sw))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun LockGlyphIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.6.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.16f, size.height * 0.45f),
            size = Size(size.width * 0.68f, size.height * 0.44f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = Stroke(sw)
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.30f, size.height * 0.14f),
            size = Size(size.width * 0.40f, size.height * 0.48f),
            style = Stroke(sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CheckGlyphIcon(
    tint: Color,
    strokeWidth: Dp = 2.4.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val p = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.54f)
            lineTo(size.width * 0.40f, size.height * 0.78f)
            lineTo(size.width * 0.86f, size.height * 0.24f)
        }
        drawPath(
            path = p,
            color = tint,
            style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun CheckCircleOutlineIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.8.dp.toPx()
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.42f,
            style = Stroke(sw)
        )
        val p = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.45f, size.height * 0.68f)
            lineTo(size.width * 0.74f, size.height * 0.34f)
        }
        drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CalendarGlyphIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.6.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.12f, size.height * 0.20f),
            size = Size(size.width * 0.76f, size.height * 0.68f),
            cornerRadius = CornerRadius(2.2.dp.toPx(), 2.2.dp.toPx()),
            style = Stroke(sw)
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.12f, size.height * 0.44f),
            end = Offset(size.width * 0.88f, size.height * 0.44f),
            strokeWidth = sw
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.34f, size.height * 0.10f),
            end = Offset(size.width * 0.34f, size.height * 0.28f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.66f, size.height * 0.10f),
            end = Offset(size.width * 0.66f, size.height * 0.28f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ChevronVerticalIcon(up: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val p = Path().apply {
            if (up) {
                moveTo(size.width * 0.20f, size.height * 0.64f)
                lineTo(size.width * 0.50f, size.height * 0.32f)
                lineTo(size.width * 0.80f, size.height * 0.64f)
            } else {
                moveTo(size.width * 0.20f, size.height * 0.36f)
                lineTo(size.width * 0.50f, size.height * 0.68f)
                lineTo(size.width * 0.80f, size.height * 0.36f)
            }
        }
        drawPath(
            path = p,
            color = tint,
            style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ErrorCircleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = 1.7.dp.toPx()
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.44f,
            style = Stroke(sw)
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.50f, size.height * 0.28f),
            end = Offset(size.width * 0.50f, size.height * 0.54f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tint,
            radius = 1.dp.toPx(),
            center = Offset(size.width * 0.50f, size.height * 0.70f)
        )
    }
}
