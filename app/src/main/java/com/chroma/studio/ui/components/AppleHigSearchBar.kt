package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Design tokens matching the tactile borderless Apple HIG search capsule aesthetic.
 */
private object HigSearchTokens {
    val LabelPrimary = Color(0xFF1D1D1F)
    val LabelSecondary = Color(0x9E3C3C43) // rgba(60, 60, 67, 0.62)
    val LabelTertiary = Color(0x5C3C3C43)  // rgba(60, 60, 67, 0.36)
    val LabelSubtle = Color(0x703C3C43)    // rgba(60, 60, 67, 0.44)
    val FillQuaternary = Color(0x14747480) // rgba(116, 116, 128, 0.08)

    // Dark theme overrides preserving legibility when rendered over dark surfaces
    val DarkLabelPrimary = Color(0xFFF5F5F7)
    val DarkLabelSecondary = Color(0x9EEBEBF5)
    val DarkLabelTertiary = Color(0x66EBEBF5)
    val DarkLabelSubtle = Color(0x80EBEBF5)
    val DarkFillQuaternary = Color(0x24787880)

    val SystemBlue = Color(0xFF007AFF)
    val SystemBlueBright = Color(0xFF2191FF)
    val ListeningBlue = Color(0xFF3B82F6)
    val ListeningIndigo = Color(0xFF6366F1)
    val ListeningIconTint = Color(0xFF5E5CE6)

    // Capsule Idle vs Focused Surfaces (Light)
    val CapsuleIdleTop = Color(0xFFF6F6FA)
    val CapsuleIdleBottom = Color(0xFFEFEFF5)
    val CapsuleFocusTop = Color(0xFFFFFFFF)
    val CapsuleFocusBottom = Color(0xFFFAFAFE)

    // Capsule Idle vs Focused Surfaces (Dark)
    val DarkCapsuleIdleTop = Color(0xFF1E1E24)
    val DarkCapsuleIdleBottom = Color(0xFF16161B)
    val DarkCapsuleFocusTop = Color(0xFF26262F)
    val DarkCapsuleFocusBottom = Color(0xFF1C1C23)

    // Horizon Glow Palette
    val HorizonCyan = Color(0xFF38BDF8)
    val HorizonBlue = Color(0xFF4285F4)
    val HorizonSky = Color(0xFF60A5FA)
    val HorizonSkyBright = Color(0xFF93C5FD)
    val HorizonViolet = Color(0xFF8B5CF6)
    val HorizonPurple = Color(0xFF7C5CFF)
    val HorizonLavender = Color(0xFFA78BFA)

    // Motion Curves
    val SpringCurve = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val SpringBounce = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)

    val CapsuleHeight = 54.dp
    val MaxCapsuleWidth = 460.dp
}

/**
 * Built-in crisp stroke icon variants for suggestions (requires zero external icon dependencies).
 */
enum class HigSuggestionIcon {
    Search, Book, Sliders, Sun, Note, Calendar, Music, Image, Bolt
}

/**
 * Model representing an item inside the floating Spotlight-style suggestions sheet.
 */
data class HigSearchSuggestion(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: HigSuggestionIcon = HigSuggestionIcon.Search,
    val isPrimary: Boolean = false,
    val queryValue: String? = null
)

/**
 * Default curated Spotlight-inspired suggestion catalog.
 */
val DefaultHigSuggestions: List<HigSearchSuggestion> = listOf(
    HigSearchSuggestion("design-hig", "Human Interface Guidelines", "Design & Typography", "Docs", HigSuggestionIcon.Book),
    HigSearchSuggestion("system-display", "Display & Brightness", "System Settings", "Settings", HigSuggestionIcon.Sliders),
    HigSearchSuggestion("weather-now", "Local Weather Forecast", "Hourly & 10-Day Outlook", "Weather", HigSuggestionIcon.Sun),
    HigSearchSuggestion("notes-quick", "New Quick Note", "Create in Notes", "Action", HigSuggestionIcon.Note),
    HigSearchSuggestion("calendar-today", "Today’s Schedule", "Calendar Events", "Calendar", HigSuggestionIcon.Calendar),
    HigSearchSuggestion("music-focus", "Ambient Focus Mix", "Spatial Audio Playlist", "Music", HigSuggestionIcon.Music),
    HigSearchSuggestion("photos-recent", "Recent Captures", "Photos Library", "Photos", HigSuggestionIcon.Image),
    HigSearchSuggestion("shortcuts-focus", "Toggle Focus Mode", "Run Shortcut", "Shortcut", HigSuggestionIcon.Bolt)
)

/**
 * Standalone, tactile borderless Apple HIG–inspired Search Bar with an animated feathered
 * bottom horizon glow, ambient floor light reflection, pointer-tracking specular sheen,
 * inline checkmark submit confirmation, animated voice mode, and floating suggestions sheet.
 */
