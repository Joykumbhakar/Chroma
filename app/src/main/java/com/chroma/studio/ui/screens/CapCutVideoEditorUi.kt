package com.chroma.studio.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import com.chroma.studio.ui.components.IosDropdownMenu
import com.chroma.studio.ui.components.IosDropdownMenuDivider
import com.chroma.studio.ui.components.IosDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.components.AppleSlider
import com.chroma.studio.ui.components.SmallSwitch
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.DarkPalette
import com.chroma.studio.ui.theme.OscellionPalette
import com.composables.icons.lucide.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================================
// CAPCUT (com.lemon.lvoverseas v19.2.0) REVERSE-ENGINEERED TOKENS & STATE
// ============================================================================
internal object CapCutColors {
    val StageBg = Color(0xFF141414)          // color/2 root stage
    val PlayBarBg = Color(0xFF181818)        // color/knk player control strip
    val DockBg = Color(0xFF1C1C1C)           // color/4 track & dock container
    val DeepSurfaceBg = Color(0xFF151517)    // color/f deep panel
    val CardBg = Color(0xFF242424)           // color/11 export / tile bg
    val ElevatedBg = Color(0xFF272727)       // color/knl elevated button surface
    val CyanAccent = Color(0xFF00CAE0)       // color/kb / color/y0 EditActivity accent
    val CyanAccentPressed = Color(0xFF0099B8)// color/y1
    val OnCyanDark = Color(0xFF090C14)       // color/l+
    val TextPrimary = Color(0xFFFFFFFF)      // color/knr
    val TextSecondary = Color(0xCCFFFFFF)    // color/_2
    val TextMuted = Color(0x7FFFFFFF)        // color/_x
    val TextSubtle = Color(0x66FFFFFF)       // color/_t
    val Hairline = Color(0x1AFFFFFF)         // color/a1
    val HairlineStrong = Color(0x26FFFFFF)   // color/q6
    val AudioTrackTint = Color(0xFF00CAE0)
    val TextTrackTint = Color(0xFFF59E0B)
    val EffectTrackTint = Color(0xFFA855F7)
    val DangerRed = Color(0xFFFF453A)
}

internal val CapCutStudioPalette: OscellionPalette = DarkPalette.copy(
    bg = CapCutColors.StageBg,
    gridLine = Color(0x0DFFFFFF),
    glassBg = CapCutColors.DockBg,
    glassBgHover = CapCutColors.ElevatedBg,
    glassBorder = CapCutColors.Hairline,
    primary = CapCutColors.CyanAccent,
    primaryHover = CapCutColors.CyanAccentPressed,
    onPrimary = CapCutColors.OnCyanDark,
    textMain = CapCutColors.TextPrimary,
    textMuted = CapCutColors.TextMuted,
    isDark = true,
    primaryDark = CapCutColors.CyanAccentPressed,
    colorControlActive = CapCutColors.CyanAccent,
    cardSurface = CapCutColors.CardBg,
    cardSurfaceElevated = CapCutColors.ElevatedBg,
    cardBorder = CapCutColors.HairlineStrong,
    cardBorderSubtle = CapCutColors.Hairline,
    inputBg = CapCutColors.ElevatedBg,
    inputBorder = CapCutColors.HairlineStrong
)

internal enum class CapCutDockMode { ROOT, CLIP_EDIT }

internal enum class CapCutQuickTool(val title: String) {
    NONE(""),
    SPEED("Speed"),
    VOLUME("Volume & Mute"),
    TRANSFORM("Transform & Crop"),
    KEYFRAME("Keyframes & Curve"),
    AI_CUTOUT("Cutout & Bokeh"),
    SLIP("Slide Media Window")
}

internal data class CapCutKeyframeUiState(
    val clipDurationSec: Float = 0f,
    val clipElapsedSec: Float = 0f,
    val keyframes: List<FcpKeyframe> = emptyList(),
    val evaluatedTransform: FcpKeyframe = FcpKeyframe(0f),
    val hasKeyframeAtPlayhead: Boolean = false,
    val hasPrevKeyframe: Boolean = false,
    val hasNextKeyframe: Boolean = false,
    val activeSegmentProgress: Float? = null,
    val activeEasing: KeyframeEasing = KeyframeEasing.EASE_IN_OUT,
    val onPrevKeyframe: () -> Unit = {},
    val onNextKeyframe: () -> Unit = {},
    val onToggleKeyframe: () -> Unit = {},
    val onSelectEasing: (KeyframeEasing) -> Unit = {},
    val onApplyPreset: (KeyframeMotionPreset) -> Unit = {},
    val onClearAllKeyframes: () -> Unit = {}
)