@Composable
fun AppleHigSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    listeningPlaceholder: String = "Listening…",
    isListening: Boolean = false,
    onListeningChange: (Boolean) -> Unit = {},
    suggestionCatalog: List<HigSearchSuggestion> = DefaultHigSuggestions,
    showSuggestions: Boolean = true,
    onSuggestionSelected: ((HigSearchSuggestion) -> Unit)? = null,
    isDark: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChange: (Boolean) -> Unit = {}
) {
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    var isFocused by remember { mutableStateOf(false) }
    var isSuggestionsOpen by remember { mutableStateOf(false) }
    var isPointerActive by remember { mutableStateOf(false) }
    var isConfirmed by remember { mutableStateOf(false) }
    var capsuleWidthPx by remember { mutableIntStateOf(0) }

    val capsuleInteractionSource = remember { MutableInteractionSource() }
    val isCapsulePressed by capsuleInteractionSource.collectIsPressedAsState()

    val hasQuery = query.isNotEmpty()
    val trimmedQuery = query.trim()

    val labelPrimary = if (isDark) HigSearchTokens.DarkLabelPrimary else HigSearchTokens.LabelPrimary
    val labelSecondary = if (isDark) HigSearchTokens.DarkLabelSecondary else HigSearchTokens.LabelSecondary
    val labelTertiary = if (isDark) HigSearchTokens.DarkLabelTertiary else HigSearchTokens.LabelTertiary
    val idleTop = if (isDark) HigSearchTokens.DarkCapsuleIdleTop else HigSearchTokens.CapsuleIdleTop
    val idleBottom = if (isDark) HigSearchTokens.DarkCapsuleIdleBottom else HigSearchTokens.CapsuleIdleBottom
    val focusTop = if (isDark) HigSearchTokens.DarkCapsuleFocusTop else HigSearchTokens.CapsuleFocusTop
    val focusBottom = if (isDark) HigSearchTokens.DarkCapsuleFocusBottom else HigSearchTokens.CapsuleFocusBottom

    // Spring-damped optical physics state updated at display refresh rate
    var targetPointerFraction by remember { mutableFloatStateOf(0.5f) }
    var currentPointerFraction by remember { mutableFloatStateOf(0.5f) }
    var typingEnergy by remember { mutableFloatStateOf(0f) }
    var voiceLevel by remember { mutableFloatStateOf(0f) }
    var horizonClock by remember { mutableFloatStateOf(0f) }

    // Submit luminous sweep & spring press pulse animations
    val submitSweepProgress = remember { Animatable(0f) }
    val submitPulseScale = remember { Animatable(1f) }

    // Smooth optical animation loop (60/120fps) for seamless velocity changes & light decay
    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        var voicePhase = 0f
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                // Smoothly accelerate the liquid-light horizon during listening without phase jumps
                val speedMultiplier = when {
                    isListening -> 2.45f
                    hasQuery -> 1.18f
                    isFocused -> 1.08f
                    else -> 1.0f
                }
                horizonClock += dt * speedMultiplier

                // Smooth pointer sheen tracking
                val pointerLerp = (1f - (1f - 0.14f).pow(dt * 60f))
                currentPointerFraction += (targetPointerFraction - currentPointerFraction) * pointerLerp

                // Natural exponential decay of keystroke energy
                val decayFactor = 0.90.pow((dt * 60f).toDouble()).toFloat()
                typingEnergy *= decayFactor
                if (typingEnergy < 0.002f) typingEnergy = 0f

                // Multi-harmonic organic voice envelope while listening
                if (isListening) {
                    voicePhase += dt * 5.7f
                    val organicWave = (
                        0.42f +
                            sin(voicePhase) * 0.24f +
                            sin(voicePhase * 2.3f + 1.1f) * 0.18f +
                            cos(voicePhase * 3.7f) * 0.10f
                        ).coerceIn(0.08f, 1f)
                    voiceLevel += (organicWave - voiceLevel) * (dt * 12f).coerceAtMost(1f)
                } else {
                    val voiceDecay = 0.86.pow((dt * 60f).toDouble()).toFloat()
                    voiceLevel *= voiceDecay
                    if (voiceLevel < 0.002f) voiceLevel = 0f
                }
            }
        }
    }

    // Build filtered Spotlight-style suggestions when typing
    val filteredSuggestions = remember(trimmedQuery, suggestionCatalog) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            val qLower = trimmedQuery.lowercase()
            val matches = suggestionCatalog.filter { item ->
                item.title.lowercase().contains(qLower) ||
                    item.subtitle.lowercase().contains(qLower) ||
                    item.category.lowercase().contains(qLower)
            }.take(4)

            buildList {
                add(
                    HigSearchSuggestion(
                        id = "search-query-dynamic",
                        title = "Search “$trimmedQuery”",
                        subtitle = "Search All Results",
                        category = "Search",
                        icon = HigSuggestionIcon.Search,
                        isPrimary = true,
                        queryValue = trimmedQuery
                    )
                )
                addAll(matches)
            }
        }
    }

    // Automatically stop listening if the user begins typing
    LaunchedEffect(hasQuery) {
        if (hasQuery && isListening) {
            onListeningChange(false)
        }
    }

    // Plays the subtle iridescent sweep, spring pulse, and brief inline checkmark confirmation
    fun triggerSubmitFeedback() {
        typingEnergy = (typingEnergy + 0.95f).coerceAtMost(1f)
        coroutineScope.launch {
            submitSweepProgress.snapTo(0f)
            submitSweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 780,
                    easing = CubicBezierEasing(0.25f, 0.9f, 0.35f, 1f)
                )
            )
            submitSweepProgress.snapTo(0f)
        }
        coroutineScope.launch {
            submitPulseScale.animateTo(0.992f, tween(140, easing = HigSearchTokens.SpringCurve))
            submitPulseScale.animateTo(1f, tween(280, easing = HigSearchTokens.SpringCurve))
        }
        coroutineScope.launch {
            isConfirmed = true
            delay(1100L)
            isConfirmed = false
        }
    }

    fun executeSubmit(queryToSubmit: String) {
        val clean = queryToSubmit.trim()
        if (clean.isEmpty()) return
        if (isListening) onListeningChange(false)
        isSuggestionsOpen = false
        triggerSubmitFeedback()
        keyboardController?.hide()
        onSearch(clean)
    }

    // Animated visual state transitions
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = HigSearchTokens.SpringCurve),
        label = "focusProgress"
    )
    val specularAlpha by animateFloatAsState(
        targetValue = if (isFocused || isPointerActive) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "specularAlpha"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isCapsulePressed && !isFocused) 0.992f else 1f,
        animationSpec = tween(durationMillis = 180, easing = HigSearchTokens.SpringCurve),
        label = "pressScale"
    )
    val focusLiftY by animateDpAsState(
        targetValue = if (isFocused) (-0.5).dp else 0.dp,
        animationSpec = tween(durationMillis = 280, easing = HigSearchTokens.SpringCurve),
        label = "focusLiftY"
    )
    val waveHeightDp by animateDpAsState(
        targetValue = when {
            isListening -> 48.dp + (voiceLevel * 14f).dp
            hasQuery -> 46.dp
            isFocused -> 44.dp
            else -> 38.dp
        },
        animationSpec = tween(durationMillis = 380, easing = HigSearchTokens.SpringCurve),
        label = "waveHeight"
    )
    val searchIconTint by animateColorAsState(
        targetValue = when {
            isListening -> HigSearchTokens.ListeningIconTint
            isFocused -> HigSearchTokens.SystemBlue
            else -> labelSecondary
        },
        animationSpec = tween(durationMillis = 240),
        label = "searchIconTint"
    )
    val searchIconScale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = tween(durationMillis = 260, easing = HigSearchTokens.SpringBounce),
        label = "searchIconScale"
    )
    val placeholderColor by animateColorAsState(
        targetValue = if (isFocused) labelTertiary else labelSecondary,
        animationSpec = tween(durationMillis = 220),
        label = "placeholderColor"
    )

    val pointerShiftPx = with(density) { ((currentPointerFraction - 0.5f) * 2f * 18.dp.toPx()) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = HigSearchTokens.MaxCapsuleWidth)
    ) {
        // 1. Soft Diffused Ambient Floor Light Reflection cast beneath the capsule
        AmbientFloorGlow(
            isFocused = isFocused,
            isListening = isListening,
            typingEnergy = typingEnergy,
            voiceLevel = voiceLevel,
            pointerShiftPx = pointerShiftPx,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(42.dp)
                .offset(y = 14.dp)
        )

        // 2. Main Tactile Borderless Capsule
        val totalScale = pressScale * submitPulseScale.value
        val capsuleSurfaceTop = lerp(idleTop, focusTop, focusProgress)
        val capsuleSurfaceBottom = lerp(idleBottom, focusBottom, focusProgress)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HigSearchTokens.CapsuleHeight)
                .offset(y = focusLiftY)
                .scale(totalScale)
                .onGloballyPositioned { coords ->
                    capsuleWidthPx = coords.size.width
                }
                // Soft focus System Blue halo outside clip (soft shadow handled by AmbientFloorGlow + Modifier.shadow)
                .drawBehind {
                    if (focusProgress > 0.01f) {
                        val haloStroke = 3.dp.toPx()
                        drawRoundRect(
                            color = HigSearchTokens.SystemBlue.copy(alpha = 0.12f * focusProgress),
                            topLeft = Offset(-haloStroke / 2f, -haloStroke / 2f),
                            size = Size(size.width + haloStroke, size.height + haloStroke),
                            cornerRadius = CornerRadius(
                                (size.height + haloStroke) / 2f,
                                (size.height + haloStroke) / 2f
                            ),
                            style = Stroke(width = haloStroke)
                        )
                    }
                }
                .shadow(
                    elevation = lerp(3.dp, 14.dp, focusProgress),
                    shape = CircleShape,
                    ambientColor = if (isFocused) HigSearchTokens.SystemBlue.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.08f),
                    spotColor = if (isFocused) HigSearchTokens.SystemBlue.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.10f),
                    clip = false
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(capsuleSurfaceTop, capsuleSurfaceBottom)
                    )
                )
                // Non-consuming pointer/touch tracker for the top specular glass sheen
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull()
                            when (event.type) {
                                PointerEventType.Move,
                                PointerEventType.Press,
                                PointerEventType.Enter -> {
                                    if (change != null && size.width > 0) {
                                        targetPointerFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        isPointerActive = true
                                    }
                                }
                                PointerEventType.Release,
                                PointerEventType.Exit -> {
                                    targetPointerFraction = 0.5f
                                    isPointerActive = false
                                }
                            }
                        }
                    }
                }
                .clickable(
                    interactionSource = capsuleInteractionSource,
                    indication = null
                ) {
                    focusRequester.requestFocus()
                },
            contentAlignment = Alignment.Center
        ) {
            // 2a. Blended Feathered Animated Horizon Glow Layer across full pill (zero internal clip seams)
            HorizonGlowLayer(
                clockSeconds = horizonClock,
                waveHeight = waveHeightDp,
                isFocused = isFocused,
                hasQuery = hasQuery,
                isListening = isListening,
                typingEnergy = typingEnergy,
                voiceLevel = voiceLevel,
                pointerShiftPx = pointerShiftPx,
                modifier = Modifier.fillMaxSize()
            )

            // 2b. Pointer-Tracking Top Specular Glass Sheen + Submit Iridescent Sweep + Inner Rim Highlights
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Top Specular Glass Sheen tracking pointer horizontally
                if (specularAlpha > 0.01f) {
                    val sheenCenterX = w * currentPointerFraction
                    val sheenRadius = 115.dp.toPx().coerceAtLeast(1f)
                    val sheenHighlight = if (isDark) Color.White.copy(alpha = 0.16f * specularAlpha) else Color.White.copy(alpha = 0.82f * specularAlpha)
                    val sheenMid = if (isDark) Color.White.copy(alpha = 0.05f * specularAlpha) else Color.White.copy(alpha = 0.16f * specularAlpha)
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to sheenHighlight,
                            0.48f to sheenMid,
                            1.0f to Color.Transparent,
                            center = Offset(sheenCenterX, 0f),
                            radius = sheenRadius
                        )
                    )
                }

                // Luminous Diagonal Submit Sweep Pass
                val sweep = submitSweepProgress.value
                if (sweep > 0.001f && sweep < 0.999f) {
                    val sweepAlpha = when {
                        sweep < 0.2f -> sweep / 0.2f
                        sweep > 0.85f -> (1f - sweep) / 0.15f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val sweepWidth = w * 0.7f
                    val startX = (-sweepWidth) + (w + sweepWidth * 2f) * sweep
                    drawRect(
                        brush = Brush.linearGradient(
                            0.0f to Color.Transparent,
                            0.35f to HigSearchTokens.HorizonCyan.copy(alpha = 0.22f * sweepAlpha),
                            0.55f to HigSearchTokens.HorizonViolet.copy(alpha = 0.24f * sweepAlpha),
                            1.0f to Color.Transparent,
                            start = Offset(startX, 0f),
                            end = Offset(startX + sweepWidth, h * 0.45f)
                        )
                    )
                }

                // Crisp Top Inner Glass Rim & Seamless Bottom Luminous Rim
                val insetStroke = 1.dp.toPx()
                val topRimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.96f)
                val bottomRimColor = if (isDark) {
                    HigSearchTokens.HorizonSkyBright.copy(alpha = 0.08f + focusProgress * 0.08f)
                } else {
                    lerp(
                        Color.White.copy(alpha = 0.20f),
                        HigSearchTokens.HorizonSkyBright.copy(alpha = 0.16f),
                        focusProgress
                    )
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to topRimColor,
                        0.32f to Color.Transparent,
                        0.80f to Color.Transparent,
                        1.0f to bottomRimColor
                    ),
                    topLeft = Offset(insetStroke / 2f, insetStroke / 2f),
                    size = Size(w - insetStroke, h - insetStroke),
                    cornerRadius = CornerRadius((h - insetStroke) / 2f, (h - insetStroke) / 2f),
                    style = Stroke(width = insetStroke)
                )
            }

            // 2c. Foreground Interactive Row (Search Icon, Text Field, Clear Button, Mic / Submit)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Magnifying Glass Icon
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .scale(searchIconScale),
                    contentAlignment = Alignment.Center
                ) {
                    HigVectorIcon(
                        icon = HigSuggestionIcon.Search,
                        tint = searchIconTint,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Borderless Single-Line Search Text Input
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (isListening) listeningPlaceholder else placeholder,
                            color = placeholderColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.012).em,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BasicTextField(
                        value = query,
                        onValueChange = { updated ->
                            isConfirmed = false
                            typingEnergy = (typingEnergy + 0.42f).coerceAtMost(1f)
                            onQueryChange(updated)
                            if (showSuggestions) {
                                isSuggestionsOpen = updated.trim().isNotEmpty()
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = labelPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.012).em
                        ),
                        cursorBrush = SolidColor(HigSearchTokens.SystemBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { executeSubmit(query) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focusState ->
                                isFocused = focusState.isFocused
                                onFocusChange(focusState.isFocused)
                                if (focusState.isFocused && showSuggestions && query.trim().isNotEmpty()) {
                                    isSuggestionsOpen = true
                                } else if (!focusState.isFocused) {
                                    isSuggestionsOpen = false
                                }
                            }
                            .semantics {
                                contentDescription = placeholder
                            }
                    )
                }

                // Trailing Cluster: Animated Clear Button + Crossfading Mic / Submit Action
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    // Smoothly Expanding Clear Button (in layout flow so long queries never overlap it)
                    val clearWidth by animateDpAsState(
                        targetValue = if (hasQuery) 22.dp else 0.dp,
                        animationSpec = tween(240, easing = HigSearchTokens.SpringCurve),
                        label = "clearWidth"
                    )
                    val clearMarginEnd by animateDpAsState(
                        targetValue = if (hasQuery) 7.dp else 0.dp,
                        animationSpec = tween(240, easing = HigSearchTokens.SpringCurve),
                        label = "clearMargin"
                    )
                    val clearScale by animateFloatAsState(
                        targetValue = if (hasQuery) 1f else 0.55f,
                        animationSpec = tween(260, easing = HigSearchTokens.SpringBounce),
                        label = "clearScale"
                    )
                    val clearAlpha by animateFloatAsState(
                        targetValue = if (hasQuery) 1f else 0f,
                        animationSpec = tween(180),
                        label = "clearAlpha"
                    )

                    if (clearWidth > 0.5.dp) {
                        val clearInteraction = remember { MutableInteractionSource() }
                        val clearPressed by clearInteraction.collectIsPressedAsState()
                        val clearTapScale by animateFloatAsState(
                            targetValue = if (clearPressed) 0.88f else 1f,
                            animationSpec = tween(120),
                            label = "clearTapScale"
                        )

                        Box(
                            modifier = Modifier
                                .padding(end = clearMarginEnd)
                                .size(width = clearWidth, height = 22.dp)
                                .graphicsLayer {
                                    scaleX = clearScale * clearTapScale
                                    scaleY = clearScale * clearTapScale
                                    alpha = clearAlpha
                                }
                                .clip(CircleShape)
                                .background(if (isDark) Color(0x4DEBEBF5) else Color(0x3D3C3C43))
                                .clickable(
                                    enabled = hasQuery,
                                    interactionSource = clearInteraction,
                                    indication = null,
                                    role = Role.Button
                                ) {
                                    isConfirmed = false
                                    onQueryChange("")
                                    isSuggestionsOpen = false
                                    focusRequester.requestFocus()
                                }
                                .semantics { contentDescription = "Clear search" },
                            contentAlignment = Alignment.Center
                        ) {
                            ClearXIcon(modifier = Modifier.size(10.dp))
                        }
                    }

                    // Primary 34.dp Trailing Action Slot (Crossfades smoothly between Mic and Submit)
                    PrimaryActionSlot(
                        hasQuery = hasQuery,
                        isListening = isListening,
                        isConfirmed = isConfirmed,
                        micTint = labelSecondary,
                        onToggleVoice = {
                            val nextListening = !isListening
                            if (nextListening) {
                                isSuggestionsOpen = false
                                focusRequester.requestFocus()
                            }
                            onListeningChange(nextListening)
                        },
                        onSubmit = { executeSubmit(query) }
                    )
                }
            }
        }

        // 3. Floating Apple Spotlight–Style Suggestions Sheet (Hidden at rest)
        val shouldShowPopup = showSuggestions && isSuggestionsOpen && filteredSuggestions.isNotEmpty()
        if (shouldShowPopup && capsuleWidthPx > 0) {
            val popupOffsetY = with(density) { (HigSearchTokens.CapsuleHeight + 10.dp).roundToPx() }
            val sheetWidthDp = with(density) { capsuleWidthPx.toDp() }

            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { isSuggestionsOpen = false },
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    clippingEnabled = false
                )
            ) {
                SpotlightSuggestionsSheet(
                    query = trimmedQuery,
                    suggestions = filteredSuggestions,
                    width = sheetWidthDp,
                    isDark = isDark,
                    onSelect = { item ->
                        val resolvedText = if (item.isPrimary) (item.queryValue ?: trimmedQuery) else item.title
                        onQueryChange(resolvedText)
                        isSuggestionsOpen = false
                        onSuggestionSelected?.invoke(item)
                        executeSubmit(resolvedText)
                    }
                )
            }
        }
    }
}

/**
 * Soft diffused light spill cast beneath the capsule onto the pure white canvas.
 */
@Composable
private fun AmbientFloorGlow(
    isFocused: Boolean,
    isListening: Boolean,
    typingEnergy: Float,
    voiceLevel: Float,
    pointerShiftPx: Float,
    modifier: Modifier = Modifier
) {
    val baseOpacity by animateFloatAsState(
        targetValue = when {
            isListening -> 0.62f
            isFocused -> 0.46f
            else -> 0.26f
        },
        animationSpec = tween(380, easing = HigSearchTokens.SpringCurve),
        label = "floorGlowOpacity"
    )
    val effectiveAlpha = (baseOpacity + typingEnergy * 0.22f + voiceLevel * 0.34f).coerceIn(0f, 0.96f)
    val scaleY = 1f + voiceLevel * 0.35f

    Canvas(
        modifier = modifier.graphicsLayer {
            translationX = pointerShiftPx * 0.45f
            this.scaleY = scaleY
            alpha = effectiveAlpha
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Layered wide Gaussian-falloff radial ellipses kept strictly within Canvas bounds to avoid edge clipping
        drawSoftEllipse(
            center = Offset(w * 0.28f, h * 0.46f),
            radiusX = w * 0.26f,
            radiusY = h * 0.44f,
            coreColor = HigSearchTokens.HorizonCyan.copy(alpha = 0.24f)
        )
        drawSoftEllipse(
            center = Offset(w * 0.50f, h * 0.48f),
            radiusX = w * 0.34f,
            radiusY = h * 0.46f,
            coreColor = HigSearchTokens.HorizonBlue.copy(alpha = 0.28f)
        )
        drawSoftEllipse(
            center = Offset(w * 0.72f, h * 0.46f),
            radiusX = w * 0.26f,
            radiusY = h * 0.44f,
            coreColor = HigSearchTokens.HorizonViolet.copy(alpha = 0.24f)
        )
    }
}

/**
 * Feathered multi-layer animated liquid-light horizon drawn inside the bottom curve of the capsule.
 * Uses CompositingStrategy.Offscreen + smooth multi-stop DstIn masks across the full pill bounds so
 * there are never tile seams, horizontal rect lines, or abrupt corner clip artifacts.
 */
@Composable
private fun HorizonGlowLayer(
    clockSeconds: Float,
    waveHeight: Dp,
    isFocused: Boolean,
    hasQuery: Boolean,
    isListening: Boolean,
    typingEnergy: Float,
    voiceLevel: Float,
    pointerShiftPx: Float,
    modifier: Modifier = Modifier
) {
    val stateAlpha by animateFloatAsState(
        targetValue = when {
            isListening || hasQuery -> 1f
            isFocused -> 0.98f
            else -> 0.84f
        },
        animationSpec = tween(420, easing = HigSearchTokens.SpringCurve),
        label = "horizonAlpha"
    )
    val layerAlpha = (stateAlpha + typingEnergy * 0.14f).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
            alpha = layerAlpha
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val waveHeightPx = waveHeight.toPx().coerceIn(h * 0.52f, h * 1.15f)
        val verticalSpread = (waveHeightPx / h).coerceIn(0.65f, 1.12f)
        val parallaxX = pointerShiftPx * 0.30f

        // 1. Single Seamless Tiled Horizon Gradient (no multiple tiled rects -> zero Skia sub-pixel seams)
        val ribbonPhase = (clockSeconds / 8.5f) % 1f
        val ribbonStartX = -ribbonPhase * w + parallaxX
        val ribbonColors = listOf(
            HigSearchTokens.HorizonBlue.copy(alpha = 0.44f),
            HigSearchTokens.HorizonCyan.copy(alpha = 0.54f),
            HigSearchTokens.HorizonViolet.copy(alpha = 0.44f),
            HigSearchTokens.HorizonSky.copy(alpha = 0.50f),
            HigSearchTokens.HorizonBlue.copy(alpha = 0.44f)
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = ribbonColors,
                start = Offset(ribbonStartX, h),
                end = Offset(ribbonStartX + w, h),
                tileMode = TileMode.Repeated
            ),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )

        // 2. Three Organic Undulating Diffused Light Orbs (softly feathered over bottom half)
        val orb1Progress = (1f - cos((clockSeconds / 6.2f) * PI.toFloat())) * 0.5f
        val orb1CenterX = w * (0.20f + orb1Progress * 0.32f) + parallaxX
        val orb1CenterY = h - 3.dp.toPx() - sin(orb1Progress * PI.toFloat()) * 3.dp.toPx()
        val orb1Scale = 0.96f + sin(orb1Progress * PI.toFloat()) * 0.16f
        drawSoftEllipse(
            center = Offset(orb1CenterX, orb1CenterY),
            radiusX = (w * 0.34f) * orb1Scale,
            radiusY = (h * 0.58f) * orb1Scale,
            coreColor = HigSearchTokens.HorizonCyan.copy(alpha = 0.62f),
            midColor = HigSearchTokens.HorizonBlue.copy(alpha = 0.30f)
        )

        val orb2Progress = (1f - cos((clockSeconds / 7.6f) * PI.toFloat())) * 0.5f
        val orb2CenterX = w * (0.62f - orb2Progress * 0.30f) + parallaxX
        val orb2CenterY = h - 3.dp.toPx() - sin(orb2Progress * PI.toFloat()) * 4.dp.toPx()
        val orb2Scale = 0.94f + sin(orb2Progress * PI.toFloat()) * 0.18f
        drawSoftEllipse(
            center = Offset(orb2CenterX, orb2CenterY),
            radiusX = (w * 0.36f) * orb2Scale,
            radiusY = (h * 0.62f) * orb2Scale,
            coreColor = HigSearchTokens.HorizonBlue.copy(alpha = 0.66f),
            midColor = HigSearchTokens.HorizonPurple.copy(alpha = 0.36f)
        )

        val orb3Progress = (1f - cos((clockSeconds / 5.4f) * PI.toFloat())) * 0.5f
        val orb3CenterX = w * (0.80f - orb3Progress * 0.32f) + parallaxX
        val orb3CenterY = h - 3.dp.toPx() - sin(orb3Progress * PI.toFloat()) * 3.dp.toPx()
        val orb3Scale = 0.94f + sin(orb3Progress * PI.toFloat()) * 0.18f
        drawSoftEllipse(
            center = Offset(orb3CenterX, orb3CenterY),
            radiusX = (w * 0.32f) * orb3Scale,
            radiusY = (h * 0.58f) * orb3Scale,
            coreColor = HigSearchTokens.HorizonLavender.copy(alpha = 0.52f),
            midColor = HigSearchTokens.HorizonCyan.copy(alpha = 0.28f)
        )

        // 3. Luminous Soft Inner Horizon Core right along the bottom edge
        val coreShimmer = (sin((clockSeconds / 4.8f) * PI.toFloat() * 2f) + 1f) * 0.5f
        val coreHeight = (10.dp.toPx() + typingEnergy * 3.dp.toPx() + voiceLevel * 5.dp.toPx())
        val coreAlpha = (0.68f + typingEnergy * 0.22f + voiceLevel * 0.22f).coerceIn(0f, 1f)
        val coreShiftX = (coreShimmer - 0.5f) * w * 0.14f + parallaxX * 0.5f

        drawSoftEllipse(
            center = Offset(w * 0.5f + coreShiftX, h - 1.dp.toPx()),
            radiusX = w * (0.46f + coreShimmer * 0.04f),
            radiusY = coreHeight,
            coreColor = HigSearchTokens.HorizonSkyBright.copy(alpha = 0.86f * coreAlpha),
            midColor = HigSearchTokens.HorizonCyan.copy(alpha = 0.54f * coreAlpha)
        )

        // 4. Full-Capsule Vertical Feathering Mask (silky exponential ease-in from upper third to bottom rim)
        val fadeStart = (1f - 0.72f * verticalSpread).coerceIn(0.16f, 0.42f)
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Transparent,
                fadeStart to Color.Transparent,
                (fadeStart + (1f - fadeStart) * 0.24f) to Color.Black.copy(alpha = 0.04f),
                (fadeStart + (1f - fadeStart) * 0.48f) to Color.Black.copy(alpha = 0.18f),
                (fadeStart + (1f - fadeStart) * 0.72f) to Color.Black.copy(alpha = 0.48f),
                (fadeStart + (1f - fadeStart) * 0.88f) to Color.Black.copy(alpha = 0.80f),
                1.00f to Color.Black
            ),
            blendMode = BlendMode.DstIn
        )

        // 5. Gentle Full-Span Horizontal Feather (eliminates sharp left/right cutoff next to icons)
        drawRect(
            brush = Brush.horizontalGradient(
                0.00f to Color.Black.copy(alpha = 0.34f),
                0.10f to Color.Black.copy(alpha = 0.78f),
                0.22f to Color.Black,
                0.78f to Color.Black,
                0.90f to Color.Black.copy(alpha = 0.78f),
                1.00f to Color.Black.copy(alpha = 0.34f)
            ),
            blendMode = BlendMode.DstIn
        )
    }
}