// ============================================================================
// 1. CAPCUT TOP BAR (BaseEditTopBarFragment 0x7f0c052b)
// ============================================================================
@Composable
internal fun CapCutTopBar(
    context: Context,
    clipsCount: Int,
    aspectRatio: FcpAspectRatio,
    selectedRes: String,
    selectedFps: String,
    totalDurationSec: Float,
    isOverOneMinute: Boolean,
    remixedFromAuthorUsername: String?,
    isTemplateRestricted: Boolean = false,
    onSelectAspect: (FcpAspectRatio) -> Unit,
    onSelectExportConfig: (res: String, fps: String) -> Unit,
    onDurationWarningClick: () -> Unit,
    onOpenToolFinder: () -> Unit = {},
    onBackClick: () -> Unit,
    onExportClick: () -> Unit
) {
    var showAspectMenu by remember { mutableStateOf(false) }
    var showExportConfigMenu by remember { mutableStateOf(false) }
    val shortAspect = when (aspectRatio) {
        FcpAspectRatio.VERTICAL_9_16 -> "9:16"
        FcpAspectRatio.SQUARE_1_1 -> "1:1"
        FcpAspectRatio.WIDESCREEN_16_9 -> "16:9"
        FcpAspectRatio.CINEMATIC_21_9 -> "21:9"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CapCutColors.StageBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Close (X), Quick Tool Finder (Search), compact Aspect Ratio pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CapCutColors.CardBg.copy(alpha = 0.65f))
                        .clickable { onBackClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = "Close editor",
                        tint = CapCutColors.TextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (!isTemplateRestricted) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(CapCutColors.CardBg.copy(alpha = 0.65f))
                            .clickable { onOpenToolFinder() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Search,
                            contentDescription = "Find editor tool",
                            tint = CapCutColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box {
                        Row(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(CapCutColors.CardBg)
                                .border(0.6.dp, CapCutColors.Hairline, RoundedCornerShape(9.dp))
                                .clickable { showAspectMenu = true }
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = shortAspect,
                                color = CapCutColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Lucide.ChevronDown,
                                contentDescription = "Aspect ratio",
                                tint = CapCutColors.TextMuted,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        IosDropdownMenu(
                            expanded = showAspectMenu,
                            onDismissRequest = { showAspectMenu = false },
                            alignment = Alignment.TopStart,
                            minWidth = 176.dp,
                            darkOverride = true
                        ) {
                            FcpAspectRatio.entries.forEachIndexed { idx, mode ->
                                IosDropdownMenuItem(
                                    text = mode.label,
                                    isSelected = mode == aspectRatio,
                                    accentColor = CapCutColors.CyanAccent,
                                    darkOverride = true,
                                    onClick = {
                                        showAspectMenu = false
                                        onSelectAspect(mode)
                                    }
                                )
                                if (idx < FcpAspectRatio.entries.lastIndex) {
                                    IosDropdownMenuDivider(darkOverride = true)
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                            .border(0.6.dp, CapCutColors.CyanAccent.copy(alpha = 0.40f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Template",
                            color = CapCutColors.CyanAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (isOverOneMinute) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFF9500).copy(alpha = 0.16f))
                            .clickable(onClick = onDurationWarningClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.TriangleAlert,
                            contentDescription = "Duration warning",
                            tint = Color(0xFFFF9500),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = ">1m",
                            color = Color(0xFFFF9500),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Right: CapCut Resolution dropdown chip (cl_go_to_export_config) + Cyan Export CTA pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(CapCutColors.CardBg)
                            .border(0.6.dp, CapCutColors.Hairline, RoundedCornerShape(9.dp))
                            .clickable {
                                SoundManager.playTap(context)
                                showExportConfigMenu = true
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = selectedRes,
                            color = CapCutColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = selectedFps.replace(" FPS", ""),
                            color = CapCutColors.CyanAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Lucide.ChevronDown,
                            contentDescription = "Export quality settings",
                            tint = CapCutColors.TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }

                    IosDropdownMenu(
                        expanded = showExportConfigMenu,
                        onDismissRequest = { showExportConfigMenu = false },
                        minWidth = 232.dp,
                        maxWidth = 250.dp,
                        darkOverride = true
                    ) {
                        Column(
                            modifier = Modifier
                                .width(226.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Resolution",
                                color = CapCutColors.TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("720p", "1080p", "4K").forEach { res ->
                                    val active = res == selectedRes
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (active) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                                            .clickable { onSelectExportConfig(res, selectedFps) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = res,
                                            color = if (active) CapCutColors.OnCyanDark else CapCutColors.TextPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Frame Rate",
                                color = CapCutColors.TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("24 FPS", "30 FPS", "60 FPS").forEach { fps ->
                                    val active = fps == selectedFps
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (active) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                                            .clickable { onSelectExportConfig(selectedRes, fps) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = fps.replace(" FPS", ""),
                                            color = if (active) CapCutColors.OnCyanDark else CapCutColors.TextPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            val baseMbps = when (selectedRes) {
                                "720p" -> 4.5f
                                "4K" -> 28f
                                else -> 12f
                            }
                            val fpsFactor = when {
                                selectedFps.contains("60") -> 1.35f
                                selectedFps.contains("24") -> 0.9f
                                else -> 1f
                            }
                            val estMb = ((baseMbps * fpsFactor + 0.192f) * totalDurationSec.coerceAtLeast(1f)) / 8f
                            Text(
                                text = "Est. size: ${"%.1f".format(estMb)} MB · $selectedRes / $selectedFps",
                                color = CapCutColors.TextMuted,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // CapCut Cyan Export Button (clean rounded pill, high-contrast label)
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CapCutColors.CyanAccent)
                        .clickable { onExportClick() }
                        .padding(horizontal = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Export",
                        color = CapCutColors.OnCyanDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (remixedFromAuthorUsername != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                    .border(0.5.dp, CapCutColors.CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Lucide.Sparkles,
                    contentDescription = "Remix",
                    tint = CapCutColors.CyanAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Remixing Flash from @$remixedFromAuthorUsername",
                    color = CapCutColors.CyanAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline)
    }
}

// ============================================================================
// 2. CAPCUT PLAYER CONTROL BAR (BaseEditPlayerControlFragment 0x7f0c1106)
// ============================================================================
@Composable
internal fun CapCutPlayerControlBar(
    currentTimeSecProvider: () -> Float,
    totalDurationSec: Float,
    isPlaying: Boolean,
    isAutoReplay: Boolean,
    undoEmpty: Boolean,
    redoEmpty: Boolean,
    isFullscreen: Boolean,
    canAddKeyframe: Boolean = false,
    hasKeyframeAtPlayhead: Boolean = false,
    keyframeCount: Int = 0,
    hasPrevKeyframe: Boolean = false,
    hasNextKeyframe: Boolean = false,
    onPrevKeyframe: () -> Unit = {},
    onNextKeyframe: () -> Unit = {},
    onStepFrame: (forward: Boolean) -> Unit = {},
    onPlayToggle: () -> Unit,
    onAutoReplayToggle: () -> Unit,
    onToggleKeyframe: () -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(CapCutColors.PlayBarBg)
    ) {
        HorizontalDivider(
            modifier = Modifier.align(Alignment.TopCenter),
            thickness = 0.5.dp,
            color = CapCutColors.Hairline
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Fullscreen Preview + subtle Loop toggle (matching CapCut left expand icon)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleFullscreen() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Maximize2,
                        contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen Preview",
                        tint = if (isFullscreen) CapCutColors.CyanAccent else CapCutColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onAutoReplayToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Repeat,
                        contentDescription = "Loop playback",
                        tint = if (isAutoReplay) CapCutColors.CyanAccent else CapCutColors.TextMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(13.5.dp)
                    )
                }
            }

            // Right: Keyframe Stepper (< ◇ >), Undo, Redo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canAddKeyframe) {
                    if (hasPrevKeyframe || hasNextKeyframe) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = hasPrevKeyframe) { onPrevKeyframe() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronLeft,
                                contentDescription = "Previous keyframe",
                                tint = if (hasPrevKeyframe) CapCutColors.TextPrimary else CapCutColors.TextMuted.copy(alpha = 0.28f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .widthIn(min = 28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleKeyframe() }
                            .padding(horizontal = if (keyframeCount > 0) 6.dp else 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val diamondColor = when {
                            hasKeyframeAtPlayhead -> Color(0xFFFFD60A)
                            keyframeCount > 0 -> CapCutColors.CyanAccent
                            else -> CapCutColors.TextPrimary
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .rotate(45f)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (hasKeyframeAtPlayhead) diamondColor else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = diamondColor,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                            if (keyframeCount > 0) {
                                Text(
                                    text = "$keyframeCount",
                                    color = diamondColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (hasPrevKeyframe || hasNextKeyframe) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = hasNextKeyframe) { onNextKeyframe() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = "Next keyframe",
                                tint = if (hasNextKeyframe) CapCutColors.TextPrimary else CapCutColors.TextMuted.copy(alpha = 0.28f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !undoEmpty) { onUndo() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Undo,
                        contentDescription = "Undo",
                        tint = if (undoEmpty) CapCutColors.TextMuted.copy(alpha = 0.30f) else CapCutColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !redoEmpty) { onRedo() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Redo,
                        contentDescription = "Redo",
                        tint = if (redoEmpty) CapCutColors.TextMuted.copy(alpha = 0.30f) else CapCutColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Center-pinned Frame-Step (-1f) + Play/Pause + Frame-Step (+1f) cluster
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onStepFrame(false) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.SkipBack,
                    contentDescription = "Previous frame",
                    tint = CapCutColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CapCutColors.ElevatedBg)
                    .border(0.6.dp, CapCutColors.HairlineStrong, CircleShape)
                    .clickable { onPlayToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = CapCutColors.TextPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onStepFrame(true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.SkipForward,
                    contentDescription = "Next frame",
                    tint = CapCutColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = 0.5.dp,
            color = CapCutColors.Hairline
        )
    }
}

// ============================================================================
// 2b. FULLSCREEN PREVIEW TRANSPORT BAR (0x7f0c0528 vsPanelFullScreen)
// ============================================================================
@Composable
internal fun CapCutFullscreenTransportBar(
    currentTimeSecProvider: () -> Float,
    totalDurationSec: Float,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    onScrubStart: () -> Unit,
    onScrubSec: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val curTime = currentTimeSecProvider().coerceIn(0f, totalDurationSec.coerceAtLeast(0.1f))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.65f))
            .border(0.5.dp, CapCutColors.HairlineStrong, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(CapCutColors.ElevatedBg)
                .clickable { onPlayToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }

        Text(
            text = capCutShortTime(curTime),
            color = Color.White,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )

        Slider(
            value = curTime,
            onValueChange = {
                onScrubStart()
                onScrubSec(it)
            },
            onValueChangeFinished = {
                onScrubEnd(currentTimeSecProvider())
            },
            valueRange = 0f..totalDurationSec.coerceAtLeast(0.1f),
            colors = SliderDefaults.colors(
                thumbColor = CapCutColors.CyanAccent,
                activeTrackColor = CapCutColors.CyanAccent,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
        )

        Text(
            text = capCutShortTime(totalDurationSec),
            color = CapCutColors.TextMuted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CapCutColors.ElevatedBg)
                .clickable { onExitFullscreen() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.X,
                contentDescription = "Exit Fullscreen",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

// ============================================================================
// 3. CAPCUT MULTI-TRACK CENTER-PLAYHEAD TIMELINE (0x7f0c052d)
// ============================================================================
@Composable
internal fun CapCutMultiTrackTimeline(
    state: FcpTimelineState,
    actions: FcpTimelineActions,
    textLayers: List<FcpTextLayer>,
    selectedTextLayerId: String?,
    selectedClip: FcpClip?,
    isClipEditMode: Boolean = false,
    isTemplateRestricted: Boolean = false,
    isOriginalMuted: Boolean,
    coverBitmap: Bitmap?,
    currentTimeSecProvider: () -> Float,
    onToggleMuteOriginal: () -> Unit,
    onOpenCoverOrCanvas: () -> Unit,
    onExtractAudio: () -> Unit,
    onOpenTextTab: (layerId: String?) -> Unit,
    onTextTrimStart: () -> Unit,
    onUpdateTextLayer: (FcpTextLayer) -> Unit,
    onOpenEffectsTab: () -> Unit,
    onOpenColorTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val decodedWaveformPeaks = rememberAudioWaveformPeaks(context, state.customAudio?.uri)
    val timelineScrollState = rememberScrollState()
    val isUserDraggingScroll by timelineScrollState.interactionSource.collectIsDraggedAsState()

    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var draggingClipId by remember { mutableStateOf<String?>(null) }
    var dragCumulativeOffsetPx by remember { mutableFloatStateOf(0f) }
    var programmaticScrollLock by remember { mutableStateOf(false) }
    var userInteractingTimeline by remember { mutableStateOf(false) }
    var isUserTrimming by remember { mutableStateOf(false) }

    val ppsLatest by rememberUpdatedState(state.pixelsPerSec)
    val actionsLatest by rememberUpdatedState(actions)
    val totalDurLatest by rememberUpdatedState(state.totalDurationSec)
    var pendingZoomScrollPx by remember { mutableIntStateOf(-1) }

    // Half-viewport padding places t=0.0s directly under the fixed centered white playhead!
    val halfViewportDp = if (viewportWidthPx > 0) (viewportWidthPx / 2f / density).dp else 180.dp
    val startSpacerDp = halfViewportDp.coerceAtLeast(108.dp)
    val endSpacerDp = halfViewportDp.coerceAtLeast(120.dp)
    val trackClipsWidthDp = (state.totalDurationSec * state.pixelsPerSec).dp
    val totalContentWidthDp = startSpacerDp + trackClipsWidthDp + 96.dp + endSpacerDp

    // Preserve anchor second after pinch-to-zoom
    LaunchedEffect(state.pixelsPerSec) {
        if (pendingZoomScrollPx >= 0) {
            val target = pendingZoomScrollPx
            pendingZoomScrollPx = -1
            withFrameNanos { }
            programmaticScrollLock = true
            try {
                timelineScrollState.scrollTo(target)
            } finally {
                programmaticScrollLock = false
            }
        }
    }

    // Center-playhead sync: when user is NOT scrolling/flinging timeline, follow playback/external seeks smoothly
    LaunchedEffect(state.pixelsPerSec, viewportWidthPx) {
        snapshotFlow {
            val interacting = userInteractingTimeline || isUserTrimming || isUserDraggingScroll || timelineScrollState.isScrollInProgress
            Pair(currentTimeSecProvider(), interacting)
        }.collect { (time, interacting) ->
            if (!interacting && !state.isUserScrubbing && viewportWidthPx > 0 && pendingZoomScrollPx < 0) {
                val targetPx = (time * ppsLatest * density).roundToInt().coerceAtLeast(0)
                if (kotlin.math.abs(timelineScrollState.value - targetPx) > 1) {
                    programmaticScrollLock = true
                    try {
                        timelineScrollState.scrollTo(targetPx)
                    } finally {
                        programmaticScrollLock = false
                    }
                }
            }
        }
    }

    // Manual finger scroll & fling on timeline -> scrub playback right under the center white playhead
    LaunchedEffect(Unit) {
        snapshotFlow { Pair(isUserDraggingScroll, timelineScrollState.isScrollInProgress) }
            .collect { (dragged, scrolling) ->
                if (dragged && !userInteractingTimeline) {
                    userInteractingTimeline = true
                    actionsLatest.onScrubStart()
                }
                if (userInteractingTimeline && !dragged && !scrolling) {
                    userInteractingTimeline = false
                    if (!programmaticScrollLock && viewportWidthPx > 0) {
                        val finalSec = (timelineScrollState.value / (ppsLatest * density)).coerceIn(0f, totalDurLatest)
                        actionsLatest.onScrubEnd(finalSec)
                    }
                }
            }
    }
    LaunchedEffect(userInteractingTimeline) {
        if (userInteractingTimeline) {
            snapshotFlow { timelineScrollState.value }
                .collect { scrollPx ->
                    if (!programmaticScrollLock && viewportWidthPx > 0) {
                        val sec = (scrollPx / (ppsLatest * density)).coerceIn(0f, totalDurLatest)
                        actionsLatest.onScrubSec(sec)
                    }
                }
        }
    }

    val currentClips by rememberUpdatedState(state.clips)
    val currentSpans by rememberUpdatedState(state.timelineSpans)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CapCutColors.DockBg)
            .onSizeChanged { viewportWidthPx = it.width }
    ) {
        // Horizontally scrollable multi-track workspace under center playhead
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var pinching = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                val zoom = event.calculateZoom()
                                if (!pinching) pinching = true
                                if (zoom != 1f && zoom.isFinite() && zoom > 0f) {
                                    val oldPps = ppsLatest
                                    val newPps = (oldPps * zoom).coerceIn(FCP_MIN_PPS, FCP_MAX_PPS)
                                    if (newPps != oldPps) {
                                        val centerSec = (timelineScrollState.value / (oldPps * density)).coerceAtLeast(0f)
                                        pendingZoomScrollPx = (centerSec * newPps * density).roundToInt().coerceAtLeast(0)
                                        actionsLatest.onZoomChange(newPps)
                                    }
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pinching) {
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .horizontalScroll(timelineScrollState)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .width(totalContentWidthDp)
                    .height(178.dp)
            ) {
                // ── 1. TrackFlexibleRuler (20.dp height) ─────────────────────────────
                CapCutRulerStrip(
                    totalDurationSec = state.totalDurationSec,
                    pixelsPerSec = state.pixelsPerSec,
                    startOffsetDp = startSpacerDp
                )

                // ── 2. Left Utility Rail just before 0.0s (Mute clip, Cover, + Quick Track Icons) ─
                Column(
                    modifier = Modifier
                        .offset(x = (startSpacerDp - 96.dp).coerceAtLeast(4.dp), y = 26.dp)
                        .width(88.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mute Clip Audio pill (two-line CapCut style)
                    // Left gutter: CapCut Mute clip + Cover (Hidden in restricted template mode)
                    if (!isTemplateRestricted) {
                        Column(
                            modifier = Modifier
                                .width(36.dp)
                                .height(50.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CapCutColors.CardBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleMuteOriginal()
                                }
                                .padding(horizontal = 2.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isOriginalMuted) Lucide.VolumeX else Lucide.Volume2,
                                contentDescription = "Mute clip audio",
                                tint = if (isOriginalMuted) CapCutColors.DangerRed else CapCutColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isOriginalMuted) "Muted" else "Mute\nclip",
                                color = if (isOriginalMuted) CapCutColors.DangerRed else CapCutColors.TextSecondary,
                                fontSize = 7.5.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 2
                            )
                        }

                        // Cover thumbnail square (46.dp x 50.dp with CapCut edit pencil + Cover footer)
                        Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 50.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(CapCutColors.CardBg)
                                    .border(0.6.dp, CapCutColors.HairlineStrong, RoundedCornerShape(5.dp))
                                    .clickable {
                                        SoundManager.playTap(context)
                                        onOpenCoverOrCanvas()
                                    }
                            ) {
                                if (coverBitmap != null) {
                                    Image(
                                        bitmap = coverBitmap.asImageBitmap(),
                                        contentDescription = "Cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (selectedClip != null) {
                                    AsyncImage(
                                        model = selectedClip.uri,
                                        contentDescription = "Cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Icon(
                                    imageVector = Lucide.Pencil,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(y = (-5).dp)
                                        .size(12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .padding(vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Cover",
                                        color = CapCutColors.TextPrimary,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Compact stacked sub-track icon tiles in left gutter (matching CapCut)
                    if (!isTemplateRestricted) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(CapCutColors.CardBg)
                                    .clickable {
                                        SoundManager.playTap(context)
                                        actions.onOpenAudioTab()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.Music, contentDescription = "Audio track", tint = CapCutColors.TextSecondary, modifier = Modifier.size(12.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(CapCutColors.CardBg)
                                    .clickable {
                                        SoundManager.playTap(context)
                                        onOpenTextTab(null)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.Type, contentDescription = "Text track", tint = CapCutColors.TextSecondary, modifier = Modifier.size(12.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(CapCutColors.CardBg)
                                    .clickable {
                                        SoundManager.playTap(context)
                                        onOpenEffectsTab()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.Sparkles, contentDescription = "Effects track", tint = CapCutColors.TextSecondary, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }

                // ── 3. Main Video Clips Track (multiTrack, 52.dp height) ─────────────
                Row(
                    modifier = Modifier
                        .offset(x = startSpacerDp, y = 26.dp)
                        .height(52.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.timelineSpans.forEach { span ->
                        val clip = span.clip
                        key(clip.id) {
                            TimelineClipCard(
                                span = span,
                                isSelected = isClipEditMode && clip.id == state.selectedId,
                                isClipDragging = draggingClipId == clip.id,
                                dragCumulativeOffsetPx = dragCumulativeOffsetPx,
                                pixelsPerSec = state.pixelsPerSec,
                                totalDurationSec = state.totalDurationSec,
                                onDragStart = { clipId ->
                                    draggingClipId = clipId
                                    dragCumulativeOffsetPx = 0f
                                    actions.onSelectClip(clipId)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDoubleTapClip = actions.onDoubleTapClip,
                                onDragMove = { activeId, deltaX ->
                                    val currentList = currentClips
                                    val currentIdx = currentList.indexOfFirst { it.id == activeId }
                                    if (currentIdx != -1 && currentList.size > 1) {
                                        dragCumulativeOffsetPx += deltaX
                                        if (currentIdx < currentList.size - 1) {
                                            val nextSpan = currentSpans.getOrNull(currentIdx + 1)
                                            val nextWidthPx = ((nextSpan?.durationSec ?: 1f) * state.pixelsPerSec * density).coerceAtLeast(20f * density)
                                            val swapThreshold = (nextWidthPx * 0.45f).coerceIn(24f * density, 140f * density)
                                            if (dragCumulativeOffsetPx > swapThreshold) {
                                                actions.onReorderClips(currentIdx, currentIdx + 1)
                                                dragCumulativeOffsetPx -= nextWidthPx
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                        if (currentIdx > 0) {
                                            val prevSpan = currentSpans.getOrNull(currentIdx - 1)
                                            val prevWidthPx = ((prevSpan?.durationSec ?: 1f) * state.pixelsPerSec * density).coerceAtLeast(20f * density)
                                            val swapThreshold = (prevWidthPx * 0.45f).coerceIn(24f * density, 140f * density)
                                            if (dragCumulativeOffsetPx < -swapThreshold) {
                                                actions.onReorderClips(currentIdx, currentIdx - 1)
                                                dragCumulativeOffsetPx += prevWidthPx
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingClipId = null
                                    dragCumulativeOffsetPx = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onSelectClip = actions.onSelectClip,
                                onScrubStart = actions.onScrubStart,
                                onScrubSec = actions.onScrubSec,
                                onScrubEnd = actions.onScrubEnd,
                                onTrimStart = actions.onTrimStart,
                                onTrimLeft = actions.onTrimLeft,
                                onTrimRight = actions.onTrimRight,
                                currentTimeSecProvider = currentTimeSecProvider,
                                capCutStyle = true,
                                canEditClipStructure = !isTemplateRestricted,
                                onTrimActiveChange = { active -> isUserTrimming = active },
                                onTrimScrollShiftPx = { shiftPx ->
                                    programmaticScrollLock = true
                                    try {
                                        timelineScrollState.dispatchRawDelta(shiftPx)
                                    } finally {
                                        programmaticScrollLock = false
                                    }
                                }
                            )
                        }
                    }

                    // Trailing CapCut '+' Add Media Button (bright white crisp square matching CapCut)
                    if (!isTemplateRestricted) {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.White)
                                .clickable {
                                    SoundManager.playTap(context)
                                    actions.onAddClip()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.Plus,
                                contentDescription = "Add clip",
                                tint = CapCutColors.OnCyanDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Inline Transition Buttons on Cut Boundaries
                if (!isTemplateRestricted) {
                    TimelineTransitionBadges(
                        timelineSpans = state.timelineSpans,
                        activeTransitionClipId = state.activeTransitionClipId,
                        pixelsPerSec = state.pixelsPerSec,
                        timelineStartPaddingDp = startSpacerDp,
                        onEditTransition = actions.onEditTransition,
                        topYOffsetDp = 39.dp,
                        selectedClipId = if (isClipEditMode) state.selectedId else null
                    )
                }

                val subLaneWidthDp = trackClipsWidthDp.coerceAtLeast(220.dp)

                // ── 4. Stacked Multi-Track Secondary Lanes (TopTrackContainer) ───────
                // 4a. Audio Track (y = 82.dp, full-length sleek dark strip matching CapCut)
                if (state.customAudio != null) {
                    TimelineAudioTrackLane(
                        customAudio = state.customAudio,
                        totalDurationSec = state.totalDurationSec,
                        pixelsPerSec = state.pixelsPerSec,
                        timelineStartPaddingDp = startSpacerDp,
                        onOpenAudioTab = if (isTemplateRestricted) ({}) else actions.onOpenAudioTab,
                        onTrimChange = if (isTemplateRestricted) ({ _, _ -> }) else actions.onAudioTrimChange,
                        onTrimStart = {
                            if (!isTemplateRestricted) {
                                actions.onScrubStart()
                                actions.onAudioTrimCommit()
                            }
                        },
                        onTrimEnd = { actions.onScrubEnd(currentTimeSecProvider()) },
                        onCutAtPlayhead = if (isTemplateRestricted) ({}) else actions.onTrimAudioToPlayhead,
                        currentTimeSec = currentTimeSecProvider(),
                        offsetYDp = 82.dp,
                        waveformPeaks = decodedWaveformPeaks
                    )
                } else if (!isTemplateRestricted) {
                    Row(
                        modifier = Modifier
                            .offset(x = startSpacerDp, y = 82.dp)
                            .width(subLaneWidthDp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(CapCutColors.CardBg)
                            .clickable {
                                SoundManager.playTap(context)
                                actions.onOpenAudioTab()
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "+  Add audio",
                                color = CapCutColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "Extract",
                            color = CapCutColors.TextMuted.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CapCutColors.ElevatedBg)
                                .clickable {
                                    SoundManager.playTap(context)
                                    onExtractAudio()
                                }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // 4b. Text / Titles Track (y = 112.dp)
                if (textLayers.isNotEmpty()) {
                    textLayers.forEachIndexed { idx, layer ->
                        val startSec = layer.timelineStartSec.coerceIn(0f, state.totalDurationSec)
                        val endSec = if (layer.timelineEndSec > startSec) layer.timelineEndSec else state.totalDurationSec.coerceAtLeast(startSec + 0.5f)
                        val spanW = ((endSec - startSec) * state.pixelsPerSec).dp.coerceAtLeast(52.dp)
                        val isTextSelected = layer.id == selectedTextLayerId
                        val latestLayer by rememberUpdatedState(layer)
                        var activeTextTrimSide by remember(layer.id) { mutableStateOf<Boolean?>(null) }
                        Box(
                            modifier = Modifier
                                .offset(x = startSpacerDp + (startSec * state.pixelsPerSec).dp, y = 112.dp)
                                .width(spanW)
                                .height(26.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CapCutColors.TextTrackTint.copy(alpha = if (isTextSelected) 0.30f else 0.20f))
                                    .border(
                                        width = if (activeTextTrimSide != null || isTextSelected) 1.5.dp else 0.8.dp,
                                        color = when {
                                            activeTextTrimSide != null -> CapCutColors.CyanAccent
                                            isTextSelected -> Color.White
                                            else -> CapCutColors.TextTrackTint.copy(alpha = 0.75f)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .then(if (isTemplateRestricted) Modifier else Modifier.clickable { onOpenTextTab(layer.id) })
                            ) {
                                // Left inline text trim handle (Immediate Initial-Pass drag)
                                if (!isTemplateRestricted) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(22.dp)
                                        .fillMaxHeight()
                                        .timelineTrimDragGesture(
                                            layer.id,
                                            onStart = {
                                                activeTextTrimSide = true
                                                actions.onScrubStart()
                                                onTextTrimStart()
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            },
                                            onDragDeltaPx = { dragX ->
                                                val deltaSec = dragX / (ppsLatest * density)
                                                val curEnd = if (latestLayer.timelineEndSec > latestLayer.timelineStartSec) latestLayer.timelineEndSec else totalDurLatest.coerceAtLeast(latestLayer.timelineStartSec + 0.5f)
                                                val nextStart = (latestLayer.timelineStartSec + deltaSec).coerceIn(0f, (curEnd - 0.35f).coerceAtLeast(0f))
                                                onUpdateTextLayer(latestLayer.copy(timelineStartSec = nextStart, timelineEndSec = curEnd))
                                            },
                                            onEnd = {
                                                activeTextTrimSide = null
                                                actions.onScrubEnd(currentTimeSecProvider())
                                            }
                                        ),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (isTextSelected || activeTextTrimSide != null) {
                                        Box(
                                            modifier = Modifier
                                                .width(8.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                                                .background(if (activeTextTrimSide == true) CapCutColors.CyanAccent else Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(Modifier.width(1.5.dp).height(10.dp).background(Color(0xFF141414)))
                                        }
                                    }
                                }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = if (isTextSelected) 12.dp else 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Lucide.Type,
                                        contentDescription = "Text layer",
                                        tint = CapCutColors.TextTrackTint,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = layer.primaryText.ifBlank { "Text ${idx + 1}" },
                                        color = Color.White,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Right inline text trim handle (Immediate Initial-Pass drag)
                                if (!isTemplateRestricted) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(22.dp)
                                        .fillMaxHeight()
                                        .timelineTrimDragGesture(
                                            layer.id,
                                            onStart = {
                                                activeTextTrimSide = false
                                                actions.onScrubStart()
                                                onTextTrimStart()
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            },
                                            onDragDeltaPx = { dragX ->
                                                val deltaSec = dragX / (ppsLatest * density)
                                                val curStart = latestLayer.timelineStartSec.coerceIn(0f, totalDurLatest)
                                                val baseEnd = if (latestLayer.timelineEndSec > curStart) latestLayer.timelineEndSec else totalDurLatest.coerceAtLeast(curStart + 0.5f)
                                                val maxAllowedEnd = maxOf(totalDurLatest, baseEnd, curStart + 0.5f)
                                                val nextEnd = (baseEnd + deltaSec).coerceIn(curStart + 0.35f, maxAllowedEnd)
                                                onUpdateTextLayer(latestLayer.copy(timelineStartSec = curStart, timelineEndSec = nextEnd))
                                            },
                                            onEnd = {
                                                activeTextTrimSide = null
                                                actions.onScrubEnd(currentTimeSecProvider())
                                            }
                                        ),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    if (isTextSelected || activeTextTrimSide != null) {
                                        Box(
                                            modifier = Modifier
                                                .width(8.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                                                .background(if (activeTextTrimSide == false) CapCutColors.CyanAccent else Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(Modifier.width(1.5.dp).height(10.dp).background(Color(0xFF141414)))
                                        }
                                    }
                                }
                                }
                            }

                            if (activeTextTrimSide != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset(y = (-16).dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CapCutColors.CyanAccent)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                        .zIndex(120f)
                                ) {
                                    Text(
                                        text = "${"%.1f".format(endSec - startSec)}s",
                                        color = CapCutColors.OnCyanDark,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                // 4c. Empty Text Strip (+ Add text) & Effects Strip matching full-width CapCut tracks
                if (textLayers.isEmpty() && !isTemplateRestricted) {
                    Row(
                        modifier = Modifier
                            .offset(x = startSpacerDp, y = 112.dp)
                            .width(subLaneWidthDp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(CapCutColors.CardBg)
                            .clickable {
                                SoundManager.playTap(context)
                                onOpenTextTab(null)
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "+  Add text",
                            color = CapCutColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                val hasEffectOrLut = (selectedClip?.effect ?: FcpVisualEffect.NONE) != FcpVisualEffect.NONE ||
                    (selectedClip?.lut ?: FcpLutPreset.NONE) != FcpLutPreset.NONE ||
                    (selectedClip?.animationEffect ?: FcpClipAnimation.NONE) != FcpClipAnimation.NONE
                if (!isTemplateRestricted || hasEffectOrLut) {
                    Row(
                        modifier = Modifier
                            .offset(x = startSpacerDp, y = 142.dp)
                            .width(subLaneWidthDp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (hasEffectOrLut) CapCutColors.EffectTrackTint.copy(alpha = 0.22f) else CapCutColors.CardBg)
                            .then(if (isTemplateRestricted) Modifier else Modifier.clickable { onOpenEffectsTab() })
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (selectedClip?.effect != null && selectedClip.effect != FcpVisualEffect.NONE) selectedClip.effect.label else "+  Effects",
                            color = if (hasEffectOrLut) Color.White else CapCutColors.TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (selectedClip != null && selectedClip.lut != FcpLutPreset.NONE) {
                            Text(
                                text = "• ${selectedClip.lut.label}",
                                color = CapCutColors.CyanAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.then(if (isTemplateRestricted) Modifier else Modifier.clickable { onOpenColorTab() })
                            )
                        }
                    }
                }
            }
        }

        // ── Top-Left Fixed Live Timecode Badge (isolated composable prevents 60fps timeline recomposition) ──
        CapCutLiveTimecodeBadge(
            currentTimeSecProvider = currentTimeSecProvider,
            totalDurationSec = state.totalDurationSec,
            isScrubbing = state.isUserScrubbing,
            modifier = Modifier
                .align(Alignment.TopStart)
                .zIndex(70f)
        )

        // Precision Scrub HUD Pill centered beside playhead while actively scrubbing
        CapCutScrubHudPill(
            visible = state.isUserScrubbing,
            currentTimeSecProvider = currentTimeSecProvider,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .zIndex(95f)
        )

        // ── Fixed Centered White Playhead (clean CapCut thin white cursor) ──────
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxHeight()
                .padding(top = 4.dp, bottom = 6.dp)
                .zIndex(80f),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(width = if (state.isUserScrubbing) 6.dp else 4.dp, height = 5.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (state.isUserScrubbing) CapCutColors.CyanAccent else Color.White)
                )
                Box(
                    modifier = Modifier
                        .width(1.75.dp)
                        .fillMaxHeight()
                        .background(if (state.isUserScrubbing) CapCutColors.CyanAccent else Color.White)
                )
            }
        }
    }
}

@Composable
private fun CapCutLiveTimecodeBadge(
    currentTimeSecProvider: () -> Float,
    totalDurationSec: Float,
    isScrubbing: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .padding(start = 8.dp, top = 2.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(CapCutColors.CardBg.copy(alpha = 0.92f))
            .border(0.5.dp, CapCutColors.Hairline, RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = capCutShortTime(currentTimeSecProvider()),
            color = if (isScrubbing) CapCutColors.CyanAccent else CapCutColors.TextPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = " / ${capCutShortTime(totalDurationSec)}",
            color = CapCutColors.TextMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun CapCutScrubHudPill(
    visible: Boolean,
    currentTimeSecProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(110)),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        val curS = currentTimeSecProvider().coerceAtLeast(0f)
        val mins = (curS / 60f).toInt()
        val secs = curS % 60f
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(CapCutColors.CyanAccent)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = String.format("%02d:%05.2f", mins, secs),
                color = CapCutColors.OnCyanDark,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun CapCutRulerStrip(
    totalDurationSec: Float,
    pixelsPerSec: Float,
    startOffsetDp: androidx.compose.ui.unit.Dp
) {
    val density = LocalDensity.current.density
    val majorIntervalSec = remember(pixelsPerSec) {
        listOf(1, 2, 5, 10, 15, 30, 60, 120, 300).firstOrNull { it * pixelsPerSec >= 54f } ?: 300
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startPx = startOffsetDp.toPx()
            val pxPerSec = pixelsPerSec * density
            val totalSecs = totalDurationSec.toInt().coerceAtLeast(1)
            for (sec in 0..totalSecs) {
                val x = startPx + (sec * pxPerSec)
                val isMajor = sec % majorIntervalSec == 0
                if (isMajor) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f),
                        radius = 1.5.dp.toPx(),
                        center = Offset(x, 10.dp.toPx())
                    )
                } else {
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(x, 8.dp.toPx()),
                        end = Offset(x, 12.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }
        val totalSecs = totalDurationSec.toInt()
        for (sec in 0..totalSecs step majorIntervalSec) {
            val offsetDp = startOffsetDp + (sec * pixelsPerSec).dp
            Text(
                text = capCutShortTime(sec.toFloat()),
                color = CapCutColors.TextMuted,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.offset(x = offsetDp + 4.dp, y = 4.dp)
            )
        }
    }
}

// ============================================================================
// 4. CAPCUT INLINE QUICK-ADJUST BAR (Speed / Volume / AI Cutout)
// ============================================================================
@Composable
internal fun CapCutQuickAdjustBar(
    quickTool: CapCutQuickTool,
    selectedClip: FcpClip?,
    activeScale: Float = selectedClip?.scale ?: 1f,
    activeRotation: Float = selectedClip?.rotationAngle ?: 0f,
    keyframeState: CapCutKeyframeUiState = CapCutKeyframeUiState(),
    dialogueGainDb: Float,
    customAudio: FcpCustomAudio?,
    isOriginalMuted: Boolean,
    aiMaskEnabled: Boolean,
    bokehAperture: Float,
    isTemplateRestricted: Boolean = false,
    onSpeedChange: (Float) -> Unit,
    onTransformScaleChange: (Float) -> Unit = {},
    onTransformRotationChange: (Float) -> Unit = {},
    onTransformPreset: (scale: Float, rotation: Float) -> Unit = { _, _ -> },
    onOpenKeyframeStudio: () -> Unit = {},
    onDialogueGainChange: (Float) -> Unit,
    onAudioVolumeChange: (Float) -> Unit,
    onToggleMuteOriginal: () -> Unit,
    onAiMaskToggle: (Boolean) -> Unit,
    onBokehChange: (Float) -> Unit,
    onOpenFullAudioStudio: () -> Unit,
    onOpenFullEffectsStudio: () -> Unit,
    onSlipToStartSec: (Float) -> Unit = {},
    onDone: () -> Unit
) {
    AnimatedVisibility(
        visible = quickTool != CapCutQuickTool.NONE,
        enter = fadeIn(tween(140)) + expandVertically(tween(180)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CapCutColors.DockBg)
                .border(0.5.dp, CapCutColors.HairlineStrong, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: Tool title + optional Keyframe shortcut + Done checkmark button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTemplateRestricted && quickTool == CapCutQuickTool.TRANSFORM) "Zoom & Crop" else quickTool.title,
                    color = CapCutColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isTemplateRestricted && quickTool == CapCutQuickTool.TRANSFORM) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                                .border(0.6.dp, CapCutColors.CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .clickable { onOpenKeyframeStudio() }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .rotate(45f)
                                    .background(if (keyframeState.hasKeyframeAtPlayhead) Color(0xFFFFD60A) else CapCutColors.CyanAccent)
                            )
                            Text(
                                text = if (keyframeState.keyframes.isNotEmpty()) "Graphs (${keyframeState.keyframes.size})" else "Keyframe",
                                color = CapCutColors.CyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CapCutColors.CyanAccent)
                            .clickable { onDone() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = "Apply adjustment",
                            tint = CapCutColors.OnCyanDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            when (quickTool) {
                CapCutQuickTool.SPEED -> {
                    val curSpeed = selectedClip?.speed ?: 1f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { sp ->
                            val active = kotlin.math.abs(curSpeed - sp) < 0.05f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                                    .clickable { onSpeedChange(sp) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${sp}x",
                                    color = if (active) CapCutColors.OnCyanDark else CapCutColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    AppleSlider(
                        value = curSpeed.coerceIn(0.25f, 4.0f),
                        sliderId = "CapCutQuickSpeed",
                        onValueChange = { onSpeedChange(((it * 20f).roundToInt() / 20f).coerceIn(0.25f, 4.0f)) },
                        valueRange = 0.25f..4.0f,
                        gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFF38BDF8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                }

                CapCutQuickTool.VOLUME -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (customAudio != null) "Music Volume: ${(customAudio.volume * 100).toInt()}%" else "Clip Gain: ${if (dialogueGainDb >= 0) "+" else ""}${dialogueGainDb.toInt()} dB",
                            color = CapCutColors.TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isOriginalMuted) "Clip Muted" else "Mute Clip",
                                color = if (isOriginalMuted) CapCutColors.DangerRed else CapCutColors.TextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CapCutColors.ElevatedBg)
                                    .clickable { onToggleMuteOriginal() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            Text(
                                text = "Full Studio ›",
                                color = CapCutColors.CyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                                    .clickable { onOpenFullAudioStudio() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (customAudio != null) {
                        AppleSlider(
                            value = customAudio.volume.coerceIn(0f, 1.5f),
                            sliderId = "CapCutQuickVol",
                            onValueChange = onAudioVolumeChange,
                            valueRange = 0f..1.5f,
                            gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFF38BDF8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        )
                    } else {
                        AppleSlider(
                            value = dialogueGainDb.coerceIn(-12f, 12f),
                            sliderId = "CapCutQuickGain",
                            onValueChange = onDialogueGainChange,
                            valueRange = -12f..12f,
                            gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFF38BDF8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        )
                    }
                }

                CapCutQuickTool.AI_CUTOUT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "AI Subject Mask",
                                color = CapCutColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            SmallSwitch(checked = aiMaskEnabled, onCheckedChange = onAiMaskToggle)
                        }
                        Text(
                            text = "More Effects ›",
                            color = CapCutColors.CyanAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                                .clickable { onOpenFullEffectsStudio() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Bokeh f/${"%.1f".format(bokehAperture)}",
                            color = CapCutColors.TextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        AppleSlider(
                            value = bokehAperture.coerceIn(1.4f, 16f),
                            sliderId = "CapCutQuickBokeh",
                            onValueChange = onBokehChange,
                            valueRange = 1.4f..16f,
                            gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFFA855F7)),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                        )
                    }
                }

                CapCutQuickTool.TRANSFORM -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isFit = abs(activeScale - 1f) < 0.04f && abs(activeRotation % 360f) < 0.5f
                        val isFill = abs(activeScale - 1.35f) < 0.05f
                        val presets = if (isTemplateRestricted) {
                            listOf(
                                Triple("Fit 1.0x", isFit) { onTransformPreset(1f, activeRotation) },
                                Triple("Fill 1.35x", isFill) { onTransformPreset(1.35f, activeRotation) },
                                Triple("Reset", false) { onTransformPreset(1f, activeRotation) }
                            )
                        } else {
                            listOf(
                                Triple("Fit 1.0x", isFit) { onTransformPreset(1f, 0f) },
                                Triple("Fill 1.35x", isFill) { onTransformPreset(1.35f, activeRotation) },
                                Triple("+90°", false) { onTransformRotationChange(((activeRotation + 90f + 180f) % 360f + 360f) % 360f - 180f) },
                                Triple("Reset", false) { onTransformPreset(1f, 0f) }
                            )
                        }
                        presets.forEach { (label, active, action) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                                    .clickable { action() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) CapCutColors.OnCyanDark else CapCutColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Zoom ${"%.2f".format(activeScale)}x",
                            color = CapCutColors.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(68.dp)
                        )
                        AppleSlider(
                            value = activeScale.coerceIn(0.5f, 4.0f),
                            sliderId = "CapCutQuickScale",
                            onValueChange = onTransformScaleChange,
                            valueRange = 0.5f..4.0f,
                            gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFF38BDF8)),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        )
                    }
                    if (!isTemplateRestricted) {
                        val normalizedAngle = (((activeRotation + 180f) % 360f) + 360f) % 360f - 180f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Tilt ${normalizedAngle.roundToInt()}°",
                                color = CapCutColors.TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(68.dp)
                            )
                            AppleSlider(
                                value = normalizedAngle.coerceIn(-180f, 180f),
                                sliderId = "CapCutQuickRotate",
                                onValueChange = { onTransformRotationChange(it.roundToInt().toFloat()) },
                                valueRange = -180f..180f,
                                gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFFA855F7)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                            )
                        }
                    } else {
                        val clip = selectedClip
                        val windowLen = clip?.sourceTrimmedDurationSec ?: 0f
                        val maxStart = ((clip?.durationSec ?: 0f) - windowLen).coerceAtLeast(0f)
                        if (clip != null && maxStart > 0.15f) {
                            val curStart = clip.trimStartSec.coerceIn(0f, maxStart)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Crop ${"%.1f".format(curStart)}s",
                                    color = CapCutColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.width(68.dp)
                                )
                                AppleSlider(
                                    value = curStart,
                                    sliderId = "CapCutQuickTemplateCropStart",
                                    onValueChange = { onSlipToStartSec(it.coerceIn(0f, maxStart)) },
                                    valueRange = 0f..maxStart,
                                    gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFF38BDF8)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                )
                            }
                        }
                    }
                }

                CapCutQuickTool.KEYFRAME -> {
                    CapCutKeyframeStudioPanel(state = keyframeState)
                }

                CapCutQuickTool.SLIP -> {
                    val clip = selectedClip
                    val windowLen = clip?.sourceTrimmedDurationSec ?: 0f
                    val maxStart = ((clip?.durationSec ?: 0f) - windowLen).coerceAtLeast(0f)
                    val curStart = (clip?.trimStartSec ?: 0f).coerceIn(0f, maxStart)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (maxStart > 0.1f) {
                                "Window: ${capCutShortTime(curStart)} – ${capCutShortTime(curStart + windowLen)} / ${capCutShortTime(clip?.durationSec ?: 0f)}"
                            } else {
                                "Trim either clip edge inward first to unlock Slip Slide"
                            },
                            color = CapCutColors.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                    if (maxStart > 0.1f) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CapCutColors.ElevatedBg)
                                    .clickable { onSlipToStartSec((curStart - 0.5f).coerceIn(0f, maxStart)) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("◀ 0.5s", color = CapCutColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            AppleSlider(
                                value = curStart,
                                sliderId = "CapCutQuickSlip",
                                onValueChange = { onSlipToStartSec(it.coerceIn(0f, maxStart)) },
                                valueRange = 0f..maxStart,
                                gradientColors = listOf(CapCutColors.CyanAccent, Color(0xFF38BDF8)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CapCutColors.ElevatedBg)
                                    .clickable { onSlipToStartSec((curStart + 0.5f).coerceIn(0f, maxStart)) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("0.5s ▶", color = CapCutColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                CapCutQuickTool.NONE -> Unit
            }
        }
    }
}

@Composable
private fun CapCutKeyframeStudioPanel(state: CapCutKeyframeUiState) {
    val haptic = LocalHapticFeedback.current
    val kfCount = state.keyframes.size
    val eval = state.evaluatedTransform
    val normalizedAngle = (((eval.rotationAngle + 180f) % 360f) + 360f) % 360f - 180f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Keyframe Status & Stepper Controls (< ◇ > Clear)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (state.hasKeyframeAtPlayhead) Color(0x28FFD60A)
                            else if (kfCount > 0) CapCutColors.CyanAccent.copy(alpha = 0.14f)
                            else CapCutColors.ElevatedBg
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            state.hasKeyframeAtPlayhead -> "On Keyframe"
                            kfCount >= 2 -> "$kfCount KFs · Interpolating"
                            kfCount == 1 -> "1 KF · Static Hold"
                            else -> "0 Keyframes"
                        },
                        color = when {
                            state.hasKeyframeAtPlayhead -> Color(0xFFFFD60A)
                            kfCount > 0 -> CapCutColors.CyanAccent
                            else -> CapCutColors.TextMuted
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${"%.2f".format(eval.scale)}x · ${normalizedAngle.roundToInt()}°",
                    color = CapCutColors.TextSecondary,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Previous Keyframe
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CapCutColors.ElevatedBg)
                        .clickable(enabled = state.hasPrevKeyframe) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.onPrevKeyframe()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.ChevronLeft,
                        contentDescription = "Previous keyframe",
                        tint = if (state.hasPrevKeyframe) CapCutColors.TextPrimary else CapCutColors.TextMuted.copy(alpha = 0.30f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Add / Remove Keyframe at Playhead
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (state.hasKeyframeAtPlayhead) Color(0x28FFD60A)
                            else CapCutColors.CyanAccent.copy(alpha = 0.18f)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.onToggleKeyframe()
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .rotate(45f)
                            .background(if (state.hasKeyframeAtPlayhead) Color(0xFFFFD60A) else CapCutColors.CyanAccent)
                    )
                    Text(
                        text = if (state.hasKeyframeAtPlayhead) "Remove" else "Add KF",
                        color = if (state.hasKeyframeAtPlayhead) Color(0xFFFFD60A) else CapCutColors.CyanAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Next Keyframe
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CapCutColors.ElevatedBg)
                        .clickable(enabled = state.hasNextKeyframe) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.onNextKeyframe()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = "Next keyframe",
                        tint = if (state.hasNextKeyframe) CapCutColors.TextPrimary else CapCutColors.TextMuted.copy(alpha = 0.30f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                if (kfCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CapCutColors.DangerRed.copy(alpha = 0.14f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                state.onClearAllKeyframes()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Trash2,
                            contentDescription = "Clear all keyframes",
                            tint = CapCutColors.DangerRed,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // Row 2: Live Curve Graph Visualizer + Outgoing Curve Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Spline Curve Canvas
            Canvas(
                modifier = Modifier
                    .size(width = 72.dp, height = 42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CapCutColors.DeepSurfaceBg)
                    .border(0.6.dp, CapCutColors.HairlineStrong, RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                val w = size.width
                val h = size.height
                drawLine(
                    color = Color.White.copy(alpha = 0.12f),
                    start = Offset(0f, h),
                    end = Offset(w, 0f),
                    strokeWidth = 1.dp.toPx()
                )
                val curvePath = Path()
                val steps = 24
                for (i in 0..steps) {
                    val xFrac = i.toFloat() / steps.toFloat()
                    val yEase = evaluateKeyframeEasing(state.activeEasing, xFrac)
                    val px = xFrac * w
                    val py = (1f - yEase) * h
                    if (i == 0) curvePath.moveTo(px, py) else curvePath.lineTo(px, py)
                }
                drawPath(
                    path = curvePath,
                    color = if (kfCount > 0) CapCutColors.CyanAccent else CapCutColors.TextMuted.copy(alpha = 0.5f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val segProg = state.activeSegmentProgress
                if (segProg != null && kfCount >= 2) {
                    val px = segProg.coerceIn(0f, 1f) * w
                    val py = (1f - evaluateKeyframeEasing(state.activeEasing, segProg)) * h
                    drawCircle(color = Color(0xFFFFD60A), radius = 3.5.dp.toPx(), center = Offset(px, py))
                }
            }

            // Curve Selector Chips
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KeyframeEasing.entries.forEach { curve ->
                    val selected = state.activeEasing == curve && kfCount > 0
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                            .clickable(enabled = kfCount > 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                state.onSelectEasing(curve)
                            }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = curve.shortLabel,
                            color = when {
                                selected -> CapCutColors.OnCyanDark
                                kfCount > 0 -> CapCutColors.TextPrimary
                                else -> CapCutColors.TextMuted.copy(alpha = 0.45f)
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Row 3: One-Tap Keyframe Motion Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Presets:",
                color = CapCutColors.TextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
            KeyframeMotionPreset.entries.forEach { preset ->
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(CapCutColors.ElevatedBg)
                        .border(0.6.dp, CapCutColors.Hairline, RoundedCornerShape(7.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.onApplyPreset(preset)
                        }
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.label,
                        color = CapCutColors.TextPrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ============================================================================
// 5. CAPCUT CONTEXTUAL BOTTOM DOCK (BaseEditDockerFragment 0x7f0c0523)
// ============================================================================
@Composable
internal fun CapCutContextualBottomDock(
    dockMode: CapCutDockMode,
    activeQuickTool: CapCutQuickTool,
    hasMultipleClips: Boolean,
    isMirrored: Boolean,
    isTemplateRestricted: Boolean = false,
    onBackToRoot: () -> Unit,
    onEnterEditDock: () -> Unit,
    onOpenTab: (FcpWorkspaceTab) -> Unit,
    onOpenColorFilters: () -> Unit,
    onOpenColorAdjust: () -> Unit,
    onAddOverlayOrMedia: () -> Unit,
    onSplitClip: () -> Unit,
    onFreezeFrame: () -> Unit,
    onSelectQuickTool: (CapCutQuickTool) -> Unit,
    onOpenClipAnimation: () -> Unit,
    onOpenTransition: () -> Unit,
    onToggleMirror: () -> Unit,
    onRotate90: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onReplaceSelectedClip: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(CapCutColors.DockBg)
    ) {
        HorizontalDivider(
            modifier = Modifier.align(Alignment.TopCenter),
            thickness = 0.5.dp,
            color = CapCutColors.Hairline
        )

        if (isTemplateRestricted) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CapCutDockToolButton(
                    label = "Replace Clip",
                    icon = Lucide.RefreshCw
                ) { onReplaceSelectedClip() }
                CapCutDockToolButton(
                    label = "Zoom & Crop",
                    icon = Lucide.Crop,
                    isSelected = activeQuickTool == CapCutQuickTool.TRANSFORM
                ) { onSelectQuickTool(CapCutQuickTool.TRANSFORM) }
                CapCutDockToolButton(
                    label = "Adjust",
                    icon = Lucide.SlidersHorizontal
                ) { onOpenColorAdjust() }
            }
        } else if (dockMode == CapCutDockMode.ROOT) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CapCutDockToolButton("Edit", Lucide.Scissors) { onEnterEditDock() }
                CapCutDockToolButton("Audio", Lucide.Music) { onOpenTab(FcpWorkspaceTab.AUDIO) }
                CapCutDockToolButton("Text", Lucide.Type) { onOpenTab(FcpWorkspaceTab.TITLES) }
                CapCutDockToolButton("Effects", Lucide.Sparkles) { onOpenTab(FcpWorkspaceTab.EFFECTS) }
                CapCutDockToolButton("Overlay", Lucide.Layers) { onAddOverlayOrMedia() }
                CapCutDockToolButton("Filters", Lucide.Palette) { onOpenColorFilters() }
                CapCutDockToolButton("Adjust", Lucide.SlidersHorizontal) { onOpenColorAdjust() }
                CapCutDockToolButton("Canvas", Lucide.LayoutGrid) { onOpenTab(FcpWorkspaceTab.CANVAS) }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // CapCut Pinned Left '<' Back pill
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(width = 32.dp, height = 46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CapCutColors.ElevatedBg)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBackToRoot()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back to root toolbar",
                        tint = CapCutColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Horizontally scrollable clip context tools (high-frequency tools placed first for instant access)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CapCutDockToolButton("Split", Lucide.Scissors) { onSplitClip() }
                    CapCutDockToolButton(
                        label = "Slide",
                        icon = Lucide.ArrowLeftRight,
                        isSelected = activeQuickTool == CapCutQuickTool.SLIP
                    ) { onSelectQuickTool(CapCutQuickTool.SLIP) }
                    CapCutDockToolButton(
                        label = "Speed",
                        icon = Lucide.Activity,
                        isSelected = activeQuickTool == CapCutQuickTool.SPEED
                    ) { onSelectQuickTool(CapCutQuickTool.SPEED) }
                    CapCutDockToolButton(
                        label = "Volume",
                        icon = Lucide.Volume2,
                        isSelected = activeQuickTool == CapCutQuickTool.VOLUME
                    ) { onSelectQuickTool(CapCutQuickTool.VOLUME) }
                    CapCutDockToolButton("Animation", Lucide.Zap) { onOpenClipAnimation() }
                    CapCutDockToolButton("Filters", Lucide.Palette) { onOpenColorFilters() }
                    CapCutDockToolButton(
                        label = "Transform",
                        icon = Lucide.Crop,
                        isSelected = activeQuickTool == CapCutQuickTool.TRANSFORM
                    ) { onSelectQuickTool(CapCutQuickTool.TRANSFORM) }
                    CapCutDockToolButton(
                        label = "Keyframe",
                        icon = Lucide.Sparkles,
                        isSelected = activeQuickTool == CapCutQuickTool.KEYFRAME,
                        customIcon = { tint ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .rotate(45f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (activeQuickTool == CapCutQuickTool.KEYFRAME) tint else Color.Transparent)
                                    .border(1.7.dp, tint, RoundedCornerShape(3.dp))
                            )
                        }
                    ) { onSelectQuickTool(CapCutQuickTool.KEYFRAME) }
                    CapCutDockToolButton("Freeze", Lucide.Camera) { onFreezeFrame() }
                    if (hasMultipleClips) {
                        CapCutDockToolButton("Transition", Lucide.ArrowLeftRight) { onOpenTransition() }
                    }
                    CapCutDockToolButton("Effects", Lucide.Sparkles) { onOpenTab(FcpWorkspaceTab.EFFECTS) }
                    CapCutDockToolButton("Adjust", Lucide.SlidersHorizontal) { onOpenColorAdjust() }
                    CapCutDockToolButton(
                        label = "Cutout",
                        icon = Lucide.Contrast,
                        isSelected = activeQuickTool == CapCutQuickTool.AI_CUTOUT
                    ) { onSelectQuickTool(CapCutQuickTool.AI_CUTOUT) }
                    CapCutDockToolButton(
                        label = "Mirror",
                        icon = Lucide.ArrowLeftRight,
                        isSelected = isMirrored
                    ) { onToggleMirror() }
                    CapCutDockToolButton("Rotate", Lucide.RotateCw) { onRotate90() }
                    CapCutDockToolButton("Canvas", Lucide.LayoutGrid) { onOpenTab(FcpWorkspaceTab.CANVAS) }
                    CapCutDockToolButton("Duplicate", Lucide.Copy) { onDuplicateClip() }
                    CapCutDockToolButton(
                        label = "Delete",
                        icon = Lucide.Trash2,
                        tintOverride = CapCutColors.DangerRed
                    ) { onDeleteClip() }
                }
            }
        }
    }
}

@Composable
private fun CapCutDockToolButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean = false,
    tintOverride: Color? = null,
    customIcon: (@Composable (Color) -> Unit)? = null,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tintColor by animateColorAsState(
        targetValue = when {
            tintOverride != null -> tintOverride
            isSelected -> CapCutColors.CyanAccent
            else -> CapCutColors.TextPrimary
        },
        animationSpec = tween(140),
        label = "dockTint"
    )
    Column(
        modifier = Modifier
            .widthIn(min = 56.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (customIcon != null) {
            Box(modifier = Modifier.size(19.dp), contentAlignment = Alignment.Center) {
                customIcon(tintColor)
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tintColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = if (tintOverride != null) tintOverride else if (isSelected) CapCutColors.CyanAccent else CapCutColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ============================================================================
// 6. CAPCUT SUB-TOOL PANEL HEADER (0x7f0c052e confirmBtn / back to timeline)
// ============================================================================
@Composable
internal fun CapCutToolPanelHeader(
    activeTab: FcpWorkspaceTab,
    isTemplateRestricted: Boolean = false,
    onSwitchTab: (FcpWorkspaceTab) -> Unit,
    onCloseToTimeline: () -> Unit
) {
    val panelTabs = remember(isTemplateRestricted) {
        if (isTemplateRestricted) {
            listOf(FcpWorkspaceTab.COLOR)
        } else {
            listOf(
                FcpWorkspaceTab.AUDIO,
                FcpWorkspaceTab.TITLES,
                FcpWorkspaceTab.EFFECTS,
                FcpWorkspaceTab.COLOR,
                FcpWorkspaceTab.CANVAS
            )
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CapCutColors.DockBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                panelTabs.forEach { tab ->
                    val selected = tab == activeTab
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                            .clickable { onSwitchTab(tab) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) CapCutColors.OnCyanDark else CapCutColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isTemplateRestricted && tab == FcpWorkspaceTab.COLOR) "Adjust" else tab.label,
                            color = if (selected) CapCutColors.OnCyanDark else CapCutColors.TextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Done / Return to Timeline button (0x7f0c052e confirmBtn)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CapCutColors.CyanAccent)
                    .clickable { onCloseToTimeline() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = "Done editing tool",
                    tint = CapCutColors.OnCyanDark,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline)
    }
}

// ============================================================================
// 7. QUICK TOOL FINDER OVERLAY (1-Tap access to all editor tools)
// ============================================================================
internal data class CapCutQuickFinderAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val category: String
)

@Composable
internal fun CapCutQuickToolFinderBar(
    visible: Boolean,
    hasMultipleClips: Boolean,
    showSafeGrid: Boolean,
    onDismiss: () -> Unit,
    onSelectAction: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)) + expandVertically(tween(170)),
        exit = fadeOut(tween(110)) + shrinkVertically(tween(140))
    ) {
        val quickItems = remember(hasMultipleClips, showSafeGrid) {
            buildList {
                add(CapCutQuickFinderAction("split", "Split Clip", Lucide.Scissors, "Cut"))
                add(CapCutQuickFinderAction("speed", "Speed", Lucide.Activity, "Cut"))
                add(CapCutQuickFinderAction("freeze", "Freeze", Lucide.Camera, "Cut"))
                if (hasMultipleClips) {
                    add(CapCutQuickFinderAction("transition", "Transitions", Lucide.ArrowLeftRight, "Cut"))
                }
                add(CapCutQuickFinderAction("filters", "Filters / LUTs", Lucide.Palette, "Look"))
                add(CapCutQuickFinderAction("adjust", "Color Adjust", Lucide.SlidersHorizontal, "Look"))
                add(CapCutQuickFinderAction("effects", "Visual FX", Lucide.Sparkles, "Look"))
                add(CapCutQuickFinderAction("motion", "Clip Motion", Lucide.Zap, "Look"))
                add(CapCutQuickFinderAction("cutout", "AI Mask", Lucide.Contrast, "Look"))
                add(CapCutQuickFinderAction("add_text", "+ Add Text", Lucide.Type, "Text"))
                add(CapCutQuickFinderAction("text_presets", "Text Presets", Lucide.Sparkles, "Text"))
                add(CapCutQuickFinderAction("safe_grid", if (showSafeGrid) "Hide Grid" else "Safe Grid", Lucide.LayoutGrid, "Frame"))
                add(CapCutQuickFinderAction("canvas", "Ratio / BG", Lucide.Maximize, "Frame"))
                add(CapCutQuickFinderAction("music", "Music & SFX", Lucide.Music, "Audio"))
                add(CapCutQuickFinderAction("extract_audio", "Extract Audio", Lucide.Headphones, "Audio"))
                add(CapCutQuickFinderAction("export", "Export", Lucide.Upload, "Share"))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CapCutColors.DockBg)
                .border(0.5.dp, CapCutColors.HairlineStrong, RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Tool Finder",
                    color = CapCutColors.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Done",
                    color = CapCutColors.CyanAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            val rows = quickItems.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { item ->
                            val isExport = item.id == "export"
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isExport) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                                    .clickable {
                                        onDismiss()
                                        onSelectAction(item.id)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isExport) CapCutColors.OnCyanDark else CapCutColors.TextPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = item.label,
                                    color = if (isExport) CapCutColors.OnCyanDark else CapCutColors.TextSecondary,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isExport) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(4 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

internal fun capCutShortTime(sec: Float): String {
    val totalSec = sec.coerceAtLeast(0f).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format("%02d:%02d", m, s)
}

// ============================================================================
// REAL PCM AUDIO WAVEFORM EXTRACTOR & CACHE
// ============================================================================
private object CapCutAudioWaveformCache {
    private val cache = LruCache<String, FloatArray>(24)
    fun get(key: String): FloatArray? = cache.get(key)
    fun put(key: String, peaks: FloatArray) {
        cache.put(key, peaks)
    }
}

@Composable
internal fun rememberAudioWaveformPeaks(
    context: Context,
    audioUri: Uri?
): FloatArray? {
    val key = audioUri?.toString()
    var peaks by remember(key) { mutableStateOf<FloatArray?>(key?.let { CapCutAudioWaveformCache.get(it) }) }
    LaunchedEffect(key) {
        if (audioUri == null || peaks != null) return@LaunchedEffect
        val scheme = audioUri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            extractAudioPeaks(context, audioUri, bucketCount = 128)
        }
        if (decoded != null && key != null) {
            CapCutAudioWaveformCache.put(key, decoded)
            peaks = decoded
        }
    }
    return peaks
}

private fun extractAudioPeaks(
    context: Context,
    uri: Uri,
    bucketCount: Int = 128
): FloatArray? {
    var extractor: MediaExtractor? = null
    var codec: MediaCodec? = null
    return try {
        extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)
        var audioTrackIdx = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) {
                audioTrackIdx = i
                format = f
                break
            }
        }
        if (audioTrackIdx < 0 || format == null) return null
        extractor.selectTrack(audioTrackIdx)
        val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
            format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
        } else 30_000_000L
        val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
        codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val buckets = FloatArray(bucketCount) { 0f }
        val info = MediaCodec.BufferInfo()
        val maxSamplesPerSeek = 32
        val stepUs = (durationUs / maxSamplesPerSeek).coerceAtLeast(100_000L)
        var eos = false
        var iter = 0
        // Sample representative windows across the file for instant decoding (<150ms)
        var targetTimeUs = 0L
        while (targetTimeUs < durationUs && iter < maxSamplesPerSeek && !eos) {
            extractor.seekTo(targetTimeUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            codec.flush()
            var framesRead = 0
            while (framesRead < 4) {
                val inIdx = codec.dequeueInputBuffer(8_000L)
                if (inIdx >= 0) {
                    val buf = codec.getInputBuffer(inIdx) ?: break
                    val size = extractor.readSampleData(buf, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eos = true
                        break
                    } else {
                        codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        var peak = 0f
                        while (shortBuf.hasRemaining()) {
                            val s = abs(shortBuf.get().toInt()) / 32768f
                            if (s > peak) peak = s
                        }
                        val bucket = ((info.presentationTimeUs.toFloat() / durationUs) * (bucketCount - 1))
                            .toInt()
                            .coerceIn(0, bucketCount - 1)
                        if (peak > buckets[bucket]) buckets[bucket] = peak
                        framesRead++
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    framesRead++
                }
            }
            targetTimeUs += stepUs
            iter++
        }

        // Fill unvisited buckets smoothly by nearest neighbor & normalize
        var maxPeak = 0.01f
        for (p in buckets) if (p > maxPeak) maxPeak = p
        for (i in buckets.indices) {
            if (buckets[i] == 0f) {
                val prev = (i - 1 downTo 0).firstOrNull { buckets[it] > 0f }?.let { buckets[it] } ?: 0.25f
                val next = (i + 1 until bucketCount).firstOrNull { buckets[it] > 0f }?.let { buckets[it] } ?: prev
                buckets[i] = (prev + next) * 0.5f
            }
        }
        FloatArray(bucketCount) { i -> (buckets[i] / maxPeak).coerceIn(0.15f, 1.0f) }
    } catch (_: Throwable) {
        null
    } finally {
        try { codec?.stop() } catch (_: Throwable) {}
        try { codec?.release() } catch (_: Throwable) {}
        try { extractor?.release() } catch (_: Throwable) {}
    }
}