/**
 * Helper to draw a silky, multi-stop Gaussian-approximated elliptical light orb on Canvas.
 */
private fun DrawScope.drawSoftEllipse(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    coreColor: Color,
    midColor: Color = coreColor.copy(alpha = coreColor.alpha * 0.52f)
) {
    val safeRx = radiusX.coerceAtLeast(1f)
    val safeRy = radiusY.coerceAtLeast(1f)
    scale(
        scaleX = 1f,
        scaleY = safeRy / safeRx,
        pivot = center
    ) {
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to coreColor,
                0.22f to coreColor.copy(alpha = coreColor.alpha * 0.72f),
                0.45f to midColor,
                0.70f to midColor.copy(alpha = midColor.alpha * 0.24f),
                0.88f to midColor.copy(alpha = midColor.alpha * 0.05f),
                1.00f to Color.Transparent,
                center = center,
                radius = safeRx
            ),
            radius = safeRx,
            center = center
        )
    }
}

/**
 * Trailing 34.dp primary action slot that crossfades & rotates smoothly between
 * the Voice Dictation button (with 4-bar animated equalizer) and the System Blue Submit button
 * (with inline arrow-to-checkmark morph).
 */
@Composable
private fun PrimaryActionSlot(
    hasQuery: Boolean,
    isListening: Boolean,
    isConfirmed: Boolean,
    micTint: Color,
    onToggleVoice: () -> Unit,
    onSubmit: () -> Unit
) {
    val micAlpha by animateFloatAsState(
        targetValue = if (hasQuery) 0f else 1f,
        animationSpec = tween(220),
        label = "micAlpha"
    )
    val micScale by animateFloatAsState(
        targetValue = if (hasQuery) 0.72f else 1f,
        animationSpec = tween(280, easing = HigSearchTokens.SpringBounce),
        label = "micScale"
    )
    val micRotation by animateFloatAsState(
        targetValue = if (hasQuery) -14f else 0f,
        animationSpec = tween(280, easing = HigSearchTokens.SpringBounce),
        label = "micRotation"
    )

    val submitAlpha by animateFloatAsState(
        targetValue = if (hasQuery) 1f else 0f,
        animationSpec = tween(220),
        label = "submitAlpha"
    )
    val submitScale by animateFloatAsState(
        targetValue = if (hasQuery) 1f else 0.72f,
        animationSpec = tween(280, easing = HigSearchTokens.SpringBounce),
        label = "submitScale"
    )
    val submitRotation by animateFloatAsState(
        targetValue = if (hasQuery) 0f else 14f,
        animationSpec = tween(280, easing = HigSearchTokens.SpringBounce),
        label = "submitRotation"
    )

    // Voice pulse ring & 4-bar audio equalizer animation
    val voiceTransition = rememberInfiniteTransition(label = "voiceEqualizer")
    val pulseProgress by voiceTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "micPulseRing"
    )
    val bar1 by voiceTransition.animateFloat(
        initialValue = 5f, targetValue = 15f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar1"
    )
    val bar2 by voiceTransition.animateFloat(
        initialValue = 13f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(560, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar2"
    )
    val bar3 by voiceTransition.animateFloat(
        initialValue = 6f, targetValue = 15f,
        animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar3"
    )
    val bar4 by voiceTransition.animateFloat(
        initialValue = 14f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar4"
    )

    Box(
        modifier = Modifier.size(34.dp),
        contentAlignment = Alignment.Center
    ) {
        // Voice Dictation Button
        val micInteraction = remember { MutableInteractionSource() }
        val micPressed by micInteraction.collectIsPressedAsState()
        val micTapScale by animateFloatAsState(
            targetValue = if (micPressed) 0.90f else 1f,
            animationSpec = tween(120),
            label = "micTapScale"
        )

        Box(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    alpha = micAlpha
                    scaleX = micScale * micTapScale
                    scaleY = micScale * micTapScale
                    rotationZ = micRotation
                }
                .drawBehind {
                    if (isListening && !hasQuery) {
                        val ringRadius = (size.minDimension / 2f) + (7.dp.toPx() * pulseProgress)
                        drawCircle(
                            color = HigSearchTokens.ListeningIndigo.copy(alpha = 0.36f * (1f - pulseProgress)),
                            radius = ringRadius
                        )
                    }
                }
                .clip(CircleShape)
                .background(
                    brush = if (isListening) {
                        Brush.verticalGradient(
                            colors = listOf(HigSearchTokens.ListeningBlue, HigSearchTokens.ListeningIndigo)
                        )
                    } else {
                        SolidColor(Color.Transparent)
                    }
                )
                .clickable(
                    enabled = !hasQuery,
                    interactionSource = micInteraction,
                    indication = null,
                    role = Role.Button
                ) {
                    onToggleVoice()
                }
                .semantics {
                    contentDescription = if (isListening) "Stop voice search" else "Voice search"
                },
            contentAlignment = Alignment.Center
        ) {
            val iconAlpha by animateFloatAsState(if (isListening) 0f else 1f, tween(200), label = "micIconAlpha")
            val barsAlpha by animateFloatAsState(if (isListening) 1f else 0f, tween(200), label = "barsAlpha")

            // Microphone Icon
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = iconAlpha
                    scaleX = 0.65f + 0.35f * iconAlpha
                    scaleY = 0.65f + 0.35f * iconAlpha
                }
            ) {
                MicIcon(
                    tint = micTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            // 4-Bar Animated Equalizer Waves
            Row(
                modifier = Modifier.graphicsLayer {
                    alpha = barsAlpha
                    scaleX = 0.65f + 0.35f * barsAlpha
                    scaleY = 0.65f + 0.35f * barsAlpha
                },
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(bar1, bar2, bar3, bar4).forEach { barHeight ->
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(barHeight.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }

        // System Blue Submit Button (morphs arrow -> checkmark inline on submit)
        val submitInteraction = remember { MutableInteractionSource() }
        val submitPressed by submitInteraction.collectIsPressedAsState()
        val submitTapScale by animateFloatAsState(
            targetValue = if (submitPressed) 0.90f else 1f,
            animationSpec = tween(120),
            label = "submitTapScale"
        )
        val confirmProgress by animateFloatAsState(
            targetValue = if (isConfirmed) 1f else 0f,
            animationSpec = tween(260, easing = HigSearchTokens.SpringBounce),
            label = "confirmMorph"
        )

        Box(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    alpha = submitAlpha
                    scaleX = submitScale * submitTapScale
                    scaleY = submitScale * submitTapScale
                    rotationZ = submitRotation
                }
                .shadow(
                    elevation = if (hasQuery) 6.dp else 0.dp,
                    shape = CircleShape,
                    ambientColor = HigSearchTokens.SystemBlue.copy(alpha = 0.45f),
                    spotColor = HigSearchTokens.SystemBlue.copy(alpha = 0.50f)
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(HigSearchTokens.SystemBlueBright, HigSearchTokens.SystemBlue)
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.38f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
                .clickable(
                    enabled = hasQuery,
                    interactionSource = submitInteraction,
                    indication = null,
                    role = Role.Button
                ) {
                    onSubmit()
                }
                .semantics { contentDescription = "Submit search" },
            contentAlignment = Alignment.Center
        ) {
            // Up Arrow Icon
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = (1f - confirmProgress).coerceIn(0f, 1f)
                    scaleX = 1f - 0.45f * confirmProgress
                    scaleY = 1f - 0.45f * confirmProgress
                    translationY = -4.dp.toPx() * confirmProgress
                }
            ) {
                ArrowUpIcon(modifier = Modifier.size(16.dp))
            }

            // Inline Confirmation Checkmark Icon
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = confirmProgress.coerceIn(0f, 1f)
                    scaleX = 0.55f + 0.45f * confirmProgress
                    scaleY = 0.55f + 0.45f * confirmProgress
                    rotationZ = -12f * (1f - confirmProgress)
                }
            ) {
                CheckmarkIcon(modifier = Modifier.size(15.dp))
            }
        }
    }
}

/**
 * Floating translucent Spotlight-style suggestions popover anchored cleanly below the capsule.
 */
@Composable
private fun SpotlightSuggestionsSheet(
    query: String,
    suggestions: List<HigSearchSuggestion>,
    width: Dp,
    isDark: Boolean,
    onSelect: (HigSearchSuggestion) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220, easing = HigSearchTokens.SpringCurve)) +
            scaleIn(initialScale = 0.985f, animationSpec = tween(280, easing = HigSearchTokens.SpringCurve)) +
            slideInVertically(initialOffsetY = { -16 }, animationSpec = tween(280, easing = HigSearchTokens.SpringCurve)),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.985f) + slideOutVertically(targetOffsetY = { -12 })
    ) {
        Box(
            modifier = Modifier
                .width(width + 24.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isDark) Color(0xF51C1C22) else Color(0xF5FFFFFF),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.75.dp,
                        color = if (isDark) Color(0x26FFFFFF) else Color(0x1A3C3C43),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    suggestions.forEachIndexed { index, item ->
                        SpotlightSuggestionRow(
                            item = item,
                            query = query,
                            isHighlighted = index == 0,
                            isDark = isDark,
                            onClick = { onSelect(item) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Individual Spotlight suggestion row with blue query substring highlighting and subtle ↵ return hint.
 */
@Composable
private fun SpotlightSuggestionRow(
    item: HigSearchSuggestion,
    query: String,
    isHighlighted: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed) 0.992f else 1f,
        animationSpec = tween(120),
        label = "rowScale"
    )
    val rowBgColor = when {
        isPressed -> HigSearchTokens.SystemBlue.copy(alpha = 0.12f)
        isHighlighted -> HigSearchTokens.SystemBlue.copy(alpha = 0.085f)
        else -> Color.Transparent
    }
    val iconBgColor = if (item.isPrimary || isHighlighted || isPressed) {
        HigSearchTokens.SystemBlue.copy(alpha = 0.12f)
    } else if (isDark) {
        HigSearchTokens.DarkFillQuaternary
    } else {
        HigSearchTokens.FillQuaternary
    }
    val iconTint = if (item.isPrimary || isHighlighted || isPressed) {
        HigSearchTokens.SystemBlue
    } else if (isDark) {
        HigSearchTokens.DarkLabelSecondary
    } else {
        HigSearchTokens.LabelSecondary
    }

    val titleAnnotated = remember(item.title, query, item.isPrimary) {
        if (item.isPrimary || query.isBlank()) {
            AnnotatedString(item.title)
        } else {
            buildHighlightedTitle(item.title, query)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(rowScale)
            .clip(RoundedCornerShape(14.dp))
            .background(rowBgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Rounded-Square Icon Tile
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            HigVectorIcon(
                icon = item.icon,
                tint = iconTint,
                strokeWidth = 1.9.dp,
                modifier = Modifier.size(15.dp)
            )
        }

        // Title & Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleAnnotated,
                color = if (isDark) HigSearchTokens.DarkLabelPrimary else HigSearchTokens.LabelPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                color = if (isDark) Color(0x94EBEBF5) else Color(0x943C3C43),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Category Label & Spotlight Return Indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.category,
                color = if (isDark) HigSearchTokens.DarkLabelSubtle else HigSearchTokens.LabelSubtle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            if (isHighlighted || isPressed) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(HigSearchTokens.SystemBlue.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↵",
                        color = HigSearchTokens.SystemBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Highlights case-insensitive occurrences of [query] inside [title] using System Blue SemiBold.
 */
private fun buildHighlightedTitle(title: String, query: String): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return AnnotatedString(title)

    return buildAnnotatedString {
        append(title)
        val lowerTitle = title.lowercase()
        val lowerQuery = cleanQuery.lowercase()
        var startIndex = 0
        while (startIndex < lowerTitle.length) {
            val matchIndex = lowerTitle.indexOf(lowerQuery, startIndex)
            if (matchIndex < 0) break
            addStyle(
                style = SpanStyle(
                    color = HigSearchTokens.SystemBlue,
                    fontWeight = FontWeight.SemiBold
                ),
                start = matchIndex,
                end = matchIndex + lowerQuery.length
            )
            startIndex = matchIndex + lowerQuery.length
        }
    }
}

// =========================================================================================
// Crisp Custom Vector Icons (Exact geometric match, zero icon dependencies)
// =========================================================================================

@Composable
private fun HigVectorIcon(
    icon: HigSuggestionIcon,
    tint: Color,
    strokeWidth: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (icon) {
            HigSuggestionIcon.Search -> {
                drawCircle(
                    color = tint,
                    radius = 7.5f * u,
                    center = Offset(11f * u, 11f * u),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(16.15f * u, 16.15f * u),
                    end = Offset(20.5f * u, 20.5f * u),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }

            HigSuggestionIcon.Book -> {
                val path = Path().apply {
                    moveTo(4f * u, 19.5f * u)
                    lineTo(4f * u, 4.5f * u)
                    cubicTo(4f * u, 3.1f * u, 5.1f * u, 2f * u, 6.5f * u, 2f * u)
                    lineTo(20f * u, 2f * u)
                    lineTo(20f * u, 22f * u)
                    lineTo(6.5f * u, 22f * u)
                    cubicTo(5.1f * u, 22f * u, 4f * u, 20.9f * u, 4f * u, 19.5f * u)
                    cubicTo(4f * u, 18.1f * u, 5.1f * u, 17f * u, 6.5f * u, 17f * u)
                    lineTo(20f * u, 17f * u)
                }
                drawPath(path, color = tint, style = stroke)
            }

            HigSuggestionIcon.Sliders -> {
                drawLine(tint, Offset(4f * u, 7f * u), Offset(6.8f * u, 7f * u), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(11.2f * u, 7f * u), Offset(20f * u, 7f * u), stroke.width, StrokeCap.Round)
                drawCircle(tint, 2.2f * u, Offset(9f * u, 7f * u), style = stroke)
                drawLine(tint, Offset(4f * u, 17f * u), Offset(12.8f * u, 17f * u), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(17.2f * u, 17f * u), Offset(20f * u, 17f * u), stroke.width, StrokeCap.Round)
                drawCircle(tint, 2.2f * u, Offset(15f * u, 17f * u), style = stroke)
            }

            HigSuggestionIcon.Sun -> {
                drawCircle(tint, 4f * u, Offset(12f * u, 12f * u), style = stroke)
                val rays = listOf(
                    Offset(12f, 2f) to Offset(12f, 4f),
                    Offset(12f, 20f) to Offset(12f, 22f),
                    Offset(2f, 12f) to Offset(4f, 12f),
                    Offset(20f, 12f) to Offset(22f, 12f),
                    Offset(4.93f, 4.93f) to Offset(6.34f, 6.34f),
                    Offset(17.66f, 17.66f) to Offset(19.07f, 19.07f),
                    Offset(6.34f, 17.66f) to Offset(4.93f, 19.07f),
                    Offset(19.07f, 4.93f) to Offset(17.66f, 6.34f)
                )
                rays.forEach { (s, e) ->
                    drawLine(tint, Offset(s.x * u, s.y * u), Offset(e.x * u, e.y * u), stroke.width, StrokeCap.Round)
                }
            }

            HigSuggestionIcon.Note -> {
                val doc = Path().apply {
                    moveTo(14f * u, 2f * u)
                    lineTo(6f * u, 2f * u)
                    quadraticBezierTo(4f * u, 2f * u, 4f * u, 4f * u)
                    lineTo(4f * u, 20f * u)
                    quadraticBezierTo(4f * u, 22f * u, 6f * u, 22f * u)
                    lineTo(18f * u, 22f * u)
                    quadraticBezierTo(20f * u, 22f * u, 20f * u, 20f * u)
                    lineTo(20f * u, 8f * u)
                    close()
                }
                drawPath(doc, tint, style = stroke)
                val fold = Path().apply {
                    moveTo(14f * u, 2f * u)
                    lineTo(14f * u, 8f * u)
                    lineTo(20f * u, 8f * u)
                }
                drawPath(fold, tint, style = stroke)
                drawLine(tint, Offset(8f * u, 13f * u), Offset(16f * u, 13f * u), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 17f * u), Offset(13f * u, 17f * u), stroke.width, StrokeCap.Round)
            }

            HigSuggestionIcon.Calendar -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3f * u, 4f * u),
                    size = Size(18f * u, 18f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u),
                    style = stroke
                )
                drawLine(tint, Offset(8f * u, 2f * u), Offset(8f * u, 6f * u), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(16f * u, 2f * u), Offset(16f * u, 6f * u), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(3f * u, 10f * u), Offset(21f * u, 10f * u), stroke.width, StrokeCap.Round)
            }

            HigSuggestionIcon.Music -> {
                val stem = Path().apply {
                    moveTo(9f * u, 18f * u)
                    lineTo(9f * u, 5f * u)
                    lineTo(21f * u, 3f * u)
                    lineTo(21f * u, 16f * u)
                }
                drawPath(stem, tint, style = stroke)
                drawCircle(tint, 3f * u, Offset(6f * u, 18f * u), style = stroke)
                drawCircle(tint, 3f * u, Offset(18f * u, 16f * u), style = stroke)
            }

            HigSuggestionIcon.Image -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3f * u, 3f * u),
                    size = Size(18f * u, 18f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u),
                    style = stroke
                )
                drawCircle(tint, 1.5f * u, Offset(8.5f * u, 8.5f * u), style = stroke)
                val mountain = Path().apply {
                    moveTo(21f * u, 15f * u)
                    lineTo(16f * u, 10f * u)
                    lineTo(5f * u, 21f * u)
                }
                drawPath(mountain, tint, style = stroke)
            }

            HigSuggestionIcon.Bolt -> {
                val bolt = Path().apply {
                    moveTo(13f * u, 2f * u)
                    lineTo(3f * u, 14f * u)
                    lineTo(12f * u, 14f * u)
                    lineTo(11f * u, 22f * u)
                    lineTo(21f * u, 10f * u)
                    lineTo(12f * u, 10f * u)
                    close()
                }
                drawPath(bolt, tint, style = stroke)
            }
        }
    }
}

@Composable
private fun MicIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2.05.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(9f * u, 2.5f * u),
            size = Size(6f * u, 11f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(5.5f * u, 4f * u),
            size = Size(13f * u, 13f * u),
            style = stroke
        )
        drawLine(tint, Offset(12f * u, 17f * u), Offset(12f * u, 21f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(8.5f * u, 21f * u), Offset(15.5f * u, 21f * u), stroke.width, StrokeCap.Round)
    }
}

@Composable
private fun ClearXIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val sw = 2.8.dp.toPx()
        drawLine(Color.White, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), sw, StrokeCap.Round)
        drawLine(Color.White, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), sw, StrokeCap.Round)
    }
}

@Composable
private fun ArrowUpIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(Color.White, Offset(12f * u, 19f * u), Offset(12f * u, 5f * u), stroke.width, StrokeCap.Round)
        val head = Path().apply {
            moveTo(6f * u, 11f * u)
            lineTo(12f * u, 5f * u)
            lineTo(18f * u, 11f * u)
        }
        drawPath(head, Color.White, style = stroke)
    }
}

@Composable
private fun CheckmarkIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val check = Path().apply {
            moveTo(4.5f * u, 12.5f * u)
            lineTo(9.5f * u, 17.5f * u)
            lineTo(19.5f * u, 6.5f * u)
        }
        drawPath(check, Color.White, style = stroke)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, showSystemUi = true)
@Composable
private fun AppleHigSearchBarPreview() {
    var query by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
                isListening = false
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        AppleHigSearchBar(
            query = query,
            onQueryChange = { query = it },
            onSearch = {},
            isListening = isListening,
            onListeningChange = { isListening = it }
        )
    }
}
